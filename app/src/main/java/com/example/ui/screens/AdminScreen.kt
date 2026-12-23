package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AdMobConfig
import com.example.config.AppDefaults
import com.example.data.model.Announcement
import com.example.data.model.AppBranding
import com.example.data.model.AppConfig
import com.example.data.model.CatalogTask
import com.example.data.model.RewardClaim
import com.example.data.model.SurveyItem
import com.example.data.model.TaskSubmission
import com.example.data.model.UserProfile
import com.example.data.model.WalletSummary
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.GradientActionButton
import com.example.ui.components.KoriCard
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.KoriTheme

@Composable
fun AdminScreen(
    isDemoMode: Boolean,
    users: List<UserProfile>,
    wallets: List<WalletSummary>,
    withdrawals: List<WithdrawalRequest>,
    submissions: List<TaskSubmission>,
    claims: List<RewardClaim>,
    tasks: List<CatalogTask>,
    surveys: List<SurveyItem>,
    announcements: List<Announcement>,
    appConfig: AppConfig,
    appBranding: AppBranding = AppBranding(),
    isBusy: Boolean,
    onReviewWithdrawal: (WithdrawalRequest, String, String) -> Unit,
    onReviewTaskSubmission: (TaskSubmission, Boolean, String) -> Unit,
    onReviewRewardClaim: (RewardClaim, Boolean) -> Unit,
    onApproveAllPendingClaims: () -> Unit,
    onUpdateUserStatus: (userId: String, verificationStatus: String, accountStatus: String) -> Unit,
    onAdjustUserWallet: (userId: String, deltaAmount: Double, reason: String) -> Unit,
    onSendUserNotification: (userId: String, title: String, body: String) -> Unit,
    onSaveTask: (CatalogTask) -> Unit,
    onToggleTaskActive: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveSurvey: (SurveyItem) -> Unit,
    onToggleSurveyActive: (String, Boolean) -> Unit,
    onDeleteSurvey: (String) -> Unit,
    onSaveAnnouncement: (Announcement) -> Unit,
    onToggleAnnouncementActive: (String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSaveAppConfig: (AppConfig) -> Unit,
    onSaveBranding: (AppBranding) -> Unit = {},
    onPostMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var activeTab by remember { mutableIntStateOf(0) }
    var approvalsInitialQueue by remember { mutableIntStateOf(0) }
    var manageInitialSection by remember { mutableIntStateOf(0) }
    val tabLabels = listOf("Overview", "Approvals", "Users", "Manage", "Brand")

    val pendingWithdrawals = remember(withdrawals) { withdrawals.filter { it.status == "PENDING" } }
    val pendingTasks = remember(submissions) { submissions.filter { it.status == "PENDING" } }
    val pendingClaims = remember(claims) { claims.filter { it.status == "PENDING" } }
    val totalPending = pendingWithdrawals.size + pendingTasks.size + pendingClaims.size

    val walletByUid = remember(wallets) { wallets.associateBy { it.userId.ifBlank { it.id } } }
    val userByUid = remember(users) { users.associateBy { it.userId.ifBlank { it.id } } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Admin Console",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    appConfig.maintenanceMode -> KoriTheme.colors.danger
                                    isDemoMode -> KoriTheme.colors.warning
                                    else -> KoriTheme.colors.success
                                }
                            )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            appConfig.maintenanceMode -> "Maintenance Mode Active"
                            isDemoMode -> "Demo Preview • Local data"
                            else -> "Live Firestore • Operational"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            appConfig.maintenanceMode -> KoriTheme.colors.danger
                            isDemoMode -> KoriTheme.colors.warning
                            else -> KoriTheme.colors.success
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (totalPending > 0) {
                Surface(
                    color = KoriTheme.colors.dangerContainer,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { activeTab = 1 }
                ) {
                    Text(
                        text = "$totalPending pending",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriTheme.colors.danger,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Scrollable Top Pill Tab Bar with badge indicator on Approvals and Brand editor
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(tabLabels) { idx, label ->
                    val selected = activeTab == idx
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeTab = idx }
                            .testTag("admin_tab_${label.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        tonalElevation = if (selected) 1.dp else 0.dp
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            val badgeText = if (idx == 1 && totalPending > 0) " ($totalPending)" else ""
                            Text(
                                text = "$label$badgeText",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else KoriTheme.colors.textSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        when (activeTab) {
            0 -> AdminOverviewTab(
                users = users,
                wallets = wallets,
                withdrawals = withdrawals,
                pendingTasksCount = pendingTasks.size,
                pendingClaimsCount = pendingClaims.size,
                activeTasksCount = tasks.count { it.active },
                activeSurveysCount = surveys.count { it.active },
                activeNoticesCount = announcements.count { it.active },
                appConfig = appConfig,
                isBusy = isBusy,
                onSaveAppConfig = onSaveAppConfig,
                onJumpToApprovals = { queue ->
                    approvalsInitialQueue = queue
                    activeTab = 1
                },
                onJumpToUsers = { activeTab = 2 },
                onJumpToManage = { section ->
                    manageInitialSection = section
                    activeTab = 3
                },
                onJumpToBranding = { activeTab = 4 }
            )
            1 -> AdminApprovalsTab(
                withdrawals = withdrawals,
                submissions = submissions,
                claims = claims,
                userByUid = userByUid,
                initialQueue = approvalsInitialQueue,
                isBusy = isBusy,
                onReviewWithdrawal = onReviewWithdrawal,
                onReviewTaskSubmission = onReviewTaskSubmission,
                onReviewRewardClaim = onReviewRewardClaim,
                onApproveAllPendingClaims = onApproveAllPendingClaims,
                onPostMessage = onPostMessage
            )
            2 -> AdminUsersTab(
                users = users,
                walletByUid = walletByUid,
                isBusy = isBusy,
                onUpdateUserStatus = onUpdateUserStatus,
                onAdjustUserWallet = onAdjustUserWallet,
                onSendUserNotification = onSendUserNotification,
                onPostMessage = onPostMessage
            )
            3 -> AdminManageTab(
                tasks = tasks,
                surveys = surveys,
                announcements = announcements,
                initialSection = manageInitialSection,
                isBusy = isBusy,
                onSaveTask = onSaveTask,
                onToggleTaskActive = onToggleTaskActive,
                onDeleteTask = onDeleteTask,
                onSaveSurvey = onSaveSurvey,
                onToggleSurveyActive = onToggleSurveyActive,
                onDeleteSurvey = onDeleteSurvey,
                onSaveAnnouncement = onSaveAnnouncement,
                onToggleAnnouncementActive = onToggleAnnouncementActive,
                onDeleteAnnouncement = onDeleteAnnouncement
            )
            4 -> AdminBrandingTab(
                branding = appBranding,
                isBusy = isBusy,
                onSaveBranding = onSaveBranding,
                onPostMessage = onPostMessage
            )
        }
    }
}

@Composable
private fun AdminOverviewTab(
    users: List<UserProfile>,
    wallets: List<WalletSummary>,
    withdrawals: List<WithdrawalRequest>,
    pendingTasksCount: Int,
    pendingClaimsCount: Int,
    activeTasksCount: Int,
    activeSurveysCount: Int,
    activeNoticesCount: Int,
    appConfig: AppConfig,
    isBusy: Boolean,
    onSaveAppConfig: (AppConfig) -> Unit,
    onJumpToApprovals: (Int) -> Unit,
    onJumpToUsers: () -> Unit,
    onJumpToManage: (Int) -> Unit,
    onJumpToBranding: () -> Unit,
) {
    val totalLiability = remember(wallets) { wallets.sumOf { it.availableBalance } }
    val totalPaidOut = remember(wallets) { wallets.sumOf { it.totalWithdrawn } }
    val totalEarnedAll = remember(wallets) { wallets.sumOf { it.totalEarned } }

    val pendingWd = withdrawals.filter { it.status == "PENDING" }
    val approvedWd = withdrawals.filter { it.status == "APPROVED" }
    val paidWd = withdrawals.filter { it.status == "PAID" }
    val rejectedWd = withdrawals.filter { it.status == "REJECTED" }
    val pendingAmount = pendingWd.sumOf { it.amount }

    val verifiedUsers = users.count { it.verificationStatus == "VERIFIED" }
    val bannedUsers = users.count { it.accountStatus == "BANNED" }

    var maintenanceMode by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
    var maintenanceMessage by remember(appConfig.maintenanceMessage) { mutableStateOf(appConfig.maintenanceMessage) }
    var minWithdrawal by remember(appConfig.minWithdrawalAmount) { mutableStateOf(appConfig.minWithdrawalAmount.toInt().toString()) }
    var dailyGoal by remember(appConfig.dailyEarningGoal) { mutableStateOf(appConfig.dailyEarningGoal.toInt().toString()) }
    var dailyAdLimit by remember(appConfig.dailyAdLimit) { mutableStateOf(appConfig.dailyAdLimit.toString()) }
    var adReward by remember(appConfig.adRewardAmount) { mutableStateOf(appConfig.adRewardAmount.toString()) }
    var referralBonus by remember(appConfig.referralBonusAmount) { mutableStateOf(appConfig.referralBonusAmount.toInt().toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Platform Hero Summary Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1F164A), MaterialTheme.colorScheme.primary)
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Platform Wallet Liability",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD8D0FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = if (appConfig.maintenanceMode) KoriTheme.colors.danger else KoriTheme.colors.success,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (appConfig.maintenanceMode) "MAINTENANCE" else "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = AppDefaults.formatCurrency(totalLiability),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminHeroStat("Paid Out", AppDefaults.formatCurrency(totalPaidOut), Modifier.weight(1f))
                        AdminHeroStat("Total Earned", AppDefaults.formatCurrency(totalEarnedAll), Modifier.weight(1f))
                        AdminHeroStat("Pending Req", AppDefaults.formatCurrency(pendingAmount), Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Action Shortcuts
        item {
            SectionHeader(title = "Quick Actions")
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminQuickTile("Payouts", "${pendingWd.size} pending", Icons.Rounded.AccountBalanceWallet, KoriTheme.colors.warning, Modifier.weight(1f)) {
                    onJumpToApprovals(0)
                }
                AdminQuickTile("Tasks", "$pendingTasksCount review", Icons.Rounded.AssignmentTurnedIn, MaterialTheme.colorScheme.primary, Modifier.weight(1f)) {
                    onJumpToApprovals(1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminQuickTile("Claims", "$pendingClaimsCount review", Icons.Rounded.CheckCircle, KoriTheme.colors.success, Modifier.weight(1f)) {
                    onJumpToApprovals(2)
                }
                AdminQuickTile("Broadcast", "$activeNoticesCount live", Icons.Rounded.Campaign, KoriTheme.colors.info, Modifier.weight(1f)) {
                    onJumpToManage(2)
                }
            }
            Spacer(Modifier.height(8.dp))
            AdminQuickTile(
                title = "Login & Banners Studio",
                subtitle = "Add logo, edit login hero, home & referral banners",
                icon = Icons.Rounded.Palette,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_quick_branding_tile"),
                onClick = onJumpToBranding
            )
        }

        // Payout Status Stacked Distribution Chart
        item {
            val totalWdCount = withdrawals.size.coerceAtLeast(1)
            KoriCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Payout Pipeline",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${withdrawals.size} total",
                        style = MaterialTheme.typography.labelSmall,
                        color = KoriTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (withdrawals.isNotEmpty()) {
                        if (paidWd.isNotEmpty()) Box(Modifier.weight(paidWd.size.toFloat() / totalWdCount).fillMaxHeight().background(KoriTheme.colors.success))
                        if (approvedWd.isNotEmpty()) Box(Modifier.weight(approvedWd.size.toFloat() / totalWdCount).fillMaxHeight().background(KoriTheme.colors.info))
                        if (pendingWd.isNotEmpty()) Box(Modifier.weight(pendingWd.size.toFloat() / totalWdCount).fillMaxHeight().background(KoriTheme.colors.warning))
                        if (rejectedWd.isNotEmpty()) Box(Modifier.weight(rejectedWd.size.toFloat() / totalWdCount).fillMaxHeight().background(KoriTheme.colors.danger))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PipelineLegend("Paid", paidWd.size, KoriTheme.colors.success)
                    PipelineLegend("Approved", approvedWd.size, KoriTheme.colors.info)
                    PipelineLegend("Pending", pendingWd.size, KoriTheme.colors.warning)
                    PipelineLegend("Rejected", rejectedWd.size, KoriTheme.colors.danger)
                }
            }
        }

        // Health KPIs Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(
                    label = "Users ($verifiedUsers verified)",
                    value = users.size.toString(),
                    icon = Icons.Rounded.Group,
                    accent = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onJumpToUsers)
                )
                MetricPill(
                    label = "Banned / Live Tasks",
                    value = "$bannedUsers / $activeTasksCount",
                    icon = Icons.Rounded.TrendingUp,
                    accent = if (bannedUsers > 0) KoriTheme.colors.danger else KoriTheme.colors.success,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToManage(0) }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(
                    label = "Active Surveys",
                    value = activeSurveysCount.toString(),
                    icon = Icons.Rounded.PendingActions,
                    accent = KoriTheme.colors.info,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToManage(1) }
                )
                MetricPill(
                    label = "Live Notices",
                    value = activeNoticesCount.toString(),
                    icon = Icons.Rounded.Campaign,
                    accent = KoriTheme.colors.warning,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToManage(2) }
                )
            }
        }

        // Maintenance Mode & Global Settings
        item {
            KoriCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = null,
                            tint = if (maintenanceMode) KoriTheme.colors.danger else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Maintenance & Config",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = {
                            maintenanceMode = false
                            maintenanceMessage = ""
                            minWithdrawal = AppDefaults.MIN_WITHDRAWAL_AMOUNT.toInt().toString()
                            dailyGoal = AppDefaults.DAILY_EARNING_GOAL.toInt().toString()
                            dailyAdLimit = AdMobConfig.DEFAULT_DAILY_AD_LIMIT.toString()
                            adReward = AdMobConfig.DEFAULT_AD_REWARD_AMOUNT.toString()
                            referralBonus = AppDefaults.REFERRAL_BONUS_AMOUNT.toInt().toString()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = if (maintenanceMode) KoriTheme.colors.dangerContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Maintenance Mode",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (maintenanceMode) "Notice banner shown to all users" else "All earning & payout flows live",
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                        }
                        Switch(
                            checked = maintenanceMode,
                            onCheckedChange = { maintenanceMode = it },
                            modifier = Modifier.testTag("admin_maintenance_switch")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = maintenanceMessage,
                    onValueChange = { if (it.length <= 300) maintenanceMessage = it },
                    label = { Text("Maintenance Banner Message") },
                    placeholder = { Text("Scheduled maintenance in progress...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minWithdrawal,
                        onValueChange = { if (it.all(Char::isDigit)) minWithdrawal = it },
                        label = { Text("Min Payout (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dailyGoal,
                        onValueChange = { if (it.all(Char::isDigit)) dailyGoal = it },
                        label = { Text("Daily Goal (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dailyAdLimit,
                        onValueChange = { if (it.all(Char::isDigit)) dailyAdLimit = it },
                        label = { Text("Ad Limit / Day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = adReward,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() || it == '.' }) adReward = input
                        },
                        label = { Text("Ad Reward (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = referralBonus,
                    onValueChange = { if (it.all(Char::isDigit)) referralBonus = it },
                    label = { Text("Referral Bonus (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                GradientActionButton(
                    text = "Save Configuration",
                    icon = Icons.Rounded.Save,
                    loading = isBusy,
                    enabled = !isBusy,
                    onClick = {
                        onSaveAppConfig(
                            AppConfig(
                                maintenanceMode = maintenanceMode,
                                maintenanceMessage = maintenanceMessage.trim(),
                                minWithdrawalAmount = (minWithdrawal.toDoubleOrNull() ?: 100.0).coerceAtLeast(10.0),
                                dailyEarningGoal = (dailyGoal.toDoubleOrNull() ?: 100.0).coerceAtLeast(10.0),
                                dailyAdLimit = (dailyAdLimit.toLongOrNull() ?: 10L).coerceIn(1L, 100L),
                                adRewardAmount = (adReward.toDoubleOrNull() ?: 2.0).coerceIn(0.5, 500.0),
                                referralBonusAmount = (referralBonus.toDoubleOrNull() ?: 25.0).coerceAtLeast(0.0)
                            )
                        )
                    },
                    modifier = Modifier.testTag("admin_save_config_button")
                )
            }
        }
    }
}

@Composable
private fun AdminHeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.13f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD6CCFF),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    KoriCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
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
                    color = KoriTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PipelineLegend(label: String, count: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            text = "$label $count",
            style = MaterialTheme.typography.labelSmall,
            color = KoriTheme.colors.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}
