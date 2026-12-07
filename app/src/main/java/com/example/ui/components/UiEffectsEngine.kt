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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.domain.UiEffectSettings
import com.example.domain.UiLightingPalette
import com.example.ui.theme.LocalStudyUiEffects
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class ResolvedLightingColors(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
)

private val DefaultPhaseState = mutableFloatStateOf(0.18f)
val LocalUiAnimationPhaseState = staticCompositionLocalOf<State<Float>> { DefaultPhaseState }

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

fun lightingPaletteSwatches(
    palette: UiLightingPalette,
    fallbackPrimary: Color,
    fallbackSecondary: Color,
): List<Color> = when (palette) {
    UiLightingPalette.AUTO_THEME -> listOf(fallbackPrimary, fallbackSecondary)
    UiLightingPalette.AURORA -> listOf(Color(0xFF00D2FF), Color(0xFF2CEAA3), Color(0xFF6366F1))
    UiLightingPalette.CYBER_NEON -> listOf(Color(0xFFFF2E93), Color(0xFF00F0FF), Color(0xFFA855F7))
    UiLightingPalette.SUNSET_GOLD -> listOf(Color(0xFFFF7A18), Color(0xFFFBBF24), Color(0xFFEC4899))
    UiLightingPalette.COSMIC_VIOLET -> listOf(Color(0xFF8B5CF6), Color(0xFF38BDF8), Color(0xFFF472B6))
}

