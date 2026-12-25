package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.config.AppDefaults
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.RewardClaim
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionRecord
import com.example.data.model.UserProfile
import com.example.data.model.WalletSummary
import com.example.data.prefs.AppLanguage
import com.example.ui.components.BrandingImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.ui.components.MetricPill
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LanguageTogglePill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme

private data class HomeActivityItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val credit: Boolean,
    val status: String,
    val timestampMillis: Long,
)

@Composable
fun HomeScreen(
    profile: UserProfile?,
    wallet: WalletSummary,
    transactions: List<TransactionRecord>,
    rewardClaims: List<RewardClaim>,
    taskSubmissions: List<TaskSubmission>,
    announcements: List<Announcement>,
    unreadNotificationsCount: Int,
    homeHeroBanner: String = "",
    appConfig: AppConfig = AppConfig(),
    isBusy: Boolean,
    isGuestMode: Boolean = false,
    language: AppLanguage = LocalAppLanguage.current,
    onChangeLanguage: ((AppLanguage) -> Unit)? = null,
    onRequestLogin: () -> Unit = {},
    onClaimDailyCheckin: (dayNumber: Int, rewardAmount: Double) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenReferral: () -> Unit,
    onNavigateEarn: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateWallet: () -> Unit,
    onNavigateProfile: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isBangla = language == AppLanguage.BANGLA
    val uriHandler = LocalUriHandler.current
    var updateBannerDismissed by remember(appConfig.latestVersionCode, appConfig.updateMessage) { mutableStateOf(false) }
    val showUpdateBanner = appConfig.updateBannerEnabled &&
        (appConfig.latestVersionCode > BuildConfig.VERSION_CODE || appConfig.updateMessage.isNotBlank()) &&
        (appConfig.forceUpdate || !updateBannerDismissed)
    val displayName = if (isGuestMode) {
        strings.appName
    } else {
        profile?.fullName?.takeIf { it.isNotBlank() } ?: strings.memberFallbackName
    }
    val firstName = if (isGuestMode) strings.appName else displayName.substringBefore(" ")
    val todayKey = AppDefaults.todayDateKey()
    val todayCheckinClaim = rewardClaims.firstOrNull {
        it.claimType == "CHECKIN" && it.claimDateKey == todayKey
    }
    val streakDay = ((wallet.checkinStreak.toInt()) % AppDefaults.WEEKLY_CHECKIN_REWARDS.size) + 1
    val todayCheckinReward = AppDefaults.WEEKLY_CHECKIN_REWARDS[streakDay - 1]

    val pendingClaimsAmount = rewardClaims.filter { it.status == "PENDING" }.sumOf { it.rewardAmount } +
        taskSubmissions.filter { it.status == "PENDING" }.sumOf { it.rewardAmount }
    val displayPending = wallet.pendingBalance + pendingClaimsAmount
    val completedTasks = wallet.completedTasksCount.toInt() +
        taskSubmissions.count { it.status == "APPROVED" }

    val dailyGoal = when {
        appConfig.dailyEarningGoal > 0.0 -> appConfig.dailyEarningGoal
        wallet.dailyGoal > 0.0 -> wallet.dailyGoal
        else -> AppDefaults.DAILY_EARNING_GOAL
    }
    val rawProgress = (wallet.todayEarned / dailyGoal).toFloat().coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 700),
        label = "daily_progress"
    )

    val recentActivity = buildList {
        transactions.take(5).forEach { tx ->
            add(
                HomeActivityItem(
                    id = "tx_${tx.id}",
                    title = tx.title,
                    subtitle = AppDefaults.formatDateTime(tx.createdAt?.toDate()?.time),
                    amount = tx.amount,
                    credit = tx.credit,
                    status = tx.status,
                    timestampMillis = tx.createdAt?.toDate()?.time ?: 0L
                )
            )
        }
        rewardClaims.take(4).forEach { claim ->
            add(
                HomeActivityItem(
                    id = "cl_${claim.id}",
                    title = claim.title,
                    subtitle = "${claim.claimType.replace('_', ' ')} • ${AppDefaults.formatDateTime(claim.createdAt?.toDate()?.time)}",
                    amount = claim.rewardAmount,
                    credit = true,
                    status = claim.status,
                    timestampMillis = claim.createdAt?.toDate()?.time ?: 0L
                )
            )
        }
        taskSubmissions.take(3).forEach { sub ->
            add(
                HomeActivityItem(
                    id = "ts_${sub.id}",
                    title = sub.taskTitle,
                    subtitle = "Task • ${AppDefaults.formatDateTime(sub.createdAt?.toDate()?.time)}",
                    amount = sub.rewardAmount,
                    credit = true,
                    status = sub.status,
                    timestampMillis = sub.createdAt?.toDate()?.time ?: 0L
                )
            )
        }
    }.sortedByDescending { it.timestampMillis }.take(5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row (compact & safe on 360dp narrow screens)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    photoUrl = profile?.photoUrl,
                    displayName = displayName,
                    size = 44.dp,
                    modifier = Modifier
                        .clickable(onClick = onNavigateProfile)
                        .testTag("home_avatar_button")
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGuestMode) strings.guestMode else strings.welcomeBack,
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = firstName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isGuestMode && profile?.verificationStatus == "VERIFIED") {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Verified account",
                                tint = KoriTheme.colors.success,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                if (onChangeLanguage != null) {
                    Spacer(Modifier.width(6.dp))
                    LanguageTogglePill(
                        language = language,
                        onToggle = onChangeLanguage
                    )
                }
                Spacer(Modifier.width(6.dp))
                if (isGuestMode) {
                    Button(
                        onClick = onRequestLogin,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_login_button")
                    ) {
                        Text(
                            text = strings.login,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                    ) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge(
                                            containerColor = KoriTheme.colors.danger,
                                            contentColor = Color.White
                                        ) {
                                            Text(
                                                text = if (unreadNotificationsCount > 9) "9+" else unreadNotificationsCount.toString()
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = strings.notificationsMenu,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Admin-Controlled Maintenance Notice Banner
        if (appConfig.maintenanceMode) {
            item {
                KoriCard(
                    contentPadding = 14.dp,
                    containerColor = KoriTheme.colors.dangerContainer,
                    modifier = Modifier.testTag("home_maintenance_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(KoriTheme.colors.danger.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Build,
                                contentDescription = null,
                                tint = KoriTheme.colors.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBangla) "রক্ষণাবেক্ষণ চলছে" else "Maintenance Notice",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KoriTheme.colors.danger
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = appConfig.maintenanceMessage.ifBlank {
                                    if (isBangla) "অ্যাপটি আপডেট করা হচ্ছে। কিছুক্ষণ পরে আবার চেষ্টা করুন।"
                                    else "We are improving the app. Please check back shortly."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Admin-Controlled App Update Notice Banner
        if (showUpdateBanner) {
            item {
                KoriCard(
                    contentPadding = 14.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.testTag("home_update_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isBangla) "নতুন আপডেট এসেছে" else "Update Available",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "v${appConfig.latestVersionName.ifBlank { "1.0" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (appConfig.forceUpdate) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = KoriTheme.colors.danger
                                    ) {
                                        Text(
                                            text = if (isBangla) "বাধ্যতামূলক" else "REQUIRED",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = appConfig.updateMessage.ifBlank {
                                    if (isBangla) "নতুন ফিচার ও দ্রুত পেমেন্টের জন্য অ্যাপটি আপডেট করুন।"
                                    else "Install the latest version for new features and improvements."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                            if (appConfig.updateUrl.startsWith("https://") || appConfig.updateUrl.startsWith("http://")) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        try {
                                            uriHandler.openUri(appConfig.updateUrl.trim())
                                        } catch (_: Exception) {
                                            // Ignored if no browser available
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("home_update_now_button")
                                ) {
                                    Text(
                                        text = if (isBangla) "এখনই আপডেট করুন" else "Update Now",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        if (!appConfig.forceUpdate) {
                            IconButton(
                                onClick = { updateBannerDismissed = true },
                                modifier = Modifier.testTag("home_update_dismiss_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isBangla) "বন্ধ করুন" else "Dismiss update notice",
                                    tint = KoriTheme.colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Guest Browsing Banner
        if (isGuestMode) {
            item {
                KoriCard(
                    contentPadding = 14.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    onClick = onRequestLogin
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.guestBannerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.guestBannerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = strings.login,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Hero Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
            ) {
                BrandingImage(
                    source = homeHeroBanner,
                    fallbackRes = R.drawable.img_hero_fintech_1798034291207,
                    contentDescription = "Income Kori wallet background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xD92D1D82),
                                    Color(0x994B30D6),
                                    Color(0x662D1D82)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.availableBalance,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE3DCFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = KoriTheme.colors.success,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${strings.pendingLabel} ${AppDefaults.formatCurrency(displayPending)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = AppDefaults.formatCurrency(wallet.availableBalance),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${strings.todaysEarnings}: ${AppDefaults.formatCurrency(wallet.todayEarned)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD6CCFF)
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroQuickButton(
                            label = strings.withdrawBtn,
                            icon = Icons.Rounded.AccountBalanceWallet,
                            onClick = onNavigateWallet,
                            primary = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_withdraw_cta")
                        )
                        HeroQuickButton(
                            label = strings.watchAdsBtn,
                            icon = Icons.Rounded.PlayCircle,
                            onClick = onNavigateEarn,
                            primary = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_watch_ads_cta")
                        )
                    }
                }
            }
        }

        // Live Admin Notice / Announcement Banner
        val activeNotices = announcements
            .filter { it.active }
            .sortedByDescending { it.priority == "IMPORTANT" }
        if (activeNotices.isNotEmpty()) {
            item {
                var activeNoticeIndex by remember(activeNotices.size) { mutableIntStateOf(0) }
                val safeIndex = activeNoticeIndex.coerceIn(0, activeNotices.lastIndex)
                val ann = activeNotices[safeIndex]
                val isImportant = ann.priority == "IMPORTANT"
                val accentColor = if (isImportant) KoriTheme.colors.warning else MaterialTheme.colorScheme.primary
                val bgColor = if (isImportant) {
                    KoriTheme.colors.warningContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                }

                KoriCard(
                    contentPadding = 14.dp,
                    containerColor = bgColor,
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_live_notice_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = if (isBangla) "লাইভ নোটিশ" else "Live notice",
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = accentColor,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                        Text(
                                            text = when {
                                                isImportant && isBangla -> "জরুরি নোটিশ"
                                                isImportant -> "IMPORTANT"
                                                isBangla -> "লাইভ নোটিশ"
                                                else -> "LIVE NOTICE"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (activeNotices.size > 1) {
                                    Text(
                                        text = "${safeIndex + 1}/${activeNotices.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KoriTheme.colors.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = ann.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (activeNotices.size > 1) {
                            IconButton(
                                onClick = {
                                    activeNoticeIndex = (safeIndex + 1) % activeNotices.size
                                },
                                modifier = Modifier.testTag("home_notice_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = if (isBangla) "পরবর্তী নোটিশ" else "Next notice",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricPill(
                    label = strings.lifetimeEarned,
                    value = AppDefaults.formatCurrency(wallet.totalEarned),
                    icon = Icons.Rounded.TrendingUp,
                    accent = KoriTheme.colors.success,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = strings.completedTasks,
                    value = completedTasks.toString(),
                    icon = Icons.Rounded.AssignmentTurnedIn,
                    accent = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Progress + Check-in Card
        item {
            KoriCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.dailyGoal,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.verifiedTodayFormat.format(
                                AppDefaults.formatCurrency(wallet.todayEarned),
                                AppDefaults.formatCurrency(dailyGoal)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = KoriTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = KoriTheme.colors.warningContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = KoriTheme.colors.warning,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.streakShortFormat.format(wallet.checkinStreak.toInt()),
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriTheme.colors.warning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = KoriTheme.colors.success,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (todayCheckinClaim != null) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = if (todayCheckinClaim != null) KoriTheme.colors.success else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.dayCheckinRewardFormat.format(streakDay),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (todayCheckinClaim != null) {
                                    strings.submittedTodayFormat.format(todayCheckinClaim.status)
                                } else {
                                    strings.claimDailyBonusFormat.format(AppDefaults.formatCurrency(todayCheckinReward))
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onClaimDailyCheckin(streakDay, todayCheckinReward) },
                            enabled = todayCheckinClaim == null && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                disabledContainerColor = KoriTheme.colors.successContainer,
                                disabledContentColor = KoriTheme.colors.success
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_checkin_button")
                        ) {
                            Text(
                                text = if (todayCheckinClaim != null) strings.claimedToday else strings.claimNow,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Referral Bonus Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenReferral)
                    .testTag("home_referral_banner")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_referral_gift_1798034292076),
                    contentDescription = "Referral bonus banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xEB3D24B5),
                                    Color(0xAD6C4DFF),
                                    Color(0x286C4DFF)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .fillMaxWidth(0.70f)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = Color(0xFFFFD66B),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.referralBonusBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val liveRefBonus = if (appConfig.referralBonusAmount > 0.0) appConfig.referralBonusAmount else AppDefaults.REFERRAL_BONUS_AMOUNT
                    Text(
                        text = strings.inviteFriendsRewardFormat.format(AppDefaults.formatCurrency(liveRefBonus)),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.shareCodeBtn,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFEDE8FF)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Featured Opportunities
        item {
            SectionHeader(title = strings.quickEarn)
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    val liveAdReward = if (appConfig.adRewardAmount > 0.0) appConfig.adRewardAmount else 2.0
                    OpportunityCard(
                        title = strings.watchAdsBtn,
                        subtitle = strings.watchAdsSubtitle,
                        reward = "+${AppDefaults.formatCurrency(liveAdReward)} ${strings.perAdSuffix}",
                        icon = Icons.Rounded.PlayCircle,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateEarn,
                        modifier = Modifier.width(148.dp)
                    )
                }
                item {
                    OpportunityCard(
                        title = strings.surveysLabel,
                        subtitle = strings.surveysSubtitle,
                        reward = "${strings.upToPrefix} ${AppDefaults.formatCurrency(30.0)}",
                        icon = Icons.Rounded.Quiz,
                        tint = KoriTheme.colors.success,
                        onClick = onNavigateEarn,
                        modifier = Modifier.width(148.dp)
                    )
                }
                item {
                    OpportunityCard(
                        title = strings.navTasks,
                        subtitle = strings.tasksSubtitleShort,
                        reward = "${strings.upToPrefix} ${AppDefaults.formatCurrency(45.0)}",
                        icon = Icons.Rounded.AssignmentTurnedIn,
                        tint = KoriTheme.colors.warning,
                        onClick = onNavigateTasks,
                        modifier = Modifier.width(148.dp)
                    )
                }
            }
        }

        // Recent Activity
        item {
            SectionHeader(
                title = strings.recentActivity,
                actionLabel = strings.viewWallet,
                onAction = onNavigateWallet
            )
        }

        if (recentActivity.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noActivityYet,
                    subtitle = strings.noActivitySubtitle
                )
            }
        } else {
            items(recentActivity, key = { it.id }) { item ->
                KoriCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (item.credit) KoriTheme.colors.successContainer
                                    else KoriTheme.colors.dangerContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (item.credit) Icons.Rounded.TrendingUp else Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (item.credit) KoriTheme.colors.success else KoriTheme.colors.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${if (item.credit) "+" else "-"}${AppDefaults.formatCurrency(item.amount)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.credit) KoriTheme.colors.success else KoriTheme.colors.danger,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            StatusBadge(status = item.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroQuickButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    primary: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (primary) Color.White else Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primary) MaterialTheme.colorScheme.primary else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (primary) MaterialTheme.colorScheme.primary else Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OpportunityCard(
    title: String,
    subtitle: String,
    reward: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KoriCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 12.dp
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = KoriTheme.colors.textTertiary,
            maxLines = 1
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = reward,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
