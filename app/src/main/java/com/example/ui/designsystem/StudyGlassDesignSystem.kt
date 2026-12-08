package com.example.ui.designsystem

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.UiEffectSettings
import com.example.domain.UiLightingPalette
import com.example.ui.theme.LocalStudyUiEffects

@Immutable
data class ResolvedLightingColors(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
)

@Composable
fun resolveLightingColors(palette: UiLightingPalette): ResolvedLightingColors {
    val scheme = MaterialTheme.colorScheme
    return remember(palette, scheme.primary, scheme.secondary, scheme.tertiary) {
        when (palette) {
            UiLightingPalette.AUTO_THEME -> ResolvedLightingColors(
                primary = scheme.primary,
                secondary = scheme.tertiary,
                tertiary = scheme.secondary,
            )
            UiLightingPalette.AURORA -> ResolvedLightingColors(
                primary = Color(0xFF00D2FF),
                secondary = Color(0xFF2CEAA3),
                tertiary = Color(0xFF6366F1),
            )
            UiLightingPalette.CYBER_NEON -> ResolvedLightingColors(
                primary = Color(0xFFFF2E93),
                secondary = Color(0xFF00F0FF),
                tertiary = Color(0xFFA855F7),
            )
            UiLightingPalette.SUNSET_GOLD -> ResolvedLightingColors(
                primary = Color(0xFFFF7A18),
                secondary = Color(0xFFFBBF24),
                tertiary = Color(0xFFEC4899),
            )
            UiLightingPalette.COSMIC_VIOLET -> ResolvedLightingColors(
                primary = Color(0xFF8B5CF6),
                secondary = Color(0xFF38BDF8),
                tertiary = Color(0xFFF472B6),
            )
        }
    }
}

/**
 * Ultra-lightweight Google Pixel / Expressive Material You background shell.
 * When transparency is 0% (default), uses pure flat tonal canvas with zero overdraw.
 * When transparency > 0%, renders a lightweight single-pass tonal gradient so transparent cards stay crisp.
 */
@Composable
fun StudyAmbientEffectShell(
    effects: UiEffectSettings = LocalStudyUiEffects.current,
    showScreenEdgeGlow: Boolean = false,
    edgeCornerRadius: Dp = 0.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val transparency = effects.cardTransparency.coerceIn(0f, 1f)
    val baseBg = MaterialTheme.colorScheme.background
    val primaryWash = MaterialTheme.colorScheme.primaryContainer
    val tertiaryWash = MaterialTheme.colorScheme.tertiaryContainer

    CompositionLocalProvider(LocalStudyUiEffects provides effects) {
        Box(modifier = modifier.background(baseBg)) {
            if (transparency > 0.02f || effects.gradientLightingEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val washAlpha = if (transparency > 0.02f) {
                                (0.28f + 0.34f * transparency).coerceIn(0.28f, 0.62f)
                            } else {
                                0.20f
                            }
                            val washBrush = Brush.verticalGradient(
                                colors = listOf(
                                    primaryWash.copy(alpha = washAlpha),
                                    baseBg,
                                    tertiaryWash.copy(alpha = washAlpha * 0.72f),
                                ),
                            )
                            onDrawBehind {
                                drawRect(brush = washBrush)
                            }
                        },
                )
            }
            content()
        }
    }
}

