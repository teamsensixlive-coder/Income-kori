package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.config.AdMobConfig
import com.example.config.AppDefaults
import com.example.data.model.AppBranding
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardClaim
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionRecord
import com.example.data.model.UserProfile
import com.example.data.model.WalletSummary
import com.example.data.model.WithdrawalRequest
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.ThemeMode
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.state.AppRoutes
import com.example.ui.theme.KoriTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.util.Date

private data class DemoNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val demoTabs = listOf(
    DemoNavTab(AppRoutes.ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    DemoNavTab(AppRoutes.ROUTE_EARN, "Earn", Icons.Rounded.MonetizationOn, Icons.Outlined.MonetizationOn, "nav_earn"),
    DemoNavTab(AppRoutes.ROUTE_TASKS, "Tasks", Icons.Rounded.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn, "nav_tasks"),
    DemoNavTab(AppRoutes.ROUTE_WALLET, "Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    DemoNavTab(AppRoutes.ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
)

/**
 * Purely local, in-memory preview shell so users who cannot complete Google Sign-In
 * on an emulator or test device can explore every screen without touching Firebase Auth
 * or Firestore. No credentials are spoofed and no cloud reads/writes are executed.
 */
@Composable
fun DemoIncomeKoriApp(
    themeMode: ThemeMode,
    language: AppLanguage = LocalAppLanguage.current,
    branding: AppBranding = AppBranding(),
    startOnAdmin: Boolean = false,
    onSaveBranding: (AppBranding) -> Unit = {},
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit = {},
    onExitDemo: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val nowTs = remember { Timestamp(Date()) }
    val earlierTs = remember { Timestamp(Date(System.currentTimeMillis() - 86_400_000L)) }

    var profile by remember {
        mutableStateOf(
            UserProfile(
                id = "demo_local",
                userId = "demo_local",
                fullName = "Demo Explorer",
                email = "Preview Mode (No Google Account)",
                phone = "01700000000",
                referralCode = "KORI2026",
                verificationStatus = "UNVERIFIED",
                accountStatus = "ACTIVE",
                createdAt = earlierTs
            )
        )
    }

    var wallet by remember {
        mutableStateOf(
            WalletSummary(
                userId = "demo_local",
                availableBalance = 245.0,
                pendingBalance = 35.0,
                totalEarned = 580.0,
                totalWithdrawn = 300.0,
                todayEarned = 32.0,
                dailyGoal = 100.0,
                completedTasksCount = 6L,
                checkinStreak = 3L,
                adsWatchedToday = 2L,
                dailyAdLimit = 10L
            )
        )
    }

    var transactions by remember {
        mutableStateOf(
            listOf(
                TransactionRecord(
                    id = "tx_demo_1",
                    userId = "demo_local",
                    title = "Survey: Mobile Wallet Habits",
                    category = "SURVEY",
                    amount = 20.0,
                    credit = true,
                    status = "APPROVED",
                    createdAt = nowTs
                ),
                TransactionRecord(
                    id = "tx_demo_2",
                    userId = "demo_local",
                    title = "Daily Check-in Day 3",
                    category = "CHECKIN",
                    amount = 10.0,
                    credit = true,
                    status = "APPROVED",
                    createdAt = nowTs
                ),
                TransactionRecord(
                    id = "tx_demo_3",
                    userId = "demo_local",
                    title = "bKash Withdrawal Payout",
                    category = "WITHDRAWAL",
                    amount = 300.0,
                    credit = false,
                    status = "PAID",
                    createdAt = earlierTs
                )
            )
        )
    }

    var rewardClaims by remember { mutableStateOf<List<RewardClaim>>(emptyList()) }

    var taskSubmissions by remember {
        mutableStateOf(
            listOf(
                TaskSubmission(
                    id = "sub_demo_pending_1",
                    userId = "demo_user_2",
                    taskId = "task_social_fb",
                    taskTitle = "Follow Official Facebook Page",
                    category = "Social Media",
                    rewardAmount = 15.0,
                    proofNote = "Followed with @rafiq_bd and liked the pinned post.",
                    status = "PENDING",
                    createdAt = nowTs
                ),
                TaskSubmission(
                    id = "sub_demo_1",
                    userId = "demo_local",
                    taskId = "task_social_fb",
                    taskTitle = "Follow Official Facebook Page",
                    category = "Social Media",
                    rewardAmount = 15.0,
                    proofNote = "@demo_explorer",
                    status = "APPROVED",
                    adminNote = "Sample approved proof",
                    createdAt = earlierTs
                )
            )
        )
    }

    var withdrawals by remember {
        mutableStateOf(
            listOf(
                WithdrawalRequest(
                    id = "wd_demo_pending_1",
                    userId = "demo_user_2",
                    method = "Nagad",
                    paymentNumber = "01812345678",
                    amount = 200.0,
                    status = "PENDING",
                    note = "Personal Nagad account",
                    createdAt = nowTs
                ),
                WithdrawalRequest(
                    id = "wd_demo_1",
                    userId = "demo_local",
                    method = "bKash",
                    paymentNumber = "01700000000",
                    amount = 300.0,
                    status = "PAID",
                    note = "Sample payout record",
                    createdAt = earlierTs
                )
            )
        )
    }

    var notifications by remember {
        mutableStateOf(
            listOf(
                AppNotification(
                    id = "notif_demo_1",
                    userId = "demo_local",
                    title = "Welcome to Demo Preview",
                    body = "You are exploring sample data locally. Sign in with Google anytime to save real data.",
                    type = "ANNOUNCEMENT",
                    read = false,
                    createdAt = nowTs
                ),
                AppNotification(
                    id = "notif_demo_2",
                    userId = "demo_local",
                    title = "Sample Payout Completed",
                    body = "bKash payout of ৳300 marked as Paid (demo example).",
                    type = "WITHDRAWAL",
                    read = true,
                    createdAt = earlierTs
                )
            )
        )
    }

    val referrals = remember {
        listOf(
            ReferralRecord(
                id = "ref_demo_1",
                userId = "demo_local",
                invitedName = "Sample Friend A",
                status = "QUALIFIED",
                bonusAmount = AppDefaults.REFERRAL_BONUS_AMOUNT,
                createdAt = earlierTs
            ),
            ReferralRecord(
                id = "ref_demo_2",
                userId = "demo_local",
                invitedName = "Sample Friend B",
                status = "PENDING",
                bonusAmount = AppDefaults.REFERRAL_BONUS_AMOUNT,
                createdAt = nowTs
            )
        )
    }

    var selectedCategory by remember { mutableStateOf("All") }
    var demoTasks by remember {
        mutableStateOf(
            AppDefaults.starterTasks.mapIndexed { idx, task ->
                if (idx == 0) {
                    task.copy(
                        maxSlots = 50L,
                        completedSlots = 18L,
                        steps = "Open the official page link\nFollow and like the pinned post\nTake a clear screenshot and upload it"
                    )
                } else task
            }
        )
    }
    var demoSurveys by remember { mutableStateOf(AppDefaults.starterSurveys) }
    var demoAnnouncements by remember { mutableStateOf(AppDefaults.starterAnnouncements) }
    var demoAppConfig by remember {
        mutableStateOf(
            AppConfig(
                maintenanceMode = false,
                maintenanceMessage = "Scheduled maintenance in progress. Payouts resume shortly.",
                minWithdrawalAmount = AppDefaults.MIN_WITHDRAWAL_AMOUNT,
                dailyEarningGoal = AppDefaults.DAILY_EARNING_GOAL,
                dailyAdLimit = AdMobConfig.DEFAULT_DAILY_AD_LIMIT.toLong(),
                adRewardAmount = AdMobConfig.DEFAULT_AD_REWARD_AMOUNT,
                referralBonusAmount = AppDefaults.REFERRAL_BONUS_AMOUNT,
                updateBannerEnabled = true,
                latestVersionCode = 2L,
                latestVersionName = "1.1",
                updateMessage = "Demo preview: Update notice banner controlled by Admin!",
                updateUrl = "https://github.com",
                supportTelegramUrl = "https://t.me/incomekori_support",
                supportWhatsappUrl = "01700000000",
                supportEmail = AppDefaults.SUPPORT_EMAIL
            )
        )
    }
    var demoUsers by remember {
        mutableStateOf(
            listOf(
                UserProfile(
                    id = "demo_local",
                    userId = "demo_local",
                    fullName = "Demo Explorer",
                    email = "demo@incomekori.app",
                    phone = "01700000000",
                    referralCode = "KORI2026",
                    verificationStatus = "UNVERIFIED",
                    accountStatus = "ACTIVE",
                    createdAt = earlierTs
                ),
                UserProfile(
                    id = "demo_user_2",
                    userId = "demo_user_2",
                    fullName = "Rafiq Islam",
                    email = "rafiq@example.com",
                    phone = "01812345678",
                    referralCode = "IKRAFIQ9",
                    verificationStatus = "VERIFIED",
                    accountStatus = "ACTIVE",
                    createdAt = earlierTs
                )
            )
        )
    }
    var demoWallets by remember {
        mutableStateOf(
            listOf(
                WalletSummary(
                    id = "demo_local",
                    userId = "demo_local",
                    availableBalance = 245.0,
                    pendingBalance = 35.0,
                    totalEarned = 580.0,
                    totalWithdrawn = 300.0
                ),
                WalletSummary(
                    id = "demo_user_2",
                    userId = "demo_user_2",
                    availableBalance = 420.0,
                    pendingBalance = 15.0,
                    totalEarned = 920.0,
                    totalWithdrawn = 500.0
                )
            )
        )
    }

    fun showDemoFeedback(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.ROUTE_HOME
    val showBottomBar = demoTabs.any { it.route == currentRoute }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(color = KoriTheme.colors.cardBorder, thickness = 1.dp)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        val localizedTabs = remember(strings) {
                            listOf(
                                DemoNavTab(AppRoutes.ROUTE_HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
                                DemoNavTab(AppRoutes.ROUTE_EARN, strings.navEarn, Icons.Rounded.MonetizationOn, Icons.Outlined.MonetizationOn, "nav_earn"),
                                DemoNavTab(AppRoutes.ROUTE_TASKS, strings.navTasks, Icons.Rounded.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn, "nav_tasks"),
                                DemoNavTab(AppRoutes.ROUTE_WALLET, strings.navWallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
                                DemoNavTab(AppRoutes.ROUTE_PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
                            )
                        }
                        localizedTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                alwaysShowLabel = true,
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1, softWrap = false) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = KoriTheme.colors.textSecondary,
                                    unselectedTextColor = KoriTheme.colors.textSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .then(if (!showBottomBar) Modifier.navigationBarsPadding() else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Persistent Demo Mode indicator banner
            Surface(
                color = KoriTheme.colors.warningContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Demo preview mode",
                            tint = KoriTheme.colors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.demoPreviewBanner,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onExitDemo,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("demo_exit_button")
                    ) {
                        Text(
                            text = strings.login,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            HorizontalDivider(color = KoriTheme.colors.warning.copy(alpha = 0.35f), thickness = 1.dp)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = if (startOnAdmin) AppRoutes.ROUTE_ADMIN else AppRoutes.ROUTE_HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    composable(AppRoutes.ROUTE_HOME) {
                        HomeScreen(
                            profile = profile,
                            wallet = wallet,
                            transactions = transactions,
                            rewardClaims = rewardClaims,
                            taskSubmissions = taskSubmissions,
                            announcements = demoAnnouncements.filter { it.active },
                            unreadNotificationsCount = notifications.count { !it.read },
                            homeHeroBanner = branding.homeHeroBanner,
                            appConfig = demoAppConfig,
                            isBusy = false,
                            language = language,
                            onChangeLanguage = onChangeLanguage,
                            onClaimDailyCheckin = { dayNum, reward ->
                                val todayKey = AppDefaults.todayDateKey()
                                rewardClaims = listOf(
                                    RewardClaim(
                                        id = "demo_checkin_$todayKey",
                                        userId = "demo_local",
                                        claimType = "CHECKIN",
                                        title = "Daily Check-in Day $dayNum",
                                        claimDateKey = todayKey,
                                        rewardAmount = reward,
                                        status = "PENDING",
                                        createdAt = Timestamp(Date())
                                    )
                                ) + rewardClaims
                                showDemoFeedback("Demo: Day $dayNum check-in logged locally (sign in to save).")
                            },
                            onOpenNotifications = { navController.navigate(AppRoutes.ROUTE_NOTIFICATIONS) },
                            onOpenReferral = { navController.navigate(AppRoutes.ROUTE_REFERRAL) },
                            onNavigateEarn = { navigateTopTab(AppRoutes.ROUTE_EARN) },
                            onNavigateTasks = { navigateTopTab(AppRoutes.ROUTE_TASKS) },
                            onNavigateWallet = { navigateTopTab(AppRoutes.ROUTE_WALLET) },
                            onNavigateProfile = { navigateTopTab(AppRoutes.ROUTE_PROFILE) }
                        )
                    }
                    composable(AppRoutes.ROUTE_EARN) {
                        EarnScreen(
                            wallet = wallet,
                            rewardClaims = rewardClaims,
                            surveys = demoSurveys.filter { it.active },
                            isBusy = false,
                            appConfig = demoAppConfig,
                            onClaimDailyCheckin = { dayNum, reward ->
                                val todayKey = AppDefaults.todayDateKey()
                                rewardClaims = listOf(
                                    RewardClaim(
                                        id = "demo_checkin_$todayKey",
                                        userId = "demo_local",
                                        claimType = "CHECKIN",
                                        title = "Daily Check-in Day $dayNum",
                                        claimDateKey = todayKey,
                                        rewardAmount = reward,
                                        status = "PENDING",
                                        createdAt = Timestamp(Date())
                                    )
                                ) + rewardClaims
                                showDemoFeedback("Demo: Day $dayNum check-in logged locally.")
                            },
                            onSubmitAdReward = { adsToday, limit ->
                                if (adsToday >= limit) {
                                    showDemoFeedback("Daily demo ad limit reached.")
                                } else {
                                    val todayKey = AppDefaults.todayDateKey()
                                    rewardClaims = listOf(
                                        RewardClaim(
                                            id = "demo_ad_${System.currentTimeMillis()}",
                                            userId = "demo_local",
                                            claimType = "AD_SSV",
                                            title = "Rewarded Video Ad",
                                            claimDateKey = todayKey,
                                            rewardAmount = AdMobConfig.DEFAULT_AD_REWARD_AMOUNT,
                                            status = "PENDING",
                                            createdAt = Timestamp(Date())
                                        )
                                    ) + rewardClaims
                                    wallet = wallet.copy(adsWatchedToday = (adsToday + 1).toLong())
                                    showDemoFeedback("Demo: Ad SSV claim logged locally (not saved to cloud).")
                                }
                            },
                            onSubmitSurvey = { survey, _ ->
                                val todayKey = AppDefaults.todayDateKey()
                                rewardClaims = listOf(
                                    RewardClaim(
                                        id = "demo_survey_${survey.id}",
                                        userId = "demo_local",
                                        claimType = "SURVEY",
                                        sourceId = survey.id,
                                        title = "Survey: ${survey.title}",
                                        claimDateKey = todayKey,
                                        rewardAmount = survey.rewardAmount,
                                        status = "PENDING",
                                        createdAt = Timestamp(Date())
                                    )
                                ) + rewardClaims
                                showDemoFeedback("Demo: Survey request logged locally.")
                            }
                        )
                    }
                    composable(AppRoutes.ROUTE_TASKS) {
                        TasksScreen(
                            tasks = demoTasks.filter { it.active },
                            submissions = taskSubmissions,
                            selectedCategory = selectedCategory,
                            isBusy = false,
                            onSelectCategory = { selectedCategory = it },
                            onSubmitProof = { task, proofNote, proofUrl ->
                                taskSubmissions = listOf(
                                    TaskSubmission(
                                        id = "demo_sub_${System.currentTimeMillis()}",
                                        userId = "demo_local",
                                        taskId = task.id,
                                        taskTitle = task.title,
                                        category = task.category,
                                        rewardAmount = task.rewardAmount,
                                        proofNote = proofNote,
                                        proofUrl = proofUrl,
                                        status = "PENDING",
                                        createdAt = Timestamp(Date())
                                    )
                                ) + taskSubmissions
                                showDemoFeedback("Demo: Proof submitted locally for preview.")
                            },
                            onPostMessage = { msg, _ -> showDemoFeedback(msg) }
                        )
                    }
                    composable(AppRoutes.ROUTE_WALLET) {
                        WalletScreen(
                            profile = profile,
                            wallet = wallet,
                            withdrawals = withdrawals,
                            transactions = transactions,
                            isBusy = false,
                            appConfig = demoAppConfig,
                            onPostMessage = { showDemoFeedback(it) },
                            onSubmitWithdrawal = { method, number, amount, _, note ->
                                withdrawals = listOf(
                                    WithdrawalRequest(
                                        id = "demo_wd_${System.currentTimeMillis()}",
                                        userId = "demo_local",
                                        method = method,
                                        paymentNumber = number,
                                        amount = amount,
                                        status = "PENDING",
                                        note = note,
                                        createdAt = Timestamp(Date())
                                    )
                                ) + withdrawals
                                showDemoFeedback("Demo: $method request previewed locally (no real payout).")
                            }
                        )
                    }
                    composable(AppRoutes.ROUTE_PROFILE) {
                        ProfileScreen(
                            profile = profile,
                            themeMode = themeMode,
                            isBusy = false,
                            language = language,
                            onChangeLanguage = onChangeLanguage,
                            onChangeTheme = onChangeTheme,
                            onUpdateProfile = { name, phone ->
                                profile = profile.copy(fullName = name.trim(), phone = phone.trim())
                                showDemoFeedback("Demo: Profile updated locally.")
                            },
                            onOpenReferral = { navController.navigate(AppRoutes.ROUTE_REFERRAL) },
                            onOpenNotifications = { navController.navigate(AppRoutes.ROUTE_NOTIFICATIONS) },
                            onSignOut = onExitDemo,
                            appConfig = demoAppConfig,
                            onPostMessage = { msg -> showDemoFeedback(msg) },
                            showAdminEntry = true,
                            onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) }
                        )
                    }
                    composable(AppRoutes.ROUTE_ADMIN) {
                        AdminScreen(
                            isDemoMode = true,
                            users = demoUsers,
                            wallets = demoWallets,
                            withdrawals = withdrawals,
                            submissions = taskSubmissions,
                            claims = rewardClaims,
                            tasks = demoTasks,
                            surveys = demoSurveys,
                            announcements = demoAnnouncements,
                            appConfig = demoAppConfig,
                            appBranding = branding,
                            isBusy = false,
                            onReviewWithdrawal = { wd, status, note ->
                                withdrawals = withdrawals.map {
                                    if (it.id == wd.id) it.copy(status = status, adminNote = note) else it
                                }
                                showDemoFeedback("Demo Admin: Withdrawal marked $status.")
                            },
                            onReviewTaskSubmission = { sub, approve, note ->
                                val next = if (approve) "APPROVED" else "REJECTED"
                                taskSubmissions = taskSubmissions.map {
                                    if (it.id == sub.id) it.copy(status = next, adminNote = note) else it
                                }
                                if (approve && sub.status != "APPROVED") {
                                    wallet = wallet.copy(
                                        availableBalance = wallet.availableBalance + sub.rewardAmount,
                                        totalEarned = wallet.totalEarned + sub.rewardAmount
                                    )
                                }
                                showDemoFeedback("Demo Admin: Task $next.")
                            },
                            onReviewRewardClaim = { claim, approve ->
                                val next = if (approve) "APPROVED" else "REJECTED"
                                rewardClaims = rewardClaims.map {
                                    if (it.id == claim.id) it.copy(status = next) else it
                                }
                                if (approve && claim.status != "APPROVED") {
                                    wallet = wallet.copy(
                                        availableBalance = wallet.availableBalance + claim.rewardAmount,
                                        totalEarned = wallet.totalEarned + claim.rewardAmount
                                    )
                                }
                                showDemoFeedback("Demo Admin: Claim $next.")
                            },
                            onApproveAllPendingClaims = {
                                val pending = rewardClaims.filter { it.status == "PENDING" }
                                if (pending.isNotEmpty()) {
                                    val creditsByUid = pending.groupBy { it.userId.ifBlank { "demo_local" } }
                                        .mapValues { (_, list) -> list.sumOf { it.rewardAmount } }
                                    rewardClaims = rewardClaims.map {
                                        if (it.status == "PENDING") it.copy(status = "APPROVED") else it
                                    }
                                    demoWallets = demoWallets.map { w ->
                                        val delta = creditsByUid[w.userId] ?: 0.0
                                        if (delta > 0.0) w.copy(
                                            availableBalance = w.availableBalance + delta,
                                            totalEarned = w.totalEarned + delta
                                        ) else w
                                    }
                                    val localDelta = creditsByUid["demo_local"] ?: 0.0
                                    if (localDelta > 0.0) {
                                        wallet = wallet.copy(
                                            availableBalance = wallet.availableBalance + localDelta,
                                            totalEarned = wallet.totalEarned + localDelta
                                        )
                                    }
                                    showDemoFeedback("Demo Admin: Approved ${pending.size} pending claim(s).")
                                }
                            },
                            onUpdateUserStatus = { uid, ver, acc ->
                                demoUsers = demoUsers.map {
                                    if (it.userId == uid) it.copy(verificationStatus = ver, accountStatus = acc) else it
                                }
                                showDemoFeedback("Demo Admin: User updated ($ver / $acc).")
                            },
                            onAdjustUserWallet = { uid, delta, reason ->
                                demoWallets = demoWallets.map {
                                    if (it.userId == uid) it.copy(
                                        availableBalance = (it.availableBalance + delta).coerceAtLeast(0.0),
                                        totalEarned = if (delta > 0) it.totalEarned + delta else it.totalEarned
                                    ) else it
                                }
                                if (uid == "demo_local") {
                                    wallet = wallet.copy(
                                        availableBalance = (wallet.availableBalance + delta).coerceAtLeast(0.0),
                                        totalEarned = if (delta > 0) wallet.totalEarned + delta else wallet.totalEarned
                                    )
                                }
                                showDemoFeedback("Demo Admin: Wallet adjusted (${reason.ifBlank { "Manual" }}).")
                            },
                            onSendUserNotification = { uid, title, body ->
                                if (uid == "demo_local") {
                                    notifications = listOf(
                                        AppNotification(
                                            id = "demo_notif_${System.currentTimeMillis()}",
                                            userId = uid,
                                            title = title.trim(),
                                            body = body.trim(),
                                            type = "ANNOUNCEMENT",
                                            read = false,
                                            createdAt = Timestamp(Date())
                                        )
                                    ) + notifications
                                }
                                showDemoFeedback("Demo Admin: Notification sent to user inbox.")
                            },
                            onSaveTask = { task ->
                                val id = task.id.ifBlank { "demo_task_${System.currentTimeMillis()}" }
                                val saved = task.copy(id = id)
                                val exists = demoTasks.any { it.id == id }
                                demoTasks = if (exists) {
                                    demoTasks.map { if (it.id == id) saved else it }
                                } else {
                                    listOf(saved) + demoTasks
                                }
                                showDemoFeedback(if (exists) "Demo Admin: Task updated." else "Demo Admin: Task published.")
                            },
                            onToggleTaskActive = { id, active ->
                                demoTasks = demoTasks.map { if (it.id == id) it.copy(active = active) else it }
                            },
                            onDeleteTask = { id ->
                                demoTasks = demoTasks.filterNot { it.id == id }
                                showDemoFeedback("Demo Admin: Task removed.")
                            },
                            onSaveSurvey = { survey ->
                                val id = survey.id.ifBlank { "demo_survey_${System.currentTimeMillis()}" }
                                val saved = survey.copy(id = id)
                                val exists = demoSurveys.any { it.id == id }
                                demoSurveys = if (exists) {
                                    demoSurveys.map { if (it.id == id) saved else it }
                                } else {
                                    listOf(saved) + demoSurveys
                                }
                                showDemoFeedback(if (exists) "Demo Admin: Survey updated." else "Demo Admin: Survey published.")
                            },
                            onToggleSurveyActive = { id, active ->
                                demoSurveys = demoSurveys.map { if (it.id == id) it.copy(active = active) else it }
                            },
                            onDeleteSurvey = { id ->
                                demoSurveys = demoSurveys.filterNot { it.id == id }
                                showDemoFeedback("Demo Admin: Survey removed.")
                            },
                            onSaveAnnouncement = { ann ->
                                val id = ann.id.ifBlank { "demo_ann_${System.currentTimeMillis()}" }
                                val saved = ann.copy(id = id)
                                val exists = demoAnnouncements.any { it.id == id }
                                demoAnnouncements = if (exists) {
                                    demoAnnouncements.map { if (it.id == id) saved else it }
                                } else {
                                    listOf(saved) + demoAnnouncements
                                }
                                showDemoFeedback(if (exists) "Demo Admin: Announcement updated." else "Demo Admin: Announcement published.")
                            },
                            onToggleAnnouncementActive = { id, active ->
                                demoAnnouncements = demoAnnouncements.map { if (it.id == id) it.copy(active = active) else it }
                            },
                            onDeleteAnnouncement = { id ->
                                demoAnnouncements = demoAnnouncements.filterNot { it.id == id }
                                showDemoFeedback("Demo Admin: Announcement removed.")
                            },
                            onSaveAppConfig = { cfg ->
                                demoAppConfig = cfg
                                showDemoFeedback("Demo Admin: App config saved locally.")
                            },
                            onSaveBranding = { updated ->
                                onSaveBranding(updated)
                                showDemoFeedback("Demo Admin: Branding saved locally — exit demo to preview Login screen!")
                            },
                            onPostMessage = { msg -> showDemoFeedback(msg) },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    onExitDemo()
                                }
                            }
                        )
                    }
                    composable(AppRoutes.ROUTE_REFERRAL) {
                        ReferralScreen(
                            profile = profile,
                            referrals = referrals,
                            referralHeroBanner = branding.referralHeroBanner,
                            appConfig = demoAppConfig,
                            isBusy = false,
                            onApplyReferralCode = { code, ownCode ->
                                val normalized = code.trim().uppercase()
                                if (normalized == ownCode) {
                                    showDemoFeedback("Self-referrals are blocked.")
                                } else {
                                    profile = profile.copy(referredByCode = normalized)
                                    showDemoFeedback("Demo: Referral code $normalized previewed locally.")
                                }
                            },
                            onPostMessage = { msg, _ -> showDemoFeedback(msg) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(AppRoutes.ROUTE_NOTIFICATIONS) {
                        NotificationsScreen(
                            notifications = notifications,
                            announcements = demoAnnouncements.filter { it.active },
                            onMarkRead = { id ->
                                notifications = notifications.map {
                                    if (it.id == id) it.copy(read = true) else it
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
