package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.model.AdminClientMetricsDto
import com.example.core.model.BusinessDto
import com.example.core.model.ProfileDto
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.ui.components.ShopLogoImage
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.util.Locale
import java.util.concurrent.TimeUnit

internal data class AdminPalette(
    val isDark: Boolean,
    val bg: Color = if (isDark) Color.Black else Color(0xFFF5F5F5),
    val surface: Color = if (isDark) Color(0xFF141414) else Color.White,
    val surfaceAlt: Color = if (isDark) Color(0xFF1E1E1E) else Color(0xFFF0F0F0),
    val border: Color = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE0E0E0),
    val ink: Color = if (isDark) Color.White else Color(0xFF111111),
    val inkMuted: Color = if (isDark) Color(0xFFA8A8A8) else Color(0xFF616161),
    val pillBg: Color = if (isDark) Color.White else Color(0xFF111111),
    val pillText: Color = if (isDark) Color(0xFF111111) else Color.White
)

internal fun formatDataBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

internal fun statusLabel(status: String, isBn: Boolean): String = when (status.lowercase()) {
    "active" -> if (isBn) "অ্যাক্টিভ" else "Active"
    "pending" -> if (isBn) "পেন্ডিং" else "Pending"
    "processing" -> if (isBn) "যাচাইধীন" else "Processing"
    "suspended", "blocked" -> if (isBn) "ব্লক" else "Blocked"
    "rejected" -> if (isBn) "রিজেক্ট" else "Rejected"
    "expired" -> if (isBn) "মেয়াদোত্তীর্ণ" else "Expired"
    else -> status
}

internal fun statusBadgeColor(status: String): Color = when (status.lowercase()) {
    "active" -> SuccessGreen
    "pending", "processing" -> WarningAmber
    "suspended", "blocked", "rejected", "expired" -> ErrorRed
    else -> Color(0xFF616161)
}

internal data class SubCountdown(
    val fractionRemaining: Float,
    val remainingDays: Long,
    val totalDays: Long
)

internal fun computeSubscriptionCountdown(biz: BusinessDto, defaultMonths: Int = 12): SubCountdown {
    val expiryMs = DateUtils.parseIsoDate(biz.subscriptionExpiresAt)?.time
        ?: return SubCountdown(0f, 0L, (defaultMonths.coerceAtLeast(1) * 30L))
    val nowMs = System.currentTimeMillis()
    val startMs = DateUtils.parseIsoDate(biz.subscriptionStartAt)?.time
        ?: (expiryMs - defaultMonths.coerceAtLeast(1) * 30L * 24L * 3600L * 1000L)
    val totalMs = (expiryMs - startMs).coerceAtLeast(24L * 3600L * 1000L)
    val remMs = (expiryMs - nowMs).coerceAtLeast(0L)
    val totalDays = TimeUnit.MILLISECONDS.toDays(totalMs).coerceAtLeast(1L)
    val remDays = TimeUnit.MILLISECONDS.toDays(remMs).coerceAtLeast(0L)
    val frac = (remMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    return SubCountdown(frac, remDays, totalDays)
}

internal fun isRecentlyActive(lastActiveIso: String?): Boolean {
    val ms = DateUtils.parseIsoDate(lastActiveIso)?.time ?: return false
    val diffDays = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - ms)
    return diffDays in 0..7
}

