package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.config.AppDefaults
import com.example.data.model.AppBranding
import com.example.data.model.AppConfig
import com.example.data.model.WalletSummary
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.ThemeMode
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.state.AppRoutes
import com.example.ui.theme.KoriTheme
import kotlinx.coroutines.launch

private data class GuestNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

/**
 * Guest-first browsing shell: lets visitors freely explore Home, Earn, Tasks,
 * Wallet, Profile, Referral, and Notifications using read-only starter catalogs
 * before signing in. Zero cloud writes occur until the user logs in via Firebase Auth.
 */
@Composable
fun GuestIncomeKoriApp(
    themeMode: ThemeMode,
    branding: AppBranding,
    appConfig: AppConfig = AppConfig(),
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onRequestLogin: () -> Unit,
    onOpenDemoAdmin: (() -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedCategory by remember { mutableStateOf("All") }

    val guestTabs = remember(strings) {
        listOf(
            GuestNavTab(AppRoutes.ROUTE_HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            GuestNavTab(AppRoutes.ROUTE_EARN, strings.navEarn, Icons.Rounded.MonetizationOn, Icons.Outlined.MonetizationOn, "nav_earn"),
            GuestNavTab(AppRoutes.ROUTE_TASKS, strings.navTasks, Icons.Rounded.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn, "nav_tasks"),
            GuestNavTab(AppRoutes.ROUTE_WALLET, strings.navWallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
            GuestNavTab(AppRoutes.ROUTE_PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
        )
    }

    val emptyWallet = remember {
        WalletSummary(
            userId = "guest",
            availableBalance = 0.0,
            pendingBalance = 0.0,
            totalEarned = 0.0,
            totalWithdrawn = 0.0,
            todayEarned = 0.0,
            dailyGoal = AppDefaults.DAILY_EARNING_GOAL,
            dailyAdLimit = 10L
        )
    }
    val starterTasks = remember { AppDefaults.starterTasks.filter { it.active } }
    val starterSurveys = remember { AppDefaults.starterSurveys.filter { it.active } }
    val starterAnnouncements = remember { AppDefaults.starterAnnouncements.filter { it.active } }

    fun promptLogin() {
        scope.launch {
            snackbarHostState.showSnackbar(strings.loginRequiredMsg)
        }
        onRequestLogin()
    }

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.ROUTE_HOME
    val showBottomBar = guestTabs.any { it.route == currentRoute }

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
                        guestTabs.forEach { tab ->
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .then(if (!showBottomBar) Modifier.navigationBarsPadding() else Modifier),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoutes.ROUTE_HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                composable(AppRoutes.ROUTE_HOME) {
                    HomeScreen(
                        profile = null,
                        wallet = emptyWallet,
                        transactions = emptyList(),
                        rewardClaims = emptyList(),
                        taskSubmissions = emptyList(),
                        announcements = starterAnnouncements,
                        unreadNotificationsCount = 0,
                        homeHeroBanner = branding.homeHeroBanner,
                        appConfig = appConfig,
                        isBusy = false,
                        isGuestMode = true,
                        language = language,
                        onChangeLanguage = onChangeLanguage,
                        onRequestLogin = onRequestLogin,
                        onClaimDailyCheckin = { _, _ -> promptLogin() },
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
                        wallet = emptyWallet,
                        rewardClaims = emptyList(),
                        surveys = starterSurveys,
                        isBusy = false,
                        isGuestMode = true,
                        appConfig = appConfig,
                        onRequestLogin = { promptLogin() },
                        onClaimDailyCheckin = { _, _ -> promptLogin() },
                        onSubmitAdReward = { _, _ -> promptLogin() },
                        onSubmitSurvey = { _, _ -> promptLogin() }
                    )
                }
                composable(AppRoutes.ROUTE_TASKS) {
                    TasksScreen(
                        tasks = starterTasks,
                        submissions = emptyList(),
                        selectedCategory = selectedCategory,
                        isBusy = false,
                        isGuestMode = true,
                        onRequestLogin = { promptLogin() },
                        onSelectCategory = { selectedCategory = it },
                        onSubmitProof = { _, _, _ -> promptLogin() },
                        onPostMessage = { msg, _ -> showMessage(msg) }
                    )
                }
                composable(AppRoutes.ROUTE_WALLET) {
                    WalletScreen(
                        profile = null,
                        wallet = emptyWallet,
                        withdrawals = emptyList(),
                        transactions = emptyList(),
                        isBusy = false,
                        isGuestMode = true,
                        appConfig = appConfig,
                        onPostMessage = { msg -> showMessage(msg) },
                        onRequestLogin = { promptLogin() },
                        onSubmitWithdrawal = { _, _, _, _, _ -> promptLogin() }
                    )
                }
                composable(AppRoutes.ROUTE_PROFILE) {
                    ProfileScreen(
                        profile = null,
                        themeMode = themeMode,
                        isBusy = false,
                        isGuestMode = true,
                        language = language,
                        onChangeLanguage = onChangeLanguage,
                        onRequestLogin = onRequestLogin,
                        onChangeTheme = onChangeTheme,
                        onUpdateProfile = { _, _ -> promptLogin() },
                        onOpenReferral = { navController.navigate(AppRoutes.ROUTE_REFERRAL) },
                        onOpenNotifications = { navController.navigate(AppRoutes.ROUTE_NOTIFICATIONS) },
                        onSignOut = onRequestLogin,
                        appConfig = appConfig,
                        onPostMessage = { msg -> showMessage(msg) },
                        showAdminEntry = false,
                        onOpenAdmin = null,
                        onOpenDemoAdmin = onOpenDemoAdmin
                    )
                }
                composable(AppRoutes.ROUTE_REFERRAL) {
                    ReferralScreen(
                        profile = null,
                        referrals = emptyList(),
                        referralHeroBanner = branding.referralHeroBanner,
                        appConfig = appConfig,
                        isBusy = false,
                        isGuestMode = true,
                        onRequestLogin = { promptLogin() },
                        onApplyReferralCode = { _, _ -> promptLogin() },
                        onPostMessage = { msg, _ -> showMessage(msg) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(AppRoutes.ROUTE_NOTIFICATIONS) {
                    NotificationsScreen(
                        notifications = emptyList(),
                        announcements = starterAnnouncements,
                        isGuestMode = true,
                        onRequestLogin = onRequestLogin,
                        onMarkRead = {},
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
