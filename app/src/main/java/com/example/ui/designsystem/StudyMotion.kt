package com.example.ui.designsystem

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext

@Immutable
data class StudyMotionConfig(
    val durationScale: Float = 1.0f,
    val reducedMotion: Boolean = false,
) {
    fun scaledMillis(baseMs: Int): Int {
        if (reducedMotion) return 1
        return (baseMs * durationScale.coerceIn(0.25f, 1.5f)).toInt().coerceAtLeast(16)
    }
}

val LocalStudyMotionConfig = staticCompositionLocalOf { StudyMotionConfig() }

fun readSystemAnimatorDurationScale(context: Context): Float = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1.0f,
    )
}.getOrDefault(1.0f)

@Composable
fun rememberSystemMotionConfig(): StudyMotionConfig {
    val context = LocalContext.current
    return remember(context) {
        val scale = readSystemAnimatorDurationScale(context)
        StudyMotionConfig(
            durationScale = scale,
            reducedMotion = scale <= 0.01f,
        )
    }
}

fun <T> StudyMotionConfig.springSpec(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMediumLow,
): SpringSpec<T> = if (reducedMotion) {
    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 10_000f)
} else {
    spring(dampingRatio = dampingRatio, stiffness = stiffness)
}

fun <T> StudyMotionConfig.tweenSpec(baseMs: Int = 200): TweenSpec<T> = tween(
    durationMillis = scaledMillis(baseMs),
)

/**
 * Modern OS Zoom + Fade navigation transitions (zero horizontal sliding).
 */
fun studyNavEnterTransition(motion: StudyMotionConfig): EnterTransition =
    if (motion.reducedMotion) {
        fadeIn(tween(1))
    } else {
        fadeIn(tween(motion.scaledMillis(210))) + scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(motion.scaledMillis(220)),
        )
    }

fun studyNavExitTransition(motion: StudyMotionConfig): ExitTransition =
    if (motion.reducedMotion) {
        fadeOut(tween(1))
    } else {
        fadeOut(tween(motion.scaledMillis(150))) + scaleOut(
            targetScale = 0.97f,
            animationSpec = tween(motion.scaledMillis(150)),
        )
    }

fun studyNavPopEnterTransition(motion: StudyMotionConfig): EnterTransition =
    if (motion.reducedMotion) {
        fadeIn(tween(1))
    } else {
        fadeIn(tween(motion.scaledMillis(200))) + scaleIn(
            initialScale = 0.97f,
            animationSpec = tween(motion.scaledMillis(210)),
        )
    }

fun studyNavPopExitTransition(motion: StudyMotionConfig): ExitTransition =
    if (motion.reducedMotion) {
        fadeOut(tween(1))
    } else {
        fadeOut(tween(motion.scaledMillis(140))) + scaleOut(
            targetScale = 0.96f,
            animationSpec = tween(motion.scaledMillis(150)),
        )
    }

@Composable
fun studyExpandTransition(): EnterTransition {
    val motion = LocalStudyMotionConfig.current
    return if (motion.reducedMotion) {
        fadeIn(tween(1))
    } else {
        fadeIn(tween(motion.scaledMillis(180))) + expandVertically(
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        )
    }
}

@Composable
fun studyCollapseTransition(): ExitTransition {
    val motion = LocalStudyMotionConfig.current
    return if (motion.reducedMotion) {
        fadeOut(tween(1))
    } else {
        fadeOut(tween(motion.scaledMillis(130))) + shrinkVertically(tween(motion.scaledMillis(170)))
    }
}

@Composable
fun studyScaleFadeEnter(): EnterTransition {
    val motion = LocalStudyMotionConfig.current
    return if (motion.reducedMotion) {
        fadeIn(tween(1))
    } else {
        fadeIn(tween(motion.scaledMillis(180))) + scaleIn(
            initialScale = 0.95f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }
}

@Composable
fun studyScaleFadeExit(): ExitTransition {
    val motion = LocalStudyMotionConfig.current
    return if (motion.reducedMotion) {
        fadeOut(tween(1))
    } else {
        fadeOut(tween(motion.scaledMillis(120))) + scaleOut(
            targetScale = 0.96f,
            animationSpec = tween(motion.scaledMillis(130)),
        )
    }
}

/**
 * Lightweight tactile spring press feedback (0.98f -> 1f) without blocking ripples or downstream clicks.
 */
@Composable
fun Modifier.pressScaleFeedback(
    enabled: Boolean = true,
    pressedScale: Float = 0.98f,
): Modifier {
    val motion = LocalStudyMotionConfig.current
    if (!enabled || motion.reducedMotion) return this

    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "study_press_scale",
    )

    return this
        .pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Press -> pressed = true
                        PointerEventType.Release,
                        PointerEventType.Exit -> pressed = false
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Bounded Material 3 Ripple + clipped shape + tactile spring scale press.
 */
@Composable
fun Modifier.studyInteractiveSurface(
    shape: Shape,
    enabled: Boolean = true,
    pressedScale: Float = 0.98f,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .pressScaleFeedback(enabled = enabled, pressedScale = pressedScale)
        .clip(shape)
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
}
