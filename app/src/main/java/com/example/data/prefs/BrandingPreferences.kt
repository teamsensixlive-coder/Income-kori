package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppBranding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.brandingDataStore by preferencesDataStore(name = "income_kori_branding_prefs")

class BrandingPreferences(private val context: Context) {
    private val brandingJsonKey = stringPreferencesKey("branding_json")

    val branding: Flow<AppBranding> = context.brandingDataStore.data.map { prefs ->
        val raw = prefs[brandingJsonKey]
        if (raw.isNullOrBlank()) {
            AppBranding()
        } else {
            decodeBranding(raw)
        }
    }

    suspend fun saveBranding(branding: AppBranding) {
        val json = encodeBranding(branding)
        context.brandingDataStore.edit { prefs ->
            prefs[brandingJsonKey] = json
        }
    }

    suspend fun clear() {
        context.brandingDataStore.edit { prefs ->
            prefs.remove(brandingJsonKey)
        }
    }

    private fun encodeBranding(b: AppBranding): String =
        JSONObject().apply {
            put("appTitle", b.appTitle)
            put("loginTitle", b.loginTitle)
            put("loginSubtitle", b.loginSubtitle)
            put("registerTitle", b.registerTitle)
            put("registerSubtitle", b.registerSubtitle)
            put("logoImage", b.logoImage)
            put("showLogoImage", b.showLogoImage)
            put("loginBannerImage", b.loginBannerImage)
            put("loginShowBanner", b.loginShowBanner)
            put("loginBannerOpacity", b.loginBannerOpacity)
            put("registerBannerImage", b.registerBannerImage)
            put("registerShowBanner", b.registerShowBanner)
            put("homeHeroBanner", b.homeHeroBanner)
            put("referralHeroBanner", b.referralHeroBanner)
        }.toString()

    private fun decodeBranding(raw: String): AppBranding = try {
        val o = JSONObject(raw)
        AppBranding(
            appTitle = o.optString("appTitle", "Income Kori").ifBlank { "Income Kori" },
            loginTitle = o.optString("loginTitle", "Welcome back!").ifBlank { "Welcome back!" },
            loginSubtitle = o.optString("loginSubtitle", "Watch ads, complete tasks, and earn rewards")
                .ifBlank { "Watch ads, complete tasks, and earn rewards" },
            registerTitle = o.optString("registerTitle", "Create Account").ifBlank { "Create Account" },
            registerSubtitle = o.optString("registerSubtitle", "Free registration").ifBlank { "Free registration" },
            logoImage = o.optString("logoImage", ""),
            showLogoImage = o.optBoolean("showLogoImage", false),
            loginBannerImage = o.optString("loginBannerImage", ""),
            loginShowBanner = o.optBoolean("loginShowBanner", true),
            loginBannerOpacity = o.optDouble("loginBannerOpacity", 0.92).coerceIn(0.05, 1.0),
            registerBannerImage = o.optString("registerBannerImage", ""),
            registerShowBanner = o.optBoolean("registerShowBanner", true),
            homeHeroBanner = o.optString("homeHeroBanner", ""),
            referralHeroBanner = o.optString("referralHeroBanner", ""),
        )
    } catch (_: Exception) {
        AppBranding()
    }
}
