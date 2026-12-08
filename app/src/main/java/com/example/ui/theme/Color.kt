package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.domain.ThemeColorPreset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val DEFAULT_CUSTOM_ACCENT_ARGB: Long = 0xFF087F68L

@Immutable
data class PastelColorSwatch(
    val nameBn: String,
    val argb: Long,
)

val CURATED_PASTEL_ACCENT_SWATCHES = listOf(
    PastelColorSwatch("এমেরাল্ড", 0xFF087F68L),
    PastelColorSwatch("মিন্ট", 0xFF149A80L),
    PastelColorSwatch("ল্যাভেন্ডার", 0xFF7459E8L),
    PastelColorSwatch("সফট ব্লু", 0xFF2B7DE9L),
    PastelColorSwatch("টিল", 0xFF00798CL),
    PastelColorSwatch("ইন্ডিগো", 0xFF3F51B5L),
    PastelColorSwatch("রোজ", 0xFFC23B72L),
    PastelColorSwatch("অ্যাম্বার", 0xFFB85D14L),
)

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

private val LightBackground = Color(0xFFF3FAF8)
private val LightOnBackground = Color(0xFF0E1F1B)
private val LightSurface = Color(0xFFFFFFFF)
private val LightOnSurface = Color(0xFF0E1F1B)
private val LightSurfaceVariant = Color(0xFFE7F2EE)
private val LightOnSurfaceVariant = Color(0xFF475F58)
private val LightOutline = Color(0xFFC0D9D0)
private val LightOutlineVariant = Color(0xFFD9EAE4)
private val LightError = Color(0xFFBA1A1A)
private val LightErrorContainer = Color(0xFFFFDAD6)
private val LightOnErrorContainer = Color(0xFF410002)

private val DarkBackground = Color(0xFF0D1715)
private val DarkOnBackground = Color(0xFFE8F3EF)
private val DarkSurface = Color(0xFF142420)
private val DarkOnSurface = Color(0xFFE8F3EF)
private val DarkSurfaceVariant = Color(0xFF1D312B)
private val DarkOnSurfaceVariant = Color(0xFFA2BEB6)
private val DarkOutline = Color(0xFF2D4840)
private val DarkOutlineVariant = Color(0xFF223832)
private val DarkError = Color(0xFFFFB4AB)
private val DarkErrorContainer = Color(0xFF93000A)
private val DarkOnErrorContainer = Color(0xFFFFDAD6)

// Pure Kotlin Color & HSV Utilities (safe on JVM & Android)

fun parseHexToArgb(raw: String): Long? {
    val cleaned = raw.trim().removePrefix("#").uppercase()
    if (cleaned.length != 6 && cleaned.length != 8) return null
    val parsed = cleaned.toLongOrNull(16) ?: return null
    return if (cleaned.length == 6) {
        0xFF000000L or parsed
    } else {
        0xFF000000L or (parsed and 0x00FFFFFFL)
    }
}

fun formatArgbToHex(argb: Long): String {
    val rgb = (argb and 0x00FFFFFFL).toInt()
    return String.format("#%06X", rgb)
}

fun rgbToArgb(r: Int, g: Int, b: Int): Long {
    val cr = r.coerceIn(0, 255)
    val cg = g.coerceIn(0, 255)
    val cb = b.coerceIn(0, 255)
    return (0xFFL shl 24) or (cr.toLong() shl 16) or (cg.toLong() shl 8) or cb.toLong()
}

fun argbToRgb(argb: Long): Triple<Int, Int, Int> {
    val r = ((argb shr 16) and 0xFFL).toInt()
    val g = ((argb shr 8) and 0xFFL).toInt()
    val b = (argb and 0xFFL).toInt()
    return Triple(r, g, b)
}

fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (rf, gf, bf) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return rgbToArgb(
        ((rf + m) * 255f).roundToInt(),
        ((gf + m) * 255f).roundToInt(),
        ((bf + m) * 255f).roundToInt(),
    )
}

