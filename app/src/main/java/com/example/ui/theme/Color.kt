package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.ThemeColorPreset

@Immutable
data class StudySemanticColors(
    val verifiedFg: Color,
    val verifiedBg: Color,
    val unverifiedFg: Color,
    val unverifiedBg: Color,
    val aiFg: Color,
    val aiBg: Color,
)

val LightSemanticColors = StudySemanticColors(
    verifiedFg = Color(0xFF087F68),
    verifiedBg = Color(0xFFDDF3EC),
    unverifiedFg = Color(0xFFB45309),
    unverifiedBg = Color(0xFFFEF3C7),
    aiFg = Color(0xFF0F6B5B),
    aiBg = Color(0xFFE6F6F1),
)

val DarkSemanticColors = StudySemanticColors(
    verifiedFg = Color(0xFF6EE7B7),
    verifiedBg = Color(0xFF134E3F),
    unverifiedFg = Color(0xFFFCD34D),
    unverifiedBg = Color(0xFF5D3A08),
    aiFg = Color(0xFF8CE6D0),
    aiBg = Color(0xFF153B33),
)

val LocalStudySemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightBackground = Color(0xFFF4F8F6)
private val LightOnBackground = Color(0xFF0F201B)
private val LightSurface = Color(0xFFFFFFFF)
private val LightOnSurface = Color(0xFF0F201B)
private val LightSurfaceVariant = Color(0xFFE9F2EE)
private val LightOnSurfaceVariant = Color(0xFF4A625B)
private val LightOutline = Color(0xFFC5DCD4)
private val LightOutlineVariant = Color(0xFFDCEBE5)
private val LightError = Color(0xFFBA1A1A)
private val LightErrorContainer = Color(0xFFFFDAD6)
private val LightOnErrorContainer = Color(0xFF410002)

private val DarkBackground = Color(0xFF101B18)
private val DarkOnBackground = Color(0xFFE7F2EE)
private val DarkSurface = Color(0xFF162521)
private val DarkOnSurface = Color(0xFFE7F2EE)
private val DarkSurfaceVariant = Color(0xFF1E322C)
private val DarkOnSurfaceVariant = Color(0xFFA2BDB5)
private val DarkOutline = Color(0xFF2D4740)
private val DarkOutlineVariant = Color(0xFF233933)
private val DarkError = Color(0xFFFFB4AB)
private val DarkErrorContainer = Color(0xFF93000A)
private val DarkOnErrorContainer = Color(0xFFFFDAD6)

val IndigoLightScheme = lightColorScheme(
    primary = Color(0xFF3953B5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDEE3FF),
    onPrimaryContainer = Color(0xFF081A5C),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF087F68),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDF3EC),
    onTertiaryContainer = Color(0xFF042D24),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

val IndigoDarkScheme = darkColorScheme(
    primary = Color(0xFFB7C4FF),
    onPrimary = Color(0xFF132A7D),
    primaryContainer = Color(0xFF233B96),
    onPrimaryContainer = Color(0xFFDEE3FF),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF452400),
    secondaryContainer = Color(0xFF5D3A08),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF04382C),
    tertiaryContainer = Color(0xFF0D4E40),
    onTertiaryContainer = Color(0xFFDDF3EC),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

val EmeraldLightScheme = lightColorScheme(
    primary = Color(0xFF087F68),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF3EC),
    onPrimaryContainer = Color(0xFF042E25),
    secondary = Color(0xFF2C6B5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF3EC),
    onSecondaryContainer = Color(0xFF0A332A),
    tertiary = Color(0xFF1E6B7B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8EFF5),
    onTertiaryContainer = Color(0xFF082A33),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

val EmeraldDarkScheme = darkColorScheme(
    primary = Color(0xFF5AD9BC),
    onPrimary = Color(0xFF03382C),
    primaryContainer = Color(0xFF0E4F41),
    onPrimaryContainer = Color(0xFFDDF3EC),
    secondary = Color(0xFF93D9C7),
    onSecondary = Color(0xFF0B372D),
    secondaryContainer = Color(0xFF194B40),
    onSecondaryContainer = Color(0xFFDDF3EC),
    tertiary = Color(0xFF83D0E2),
    onTertiary = Color(0xFF083540),
    tertiaryContainer = Color(0xFF154B58),
    onTertiaryContainer = Color(0xFFD8EFF5),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = Color(0xFF690005),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

val PurpleLightScheme = IndigoLightScheme.copy(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    tertiary = Color(0xFF00677D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB6EBFA),
    onTertiaryContainer = Color(0xFF001F27),
)

val PurpleDarkScheme = IndigoDarkScheme.copy(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    tertiary = Color(0xFF7AD2E8),
    onTertiary = Color(0xFF003642),
    tertiaryContainer = Color(0xFF004E5F),
    onTertiaryContainer = Color(0xFFB6EBFA),
)

val TealLightScheme = IndigoLightScheme.copy(
    primary = Color(0xFF00677D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB6EBFA),
    onPrimaryContainer = Color(0xFF001F27),
    tertiary = Color(0xFF3953B5),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDEE3FF),
    onTertiaryContainer = Color(0xFF081A5C),
)

val TealDarkScheme = IndigoDarkScheme.copy(
    primary = Color(0xFF7AD2E8),
    onPrimary = Color(0xFF003642),
    primaryContainer = Color(0xFF004E5F),
    onPrimaryContainer = Color(0xFFB6EBFA),
    tertiary = Color(0xFFB7C4FF),
    onTertiary = Color(0xFF132A7D),
    tertiaryContainer = Color(0xFF233B96),
    onTertiaryContainer = Color(0xFFDEE3FF),
)