@Composable
fun studyDefaultCardBaseColor(): Color {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    return if (isDark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest
}

@Composable
fun studyCardContainerColor(
    baseColor: Color = studyDefaultCardBaseColor(),
    effects: UiEffectSettings = LocalStudyUiEffects.current,
): Color {
    val transparency = effects.cardTransparency.coerceIn(0f, 1f)
    if (transparency <= 0.005f) return baseColor
    val alpha = (1f - transparency).coerceIn(0f, 1f)
    return baseColor.copy(alpha = alpha)
}

@Composable
fun studyElevatedGlassColor(
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    effects: UiEffectSettings = LocalStudyUiEffects.current,
): Color {
    val transparency = effects.cardTransparency.coerceIn(0f, 1f)
    if (transparency <= 0.005f) return baseColor
    val effectiveTransparency = (transparency * 0.72f).coerceIn(0f, 0.76f)
    return baseColor.copy(alpha = (1f - effectiveTransparency).coerceIn(0.24f, 1f))
}

@Composable
fun studyCardColors(
    baseColor: Color = studyDefaultCardBaseColor(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    effects: UiEffectSettings = LocalStudyUiEffects.current,
): CardColors = CardDefaults.cardColors(
    containerColor = studyCardContainerColor(baseColor, effects),
    contentColor = contentColor,
)

@Composable
fun studyCardBorder(
    effects: UiEffectSettings = LocalStudyUiEffects.current,
    fallbackColor: Color = MaterialTheme.colorScheme.outlineVariant,
): BorderStroke {
    val transparency = effects.cardTransparency.coerceIn(0f, 1f)
    return remember(transparency, fallbackColor) {
        val alpha = if (transparency > 0.04f) {
            (0.45f + transparency * 0.35f).coerceIn(0.45f, 0.80f)
        } else {
            0.42f
        }
        BorderStroke(
            width = if (transparency > 0.65f) 1.dp else 0.75.dp,
            color = fallbackColor.copy(alpha = alpha),
        )
    }
}

/**
 * Selective RenderEffect blur strictly for non-scrolling splash/modal overlays.
 * Never wrap Scaffold or any scrolling LazyColumn / LazyRow in this modifier.
 */
@Composable
fun Modifier.selectiveFrostBackdrop(
    enabled: Boolean = true,
    radiusDp: Dp = 10.dp,
): Modifier {
    val effects = LocalStudyUiEffects.current
    if (!enabled || effects.cardTransparency < 0.04f) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val scaled = radiusDp * (0.35f + 0.40f * effects.cardTransparency.coerceIn(0f, 1f))
        this.blur(scaled)
    } else {
        this
    }
}

/**
 * Expressive Material You replaces heavy multi-layer neumorphic glows with flat tonal surfaces.
 * Kept as a zero-cost pass-through modifier for API stability across screens.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Modifier.studyCardGlow(
    cornerRadius: Dp = 20.dp,
    elevatedDepth: Boolean = false,
    enabled: Boolean = true,
): Modifier = this

@Composable
fun StudyGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevatedDepth: Boolean = false,
    baseColor: Color = studyDefaultCardBaseColor(),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBase = if (elevatedDepth && baseColor == studyDefaultCardBaseColor()) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        baseColor
    }
    Surface(
        shape = shape,
        color = studyCardContainerColor(resolvedBase),
        contentColor = contentColor,
        border = studyCardBorder(),
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.studyInteractiveSurface(
                    shape = shape,
                    enabled = enabled,
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        ),
    ) {
        Column(content = content)
    }
}

@Composable
fun StudyHeroBentoPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    accentWash: Color = MaterialTheme.colorScheme.primaryContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val containerBase = studyCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
    Surface(
        shape = shape,
        color = containerBase,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = studyCardBorder(fallbackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentWash.copy(alpha = 0.36f),
                            Color.Transparent,
                        ),
                    ),
                ),
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun StudyMetricBentoTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerTint: Color = MaterialTheme.colorScheme.primaryContainer,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(containerTint),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StudyGroupedGlassContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = studyCardContainerColor(studyDefaultCardBaseColor()),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = studyCardBorder(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun StudyGroupedHairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        modifier = modifier.padding(horizontal = 16.dp),
    )
}

@Composable
fun StudyGroupedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .studyInteractiveSurface(shape = RoundedCornerShape(16.dp), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun StudyCircularGlassButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
            .size(48.dp)
            .minimumInteractiveComponentSize()
            .studyInteractiveSurface(
                shape = CircleShape,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Responsive Google Pixel Expressive Top Bar with strict weight(1f) title column
 * so titles never collide or clip behind trailing badges/actions.
 */
@Composable
fun StudyModernTopBar(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 8.dp, bottom = 4.dp),
    ) {
        if (leading != null) {
            leading()
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = trailing,
            )
        }
    }
}

@Composable
fun <T> StudySegmentedPillBar(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagProvider: ((T) -> String)? = null,
) {
    Surface(
        shape = CircleShape,
        color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(4.dp),
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                val itemTag = testTagProvider?.invoke(item)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .then(if (itemTag != null) Modifier.testTag(itemTag) else Modifier)
                        .studyInteractiveSurface(
                            shape = CircleShape,
                            onClick = { onSelect(item) },
                        )
                        .background(bg, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = labelProvider(item),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SelectableChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            studyCardContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        },
        border = BorderStroke(
            width = if (selected) 1.25.dp else 0.75.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .studyInteractiveSurface(shape = CircleShape, onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
