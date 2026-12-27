package com.leprompt.foundit.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

/** Sesi login dan pengaturan notifikasi, disimpan dengan DataStore Preferences. */
class SessionPreferences(private val context: Context) {

    private object Keys {
        val USER_ID = longPreferencesKey("current_user_id")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
    }

    val currentUserId: Flow<Long?> = context.dataStore.data.map { it[Keys.USER_ID] }

    val notificationsEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.NOTIFICATIONS] ?: true }

    suspend fun currentUserIdOnce(): Long? = currentUserId.first()

    suspend fun notificationsEnabledOnce(): Boolean = notificationsEnabled.first()

    suspend fun setCurrentUser(id: Long?) {
        context.dataStore.edit { prefs ->
            id?.let { prefs[Keys.USER_ID] = it } ?: prefs.remove(Keys.USER_ID)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }
}