@Composable
fun rememberContinuousPhase(enabled: Boolean, speedMultiplier: Float): State<Float> {
    val phaseState = remember { mutableFloatStateOf(0.18f) }
    val currentSpeed by rememberUpdatedState(speedMultiplier.coerceIn(0.25f, 2.5f))
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(enabled, lifecycleOwner) {
        if (!enabled) return@LaunchedEffect
        val stepSeconds = 0.048f // ~20fps lightweight ambient update paused when app is backgrounded
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(48L)
                phaseState.floatValue = (phaseState.floatValue + stepSeconds * currentSpeed * 0.14f) % 1f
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
    val animateLoop = effects.shouldAnimateAmbient
    val phaseState = rememberContinuousPhase(enabled = animateLoop, speedMultiplier = effects.animationSpeed)
    val paletteColors = resolveLightingColors(effects.palette)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var rawPointerOffset by remember { mutableStateOf<Offset?>(null) }
    var isPointerEngaged by remember { mutableStateOf(false) }

    val shellModifier = if (effects.touchSpotlightEnabled) {
        modifier
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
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
        modifier.background(MaterialTheme.colorScheme.background)
    }

    CompositionLocalProvider(
        LocalStudyUiEffects provides effects,
        LocalUiAnimationPhaseState provides phaseState,
    ) {
        Box(modifier = shellModifier) {
            if (effects.gradientLightingEnabled) {
                AmbientGradientOrbsCanvas(
                    paletteColors = paletteColors,
                    glowIntensity = effects.glowIntensity,
                    glassBlurLevel = effects.glassBlurLevel,
                    isDark = isDark,
                    animatePhase = animateLoop,
                    phaseState = if (animateLoop) phaseState else DefaultPhaseState,
                )
            }

            if (effects.touchSpotlightEnabled) {
                TouchSpotlightOverlay(
                    rawPointerOffset = rawPointerOffset,
                    isPointerEngaged = isPointerEngaged,
                    paletteColors = paletteColors,
                    glowIntensity = effects.glowIntensity,
                    isDark = isDark,
                )
            }

            content()

            if (effects.edgeGlowEnabled && showScreenEdgeGlow) {
                ScreenEdgeGlowOverlay(
                    paletteColors = paletteColors,
                    glowIntensity = effects.glowIntensity,
                    edgeCornerRadius = edgeCornerRadius,
                    phaseState = if (animateLoop) phaseState else DefaultPhaseState,
                )
            }
        }
    }
}

@Composable
private fun AmbientGradientOrbsCanvas(
    paletteColors: ResolvedLightingColors,
    glowIntensity: Float,
    glassBlurLevel: Float,
    isDark: Boolean,
    animatePhase: Boolean,
    phaseState: State<Float>,
) {
    if (!animatePhase) {
        // Ultra-lightweight cached ambient Emerald/Mint atmospheric wash (zero per-frame invalidation)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val intensity = glowIntensity.coerceIn(0.15f, 1f)
                    val softness = 0.72f + 0.28f * glassBlurLevel.coerceIn(0f, 1f)
                    val topAlpha = (if (isDark) 0.16f else 0.12f) * intensity * softness
                    val cornerAlpha = (if (isDark) 0.11f else 0.09f) * intensity * softness
                    val rTop = maxOf(size.width, size.height).coerceAtLeast(1f) * 0.65f
                    val rCorner = maxOf(size.width, size.height).coerceAtLeast(1f) * 0.52f
                    val topCenter = Offset(size.width * 0.16f, size.height * 0.08f)
                    val bottomCenter = Offset(size.width * 0.88f, size.height * 0.85f)
                    val topBrush = Brush.radialGradient(
                        0f to paletteColors.primary.copy(alpha = topAlpha),
                        0.48f to paletteColors.primary.copy(alpha = topAlpha * 0.35f),
                        1f to Color.Transparent,
                        center = topCenter,
                        radius = rTop,
                    )
                    val bottomBrush = Brush.radialGradient(
                        0f to paletteColors.secondary.copy(alpha = cornerAlpha),
                        0.5f to paletteColors.secondary.copy(alpha = cornerAlpha * 0.30f),
                        1f to Color.Transparent,
                        center = bottomCenter,
                        radius = rCorner,
                    )
                    onDrawBehind {
                        drawCircle(brush = topBrush, radius = rTop, center = topCenter)
                        drawCircle(brush = bottomBrush, radius = rCorner, center = bottomCenter)
                    }
                },
        )
        return
    }

    // Soft multi-stop radial falloff simulates atmospheric blur without GPU RenderEffect offscreen pass
    Canvas(modifier = Modifier.fillMaxSize()) {
        val phase = phaseState.value
        val angle = phase * 2f * PI.toFloat()
        val intensity = glowIntensity.coerceIn(0.15f, 1f)
        val softness = (0.75f + 0.25f * glassBlurLevel.coerceIn(0f, 1f))
        val baseAlpha = (if (isDark) (0.14f + 0.20f * intensity) else (0.10f + 0.16f * intensity)) * softness

        val orb1Center = Offset(
            x = size.width * (0.20f + 0.14f * cos(angle)),
            y = size.height * (0.15f + 0.10f * sin(angle)),
        )
        val orb2Center = Offset(
            x = size.width * (0.80f + 0.12f * sin(angle * 0.9f)),
            y = size.height * (0.50f + 0.14f * cos(angle * 1.1f)),
        )
        val orb3Center = Offset(
            x = size.width * (0.45f + 0.16f * cos(angle + 2.1f)),
            y = size.height * (0.86f + 0.08f * sin(angle * 1.2f)),
        )

        val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
        val r1 = maxDim * 0.62f
        val r2 = maxDim * 0.56f
        val r3 = maxDim * 0.54f

        drawCircle(
            brush = Brush.radialGradient(
                0f to paletteColors.primary.copy(alpha = baseAlpha),
                0.42f to paletteColors.primary.copy(alpha = baseAlpha * 0.45f),
                0.78f to paletteColors.primary.copy(alpha = baseAlpha * 0.10f),
                1f to Color.Transparent,
                center = orb1Center,
                radius = r1,
            ),
            radius = r1,
            center = orb1Center,
        )
        drawCircle(
            brush = Brush.radialGradient(
                0f to paletteColors.secondary.copy(alpha = baseAlpha * 0.90f),
                0.42f to paletteColors.secondary.copy(alpha = baseAlpha * 0.40f),
                0.78f to paletteColors.secondary.copy(alpha = baseAlpha * 0.08f),
                1f to Color.Transparent,
                center = orb2Center,
                radius = r2,
            ),
            radius = r2,
            center = orb2Center,
        )
        drawCircle(
            brush = Brush.radialGradient(
                0f to paletteColors.tertiary.copy(alpha = baseAlpha * 0.80f),
                0.42f to paletteColors.tertiary.copy(alpha = baseAlpha * 0.34f),
                0.78f to paletteColors.tertiary.copy(alpha = baseAlpha * 0.07f),
                1f to Color.Transparent,
                center = orb3Center,
                radius = r3,
            ),
            radius = r3,
            center = orb3Center,
        )
    }
}

@Composable
private fun TouchSpotlightOverlay(
    rawPointerOffset: Offset?,
    isPointerEngaged: Boolean,
    paletteColors: ResolvedLightingColors,
    glowIntensity: Float,
    isDark: Boolean,
) {
    val smoothPointerOffset by animateOffsetAsState(
        targetValue = rawPointerOffset ?: Offset.Zero,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "spotlight_offset",
    )
    val spotlightAlpha by animateFloatAsState(
        targetValue = if (isPointerEngaged && rawPointerOffset != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (isPointerEngaged) 120 else 360),
        label = "spotlight_alpha",
    )

    if (spotlightAlpha > 0.01f) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = smoothPointerOffset
            val intensity = glowIntensity.coerceIn(0.15f, 1f)
            val outerAlpha = (if (isDark) 0.30f else 0.22f) * intensity * spotlightAlpha
            val coreAlpha = (if (isDark) 0.44f else 0.32f) * intensity * spotlightAlpha
            val radius = minOf(size.width, size.height).coerceAtLeast(240f) * 0.44f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        paletteColors.primary.copy(alpha = coreAlpha),
                        paletteColors.secondary.copy(alpha = outerAlpha),
                        paletteColors.tertiary.copy(alpha = outerAlpha * 0.30f),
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
}

