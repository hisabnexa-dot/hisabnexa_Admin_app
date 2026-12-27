package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.core.util.L10n
import com.example.ui.components.AdminNoticePopupDialog
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.HisabNexaCard
import com.example.ui.components.ShopLogoImage
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabNexaUiState

@Composable
fun SplashLoadingScreen(languageCode: String = "bn") {
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_loading_bar")
    val barProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_bar_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_screen),
            contentDescription = "Hisabnexa Admin Splash Screen",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 36.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.22f))
                .testTag("splash_loading_bar")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = barProgress.coerceIn(0.05f, 1f))
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun AdminLoginSetupScreen(
    state: HisabNexaUiState,
    languageCode: String = "bn",
    onToggleLanguage: (String) -> Unit = {},
    onAdminSetup: (String, String, String) -> Unit,
    onAdminSignIn: (String, String) -> Unit,
    onRetryStatusCheck: () -> Unit
) {
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    val t = L10n.of(languageCode)
    val isBn = languageCode == "bn"
    val darkCardBg = Color(0xFF0E0E0E)
    val darkCardBorder = Color(0xFF282828)
    val mutedInk = Color(0xFF9E9E9E)

    val adminFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        disabledTextColor = Color(0xFF757575),
        cursorColor = Color.White,
        focusedBorderColor = Color.White,
        unfocusedBorderColor = Color(0xFF3A3A3A),
        focusedLabelColor = Color.White,
        unfocusedLabelColor = mutedInk,
        focusedLeadingIconColor = Color.White,
        unfocusedLeadingIconColor = Color(0xFFBDBDBD),
        focusedTrailingIconColor = Color.White,
        unfocusedTrailingIconColor = Color(0xFFBDBDBD),
        focusedContainerColor = Color(0xFF141414),
        unfocusedContainerColor = Color(0xFF141414)
    )

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onToggleLanguage(if (isBn) "en" else "bn") },
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF161616),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2F2F2F)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_language_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = t.languageLabel,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isBn) "EN" else "বাংলা",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black)
                            .border(1.2.dp, Color(0xFF333333), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hisabnexa_logo),
                            contentDescription = "Hisabnexa Admin",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = t.adminTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = t.adminSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedInk,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = darkCardBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, darkCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            when {
                                !state.isSupabaseConfigured -> {
                                    SupabaseSetupBanner()
                                }

                                state.isCheckingAdminStatus -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CircularProgressIndicator(color = Color.White)
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            t.pleaseWait,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = mutedInk
                                        )
                                    }
                                }

                                state.isAdminInitialized == null -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = ErrorRed,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            if (isBn) "অ্যাডমিন স্ট্যাটাস যাচাই করা যাচ্ছে না। ইন্টারনেট সংযোগ পরীক্ষা করুন।" else "Unable to verify admin setup status. Check your connection.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center,
                                            color = mutedInk
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = onRetryStatusCheck,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.White,
                                                contentColor = Color.Black
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("admin_status_retry_button")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(t.retry, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                state.isAdminInitialized == false -> {
                                    Text(
                                        t.firstTimeAdminSetup,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        t.firstTimeAdminDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mutedInk
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))

                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(t.adminEmailRequired) },
                                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        colors = adminFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_setup_email_input")
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text(t.adminPasswordRequired) },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        colors = adminFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_setup_password_input")
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = confirmPassword,
                                        onValueChange = { confirmPassword = it },
                                        label = { Text(t.confirmPasswordRequired) },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        colors = adminFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_setup_confirm_input")
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Button(
                                        onClick = { onAdminSetup(email, password, confirmPassword) },
                                        enabled = !state.isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color.Black,
                                            disabledContainerColor = Color(0xFF2B2B2B),
                                            disabledContentColor = Color(0xFF888888)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("admin_setup_submit_button")
                                    ) {
                                        if (state.isBusy) {
                                            CircularProgressIndicator(
                                                color = Color.Black,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (state.isBusy) t.pleaseWait else t.createAdminBtn,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                else -> {
                                    Text(
                                        t.adminSignIn,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        t.adminSignInDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mutedInk
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))

                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(t.adminEmailRequired) },
                                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        colors = adminFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_login_email_input")
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text(t.passwordLabel) },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        colors = adminFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_login_password_input")
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Button(
                                        onClick = { onAdminSignIn(email, password) },
                                        enabled = !state.isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color.Black,
                                            disabledContainerColor = Color(0xFF2B2B2B),
                                            disabledContentColor = Color(0xFF888888)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("admin_login_submit_button")
                                    ) {
                                        if (state.isBusy) {
                                            CircularProgressIndicator(
                                                color = Color.Black,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(19.dp))
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (state.isBusy) t.pleaseWait else t.signInAdminBtn,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "Hisabnexa Admin",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF5A5A5A)
                    )
                }
            }
        }
    }
}

