package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.DailyIntensity
import com.example.data.local.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.studyHubDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studyhub_local_prefs"
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_INTENSITY = stringPreferencesKey("daily_intensity")
        val PREFER_OFFLINE_MODE = booleanPreferencesKey("prefer_offline_mode")
        val INITIAL_SEED_DONE = booleanPreferencesKey("initial_seed_done")
    }

    val themeMode: Flow<ThemeMode> = context.studyHubDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    val dailyIntensity: Flow<DailyIntensity> = context.studyHubDataStore.data.map { prefs ->
        val raw = prefs[Keys.DAILY_INTENSITY] ?: DailyIntensity.BALANCED.name
        runCatching { DailyIntensity.valueOf(raw) }.getOrDefault(DailyIntensity.BALANCED)
    }

    val preferOfflineMode: Flow<Boolean> = context.studyHubDataStore.data.map { prefs ->
        prefs[Keys.PREFER_OFFLINE_MODE] ?: false
    }

    suspend fun isInitialSeedDone(): Boolean {
        return context.studyHubDataStore.data.first()[Keys.INITIAL_SEED_DONE] ?: false
    }

    suspend fun markInitialSeedDone() {
        context.studyHubDataStore.edit { it[Keys.INITIAL_SEED_DONE] = true }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.studyHubDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDailyIntensity(intensity: DailyIntensity) {
        context.studyHubDataStore.edit { it[Keys.DAILY_INTENSITY] = intensity.name }
    }

    suspend fun setPreferOfflineMode(enabled: Boolean) {
        context.studyHubDataStore.edit { it[Keys.PREFER_OFFLINE_MODE] = enabled }
    }
}
