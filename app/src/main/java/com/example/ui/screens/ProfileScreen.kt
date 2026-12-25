package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AdMobConfig
import com.example.config.AppDefaults
import com.example.data.model.AppConfig
import com.example.data.model.UserProfile
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.ThemeMode
import com.example.ui.components.KoriCard
import com.example.ui.components.PinLockoutBanner
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.components.SupportHelpDialog
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    themeMode: ThemeMode,
    isBusy: Boolean,
    isGuestMode: Boolean = false,
    language: AppLanguage = LocalAppLanguage.current,
    onChangeLanguage: ((AppLanguage) -> Unit)? = null,
    onRequestLogin: () -> Unit = {},
    onChangeTheme: (ThemeMode) -> Unit,
    onUpdateProfile: (fullName: String, phone: String) -> Unit,
    onOpenReferral: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSignOut: () -> Unit,
    hasWithdrawalPin: Boolean = false,
    pinLockoutRemainingSeconds: Long = 0L,
    biometricEnabled: Boolean = false,
    appConfig: AppConfig = AppConfig(),
    onPostMessage: ((String) -> Unit)? = null,
    onToggleBiometric: ((Boolean) -> Unit)? = null,
    onVerifyCurrentPin: (suspend (String) -> Boolean)? = null,
    onSaveNewPin: (suspend (String) -> Unit)? = null,
    showAdminEntry: Boolean = false,
    onOpenAdmin: (() -> Unit)? = null,
    onOpenDemoAdmin: (() -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA
    val scope = rememberCoroutineScope()
    var showEditDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    var liveLockoutSeconds by remember(pinLockoutRemainingSeconds) { mutableLongStateOf(pinLockoutRemainingSeconds) }
    LaunchedEffect(liveLockoutSeconds) {
        if (liveLockoutSeconds > 0L) {
            delay(1000L)
            liveLockoutSeconds = (liveLockoutSeconds - 1L).coerceAtLeast(0L)
        }
    }

    val displayName = profile?.fullName?.takeIf { it.isNotBlank() } ?: strings.memberFallbackName
    val email = profile?.email?.takeIf { it.isNotBlank() } ?: "Not available"
    val phone = profile?.phone?.takeIf { it.isNotBlank() } ?: strings.addPaymentNumberHint
    val createdDate = AppDefaults.formatShortDate(profile?.createdAt?.toDate()?.time)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // User Header Card or Guest Login Card
        item {
            if (isGuestMode) {
                KoriCard(
                    contentPadding = 18.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = strings.signInCardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.signInCardSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onRequestLogin,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("profile_login_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.login} / ${strings.register}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                KoriCard(contentPadding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            photoUrl = profile?.photoUrl,
                            displayName = displayName,
                            size = 64.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(status = profile?.verificationStatus ?: "UNVERIFIED")
                                Text(
                                    text = strings.joinedFormat.format(createdDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoriTheme.colors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = phone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(strings.edit)
                            }
                        }
                    }
                }
            }
        }

        // App Language Card (English / বাংলা)
        if (onChangeLanguage != null) {
            item {
                KoriCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.languageLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.languageSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppLanguage.entries.forEach { option ->
                                val selected = language == option
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onChangeLanguage(option) }
                                        .testTag("profile_lang_${option.code}"),
                                    color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    tonalElevation = if (selected) 1.dp else 0.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = option.fullLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else KoriTheme.colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Appearance Theme Card
        item {
            KoriCard(contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.themeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = themeMode == mode
                            val label = when (mode) {
                                ThemeMode.SYSTEM -> strings.themeSystem
                                ThemeMode.LIGHT -> strings.themeLight
                                ThemeMode.DARK -> strings.themeDark
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onChangeTheme(mode) },
                                color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                tonalElevation = if (selected) 1.dp else 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.primary else KoriTheme.colors.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Security: Payout PIN & Fingerprint Login (signed-in users)
        if (!isGuestMode && (onSaveNewPin != null || onToggleBiometric != null)) {
            item {
                KoriCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBangla) "অ্যাকাউন্ট নিরাপত্তা" else "Account Security",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBangla) "টাকা তোলার PIN ও ফিঙ্গারপ্রিন্ট নিয়ন্ত্রণ করুন" else "Manage payout PIN and fingerprint login",
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                        }
                    }
                    if (onSaveNewPin != null) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (hasWithdrawalPin) KoriTheme.colors.success else KoriTheme.colors.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "৪ সংখ্যার পেআউট PIN" else "4-Digit Payout PIN",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hasWithdrawalPin) {
                                        if (isBangla) "সুরক্ষিতভাবে সেট করা আছে" else "Enabled for withdrawals"
                                    } else {
                                        if (isBangla) "টাকা তোলার সুরক্ষার জন্য সেট করুন" else "Not set yet — tap to protect payouts"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KoriTheme.colors.textSecondary
                                )
                            }
                            TextButton(
                                onClick = { showPinDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_change_pin_button")
                            ) {
                                Text(
                                    text = if (hasWithdrawalPin) {
                                        if (isBangla) "পরিবর্তন" else "Change"
                                    } else {
                                        if (isBangla) "সেট করুন" else "Set PIN"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (onToggleBiometric != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "ফিঙ্গারপ্রিন্ট লগইন" else "Fingerprint Login",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (biometricEnabled) {
                                        if (isBangla) "দ্রুত ও নিরাপদ প্রবেশ চালু আছে" else "Quick biometric unlock enabled"
                                    } else {
                                        if (isBangla) "বন্ধ আছে — চালু করতে টগল করুন" else "Disabled — toggle to turn on"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KoriTheme.colors.textSecondary
                                )
                            }
                            Switch(
                                checked = biometricEnabled,
                                onCheckedChange = onToggleBiometric,
                                modifier = Modifier.testTag("profile_biometric_switch")
                            )
                        }
                    }
                }
            }
        }

        // Menu Links
        item {
            KoriCard(contentPadding = 6.dp) {
                if (showAdminEntry && onOpenAdmin != null) {
                    ProfileMenuRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = strings.adminConsole,
                        subtitle = strings.adminConsoleSubtitle,
                        onClick = onOpenAdmin
                    )
                    HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                } else if (onOpenDemoAdmin != null) {
                    ProfileMenuRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = if (isBangla) "অ্যাডমিন প্যানেল ডেমো দেখুন" else "Admin Console Demo Preview",
                        subtitle = if (isBangla) "লোকাল প্রিভিউ — কোনো আসল ডেটা পরিবর্তন হবে না" else "Local sandbox preview — no real data changes",
                        onClick = onOpenDemoAdmin,
                        modifier = Modifier.testTag("profile_demo_admin_button")
                    )
                    HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                }
                ProfileMenuRow(
                    icon = Icons.Rounded.CardGiftcard,
                    title = strings.referralMenu,
                    subtitle = if (isGuestMode) strings.guestBannerTitle else "${strings.referralCodePrefix} ${profile?.referralCode ?: "..."}",
                    onClick = onOpenReferral
                )
                HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                ProfileMenuRow(
                    icon = Icons.Rounded.Notifications,
                    title = strings.notificationsMenu,
                    subtitle = strings.notificationsMenuSubtitle,
                    onClick = onOpenNotifications
                )
                HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                ProfileMenuRow(
                    icon = Icons.Rounded.Security,
                    title = strings.securityMenuTitle,
                    subtitle = if (AdMobConfig.USE_TEST_ADS) strings.securityMenuSubtitleTest else strings.securityMenuSubtitleLive,
                    onClick = {
                        infoDialog = strings.securityMenuTitle to if (isBangla) {
                            "• আপনার সব ওয়ালেট ব্যালেন্স সার্ভার-নিরাপদ Firestore-এ সংরক্ষিত; অ্যাপ থেকে পরিবর্তন করা সম্ভব নয়।\n\n" +
                                "• দৈনিক চেক-ইন ও সার্ভেতে ইউনিক আইডি ব্যবহার করা হয় যাতে ডুপ্লিকেট দাবি না হয়।\n\n" +
                                "• নিজে নিজেকে রেফার করা স্বয়ংক্রিয়ভাবে ব্লক করা হয়।\n\n" +
                                "• আপনার ৪ সংখ্যার পেআউট PIN ফোনে সল্টেড SHA-256 হ্যাশ হিসেবে নিরাপদে রাখা হয়।"
                        } else {
                            "• All wallet balances live in server-only Firestore documents and cannot be edited from the app.\n\n" +
                                "• Daily check-ins and surveys use unique IDs to prevent duplicate reward claims.\n\n" +
                                "• Referral codes block self-referrals directly in Firestore security rules.\n\n" +
                                "• Your 4-digit payout PIN is hashed with salted PBKDF2 (60,000 rounds) and local numbers are encrypted via Android Keystore AES-256-GCM.\n\n" +
                                "• 5 consecutive wrong PIN attempts trigger a 5-minute security cooldown."
                        }
                    }
                )
                HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                ProfileMenuRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = strings.helpSupport,
                    subtitle = if (isBangla) "টেলিগ্রাম, হোয়াটসঅ্যাপ, ইমেইল ও FAQ" else "Telegram, WhatsApp, Email & FAQ",
                    onClick = { showSupportDialog = true }
                )
                HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                ProfileMenuRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = strings.privacyPolicy,
                    subtitle = strings.privacyPolicySubtitle,
                    onClick = {
                        infoDialog = strings.privacyPolicy to if (isBangla) {
                            "IncomeKori প্রতিটি ব্যবহারকারীর প্রোফাইল, পেমেন্ট নম্বর ও কাজের ইতিহাস আলাদা করে আপনার Firebase অ্যাকাউন্টের অধীনে নিরাপদ রাখে।\n\nঅন্য কোনো ব্যবহারকারী আপনার ইমেইল, ফোন নম্বর, ব্যালেন্স বা উইথড্র হিস্ট্রি দেখতে পারে না। আমরা কখনোই ব্যক্তিগত তথ্য বিক্রি করি না।"
                        } else {
                            "IncomeKori isolates every user profile, payout number, and claim history under your authenticated Firebase UID.\n\nOther users cannot read your email, phone number, wallet balance, or withdrawal history. We never sell personal data."
                        }
                    }
                )
                HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                ProfileMenuRow(
                    icon = Icons.Rounded.Description,
                    title = strings.termsConditions,
                    subtitle = strings.termsConditionsSubtitle,
                    onClick = {
                        infoDialog = strings.termsConditions to if (isBangla) {
                            "১. প্রতি ব্যবহারকারীর জন্য একটি অ্যাকাউন্ট। একাধিক অ্যাকাউন্ট, VPN অপব্যবহার বা ভুয়া স্ক্রিনশট দিলে প্রুফ বাতিল বা অ্যাকাউন্ট সাসপেন্ড করা হবে।\n\n" +
                                "২. সার্ভার যাচাই বা অ্যাডমিন অনুমোদনের পরই রিওয়ার্ড ব্যালেন্সে যোগ হবে।\n\n" +
                                "৩. নিজে নিজেকে রেফার করা সম্পূর্ণ নিষিদ্ধ এবং স্বয়ংক্রিয়ভাবে ব্লক হয়।\n\n" +
                                "৪. সর্বনিম্ন উত্তোলনের পরিমাণ ${AppDefaults.formatCurrency(AppDefaults.MIN_WITHDRAWAL_AMOUNT)}।"
                        } else {
                            "1. One account per user. Multiple accounts, VPN abuse, or fake task proofs result in rejection or account suspension.\n\n" +
                                "2. Rewards are credited only after server verification or admin approval.\n\n" +
                                "3. Self-referrals are automatically blocked.\n\n" +
                                "4. Minimum withdrawal is ${AppDefaults.formatCurrency(AppDefaults.MIN_WITHDRAWAL_AMOUNT)}."
                        }
                    }
                )
            }
        }

        // Sign Out Button (authenticated / demo only)
        if (!isGuestMode) {
            item {
                OutlinedButton(
                    onClick = { confirmLogout = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KoriTheme.colors.danger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("profile_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(profile?.fullName.orEmpty()) }
        var phoneInput by remember { mutableStateOf(profile?.phone.orEmpty()) }
        val phoneValid = phoneInput.isBlank() || AppDefaults.BD_PHONE_REGEX.matches(phoneInput.trim())

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(strings.editProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 80) nameInput = it },
                        label = { Text(strings.fullNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { if (it.length <= 11 && it.all(Char::isDigit)) phoneInput = it },
                        label = { Text(strings.mobileNumberBdLabel) },
                        placeholder = { Text("017XXXXXXXX") },
                        singleLine = true,
                        isError = !phoneValid,
                        supportingText = if (!phoneValid) {
                            { Text(strings.phoneErrorMsg) }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEditDialog = false
                        onUpdateProfile(nameInput, phoneInput)
                    },
                    enabled = nameInput.trim().length >= 2 && phoneValid && !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    infoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = { infoDialog = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.close)
                }
            }
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(strings.signOutConfirmTitle) },
            text = { Text(strings.signOutConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmLogout = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.danger),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.signOut)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmLogout = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showPinDialog && onSaveNewPin != null) {
        var currentPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        var savingPin by remember { mutableStateOf(false) }
        val isLockedOut = liveLockoutSeconds > 0L

        AlertDialog(
            onDismissRequest = { if (!savingPin) showPinDialog = false },
            title = {
                Text(
                    if (hasWithdrawalPin) {
                        if (isBangla) "পেআউট PIN পরিবর্তন করুন" else "Change Payout PIN"
                    } else {
                        if (isBangla) "৪ সংখ্যার PIN সেট করুন" else "Set 4-Digit Payout PIN"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isLockedOut) {
                        PinLockoutBanner(
                            remainingSeconds = liveLockoutSeconds,
                            isBangla = isBangla
                        )
                    }
                    if (hasWithdrawalPin && onVerifyCurrentPin != null) {
                        OutlinedTextField(
                            value = currentPin,
                            enabled = !isLockedOut && !savingPin,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { currentPin = it; pinError = null } },
                            label = { Text(if (isBangla) "বর্তমান PIN" else "Current PIN") },
                            placeholder = { Text("••••") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_current_pin_input")
                        )
                    }
                    OutlinedTextField(
                        value = newPin,
                        enabled = !isLockedOut && !savingPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { newPin = it; pinError = null } },
                        label = { Text(if (isBangla) "নতুন ৪ সংখ্যার PIN" else "New 4-Digit PIN") },
                        placeholder = { Text("••••") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_new_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        enabled = !isLockedOut && !savingPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { confirmPin = it; pinError = null } },
                        label = { Text(if (isBangla) "নতুন PIN আবার লিখুন" else "Confirm New PIN") },
                        placeholder = { Text("••••") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_confirm_pin_input")
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(
                            text = pinError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = KoriTheme.colors.danger
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isLockedOut && !savingPin,
                    onClick = {
                        when {
                            hasWithdrawalPin && onVerifyCurrentPin != null && currentPin.length != 4 -> {
                                pinError = if (isBangla) "বর্তমান ৪ সংখ্যার PIN লিখুন।" else "Enter your current 4-digit PIN."
                            }
                            newPin.length != 4 -> {
                                pinError = if (isBangla) "নতুন PIN অবশ্যই ৪ সংখ্যার হতে হবে।" else "New PIN must be exactly 4 digits."
                            }
                            newPin != confirmPin -> {
                                pinError = if (isBangla) "নতুন PIN দুটি মেলেনি।" else "PIN confirmation does not match."
                            }
                            else -> {
                                savingPin = true
                                scope.launch {
                                    val ok = if (hasWithdrawalPin && onVerifyCurrentPin != null) {
                                        onVerifyCurrentPin(currentPin)
                                    } else true
                                    if (!ok) {
                                        savingPin = false
                                        pinError = if (isBangla) "বর্তমান PIN সঠিক নয়।" else "Current PIN is incorrect."
                                    } else {
                                        onSaveNewPin(newPin)
                                        savingPin = false
                                        showPinDialog = false
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_save_pin_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !savingPin,
                    onClick = { showPinDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showSupportDialog) {
        SupportHelpDialog(
            appConfig = appConfig,
            userEmail = if (isGuestMode) "" else email,
            onPostMessage = onPostMessage,
            onDismiss = { showSupportDialog = false }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = KoriTheme.colors.textSecondary
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = KoriTheme.colors.textTertiary
        )
    }
}
