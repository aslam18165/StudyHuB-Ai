package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.local.ThemeColorPreset

// Emerald Palette
val EmeraldPrimary = Color(0xFF0F6B5B)
val OnEmeraldPrimary = Color(0xFFFFFFFF)
val EmeraldContainer = Color(0xFFC8EFE5)
val OnEmeraldContainer = Color(0xFF052E26)
val EmeraldPrimaryDark = Color(0xFF7CD9C4)
val OnEmeraldPrimaryDark = Color(0xFF00382E)
val EmeraldContainerDark = Color(0xFF0C4A3F)
val OnEmeraldContainerDark = Color(0xFFA9F4E2)

// Indigo Palette (Material 3 Academic Blue)
val IndigoPrimary = Color(0xFF3953B5)
val OnIndigoPrimary = Color(0xFFFFFFFF)
val IndigoContainer = Color(0xFFDEE3FF)
val OnIndigoContainer = Color(0xFF081A5C)
val IndigoPrimaryDark = Color(0xFFB7C4FF)
val OnIndigoPrimaryDark = Color(0xFF132A7D)
val IndigoContainerDark = Color(0xFF233B96)
val OnIndigoContainerDark = Color(0xFFDEE3FF)

// Royal Purple Palette (Material 3 Purple)
val PurplePrimary = Color(0xFF6750A4)
val OnPurplePrimary = Color(0xFFFFFFFF)
val PurpleContainer = Color(0xFFEADDFF)
val OnPurpleContainer = Color(0xFF21005D)
val PurplePrimaryDark = Color(0xFFD0BCFF)
val OnPurplePrimaryDark = Color(0xFF381E72)
val PurpleContainerDark = Color(0xFF4F378B)
val OnPurpleContainerDark = Color(0xFFEADDFF)

// Ocean Teal Palette
val TealPrimary = Color(0xFF00677D)
val OnTealPrimary = Color(0xFFFFFFFF)
val TealContainer = Color(0xFFB6EBFA)
val OnTealContainer = Color(0xFF001F27)
val TealPrimaryDark = Color(0xFF7AD2E8)
val OnTealPrimaryDark = Color(0xFF003642)
val TealContainerDark = Color(0xFF004E5F)
val OnTealContainerDark = Color(0xFFB6EBFA)

// Warm Amber Palette
val AmberPrimary = Color(0xFF9C4D00)
val OnAmberPrimary = Color(0xFFFFFFFF)
val AmberPrimaryContainer = Color(0xFFFFDCC2)
val OnAmberPrimaryContainer = Color(0xFF331500)
val AmberPrimaryDark = Color(0xFFFFB780)
val OnAmberPrimaryDark = Color(0xFF542600)
val AmberPrimaryContainerDark = Color(0xFF773900)
val OnAmberPrimaryContainerDark = Color(0xFFFFDCC2)

// Shared Secondary / Tertiary & Surfaces (Material 3 clean tonal tokens)
val AmberSecondary = Color(0xFFB45309)
val OnAmberSecondary = Color(0xFFFFFFFF)
val AmberContainer = Color(0xFFFEF3C7)
val OnAmberContainer = Color(0xFF451A03)

val SlateTertiary = Color(0xFF355C7D)
val OnSlateTertiary = Color(0xFFFFFFFF)
val SlateContainer = Color(0xFFD8E8F8)
val OnSlateTertiaryContainer = Color(0xFF0B253A)

val AmberSecondaryDark = Color(0xFFFBBF24)
val OnAmberSecondaryDark = Color(0xFF452400)
val AmberContainerDark = Color(0xFF5D3A08)
val OnAmberContainerDark = Color(0xFFFDE68A)

val SlateTertiaryDark = Color(0xFFA6CBE8)
val OnSlateTertiaryDark = Color(0xFF0D2E48)
val SlateContainerDark = Color(0xFF234663)
val OnSlateTertiaryContainerDark = Color(0xFFD8E8F8)

