package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "agenda_legal_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val defaultHearingAlertMinutes: Int = 1440,
    val defaultWorkAlertMinutes: Int = 60,
    val defaultPersonalAlertMinutes: Int = 30,
    val notificationsEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HEARING_ALERT_MINUTES = intPreferencesKey("hearing_alert_minutes")
        val WORK_ALERT_MINUTES = intPreferencesKey("work_alert_minutes")
        val PERSONAL_ALERT_MINUTES = intPreferencesKey("personal_alert_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.AUTO

        UserPreferences(
            themeMode = mode,
            defaultHearingAlertMinutes = prefs[Keys.HEARING_ALERT_MINUTES] ?: 1440,
            defaultWorkAlertMinutes = prefs[Keys.WORK_ALERT_MINUTES] ?: 60,
            defaultPersonalAlertMinutes = prefs[Keys.PERSONAL_ALERT_MINUTES] ?: 30,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultHearingAlertMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.HEARING_ALERT_MINUTES] = minutes }
    }

    suspend fun setDefaultWorkAlertMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.WORK_ALERT_MINUTES] = minutes }
    }

    suspend fun setDefaultPersonalAlertMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.PERSONAL_ALERT_MINUTES] = minutes }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
