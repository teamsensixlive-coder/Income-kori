package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val referralCode: String = "",
    val referredByCode: String = "",
    val verificationStatus: String = "UNVERIFIED",
    val accountStatus: String = "ACTIVE",
    val role: String = "USER",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val availableBalance: Double = 0.0,
    val pendingBalance: Double = 0.0,
    val totalEarned: Double = 0.0,
    val totalWithdrawn: Double = 0.0,
    val todayEarned: Double = 0.0,
    val dailyGoal: Double = 100.0,
    val completedTasksCount: Long = 0L,
    val checkinStreak: Long = 0L,
    val adsWatchedToday: Long = 0L,
    val dailyAdLimit: Long = 10L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "BONUS",
    val amount: Double = 0.0,
    val credit: Boolean = true,
    val status: String = "PENDING",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RewardClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val claimType: String = "CHECKIN",
    val sourceId: String = "",
    val title: String = "",
    val claimDateKey: String = "",
    val rewardAmount: Double = 0.0,
    val status: String = "PENDING",
    val verificationToken: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TaskSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val category: String = "",
    val rewardAmount: Double = 0.0,
    val proofNote: String = "",
    val proofUrl: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val method: String = "bKash",
    val paymentNumber: String = "",
    val amount: Double = 0.0,
    val status: String = "PENDING",
    val note: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "ANNOUNCEMENT",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invitedName: String = "",
    val status: String = "PENDING",
    val bonusAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CatalogTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Daily",
    val requirements: String = "",
    val steps: String = "",
    val rewardAmount: Double = 0.0,
    val estimatedMinutes: Long = 2L,
    val maxSlots: Long = 0L,
    val completedSlots: Long = 0L,
    val actionUrl: String = "",
    val active: Boolean = true,
    val requiresManualReview: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SurveyItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val provider: String = "",
    val rewardAmount: Double = 0.0,
    val estimatedMinutes: Long = 3L,
    val questionsCount: Long = 5L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = "NORMAL",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val minWithdrawalAmount: Double = 100.0,
    val dailyEarningGoal: Double = 100.0,
    val dailyAdLimit: Long = 10L,
    val adRewardAmount: Double = 2.0,
    val referralBonusAmount: Double = 25.0,
    val updateBannerEnabled: Boolean = false,
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val updateMessage: String = "",
    val updateUrl: String = "",
    val forceUpdate: Boolean = false,
    val supportTelegramUrl: String = "",
    val supportWhatsappUrl: String = "",
    val supportEmail: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppBranding(
    @DocumentId val id: String = "default",
    val appTitle: String = "Income Kori",
    val loginTitle: String = "Welcome back!",
    val loginSubtitle: String = "Watch ads, complete tasks, and earn rewards",
    val registerTitle: String = "Create Account",
    val registerSubtitle: String = "Free registration",
    val logoImage: String = "",
    val showLogoImage: Boolean = false,
    val loginBannerImage: String = "",
    val loginShowBanner: Boolean = true,
    val loginBannerOpacity: Double = 0.92,
    val registerBannerImage: String = "",
    val registerShowBanner: Boolean = true,
    val homeHeroBanner: String = "",
    val referralHeroBanner: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