fun argbToHsv(argb: Long): FloatArray {
    val (ri, gi, bi) = argbToRgb(argb)
    val r = ri / 255f
    val g = gi / 255f
    val b = bi / 255f
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC

    val h = when {
        delta < 0.0001f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val s = if (maxC <= 0.0001f) 0f else delta / maxC
    val v = maxC
    return floatArrayOf(h, s, v)
}

fun colorFromArgb(argb: Long): Color = Color((argb or 0xFF000000L).toInt())

fun buildCustomAccentColorScheme(
    seedArgb: Long,
    darkTheme: Boolean,
): ColorScheme {
    val normalizedArgb = seedArgb or 0xFF000000L
    val hsv = argbToHsv(normalizedArgb)
    val hue = hsv[0]
    val sat = hsv[1].coerceAtLeast(0.18f)
    val value = hsv[2]

    // Harmonize secondary (shifted toward Lavender/Blue) and tertiary (shifted toward Mint/Teal)
    val secondaryHue = (hue + 42f) % 360f
    val tertiaryHue = (hue + 322f) % 360f

    return if (!darkTheme) {
        // Crisp Google Pixel Material You tonal roles in Light mode
        val lightPrimaryArgb = hsvToArgb(
            hue = hue,
            saturation = sat.coerceIn(0.30f, 0.90f),
            value = value.coerceIn(0.32f, 0.72f),
        )
        val primary = colorFromArgb(lightPrimaryArgb)
        val onPrimary = if (primary.luminance() > 0.42f) Color(0xFF0B1C18) else Color.White
        val primaryContainer = lerp(Color(0xFFF2FBF7), primary, 0.19f)
        val onPrimaryContainer = lerp(primary, Color(0xFF081410), 0.64f)

        val secondary = colorFromArgb(hsvToArgb(secondaryHue, (sat * 0.70f).coerceIn(0.20f, 0.70f), 0.56f))
        val onSecondary = if (secondary.luminance() > 0.42f) Color(0xFF0B1C18) else Color.White
        val secondaryContainer = lerp(Color(0xFFF4F6FA), secondary, 0.19f)
        val onSecondaryContainer = lerp(secondary, Color(0xFF0D1420), 0.62f)

        val tertiary = colorFromArgb(hsvToArgb(tertiaryHue, (sat * 0.72f).coerceIn(0.20f, 0.72f), 0.54f))
        val onTertiary = if (tertiary.luminance() > 0.42f) Color(0xFF0B1C18) else Color.White
        val tertiaryContainer = lerp(Color(0xFFF3F9FA), tertiary, 0.20f)
        val onTertiaryContainer = lerp(tertiary, Color(0xFF081B1F), 0.62f)

        // Subtle warm-tinted Pixel neutral paper canvas + expressive tonal surface steps
        val bg = lerp(Color(0xFFF7F9F7), primary, 0.025f)
        val surface = lerp(Color(0xFFFBFCFB), primary, 0.018f)
        val surfLowest = Color(0xFFFFFFFF)
        val surfLow = lerp(Color(0xFFF2F5F3), primary, 0.032f)
        val surfContainer = lerp(Color(0xFFECF1EE), primary, 0.048f)
        val surfHigh = lerp(Color(0xFFE5ECE9), primary, 0.065f)
        val surfHighest = lerp(Color(0xFFDDE6E2), primary, 0.082f)
        val surfVar = lerp(Color(0xFFE3EBE8), primary, 0.065f)
        val outline = lerp(Color(0xFF6F7975), primary, 0.16f)
        val outlineVariant = lerp(Color(0xFFC3CECA), primary, 0.10f)

        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = bg,
            onBackground = Color(0xFF171D1B),
            surface = surface,
            onSurface = Color(0xFF171D1B),
            surfaceVariant = surfVar,
            onSurfaceVariant = Color(0xFF414A46),
            surfaceContainerLowest = surfLowest,
            surfaceContainerLow = surfLow,
            surfaceContainer = surfContainer,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = LightError,
            onError = Color.White,
            errorContainer = LightErrorContainer,
            onErrorContainer = LightOnErrorContainer,
        )
    } else {
        // Luminous Material You primary + deep tonal Pixel dark layers
        val darkPrimaryArgb = hsvToArgb(
            hue = hue,
            saturation = sat.coerceIn(0.28f, 0.72f),
            value = value.coerceIn(0.76f, 0.94f),
        )
        val primary = colorFromArgb(darkPrimaryArgb)
        val onPrimary = if (primary.luminance() > 0.34f) Color(0xFF07231C) else Color.White
        val primaryContainer = lerp(Color(0xFF162722), primary, 0.32f)
        val onPrimaryContainer = lerp(Color.White, primary, 0.24f)

        val secondary = colorFromArgb(hsvToArgb(secondaryHue, (sat * 0.58f).coerceIn(0.22f, 0.62f), 0.86f))
        val onSecondary = if (secondary.luminance() > 0.34f) Color(0xFF0D1B2A) else Color.White
        val secondaryContainer = lerp(Color(0xFF1A2430), secondary, 0.28f)
        val onSecondaryContainer = lerp(Color.White, secondary, 0.24f)

        val tertiary = colorFromArgb(hsvToArgb(tertiaryHue, (sat * 0.60f).coerceIn(0.22f, 0.64f), 0.84f))
        val onTertiary = if (tertiary.luminance() > 0.34f) Color(0xFF082529) else Color.White
        val tertiaryContainer = lerp(Color(0xFF16282C), tertiary, 0.28f)
        val onTertiaryContainer = lerp(Color.White, tertiary, 0.24f)

        val bg = lerp(Color(0xFF101513), primary, 0.03f)
        val surface = lerp(Color(0xFF151C1A), primary, 0.04f)
        val surfLowest = Color(0xFF0B0F0E)
        val surfLow = lerp(Color(0xFF19211E), primary, 0.05f)
        val surfContainer = lerp(Color(0xFF1E2724), primary, 0.065f)
        val surfHigh = lerp(Color(0xFF26312E), primary, 0.08f)
        val surfHighest = lerp(Color(0xFF2F3C38), primary, 0.10f)
        val surfVar = lerp(Color(0xFF222B28), primary, 0.075f)
        val outline = lerp(Color(0xFF88948F), primary, 0.16f)
        val outlineVariant = lerp(Color(0xFF394540), primary, 0.10f)

        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = bg,
            onBackground = Color(0xFFE5ECE9),
            surface = surface,
            onSurface = Color(0xFFE5ECE9),
            surfaceVariant = surfVar,
            onSurfaceVariant = Color(0xFFB4C2BD),
            surfaceContainerLowest = surfLowest,
            surfaceContainerLow = surfLow,
            surfaceContainer = surfContainer,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = DarkError,
            onError = Color(0xFF690005),
            errorContainer = DarkErrorContainer,
            onErrorContainer = DarkOnErrorContainer,
        )
    }
}

