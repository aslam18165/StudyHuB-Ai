package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyGroupedGlassContainer
import com.example.ui.designsystem.StudyGroupedHairlineDivider
import com.example.ui.designsystem.StudyHeroBentoPanel

private val DefaultShimmerProgress = mutableFloatStateOf(0.42f)
val LocalSkeletonShimmerProgress = staticCompositionLocalOf<State<Float>> { DefaultShimmerProgress }

@Composable
fun rememberSharedShimmerProgress(enabled: Boolean = true): State<Float> {
    val motion = LocalStudyMotionConfig.current
    val progress = remember { mutableFloatStateOf(0.42f) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(enabled, motion.reducedMotion, lifecycleOwner) {
        if (!enabled || motion.reducedMotion) {
            progress.floatValue = 0.42f
            return@LaunchedEffect
        }
        val cycleDurationNs = 1_400_000_000L
        var startNanos = -1L
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                withFrameNanos { frameNanos ->
                    if (startNanos < 0L) startNanos = frameNanos
                    val elapsed = (frameNanos - startNanos) % cycleDurationNs
                    progress.floatValue = elapsed.toFloat() / cycleDurationNs.toFloat()
                }
            }
        }
    }
    return progress
}

@Composable
fun ProvideSkeletonShimmerScope(
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val shared = rememberSharedShimmerProgress(enabled = enabled)
    CompositionLocalProvider(LocalSkeletonShimmerProgress provides shared, content = content)
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
) {
    val progressState = LocalSkeletonShimmerProgress.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val motion = LocalStudyMotionConfig.current

    val baseTint = if (isDark) {
        scheme.surfaceVariant.copy(alpha = 0.65f)
    } else {
        scheme.surfaceVariant.copy(alpha = 0.78f)
    }
    val highlightTint = if (isDark) {
        scheme.primary.copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.78f)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseTint)
            .drawWithCache {
                val bandWidth = (size.width * 0.65f).coerceAtLeast(120f)
                onDrawBehind {
                    if (motion.reducedMotion) {
                        drawRect(color = baseTint)
                    } else {
                        val p = progressState.value
                        val startX = -bandWidth + (size.width + bandWidth * 2f) * p
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, highlightTint, Color.Transparent),
                                start = Offset(startX, 0f),
                                end = Offset(startX + bandWidth, size.height * 0.35f),
                            ),
                        )
                    }
                }
            },
    )
}

@Composable
fun ShimmerLine(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    widthFraction: Float = 1f,
) {
    ShimmerBox(
        shape = CircleShape,
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height),
    )
}

@Composable
fun ShimmerCircle(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    ShimmerBox(
        shape = CircleShape,
        modifier = modifier.size(size),
    )
}

