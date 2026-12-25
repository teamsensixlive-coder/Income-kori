package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.notificationDataStore by preferencesDataStore(name = "incomekori_notification_prefs")

class NotificationPreferences(private val context: Context) {

    private object Keys {
        val SEEN_ANNOUNCEMENT_IDS = stringSetPreferencesKey("seen_announcement_ids")
        val SEEDED_ANNOUNCEMENTS = booleanPreferencesKey("seeded_announcements")
        val ASKED_PERMISSION = booleanPreferencesKey("asked_notification_permission")
    }

    suspend fun hasAskedPermission(): Boolean =
        context.notificationDataStore.data.first()[Keys.ASKED_PERMISSION] ?: false

    suspend fun markPermissionAsked() {
        context.notificationDataStore.edit { prefs ->
            prefs[Keys.ASKED_PERMISSION] = true
        }
    }

    suspend fun isSeeded(): Boolean =
        context.notificationDataStore.data.first()[Keys.SEEDED_ANNOUNCEMENTS] ?: false

    suspend fun getSeenAnnouncementIds(): Set<String> =
        context.notificationDataStore.data.first()[Keys.SEEN_ANNOUNCEMENT_IDS] ?: emptySet()

    suspend fun markAnnouncementsSeen(ids: Collection<String>, markSeeded: Boolean = false) {
        if (ids.isEmpty() && !markSeeded) return
        context.notificationDataStore.edit { prefs ->
            if (markSeeded) {
                prefs[Keys.SEEDED_ANNOUNCEMENTS] = true
            }
            if (ids.isNotEmpty()) {
                val updated = (prefs[Keys.SEEN_ANNOUNCEMENT_IDS] ?: emptySet()) + ids
                // Bound stored ID set size safely
                prefs[Keys.SEEN_ANNOUNCEMENT_IDS] = if (updated.size > 200) {
                    updated.toList().takeLast(200).toSet()
                } else {
                    updated
                }
            }
        }
    }
}