val PaperBackground = Color(0xFFF7F8FA)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSurfaceVariant = Color(0xFFECEEF3)
val CharcoalInk = Color(0xFF181B20)
val MutedInk = Color(0xFF5A606A)
val SoftOutline = Color(0xFFD6DAE2)

val ForestBackgroundDark = Color(0xFF101317)
val ForestSurfaceDark = Color(0xFF181C22)
val ForestSurfaceVariantDark = Color(0xFF232932)
val IvoryInkDark = Color(0xFFE8ECF2)
val MutedInkDark = Color(0xFFA8B0BC)
val SoftOutlineDark = Color(0xFF343B46)

// Semantic Verification Badges
val VerifiedGreenLight = Color(0xFF15803D)
val VerifiedGreenBgLight = Color(0xFFDCFCE7)
val VerifiedGreenDark = Color(0xFF86EFAC)
val VerifiedGreenBgDark = Color(0xFF14532D)

val UnverifiedAmberLight = Color(0xFFB45309)
val UnverifiedAmberBgLight = Color(0xFFFEF3C7)
val UnverifiedAmberDark = Color(0xFFFCD34D)
val UnverifiedAmberBgDark = Color(0xFF78350F)

val AiDraftBlueLight = Color(0xFF1D4ED8)
val AiDraftBlueBgLight = Color(0xFFDBEAFE)
val AiDraftBlueDark = Color(0xFF93C5FD)
val AiDraftBlueBgDark = Color(0xFF1E3A8A)

fun swatchColorForPreset(preset: ThemeColorPreset): Color = when (preset) {
    ThemeColorPreset.DYNAMIC -> IndigoPrimary
    ThemeColorPreset.INDIGO -> IndigoPrimary
    ThemeColorPreset.EMERALD -> EmeraldPrimary
    ThemeColorPreset.PURPLE -> PurplePrimary
    ThemeColorPreset.TEAL -> TealPrimary
    ThemeColorPreset.AMBER -> AmberPrimary
}

