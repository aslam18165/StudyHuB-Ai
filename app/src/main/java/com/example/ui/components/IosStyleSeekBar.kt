package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Custom iOS-style SeekBar (UISlider inspired):
 * - Sleek rounded capsule track that thickens slightly while dragging
 * - Vibrant active gradient track fill
 * - Signature crisp white circular knob with soft elevation shadow
 * - 48.dp touch target height with smooth drag + tap-to-seek support
 */
@Composable
fun IosStyleSeekBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    activeTrackColor: Color = MaterialTheme.colorScheme.primary,
    activeTrackEndColor: Color = MaterialTheme.colorScheme.tertiary,
    inactiveTrackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
    thumbColor: Color = Color.White,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestRange by rememberUpdatedState(valueRange)
    val latestValue by rememberUpdatedState(value)

    var totalWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragPositionX by remember { mutableFloatStateOf(0f) }

    val baseThumbDp = 26.dp
    val thumbSizeDp by animateDpAsState(
        targetValue = if (isDragging) 30.dp else baseThumbDp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ios_seekbar_thumb_size",
    )
    val trackHeightDp by animateDpAsState(
        targetValue = if (isDragging) 7.dp else 5.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ios_seekbar_track_height",
    )
    val baseThumbPx = with(density) { baseThumbDp.toPx() }
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val targetFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow)
        },
        label = "ios_seekbar_fraction",
    )
    val displayFraction = if (isDragging) targetFraction else animatedFraction

    fun xToValue(xPx: Float): Float {
        val usable = (totalWidthPx - baseThumbPx).coerceAtLeast(1f)
        val fraction = ((xPx - baseThumbPx / 2f) / usable).coerceIn(0f, 1f)
        return latestRange.start + fraction * (latestRange.endInclusive - latestRange.start)
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange,
                )
            }
            .onSizeChanged { totalWidthPx = it.width.toFloat() }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val next = xToValue(offset.x)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestOnValueChange(next)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        dragPositionX = startOffset.x
                        latestOnValueChange(xToValue(dragPositionX))
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragPositionX = (dragPositionX + dragAmount).coerceIn(0f, totalWidthPx)
                        val next = xToValue(dragPositionX)
                        val prev = latestValue
                        if ((next <= latestRange.start + 0.001f && prev > latestRange.start + 0.001f) ||
                            (next >= latestRange.endInclusive - 0.001f && prev < latestRange.endInclusive - 0.001f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        latestOnValueChange(next)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                )
            },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeightDp),
        ) {
            val padX = baseThumbPx / 2f
            val trackLeft = padX.coerceAtMost(size.width * 0.25f)
            val trackWidth = (size.width - trackLeft * 2f).coerceAtLeast(1f)
            val corner = CornerRadius(size.height / 2f, size.height / 2f)

            drawRoundRect(
                color = if (enabled) inactiveTrackColor else inactiveTrackColor.copy(alpha = 0.08f),
                topLeft = Offset(trackLeft, 0f),
                size = Size(trackWidth, size.height),
                cornerRadius = corner,
            )

            val activeWidth = (trackWidth * displayFraction).coerceAtLeast(0f)
            if (activeWidth > 0.5f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = if (enabled) {
                            listOf(activeTrackColor, activeTrackEndColor)
                        } else {
                            listOf(
                                activeTrackColor.copy(alpha = 0.35f),
                                activeTrackEndColor.copy(alpha = 0.35f),
                            )
                        },
                        startX = trackLeft,
                        endX = (trackLeft + trackWidth).coerceAtLeast(trackLeft + 1f),
                    ),
                    topLeft = Offset(trackLeft, 0f),
                    size = Size(activeWidth, size.height),
                    cornerRadius = corner,
                )
            }
        }

        val usableWidth = (totalWidthPx - baseThumbPx).coerceAtLeast(0f)
        val thumbCenterX = (baseThumbPx / 2f) + usableWidth * displayFraction
        val thumbOffsetX = (thumbCenterX - thumbSizePx / 2f).roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(x = thumbOffsetX, y = 0) }
                .size(thumbSizeDp)
                .shadow(
                    elevation = if (isDragging) 8.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                )
                .background(
                    color = if (enabled) thumbColor else thumbColor.copy(alpha = 0.72f),
                    shape = CircleShape,
                )
                .border(
                    width = 0.75.dp,
                    color = Color.Black.copy(alpha = if (isDragging) 0.14f else 0.08f),
                    shape = CircleShape,
                ),
        )
    }
}
