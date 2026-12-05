package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.DailyIntensity
import com.example.domain.MaterialThemeStyle
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.domain.UiEffectSettings
import com.example.domain.UiLightingPalette
import com.example.domain.UiLightingPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.studyPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studyhub_preferences"
)

data class StudyPreferencesData(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val materialThemeStyle: MaterialThemeStyle = MaterialThemeStyle.MATERIAL_YOU,
    val themeColorPreset: ThemeColorPreset = ThemeColorPreset.DYNAMIC,
    val professionalTextMergeEnabled: Boolean = false,
    val dailyIntensity: DailyIntensity = DailyIntensity.BALANCED,
    val targetDays: Int? = null,
    val dailyStudyMinutes: Int? = null,
    val preferOfflineMode: Boolean = false,
    val uiEffects: UiEffectSettings = UiEffectSettings(),
)

class StudyPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.studyPrefsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MATERIAL_THEME_STYLE = stringPreferencesKey("material_theme_style")
        val THEME_COLOR_PRESET = stringPreferencesKey("theme_color_preset")
        val PROFESSIONAL_TEXT_MERGE = booleanPreferencesKey("professional_text_merge")
        val DAILY_INTENSITY = stringPreferencesKey("daily_intensity")
        val TARGET_DAYS = intPreferencesKey("target_days")
        val DAILY_STUDY_MINUTES = intPreferencesKey("daily_study_minutes")
        val PREFER_OFFLINE_MODE = booleanPreferencesKey("prefer_offline_mode")
        val UI_PRESET = stringPreferencesKey("ui_preset")
        val UI_PALETTE = stringPreferencesKey("ui_palette")
        val UI_EDGE_GLOW = booleanPreferencesKey("ui_edge_glow")
        val UI_GRADIENT_LIGHTING = booleanPreferencesKey("ui_gradient_lighting")
        val UI_GLASSMORPHISM = booleanPreferencesKey("ui_glassmorphism")
        val UI_CARD_TRANSPARENCY = floatPreferencesKey("ui_card_transparency")
        val UI_GLASS_BLUR = floatPreferencesKey("ui_glass_blur")
        val UI_GLOW_INTENSITY = floatPreferencesKey("ui_glow_intensity")
        val UI_ANIMATION_SPEED = floatPreferencesKey("ui_animation_speed")
        val UI_TOUCH_SPOTLIGHT = booleanPreferencesKey("ui_touch_spotlight")
    }

    val preferencesFlow: Flow<StudyPreferencesData> = dataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.SYSTEM
        val preset = prefs[Keys.THEME_COLOR_PRESET]?.let { raw ->
            ThemeColorPreset.entries.firstOrNull { it.name == raw }
        } ?: ThemeColorPreset.DYNAMIC
        val materialStyle = prefs[Keys.MATERIAL_THEME_STYLE]?.let { raw ->
            MaterialThemeStyle.entries.firstOrNull { it.name == raw }
        } ?: if (preset == ThemeColorPreset.DYNAMIC) {
            MaterialThemeStyle.MATERIAL_YOU
        } else {
            MaterialThemeStyle.CUSTOM_ACCENT
        }
        val professionalTextMerge = prefs[Keys.PROFESSIONAL_TEXT_MERGE] ?: false
        val intensity = prefs[Keys.DAILY_INTENSITY]?.let { raw ->
            DailyIntensity.entries.firstOrNull { it.name == raw }
        } ?: DailyIntensity.BALANCED
        val targetDays = prefs[Keys.TARGET_DAYS]?.takeIf { it in 1..730 }
        val dailyStudyMinutes = prefs[Keys.DAILY_STUDY_MINUTES]?.takeIf { it in 30..480 }
        val preferOffline = prefs[Keys.PREFER_OFFLINE_MODE] ?: false

        val uiPreset = prefs[Keys.UI_PRESET]?.let { raw ->
            UiLightingPreset.entries.firstOrNull { it.name == raw }
        } ?: UiLightingPreset.FROST_STUDIO
        val uiPalette = prefs[Keys.UI_PALETTE]?.let { raw ->
            UiLightingPalette.entries.firstOrNull { it.name == raw }
        } ?: UiLightingPalette.AUTO_THEME
        val defaults = UiEffectSettings.forPreset(
            if (uiPreset == UiLightingPreset.CUSTOM) UiLightingPreset.FROST_STUDIO else uiPreset
        )

        val uiEffects = UiEffectSettings(
            preset = uiPreset,
            palette = uiPalette,
            edgeGlowEnabled = prefs[Keys.UI_EDGE_GLOW] ?: defaults.edgeGlowEnabled,
            gradientLightingEnabled = prefs[Keys.UI_GRADIENT_LIGHTING] ?: defaults.gradientLightingEnabled,
            glassmorphismEnabled = prefs[Keys.UI_GLASSMORPHISM] ?: defaults.glassmorphismEnabled,
            cardTransparency = (prefs[Keys.UI_CARD_TRANSPARENCY] ?: defaults.cardTransparency).coerceIn(0f, 1f),
            glassBlurLevel = (prefs[Keys.UI_GLASS_BLUR] ?: defaults.glassBlurLevel).coerceIn(0f, 1f),
            glowIntensity = (prefs[Keys.UI_GLOW_INTENSITY] ?: defaults.glowIntensity).coerceIn(0.15f, 1f),
            animationSpeed = (prefs[Keys.UI_ANIMATION_SPEED] ?: defaults.animationSpeed).coerceIn(0.25f, 2.5f),
            touchSpotlightEnabled = prefs[Keys.UI_TOUCH_SPOTLIGHT] ?: defaults.touchSpotlightEnabled,
        )

        StudyPreferencesData(
            themeMode = mode,
            materialThemeStyle = materialStyle,
            themeColorPreset = preset,
            professionalTextMergeEnabled = professionalTextMerge,
            dailyIntensity = intensity,
            targetDays = targetDays,
            dailyStudyMinutes = dailyStudyMinutes,
            preferOfflineMode = preferOffline,
            uiEffects = uiEffects,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setMaterialThemeStyle(style: MaterialThemeStyle) {
        dataStore.edit { prefs ->
            prefs[Keys.MATERIAL_THEME_STYLE] = style.name
            if (style == MaterialThemeStyle.MATERIAL_YOU) {
                prefs[Keys.THEME_COLOR_PRESET] = ThemeColorPreset.DYNAMIC.name
            } else if (style == MaterialThemeStyle.CUSTOM_ACCENT &&
                prefs[Keys.THEME_COLOR_PRESET] == ThemeColorPreset.DYNAMIC.name
            ) {
                prefs[Keys.THEME_COLOR_PRESET] = ThemeColorPreset.INDIGO.name
            }
        }
    }

    suspend fun setThemeColorPreset(preset: ThemeColorPreset) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_COLOR_PRESET] = preset.name
            prefs[Keys.MATERIAL_THEME_STYLE] = if (preset == ThemeColorPreset.DYNAMIC) {
                MaterialThemeStyle.MATERIAL_YOU.name
            } else {
                MaterialThemeStyle.CUSTOM_ACCENT.name
            }
        }
    }

    suspend fun setProfessionalTextMergeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.PROFESSIONAL_TEXT_MERGE] = enabled }
    }

    suspend fun setDailyIntensity(intensity: DailyIntensity) {
        dataStore.edit { it[Keys.DAILY_INTENSITY] = intensity.name }
    }

    suspend fun setTargetDays(days: Int?) {
        dataStore.edit { prefs ->
            if (days == null || days <= 0) {
                prefs.remove(Keys.TARGET_DAYS)
            } else {
                prefs[Keys.TARGET_DAYS] = days.coerceIn(1, 730)
            }
        }
    }

    suspend fun setDailyStudyMinutes(minutes: Int?) {
        dataStore.edit { prefs ->
            if (minutes == null || minutes <= 0) {
                prefs.remove(Keys.DAILY_STUDY_MINUTES)
            } else {
                prefs[Keys.DAILY_STUDY_MINUTES] = minutes.coerceIn(30, 480)
            }
        }
    }

    suspend fun setPreferOfflineMode(preferOffline: Boolean) {
        dataStore.edit { it[Keys.PREFER_OFFLINE_MODE] = preferOffline }
    }

    suspend fun applyUiPreset(preset: UiLightingPreset) {
        val target = if (preset == UiLightingPreset.CUSTOM) UiLightingPreset.FROST_STUDIO else preset
        val cfg = UiEffectSettings.forPreset(target)
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = target.name
            prefs[Keys.UI_PALETTE] = cfg.palette.name
            prefs[Keys.UI_EDGE_GLOW] = cfg.edgeGlowEnabled
            prefs[Keys.UI_GRADIENT_LIGHTING] = cfg.gradientLightingEnabled
            prefs[Keys.UI_GLASSMORPHISM] = cfg.glassmorphismEnabled
            prefs[Keys.UI_CARD_TRANSPARENCY] = cfg.cardTransparency
            prefs[Keys.UI_GLASS_BLUR] = cfg.glassBlurLevel
            prefs[Keys.UI_GLOW_INTENSITY] = cfg.glowIntensity
            prefs[Keys.UI_ANIMATION_SPEED] = cfg.animationSpeed
            prefs[Keys.UI_TOUCH_SPOTLIGHT] = cfg.touchSpotlightEnabled
        }
    }

    suspend fun setUiPalette(palette: UiLightingPalette) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_PALETTE] = palette.name
        }
    }

    suspend fun setEdgeGlowEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_EDGE_GLOW] = enabled
        }
    }

    suspend fun setGradientLightingEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_GRADIENT_LIGHTING] = enabled
        }
    }

    suspend fun setGlassmorphismEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_GLASSMORPHISM] = enabled
            if (enabled && (prefs[Keys.UI_CARD_TRANSPARENCY] ?: 0f) < 0.05f) {
                prefs[Keys.UI_CARD_TRANSPARENCY] = 0.20f
            } else if (!enabled) {
                prefs[Keys.UI_CARD_TRANSPARENCY] = 0.0f
            }
        }
    }

    suspend fun setCardTransparency(transparency: Float) {
        val clamped = transparency.coerceIn(0f, 1f)
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_CARD_TRANSPARENCY] = clamped
            prefs[Keys.UI_GLASSMORPHISM] = clamped > 0.01f
        }
    }

    suspend fun setGlassBlurLevel(level: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_GLASS_BLUR] = level.coerceIn(0f, 1f)
        }
    }

    suspend fun setGlowIntensity(intensity: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_GLOW_INTENSITY] = intensity.coerceIn(0.15f, 1f)
        }
    }

    suspend fun setAnimationSpeed(speed: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_ANIMATION_SPEED] = speed.coerceIn(0.25f, 2.5f)
        }
    }

    suspend fun setTouchSpotlightEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_PRESET] = UiLightingPreset.CUSTOM.name
            prefs[Keys.UI_TOUCH_SPOTLIGHT] = enabled
        }
    }

    suspend fun resetUiEffects() {
        applyUiPreset(UiLightingPreset.FROST_STUDIO)
    }
}

class AiResponseCacheStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private data class CacheEntry(
        val key: String,
        val payloadJson: String,
        val cachedAt: Long,
    )

    fun stableHash(input: String): String {
        var h = 0x811c9dc5.toInt()
        for (ch in input) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return (h.toLong() and 0xffffffffL).toString(16)
    }

    fun getCachedString(key: String): String? {
        val raw = getRawEntry(key) ?: return null
        return runCatching { JSONObject(raw).optString("value") }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun putCachedString(key: String, value: String) {
        val obj = JSONObject().put("value", value)
        putRawEntry(key, obj.toString())
    }

    fun getCachedJsonArray(key: String): JSONArray? {
        val raw = getRawEntry(key) ?: return null
        return runCatching { JSONArray(raw) }.getOrNull()
    }

    fun putCachedJsonArray(key: String, array: JSONArray) {
        putRawEntry(key, array.toString())
    }

    fun getCachedJsonObject(key: String): JSONObject? {
        val raw = getRawEntry(key) ?: return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    fun putCachedJsonObject(key: String, obj: JSONObject) {
        putRawEntry(key, obj.toString())
    }

    fun removeKey(key: String) {
        val now = System.currentTimeMillis()
        val remaining = loadValidEntries(now).filterNot { it.key == key }
        saveEntries(remaining)
    }

    @Synchronized
    fun countEntriesForScope(uidScope: String): Int {
        val prefix = "$uidScope:"
        return loadValidEntries(System.currentTimeMillis()).count { it.key.startsWith(prefix) }
    }

    @Synchronized
    fun clearForScope(uidScope: String) {
        val prefix = "$uidScope:"
        val remaining = loadValidEntries(System.currentTimeMillis()).filterNot { it.key.startsWith(prefix) }
        saveEntries(remaining)
    }

    @Synchronized
    fun clearAll() {
        prefs.edit().clear().apply()
    }

    @Synchronized
    private fun getRawEntry(key: String): String? {
        val now = System.currentTimeMillis()
        val entries = loadValidEntries(now)
        return entries.firstOrNull { it.key == key }?.payloadJson
    }

    @Synchronized
    private fun putRawEntry(key: String, payloadJson: String) {
        val now = System.currentTimeMillis()
        val entries = loadValidEntries(now).filterNot { it.key == key }.toMutableList()
        entries.add(CacheEntry(key = key, payloadJson = payloadJson, cachedAt = now))
        val trimmed = entries.sortedByDescending { it.cachedAt }.take(MAX_CACHE_ENTRIES)
        saveEntries(trimmed)
    }

    private fun loadValidEntries(nowMs: Long): List<CacheEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val k = item.optString("key")
                    val p = item.optString("payload")
                    val cachedAt = item.optLong("cachedAt", 0L)
                    if (k.isNotBlank() && p.isNotBlank() && nowMs - cachedAt <= AI_CACHE_TTL_MS) {
                        add(CacheEntry(k, p, cachedAt))
                    }
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun saveEntries(entries: List<CacheEntry>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject()
                    .put("key", entry.key)
                    .put("payload", entry.payloadJson)
                    .put("cachedAt", entry.cachedAt)
            )
        }
        prefs.edit().putString(KEY_ENTRIES, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "studyhub_ai_cache_v2"
        private const val KEY_ENTRIES = "entries"
        private const val MAX_CACHE_ENTRIES = 80
        private const val AI_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
