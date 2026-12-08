package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AiEngineMode
import com.example.domain.AiModelSelection
import com.example.domain.DailyIntensity
import com.example.domain.MaterialThemeStyle
import com.example.domain.TextMergeMode
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.domain.UiEffectSettings
import com.example.domain.UiLightingPalette
import com.example.domain.UiLightingPreset
import com.example.ui.theme.DEFAULT_CUSTOM_ACCENT_ARGB
import com.example.ui.theme.argbForPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.studyPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studyhub_preferences"
)

@Immutable
data class StudyPreferencesData(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val materialThemeStyle: MaterialThemeStyle = MaterialThemeStyle.CUSTOM_ACCENT,
    val themeColorPreset: ThemeColorPreset = ThemeColorPreset.EMERALD,
    val customAccentColorArgb: Long = DEFAULT_CUSTOM_ACCENT_ARGB,
    val textMergeMode: TextMergeMode = TextMergeMode.OFF,
    val lastActiveTextMergeMode: TextMergeMode = TextMergeMode.COMPACT,
    val dailyIntensity: DailyIntensity = DailyIntensity.BALANCED,
    val targetDays: Int? = null,
    val dailyStudyMinutes: Int? = null,
    val preferOfflineMode: Boolean = false,
    val aiEngineMode: AiEngineMode = AiEngineMode.FIREBASE_AI_LOGIC,
    val aiModelSelection: AiModelSelection = AiModelSelection.AUTO,
    val customGeminiApiKey: String = "",
    val uiEffects: UiEffectSettings = UiEffectSettings(),
) {
    val professionalTextMergeEnabled: Boolean get() = textMergeMode.isEnabled
}

class StudyPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.studyPrefsDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MATERIAL_THEME_STYLE = stringPreferencesKey("material_theme_style")
        val THEME_COLOR_PRESET = stringPreferencesKey("theme_color_preset")
        val CUSTOM_ACCENT_ARGB = longPreferencesKey("custom_accent_argb")
        val PROFESSIONAL_TEXT_MERGE = booleanPreferencesKey("professional_text_merge")
        val TEXT_MERGE_MODE = stringPreferencesKey("text_merge_mode")
        val LAST_ACTIVE_TEXT_MERGE_MODE = stringPreferencesKey("last_active_text_merge_mode")
        val DAILY_INTENSITY = stringPreferencesKey("daily_intensity")
        val TARGET_DAYS = intPreferencesKey("target_days")
        val DAILY_STUDY_MINUTES = intPreferencesKey("daily_study_minutes")
        val PREFER_OFFLINE_MODE = booleanPreferencesKey("prefer_offline_mode")
        val AI_ENGINE_MODE = stringPreferencesKey("ai_engine_mode")
        val AI_MODEL_SELECTION = stringPreferencesKey("ai_model_selection")
        val CUSTOM_GEMINI_API_KEY = stringPreferencesKey("custom_gemini_api_key")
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
        } ?: ThemeColorPreset.EMERALD
        val materialStyle = prefs[Keys.MATERIAL_THEME_STYLE]?.let { raw ->
            MaterialThemeStyle.entries.firstOrNull { it.name == raw }
        } ?: if (preset == ThemeColorPreset.DYNAMIC) {
            MaterialThemeStyle.MATERIAL_YOU
        } else {
            MaterialThemeStyle.CUSTOM_ACCENT
        }
        val lastActiveTextMerge = prefs[Keys.LAST_ACTIVE_TEXT_MERGE_MODE]?.let { raw ->
            TextMergeMode.entries.firstOrNull { it.name == raw }
        }?.takeIf { it.isEnabled } ?: TextMergeMode.COMPACT
        val textMergeMode = prefs[Keys.TEXT_MERGE_MODE]?.let { raw ->
            TextMergeMode.entries.firstOrNull { it.name == raw }
        } ?: if (prefs[Keys.PROFESSIONAL_TEXT_MERGE] == true) {
            TextMergeMode.COMPACT
        } else {
            TextMergeMode.OFF
        }
        val intensity = prefs[Keys.DAILY_INTENSITY]?.let { raw ->
            DailyIntensity.entries.firstOrNull { it.name == raw }
        } ?: DailyIntensity.BALANCED
        val targetDays = prefs[Keys.TARGET_DAYS]?.takeIf { it in 1..730 }
        val dailyStudyMinutes = prefs[Keys.DAILY_STUDY_MINUTES]?.takeIf { it in 30..480 }
        val preferOffline = prefs[Keys.PREFER_OFFLINE_MODE] ?: false
        val aiEngineMode = prefs[Keys.AI_ENGINE_MODE]?.let { raw ->
            AiEngineMode.entries.firstOrNull { it.name == raw }
        } ?: AiEngineMode.FIREBASE_AI_LOGIC
        val aiModelSelection = prefs[Keys.AI_MODEL_SELECTION]?.let { raw ->
            AiModelSelection.entries.firstOrNull { it.name == raw }
        } ?: AiModelSelection.AUTO
        val customGeminiApiKey = prefs[Keys.CUSTOM_GEMINI_API_KEY].orEmpty().trim()

        val uiPreset = prefs[Keys.UI_PRESET]?.let { raw ->
            UiLightingPreset.entries.firstOrNull { it.name == raw }
        } ?: UiLightingPreset.CLASSIC
        val uiPalette = prefs[Keys.UI_PALETTE]?.let { raw ->
            UiLightingPalette.entries.firstOrNull { it.name == raw }
        } ?: UiLightingPalette.AUTO_THEME
        val defaults = UiEffectSettings.forPreset(
            if (uiPreset == UiLightingPreset.CUSTOM) UiLightingPreset.CLASSIC else uiPreset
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

        val customAccentColorArgb = (prefs[Keys.CUSTOM_ACCENT_ARGB] ?: argbForPreset(preset)) or 0xFF000000L

        StudyPreferencesData(
            themeMode = mode,
            materialThemeStyle = materialStyle,
            themeColorPreset = preset,
            customAccentColorArgb = customAccentColorArgb,
            textMergeMode = textMergeMode,
            lastActiveTextMergeMode = lastActiveTextMerge,
            dailyIntensity = intensity,
            targetDays = targetDays,
            dailyStudyMinutes = dailyStudyMinutes,
            preferOfflineMode = preferOffline,
            aiEngineMode = aiEngineMode,
            aiModelSelection = aiModelSelection,
            customGeminiApiKey = customGeminiApiKey,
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
                prefs[Keys.THEME_COLOR_PRESET] = ThemeColorPreset.EMERALD.name
            }
        }
    }

    suspend fun setThemeColorPreset(preset: ThemeColorPreset) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_COLOR_PRESET] = preset.name
            if (preset == ThemeColorPreset.DYNAMIC) {
                prefs[Keys.MATERIAL_THEME_STYLE] = MaterialThemeStyle.MATERIAL_YOU.name
            } else {
                prefs[Keys.MATERIAL_THEME_STYLE] = MaterialThemeStyle.CUSTOM_ACCENT.name
                prefs[Keys.CUSTOM_ACCENT_ARGB] = argbForPreset(preset)
            }
        }
    }

    suspend fun setCustomAccentColorArgb(argb: Long) {
        val normalized = argb or 0xFF000000L
        dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_ACCENT_ARGB] = normalized
            prefs[Keys.MATERIAL_THEME_STYLE] = MaterialThemeStyle.CUSTOM_ACCENT.name
            if (prefs[Keys.THEME_COLOR_PRESET] == ThemeColorPreset.DYNAMIC.name) {
                prefs[Keys.THEME_COLOR_PRESET] = ThemeColorPreset.EMERALD.name
            }
        }
    }

    suspend fun setTextMergeMode(mode: TextMergeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.TEXT_MERGE_MODE] = mode.name
            prefs[Keys.PROFESSIONAL_TEXT_MERGE] = mode.isEnabled
            if (mode.isEnabled) {
                prefs[Keys.LAST_ACTIVE_TEXT_MERGE_MODE] = mode.name
            }
        }
    }

    suspend fun setProfessionalTextMergeEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            if (enabled) {
                val restored = prefs[Keys.LAST_ACTIVE_TEXT_MERGE_MODE]?.let { raw ->
                    TextMergeMode.entries.firstOrNull { it.name == raw }
                }?.takeIf { it.isEnabled } ?: TextMergeMode.COMPACT
                prefs[Keys.TEXT_MERGE_MODE] = restored.name
                prefs[Keys.PROFESSIONAL_TEXT_MERGE] = true
            } else {
                prefs[Keys.TEXT_MERGE_MODE] = TextMergeMode.OFF.name
                prefs[Keys.PROFESSIONAL_TEXT_MERGE] = false
            }
        }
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

    suspend fun setAiEngineMode(mode: AiEngineMode) {
        dataStore.edit { prefs ->
            prefs[Keys.AI_ENGINE_MODE] = mode.name
            prefs[Keys.PREFER_OFFLINE_MODE] = false
        }
    }

    suspend fun setAiModelSelection(selection: AiModelSelection) {
        dataStore.edit { prefs ->
            prefs[Keys.AI_MODEL_SELECTION] = selection.name
        }
    }

    suspend fun restorePreferencesFromBackup(snapshot: BackupPreferencesSnapshot) {
        dataStore.edit { prefs ->
            prefs[Keys.DAILY_INTENSITY] = snapshot.dailyIntensity.name
            if (snapshot.targetDays != null && snapshot.targetDays > 0) {
                prefs[Keys.TARGET_DAYS] = snapshot.targetDays.coerceIn(1, 730)
            } else {
                prefs.remove(Keys.TARGET_DAYS)
            }
            if (snapshot.dailyStudyMinutes != null && snapshot.dailyStudyMinutes > 0) {
                prefs[Keys.DAILY_STUDY_MINUTES] = snapshot.dailyStudyMinutes.coerceIn(30, 480)
            } else {
                prefs.remove(Keys.DAILY_STUDY_MINUTES)
            }
            prefs[Keys.THEME_MODE] = snapshot.themeMode.name
            prefs[Keys.MATERIAL_THEME_STYLE] = snapshot.materialThemeStyle.name
            prefs[Keys.THEME_COLOR_PRESET] = snapshot.themeColorPreset.name
            prefs[Keys.CUSTOM_ACCENT_ARGB] = snapshot.customAccentColorArgb or 0xFF000000L
            prefs[Keys.TEXT_MERGE_MODE] = snapshot.textMergeMode.name
            prefs[Keys.PROFESSIONAL_TEXT_MERGE] = snapshot.textMergeMode.isEnabled
            if (snapshot.textMergeMode.isEnabled) {
                prefs[Keys.LAST_ACTIVE_TEXT_MERGE_MODE] = snapshot.textMergeMode.name
            }
            prefs[Keys.AI_MODEL_SELECTION] = snapshot.aiModelSelection.name
            prefs[Keys.AI_ENGINE_MODE] = snapshot.aiEngineMode.name
            prefs[Keys.PREFER_OFFLINE_MODE] = snapshot.preferOfflineMode

            snapshot.uiEffects?.let { ui ->
                prefs[Keys.UI_PRESET] = ui.preset.name
                prefs[Keys.UI_PALETTE] = ui.palette.name
                prefs[Keys.UI_EDGE_GLOW] = ui.edgeGlowEnabled
                prefs[Keys.UI_GRADIENT_LIGHTING] = ui.gradientLightingEnabled
                prefs[Keys.UI_GLASSMORPHISM] = ui.glassmorphismEnabled
                prefs[Keys.UI_CARD_TRANSPARENCY] = ui.cardTransparency.coerceIn(0f, 1f)
                prefs[Keys.UI_GLASS_BLUR] = ui.glassBlurLevel.coerceIn(0f, 1f)
                prefs[Keys.UI_GLOW_INTENSITY] = ui.glowIntensity.coerceIn(0.15f, 1f)
                prefs[Keys.UI_ANIMATION_SPEED] = ui.animationSpeed.coerceIn(0.25f, 2.5f)
                prefs[Keys.UI_TOUCH_SPOTLIGHT] = ui.touchSpotlightEnabled
            }
        }
    }

    suspend fun saveCustomGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        dataStore.edit { prefs ->
            if (cleaned.isBlank()) {
                prefs.remove(Keys.CUSTOM_GEMINI_API_KEY)
                if (prefs[Keys.AI_ENGINE_MODE] == AiEngineMode.CUSTOM_API_KEY.name) {
                    prefs[Keys.AI_ENGINE_MODE] = AiEngineMode.FIREBASE_AI_LOGIC.name
                }
            } else {
                prefs[Keys.CUSTOM_GEMINI_API_KEY] = cleaned
                prefs[Keys.AI_ENGINE_MODE] = AiEngineMode.CUSTOM_API_KEY.name
                prefs[Keys.PREFER_OFFLINE_MODE] = false
            }
        }
    }

    suspend fun clearCustomGeminiApiKey() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_GEMINI_API_KEY)
            if (prefs[Keys.AI_ENGINE_MODE] == AiEngineMode.CUSTOM_API_KEY.name) {
                prefs[Keys.AI_ENGINE_MODE] = AiEngineMode.FIREBASE_AI_LOGIC.name
            }
        }
    }

    suspend fun applyUiPreset(preset: UiLightingPreset) {
        val target = if (preset == UiLightingPreset.CUSTOM) UiLightingPreset.CLASSIC else preset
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
        val cfg = UiEffectSettings.forPreset(UiLightingPreset.CLASSIC)
        dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_ACCENT_ARGB] = DEFAULT_CUSTOM_ACCENT_ARGB
            prefs[Keys.MATERIAL_THEME_STYLE] = MaterialThemeStyle.CUSTOM_ACCENT.name
            prefs[Keys.THEME_COLOR_PRESET] = ThemeColorPreset.EMERALD.name
            prefs[Keys.UI_PRESET] = UiLightingPreset.CLASSIC.name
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
}

class AiResponseCacheStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )
    private val persistentPrefs = context.applicationContext.getSharedPreferences(
        PERSISTENT_PREFS_NAME,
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

    @Volatile
    private var inMemoryEntries: List<CacheEntry>? = null

    @Synchronized
    fun getPersistentJsonObject(key: String): JSONObject? {
        val raw = persistentPrefs.getString(key, null) ?: return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    @Synchronized
    fun putPersistentJsonObject(key: String, obj: JSONObject) {
        persistentPrefs.edit().putString(key, obj.toString()).apply()
    }

    @Synchronized
    fun removePersistentKey(key: String) {
        persistentPrefs.edit().remove(key).apply()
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
        inMemoryEntries = emptyList()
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
        val cached = inMemoryEntries
        if (cached != null) {
            val fresh = cached.filter { nowMs - it.cachedAt <= AI_CACHE_TTL_MS }
            if (fresh.size != cached.size) {
                inMemoryEntries = fresh
            }
            return fresh
        }
        val raw = prefs.getString(KEY_ENTRIES, null)
        val parsed = if (raw == null) {
            emptyList()
        } else {
            runCatching {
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
        inMemoryEntries = parsed
        return parsed
    }

    private fun saveEntries(entries: List<CacheEntry>) {
        inMemoryEntries = entries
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
        private const val PERSISTENT_PREFS_NAME = "studyhub_daily_lock_v1"
        private const val KEY_ENTRIES = "entries"
        private const val MAX_CACHE_ENTRIES = 80
        private const val AI_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
    }
}