@Composable
private fun ScreenEdgeGlowOverlay(
    paletteColors: ResolvedLightingColors,
    glowIntensity: Float,
    edgeCornerRadius: Dp,
    phaseState: State<Float>,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val phase = phaseState.value
        val angle = phase * 2f * PI.toFloat()
        val intensity = glowIntensity.coerceIn(0.15f, 1f)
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
        val haloStrokePx = (8.dp + 8.dp * intensity).toPx()
        val crispStrokePx = (1.6.dp + 1.2.dp * intensity).toPx()

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    c1.copy(alpha = 0.16f * intensity),
                    c2.copy(alpha = 0.13f * intensity),
                    c3.copy(alpha = 0.16f * intensity),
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
                    c1.copy(alpha = 0.58f * intensity),
                    c2.copy(alpha = 0.52f * intensity),
                    c3.copy(alpha = 0.58f * intensity),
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

@Composable
fun studyCardContainerColor(
    baseColor: Color = MaterialTheme.colorScheme.surface,
    effects: UiEffectSettings = LocalStudyUiEffects.current,
): Color {
    val transparency = effects.cardTransparency.coerceIn(0f, 1f)
    if (transparency <= 0.005f) return baseColor
    val alpha = (1f - transparency).coerceIn(0f, 1f)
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(effects.edgeGlowEnabled, effects.glassmorphismEnabled, effects.cardTransparency, effects.glowIntensity, paletteColors, fallbackColor, isDark) {
        when {
            effects.edgeGlowEnabled -> BorderStroke(
                width = (1.dp + 0.4.dp * effects.glowIntensity),
                brush = Brush.linearGradient(
                    colors = listOf(
                        paletteColors.primary.copy(alpha = 0.46f * effects.glowIntensity + 0.12f),
                        paletteColors.secondary.copy(alpha = 0.32f * effects.glowIntensity + 0.10f),
                        paletteColors.tertiary.copy(alpha = 0.42f * effects.glowIntensity + 0.12f),
                    ),
                ),
            )
            effects.glassmorphismEnabled || effects.cardTransparency > 0.02f -> {
                BorderStroke(
                    width = 0.85.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.18f else 0.80f),
                            fallbackColor.copy(alpha = if (isDark) 0.48f else 0.65f),
                        ),
                    ),
                )
            }
            else -> BorderStroke(0.85.dp, fallbackColor.copy(alpha = 0.72f))
        }
    }
}

/**
 * Selective RenderEffect frost blur strictly for background decorative layers behind floating
 * navigation surfaces and splash backdrop scrims on Android 12+ (API 31+). Never wraps text.
 */
@Composable
fun Modifier.selectiveFrostBackdrop(
    enabled: Boolean = true,
    radiusDp: Dp = 12.dp,
): Modifier {
    val effects = LocalStudyUiEffects.current
    if (!enabled || !effects.glassmorphismEnabled || effects.glassBlurLevel <= 0.05f) {
        return this
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val scaled = radiusDp * effects.glassBlurLevel.coerceIn(0.2f, 1f)
        this.blur(scaled)
    } else {
        this
    }
}

/**
 * Lightweight cached edge halo for cards.
 * Uses drawWithCache without `composed {}` or per-frame phase invalidation so scrolling
 * LazyColumns remain super smooth across all devices.
 */
@Composable
fun Modifier.studyCardGlow(
    cornerRadius: Dp = 18.dp,
    enabled: Boolean = true,
): Modifier {
    val effects = LocalStudyUiEffects.current
    if (!enabled || !effects.edgeGlowEnabled || effects.glowIntensity < 0.55f) {
        return this
    }
    val paletteColors = resolveLightingColors(effects.palette)
    val intensity = effects.glowIntensity.coerceIn(0.15f, 1f)

    return this.drawWithCache {
        val radiusPx = cornerRadius.toPx()
        val haloBrush = Brush.linearGradient(
            colors = listOf(
                paletteColors.primary.copy(alpha = 0.14f * intensity),
                paletteColors.secondary.copy(alpha = 0.10f * intensity),
                paletteColors.tertiary.copy(alpha = 0.14f * intensity),
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
        val strokeStyle = Stroke(width = (3.5.dp * intensity).toPx())
        onDrawWithContent {
            drawContent()
            drawRoundRect(
                brush = haloBrush,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = strokeStyle,
            )
        }
    }
}