@Composable
fun DashboardSkeleton(modifier: Modifier = Modifier) {
    ProvideSkeletonShimmerScope {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            // Hero Bento Placeholder
            StudyHeroBentoPanel(cornerRadius = 28.dp) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(18.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ShimmerCircle(size = 86.dp)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            ShimmerLine(height = 18.dp, widthFraction = 0.72f)
                            ShimmerLine(height = 12.dp, widthFraction = 0.92f)
                            ShimmerBox(
                                shape = CircleShape,
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(26.dp),
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        repeat(3) {
                            ShimmerBox(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(78.dp),
                            )
                        }
                    }
                }
            }

            // Bento Today Workspace Placeholder
            StudyGroupedGlassContainer(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ShimmerLine(height = 16.dp, widthFraction = 0.50f)
                        ShimmerCircle(size = 32.dp)
                    }
                    repeat(2) { idx ->
                        if (idx > 0) StudyGroupedHairlineDivider()
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ShimmerBox(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(42.dp),
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                ShimmerLine(height = 14.dp, widthFraction = 0.78f)
                                ShimmerLine(height = 11.dp, widthFraction = 0.56f)
                            }
                        }
                    }
                }
            }

            // Bento Subject Rings Placeholder
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(3) {
                    StudyGlassCard(
                        cornerRadius = 22.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            ShimmerCircle(size = 54.dp)
                            ShimmerLine(height = 12.dp, widthFraction = 0.85f)
                            ShimmerLine(height = 10.dp, widthFraction = 0.6f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectListSkeleton(modifier: Modifier = Modifier) {
    ProvideSkeletonShimmerScope {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(3) {
                    ShimmerBox(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp),
                    )
                }
            }
            StudyGroupedGlassContainer {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    repeat(5) { idx ->
                        if (idx > 0) StudyGroupedHairlineDivider()
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShimmerBox(shape = RoundedCornerShape(12.dp), modifier = Modifier.size(40.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    ShimmerLine(height = 15.dp, widthFraction = 0.68f)
                                    ShimmerLine(height = 11.dp, widthFraction = 0.44f)
                                }
                                ShimmerBox(shape = CircleShape, modifier = Modifier.size(42.dp, 24.dp))
                            }
                            ShimmerLine(height = 8.dp, widthFraction = 1f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChapterListSkeleton(modifier: Modifier = Modifier) {
    ProvideSkeletonShimmerScope {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            StudyHeroBentoPanel {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    ShimmerLine(height = 18.dp, widthFraction = 0.65f)
                    ShimmerLine(height = 12.dp, widthFraction = 0.85f)
                    ShimmerLine(height = 9.dp, widthFraction = 1f)
                }
            }
            StudyGroupedGlassContainer {
                Column {
                    repeat(5) { idx ->
                        if (idx > 0) StudyGroupedHairlineDivider()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            ShimmerCircle(size = 28.dp)
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                ShimmerLine(height = 15.dp, widthFraction = 0.78f)
                                ShimmerLine(height = 11.dp, widthFraction = 0.55f)
                            }
                            ShimmerCircle(size = 24.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RevisionSkeleton(modifier: Modifier = Modifier) {
    ProvideSkeletonShimmerScope {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            StudyHeroBentoPanel {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    ShimmerLine(height = 18.dp, widthFraction = 0.58f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) {
                            ShimmerBox(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                            )
                        }
                    }
                }
            }
            repeat(3) {
                StudyGlassCard {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        ShimmerLine(height = 14.dp, widthFraction = 0.45f)
                        ShimmerLine(height = 16.dp, widthFraction = 0.82f)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) {
                                ShimmerBox(
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotesSkeleton(modifier: Modifier = Modifier) {
    ProvideSkeletonShimmerScope {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            StudyGlassCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    ShimmerLine(height = 16.dp, widthFraction = 0.54f)
                    ShimmerBox(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp),
                    )
                    ShimmerBox(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CollectionSkeleton(modifier: Modifier = Modifier) {
    ProvideSkeletonShimmerScope {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            StudyHeroBentoPanel {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    ShimmerLine(height = 16.dp, widthFraction = 0.62f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) {
                            ShimmerBox(
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
                            )
                        }
                    }
                }
            }
            StudyGroupedGlassContainer {
                Column {
                    repeat(4) { idx ->
                        if (idx > 0) StudyGroupedHairlineDivider()
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            ShimmerLine(height = 15.dp, widthFraction = 0.72f)
                            ShimmerLine(height = 12.dp, widthFraction = 0.90f)
                            ShimmerLine(height = 12.dp, widthFraction = 0.62f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiSuggestionSkeleton(
    modifier: Modifier = Modifier,
    rowCount: Int = 3,
) {
    ProvideSkeletonShimmerScope {
        StudyGlassCard(
            cornerRadius = 22.dp,
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShimmerCircle(size = 24.dp)
                    ShimmerLine(height = 14.dp, widthFraction = 0.56f)
                }
                ShimmerLine(height = 12.dp, widthFraction = 0.92f)
                Spacer(Modifier.height(2.dp))
                repeat(rowCount.coerceIn(1, 5)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ShimmerBox(shape = RoundedCornerShape(10.dp), modifier = Modifier.size(34.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            ShimmerLine(height = 13.dp, widthFraction = 0.76f)
                            ShimmerLine(height = 10.dp, widthFraction = 0.52f)
                        }
                    }
                }
            }
        }
    }
}