@Composable
fun BusinessOnboardingScreen(
    state: HisabNexaUiState,
    languageCode: String = "bn",
    onToggleLanguage: (String) -> Unit = {},
    onCreateBusiness: (String, String, String) -> Unit,
    onLogout: () -> Unit
) {
    val t = L10n.of(languageCode)
    var bizName by remember { mutableStateOf("") }
    var bizPhone by remember { mutableStateOf(state.profile?.mobileNumber.orEmpty()) }
    var bizAddress by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${t.welcomeUser}, ${state.profile?.fullName.orEmpty()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onToggleLanguage(if (languageCode == "bn") "en" else "bn") }) {
                    Icon(Icons.Rounded.Translate, contentDescription = t.languageLabel, tint = PrimaryBlue)
                }
                TextButton(onClick = onLogout) { Text(t.logout, color = ErrorRed) }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        HisabNexaCard(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
            Text(t.createBusinessTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PrimaryBlue)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                t.createBusinessDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = bizName,
                onValueChange = { bizName = it },
                label = { Text(t.businessNameReq) },
                leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("business_name_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = bizPhone,
                onValueChange = { bizPhone = it },
                label = { Text(t.businessPhoneReq) },
                leadingIcon = { Icon(Icons.Rounded.Call, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("business_phone_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = bizAddress,
                onValueChange = { bizAddress = it },
                label = { Text(t.businessAddress) },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().testTag("business_address_input")
            )
            Spacer(modifier = Modifier.height(20.dp))
            GradientPrimaryButton(
                text = if (state.isBusy) t.pleaseWait else t.createBusinessBtn,
                onClick = { onCreateBusiness(bizName, bizPhone, bizAddress) },
                enabled = !state.isBusy,
                icon = Icons.Rounded.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
                testTag = "create_business_button"
            )
        }
    }
}

@Composable
fun SubscriptionGateScreen(
    state: HisabNexaUiState,
    languageCode: String = "bn",
    onToggleLanguage: (String) -> Unit = {},
    onSubmitPayment: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onRequestRenewal: (String) -> Unit = {},
    onDismissNotice: (String) -> Unit = {},
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    val t = L10n.of(languageCode)
    val isBn = languageCode == "bn"
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val biz = state.activeBusiness
    val settings = state.appSettings
    val status = biz?.subscriptionStatus ?: "pending"
    val contactPhone = settings.contactPhone
    val months = settings.subscriptionDurationMonths.coerceAtLeast(1)
    var copiedHint by remember { mutableStateOf(false) }

    val statusColor = when (status) {
        "processing" -> RoyalBlue
        "rejected", "expired", "suspended" -> ErrorRed
        else -> WarningAmber
    }
    val statusBadgeText = when (status) {
        "pending" -> if (isBn) "পেন্ডিং" else "Pending"
        "processing" -> if (isBn) "যাচাইধীন" else "Processing"
        "expired" -> if (isBn) "মেয়াদোত্তীর্ণ" else "Expired"
        "suspended" -> if (isBn) "ব্লক" else "Blocked"
        "rejected" -> if (isBn) "রিজেক্ট" else "Rejected"
        else -> status
    }
    val headlineText = when (status) {
        "expired" -> if (isBn) "আপনার একাউন্টের মেয়াদ শেষ হয়ে গেছে" else "Your subscription has expired"
        "suspended" -> if (isBn) "আপনার একাউন্টটি ব্লক করা হয়েছে" else "Your account has been blocked"
        "rejected" -> if (isBn) "আপনার আবেদনটি বাতিল করা হয়েছে" else "Your application was rejected"
        else -> if (isBn) "আপনার একাউন্টটি পেন্ডিং আছে" else "Your account is pending approval"
    }
    val descriptionText = when (status) {
        "expired" -> if (isBn) "আপনার একাউন্টের $months মাসের মেয়াদ শেষ হয়েছে। পুনরায় চালু করতে ${CurrencyFormatter.bdt(settings.subscriptionPrice)} পরিশোধ করে রিনিউয়াল করুন।"
        else "Your $months-month subscription has expired. Pay ${CurrencyFormatter.bdt(settings.subscriptionPrice)} to renew."
        "suspended" -> if (isBn) "বিস্তারিত জানতে বা একাউন্ট পুনরায় চালু করতে নিচের নাম্বারে অ্যাডমিনের সাথে যোগাযোগ করুন।"
        else "Contact the admin phone below to reactivate your account."
        "rejected" -> state.subscriptionRequests.firstOrNull { it.rejectionReason.isNotBlank() }?.rejectionReason
            ?: if (isBn) "অনুগ্রহ করে নিচের নাম্বারে অ্যাডমিনের সাথে যোগাযোগ করুন।" else "Please contact the admin phone below."
        else -> if (isBn) "অ্যাডমিন এপ্রুভালের জন্য আপনার একাউন্টটি অপেক্ষমাণ রয়েছে। দ্রুত চালু করতে নিচের নাম্বারে যোগাযোগ করুন।"
        else "Your account is waiting for Admin approval. Contact the number below for activation."
    }

    val unreadNotice = remember(state.notifications, state.dismissedNoticeIds) {
        state.notifications.firstOrNull {
            !it.isRead && it.id !in state.dismissedNoticeIds &&
                (it.type == "admin_notice" || it.type == "subscription_rejected")
        }
    }
    if (unreadNotice != null) {
        AdminNoticePopupDialog(
            title = unreadNotice.title,
            message = unreadNotice.message,
            contactPhone = contactPhone,
            timestampLabel = DateUtils.shortDateTime(unreadNotice.createdAt),
            languageCode = languageCode,
            onDismiss = { onDismissNotice(unreadNotice.id) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                ShopLogoImage(
                    logoUrl = biz?.logoUrl,
                    contentDescription = biz?.name.orEmpty(),
                    fallbackDrawableRes = com.example.R.drawable.img_hisabnexa_logo,
                    logoVersion = state.logoVersion,
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                )
                Column {
                    Text(biz?.name.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusPillBadge(label = statusBadgeText, color = statusColor)
                }
            }
            Row {
                IconButton(onClick = { onToggleLanguage(if (isBn) "en" else "bn") }) {
                    Icon(Icons.Rounded.Translate, contentDescription = t.languageLabel, tint = PrimaryBlue)
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                }
                IconButton(onClick = onLogout) {
                    Icon(Icons.Rounded.Logout, contentDescription = t.logout, tint = ErrorRed)
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // White status card with crisp red border matching user's notice design
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(2.dp, ErrorRed),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (status) {
                            "expired" -> Icons.Rounded.EventBusy
                            "suspended" -> Icons.Rounded.Block
                            "rejected" -> Icons.Rounded.Cancel
                            else -> Icons.Rounded.HourglassTop
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = headlineText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF111111),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Text(
                    text = descriptionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF424242),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                // Subscription fee pill
                Surface(
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isBn) "${months} মাসের সাবস্ক্রিপশন ফি" else "${months}-Month Subscription Fee",
                            style = MaterialTheme.typography.labelMedium,
                            color = ErrorRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = CurrencyFormatter.bdt(settings.subscriptionPrice),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF111111)
                        )
                    }
                }

                // Single Admin Contact Phone Number Card
                Surface(
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE0E0E0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isBn) "যোগাযোগ করুন" else "Contact Us",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111111)
                        )
                        Text(
                            text = contactPhone.ifBlank {
                                if (isBn) "ফোন নাম্বার এখনো যুক্ত হয়নি" else "Phone number not configured yet"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF111111)
                        )
                        if (contactPhone.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        runCatching {
                                            val intent = android.content.Intent(
                                                android.content.Intent.ACTION_DIAL,
                                                android.net.Uri.parse("tel:${android.net.Uri.encode(contactPhone)}")
                                            ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
                                            context.startActivity(intent)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isBn) "কল করুন" else "Call", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(contactPhone))
                                        copiedHint = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF111111)),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (copiedHint) (if (isBn) "কপি হয়েছে" else "Copied") else (if (isBn) "কপি" else "Copy"),
                                        color = Color(0xFF111111),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (settings.paymentInstructions.isNotBlank()) {
                    Text(
                        text = settings.paymentInstructions,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF616161),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                if (status != "suspended") {
                    Button(
                        onClick = {
                            val note = if (status == "expired") "রিনিউয়াল অনুরোধ" else "একাউন্ট অ্যাপ্রুভাল অনুরোধ"
                            onRequestRenewal(note)
                        },
                        enabled = !state.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sub_request_renewal_button")
                    ) {
                        Icon(
                            if (status == "expired") Icons.Rounded.Autorenew else Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (status == "expired") (if (isBn) "রিনিউয়াল অনুরোধ পাঠান" else "Send Renewal Request")
                            else (if (isBn) "অ্যাডমিনকে রিমাইন্ডার পাঠান" else "Notify Admin for Approval"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "স্ট্যাটাস রিফ্রেশ করুন" else "Refresh Status", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
