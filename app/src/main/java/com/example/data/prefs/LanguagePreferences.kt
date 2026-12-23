package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppLanguage(val code: String, val shortLabel: String, val fullLabel: String) {
    ENGLISH("en", "EN", "English"),
    BANGLA("bn", "বাংলা", "বাংলা (Bangla)")
}

private val Context.languageDataStore by preferencesDataStore(name = "income_kori_lang_prefs")

class LanguagePreferences(private val context: Context) {
    private val langKey = stringPreferencesKey("app_language")

    val language: Flow<AppLanguage> = context.languageDataStore.data.map { prefs ->
        val raw = prefs[langKey]
        enumValues<AppLanguage>().firstOrNull { it.code == raw } ?: AppLanguage.ENGLISH
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.languageDataStore.edit { prefs ->
            prefs[langKey] = language.code
        }
    }
}
