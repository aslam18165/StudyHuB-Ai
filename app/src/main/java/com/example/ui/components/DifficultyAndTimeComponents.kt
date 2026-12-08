package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.BookStudyAllocation
import com.example.domain.SubjectDifficulty
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.springSpec
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.designsystem.tweenSpec
import com.example.ui.formatStudyMinutesBn
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun SubjectDifficultyBadge(
    difficulty: SubjectDifficulty,
    autoAdjusted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalStudySemanticColors.current
    val (bg, fg) = when (difficulty) {
        SubjectDifficulty.EASY -> semantic.verifiedBg to semantic.verifiedFg
        SubjectDifficulty.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SubjectDifficulty.HARD -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f) to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = bg,
        border = BorderStroke(0.9.dp, fg.copy(alpha = 0.24f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Icon(
                imageVector = if (autoAdjusted) Icons.AutoMirrored.Outlined.TrendingUp else Icons.Outlined.Speed,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = if (autoAdjusted) "${difficulty.labelBn} (অটো)" else difficulty.labelBn,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SubjectDifficultySelectorRow(
    manualDifficulty: SubjectDifficulty,
    effectiveDifficulty: SubjectDifficulty,
    autoReasonBn: String,
    onSelectDifficulty: (SubjectDifficulty) -> Unit,
    subjectId: Long = 0L,
    modifier: Modifier = Modifier,
) {
    val motion = LocalStudyMotionConfig.current
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "বইয়ের কঠিনতার স্তর (পড়ার সময় বণ্টনের জন্য)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (effectiveDifficulty != manualDifficulty) {
                SubjectDifficultyBadge(difficulty = effectiveDifficulty, autoAdjusted = true)
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SubjectDifficulty.entries.forEach { diff ->
                val selected = manualDifficulty == diff
                val chipBg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else studyCardContainerColor(MaterialTheme.colorScheme.surface),
                    animationSpec = motion.tweenSpec(160),
                    label = "diff_chip_bg_${diff.name}",
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    animationSpec = motion.tweenSpec(160),
                    label = "diff_chip_border_${diff.name}",
                )
                val chipShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = chipShape,
                    color = chipBg,
                    border = BorderStroke(1.dp, chipBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .studyInteractiveSurface(
                            shape = chipShape,
                            pressedScale = 0.96f,
                            onClick = { onSelectDifficulty(diff) },
                        )
                        .testTag("difficulty_chip_${subjectId}_${diff.name}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = diff.labelBn,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        if (autoReasonBn.isNotBlank()) {
            Text(
                text = autoReasonBn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookTimeBreakdownCard(
    allocations: List<BookStudyAllocation>,
    totalMinutes: Int,
    modifier: Modifier = Modifier,
) {
    if (allocations.isEmpty()) return
    val textMerge = LocalStudyTextMerge.current
    var expanded by rememberSaveable { mutableStateOf(false) }

    val safeTotal = remember(allocations, totalMinutes) {
        totalMinutes.coerceAtLeast(allocations.sumOf { it.allocatedMinutes }).coerceAtLeast(1)
    }
    val topBookSummary = remember(allocations) {
        val top = allocations.maxByOrNull { it.allocatedMinutes }
        if (top != null) {
            "${GuidanceEngine.toBanglaDigits(allocations.size)}টি বই • বেশি সময়: ${top.subjectNameBn} (${formatStudyMinutesBn(top.allocatedMinutes)})"
        } else {
            "সহজ ও কঠিন বই অনুযায়ী সময় ভাগ"
        }
    }

    val motion = LocalStudyMotionConfig.current
    StudyGlassCard(
        cornerRadius = 22.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("book_time_breakdown_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .studyInteractiveSurface(
                        shape = RoundedCornerShape(22.dp),
                        onClick = { expanded = !expanded },
                    )
                    .padding(horizontal = textMerge.cardPadding, vertical = 14.dp)
                    .testTag("book_time_breakdown_toggle"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "বই অনুযায়ী আজকের পড়ার সময়",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (expanded) {
                                "সহজ ও কঠিন বই ও অগ্রগতি অনুযায়ী সময় ভাগ"
                            } else {
                                topBookSummary
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "মোট ${formatStudyMinutesBn(safeTotal)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = motion.springSpec(),
                        label = "book_breakdown_chevron",
                    )
                    Icon(
                        imageVector = Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = studyExpandTransition(),
                exit = studyCollapseTransition(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = textMerge.cardPadding,
                            end = textMerge.cardPadding,
                            bottom = textMerge.cardPadding,
                        )
                        .testTag("book_time_breakdown_details"),
                ) {
                    allocations.forEach { item ->
                        val share = (item.allocatedMinutes.toFloat() / safeTotal.toFloat()).coerceIn(0.05f, 1f)
                        val animatedShare by animateFloatAsState(
                            targetValue = share,
                            animationSpec = motion.springSpec(),
                            label = "book_alloc_${item.subjectId}",
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f)),
                            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("book_allocation_row_${item.subjectId}"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (item.paperLabel.isNotBlank()) {
                                                "${item.subjectNameBn} (${item.paperLabel})"
                                            } else {
                                                item.subjectNameBn
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(top = 3.dp),
                                        ) {
                                            SubjectDifficultyBadge(
                                                difficulty = item.effectiveDifficulty,
                                                autoAdjusted = item.autoAdjusted,
                                            )
                                            if (item.chapterCount > 1) {
                                                Text(
                                                    text = "${GuidanceEngine.toBanglaDigits(item.chapterCount)}টি অধ্যায়",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.align(Alignment.CenterVertically),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                    ) {
                                        Text(
                                            text = formatStudyMinutesBn(item.allocatedMinutes),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { animatedShare },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = when (item.effectiveDifficulty) {
                                        SubjectDifficulty.HARD -> MaterialTheme.colorScheme.primary
                                        SubjectDifficulty.MEDIUM -> MaterialTheme.colorScheme.secondary
                                        SubjectDifficulty.EASY -> MaterialTheme.colorScheme.tertiary
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                    strokeCap = StrokeCap.Round,
                                )
                                if (item.autoNoteBn.isNotBlank()) {
                                    Text(
                                        text = item.autoNoteBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