fun buildLightColorScheme(preset: ThemeColorPreset): ColorScheme {
    return when (preset) {
        ThemeColorPreset.EMERALD -> lightColorScheme(
            primary = EmeraldPrimary,
            onPrimary = OnEmeraldPrimary,
            primaryContainer = EmeraldContainer,
            onPrimaryContainer = OnEmeraldContainer,
            secondary = AmberSecondary,
            onSecondary = OnAmberSecondary,
            secondaryContainer = AmberContainer,
            onSecondaryContainer = OnAmberContainer,
            tertiary = SlateTertiary,
            onTertiary = OnSlateTertiary,
            tertiaryContainer = SlateContainer,
            onTertiaryContainer = OnSlateTertiaryContainer,
            background = PaperBackground,
            onBackground = CharcoalInk,
            surface = PaperSurface,
            onSurface = CharcoalInk,
            surfaceVariant = PaperSurfaceVariant,
            onSurfaceVariant = MutedInk,
            outline = SoftOutline
        )
        ThemeColorPreset.PURPLE -> lightColorScheme(
            primary = PurplePrimary,
            onPrimary = OnPurplePrimary,
            primaryContainer = PurpleContainer,
            onPrimaryContainer = OnPurpleContainer,
            secondary = AmberSecondary,
            onSecondary = OnAmberSecondary,
            secondaryContainer = AmberContainer,
            onSecondaryContainer = OnAmberContainer,
            tertiary = TealPrimary,
            onTertiary = OnTealPrimary,
            tertiaryContainer = TealContainer,
            onTertiaryContainer = OnTealContainer,
            background = PaperBackground,
            onBackground = CharcoalInk,
            surface = PaperSurface,
            onSurface = CharcoalInk,
            surfaceVariant = PaperSurfaceVariant,
            onSurfaceVariant = MutedInk,
            outline = SoftOutline
        )
        ThemeColorPreset.TEAL -> lightColorScheme(
            primary = TealPrimary,
            onPrimary = OnTealPrimary,
            primaryContainer = TealContainer,
            onPrimaryContainer = OnTealContainer,
            secondary = AmberSecondary,
            onSecondary = OnAmberSecondary,
            secondaryContainer = AmberContainer,
            onSecondaryContainer = OnAmberContainer,
            tertiary = IndigoPrimary,
            onTertiary = OnIndigoPrimary,
            tertiaryContainer = IndigoContainer,
            onTertiaryContainer = OnIndigoContainer,
            background = PaperBackground,
            onBackground = CharcoalInk,
            surface = PaperSurface,
            onSurface = CharcoalInk,
            surfaceVariant = PaperSurfaceVariant,
            onSurfaceVariant = MutedInk,
            outline = SoftOutline
        )
        ThemeColorPreset.AMBER -> lightColorScheme(
            primary = AmberPrimary,
            onPrimary = OnAmberPrimary,
            primaryContainer = AmberPrimaryContainer,
            onPrimaryContainer = OnAmberPrimaryContainer,
            secondary = TealPrimary,
            onSecondary = OnTealPrimary,
            secondaryContainer = TealContainer,
            onSecondaryContainer = OnTealContainer,
            tertiary = SlateTertiary,
            onTertiary = OnSlateTertiary,
            tertiaryContainer = SlateContainer,
            onTertiaryContainer = OnSlateTertiaryContainer,
            background = PaperBackground,
            onBackground = CharcoalInk,
            surface = PaperSurface,
            onSurface = CharcoalInk,
            surfaceVariant = PaperSurfaceVariant,
            onSurfaceVariant = MutedInk,
            outline = SoftOutline
        )
        ThemeColorPreset.DYNAMIC, ThemeColorPreset.INDIGO -> lightColorScheme(
            primary = IndigoPrimary,
            onPrimary = OnIndigoPrimary,
            primaryContainer = IndigoContainer,
            onPrimaryContainer = OnIndigoContainer,
            secondary = AmberSecondary,
            onSecondary = OnAmberSecondary,
            secondaryContainer = AmberContainer,
            onSecondaryContainer = OnAmberContainer,
            tertiary = EmeraldPrimary,
            onTertiary = OnEmeraldPrimary,
            tertiaryContainer = EmeraldContainer,
            onTertiaryContainer = OnEmeraldContainer,
            background = PaperBackground,
            onBackground = CharcoalInk,
            surface = PaperSurface,
            onSurface = CharcoalInk,
            surfaceVariant = PaperSurfaceVariant,
            onSurfaceVariant = MutedInk,
            outline = SoftOutline
        )
    }
}

