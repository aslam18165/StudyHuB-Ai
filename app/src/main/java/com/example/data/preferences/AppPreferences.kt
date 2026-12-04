package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.AiProvider
import com.example.data.local.DailyIntensity
import com.example.data.local.ThemeColorPreset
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
        val TARGET_DAYS = intPreferencesKey("target_days")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val THEME_COLOR_PRESET = stringPreferencesKey("theme_color_preset")
    }

    val themeMode: Flow<ThemeMode> = context.studyHubDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    val themeColorPreset: Flow<ThemeColorPreset> = context.studyHubDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_COLOR_PRESET] ?: ThemeColorPreset.DYNAMIC.name
        runCatching { ThemeColorPreset.valueOf(raw) }.getOrDefault(ThemeColorPreset.DYNAMIC)
    }

    val dailyIntensity: Flow<DailyIntensity> = context.studyHubDataStore.data.map { prefs ->
        val raw = prefs[Keys.DAILY_INTENSITY] ?: DailyIntensity.BALANCED.name
        runCatching { DailyIntensity.valueOf(raw) }.getOrDefault(DailyIntensity.BALANCED)
    }

    val preferOfflineMode: Flow<Boolean> = context.studyHubDataStore.data.map { prefs ->
        prefs[Keys.PREFER_OFFLINE_MODE] ?: false
    }

    val targetDays: Flow<Int?> = context.studyHubDataStore.data.map { prefs ->
        val value = prefs[Keys.TARGET_DAYS] ?: 0
        if (value > 0) value else null
    }

    val aiProvider: Flow<AiProvider> = context.studyHubDataStore.data.map { prefs ->
        val raw = prefs[Keys.AI_PROVIDER] ?: AiProvider.AUTO.name
        runCatching { AiProvider.valueOf(raw) }.getOrDefault(AiProvider.AUTO)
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

    suspend fun setThemeColorPreset(preset: ThemeColorPreset) {
        context.studyHubDataStore.edit { it[Keys.THEME_COLOR_PRESET] = preset.name }
    }

    suspend fun setDailyIntensity(intensity: DailyIntensity) {
        context.studyHubDataStore.edit { it[Keys.DAILY_INTENSITY] = intensity.name }
    }

    suspend fun setPreferOfflineMode(enabled: Boolean) {
        context.studyHubDataStore.edit { it[Keys.PREFER_OFFLINE_MODE] = enabled }
    }

    suspend fun setTargetDays(days: Int?) {
        context.studyHubDataStore.edit { prefs ->
            if (days == null || days <= 0) {
                prefs.remove(Keys.TARGET_DAYS)
            } else {
                prefs[Keys.TARGET_DAYS] = days.coerceIn(1, 730)
            }
        }
    }

    suspend fun setAiProvider(provider: AiProvider) {
        context.studyHubDataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }
}
