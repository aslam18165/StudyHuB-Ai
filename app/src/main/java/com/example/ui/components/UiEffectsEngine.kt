package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.UiEffectSettings
import com.example.domain.UiLightingPalette
import com.example.ui.theme.LocalStudyUiEffects
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class ResolvedLightingColors(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
)

private val DefaultPhaseState = mutableFloatStateOf(0f)
val LocalUiAnimationPhaseState = staticCompositionLocalOf<State<Float>> { DefaultPhaseState }

@Composable
fun resolveLightingColors(palette: UiLightingPalette): ResolvedLightingColors {
    val scheme = MaterialTheme.colorScheme
    return when (palette) {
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

fun lightingPaletteSwatches(palette: UiLightingPalette, fallbackPrimary: Color, fallbackSecondary: Color): List<Color> =
    when (palette) {
        UiLightingPalette.AUTO_THEME -> listOf(fallbackPrimary, fallbackSecondary)
        UiLightingPalette.AURORA -> listOf(Color(0xFF00D2FF), Color(0xFF2CEAA3), Color(0xFF6366F1))
        UiLightingPalette.CYBER_NEON -> listOf(Color(0xFFFF2E93), Color(0xFF00F0FF), Color(0xFFA855F7))
        UiLightingPalette.SUNSET_GOLD -> listOf(Color(0xFFFF7A18), Color(0xFFFBBF24), Color(0xFFEC4899))
        UiLightingPalette.COSMIC_VIOLET -> listOf(Color(0xFF8B5CF6), Color(0xFF38BDF8), Color(0xFFF472B6))
    }

@Composable
fun rememberContinuousPhase(enabled: Boolean, speedMultiplier: Float): State<Float> {
    val phaseState = remember { mutableFloatStateOf(0f) }
    val currentSpeed by androidx.compose.runtime.rememberUpdatedState(speedMultiplier.coerceIn(0.25f, 2.5f))

    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSeconds = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    phaseState.floatValue = (phaseState.floatValue + dtSeconds * currentSpeed * 0.16f) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }
    return phaseState
}

@Composable
fun StudyAmbientEffectShell(
    effects: UiEffectSettings = LocalStudyUiEffects.current,
    showScreenEdgeGlow: Boolean = true,
    edgeCornerRadius: Dp = 0.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val animateLoop = effects.edgeGlowEnabled || effects.gradientLightingEnabled
    val phaseState = rememberContinuousPhase(enabled = animateLoop, speedMultiplier = effects.animationSpeed)
    val paletteColors = resolveLightingColors(effects.palette)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var rawPointerOffset by remember { mutableStateOf<Offset?>(null) }
    var isPointerEngaged by remember { mutableStateOf(false) }

    val smoothPointerOffset by animateOffsetAsState(
        targetValue = rawPointerOffset ?: Offset.Zero,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "spotlight_offset",
    )
    val spotlightAlpha by animateFloatAsState(
        targetValue = if (effects.touchSpotlightEnabled && isPointerEngaged && rawPointerOffset != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (isPointerEngaged) 140 else 520),
        label = "spotlight_alpha",
    )

    CompositionLocalProvider(
        LocalStudyUiEffects provides effects,
        LocalUiAnimationPhaseState provides phaseState,
    ) {
        Box(
            modifier = modifier
                .background(MaterialTheme.colorScheme.background)
                .then(
                    if (effects.touchSpotlightEnabled) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val activeChange = event.changes.firstOrNull()
                                    if (activeChange != null) {
                                        when (event.type) {
                                            PointerEventType.Press,
                                            PointerEventType.Move,
                                            PointerEventType.Enter,
                                            -> {
                                                rawPointerOffset = activeChange.position
                                                isPointerEngaged = true
                                            }
                                            PointerEventType.Release,
                                            PointerEventType.Exit,
                                            -> {
                                                rawPointerOffset = activeChange.position
                                                isPointerEngaged = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            if (effects.gradientLightingEnabled) {
                val blurDp = (6.dp + 38.dp * effects.glassBlurLevel)
                val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(blurDp)
                } else {
                    Modifier
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurMod),
                ) {
                    val phase = phaseState.value
                    val angle = phase * 2f * PI.toFloat()
                    val intensity = effects.glowIntensity.coerceIn(0.15f, 1f)
                    val baseAlpha = if (isDark) (0.18f + 0.26f * intensity) else (0.14f + 0.22f * intensity)

                    val orb1Center = Offset(
                        x = size.width * (0.22f + 0.18f * cos(angle)),
                        y = size.height * (0.16f + 0.12f * sin(angle)),
                    )
                    val orb2Center = Offset(
                        x = size.width * (0.78f + 0.16f * sin(angle * 0.9f)),
                        y = size.height * (0.48f + 0.18f * cos(angle * 1.1f)),
                    )
                    val orb3Center = Offset(
                        x = size.width * (0.45f + 0.22f * cos(angle + 2.1f)),
                        y = size.height * (0.85f + 0.10f * sin(angle * 1.2f)),
                    )

                    val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                paletteColors.primary.copy(alpha = baseAlpha),
                                paletteColors.primary.copy(alpha = baseAlpha * 0.45f),
                                Color.Transparent,
                            ),
                            center = orb1Center,
                            radius = maxDim * 0.52f,
                        ),
                        radius = maxDim * 0.52f,
                        center = orb1Center,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                paletteColors.secondary.copy(alpha = baseAlpha * 0.92f),
                                paletteColors.secondary.copy(alpha = baseAlpha * 0.40f),
                                Color.Transparent,
                            ),
                            center = orb2Center,
                            radius = maxDim * 0.48f,
                        ),
                        radius = maxDim * 0.48f,
                        center = orb2Center,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                paletteColors.tertiary.copy(alpha = baseAlpha * 0.85f),
                                paletteColors.tertiary.copy(alpha = baseAlpha * 0.35f),
                                Color.Transparent,
                            ),
                            center = orb3Center,
                            radius = maxDim * 0.46f,
                        ),
                        radius = maxDim * 0.46f,
                        center = orb3Center,
                    )
                }
            }

            if (effects.touchSpotlightEnabled && spotlightAlpha > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = smoothPointerOffset
                    val intensity = effects.glowIntensity.coerceIn(0.15f, 1f)
                    val outerAlpha = (if (isDark) 0.36f else 0.28f) * intensity * spotlightAlpha
                    val coreAlpha = (if (isDark) 0.52f else 0.38f) * intensity * spotlightAlpha
                    val radius = minOf(size.width, size.height).coerceAtLeast(240f) * 0.46f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                paletteColors.primary.copy(alpha = coreAlpha),
                                paletteColors.secondary.copy(alpha = outerAlpha),
                                paletteColors.tertiary.copy(alpha = outerAlpha * 0.35f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
            }

            content()

            if (effects.edgeGlowEnabled && showScreenEdgeGlow) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val phase = phaseState.value
                    val angle = phase * 2f * PI.toFloat()
                    val intensity = effects.glowIntensity.coerceIn(0.15f, 1f)
                    val c1 = paletteColors.primary
                    val c2 = paletteColors.secondary
                    val c3 = paletteColors.tertiary

                    val sweepStart = Offset(
                        x = size.width * (0.5f + 0.5f * cos(angle)),
                        y = size.height * (0.5f + 0.5f * sin(angle)),
                    )
                    val sweepEnd = Offset(
                        x = size.width - sweepStart.x,
                        y = size.height - sweepStart.y,
                    )

                    val cornerPx = edgeCornerRadius.toPx()
                    val haloStrokePx = (14.dp + 12.dp * intensity).toPx()
                    val crispStrokePx = (2.dp + 1.8.dp * intensity).toPx()

                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                c1.copy(alpha = 0.26f * intensity),
                                c2.copy(alpha = 0.22f * intensity),
                                c3.copy(alpha = 0.26f * intensity),
                                c1.copy(alpha = 0.22f * intensity),
                            ),
                            start = sweepStart,
                            end = sweepEnd,
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = haloStrokePx, cap = StrokeCap.Round),
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                c1.copy(alpha = 0.78f * intensity),
                                c2.copy(alpha = 0.72f * intensity),
                                c3.copy(alpha = 0.78f * intensity),
                                c1.copy(alpha = 0.72f * intensity),
                            ),
                            start = sweepStart,
                            end = sweepEnd,
                        ),
                        topLeft = Offset(crispStrokePx / 2f, crispStrokePx / 2f),
                        size = Size(
                            (size.width - crispStrokePx).coerceAtLeast(1f),
                            (size.height - crispStrokePx).coerceAtLeast(1f),
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = crispStrokePx, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

@Composable
fun studyCardContainerColor(
    baseColor: Color = MaterialTheme.colorScheme.surface,
    effects: UiEffectSettings = LocalStudyUiEffects.current,
): Color {
    if (!effects.glassmorphismEnabled) return baseColor
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val blurRatio = effects.glassBlurLevel.coerceIn(0f, 1f)
    val alpha = if (isDark) {
        (0.88f - 0.18f * blurRatio).coerceIn(0.70f, 0.90f)
    } else {
        (0.92f - 0.14f * blurRatio).coerceIn(0.78f, 0.94f)
    }
    return baseColor.copy(alpha = alpha)
}

@Composable
fun studyCardColors(
    baseColor: Color = MaterialTheme.colorScheme.surface,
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
    val paletteColors = resolveLightingColors(effects.palette)
    return when {
        effects.edgeGlowEnabled -> BorderStroke(
            width = (1.dp + 0.75.dp * effects.glowIntensity),
            brush = Brush.linearGradient(
                colors = listOf(
                    paletteColors.primary.copy(alpha = 0.65f * effects.glowIntensity + 0.15f),
                    paletteColors.secondary.copy(alpha = 0.45f * effects.glowIntensity + 0.10f),
                    paletteColors.tertiary.copy(alpha = 0.60f * effects.glowIntensity + 0.15f),
                ),
            ),
        )
        effects.glassmorphismEnabled -> {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.26f else 0.75f),
                        fallbackColor.copy(alpha = 0.55f),
                    ),
                ),
            )
        }
        else -> BorderStroke(1.dp, fallbackColor)
    }
}

