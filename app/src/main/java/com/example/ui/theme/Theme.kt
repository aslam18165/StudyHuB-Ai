package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.MaterialThemeStyle
import com.example.domain.TextMergeMode
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.domain.UiEffectSettings

@Immutable
data class StudyTextMergeConfig(
    val mode: TextMergeMode = TextMergeMode.OFF,
) {
    val enabled: Boolean get() = mode.isEnabled
    val bodyTextAlign: TextAlign get() = if (enabled) TextAlign.Justify else TextAlign.Start
    val cardSpacing: Dp
        get() = when (mode) {
            TextMergeMode.OFF -> 14.dp
            TextMergeMode.COMPACT -> 8.dp
            TextMergeMode.READER_FOCUS -> 16.dp
            TextMergeMode.ACADEMIC -> 12.dp
        }
    val sectionSpacing: Dp
        get() = when (mode) {
            TextMergeMode.OFF -> 10.dp
            TextMergeMode.COMPACT -> 6.dp
            TextMergeMode.READER_FOCUS -> 12.dp
            TextMergeMode.ACADEMIC -> 8.dp
        }
    val cardPadding: Dp
        get() = when (mode) {
            TextMergeMode.OFF -> 16.dp
            TextMergeMode.COMPACT -> 12.dp
            TextMergeMode.READER_FOCUS -> 18.dp
            TextMergeMode.ACADEMIC -> 14.dp
        }
    val contentHorizontalMargin: Dp
        get() = when (mode) {
            TextMergeMode.OFF -> 0.dp
            TextMergeMode.COMPACT -> 4.dp
            TextMergeMode.READER_FOCUS -> 6.dp
            TextMergeMode.ACADEMIC -> 2.dp
        }
}

val LocalStudyUiEffects = staticCompositionLocalOf { UiEffectSettings() }
val LocalStudyTextMerge = staticCompositionLocalOf { StudyTextMergeConfig() }

val StudyHubShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StudyHubTheme(
    themeMode: ThemeMode,
    materialThemeStyle: MaterialThemeStyle = MaterialThemeStyle.MATERIAL_YOU,
    colorPreset: ThemeColorPreset,
    uiEffects: UiEffectSettings = UiEffectSettings(),
    textMergeMode: TextMergeMode = TextMergeMode.OFF,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when (materialThemeStyle) {
        MaterialThemeStyle.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) Material3ClassicDarkScheme else Material3ClassicLightScheme
            }
        }
        MaterialThemeStyle.MATERIAL_3_CLASSIC -> {
            if (isDark) Material3ClassicDarkScheme else Material3ClassicLightScheme
        }
        MaterialThemeStyle.PAPER_SEPIA -> {
            if (isDark) PaperSepiaDarkScheme else PaperSepiaLightScheme
        }
        MaterialThemeStyle.CUSTOM_ACCENT -> {
            val effectivePreset = if (colorPreset == ThemeColorPreset.DYNAMIC) {
                ThemeColorPreset.INDIGO
            } else {
                colorPreset
            }
            presetColorScheme(effectivePreset, isDark)
        }
    }

    val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors
    val textMergeConfig = StudyTextMergeConfig(mode = textMergeMode)
    val activeTypography = when (textMergeMode) {
        TextMergeMode.OFF -> StudyHubTypography
        TextMergeMode.COMPACT -> StudyHubMergedTypography
        TextMergeMode.READER_FOCUS -> StudyHubReaderFocusTypography
        TextMergeMode.ACADEMIC -> StudyHubAcademicTypography
    }

    CompositionLocalProvider(
        LocalStudySemanticColors provides semanticColors,
        LocalStudyUiEffects provides uiEffects,
        LocalStudyTextMerge provides textMergeConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = activeTypography,
            shapes = StudyHubShapes,
            content = content,
        )
    }
}