val IndigoLightScheme = lightColorScheme(
    primary = Color(0xFF3953B5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDEE3FF),
    onPrimaryContainer = Color(0xFF081A5C),
    secondary = Color(0xFF7459E8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBE6FF),
    onSecondaryContainer = Color(0xFF20105C),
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
    secondary = Color(0xFFD0C4FF),
    onSecondary = Color(0xFF2B1870),
    secondaryContainer = Color(0xFF3E2990),
    onSecondaryContainer = Color(0xFFEBE6FF),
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
    secondary = Color(0xFF5D53B8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAE6FF),
    onSecondaryContainer = Color(0xFF1B1454),
    tertiary = Color(0xFF2674A8),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEEFF),
    onTertiaryContainer = Color(0xFF082B47),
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
    secondary = Color(0xFFC5BCFF),
    onSecondary = Color(0xFF261C63),
    secondaryContainer = Color(0xFF382E80),
    onSecondaryContainer = Color(0xFFEAE6FF),
    tertiary = Color(0xFF8BC8F5),
    onTertiary = Color(0xFF083252),
    tertiaryContainer = Color(0xFF154970),
    onTertiaryContainer = Color(0xFFDCEEFF),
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

fun argbForPreset(preset: ThemeColorPreset): Long = when (preset) {
    ThemeColorPreset.DYNAMIC, ThemeColorPreset.INDIGO -> 0xFF3953B5L
    ThemeColorPreset.EMERALD -> 0xFF087F68L
    ThemeColorPreset.PURPLE -> 0xFF6750A4L
    ThemeColorPreset.TEAL -> 0xFF00677DL
    ThemeColorPreset.AMBER -> 0xFF9C4D00L
    ThemeColorPreset.ROSE -> 0xFFB8336AL
}

fun presetColorScheme(preset: ThemeColorPreset, darkTheme: Boolean): ColorScheme = when (preset) {
    ThemeColorPreset.DYNAMIC, ThemeColorPreset.INDIGO -> if (darkTheme) IndigoDarkScheme else IndigoLightScheme
    ThemeColorPreset.EMERALD -> if (darkTheme) EmeraldDarkScheme else EmeraldLightScheme
    ThemeColorPreset.PURPLE -> if (darkTheme) PurpleDarkScheme else PurpleLightScheme
    ThemeColorPreset.TEAL -> if (darkTheme) TealDarkScheme else TealLightScheme
    ThemeColorPreset.AMBER -> if (darkTheme) AmberDarkScheme else AmberLightScheme
    ThemeColorPreset.ROSE -> if (darkTheme) RoseDarkScheme else RoseLightScheme
}
