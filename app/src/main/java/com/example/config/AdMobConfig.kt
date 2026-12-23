package com.example.config

/**
 * Separated AdMob configuration.
 * Official Google test rewarded unit ID is used during development.
 * Replace with your live AdMob App ID, Rewarded Unit ID, and Cloud Function
 * SSV (Server-Side Verification) endpoint before publishing.
 */
object AdMobConfig {
    const val USE_TEST_ADS = true
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val PRODUCTION_REWARDED_AD_UNIT_ID = ""

    val activeRewardedAdUnitId: String
        get() = if (USE_TEST_ADS || PRODUCTION_REWARDED_AD_UNIT_ID.isBlank()) {
            TEST_REWARDED_AD_UNIT_ID
        } else {
            PRODUCTION_REWARDED_AD_UNIT_ID
        }

    const val DEFAULT_DAILY_AD_LIMIT = 10
    const val DEFAULT_AD_REWARD_AMOUNT = 2.0
    const val AD_COOLDOWN_SECONDS = 30
    const val SSV_ENDPOINT_PLACEHOLDER = "https://<region>-<project-id>.cloudfunctions.net/verifyAdMobReward"
}