fun Modifier.studyCardGlow(
    cornerRadius: Dp = 18.dp,
    enabled: Boolean = true,
): Modifier = composed {
    val effects = LocalStudyUiEffects.current
    if (!enabled || !effects.edgeGlowEnabled) {
        return@composed this
    }
    val phaseState = LocalUiAnimationPhaseState.current
    val paletteColors = resolveLightingColors(effects.palette)

    this.drawWithContent {
        drawContent()
        val phase = phaseState.value
        val angle = phase * 2f * PI.toFloat()
        val intensity = effects.glowIntensity.coerceIn(0.15f, 1f)
        val radiusPx = cornerRadius.toPx()

        val start = Offset(
            x = size.width * (0.5f + 0.5f * cos(angle)),
            y = size.height * (0.5f + 0.5f * sin(angle)),
        )
        val end = Offset(size.width - start.x, size.height - start.y)

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    paletteColors.primary.copy(alpha = 0.20f * intensity),
                    paletteColors.secondary.copy(alpha = 0.14f * intensity),
                    paletteColors.tertiary.copy(alpha = 0.20f * intensity),
                ),
                start = start,
                end = end,
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = (5.dp * intensity).toPx()),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    paletteColors.primary.copy(alpha = 0.75f * intensity),
                    paletteColors.secondary.copy(alpha = 0.52f * intensity),
                    paletteColors.tertiary.copy(alpha = 0.72f * intensity),
                ),
                start = start,
                end = end,
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = (1.2.dp + 0.8.dp * intensity).toPx()),
        )
    }
}
