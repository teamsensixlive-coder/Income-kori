package com.example.config

import com.example.data.model.Announcement
import com.example.data.model.CatalogTask
import com.example.data.model.SurveyItem
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class WithdrawalMethod(val label: String, val prefixHint: String) {
    BKASH("bKash", "01XXXXXXXXX"),
    NAGAD("Nagad", "01XXXXXXXXX"),
    ROCKET("Rocket", "01XXXXXXXXX")
}

object AppDefaults {
    const val CURRENCY_SYMBOL = "৳"
    const val MIN_WITHDRAWAL_AMOUNT = 100.0
    const val MAX_WITHDRAWAL_AMOUNT = 50000.0
    const val DAILY_EARNING_GOAL = 100.0
    const val REFERRAL_BONUS_AMOUNT = 25.0
    const val REFERRAL_LINK_BASE = "https://incomekori.app/invite/"
    const val SUPPORT_EMAIL = "support@incomekori.app"
    const val ADMIN_EMAIL = "arkoahmed1433@gmail.com"
    const val GLOBAL_CONFIG_DOC_ID = "global"
    const val PUBLIC_BRANDING_DOC_ID = "default"

    val BD_PHONE_REGEX = Regex("^01[3-9][0-9]{8}$")
    val REFERRAL_CODE_REGEX = Regex("^[A-Z0-9]{6,20}$")

    val WEEKLY_CHECKIN_REWARDS = listOf(5.0, 8.0, 10.0, 12.0, 15.0, 20.0, 35.0)

    val TASK_CATEGORIES = listOf(
        "All",
        "Social Media",
        "App Install",
        "Website Visit",
        "Video Watch",
        "Daily",
        "Special"
    )

    fun formatCurrency(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        return "$CURRENCY_SYMBOL${formatter.format(amount)}"
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun formatDateTime(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "Just now"
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(epochMillis))
    }

    fun formatShortDate(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "New account"
        return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(epochMillis))
    }

    /**
     * Starter catalog shown when the Firestore admin-managed catalog collection is empty.
     * Submissions still persist securely to Firestore as PENDING requests for review.
     */
    val starterTasks: List<CatalogTask> = listOf(
        CatalogTask(
            id = "task_social_fb",
            title = "Follow Official Facebook Page",
            description = "Follow the Income Kori community page and engage with the pinned announcement.",
            category = "Social Media",
            requirements = "Submit your profile name or screenshot link after following.",
            rewardAmount = 15.0,
            estimatedMinutes = 2,
            actionUrl = "https://facebook.com",
            active = true,
            requiresManualReview = true
        ),
        CatalogTask(
            id = "task_social_tg",
            title = "Join Telegram Announcement Channel",
            description = "Stay updated on daily bonus drops, payouts, and new high-reward offers.",
            category = "Social Media",
            requirements = "Provide your Telegram @username for admin check.",
            rewardAmount = 12.0,
            estimatedMinutes = 1,
            actionUrl = "https://t.me",
            active = true,
            requiresManualReview = true
        ),
        CatalogTask(
            id = "task_app_fintech",
            title = "Install & Explore Budget Companion",
            description = "Download the partner utility app, create a profile, and explore one feature.",
            category = "App Install",
            requirements = "Submit confirmation code or screenshot link after 3 minutes of use.",
            rewardAmount = 45.0,
            estimatedMinutes = 5,
            actionUrl = "https://play.google.com/store",
            active = true,
            requiresManualReview = true
        ),
        CatalogTask(
            id = "task_web_guide",
            title = "Read Digital Safety Guide",
            description = "Visit the partner blog article and read through the mobile wallet security checklist.",
            category = "Website Visit",
            requirements = "Enter the tip number listed at the bottom of the page.",
            rewardAmount = 8.0,
            estimatedMinutes = 3,
            actionUrl = "https://safety.google",
            active = true,
            requiresManualReview = true
        ),
        CatalogTask(
            id = "task_video_intro",
            title = "Watch Tutorial: How Payouts Work",
            description = "Watch the short walkthrough on verifying bKash, Nagad, and Rocket payouts.",
            category = "Video Watch",
            requirements = "Confirm the keyword shown in the last 10 seconds.",
            rewardAmount = 10.0,
            estimatedMinutes = 3,
            actionUrl = "https://youtube.com",
            active = true,
            requiresManualReview = true
        ),
        CatalogTask(
            id = "task_daily_quiz",
            title = "Daily Smart Earner Check",
            description = "Share one quick feedback tip about what tasks you want to see tomorrow.",
            category = "Daily",
            requirements = "Write at least one sentence of feedback.",
            rewardAmount = 10.0,
            estimatedMinutes = 2,
            actionUrl = "",
            active = true,
            requiresManualReview = true
        ),
        CatalogTask(
            id = "task_special_review",
            title = "Complete Profile & Payout Setup",
            description = "Update your full name and valid Bangladesh payout number in your profile.",
            category = "Special",
            requirements = "Submit confirmation note once your phone number is saved.",
            rewardAmount = 25.0,
            estimatedMinutes = 2,
            actionUrl = "",
            active = true,
            requiresManualReview = true
        ),
    )

    val starterSurveys: List<SurveyItem> = listOf(
        SurveyItem(
            id = "survey_mfs_prefs",
            title = "Mobile Wallet Usage Habits",
            provider = "Kori Research",
            rewardAmount = 20.0,
            estimatedMinutes = 4,
            questionsCount = 8,
            active = true
        ),
        SurveyItem(
            id = "survey_ecommerce",
            title = "Online Shopping & Delivery Feedback",
            provider = "BD Pulse Panel",
            rewardAmount = 30.0,
            estimatedMinutes = 6,
            questionsCount = 12,
            active = true
        ),
        SurveyItem(
            id = "survey_telecom",
            title = "Mobile Data & Recharge Experience",
            provider = "Insight Grid",
            rewardAmount = 15.0,
            estimatedMinutes = 3,
            questionsCount = 6,
            active = true
        ),
    )

    val starterAnnouncements: List<Announcement> = listOf(
        Announcement(
            id = "ann_welcome",
            title = "Server-Verified Rewards Active",
            message = "All claims, tasks, and withdrawal requests are logged securely in Cloud Firestore for anti-fraud review.",
            priority = "IMPORTANT",
            active = true
        ),
        Announcement(
            id = "ann_weekend_bonus",
            title = "Invite Friends, Earn ${formatCurrency(REFERRAL_BONUS_AMOUNT)}",
            message = "Share your unique referral code. Bonuses unlock after your friend completes their first verified task.",
            priority = "NORMAL",
            active = true
        ),
    )
}
