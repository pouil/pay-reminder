package com.example.payreminder.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.first

private val Context.payReminderDataStore by preferencesDataStore(
    name = "pay_reminder_settings",
)

class SettingsStore(
    private val context: Context,
) {
    private val serverUrlKey = stringPreferencesKey("server_url")
    private val sessionCookieKey = stringPreferencesKey("session_cookie")

    suspend fun read(): StoredSettings {
        return try {
            val preferences = context.payReminderDataStore.data.first()
            StoredSettings(
                serverUrl = preferences[serverUrlKey],
                sessionCookie = preferences[sessionCookieKey],
            )
        } catch (_: IOException) {
            StoredSettings()
        }
    }

    suspend fun saveLogin(serverUrl: String, sessionCookie: String) {
        context.payReminderDataStore.edit { preferences ->
            preferences[serverUrlKey] = serverUrl
            preferences[sessionCookieKey] = sessionCookie
        }
    }

    suspend fun clearSession() {
        context.payReminderDataStore.edit { preferences ->
            preferences.remove(sessionCookieKey)
        }
    }
}

data class StoredSettings(
    val serverUrl: String? = null,
    val sessionCookie: String? = null,
)
