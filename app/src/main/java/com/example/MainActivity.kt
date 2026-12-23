package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.config.AppDefaults
import com.example.data.firebase.AdminRepository
import com.example.data.firebase.IncomeKoriRepository
import com.example.data.firebase.observePublicBrandingFlow
import com.example.data.firebase.signOutUser
import com.example.data.model.Announcement
import com.example.data.model.AppBranding
import com.example.data.model.AppConfig
import com.example.data.model.AppNotification
import com.example.data.model.CatalogTask
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardClaim
import com.example.data.model.SurveyItem
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionRecord
import com.example.data.model.UserProfile
import com.example.data.model.WalletSummary
import com.example.data.model.WithdrawalRequest
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.BrandingPreferences
import com.example.data.prefs.LanguagePreferences
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.ThemePreferences
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DemoIncomeKoriApp
import com.example.ui.screens.EarnScreen
import com.example.ui.screens.GuestIncomeKoriApp
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.state.AppRoutes
import com.example.ui.state.UiState
import com.example.ui.theme.IncomeKoriTheme
import com.example.ui.theme.KoriTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.IncomeKoriViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themePrefs = ThemePreferences(applicationContext)
        val brandingPrefs = BrandingPreferences(applicationContext)
        val languagePrefs = LanguagePreferences(applicationContext)
        setContent {
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val cachedBranding by brandingPrefs.branding.collectAsStateWithLifecycle(initialValue = AppBranding())
            val language by languagePrefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
            val systemDark = isSystemInDarkTheme()
            val useDark = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val scope = rememberCoroutineScope()
            val appStrings = stringsFor(language)

            CompositionLocalProvider(
                LocalAppLanguage provides language,
                LocalAppStrings provides appStrings
            ) {
                IncomeKoriTheme(darkTheme = useDark) {
                    AppRoot(
                        themeMode = themeMode,
                        language = language,
                        useDark = useDark,
                        cachedBranding = cachedBranding,
                        onPersistBranding = { updated ->
                            scope.launch { brandingPrefs.saveBranding(updated) }
                        },
                        onUpdateSystemBars = { darkBars ->
                            WindowCompat.getInsetsController(window, window.decorView).apply {
                                isAppearanceLightStatusBars = !darkBars
                                isAppearanceLightNavigationBars = !darkBars
                            }
                        },
                        onChangeTheme = { mode ->
                            scope.launch { themePrefs.setThemeMode(mode) }
                        },
                        onChangeLanguage = { lang ->
                            scope.launch { languagePrefs.setLanguage(lang) }
                        }
                    )
                }
            }
        }
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val mainTabs = listOf(
    BottomNavTab(AppRoutes.ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(AppRoutes.ROUTE_EARN, "Earn", Icons.Rounded.MonetizationOn, Icons.Outlined.MonetizationOn, "nav_earn"),
    BottomNavTab(AppRoutes.ROUTE_TASKS, "Tasks", Icons.Rounded.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn, "nav_tasks"),
    BottomNavTab(AppRoutes.ROUTE_WALLET, "Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    BottomNavTab(AppRoutes.ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
)

@Composable
private fun AppRoot(
    themeMode: ThemeMode,
    language: AppLanguage,
    useDark: Boolean,
    cachedBranding: AppBranding,
    onPersistBranding: (AppBranding) -> Unit,
    onUpdateSystemBars: (Boolean) -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
) {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isDemoMode by remember { mutableStateOf(false) }
    var showLogin by remember { mutableStateOf(false) }
    var remoteBranding by remember { mutableStateOf<AppBranding?>(null) }

    LaunchedEffect(Unit) {
        // Let the first frame finish SurfaceSyncGroup before initializing Firestore.
        withFrameNanos { }
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = withContext(Dispatchers.IO) {
                FirebaseFirestore.getInstance(dbId)
            }
            observePublicBrandingFlow(db)
                .flowOn(Dispatchers.IO)
                .collect { latest ->
                    if (latest.updatedAt != null ||
                        latest.logoImage.isNotBlank() ||
                        latest.loginBannerImage.isNotBlank() ||
                        latest.registerBannerImage.isNotBlank() ||
                        latest.homeHeroBanner.isNotBlank() ||
                        latest.referralHeroBanner.isNotBlank() ||
                        latest.loginTitle != "Welcome back!" ||
                        latest.registerTitle != "Create Account"
                    ) {
                        remoteBranding = latest
                        onPersistBranding(latest)
                    }
                }
        } catch (_: Exception) {
            // Keep cached/default branding silently on launch if network/config is unavailable
        }
    }

    val effectiveBranding = remoteBranding ?: cachedBranding

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isDemoMode = false
                showLogin = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val modeKey = when {
        currentUser != null -> "auth_${currentUser!!.uid}"
        showLogin -> "login"
        isDemoMode -> "demo"
        else -> "guest"
    }
    val isDarkBars = if (modeKey == "login") true else useDark
    LaunchedEffect(isDarkBars) {
        onUpdateSystemBars(isDarkBars)
    }

    Crossfade(targetState = modeKey, label = "auth_gate") { activeMode ->
        when {
            activeMode == "login" -> {
                AuthScreen(
                    branding = effectiveBranding,
                    language = language,
                    onChangeLanguage = onChangeLanguage,
                    onBack = { showLogin = false },
                    onAuthSuccess = {
                        showLogin = false
                        isDemoMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onEnterDemoMode = {
                        showLogin = false
                        isDemoMode = false
                    }
                )
            }
            activeMode == "demo" -> {
                DemoIncomeKoriApp(
                    themeMode = themeMode,
                    language = language,
                    branding = effectiveBranding,
                    onSaveBranding = { updated ->
                        remoteBranding = updated
                        onPersistBranding(updated)
                    },
                    onChangeTheme = onChangeTheme,
                    onChangeLanguage = onChangeLanguage,
                    onExitDemo = {
                        isDemoMode = false
                        showLogin = true
                    }
                )
            }
            activeMode == "guest" -> {
                GuestIncomeKoriApp(
                    themeMode = themeMode,
                    branding = effectiveBranding,
                    onChangeTheme = onChangeTheme,
                    onChangeLanguage = onChangeLanguage,
                    onRequestLogin = { showLogin = true }
                )
            }
            else -> {
                val uid = activeMode.removePrefix("auth_")
                key(uid) {
                    AuthenticatedIncomeKoriApp(
                        currentUserId = uid,
                        themeMode = themeMode,
                        language = language,
                        branding = effectiveBranding,
                        onPersistBranding = { updated ->
                            remoteBranding = updated
                            onPersistBranding(updated)
                        },
                        onChangeTheme = onChangeTheme,
                        onChangeLanguage = onChangeLanguage
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedIncomeKoriApp(
    currentUserId: String,
    themeMode: ThemeMode,
    language: AppLanguage,
    branding: AppBranding,
    onPersistBranding: (AppBranding) -> Unit,
    onChangeTheme: (ThemeMode) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: IncomeKoriViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                IncomeKoriViewModel(IncomeKoriRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val rewardClaimsState by viewModel.rewardClaimsState.collectAsStateWithLifecycle()
    val taskSubmissionsState by viewModel.taskSubmissionsState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val referralsState by viewModel.referralsState.collectAsStateWithLifecycle()
    val catalogTasksState by viewModel.catalogTasksState.collectAsStateWithLifecycle()
    val surveysState by viewModel.surveysState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedTaskCategory.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    val profile: UserProfile? = (profileState as? UiState.Success)?.data
    val wallet: WalletSummary = (walletState as? UiState.Success)?.data ?: WalletSummary(userId = currentUserId)
    val transactions: List<TransactionRecord> = (transactionsState as? UiState.Success)?.data.orEmpty()
    val rewardClaims: List<RewardClaim> = (rewardClaimsState as? UiState.Success)?.data.orEmpty()
    val taskSubmissions: List<TaskSubmission> = (taskSubmissionsState as? UiState.Success)?.data.orEmpty()
    val withdrawals: List<WithdrawalRequest> = (withdrawalsState as? UiState.Success)?.data.orEmpty()
    val notifications: List<AppNotification> = (notificationsState as? UiState.Success)?.data.orEmpty()
    val referrals: List<ReferralRecord> = (referralsState as? UiState.Success)?.data.orEmpty()
    val catalogTasks: List<CatalogTask> = (catalogTasksState as? UiState.Success)?.data.orEmpty()
    val surveys: List<SurveyItem> = (surveysState as? UiState.Success)?.data.orEmpty()
    val announcements: List<Announcement> = (announcementsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }
    val firebaseUser = Firebase.auth.currentUser
    val isAdminUser = (firebaseUser != null &&
        firebaseUser.email.equals(AppDefaults.ADMIN_EMAIL, ignoreCase = true) &&
        firebaseUser.isEmailVerified) || profile?.role == "ADMIN"

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.ROUTE_HOME
    val showBottomBar = mainTabs.any { it.route == currentRoute }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg.message)
            viewModel.clearFeedback()
        }
    }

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
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(color = KoriTheme.colors.cardBorder, thickness = 1.dp)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        val localizedTabs = remember(strings) {
                            listOf(
                                BottomNavTab(AppRoutes.ROUTE_HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
                                BottomNavTab(AppRoutes.ROUTE_EARN, strings.navEarn, Icons.Rounded.MonetizationOn, Icons.Outlined.MonetizationOn, "nav_earn"),
                                BottomNavTab(AppRoutes.ROUTE_TASKS, strings.navTasks, Icons.Rounded.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn, "nav_tasks"),
                                BottomNavTab(AppRoutes.ROUTE_WALLET, strings.navWallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
                                BottomNavTab(AppRoutes.ROUTE_PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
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
                        profile = profile,
                        wallet = wallet,
                        transactions = transactions,
                        rewardClaims = rewardClaims,
                        taskSubmissions = taskSubmissions,
                        announcements = announcements,
                        unreadNotificationsCount = unreadCount,
                        homeHeroBanner = branding.homeHeroBanner,
                        isBusy = isBusy,
                        language = language,
                        onChangeLanguage = onChangeLanguage,
                        onClaimDailyCheckin = viewModel::claimDailyCheckin,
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
                        surveys = surveys,
                        isBusy = isBusy,
                        onClaimDailyCheckin = viewModel::claimDailyCheckin,
                        onSubmitAdReward = viewModel::submitAdReward,
                        onSubmitSurvey = viewModel::submitSurvey
                    )
                }
                composable(AppRoutes.ROUTE_TASKS) {
                    TasksScreen(
                        tasks = catalogTasks,
                        submissions = taskSubmissions,
                        selectedCategory = selectedCategory,
                        isBusy = isBusy,
                        onSelectCategory = viewModel::selectTaskCategory,
                        onSubmitProof = viewModel::submitTaskProof,
                        onPostMessage = viewModel::postFeedback
                    )
                }
                composable(AppRoutes.ROUTE_WALLET) {
                    WalletScreen(
                        profile = profile,
                        wallet = wallet,
                        withdrawals = withdrawals,
                        transactions = transactions,
                        isBusy = isBusy,
                        onSubmitWithdrawal = viewModel::submitWithdrawal
                    )
                }
                composable(AppRoutes.ROUTE_PROFILE) {
                    ProfileScreen(
                        profile = profile,
                        themeMode = themeMode,
                        isBusy = isBusy,
                        language = language,
                        onChangeLanguage = onChangeLanguage,
                        onChangeTheme = onChangeTheme,
                        onUpdateProfile = viewModel::updateProfile,
                        onOpenReferral = { navController.navigate(AppRoutes.ROUTE_REFERRAL) },
                        onOpenNotifications = { navController.navigate(AppRoutes.ROUTE_NOTIFICATIONS) },
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        },
                        showAdminEntry = isAdminUser,
                        onOpenAdmin = if (isAdminUser) {
                            { navController.navigate(AppRoutes.ROUTE_ADMIN) }
                        } else null
                    )
                }
                if (isAdminUser) {
                    composable(AppRoutes.ROUTE_ADMIN) {
                        val adminViewModel: AdminViewModel = viewModel(
                            key = "admin_$currentUserId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    AdminViewModel(AdminRepository(db))
                                }
                            }
                        )
                        val adminUsersState by adminViewModel.usersState.collectAsStateWithLifecycle()
                        val adminWalletsState by adminViewModel.walletsState.collectAsStateWithLifecycle()
                        val adminWithdrawalsState by adminViewModel.withdrawalsState.collectAsStateWithLifecycle()
                        val adminSubmissionsState by adminViewModel.submissionsState.collectAsStateWithLifecycle()
                        val adminClaimsState by adminViewModel.claimsState.collectAsStateWithLifecycle()
                        val adminTasksState by adminViewModel.tasksState.collectAsStateWithLifecycle()
                        val adminSurveysState by adminViewModel.surveysState.collectAsStateWithLifecycle()
                        val adminAnnouncementsState by adminViewModel.announcementsState.collectAsStateWithLifecycle()
                        val adminConfigState by adminViewModel.appConfigState.collectAsStateWithLifecycle()
                        val adminBrandingState by adminViewModel.brandingState.collectAsStateWithLifecycle()
                        val adminBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
                        val adminFeedback by adminViewModel.feedback.collectAsStateWithLifecycle()

                        LaunchedEffect(adminFeedback) {
                            adminFeedback?.let { msg ->
                                snackbarHostState.showSnackbar(msg.message)
                                adminViewModel.clearFeedback()
                            }
                        }

                        AdminScreen(
                            isDemoMode = false,
                            users = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                            wallets = (adminWalletsState as? UiState.Success)?.data.orEmpty(),
                            withdrawals = (adminWithdrawalsState as? UiState.Success)?.data.orEmpty(),
                            submissions = (adminSubmissionsState as? UiState.Success)?.data.orEmpty(),
                            claims = (adminClaimsState as? UiState.Success)?.data.orEmpty(),
                            tasks = (adminTasksState as? UiState.Success)?.data.orEmpty(),
                            surveys = (adminSurveysState as? UiState.Success)?.data.orEmpty(),
                            announcements = (adminAnnouncementsState as? UiState.Success)?.data.orEmpty(),
                            appConfig = (adminConfigState as? UiState.Success)?.data ?: AppConfig(),
                            appBranding = (adminBrandingState as? UiState.Success)?.data ?: branding,
                            isBusy = adminBusy,
                            onReviewWithdrawal = adminViewModel::reviewWithdrawal,
                            onReviewTaskSubmission = adminViewModel::reviewTaskSubmission,
                            onReviewRewardClaim = adminViewModel::reviewRewardClaim,
                            onApproveAllPendingClaims = {
                                adminViewModel.approveAllPendingClaims(
                                    (adminClaimsState as? UiState.Success)?.data.orEmpty()
                                )
                            },
                            onUpdateUserStatus = adminViewModel::updateUserStatus,
                            onAdjustUserWallet = adminViewModel::adjustUserWallet,
                            onSendUserNotification = { uid, title, body ->
                                adminViewModel.sendUserNotification(uid, title, body)
                            },
                            onSaveTask = adminViewModel::saveCatalogTask,
                            onToggleTaskActive = adminViewModel::toggleTaskActive,
                            onDeleteTask = adminViewModel::deleteCatalogTask,
                            onSaveSurvey = adminViewModel::saveSurvey,
                            onToggleSurveyActive = adminViewModel::toggleSurveyActive,
                            onDeleteSurvey = adminViewModel::deleteSurvey,
                            onSaveAnnouncement = adminViewModel::saveAnnouncement,
                            onToggleAnnouncementActive = adminViewModel::toggleAnnouncementActive,
                            onDeleteAnnouncement = adminViewModel::deleteAnnouncement,
                            onSaveAppConfig = adminViewModel::saveAppConfig,
                            onSaveBranding = { updated ->
                                adminViewModel.savePublicBranding(updated, onSaved = onPersistBranding)
                            },
                            onPostMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
                composable(AppRoutes.ROUTE_REFERRAL) {
                    ReferralScreen(
                        profile = profile,
                        referrals = referrals,
                        referralHeroBanner = branding.referralHeroBanner,
                        isBusy = isBusy,
                        onApplyReferralCode = viewModel::applyReferralCode,
                        onPostMessage = viewModel::postFeedback,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(AppRoutes.ROUTE_NOTIFICATIONS) {
                    NotificationsScreen(
                        notifications = notifications,
                        announcements = announcements,
                        onMarkRead = viewModel::markNotificationRead,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
