package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.MaterialThemeStyle
import com.example.domain.TextMergeMode
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.domain.UiEffectSettings
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.rememberSystemMotionConfig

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
val LocalStudyCustomAccentArgb = staticCompositionLocalOf { DEFAULT_CUSTOM_ACCENT_ARGB }

val StudyHubShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun StudyHubTheme(
    themeMode: ThemeMode,
    materialThemeStyle: MaterialThemeStyle = MaterialThemeStyle.CUSTOM_ACCENT,
    colorPreset: ThemeColorPreset,
    customAccentArgb: Long = DEFAULT_CUSTOM_ACCENT_ARGB,
    uiEffects: UiEffectSettings = UiEffectSettings(),
    textMergeMode: TextMergeMode = TextMergeMode.OFF,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val motionConfig = rememberSystemMotionConfig()
    val context = LocalContext.current

    val targetColorScheme = remember(materialThemeStyle, colorPreset, customAccentArgb, isDark, context) {
        when (materialThemeStyle) {
            MaterialThemeStyle.MATERIAL_YOU -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else {
                    buildCustomAccentColorScheme(customAccentArgb, isDark)
                }
            }
            MaterialThemeStyle.MATERIAL_3_CLASSIC -> {
                if (isDark) Material3ClassicDarkScheme else Material3ClassicLightScheme
            }
            MaterialThemeStyle.PAPER_SEPIA -> {
                if (isDark) PaperSepiaDarkScheme else PaperSepiaLightScheme
            }
            MaterialThemeStyle.CUSTOM_ACCENT -> {
                buildCustomAccentColorScheme(customAccentArgb, isDark)
            }
        }
    }

    val colorAnimMillis = if (motionConfig.reducedMotion) 1 else motionConfig.scaledMillis(220)
    val animatedColorScheme = animateStudyColorScheme(targetColorScheme, colorAnimMillis)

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
        LocalStudyCustomAccentArgb provides customAccentArgb,
        LocalStudyMotionConfig provides motionConfig,
    ) {
        MaterialTheme(
            colorScheme = animatedColorScheme,
            typography = activeTypography,
            shapes = StudyHubShapes,
            content = content,
        )
    }
}

@Composable
private fun animateStudyColorScheme(
    target: ColorScheme,
    durationMillis: Int,
): ColorScheme {
    val spec = tween<Color>(durationMillis = durationMillis)
    val primary = animateColorAsState(target.primary, spec, label = "theme_primary").value
    val onPrimary = animateColorAsState(target.onPrimary, spec, label = "theme_on_primary").value
    val primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "theme_primary_container").value
    val onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "theme_on_primary_container").value
    val secondary = animateColorAsState(target.secondary, spec, label = "theme_secondary").value
    val secondaryContainer = animateColorAsState(target.secondaryContainer, spec, label = "theme_secondary_container").value
    val tertiary = animateColorAsState(target.tertiary, spec, label = "theme_tertiary").value
    val tertiaryContainer = animateColorAsState(target.tertiaryContainer, spec, label = "theme_tertiary_container").value
    val background = animateColorAsState(target.background, spec, label = "theme_background").value
    val surface = animateColorAsState(target.surface, spec, label = "theme_surface").value
    val surfaceVariant = animateColorAsState(target.surfaceVariant, spec, label = "theme_surface_variant").value
    val surfaceContainerLow = animateColorAsState(target.surfaceContainerLow, spec, label = "theme_surface_low").value
    val surfaceContainer = animateColorAsState(target.surfaceContainer, spec, label = "theme_surface_container").value
    val surfaceContainerHigh = animateColorAsState(target.surfaceContainerHigh, spec, label = "theme_surface_high").value
    val surfaceContainerHighest = animateColorAsState(target.surfaceContainerHighest, spec, label = "theme_surface_highest").value
    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        secondaryContainer = secondaryContainer,
        tertiary = tertiary,
        tertiaryContainer = tertiaryContainer,
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
    )
}