@Composable
internal fun SubscriptionCountdownBar(
    biz: BusinessDto,
    defaultMonths: Int,
    palette: AdminPalette,
    isBn: Boolean,
    modifier: Modifier = Modifier
) {
    val cd = remember(biz.subscriptionStartAt, biz.subscriptionExpiresAt, defaultMonths) {
        computeSubscriptionCountdown(biz, defaultMonths)
    }
    val hasExpiry = !biz.subscriptionExpiresAt.isNullOrBlank()
    val barColor = when {
        !hasExpiry -> palette.inkMuted.copy(alpha = 0.4f)
        cd.remainingDays <= 0 -> ErrorRed
        cd.remainingDays <= 30 -> WarningAmber
        else -> SuccessGreen
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    !hasExpiry -> if (isBn) "মেয়াদ নির্ধারিত হয়নি" else "Not activated yet"
                    cd.remainingDays <= 0 -> if (isBn) "মেয়াদ শেষ" else "Expired"
                    else -> if (isBn) "বাকি ${cd.remainingDays} দিন / ${cd.totalDays} দিন" else "${cd.remainingDays}d left / ${cd.totalDays}d"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (hasExpiry) barColor else palette.inkMuted
            )
            if (hasExpiry) {
                Text(
                    text = "${(cd.fractionRemaining * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(if (hasExpiry) cd.fractionRemaining else 0f)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
internal fun AdminClientDetailDialog(
    biz: BusinessDto,
    owner: ProfileDto?,
    metrics: AdminClientMetricsDto?,
    defaultMonths: Int,
    logoVersion: Long,
    palette: AdminPalette,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onApprove: () -> Unit,
    onRenew: () -> Unit,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    onOpenReject: () -> Unit,
    onOpenNotice: () -> Unit,
    onOpenResetPassword: () -> Unit,
    onOpenDelete: () -> Unit
) {
    val context = LocalContext.current
    val statusColor = statusBadgeColor(biz.subscriptionStatus)
    val isBlocked = biz.subscriptionStatus == "suspended"
    val isActive = biz.subscriptionStatus == "active"
    val activeRecent = isRecentlyActive(metrics?.lastActiveAt ?: biz.createdAt)
    val phone = biz.phone.ifBlank { owner?.mobileNumber.orEmpty() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with logo, name, close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShopLogoImage(
                        logoUrl = biz.logoUrl ?: owner?.avatarUrl,
                        contentDescription = biz.name,
                        fallbackDrawableRes = R.drawable.img_hisabnexa_logo,
                        logoVersion = logoVersion,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = biz.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = owner?.fullName?.ifBlank { null } ?: if (isBn) "দোকানের মালিক" else "Business Owner",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                                Text(
                                    text = statusLabel(biz.subscriptionStatus, isBn),
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                color = if (activeRecent) SuccessGreen.copy(alpha = 0.12f) else palette.surfaceAlt,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (activeRecent) (if (isBn) "সক্রিয় ইউজার" else "Active User")
                                    else (if (isBn) "কম ব্যবহৃত" else "Idle"),
                                    color = if (activeRecent) SuccessGreen else palette.inkMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.ink)
                    }
                }

                // Contact & Account details
                Surface(
                    color = palette.surfaceAlt,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DetailInfoRow(Icons.Rounded.Phone, if (isBn) "ফোন নাম্বার" else "Phone", phone.ifBlank { "-" }, palette)
                        if (!owner?.email.isNullOrBlank()) {
                            DetailInfoRow(Icons.Rounded.Email, if (isBn) "ইমেইল / আইডি" else "Email / ID", owner?.email.orEmpty(), palette)
                        }
                        if (biz.address.isNotBlank()) {
                            DetailInfoRow(Icons.Rounded.LocationOn, if (isBn) "ঠিকানা" else "Address", biz.address, palette)
                        }
                        DetailInfoRow(Icons.Rounded.CalendarToday, if (isBn) "যোগদান" else "Joined", DateUtils.shortDate(biz.createdAt), palette)
                        if (!biz.subscriptionStartAt.isNullOrBlank()) {
                            DetailInfoRow(Icons.Rounded.PlayCircle, if (isBn) "শুরু" else "Start", DateUtils.shortDate(biz.subscriptionStartAt), palette)
                        }
                        if (!biz.subscriptionExpiresAt.isNullOrBlank()) {
                            DetailInfoRow(Icons.Rounded.Event, if (isBn) "মেয়াদ শেষ" else "Expires", DateUtils.shortDate(biz.subscriptionExpiresAt), palette)
                        }
                        if (phone.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.ink),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = palette.ink, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBn) "কল করুন ($phone)" else "Call ($phone)", color = palette.ink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Subscription Countdown Progress Bar
                Surface(
                    color = palette.surfaceAlt,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isBn) "মেয়াদ ও প্রসেসিং বার" else "Subscription Countdown",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink
                        )
                        SubscriptionCountdownBar(biz = biz, defaultMonths = defaultMonths, palette = palette, isBn = isBn)
                    }
                }

                // Data Usage Breakdown
                Surface(
                    color = palette.surfaceAlt,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBn) "ডাটা ব্যবহার ও সংরক্ষিত তথ্য" else "Data Usage & Records",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.ink
                            )
                            Surface(color = palette.pillBg, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = formatDataBytes(metrics?.estimatedBytes ?: 0L),
                                    color = palette.pillText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (metrics == null) {
                            Text(
                                text = if (isBn) "বিস্তারিত ডাটা মেট্রিক্স দেখতে আপডেট করা SQL স্কিমাটি Supabase-এ চালান।"
                                else "Run updated SQL schema in Supabase to view live storage metrics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricMiniCell(if (isBn) "পণ্য" else "Products", "${metrics.productsCount}", palette, Modifier.weight(1f))
                                MetricMiniCell(if (isBn) "বিক্রি" else "Sales", "${metrics.salesCount}", palette, Modifier.weight(1f))
                                MetricMiniCell(if (isBn) "কাস্টমার" else "Customers", "${metrics.customersCount}", palette, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricMiniCell(if (isBn) "সাপ্লায়ার" else "Suppliers", "${metrics.suppliersCount}", palette, Modifier.weight(1f))
                                MetricMiniCell(if (isBn) "ক্যাশ এন্ট্রি" else "Cash", "${metrics.cashEntriesCount}", palette, Modifier.weight(1f))
                                MetricMiniCell(if (isBn) "সেলসম্যান" else "Staff", "${metrics.staffCount}", palette, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricMiniCell(if (isBn) "ক্রয়" else "Purchases", "${metrics.purchasesCount}", palette, Modifier.weight(1f))
                                MetricMiniCell(if (isBn) "খরচ" else "Expenses", "${metrics.expensesCount}", palette, Modifier.weight(1f))
                                MetricMiniCell(if (isBn) "মোট বিক্রি" else "Volume", CurrencyFormatter.bdt(metrics.totalSalesAmount), palette, Modifier.weight(1f))
                            }
                            Text(
                                text = if (isBn) "সর্বশেষ সক্রিয়: ${DateUtils.shortDateTime(metrics.lastActiveAt)}"
                                else "Last active: ${DateUtils.shortDateTime(metrics.lastActiveAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                        }
                    }
                }

                // Action Buttons
                HorizontalDivider(color = palette.border)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!isActive) {
                        Button(
                            onClick = onApprove,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "অ্যাপ্রুভ" else "Approve", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onRenew,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.pillBg, contentColor = palette.pillText),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isBn) "রিনিউ (${defaultMonths}ম)" else "Renew ${defaultMonths}m", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (isBlocked) {
                        OutlinedButton(
                            onClick = onUnblock,
                            enabled = !isBusy,
                            border = BorderStroke(1.2.dp, SuccessGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isBn) "আনব্লক" else "Unblock", color = SuccessGreen, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onBlock,
                            enabled = !isBusy,
                            border = BorderStroke(1.2.dp, ErrorRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "ব্লক" else "Block", color = ErrorRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onOpenReject,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, palette.border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(if (isBn) "রিজেক্ট" else "Reject", color = ErrorRed, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onOpenNotice,
                        enabled = !isBusy,
                        border = BorderStroke(1.2.dp, ErrorRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isBn) "নোটিস" else "Notice", color = ErrorRed, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenResetPassword,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, palette.ink),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_open_reset_password")
                ) {
                    Icon(Icons.Rounded.LockReset, contentDescription = null, tint = palette.ink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "পাসওয়ার্ড পরিবর্তন / রিসেট করুন" else "Reset / Change User Password",
                        color = palette.ink,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = onOpenDelete,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_open_delete_client")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "ক্লায়েন্ট আইডি ডিলিট করুন" else "Delete Client Account",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(icon: ImageVector, label: String, value: String, palette: AdminPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
        Text(text = "$label:", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricMiniCell(label: String, value: String, palette: AdminPalette, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = palette.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, fontSize = 10.sp, color = palette.inkMuted, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

@Composable
internal fun AdminResetPasswordDialog(
    targetName: String,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "পাসওয়ার্ড পরিবর্তন করুন" else "Reset User Password", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBn) "$targetName-এর জন্য নতুন পাসওয়ার্ড সেট করুন (কমপক্ষে ৬ অক্ষর)।"
                    else "Set a new password for $targetName (min 6 characters).",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    singleLine = true,
                    label = { Text(if (isBn) "নতুন পাসওয়ার্ড" else "New Password") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pwd) },
                enabled = !isBusy && pwd.length >= 6
            ) {
                Text(if (isBn) "সেট করুন" else "Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
internal fun AdminSendNoticeDialog(
    targetLabel: String,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSend: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(if (isBn) "অ্যাডমিন নোটিস" else "Admin Notice") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "নোটিস পপআপ পাঠান" else "Send Notice Popup", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBn) "প্রাপক: $targetLabel (সাদা ও লাল বর্ডার পপআপ হিসেবে দেখাবে)"
                    else "To: $targetLabel (shown as red-bordered white popup)",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    label = { Text(if (isBn) "শিরোনাম" else "Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    minLines = 3,
                    label = { Text(if (isBn) "নোটিসের বার্তা" else "Message") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(title, body) },
                enabled = !isBusy && body.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
            ) {
                Text(if (isBn) "পাঠান" else "Send")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
internal fun AdminRejectReasonDialog(
    businessName: String,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "রিজেক্টের কারণ" else "Reject Reason", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(businessName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    minLines = 2,
                    label = { Text(if (isBn) "কারণ লিখুন (ঐচ্ছিক)" else "Reason (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White)
            ) {
                Text(if (isBn) "রিজেক্ট করুন" else "Reject")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
        }
    )
}

@Composable
internal fun AdminDeleteClientConfirmDialog(
    biz: BusinessDto,
    owner: ProfileDto?,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (deleteOwner: Boolean) -> Unit
) {
    val isOwnerSuperAdmin = owner?.systemRole == "super_admin"
    var deleteOwner by remember(biz.id, isOwnerSuperAdmin) { mutableStateOf(!isOwnerSuperAdmin) }
    val phone = biz.phone.ifBlank { owner?.mobileNumber.orEmpty() }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = if (isBn) "Are you sure? ডিলিট করবেন?" else "Are you sure?",
                fontWeight = FontWeight.ExtraBold,
                color = ErrorRed
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBn) {
                        "\"${biz.name}\" ${if (phone.isNotBlank()) "($phone)" else ""} এবং এর সকল পণ্য, বিক্রি, ক্রয়, বাকি খাতা ও ক্যাশ হিসাব স্থায়ীভাবে মুছে যাবে। এই কাজটি আর ফিরিয়ে আনা যাবে না।"
                    } else {
                        "\"${biz.name}\" ${if (phone.isNotBlank()) "($phone)" else ""} and all of its products, sales, purchases, ledgers, and cash entries will be permanently deleted. This cannot be undone."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = deleteOwner && !isOwnerSuperAdmin,
                            onCheckedChange = { if (!isOwnerSuperAdmin) deleteOwner = it },
                            enabled = !isOwnerSuperAdmin && !isBusy,
                            colors = CheckboxDefaults.colors(checkedColor = ErrorRed)
                        )
                        Text(
                            text = when {
                                isOwnerSuperAdmin -> if (isBn) {
                                    "সুপার অ্যাডমিন লগইন একাউন্ট সুরক্ষিত থাকবে (শুধু দোকান ডিলিট হবে)।"
                                } else {
                                    "Super Admin login account is protected (only business will be removed)."
                                }
                                isBn -> "মালিকের লগইন একাউন্টও ডিলিট করুন (একই ফোন নাম্বারে আবার রেজিস্ট্রেশন করা যাবে)।"
                                else -> "Also delete owner's login account (frees the phone number to re-register)."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(deleteOwner && !isOwnerSuperAdmin) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_confirm_delete_client")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isBn) "স্থায়ীভাবে ডিলিট করুন" else "Delete Permanently", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}

@Composable
internal fun AdminSimpleConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    isDestructive: Boolean = true,
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = if (isDestructive) Icons.Rounded.WarningAmber else Icons.Rounded.HelpOutline,
                contentDescription = null,
                tint = if (isDestructive) ErrorRed else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDestructive) ErrorRed else MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) ErrorRed else MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_confirm_action_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(cancelLabel)
            }
        }
    )
}

@Composable
internal fun AdminApproveDurationDialog(
    businessName: String,
    action: String, // "approve" or "renew"
    currentExpiryIso: String?,
    isBn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (durationDays: Int, durationMonths: Int?) -> Unit
) {
    val isRenew = action == "renew"
    val presets = remember(isBn) {
        listOf(
            Triple(3, null, if (isBn) "৩ দিন" else "3 Days"),
            Triple(7, null, if (isBn) "৭ দিন (ট্রায়াল)" else "7 Days Trial"),
            Triple(15, null, if (isBn) "১৫ দিন" else "15 Days"),
            Triple(30, 1, if (isBn) "১ মাস (৩০ দিন)" else "1 Month (30d)"),
            Triple(90, 3, if (isBn) "৩ মাস (৯০ দিন)" else "3 Months (90d)"),
            Triple(180, 6, if (isBn) "৬ মাস (১৮০ দিন)" else "6 Months (180d)"),
            Triple(365, 12, if (isBn) "১ বছর / ১২ মাস (৩৬৫ দিন)" else "1 Year / 365 Days")
        )
    }
    var selectedDays by remember { mutableIntStateOf(365) }
    var customDaysText by remember { mutableStateOf("") }

    val effectiveDays = customDaysText.trim().toIntOrNull()?.takeIf { it > 0 } ?: selectedDays
    val matchedMonths = presets.firstOrNull { it.first == effectiveDays }?.second
    val previewExpiry = remember(effectiveDays, currentExpiryIso, isRenew) {
        val now = java.util.Date()
        val base = if (isRenew) {
            val existing = DateUtils.parseIsoDate(currentExpiryIso)
            if (existing != null && existing.time > now.time) existing else now
        } else now
        val cal = java.util.Calendar.getInstance().apply {
            time = base
            add(java.util.Calendar.DAY_OF_YEAR, effectiveDays)
        }
        java.text.SimpleDateFormat("dd MMM yyyy", Locale.US).format(cal.time)
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = if (isRenew) Icons.Rounded.Autorenew else Icons.Rounded.Verified,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = if (isRenew) {
                    if (isBn) "রিনিউ মেয়াদ নির্বাচন করুন" else "Select Renewal Duration"
                } else {
                    if (isBn) "অ্যাক্টিভ মেয়াদ নির্বাচন করুন" else "Select Active Duration"
                },
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isBn) "\"$businessName\" — কত দিনের জন্য অ্যাক্টিভ করবেন?"
                    else "Choose active duration for \"$businessName\"",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                presets.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (days, _, label) ->
                            val selected = customDaysText.isBlank() && selectedDays == days
                            Surface(
                                color = if (selected) SuccessGreen else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) SuccessGreen else MaterialTheme.colorScheme.outlineVariant
                                ),
                                onClick = {
                                    customDaysText = ""
                                    selectedDays = days
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .testTag("admin_duration_preset_$days")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                OutlinedTextField(
                    value = customDaysText,
                    onValueChange = { input ->
                        customDaysText = input.filter { it.isDigit() }.take(4)
                    },
                    singleLine = true,
                    label = {
                        Text(if (isBn) "কাস্টম দিন (ঐচ্ছিক)" else "Custom days (optional)")
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("admin_custom_days_input")
                )
                Surface(
                    color = SuccessGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isBn) "মোট মেয়াদ: $effectiveDays দিন • শেষ হবে: $previewExpiry"
                            else "Duration: $effectiveDays days • Expires: $previewExpiry",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                        Text(
                            text = if (isBn) "মেয়াদ শেষ হলে ইউজার প্যানেল থেকে অটোমেটিকলি ব্লক / মেয়াদোত্তীর্ণ হয়ে যাবে।"
                            else "Account will automatically lock when this period expires.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(effectiveDays, matchedMonths) },
                enabled = !isBusy && effectiveDays > 0,
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_confirm_approve_duration")
            ) {
                Text(
                    text = if (isRenew) {
                        if (isBn) "রিনিউ করুন ($effectiveDays দিন)" else "Renew ($effectiveDays d)"
                    } else {
                        if (isBn) "অ্যাপ্রুভ ($effectiveDays দিন)" else "Approve ($effectiveDays d)"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        }
    )
}



