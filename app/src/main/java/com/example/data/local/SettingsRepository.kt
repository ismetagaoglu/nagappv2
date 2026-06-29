package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

object SettingsKeys {
    val QUICK_SNOOZE_1 = intPreferencesKey("quick_snooze_1")
    val QUICK_SNOOZE_2 = intPreferencesKey("quick_snooze_2")
    val QUICK_SNOOZE_3 = intPreferencesKey("quick_snooze_3")
    val NAG_INTERVAL = intPreferencesKey("nag_interval")
    val GOOGLE_ACCOUNT = stringPreferencesKey("google_account")
}

data class AppSettings(
    val quickSnooze1: Int = 1,
    val quickSnooze2: Int = 5,
    val quickSnooze3: Int = 10,
    val nagIntervalMinutes: Int = 2,
    val googleAccount: String = ""
)

class SettingsRepository(private val context: Context) {
    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { preferences ->
        AppSettings(
            quickSnooze1 = preferences[SettingsKeys.QUICK_SNOOZE_1] ?: 1,
            quickSnooze2 = preferences[SettingsKeys.QUICK_SNOOZE_2] ?: 5,
            quickSnooze3 = preferences[SettingsKeys.QUICK_SNOOZE_3] ?: 10,
            nagIntervalMinutes = preferences[SettingsKeys.NAG_INTERVAL] ?: 2,
            googleAccount = preferences[SettingsKeys.GOOGLE_ACCOUNT] ?: ""
        )
    }
    
    suspend fun updateSettings(settings: AppSettings) {
        context.dataStore.edit { preferences ->
            preferences[SettingsKeys.QUICK_SNOOZE_1] = settings.quickSnooze1
            preferences[SettingsKeys.QUICK_SNOOZE_2] = settings.quickSnooze2
            preferences[SettingsKeys.QUICK_SNOOZE_3] = settings.quickSnooze3
            preferences[SettingsKeys.NAG_INTERVAL] = settings.nagIntervalMinutes
            preferences[SettingsKeys.GOOGLE_ACCOUNT] = settings.googleAccount
        }
    }
}
