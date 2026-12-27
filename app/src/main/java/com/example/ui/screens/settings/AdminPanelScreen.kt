package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.BusinessDto
import com.example.core.model.ProfileDto
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.core.util.L10n
import com.example.ui.components.ShopLogoImage
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.HisabNexaUiState
import com.example.ui.viewmodel.HisabNexaViewModel

@Composable
fun AdminPanelScreen(
    vm: HisabNexaViewModel,
    state: HisabNexaUiState,
    languageCode: String = "bn",
    onLogout: () -> Unit = { vm.logout() }
) {
    val t = L10n.of(languageCode)
    val isBn = languageCode == "bn"
    val userPrefs by vm.userPrefs.collectAsState()
    val palette = remember(userPrefs.isDarkMode) { AdminPalette(userPrefs.isDarkMode) }

    if (state.profile?.systemRole != "super_admin") {
        Box(
            modifier = Modifier.fillMaxSize().background(palette.bg).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (isBn) "অ্যাক্সেস অনুমোদিত নয়: সুপার অ্যাডমিন প্রয়োজন।" else "Access denied: authorized Super Admin required.",
                    color = ErrorRed,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(onClick = onLogout) { Text(t.logout) }
            }
        }
        return
    }

    LaunchedEffect(Unit) {
        vm.startAdminPolling()
        vm.refreshSuperAdminData(silent = true)
    }

    val context = LocalContext.current
    val defaultApkLabel = if (isBn) "এটি হিসাব নেক্সার APK ফাইল" else "HisabNexa Android APK file"
    val savedApkUrl = state.appSettings.effectiveApkDownloadUrl
    val savedApkLabel = state.appSettings.effectiveApkDownloadLabel

    var adminTab by remember { mutableIntStateOf(0) } // 0=Dashboard, 1=Inbox, 2=APK Link, 3=Settings, 4=Logs
    var statusFilter by remember { mutableStateOf<String?>(null) } // null = clean overview; non-null = filtered client list
    var searchQuery by remember { mutableStateOf("") }
    var selectedBizId by remember { mutableStateOf<String?>(null) }
    var rejectTarget by remember { mutableStateOf<BusinessDto?>(null) }
    var approveTarget by remember { mutableStateOf<Pair<BusinessDto, String>?>(null) }
    var noticeTarget by remember { mutableStateOf<Pair<BusinessDto?, ProfileDto?>?>(null) }
    var showBroadcastNotice by remember { mutableStateOf(false) }
    var resetPwdTarget by remember { mutableStateOf<Pair<BusinessDto, ProfileDto>?>(null) }
    var deleteTarget by remember { mutableStateOf<BusinessDto?>(null) }
    var showDeleteApkConfirm by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var apkUrlInput by remember { mutableStateOf(savedApkUrl) }
    var apkLabelInput by remember { mutableStateOf(savedApkLabel.ifBlank { defaultApkLabel }) }
    var apkDirty by remember { mutableStateOf(false) }

    LaunchedEffect(savedApkUrl, savedApkLabel) {
        if (!apkDirty) {
            apkUrlInput = savedApkUrl
            apkLabelInput = savedApkLabel.ifBlank { defaultApkLabel }
        }
    }

    LaunchedEffect(adminTab) {
        if (adminTab == 2) {
            vm.verifyPublicApkLink()
        }
    }

    // Pressing Android Back from a filtered client list returns to the Dashboard Overview
    BackHandler(enabled = adminTab == 0 && statusFilter != null) {
        statusFilter = null
        searchQuery = ""
    }

    val businesses = state.adminBusinesses
    val profilesById = remember(state.adminProfiles) { state.adminProfiles.associateBy { it.id } }
    val pendingReqCount = state.subscriptionRequests.count { it.status == "pending" || it.status == "processing" }
    val inboxCount = pendingReqCount + state.adminNotifications.count { it.type == "subscription_inquiry" && !it.isRead }
    val totalDataBytes = remember(state.adminClientMetrics) { state.adminClientMetrics.values.sumOf { it.estimatedBytes } }
    val defaultMonths = state.appSettings.subscriptionDurationMonths.coerceAtLeast(1)

    val filteredBusinesses = remember(businesses, statusFilter, searchQuery, profilesById) {
        val filter = statusFilter ?: return@remember emptyList()
        val q = searchQuery.trim().lowercase()
        businesses.filter { biz ->
            val matchStatus = when (filter) {
                "all" -> true
                "pending" -> biz.subscriptionStatus == "pending" || biz.subscriptionStatus == "processing"
                "active" -> biz.subscriptionStatus == "active"
                "blocked" -> biz.subscriptionStatus == "suspended"
                "rejected" -> biz.subscriptionStatus == "rejected" || biz.subscriptionStatus == "expired"
                "new_month" -> isCreatedInCurrentMonth(biz.createdAt)
                "new_7d" -> isCreatedInLastDays(biz.createdAt, 7L)
                "expiring_soon" -> isExpiringSoonBusiness(biz, 30L)
                "expired" -> isExpiredBusiness(biz)
                else -> true
            }
            val owner = profilesById[biz.ownerId]
            val matchQuery = q.isBlank() ||
                biz.name.lowercase().contains(q) ||
                biz.phone.lowercase().contains(q) ||
                owner?.fullName?.lowercase()?.contains(q) == true ||
                owner?.mobileNumber?.lowercase()?.contains(q) == true ||
                owner?.email?.lowercase()?.contains(q) == true
            matchStatus && matchQuery
        }
    }

    val selectedBiz = remember(selectedBizId, businesses) {
        selectedBizId?.let { id -> businesses.firstOrNull { it.id == id } }
    }

    val filterTitle = remember(statusFilter, isBn) {
        when (statusFilter) {
            "pending" -> if (isBn) "পেন্ডিং ক্লায়েন্ট" else "Pending Clients"
            "active" -> if (isBn) "অ্যাক্টিভ ক্লায়েন্ট" else "Active Clients"
            "blocked" -> if (isBn) "ব্লক করা ক্লায়েন্ট" else "Blocked Clients"
            "rejected" -> if (isBn) "রিজেক্ট / এক্সপায়ার্ড" else "Rejected / Expired"
            "new_month" -> if (isBn) "এই মাসে নতুন" else "New This Month"
            "new_7d" -> if (isBn) "গত ৭ দিনে নতুন" else "New Last 7 Days"
            "expiring_soon" -> if (isBn) "শীঘ্রই মেয়াদ শেষ (৩০ দিন)" else "Expiring Soon (30d)"
            "expired" -> if (isBn) "মেয়াদোত্তীর্ণ ক্লায়েন্ট" else "Expired Clients"
            else -> if (isBn) "সব ক্লায়েন্ট" else "All Clients"
        }
    }

    Scaffold(
        containerColor = palette.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(palette.surface)) {
                HorizontalDivider(thickness = 1.dp, color = palette.border)
                NavigationBar(
                    containerColor = palette.surface,
                    tonalElevation = 0.dp,
                    windowInsets = NavigationBarDefaults.windowInsets
                ) {
                    val navItems = listOf(
                        Triple(0, Icons.Rounded.Dashboard, if (isBn) "ড্যাশবোর্ড" else "Home"),
                        Triple(1, Icons.Rounded.Inbox, if (isBn) "ইনবক্স" else "Inbox"),
                        Triple(2, Icons.Rounded.Android, if (isBn) "APK" else "APK"),
                        Triple(3, Icons.Rounded.Settings, if (isBn) "সেটিংস" else "Settings"),
                        Triple(4, Icons.Rounded.History, if (isBn) "লগ" else "Logs")
                    )
                    navItems.forEach { (index, icon, label) ->
                        val selected = adminTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (index == 0 && adminTab == 0 && statusFilter != null) {
                                    statusFilter = null
                                    searchQuery = ""
                                } else {
                                    adminTab = index
                                }
                            },
                            icon = {
                                when {
                                    index == 1 && inboxCount > 0 -> {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = ErrorRed,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(
                                                        text = if (inboxCount > 99) "99+" else "$inboxCount",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    }
                                    index == 2 && savedApkUrl.isNotBlank() -> {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = SuccessGreen,
                                                    modifier = Modifier.size(8.dp)
                                                )
                                            }
                                        ) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    }
                                    else -> Icon(icon, contentDescription = label)
                                }
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.pillText,
                                selectedTextColor = palette.ink,
                                indicatorColor = palette.pillBg,
                                unselectedIconColor = palette.inkMuted,
                                unselectedTextColor = palette.inkMuted
                            ),
                            modifier = Modifier.testTag("admin_nav_$index")
                        )
                    }
                }
            }
        }
    ) { scaffoldPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(scaffoldPadding)
            .background(palette.bg)
    ) {
        // Compact Top Database Summary & Quick Action Bar (Logout moved inside Settings)
        Surface(
            color = palette.surface,
            border = BorderStroke(0.5.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isBn) "ডাটাবেজ: ${formatDataBytes(totalDataBytes)} • ${state.adminProfiles.size} ইউজার"
                        else "Database: ${formatDataBytes(totalDataBytes)} • ${state.adminProfiles.size} users",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.refreshSuperAdminData() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = palette.ink, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showBroadcastNotice = true }) {
                        Icon(Icons.Rounded.Campaign, contentDescription = "Notice", tint = ErrorRed, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        if (state.isBusy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = palette.ink,
                trackColor = palette.border
            )
        }

        when (adminTab) {
            0 -> {
                if (statusFilter == null) {
                    AdminDashboardOverviewContent(
                        businesses = businesses,
                        profilesById = profilesById,
                        profilesCount = state.adminProfiles.size,
                        metricsMap = state.adminClientMetrics,
                        inboxCount = inboxCount,
                        defaultMonths = defaultMonths,
                        palette = palette,
                        isBn = isBn,
                        onOpenFilter = { filterKey ->
                            statusFilter = filterKey
                            searchQuery = ""
                        },
                        onOpenInbox = { adminTab = 1 },
                        onOpenClientDetail = { biz -> selectedBizId = biz.id }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Back to Dashboard Overview Header
                        item {
                            Surface(
                                color = palette.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                statusFilter = null
                                                searchQuery = ""
                                            },
                                            modifier = Modifier.testTag("admin_back_to_dashboard")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = if (isBn) "ফিরে যান" else "Back",
                                                tint = palette.ink
                                            )
                                        }
                                        Text(
                                            text = "$filterTitle (${filteredBusinesses.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            statusFilter = null
                                            searchQuery = ""
                                        }
                                    ) {
                                        Text(
                                            if (isBn) "ওভারভিউ" else "Overview",
                                            color = palette.inkMuted,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Search Bar
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.inkMuted) },
                                trailingIcon = if (searchQuery.isNotBlank()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.inkMuted)
                                        }
                                    }
                                } else null,
                                placeholder = {
                                    Text(
                                        if (isBn) "নাম, দোকান বা ফোন নাম্বার খুঁজুন..." else "Search shop, owner, phone...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.ink,
                                    unfocusedBorderColor = palette.border,
                                    focusedContainerColor = palette.surface,
                                    unfocusedContainerColor = palette.surface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (filteredBusinesses.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = palette.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(36.dp))
                                        Text(
                                            if (isBn) "এই ক্যাটাগরিতে কোনো একাউন্ট পাওয়া যায়নি।" else "No accounts match this filter.",
                                            color = palette.inkMuted,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredBusinesses, key = { it.id }) { biz ->
                                val owner = profilesById[biz.ownerId]
                                val metrics = state.adminClientMetrics[biz.id]
                                AdminClientRowCard(
                                    biz = biz,
                                    owner = owner,
                                    dataBytes = metrics?.estimatedBytes,
                                    salesCount = metrics?.salesCount,
                                    productsCount = metrics?.productsCount,
                                    activeRecent = isRecentlyActive(metrics?.lastActiveAt ?: biz.createdAt),
                                    defaultMonths = defaultMonths,
                                    logoVersion = state.logoVersion,
                                    palette = palette,
                                    isBn = isBn,
                                    onClick = { selectedBizId = biz.id },
                                    onQuickApprove = {
                                        approveTarget = biz to "approve"
                                    },
                                    onDelete = { deleteTarget = biz }
                                )
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(
                        onClick = { showBroadcastNotice = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isBn) "সব ইউজারকে নোটিস পপআপ পাঠান" else "Broadcast Red Notice Popup to All",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item {
                    Text(
                        if (isBn) "সাবস্ক্রিপশন ও রিনিউয়াল অনুরোধ (${state.subscriptionRequests.size})"
                        else "Requests & Renewal Inquiries (${state.subscriptionRequests.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.ink
                    )
                }

                if (state.subscriptionRequests.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Text(
                                text = if (isBn) "ইনবক্সে এখনো কোনো অনুরোধ নেই।" else "Inbox is empty.",
                                color = palette.inkMuted,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(state.subscriptionRequests, key = { it.id }) { req ->
                        val biz = businesses.firstOrNull { it.id == req.businessId }
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (biz != null) selectedBizId = biz.id
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            biz?.name ?: if (isBn) "অজানা দোকান" else "Unknown Shop",
                                            fontWeight = FontWeight.Bold,
                                            color = palette.ink
                                        )
                                        Text(
                                            "${req.senderNumber} • ${CurrencyFormatter.bdt(req.amount)} • ${req.requestType}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkMuted
                                        )
                                        if (req.transactionId.isNotBlank()) {
                                            Text(req.transactionId, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                        }
                                    }
                                    val c = statusBadgeColor(req.status)
                                    Surface(color = c.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                                        Text(
                                            statusLabel(req.status, isBn),
                                            color = c,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (req.status != "approved") {
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (biz != null) {
                                                    approveTarget = biz to "approve"
                                                } else {
                                                    vm.adminReviewSubscription(req.id, "approve")
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                                            modifier = Modifier.heightIn(min = 42.dp)
                                        ) {
                                            Text(if (isBn) "অ্যাপ্রুভ" else "Approve", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(onClick = { vm.adminReviewSubscription(req.id, "reject", "Rejected by admin") }) {
                                            Text(if (isBn) "রিজেক্ট" else "Reject", color = ErrorRed)
                                        }
                                        OutlinedButton(onClick = { vm.adminReviewSubscription(req.id, "suspend") }) {
                                            Text(if (isBn) "ব্লক" else "Block", color = ErrorRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.adminNotifications.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            if (isBn) "সাম্প্রতিক নোটিস ও বার্তা" else "Recent Notices & Activity",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.ink
                        )
                    }
                    items(state.adminNotifications.take(30), key = { it.id }) { n ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (n.type == "admin_notice") ErrorRed.copy(alpha = 0.4f) else palette.border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(n.title, fontWeight = FontWeight.Bold, color = palette.ink, modifier = Modifier.weight(1f))
                                    Text(DateUtils.shortDate(n.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                }
                                Text(n.message, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                            }
                        }
                    }
                }
            }

            2 -> {
                val hasSavedLink = savedApkUrl.isNotBlank()
                val previewUrl = apkUrlInput.trim().ifBlank { savedApkUrl }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        color = palette.surfaceAlt,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Android,
                                                contentDescription = null,
                                                tint = if (hasSavedLink) SuccessGreen else palette.ink,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isBn) "APK ডাউনলোড লিংক (Google Drive)" else "APK Download Link (Google Drive)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.ink
                                        )
                                        Text(
                                            text = if (hasSavedLink) {
                                                if (isBn) "ওয়েব পেজের ডাউনলোড বাটনের সাথে যুক্ত" else "Saved in Supabase app_settings"
                                            } else {
                                                if (isBn) "এখনো কোনো APK লিংক সেট করা হয়নি" else "No APK link set yet"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkMuted
                                        )
                                    }
                                    Surface(
                                        color = if (hasSavedLink) SuccessGreen.copy(alpha = 0.14f) else palette.surfaceAlt,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(
                                            0.5.dp,
                                            if (hasSavedLink) SuccessGreen.copy(alpha = 0.45f) else palette.border
                                        )
                                    ) {
                                        Text(
                                            text = if (hasSavedLink) {
                                                if (isBn) "যুক্ত" else "Linked"
                                            } else {
                                                if (isBn) "সেট নেই" else "Not set"
                                            },
                                            color = if (hasSavedLink) SuccessGreen else palette.inkMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (isBn) {
                                        "Google Drive-এ APK ফাইল আপলোড করে 'Anyone with the link' দিয়ে শেয়ার লিংক নিচে বসান। সেভ করলে এটি Supabase-এর app_settings টেবিলে আপডেট হবে।"
                                    } else {
                                        "Upload the APK to Google Drive, enable 'Anyone with the link', and paste the share link below to update Supabase app_settings."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )

                                OutlinedTextField(
                                    value = apkUrlInput,
                                    onValueChange = {
                                        apkUrlInput = it
                                        apkDirty = true
                                    },
                                    singleLine = true,
                                    label = {
                                        Text(if (isBn) "Google Drive APK লিংক (https://...)" else "Google Drive APK Link (https://...)")
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = palette.inkMuted)
                                    },
                                    trailingIcon = if (apkUrlInput.isNotBlank()) {
                                        {
                                            IconButton(onClick = {
                                                apkUrlInput = ""
                                                apkDirty = true
                                            }) {
                                                Icon(Icons.Rounded.Close, contentDescription = if (isBn) "মুছুন" else "Clear", tint = palette.inkMuted)
                                            }
                                        }
                                    } else null,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.ink,
                                        unfocusedBorderColor = palette.border,
                                        focusedContainerColor = palette.bg,
                                        unfocusedContainerColor = palette.bg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_apk_link_input")
                                )

                                OutlinedTextField(
                                    value = apkLabelInput,
                                    onValueChange = {
                                        apkLabelInput = it
                                        apkDirty = true
                                    },
                                    singleLine = true,
                                    label = {
                                        Text(if (isBn) "ডাউনলোড লেখার বিবরণ" else "Download Label / Note")
                                    },
                                    placeholder = {
                                        Text(defaultApkLabel, color = palette.inkMuted)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Description, contentDescription = null, tint = palette.inkMuted)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.ink,
                                        unfocusedBorderColor = palette.border,
                                        focusedContainerColor = palette.bg,
                                        unfocusedContainerColor = palette.bg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_apk_label_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            vm.adminSaveApkDownloadLink(
                                                rawUrl = apkUrlInput,
                                                rawLabel = apkLabelInput,
                                                onSaved = { apkDirty = false }
                                            )
                                        },
                                        enabled = !state.isSavingApkLink,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.pillBg,
                                            contentColor = palette.pillText
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_save_apk_link_button")
                                    ) {
                                        if (state.isSavingApkLink) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = palette.pillText
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        } else {
                                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            if (isBn) "লিংক সেভ করুন" else "Save Link",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val safeUri = runCatching { Uri.parse(previewUrl) }.getOrNull()
                                            if (safeUri != null && safeUri.scheme?.lowercase() == "https" && !safeUri.host.isNullOrBlank()) {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, safeUri))
                                                }.onFailure {
                                                    vm.showError(if (isBn) "লিংক খোলা যায়নি।" else "Could not open link.")
                                                }
                                            } else {
                                                vm.showError(if (isBn) "আগে সঠিক https:// লিংক দিন।" else "Enter a valid https:// link first.")
                                            }
                                        },
                                        enabled = previewUrl.isNotBlank(),
                                        border = BorderStroke(1.dp, palette.border),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_open_apk_link_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.OpenInNew,
                                            contentDescription = if (isBn) "লিংক টেস্ট করুন" else "Test Link",
                                            tint = palette.ink,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (hasSavedLink) {
                                        OutlinedButton(
                                            onClick = { showDeleteApkConfirm = true },
                                            enabled = !state.isSavingApkLink,
                                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_delete_apk_link_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = if (isBn) "লিংক ডিলিট করুন" else "Delete Link",
                                                tint = ErrorRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (hasSavedLink) {
                        item {
                            Surface(
                                color = palette.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "বর্তমান সেভ করা লিংক" else "Current Saved Link",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = savedApkUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.ink
                                    )
                                    if (savedApkLabel.isNotBlank()) {
                                        Text(
                                            text = savedApkLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Supabase Public-Read (anon) Diagnostic & One-Tap Copy SQL
                    item {
                        val diag = state.publicApkDiagnostic
                        val diagOk = diag.checked && diag.isPublicReadAllowed && diag.hasDedicatedColumns
                        val diagWarn = diag.checked && diag.isPublicReadAllowed && !diag.hasDedicatedColumns
                        val diagBlocked = diag.checked && !diag.isPublicReadAllowed
                        val badgeColor = when {
                            diagOk -> SuccessGreen
                            diagWarn -> WarningAmber
                            diagBlocked -> ErrorRed
                            else -> palette.inkMuted
                        }
                        val badgeText = when {
                            state.isCheckingPublicApk -> if (isBn) "যাচাই হচ্ছে..." else "Checking..."
                            diagOk -> if (isBn) "পাবলিক রিড OK" else "Public Read OK"
                            diagWarn -> if (isBn) "কলাম নেই" else "Missing Columns"
                            diagBlocked -> if (isBn) "পাবলিক রিড ব্লক" else "Read Blocked"
                            else -> if (isBn) "যাচাই হয়নি" else "Not Checked"
                        }
                        val publicUrlFound = diag.publicApkUrl.ifBlank { diag.fallbackLogoUrl }
                        val sqlSnippet = """
ALTER TABLE public.app_settings
  ADD COLUMN IF NOT EXISTS apk_download_url TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS apk_download_label TEXT NOT NULL DEFAULT '';
INSERT INTO public.app_settings (id) VALUES (1) ON CONFLICT (id) DO NOTHING;
GRANT SELECT ON TABLE public.app_settings TO anon;
DROP POLICY IF EXISTS app_settings_read ON public.app_settings;
CREATE POLICY app_settings_read ON public.app_settings FOR SELECT USING (TRUE);
DROP POLICY IF EXISTS app_settings_write ON public.app_settings;
CREATE POLICY app_settings_write ON public.app_settings FOR ALL USING (public.is_super_admin()) WITH CHECK (public.is_super_admin());
NOTIFY pgrst, 'reload schema';
                        """.trimIndent()

                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    diagOk -> SuccessGreen.copy(alpha = 0.45f)
                                    diagWarn -> WarningAmber.copy(alpha = 0.55f)
                                    diagBlocked -> ErrorRed.copy(alpha = 0.55f)
                                    else -> palette.border
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_apk_diagnostic_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (state.isCheckingPublicApk) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = palette.ink
                                            )
                                        } else {
                                            Icon(
                                                imageVector = when {
                                                    diagOk -> Icons.Rounded.VerifiedUser
                                                    diagWarn -> Icons.Rounded.WarningAmber
                                                    diagBlocked -> Icons.Rounded.GppBad
                                                    else -> Icons.Rounded.Public
                                                },
                                                contentDescription = null,
                                                tint = badgeColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isBn) "ওয়েবসাইট পাবলিক রিড যাচাই" else "Website Public-Read Check",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = badgeText,
                                            color = badgeColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (diag.httpCode > 0) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = palette.surfaceAlt,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(0.5.dp, palette.border)
                                        ) {
                                            Text(
                                                text = "HTTP ${diag.httpCode}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                color = palette.ink,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = if (diag.hasDedicatedColumns) {
                                                if (isBn) "কলাম: apk_download_url ✓" else "Columns: apk_download_url ✓"
                                            } else {
                                                if (isBn) "কলাম: apk_download_url পাওয়া যায়নি" else "Columns: missing apk_download_url"
                                            },
                                            fontSize = 11.sp,
                                            color = if (diag.hasDedicatedColumns) SuccessGreen else WarningAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Text(
                                    text = diag.detailMessage.ifBlank {
                                        if (isBn) {
                                            "আপনার ওয়েবসাইট লগইন ছাড়াই (anon) Supabase থেকে Google Drive লিংক পড়তে পারছে কিনা তা যাচাই করুন।"
                                        } else {
                                            "Verify whether your website can read the Google Drive APK link from Supabase without login (anon)."
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )

                                if (publicUrlFound.isNotBlank()) {
                                    Surface(
                                        color = palette.bg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.5.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = if (diag.publicApkUrl.isNotBlank()) {
                                                    if (isBn) "পাবলিকলি পাওয়া লিংক (apk_download_url):" else "Public URL (apk_download_url):"
                                                } else {
                                                    if (isBn) "ফলব্যাক কলামে পাওয়া লিংক (app_logo_url):" else "Fallback URL (app_logo_url):"
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.inkMuted
                                            )
                                            Text(
                                                text = publicUrlFound,
                                                fontSize = 11.sp,
                                                color = palette.ink,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { vm.verifyPublicApkLink() },
                                    enabled = !state.isCheckingPublicApk,
                                    border = BorderStroke(1.dp, palette.border),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_recheck_public_apk_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.ink, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "পুনরায় যাচাই করুন" else "Re-check Public Read",
                                        color = palette.ink,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (!diag.checked || !diag.isPublicReadAllowed || !diag.hasDedicatedColumns) {
                                    HorizontalDivider(color = palette.border)
                                    Text(
                                        text = if (isBn) {
                                            "Supabase SQL Editor-এ নিচের SQL একবার রান করুন, যাতে ওয়েবসাইট সরাসরি পাবলিক লিংক পায়:"
                                        } else {
                                            "Run this SQL once in Supabase SQL Editor so your website reads the public link directly:"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WarningAmber
                                    )
                                    Surface(
                                        color = Color(0xFF0A0A0A),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = sqlSnippet,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            lineHeight = 14.sp,
                                            color = Color(0xFFE5E7EB),
                                            modifier = Modifier
                                                .horizontalScroll(rememberScrollState())
                                                .padding(10.dp)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("Supabase APK SQL", sqlSnippet))
                                            vm.showMessage(
                                                if (isBn) "SQL কপি হয়েছে! Supabase SQL Editor-এ পেস্ট করে Run করুন।"
                                                else "SQL copied! Paste and Run in Supabase SQL Editor."
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.pillBg,
                                            contentColor = palette.pillText
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_copy_apk_sql_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isBn) "SQL কপি করুন" else "Copy SQL",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                var contactPhone by remember(state.appSettings) { mutableStateOf(state.appSettings.contactPhone) }
                var price by remember(state.appSettings) { mutableStateOf(state.appSettings.subscriptionPrice.toInt().toString()) }
                var months by remember(state.appSettings) { mutableStateOf(state.appSettings.subscriptionDurationMonths.toString()) }
                var instructions by remember(state.appSettings) { mutableStateOf(state.appSettings.paymentInstructions) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = palette.ink)
                                    Text(
                                        if (isBn) "যোগাযোগ ও সাবস্ক্রিপশন সেটিংস" else "Contact & Subscription Settings",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.ink
                                    )
                                }
                                Text(
                                    if (isBn) "ইউজার অ্যাপের পেন্ডিং ও রিনিউয়াল পেজে শুধু নিচের ফোন নাম্বার ও ফি-এর পরিমাণ দেখানো হবে।"
                                    else "Only this phone number and fee will be shown to users on the Pending/Renewal screen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                OutlinedTextField(
                                    value = contactPhone,
                                    onValueChange = { contactPhone = it },
                                    label = { Text(if (isBn) "যোগাযোগ ও পেমেন্ট ফোন নাম্বার" else "Contact & Payment Phone") },
                                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("admin_contact_phone_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = price,
                                        onValueChange = { price = it },
                                        label = { Text(if (isBn) "বার্ষিক ফি (৳)" else "Fee (BDT)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("admin_sub_price_input")
                                    )
                                    OutlinedTextField(
                                        value = months,
                                        onValueChange = { months = it },
                                        label = { Text(if (isBn) "মেয়াদ (মাস)" else "Months") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = instructions,
                                    onValueChange = { instructions = it },
                                    label = { Text(if (isBn) "অতিরিক্ত নির্দেশনা / নোটিস লেখা" else "Instructions / Notice") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val parsedPrice = (CurrencyFormatter.parseAmount(price) ?: 1000.0).coerceAtLeast(0.0)
                                        val parsedMonths = (months.trim().toIntOrNull() ?: 12).coerceAtLeast(1)
                                        vm.adminSaveAppSettings(
                                            bkash = contactPhone,
                                            nagad = "",
                                            rocket = "",
                                            price = parsedPrice,
                                            durationMonths = parsedMonths,
                                            instructions = instructions
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.pillBg, contentColor = palette.pillText),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_settings_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(t.save, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Account & Logout Card (moved inside Settings per user request)
                    item {
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ErrorRed)
                                    Text(
                                        if (isBn) "অ্যাডমিন অ্যাকাউন্ট ও লগআউট" else "Admin Account & Logout",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.ink
                                    )
                                }
                                Text(
                                    text = state.profile?.email?.takeIf { it.isNotBlank() }
                                        ?: state.profile?.fullName.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                Button(
                                    onClick = { showLogoutConfirm = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ErrorRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_panel_logout_button")
                                ) {
                                    Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(t.logout, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            4 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.adminAuditLogs.isEmpty()) {
                    item {
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isBn) "কোনো অডিট লগ পাওয়া যায়নি।" else "No audit logs yet.",
                                color = palette.inkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(state.adminAuditLogs, key = { it.id }) { log ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.action, fontWeight = FontWeight.Bold, color = palette.ink, fontSize = 13.sp)
                                    Text(
                                        "Admin: ${log.adminId.take(8)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkMuted
                                    )
                                }
                                Text(DateUtils.shortDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            }
                        }
                    }
                }
            }
        }
    }
    }

    // Client Detail Dialog
    if (selectedBiz != null) {
        val owner = profilesById[selectedBiz.ownerId]
        AdminClientDetailDialog(
            biz = selectedBiz,
            owner = owner,
            metrics = state.adminClientMetrics[selectedBiz.id],
            defaultMonths = defaultMonths,
            logoVersion = state.logoVersion,
            palette = palette,
            isBn = isBn,
            isBusy = state.isBusy,
            onDismiss = { selectedBizId = null },
            onApprove = { approveTarget = selectedBiz to "approve" },
            onRenew = { approveTarget = selectedBiz to "renew" },
            onBlock = { vm.adminUpdateBusinessStatus(selectedBiz.id, "block") },
            onUnblock = { vm.adminUpdateBusinessStatus(selectedBiz.id, "unblock") },
            onOpenReject = { rejectTarget = selectedBiz },
            onOpenNotice = { noticeTarget = selectedBiz to owner },
            onOpenResetPassword = {
                if (owner != null) {
                    resetPwdTarget = selectedBiz to owner
                }
            },
            onOpenDelete = { deleteTarget = selectedBiz }
        )
    }

    // Reject Reason Dialog
    rejectTarget?.let { target ->
        AdminRejectReasonDialog(
            businessName = target.name,
            isBn = isBn,
            isBusy = state.isBusy,
            onDismiss = { rejectTarget = null },
            onConfirm = { reason ->
                vm.adminUpdateBusinessStatus(target.id, "reject", reason = reason) {
                    rejectTarget = null
                }
            }
        )
    }

    // Approve / Renew Duration Picker Dialog
    approveTarget?.let { (targetBiz, action) ->
        AdminApproveDurationDialog(
            businessName = targetBiz.name,
            action = action,
            currentExpiryIso = targetBiz.subscriptionExpiresAt,
            isBn = isBn,
            isBusy = state.isBusy,
            onDismiss = { approveTarget = null },
            onConfirm = { durationDays, durationMonths ->
                vm.adminUpdateBusinessStatus(
                    businessId = targetBiz.id,
                    action = action,
                    durationMonths = durationMonths,
                    durationDays = durationDays,
                    currentExpiryIso = targetBiz.subscriptionExpiresAt
                ) {
                    approveTarget = null
                }
            }
        )
    }

    // Targeted Notice Dialog
    noticeTarget?.let { (biz, owner) ->
        AdminSendNoticeDialog(
            targetLabel = biz?.name ?: owner?.fullName ?: "",
            isBn = isBn,
            isBusy = state.isBusy,
            onDismiss = { noticeTarget = null },
            onSend = { title, body ->
                vm.adminSendNotice(biz?.id, biz?.ownerId ?: owner?.id, title, body) {
                    noticeTarget = null
                }
            }
        )
    }

    // Broadcast Notice Dialog
    if (showBroadcastNotice) {
        AdminSendNoticeDialog(
            targetLabel = if (isBn) "সকল ক্লায়েন্ট (${businesses.size})" else "All Clients (${businesses.size})",
            isBn = isBn,
            isBusy = state.isBusy,
            onDismiss = { showBroadcastNotice = false },
            onSend = { title, body ->
                vm.adminSendNotice(null, null, title, body) {
                    showBroadcastNotice = false
                }
            }
        )
    }

    // Password Reset Dialog
    resetPwdTarget?.let { (biz, owner) ->
        AdminResetPasswordDialog(
            targetName = "${biz.name} (${owner.mobileNumber ?: owner.fullName})",
            isBn = isBn,
            isBusy = state.isBusy,
            onDismiss = { resetPwdTarget = null },
            onConfirm = { newPwd ->
                vm.adminResetUserPassword(owner.id, newPwd) {
                    resetPwdTarget = null
                }
            }
        )
    }

    // Delete Client Confirmation Dialog
    deleteTarget?.let { target ->
        val owner = profilesById[target.ownerId]
        AdminDeleteClientConfirmDialog(
            biz = target,
            owner = owner,
            isBn = isBn,
            isBusy = state.isBusy,
            onDismiss = { deleteTarget = null },
            onConfirm = { deleteOwner ->
                vm.adminDeleteClient(
                    businessId = target.id,
                    ownerId = target.ownerId,
                    deleteOwner = deleteOwner
                ) {
                    if (selectedBizId == target.id) {
                        selectedBizId = null
                    }
                    deleteTarget = null
                }
            }
        )
    }

    // Delete APK Link "Are you sure?" Confirmation Dialog
    if (showDeleteApkConfirm) {
        AdminSimpleConfirmDialog(
            title = if (isBn) "Are you sure? লিংক ডিলিট করবেন?" else "Are you sure?",
            message = if (isBn) {
                "আপনি কি নিশ্চিতভাবে সেভ করা APK ডাউনলোড লিংকটি মুছে ফেলতে চান?"
            } else {
                "Are you sure you want to delete the saved APK download link?"
            },
            confirmLabel = if (isBn) "হ্যাঁ, ডিলিট করুন" else "Delete",
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            isDestructive = true,
            isBusy = state.isSavingApkLink,
            onDismiss = { showDeleteApkConfirm = false },
            onConfirm = {
                showDeleteApkConfirm = false
                vm.adminSaveApkDownloadLink(
                    rawUrl = "",
                    rawLabel = "",
                    onSaved = {
                        apkUrlInput = ""
                        apkLabelInput = defaultApkLabel
                        apkDirty = false
                    }
                )
            }
        )
    }

    // Logout "Are you sure?" Confirmation Dialog
    if (showLogoutConfirm) {
        AdminSimpleConfirmDialog(
            title = if (isBn) "Are you sure? লগআউট করবেন?" else "Are you sure?",
            message = if (isBn) {
                "আপনি কি অ্যাডমিন প্যানেল থেকে লগআউট করতে চান?"
            } else {
                "Are you sure you want to log out of the Admin Panel?"
            },
            confirmLabel = t.logout,
            cancelLabel = if (isBn) "বাতিল" else "Cancel",
            isDestructive = true,
            onDismiss = { showLogoutConfirm = false },
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            }
        )
    }
}

@Composable
private fun AdminClientRowCard(
    biz: BusinessDto,
    owner: ProfileDto?,
    dataBytes: Long?,
    salesCount: Long?,
    productsCount: Long?,
    activeRecent: Boolean,
    defaultMonths: Int,
    logoVersion: Long,
    palette: AdminPalette,
    isBn: Boolean,
    onClick: () -> Unit,
    onQuickApprove: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = statusBadgeColor(biz.subscriptionStatus)
    val isPending = biz.subscriptionStatus == "pending" || biz.subscriptionStatus == "processing"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box {
                    ShopLogoImage(
                        logoUrl = biz.logoUrl ?: owner?.avatarUrl,
                        contentDescription = biz.name,
                        fallbackDrawableRes = R.drawable.img_hisabnexa_logo,
                        logoVersion = logoVersion,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(if (activeRecent) SuccessGreen else palette.inkMuted.copy(alpha = 0.5f))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = biz.name,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            owner?.fullName?.takeIf { it.isNotBlank() },
                            biz.phone.takeIf { it.isNotBlank() } ?: owner?.mobileNumber?.takeIf { it.isNotBlank() }
                        ).joinToString(" • ").ifBlank { DateUtils.shortDate(biz.createdAt) },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(color = statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                    Text(
                        text = statusLabel(biz.subscriptionStatus, isBn),
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // Countdown Progress Bar
            SubscriptionCountdownBar(biz = biz, defaultMonths = defaultMonths, palette = palette, isBn = isBn)

            // Bottom Data Usage Strip + Quick Approve
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dataBytes != null) {
                        Text(
                            text = "💾 ${formatDataBytes(dataBytes)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            maxLines = 1
                        )
                    }
                    if (productsCount != null && salesCount != null) {
                        Text(
                            text = if (isBn) "পণ্য $productsCount • বিক্রি $salesCount" else "Prod $productsCount • Sales $salesCount",
                            fontSize = 11.sp,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = if (isBn) "বিস্তারিত দেখতে ট্যাপ করুন" else "Tap for details",
                            fontSize = 11.sp,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPending) {
                        Button(
                            onClick = onQuickApprove,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Text(if (isBn) "অ্যাপ্রুভ" else "Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("admin_delete_client_${biz.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (isBn) "ডিলিট করুন" else "Delete client",
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (!isPending) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