fun buildDarkColorScheme(preset: ThemeColorPreset): ColorScheme {
    return when (preset) {
        ThemeColorPreset.EMERALD -> darkColorScheme(
            primary = EmeraldPrimaryDark,
            onPrimary = OnEmeraldPrimaryDark,
            primaryContainer = EmeraldContainerDark,
            onPrimaryContainer = OnEmeraldContainerDark,
            secondary = AmberSecondaryDark,
            onSecondary = OnAmberSecondaryDark,
            secondaryContainer = AmberContainerDark,
            onSecondaryContainer = OnAmberContainerDark,
            tertiary = SlateTertiaryDark,
            onTertiary = OnSlateTertiaryDark,
            tertiaryContainer = SlateContainerDark,
            onTertiaryContainer = OnSlateTertiaryContainerDark,
            background = ForestBackgroundDark,
            onBackground = IvoryInkDark,
            surface = ForestSurfaceDark,
            onSurface = IvoryInkDark,
            surfaceVariant = ForestSurfaceVariantDark,
            onSurfaceVariant = MutedInkDark,
            outline = SoftOutlineDark
        )
        ThemeColorPreset.PURPLE -> darkColorScheme(
            primary = PurplePrimaryDark,
            onPrimary = OnPurplePrimaryDark,
            primaryContainer = PurpleContainerDark,
            onPrimaryContainer = OnPurpleContainerDark,
            secondary = AmberSecondaryDark,
            onSecondary = OnAmberSecondaryDark,
            secondaryContainer = AmberContainerDark,
            onSecondaryContainer = OnAmberContainerDark,
            tertiary = TealPrimaryDark,
            onTertiary = OnTealPrimaryDark,
            tertiaryContainer = TealContainerDark,
            onTertiaryContainer = OnTealContainerDark,
            background = ForestBackgroundDark,
            onBackground = IvoryInkDark,
            surface = ForestSurfaceDark,
            onSurface = IvoryInkDark,
            surfaceVariant = ForestSurfaceVariantDark,
            onSurfaceVariant = MutedInkDark,
            outline = SoftOutlineDark
        )
        ThemeColorPreset.TEAL -> darkColorScheme(
            primary = TealPrimaryDark,
            onPrimary = OnTealPrimaryDark,
            primaryContainer = TealContainerDark,
            onPrimaryContainer = OnTealContainerDark,
            secondary = AmberSecondaryDark,
            onSecondary = OnAmberSecondaryDark,
            secondaryContainer = AmberContainerDark,
            onSecondaryContainer = OnAmberContainerDark,
            tertiary = IndigoPrimaryDark,
            onTertiary = OnIndigoPrimaryDark,
            tertiaryContainer = IndigoContainerDark,
            onTertiaryContainer = OnIndigoContainerDark,
            background = ForestBackgroundDark,
            onBackground = IvoryInkDark,
            surface = ForestSurfaceDark,
            onSurface = IvoryInkDark,
            surfaceVariant = ForestSurfaceVariantDark,
            onSurfaceVariant = MutedInkDark,
            outline = SoftOutlineDark
        )
        ThemeColorPreset.AMBER -> darkColorScheme(
            primary = AmberPrimaryDark,
            onPrimary = OnAmberPrimaryDark,
            primaryContainer = AmberPrimaryContainerDark,
            onPrimaryContainer = OnAmberPrimaryContainerDark,
            secondary = TealPrimaryDark,
            onSecondary = OnTealPrimaryDark,
            secondaryContainer = TealContainerDark,
            onSecondaryContainer = OnTealContainerDark,
            tertiary = SlateTertiaryDark,
            onTertiary = OnSlateTertiaryDark,
            tertiaryContainer = SlateContainerDark,
            onTertiaryContainer = OnSlateTertiaryContainerDark,
            background = ForestBackgroundDark,
            onBackground = IvoryInkDark,
            surface = ForestSurfaceDark,
            onSurface = IvoryInkDark,
            surfaceVariant = ForestSurfaceVariantDark,
            onSurfaceVariant = MutedInkDark,
            outline = SoftOutlineDark
        )
        ThemeColorPreset.DYNAMIC, ThemeColorPreset.INDIGO -> darkColorScheme(
            primary = IndigoPrimaryDark,
            onPrimary = OnIndigoPrimaryDark,
            primaryContainer = IndigoContainerDark,
            onPrimaryContainer = OnIndigoContainerDark,
            secondary = AmberSecondaryDark,
            onSecondary = OnAmberSecondaryDark,
            secondaryContainer = AmberContainerDark,
            onSecondaryContainer = OnAmberContainerDark,
            tertiary = EmeraldPrimaryDark,
            onTertiary = OnEmeraldPrimaryDark,
            tertiaryContainer = EmeraldContainerDark,
            onTertiaryContainer = OnEmeraldContainerDark,
            background = ForestBackgroundDark,
            onBackground = IvoryInkDark,
            surface = ForestSurfaceDark,
            onSurface = IvoryInkDark,
            surfaceVariant = ForestSurfaceVariantDark,
            onSurfaceVariant = MutedInkDark,
            outline = SoftOutlineDark
        )
    }
}
