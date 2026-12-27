package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AdminClientMetricsDto
import com.example.core.model.BusinessDto
import com.example.core.model.ProfileDto
import com.example.core.util.DateUtils
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.util.Calendar
import java.util.concurrent.TimeUnit

internal data class AdminDashboardStats(
    val pendingCount: Int,
    val activeCount: Int,
    val blockedCount: Int,
    val rejectedCount: Int,
    val totalClients: Int,
    val newThisMonthCount: Int,
    val newLast7DaysCount: Int,
    val expiringSoonList: List<Pair<BusinessDto, Long>>,
    val expiredCount: Int,
    val topDataList: List<Pair<BusinessDto, Long>>,
    val totalDataBytes: Long
)

internal fun isCreatedInCurrentMonth(isoDate: String?): Boolean {
    val date = DateUtils.parseIsoDate(isoDate) ?: return false
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { time = date }
    return nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
        nowCal.get(Calendar.MONTH) == targetCal.get(Calendar.MONTH)
}

internal fun isCreatedInLastDays(isoDate: String?, days: Long): Boolean {
    val ms = DateUtils.parseIsoDate(isoDate)?.time ?: return false
    val diffMs = System.currentTimeMillis() - ms
    return diffMs in 0L..(days * 24L * 3600L * 1000L)
}

internal fun remainingDaysUntilExpiry(biz: BusinessDto): Long? {
    val expiryMs = DateUtils.parseIsoDate(biz.subscriptionExpiresAt)?.time ?: return null
    val diffMs = expiryMs - System.currentTimeMillis()
    return if (diffMs <= 0L) 0L else TimeUnit.MILLISECONDS.toDays(diffMs) + 1L
}

internal fun isExpiredBusiness(biz: BusinessDto): Boolean {
    if (biz.subscriptionStatus == "expired") return true
    val rem = remainingDaysUntilExpiry(biz) ?: return false
    return rem <= 0L && biz.subscriptionStatus == "active"
}

internal fun isExpiringSoonBusiness(biz: BusinessDto, withinDays: Long = 30L): Boolean {
    if (biz.subscriptionStatus != "active") return false
    val rem = remainingDaysUntilExpiry(biz) ?: return false
    return rem in 1L..withinDays
}

internal fun computeAdminDashboardStats(
    businesses: List<BusinessDto>,
    metricsMap: Map<String, AdminClientMetricsDto>
): AdminDashboardStats {
    val pending = businesses.count { it.subscriptionStatus == "pending" || it.subscriptionStatus == "processing" }
    val active = businesses.count { it.subscriptionStatus == "active" }
    val blocked = businesses.count { it.subscriptionStatus == "suspended" }
    val rejected = businesses.count { it.subscriptionStatus == "rejected" || it.subscriptionStatus == "expired" }
    val newMonth = businesses.count { isCreatedInCurrentMonth(it.createdAt) }
    val new7d = businesses.count { isCreatedInLastDays(it.createdAt, 7L) }
    val expiringSoon = businesses
        .filter { isExpiringSoonBusiness(it, 30L) }
        .mapNotNull { biz -> remainingDaysUntilExpiry(biz)?.let { biz to it } }
        .sortedBy { it.second }
    val expired = businesses.count { isExpiredBusiness(it) }
    val topData = businesses
        .map { biz -> biz to (metricsMap[biz.id]?.estimatedBytes ?: 0L) }
        .sortedByDescending { it.second }
        .filter { it.second > 0L }
        .take(5)
    val totalBytes = metricsMap.values.sumOf { it.estimatedBytes }
    return AdminDashboardStats(
        pendingCount = pending,
        activeCount = active,
        blockedCount = blocked,
        rejectedCount = rejected,
        totalClients = businesses.size,
        newThisMonthCount = newMonth,
        newLast7DaysCount = new7d,
        expiringSoonList = expiringSoon,
        expiredCount = expired,
        topDataList = topData,
        totalDataBytes = totalBytes
    )
}

