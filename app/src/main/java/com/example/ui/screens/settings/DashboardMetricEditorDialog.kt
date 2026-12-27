package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.config.DashboardMetricOverride
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.core.util.FinanceMetricsHelper
import com.example.core.util.PurchaseMetricsCalculator
import com.example.core.util.StockSyncUtils
import com.example.ui.screens.dashboard.EditableMetricTarget
import com.example.ui.screens.dashboard.PinProtectedMetricEditDialog
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.viewmodel.HisabNexaUiState
import com.example.ui.viewmodel.HisabNexaViewModel

private data class SettingsMetricOption(
    val target: EditableMetricTarget,
    val groupLabel: String,
    val icon: ImageVector,
    val accent: Color
)

/**
 * Full PIN-protected Dashboard Metric Editor moved entirely inside Settings.
 * Keeps the Home/Dashboard cards completely free of pencil/edit icons while allowing
 * authorized users to tap any metric here, adjust its value, and confirm via PIN.
 */
@Composable
fun DashboardMetricEditorDialog(
    vm: HisabNexaViewModel,
    state: HisabNexaUiState,
    metricOverrides: Map<String, DashboardMetricOverride>,
    languageCode: String,
    onDismiss: () -> Unit
) {
    val isBn = languageCode == "bn"
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentInk = if (isDark) SkyBlue else PrimaryBlue
    val headingInk = if (isDark) SkyBlue else DeepNavy

    var selectedTarget by remember { mutableStateOf<EditableMetricTarget?>(null) }

    val options = remember(state, metricOverrides, languageCode) {
        val todayKey = DateUtils.todayKey()
        val uniqueSales = state.sales.distinctBy { it.id }
        val uniquePurchases = state.purchases.distinctBy { it.id }
        val uniqueExpenses = state.expenses.distinctBy { it.id }
        val uniqueIncome = state.incomeList.distinctBy { it.id }
        val uniqueMovements = state.stockMovements.distinctBy { it.id }
        val realProducts = state.products.distinctBy { it.id }.filterNot {
            it.sku.equals("HN-SYS-MANUAL-SALE", ignoreCase = true) ||
                it.status.equals("inactive", ignoreCase = true)
        }
        val latestCostMap = StockSyncUtils.latestVoucherUnitCostByProduct(
            stockVouchers = state.stockVouchers,
            deletedVoucherIds = state.deletedVoucherIds
        )
        val totalStockValue = realProducts.sumOf { prod ->
            val unitCost = prod.purchasePrice?.takeIf { it > 0.0 }
                ?: latestCostMap[prod.id]
                ?: 0.0
            if (state.capabilities.canViewPurchasePrice) {
                (prod.stockQuantity.coerceAtLeast(0.0) * unitCost).coerceAtLeast(0.0)
            } else {
                (prod.stockQuantity.coerceAtLeast(0.0) * prod.sellingPrice).coerceAtLeast(0.0)
            }
        }
        val purchaseTotals = PurchaseMetricsCalculator.computeTotals(
            purchases = uniquePurchases,
            stockVouchers = state.stockVouchers,
            stockMovements = uniqueMovements,
            products = realProducts,
            targetDateKey = todayKey,
            deletedVoucherIds = state.deletedVoucherIds
        )

        val daySales = uniqueSales.filter { DateUtils.isSameLocalDate(it.createdAt, todayKey) }
        val monthSales = uniqueSales.filter { DateUtils.isSameLocalMonth(it.createdAt, todayKey) }
        val yearSales = uniqueSales.filter { DateUtils.isSameLocalYear(it.createdAt, todayKey) }

        val dayIncome = uniqueIncome.filter { it.incomeDate == todayKey }.sumOf { it.amount }
        val monthIncome = uniqueIncome.filter { DateUtils.isSameLocalMonth(it.incomeDate, todayKey) }.sumOf { it.amount }
        val yearIncome = uniqueIncome.filter { DateUtils.isSameLocalYear(it.incomeDate, todayKey) }.sumOf { it.amount }

        val dayManualLoss = uniqueExpenses.filter { FinanceMetricsHelper.isLossExpenseCategory(it.category) && it.expenseDate == todayKey }.sumOf { it.amount }
        val monthManualLoss = uniqueExpenses.filter { FinanceMetricsHelper.isLossExpenseCategory(it.category) && DateUtils.isSameLocalMonth(it.expenseDate, todayKey) }.sumOf { it.amount }
        val yearManualLoss = uniqueExpenses.filter { FinanceMetricsHelper.isLossExpenseCategory(it.category) && DateUtils.isSameLocalYear(it.expenseDate, todayKey) }.sumOf { it.amount }

        val dayProfit = daySales.sumOf { FinanceMetricsHelper.effectiveSaleProfit(it).coerceAtLeast(0.0) } + dayIncome
        val monthProfit = monthSales.sumOf { FinanceMetricsHelper.effectiveSaleProfit(it).coerceAtLeast(0.0) } + monthIncome
        val yearProfit = yearSales.sumOf { FinanceMetricsHelper.effectiveSaleProfit(it).coerceAtLeast(0.0) } + yearIncome

        val dayLoss = dayManualLoss + daySales.sumOf { (-FinanceMetricsHelper.effectiveSaleProfit(it)).coerceAtLeast(0.0) }
        val monthLoss = monthManualLoss + monthSales.sumOf { (-FinanceMetricsHelper.effectiveSaleProfit(it)).coerceAtLeast(0.0) }
        val yearLoss = yearManualLoss + yearSales.sumOf { (-FinanceMetricsHelper.effectiveSaleProfit(it)).coerceAtLeast(0.0) }

        val realItemCountLabel = DateUtils.localizeDigits(realProducts.size.toString(), languageCode)
        val realStockQtyLabel = StockSyncUtils.formatQuantity(realProducts.sumOf { it.stockQuantity.coerceAtLeast(0.0) }, languageCode)
        val defaultStockItemsText = if (isBn) "$realItemCountLabel আইটেম • $realStockQtyLabel পিস" else "$realItemCountLabel items • $realStockQtyLabel pcs"

        fun currencyOption(
            key: String,
            label: String,
            group: String,
            liveVal: Double,
            icon: ImageVector,
            color: Color
        ): SettingsMetricOption {
            val ov = metricOverrides[key]
            val resolved = ov?.numericValue ?: liveVal
            return SettingsMetricOption(
                target = EditableMetricTarget(
                    key = key,
                    label = label,
                    currentDisplayValue = CurrencyFormatter.bdtLocalized(resolved, languageCode),
                    initialNumericValue = resolved,
                    isCurrency = true,
                    hasActiveOverride = ov != null
                ),
                groupLabel = group,
                icon = icon,
                accent = color
            )
        }

        val stockItemsOv = metricOverrides["kpi_month_stock_items"]
        val stockItemsText = stockItemsOv?.customText?.takeIf { it.isNotBlank() } ?: defaultStockItemsText

        listOf(
            // Daily Hero Card
            currencyOption("hero_day_sales", if (isBn) "আজকের বিক্রি" else "Today's Sales", if (isBn) "দৈনিক" else "Daily", daySales.sumOf { it.grandTotal }, Icons.Rounded.PointOfSale, Color(0xFF2563EB)),
            currencyOption("hero_day_purchase", if (isBn) "আজকের ক্রয়" else "Today's Purchase", if (isBn) "দৈনিক" else "Daily", purchaseTotals.day, Icons.Rounded.ShoppingBag, Color(0xFFEA580C)),
            currencyOption("hero_day_profit", if (isBn) "আজকের লাভ" else "Today's Profit", if (isBn) "দৈনিক" else "Daily", dayProfit, Icons.Rounded.TrendingUp, Color(0xFF16A34A)),
            currencyOption("hero_day_loss", if (isBn) "আজকের লস" else "Today's Loss", if (isBn) "দৈনিক" else "Daily", dayLoss, Icons.Rounded.TrendingDown, Color(0xFFDC2626)),

            // Stock Valuation
            currencyOption("hero_stock_value", if (isBn) "মোট স্টকের মূল্য (হিরো কার্ড)" else "Total Stock Value (Hero)", if (isBn) "স্টক" else "Stock", totalStockValue, Icons.Rounded.Inventory2, Color(0xFF0D9488)),

            // Monthly Hero + KPI Tiles
            currencyOption("kpi_month_sales", if (isBn) "এই মাসের মোট বিক্রি (KPI)" else "This Month Total Sales (KPI)", if (isBn) "মাসিক" else "Monthly", monthSales.sumOf { it.grandTotal }, Icons.Rounded.PointOfSale, Color(0xFF2563EB)),
            currencyOption("kpi_month_purchase", if (isBn) "এই মাসের মোট ক্রয় (KPI)" else "This Month Total Purchase (KPI)", if (isBn) "মাসিক" else "Monthly", purchaseTotals.month, Icons.Rounded.ShoppingBag, Color(0xFFEA580C)),
            currencyOption("kpi_month_stock_value", if (isBn) "মোট স্টক মূল্য (KPI)" else "Total Stock Value (KPI)", if (isBn) "মাসিক" else "Monthly", totalStockValue, Icons.Rounded.Inventory2, Color(0xFF0D9488)),
            SettingsMetricOption(
                target = EditableMetricTarget(
                    key = "kpi_month_stock_items",
                    label = if (isBn) "এই মাসের স্টক পণ্য (KPI)" else "This Month Stock Items (KPI)",
                    currentDisplayValue = stockItemsText,
                    initialNumericValue = null,
                    isCurrency = false,
                    hasActiveOverride = stockItemsOv != null,
                    initialCustomText = stockItemsText
                ),
                groupLabel = if (isBn) "মাসিক" else "Monthly",
                icon = Icons.Rounded.Storefront,
                accent = Color(0xFF4F46E5)
            ),
            currencyOption("kpi_month_profit", if (isBn) "এই মাসের লাভ (KPI)" else "This Month Profit (KPI)", if (isBn) "মাসিক" else "Monthly", monthProfit, Icons.Rounded.TrendingUp, Color(0xFF16A34A)),
            currencyOption("kpi_month_loss", if (isBn) "এই মাসের লস (KPI)" else "This Month Loss (KPI)", if (isBn) "মাসিক" else "Monthly", monthLoss, Icons.Rounded.TrendingDown, Color(0xFFDC2626)),

            // Hero Monthly Tab
            currencyOption("hero_month_sales", if (isBn) "বিক্রি (মাসিক ট্যাব)" else "Sales (Monthly Tab)", if (isBn) "হিরো মাসিক" else "Hero Monthly", monthSales.sumOf { it.grandTotal }, Icons.Rounded.PointOfSale, Color(0xFF2563EB)),
            currencyOption("hero_month_purchase", if (isBn) "ক্রয় (মাসিক ট্যাব)" else "Purchase (Monthly Tab)", if (isBn) "হিরো মাসিক" else "Hero Monthly", purchaseTotals.month, Icons.Rounded.ShoppingBag, Color(0xFFEA580C)),
            currencyOption("hero_month_profit", if (isBn) "লাভ (মাসিক ট্যাব)" else "Profit (Monthly Tab)", if (isBn) "হিরো মাসিক" else "Hero Monthly", monthProfit, Icons.Rounded.TrendingUp, Color(0xFF16A34A)),
            currencyOption("hero_month_loss", if (isBn) "লস (মাসিক ট্যাব)" else "Loss (Monthly Tab)", if (isBn) "হিরো মাসিক" else "Hero Monthly", monthLoss, Icons.Rounded.TrendingDown, Color(0xFFDC2626)),

            // Hero Yearly Tab
            currencyOption("hero_year_sales", if (isBn) "বিক্রি (বার্ষিক ট্যাব)" else "Sales (Yearly Tab)", if (isBn) "হিরো বার্ষিক" else "Hero Yearly", yearSales.sumOf { it.grandTotal }, Icons.Rounded.PointOfSale, Color(0xFF2563EB)),
            currencyOption("hero_year_purchase", if (isBn) "ক্রয় (বার্ষিক ট্যাব)" else "Purchase (Yearly Tab)", if (isBn) "হিরো বার্ষিক" else "Hero Yearly", purchaseTotals.year, Icons.Rounded.ShoppingBag, Color(0xFFEA580C)),
            currencyOption("hero_year_profit", if (isBn) "লাভ (বার্ষিক ট্যাব)" else "Profit (Yearly Tab)", if (isBn) "হিরো বার্ষিক" else "Hero Yearly", yearProfit, Icons.Rounded.TrendingUp, Color(0xFF16A34A)),
            currencyOption("hero_year_loss", if (isBn) "লস (বার্ষিক ট্যাব)" else "Loss (Yearly Tab)", if (isBn) "হিরো বার্ষিক" else "Hero Yearly", yearLoss, Icons.Rounded.TrendingDown, Color(0xFFDC2626))
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accentInk.copy(alpha = 0.25f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            tint = accentInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "হোম ড্যাশবোর্ডের সংখ্যা এডিট" else "Edit Dashboard Numbers",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = headingInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isBn) {
                                "যেকোনোটিতে ট্যাপ করে এডিট করুন — সেভ করার সময় পিন কোড চাইবে"
                            } else {
                                "Tap any item to edit — PIN required before saving"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(options, key = { it.target.key }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (item.target.hasActiveOverride) {
                                PrimaryBlue.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (item.target.hasActiveOverride) {
                                    accentInk.copy(alpha = 0.42f)
                                } else {
                                    accentInk.copy(alpha = 0.14f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTarget = item.target }
                                .testTag("settings_metric_row_${item.target.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(item.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = item.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.target.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = headingInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.target.currentDisplayValue,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = item.accent,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (item.target.hasActiveOverride) {
                                                Color(0xFFF59E0B).copy(alpha = 0.18f)
                                            } else {
                                                Color(0xFF10B981).copy(alpha = 0.14f)
                                            }
                                        ) {
                                            Text(
                                                text = if (item.target.hasActiveOverride) {
                                                    if (isBn) "কাস্টম" else "Edited"
                                                } else {
                                                    if (isBn) "লাইভ" else "Live"
                                                },
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (item.target.hasActiveOverride) Color(0xFFB45309) else Color(0xFF047857),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = accentInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = if (isBn) "বন্ধ করুন" else "Close",
                            fontWeight = FontWeight.Bold,
                            color = accentInk
                        )
                    }
                }
            }
        }
    }

    selectedTarget?.let { target ->
        PinProtectedMetricEditDialog(
            target = target,
            isBn = isBn,
            hasPasswordCheck = { vm.hasAdjustmentPassword() },
            onSetupPassword = { newPin -> vm.setAdjustmentPassword(newPin) },
            onVerifyPassword = { pin -> vm.verifyAdjustmentPassword(pin) },
            onSaveOverride = { num, txt -> vm.saveDashboardMetricOverride(target.key, num, txt) },
            onClearOverride = { vm.clearDashboardMetricOverride(target.key) },
            onDismiss = { selectedTarget = null }
        )
    }
}
