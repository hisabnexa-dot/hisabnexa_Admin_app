package com.example

import com.example.core.model.CustomerDto
import com.example.core.model.ProductDto
import com.example.core.model.PurchaseDto
import com.example.core.model.StockEntryVoucherDto
import com.example.core.model.StockMovementDto
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.core.util.ProductSpecUtils
import com.example.core.util.PurchaseMetricsCalculator
import com.example.ui.screens.inventory.buildUnifiedStockVouchers
import com.example.ui.viewmodel.HisabNexaUiState
import com.example.ui.viewmodel.HisabNexaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun currencyFormatter_handlesFiniteAndNonFiniteAmounts() {
        assertEquals("৳0", CurrencyFormatter.bdt(Double.NaN))
        assertEquals("৳0", CurrencyFormatter.bdt(Double.POSITIVE_INFINITY))
        assertEquals("৳0", CurrencyFormatter.bdt(null))
        assertEquals("৳1,250.5", CurrencyFormatter.bdt(1250.5))
        assertEquals(0.0, CurrencyFormatter.round2(Double.NaN), 0.0001)
        assertEquals(0.0, CurrencyFormatter.round2(Double.POSITIVE_INFINITY), 0.0001)
        assertEquals(123.46, CurrencyFormatter.round2(123.456), 0.0001)
    }

    @Test
    fun currencyFormatter_parsesBengaliAndFormattedNumbers() {
        assertEquals(25500.0, CurrencyFormatter.parseAmount("৳২৫,৫০০") ?: -1.0, 0.001)
        assertEquals(1499.5, CurrencyFormatter.parseAmount("১৪৯৯.৫") ?: -1.0, 0.001)
        assertNull(CurrencyFormatter.parseAmount("   "))
        assertNull(CurrencyFormatter.parseAmount("NaN"))
        assertNull(CurrencyFormatter.parseAmount("Infinity"))
        assertNull(CurrencyFormatter.parseAmount("-Infinity"))
    }

    @Test
    fun productSpecUtils_conditionalRamRomOnlyForMobileAndLaptop() {
        assertTrue(ProductSpecUtils.isRamRomCategory("Mobile"))
        assertTrue(ProductSpecUtils.isRamRomCategory("Laptop"))
        assertTrue(ProductSpecUtils.isRamRomCategory("Other", "iPhone 15 Pro"))
        assertTrue(ProductSpecUtils.isRamRomCategory("General", "HP Pavilion Laptop"))

        assertFalse(ProductSpecUtils.isRamRomCategory("Charger"))
        assertFalse(ProductSpecUtils.isRamRomCategory("Headphone"))
        assertFalse(ProductSpecUtils.isRamRomCategory("Monitor"))
        assertFalse(ProductSpecUtils.isRamRomCategory("TV"))
        assertFalse(ProductSpecUtils.isRamRomCategory("Smartwatch"))
        assertFalse(ProductSpecUtils.isRamRomCategory("Accessory"))
        assertFalse(ProductSpecUtils.isRamRomCategory("Other", "Samsung 25W Charger"))
    }

    @Test
    fun productSpecUtils_encodeAndParsePreservesMultiColorRamRomAndDetails() {
        val mobileDesc = ProductSpecUtils.encodeDescription(
            brand = "Samsung",
            model = "Galaxy A55 5G",
            color = "Black, Blue",
            ram = "8",
            rom = "256",
            details = "Official 1 Year Warranty",
            date = "2026-12-14",
            includeRamRom = true
        )
        val parsedMobile = ProductSpecUtils.parseSpec(mobileDesc)
        assertEquals("Samsung", parsedMobile.brand)
        assertEquals("Galaxy A55 5G", parsedMobile.model)
        assertEquals("Black, Blue", parsedMobile.color)
        assertEquals("8GB", parsedMobile.ram)
        assertEquals("256GB", parsedMobile.rom)
        assertEquals("Official 1 Year Warranty", parsedMobile.details)
        assertEquals("2026-12-14", parsedMobile.date)

        val chargerDesc = ProductSpecUtils.encodeDescription(
            brand = "Anker",
            model = "Anker 20W Nano USB-C",
            color = "White, Black",
            ram = "8GB",
            rom = "128GB",
            details = "Fast Charging PD",
            date = "2026-12-14",
            includeRamRom = false
        )
        assertFalse(chargerDesc.contains("RAM:"))
        assertFalse(chargerDesc.contains("ROM:"))
        val parsedCharger = ProductSpecUtils.parseSpec(chargerDesc)
        assertEquals("White, Black", parsedCharger.color)
        assertEquals("", parsedCharger.ram)
        assertEquals("", parsedCharger.rom)
        assertEquals("Fast Charging PD", parsedCharger.details)
    }

    @Test
    fun productSpecUtils_sortProductsNewestFirst() {
        val oldest = ProductDto(id = "p1", name = "Old Phone", createdAt = "2026-12-10T08:00:00Z")
        val middle = ProductDto(id = "p2", name = "Mid Phone", createdAt = "2026-12-12T10:30:00Z")
        val newest = ProductDto(id = "p3", name = "New Phone", createdAt = "2026-12-14T15:45:12.123Z")

        val sorted = ProductSpecUtils.sortProductsNewestFirst(listOf(oldest, middle, newest))
        assertEquals(listOf("p3", "p2", "p1"), sorted.map { it.id })
    }

    @Test
    fun purchaseMetricsCalculator_countsStockEntriesWithoutDoubleCountingPurchaseInvoices() {
        val today = DateUtils.todayKey()
        val nowIso = DateUtils.toEntryTimestampIso(today)
        val prod = ProductDto(
            id = "p1",
            name = "Redmi Note 13",
            purchasePrice = 15000.0,
            sellingPrice = 18000.0,
            stockQuantity = 10.0,
            createdAt = nowIso
        )
        // New product stock entry (2 * 15,000 = 30,000) + Stock In voucher (3 * 15,000 = 45,000)
        // + Supplier Purchase invoice (25,000) accompanied by its "purchase" voucher (which must NOT double count)
        val vouchers = listOf(
            StockEntryVoucherDto(
                id = "v1",
                productId = "p1",
                entryType = "new_product",
                quantity = 2.0,
                unitPurchasePrice = 15000.0,
                totalCostValue = 30000.0,
                createdAt = nowIso
            ),
            StockEntryVoucherDto(
                id = "v2",
                productId = "p1",
                entryType = "stock_in",
                quantity = 3.0,
                unitPurchasePrice = 15000.0,
                totalCostValue = 45000.0,
                createdAt = nowIso
            ),
            StockEntryVoucherDto(
                id = "v3",
                productId = "p1",
                entryType = "purchase",
                quantity = 1.0,
                unitPurchasePrice = 25000.0,
                totalCostValue = 25000.0,
                createdAt = nowIso
            )
        )
        val movements = listOf(
            StockMovementDto(id = "m1", productId = "p1", movementType = "stock_in", quantityDelta = 3.0, createdAt = nowIso),
            StockMovementDto(id = "m2", productId = "p1", movementType = "purchase", quantityDelta = 1.0, createdAt = nowIso)
        )
        val purchases = listOf(
            PurchaseDto(id = "pur1", grandTotal = 25000.0, createdAt = nowIso)
        )

        // Synced product has authoritative stock_in movement (3 * 15,000 = 45,000)
        // + Supplier Purchase invoice (25,000); its "new_product" and "purchase" vouchers must NOT double count.
        val syncedTotals = PurchaseMetricsCalculator.computeTotals(
            purchases = purchases,
            stockVouchers = vouchers,
            stockMovements = movements,
            products = listOf(prod),
            targetDateKey = today
        )
        assertEquals(70000.0, syncedTotals.allTime, 0.01)
        assertEquals(70000.0, syncedTotals.day, 0.01)
        assertEquals(70000.0, syncedTotals.month, 0.01)
        assertEquals(70000.0, syncedTotals.year, 0.01)

        // Pending offline local-* product without server stock_in movement must still count its new_product voucher (30,000).
        val localProd = prod.copy(id = "local-prod-1", stockQuantity = 2.0)
        val localVoucher = StockEntryVoucherDto(
            id = "v-local",
            productId = "local-prod-1",
            entryType = "new_product",
            quantity = 2.0,
            unitPurchasePrice = 15000.0,
            totalCostValue = 30000.0,
            createdAt = nowIso
        )
        val withOfflineTotals = PurchaseMetricsCalculator.computeTotals(
            purchases = purchases,
            stockVouchers = vouchers + localVoucher,
            stockMovements = movements,
            products = listOf(prod, localProd),
            targetDateKey = today
        )
        assertEquals(100000.0, withOfflineTotals.allTime, 0.01)
        assertEquals(100000.0, withOfflineTotals.day, 0.01)
        assertEquals(100000.0, withOfflineTotals.month, 0.01)
        assertEquals(100000.0, withOfflineTotals.year, 0.01)
    }

    @Test
    fun dateUtils_parsesOffsetsSpaceSeparatorsAndFractionalSeconds() {
        val utcMs = DateUtils.parseIsoMillis("2026-12-14T15:45:12.123Z")
        val plusSixSameInstantMs = DateUtils.parseIsoMillis("2026-12-14T21:45:12.123+06:00")
        val spaceUtcMs = DateUtils.parseIsoMillis("2026-12-14 15:45:12.123456+00:00")
        val minusFiveMs = DateUtils.parseIsoMillis("2026-12-14T10:45:12.123-05:00")

        assertTrue(utcMs > 0L)
        assertEquals(utcMs, plusSixSameInstantMs)
        assertEquals(utcMs, spaceUtcMs)
        assertEquals(utcMs, minusFiveMs)

        // Date-only passes through untouched; invalid strings return 0L safely
        assertEquals("2026-12-14", DateUtils.localDateKey("2026-12-14"))
        assertEquals(0L, DateUtils.parseIsoMillis("not-a-date"))
    }

    @Test
    fun buildUnifiedStockVouchers_deduplicatesProductsAndVouchers() {
        val prod = ProductDto(id = "p1", name = "Phone X", stockQuantity = 4.0, purchasePrice = 10000.0, sellingPrice = 12000.0, createdAt = "2026-12-14T10:00:00Z")
        val voucher = StockEntryVoucherDto(id = "v1", productId = "p1", entryType = "new_product", quantity = 4.0, totalCostValue = 40000.0, createdAt = "2026-12-14T10:00:00Z")
        val state = HisabNexaUiState(
            products = listOf(prod, prod),
            stockVouchers = listOf(voucher, voucher),
            stockMovements = emptyList()
        )
        val result = buildUnifiedStockVouchers(state, isBn = true)
        assertEquals(1, result.size)
        assertEquals("v1", result.first().id)
    }

    @Test
    fun productSpecUtils_supportsComputerAndFormatsSaleLineSpecs() {
        assertTrue(ProductSpecUtils.isRamRomCategory("Computer"))
        assertTrue(ProductSpecUtils.isRamRomCategory("কম্পিউটার"))
        assertTrue(ProductSpecUtils.isRamRomCategory("Other", "HP Pro Tower PC"))
        assertFalse(ProductSpecUtils.isRamRomCategory("TV", "Walton 43\" Google TV"))
        assertFalse(ProductSpecUtils.isRamRomCategory("Monitor", "LG 24\" IPS Monitor"))

        val formattedMobile = ProductSpecUtils.formatLineNameWithSpecs(
            baseName = "Samsung Galaxy A55",
            color = "Black",
            ram = "8",
            rom = "256",
            includeRamRom = true
        )
        assertEquals("Samsung Galaxy A55 (8GB/256GB • Black)", formattedMobile)
        assertEquals("Samsung Galaxy A55", ProductSpecUtils.stripSpecSuffix(formattedMobile))

        val formattedTv = ProductSpecUtils.formatLineNameWithSpecs(
            baseName = "Sony Bravia 43",
            color = "Black",
            ram = "2",
            rom = "16",
            includeRamRom = false
        )
        assertEquals("Sony Bravia 43 (Black)", formattedTv)
    }

    @Test
    fun buildUnifiedStockVouchers_excludesDeletedVoucherIds() {
        val prod = ProductDto(id = "p1", name = "Walton PC", stockQuantity = 3.0, purchasePrice = 30000.0, sellingPrice = 35000.0, createdAt = "2026-12-14T10:00:00Z")
        val explicitVoucher = StockEntryVoucherDto(id = "v1", productId = "p2", entryType = "stock_in", quantity = 2.0, totalCostValue = 10000.0, createdAt = "2026-12-14T11:00:00Z")
        val state = HisabNexaUiState(
            products = listOf(prod),
            stockVouchers = listOf(explicitVoucher),
            deletedVoucherIds = setOf("v1", "synth-prod-p1")
        )
        val result = buildUnifiedStockVouchers(state, isBn = true)
        assertTrue(result.isEmpty())
    }

    @Test
    fun localizedCurrencyAndPrettyDateFormatting_formatsBengaliAndEnglishCleanly() {
        assertEquals("৳৩৬,১২৫", CurrencyFormatter.bdtLocalized(36125.0, "bn"))
        assertEquals("৳36,125", CurrencyFormatter.bdtLocalized(36125.0, "en"))
        assertEquals("০১৭১১০০০০০০", DateUtils.localizeDigits("01711000000", "bn"))
        assertEquals("01711000000", DateUtils.localizeDigits("01711000000", "en"))

        val today = DateUtils.todayKey()
        val prettyBn = DateUtils.displayDatePretty(today, "bn")
        val prettyEn = DateUtils.displayDatePretty(today, "en")
        assertTrue(prettyBn.startsWith("আজ • "))
        assertTrue(prettyEn.startsWith("Today • "))

        val specificBn = DateUtils.displayDatePretty("2026-12-17", "bn")
        val specificEn = DateUtils.displayDatePretty("2026-12-17", "en")
        assertTrue(specificBn.contains("১৭ ডিসে ২০২৬"))
        assertTrue(specificEn.contains("17 Dec 2026"))
    }

    @Test
    fun qrLoginPayloadParser_parsesTokensUrlsAndJsonWhileRejectingBarcodes() {
        val uuid = "550e8400-e29b-41d4-a716-446655440000"
        assertEquals(uuid, com.example.core.util.QrLoginPayloadParser.parse(uuid)?.token)
        assertEquals(
            "hn_web_987654321",
            com.example.core.util.QrLoginPayloadParser.parse("https://hisabnexa.app/qr-login?token=hn_web_987654321")?.token
        )
        assertEquals(
            uuid,
            com.example.core.util.QrLoginPayloadParser.parse("https://app.hisabnexa.com/login?session_id=$uuid")?.token
        )
        assertEquals(
            uuid,
            com.example.core.util.QrLoginPayloadParser.parse("hisabnexa://qr/$uuid")?.token
        )
        assertEquals(
            "web_sess_abc123",
            com.example.core.util.QrLoginPayloadParser.parse("""{"session_token":"web_sess_abc123","type":"web_login"}""")?.token
        )
        assertEquals(
            "qr_token_xyz99",
            com.example.core.util.QrLoginPayloadParser.parse("""{"token":"qr_token_xyz99"}""")?.token
        )

        // Reject bare product numeric barcodes, blanks, and whitespace strings
        assertNull(com.example.core.util.QrLoginPayloadParser.parse(""))
        assertNull(com.example.core.util.QrLoginPayloadParser.parse("   "))
        assertNull(com.example.core.util.QrLoginPayloadParser.parse("8901234567890"))
        assertNull(com.example.core.util.QrLoginPayloadParser.parse("12345678"))
        assertNull(com.example.core.util.QrLoginPayloadParser.parse("hello world test"))
    }

    @Test
    fun posCartItem_computesEditablePurchaseCostAndProfitAccurately() {
        val product = ProductDto(
            id = "p_edit",
            name = "Redmi Note 14",
            purchasePrice = 18000.0,
            sellingPrice = 22000.0,
            stockQuantity = 10.0
        )
        // Custom edited purchasePrice (19500) and unitPrice (21500) with quantity=2 and discount=500
        val cartItem = com.example.core.model.PosCartItem(
            product = product,
            quantity = 2.0,
            unitPrice = 21500.0,
            purchasePrice = 19500.0,
            discountAmount = 500.0
        )
        assertEquals(42500.0, cartItem.lineTotal, 0.001)
        assertEquals(39000.0, cartItem.lineCost, 0.001)
        assertEquals(3500.0, cartItem.lineProfit, 0.001)

        // Negative profit (loss) when sold below purchase cost
        val lossItem = com.example.core.model.PosCartItem(
            product = product,
            quantity = 1.0,
            unitPrice = 17000.0,
            purchasePrice = 19500.0,
            discountAmount = 0.0
        )
        assertEquals(17000.0, lossItem.lineTotal, 0.001)
        assertEquals(19500.0, lossItem.lineCost, 0.001)
        assertEquals(-2500.0, lossItem.lineProfit, 0.001)
    }

    @Test
    fun financeMetricsHelper_formatsAndDetectsProfitAndLossCategoriesCleanly() {
        val formattedLossBn = com.example.core.util.FinanceMetricsHelper.formatLossCategory("পণ্য নষ্ট", "bn")
        assertEquals("লস: পণ্য নষ্ট", formattedLossBn)
        assertTrue(com.example.core.util.FinanceMetricsHelper.isLossExpenseCategory(formattedLossBn))
        assertEquals("পণ্য নষ্ট", com.example.core.util.FinanceMetricsHelper.stripLossPrefix(formattedLossBn))

        val formattedLossEn = com.example.core.util.FinanceMetricsHelper.formatLossCategory("Damaged", "en")
        assertEquals("Loss: Damaged", formattedLossEn)
        assertTrue(com.example.core.util.FinanceMetricsHelper.isLossExpenseCategory(formattedLossEn))
        assertEquals("Damaged", com.example.core.util.FinanceMetricsHelper.stripLossPrefix(formattedLossEn))

        assertFalse(com.example.core.util.FinanceMetricsHelper.isLossExpenseCategory("দোকান ভাড়া"))
        assertFalse(com.example.core.util.FinanceMetricsHelper.isLossExpenseCategory("Shop Rent"))

        val formattedProfitBn = com.example.core.util.FinanceMetricsHelper.formatProfitCategory("কমিশন", "bn")
        assertEquals("লাভ: কমিশন", formattedProfitBn)
        assertTrue(com.example.core.util.FinanceMetricsHelper.isProfitIncomeCategory(formattedProfitBn))
        assertEquals("কমিশন", com.example.core.util.FinanceMetricsHelper.stripProfitPrefix(formattedProfitBn))

        val formattedProfitEn = com.example.core.util.FinanceMetricsHelper.formatProfitCategory("Bonus", "en")
        assertEquals("Profit: Bonus", formattedProfitEn)
        assertTrue(com.example.core.util.FinanceMetricsHelper.isProfitIncomeCategory(formattedProfitEn))
        assertEquals("Bonus", com.example.core.util.FinanceMetricsHelper.stripProfitPrefix(formattedProfitEn))
    }

    @Test
    fun stockSyncUtils_deduplicatesPagedMergesAndPreservesTailOnFreshHead() {
        val p1Old = ProductDto(id = "p1", name = "A", stockQuantity = 5.0)
        val p2 = ProductDto(id = "p2", name = "B", stockQuantity = 3.0)
        val p1New = ProductDto(id = "p1", name = "A", stockQuantity = 12.0)
        val p3 = ProductDto(id = "p3", name = "C", stockQuantity = 7.0)

        val mergedPage = com.example.core.util.StockSyncUtils.mergePagedById(
            existing = listOf(p1Old, p2),
            incoming = listOf(p1New, p3),
            idSelector = { it.id }
        )
        assertEquals(3, mergedPage.size)
        assertEquals(12.0, mergedPage.first { it.id == "p1" }.stockQuantity, 0.001)
        assertEquals(listOf("p1", "p2", "p3"), mergedPage.map { it.id })

        val headMerged = com.example.core.util.StockSyncUtils.mergeFreshHeadWithLoadedTail(
            freshHead = listOf(p1New, p3),
            existing = listOf(p1Old, p2),
            idSelector = { it.id }
        )
        assertEquals(listOf("p1", "p3", "p2"), headMerged.map { it.id })
        assertEquals(12.0, headMerged.first { it.id == "p1" }.stockQuantity, 0.001)

        assertTrue(com.example.core.util.StockSyncUtils.hasMoreFromPage(50, 50))
        assertFalse(com.example.core.util.StockSyncUtils.hasMoreFromPage(49, 50))
    }

    @Test
    fun stockSyncUtils_calculatesAvailableStockFromMovementsAccurately() {
        val movements = listOf(
            StockMovementDto(id = "m1", movementType = "purchase", quantityDelta = 10.0),
            StockMovementDto(id = "m2", movementType = "sale", quantityDelta = -4.0),
            StockMovementDto(id = "m3", movementType = "sale_return", quantityDelta = 2.0),
            StockMovementDto(id = "m4", movementType = "damaged", quantityDelta = 1.0), // abs subtracted
            StockMovementDto(id = "m5", movementType = "purchase_return", quantityDelta = -2.0),
            StockMovementDto(id = "m6", movementType = "adjustment", quantityDelta = -1.0)
        )
        // opening 5 + 10 - 4 + 2 - 1 - 2 - 1 = 9
        val balance = com.example.core.util.StockSyncUtils.calculateAvailableStock(5.0, movements)
        assertEquals(9.0, balance, 0.001)

        // Never returns negative when oversold
        val clamped = com.example.core.util.StockSyncUtils.calculateAvailableStock(
            openingStock = 2.0,
            movements = listOf(StockMovementDto(id = "m7", movementType = "sale", quantityDelta = -10.0))
        )
        assertEquals(0.0, clamped, 0.001)
    }

    @Test
    fun stockSyncUtils_resolvesEditedPurchasePriceByPermission() {
        // Authorized user updates purchase price cleanly
        assertEquals(
            16500.0,
            com.example.core.util.StockSyncUtils.resolveEditedPurchasePrice(
                canEditCost = true,
                newInputCost = 16500.0,
                existingCost = 15000.0
            ),
            0.001
        )
        // Restricted user preserves existing cost instead of zeroing it
        assertEquals(
            15000.0,
            com.example.core.util.StockSyncUtils.resolveEditedPurchasePrice(
                canEditCost = false,
                newInputCost = 0.0,
                existingCost = 15000.0
            ),
            0.001
        )
    }
}