val AmberLightScheme = IndigoLightScheme.copy(
    primary = Color(0xFF9C4D00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC2),
    onPrimaryContainer = Color(0xFF331500),
    secondary = Color(0xFF00677D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB6EBFA),
    onSecondaryContainer = Color(0xFF001F27),
    tertiary = Color(0xFF355C7D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD8E8F8),
    onTertiaryContainer = Color(0xFF0B253A),
)

val AmberDarkScheme = IndigoDarkScheme.copy(
    primary = Color(0xFFFFB780),
    onPrimary = Color(0xFF542600),
    primaryContainer = Color(0xFF773900),
    onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFF7AD2E8),
    onSecondary = Color(0xFF003642),
    secondaryContainer = Color(0xFF004E5F),
    onSecondaryContainer = Color(0xFFB6EBFA),
    tertiary = Color(0xFFA6CBE8),
    onTertiary = Color(0xFF0D2E48),
    tertiaryContainer = Color(0xFF234663),
    onTertiaryContainer = Color(0xFFD8E8F8),
)

val RoseLightScheme = IndigoLightScheme.copy(
    primary = Color(0xFFB8336A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E5),
    onPrimaryContainer = Color(0xFF3E001E),
    secondary = Color(0xFF6B5360),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3DDE7),
    onSecondaryContainer = Color(0xFF24121C),
    tertiary = Color(0xFF8C5327),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDCC4),
    onTertiaryContainer = Color(0xFF321300),
)

val RoseDarkScheme = IndigoDarkScheme.copy(
    primary = Color(0xFFF6A7C6),
    onPrimary = Color(0xFF610C35),
    primaryContainer = Color(0xFF82224E),
    onPrimaryContainer = Color(0xFFFFD9E5),
    secondary = Color(0xFFD7BDC8),
    onSecondary = Color(0xFF3B2732),
    secondaryContainer = Color(0xFF523D48),
    onSecondaryContainer = Color(0xFFF3DDE7),
    tertiary = Color(0xFFE9B993),
    onTertiary = Color(0xFF4B2608),
    tertiaryContainer = Color(0xFF683B18),
    onTertiaryContainer = Color(0xFFFFDCC4),
)

val PaperSepiaLightScheme = lightColorScheme(
    primary = Color(0xFF8C5327),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF2DFC7),
    onPrimaryContainer = Color(0xFF321804),
    secondary = Color(0xFF6E5B4B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBE0D1),
    onSecondaryContainer = Color(0xFF281D13),
    tertiary = Color(0xFF3D6B58),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD2EBE0),
    onTertiaryContainer = Color(0xFF0A271B),
    background = Color(0xFFFAF4E8),
    onBackground = Color(0xFF2B2118),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFEFE5D3),
    onSurfaceVariant = Color(0xFF665848),
    outline = Color(0xFFD3C5AF),
    outlineVariant = Color(0xFFE4D8C4),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

val PaperSepiaDarkScheme = darkColorScheme(
    primary = Color(0xFFE3B587),
    onPrimary = Color(0xFF472508),
    primaryContainer = Color(0xFF643915),
    onPrimaryContainer = Color(0xFFF7E2CB),
    secondary = Color(0xFFD2C1AE),
    onSecondary = Color(0xFF372C20),
    secondaryContainer = Color(0xFF4E4032),
    onSecondaryContainer = Color(0xFFEFE0CE),
    tertiary = Color(0xFF8FC4B0),
    onTertiary = Color(0xFF0E3727),
    tertiaryContainer = Color(0xFF224F3D),
    onTertiaryContainer = Color(0xFFD2EBE0),
    background = Color(0xFF17130F),
    onBackground = Color(0xFFEFE5D6),
    surface = Color(0xFF211B16),
    onSurface = Color(0xFFEFE5D6),
    surfaceVariant = Color(0xFF2E261F),
    onSurfaceVariant = Color(0xFFC2B39F),
    outline = Color(0xFF4A3F34),
    outlineVariant = Color(0xFF3A3128),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val Material3ClassicLightScheme = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFEF7FF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

val Material3ClassicDarkScheme = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE6E0E9),
    surface = Color(0xFF1D1B20),
    onSurface = Color(0xFFE6E0E9),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)

fun swatchColorForPreset(preset: ThemeColorPreset): Color = when (preset) {
    ThemeColorPreset.DYNAMIC, ThemeColorPreset.INDIGO -> Color(0xFF3953B5)
    ThemeColorPreset.EMERALD -> Color(0xFF087F68)
    ThemeColorPreset.PURPLE -> Color(0xFF6750A4)
    ThemeColorPreset.TEAL -> Color(0xFF00677D)
    ThemeColorPreset.AMBER -> Color(0xFF9C4D00)
    ThemeColorPreset.ROSE -> Color(0xFFB8336A)
}

fun presetColorScheme(preset: ThemeColorPreset, darkTheme: Boolean): ColorScheme = when (preset) {
    ThemeColorPreset.DYNAMIC, ThemeColorPreset.INDIGO -> if (darkTheme) IndigoDarkScheme else IndigoLightScheme
    ThemeColorPreset.EMERALD -> if (darkTheme) EmeraldDarkScheme else EmeraldLightScheme
    ThemeColorPreset.PURPLE -> if (darkTheme) PurpleDarkScheme else PurpleLightScheme
    ThemeColorPreset.TEAL -> if (darkTheme) TealDarkScheme else TealLightScheme
    ThemeColorPreset.AMBER -> if (darkTheme) AmberDarkScheme else AmberLightScheme
    ThemeColorPreset.ROSE -> if (darkTheme) RoseDarkScheme else RoseLightScheme
}