@Composable
internal fun AdminDashboardOverviewContent(
    businesses: List<BusinessDto>,
    profilesById: Map<String, ProfileDto>,
    profilesCount: Int,
    metricsMap: Map<String, AdminClientMetricsDto>,
    inboxCount: Int,
    defaultMonths: Int,
    palette: AdminPalette,
    isBn: Boolean,
    onOpenFilter: (String) -> Unit,
    onOpenInbox: () -> Unit,
    onOpenClientDetail: (BusinessDto) -> Unit
) {
    val stats = remember(businesses, metricsMap) {
        computeAdminDashboardStats(businesses, metricsMap)
    }
    val topClient = stats.topDataList.firstOrNull()
    val nearestExpiryDays = stats.expiringSoonList.firstOrNull()?.second

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section 1: Account Status (2 per row)
        item {
            AdminSectionTitle(
                text = if (isBn) "অ্যাকাউন্ট স্ট্যাটাস" else "Account Status",
                icon = Icons.Rounded.SpaceDashboard,
                palette = palette
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminTwoColStatCard(
                    icon = Icons.Rounded.HourglassTop,
                    label = if (isBn) "পেন্ডিং" else "Pending",
                    value = "${stats.pendingCount}",
                    subtitle = if (isBn) "অ্যাপ্রুভ বাকি" else "Needs review",
                    cardColor = Color(0xFFD97706),
                    modifier = Modifier.weight(1f).testTag("admin_stat_pending"),
                    onClick = { onOpenFilter("pending") }
                )
                AdminTwoColStatCard(
                    icon = Icons.Rounded.Verified,
                    label = if (isBn) "অ্যাক্টিভ" else "Active",
                    value = "${stats.activeCount}",
                    subtitle = if (isBn) "তালিকা দেখুন" else "Tap to view",
                    cardColor = Color(0xFF16A34A),
                    modifier = Modifier.weight(1f).testTag("admin_stat_active"),
                    onClick = { onOpenFilter("active") }
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminTwoColStatCard(
                    icon = Icons.Rounded.Block,
                    label = if (isBn) "ব্লক" else "Blocked",
                    value = "${stats.blockedCount}",
                    subtitle = if (isBn) "সাসপেন্ডেড" else "Suspended",
                    cardColor = Color(0xFFDC2626),
                    modifier = Modifier.weight(1f).testTag("admin_stat_blocked"),
                    onClick = { onOpenFilter("blocked") }
                )
                AdminTwoColStatCard(
                    icon = Icons.Rounded.Cancel,
                    label = if (isBn) "রিজেক্ট" else "Rejected",
                    value = "${stats.rejectedCount}",
                    subtitle = if (isBn) "বাতিল / এক্সপায়ার" else "Rejected / Expired",
                    cardColor = Color(0xFFB91C1C),
                    modifier = Modifier.weight(1f).testTag("admin_stat_rejected"),
                    onClick = { onOpenFilter("rejected") }
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminTwoColStatCard(
                    icon = Icons.Rounded.Inbox,
                    label = if (isBn) "ইনবক্স রিকোয়েস্ট" else "Inbox Requests",
                    value = "$inboxCount",
                    subtitle = if (isBn) "ইনবক্স খুলুন" else "Open inbox",
                    cardColor = Color(0xFF334155),
                    modifier = Modifier.weight(1f).testTag("admin_stat_inbox"),
                    onClick = onOpenInbox
                )
                AdminTwoColStatCard(
                    icon = Icons.Rounded.Groups,
                    label = if (isBn) "মোট ক্লায়েন্ট" else "Total Clients",
                    value = "${stats.totalClients}",
                    subtitle = if (isBn) "সব তালিকা দেখুন" else "View all shops",
                    cardColor = Color(0xFF27272A),
                    modifier = Modifier.weight(1f).testTag("admin_stat_all"),
                    onClick = { onOpenFilter("all") }
                )
            }
        }

        // Section 2: Growth & Expiry (2 per row)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            AdminSectionTitle(
                text = if (isBn) "নতুন ক্লায়েন্ট ও মেয়াদ" else "Growth & Expiry",
                icon = Icons.Rounded.Insights,
                palette = palette
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminTwoColStatCard(
                    icon = Icons.Rounded.CalendarMonth,
                    label = if (isBn) "এই মাসে নতুন" else "New This Month",
                    value = "${stats.newThisMonthCount}",
                    subtitle = if (isBn) "চলতি মাসে যোগ" else "Joined this month",
                    cardColor = Color(0xFF0D9488),
                    modifier = Modifier.weight(1f).testTag("admin_stat_new_month"),
                    onClick = { onOpenFilter("new_month") }
                )
                AdminTwoColStatCard(
                    icon = Icons.Rounded.TrendingUp,
                    label = if (isBn) "গত ৭ দিনে নতুন" else "Last 7 Days",
                    value = "${stats.newLast7DaysCount}",
                    subtitle = if (isBn) "সাপ্তাহিক নতুন" else "Joined last 7d",
                    cardColor = Color(0xFF2563EB),
                    modifier = Modifier.weight(1f).testTag("admin_stat_new_7d"),
                    onClick = { onOpenFilter("new_7d") }
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminTwoColStatCard(
                    icon = Icons.Rounded.EventBusy,
                    label = if (isBn) "শীঘ্রই মেয়াদ শেষ" else "Expiring Soon",
                    value = "${stats.expiringSoonList.size}",
                    subtitle = if (nearestExpiryDays != null) {
                        if (isBn) "সবচেয়ে কাছের: $nearestExpiryDays দিন" else "Nearest: ${nearestExpiryDays}d left"
                    } else {
                        if (isBn) "৩০ দিনের মধ্যে নেই" else "None within 30d"
                    },
                    cardColor = Color(0xFFEA580C),
                    modifier = Modifier.weight(1f).testTag("admin_stat_expiring"),
                    onClick = { onOpenFilter("expiring_soon") }
                )
                AdminTwoColStatCard(
                    icon = Icons.Rounded.TimerOff,
                    label = if (isBn) "মেয়াদোত্তীর্ণ" else "Expired",
                    value = "${stats.expiredCount}",
                    subtitle = if (isBn) "রিনিউ প্রয়োজন" else "Needs renewal",
                    cardColor = Color(0xFF991B1B),
                    modifier = Modifier.weight(1f).testTag("admin_stat_expired"),
                    onClick = { onOpenFilter("expired") }
                )
            }
        }

        // Section 3: Database & Storage (2 per row)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            AdminSectionTitle(
                text = if (isBn) "ডাটাবেজ ও ডাটা ব্যবহার" else "Database & Data Usage",
                icon = Icons.Rounded.Storage,
                palette = palette
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminTwoColStatCard(
                    icon = Icons.Rounded.Storage,
                    label = if (isBn) "মোট ডাটাবেজ" else "Total Database",
                    value = formatDataBytes(stats.totalDataBytes),
                    subtitle = if (isBn) "$profilesCount ইউজার • ${stats.totalClients} দোকান" else "$profilesCount users • ${stats.totalClients} shops",
                    cardColor = Color(0xFF1E293B),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenFilter("all") }
                )
                AdminTwoColStatCard(
                    icon = Icons.Rounded.DataUsage,
                    label = if (isBn) "সর্বোচ্চ ডাটা" else "Top Data User",
                    value = if (topClient != null) formatDataBytes(topClient.second) else "0 KB",
                    subtitle = topClient?.first?.name ?: if (isBn) "কোনো ডাটা নেই" else "No data yet",
                    cardColor = Color(0xFF7C3AED),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        topClient?.first?.let(onOpenClientDetail)
                    }
                )
            }
        }

        // Expiring Soon Breakdown Card
        item {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isBn) "মেয়াদ শেষ হতে চলেছে (৩০ দিন)" else "Upcoming Expiries (30 days)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink
                            )
                        }
                        if (stats.expiringSoonList.isNotEmpty()) {
                            Text(
                                text = if (isBn) "${stats.expiringSoonList.size}টি" else "${stats.expiringSoonList.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (stats.expiringSoonList.isEmpty()) {
                        Text(
                            text = if (isBn) "আগামী ৩০ দিনের মধ্যে কোনো অ্যাক্টিভ ক্লায়েন্টের মেয়াদ শেষ হচ্ছে না।"
                            else "No active clients expiring in the next 30 days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted
                        )
                    } else {
                        stats.expiringSoonList.take(5).forEach { (biz, daysLeft) ->
                            val urgencyColor = if (daysLeft <= 7) ErrorRed else WarningAmber
                            val owner = profilesById[biz.ownerId]
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceAlt)
                                    .clickable { onOpenClientDetail(biz) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = biz.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = owner?.fullName?.takeIf { it.isNotBlank() } ?: biz.phone,
                                            fontSize = 11.sp,
                                            color = palette.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = urgencyColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (isBn) "$daysLeft দিন বাকি" else "${daysLeft}d left",
                                            color = urgencyColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                SubscriptionCountdownBar(
                                    biz = biz,
                                    defaultMonths = defaultMonths,
                                    palette = palette,
                                    isBn = isBn
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Data Usage Ranking Card
        item {
            Surface(
                color = palette.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Leaderboard, contentDescription = null, tint = palette.ink, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isBn) "সবচেয়ে বেশি ডাটা ব্যবহারকারী" else "Top Data Usage Clients",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink
                            )
                        }
                        Text(
                            text = formatDataBytes(stats.totalDataBytes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkMuted
                        )
                    }

                    if (stats.topDataList.isEmpty()) {
                        Text(
                            text = if (isBn) "এখনো ডাটা ব্যবহারের কোনো তথ্য পাওয়া যায়নি।"
                            else "No client data usage metrics yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted
                        )
                    } else {
                        val maxBytes = stats.topDataList.first().second.coerceAtLeast(1L)
                        stats.topDataList.forEachIndexed { idx, (biz, bytes) ->
                            val frac = (bytes.toFloat() / maxBytes.toFloat()).coerceIn(0.05f, 1f)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceAlt)
                                    .clickable { onOpenClientDetail(biz) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = if (idx == 0) palette.pillBg else palette.border,
                                        shape = CircleShape,
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${idx + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (idx == 0) palette.pillText else palette.ink
                                            )
                                        }
                                    }
                                    Text(
                                        text = biz.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatDataBytes(bytes),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.ink
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.border)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(frac)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (idx == 0) palette.ink else palette.inkMuted)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun AdminSectionTitle(
    text: String,
    icon: ImageVector,
    palette: AdminPalette
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.inkMuted,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = palette.inkMuted
        )
    }
}

@Composable
private fun AdminTwoColStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    cardColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 122.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
