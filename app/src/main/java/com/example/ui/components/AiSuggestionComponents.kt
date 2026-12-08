package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AiContextSuggestionBundle
import com.example.domain.AiSuggestionItem
import com.example.domain.AiTaskState
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.tweenSpec
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun AiSuggestionButton(
    onClick: () -> Unit,
    label: String = "AI Suggestion",
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String = "ai_suggestion_button",
) {
    val motion = LocalStudyMotionConfig.current
    FilledTonalButton(
        onClick = onClick,
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScaleFeedback(enabled = !isLoading)
            .testTag(testTag),
    ) {
        AnimatedContent(
            targetState = isLoading,
            transitionSpec = { fadeIn(motion.tweenSpec(150)) togetherWith fadeOut(motion.tweenSpec(110)) },
            label = "ai_sug_btn_icon",
        ) { loading ->
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (isLoading) "বিশ্লেষণ হচ্ছে..." else label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSuggestionPreviewCard(
    state: AiTaskState<AiContextSuggestionBundle>,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    onApplyItem: (AiSuggestionItem) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    if (state is AiTaskState.Idle) return
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current
    val motion = LocalStudyMotionConfig.current

    StudyGlassCard(
        cornerRadius = 24.dp,
        elevatedDepth = false,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_ai_suggestion_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = when (state) {
                            is AiTaskState.Success -> "AI Suggestion • ${state.data.surface.labelBn}"
                            else -> "AI Suggestion বিশ্লেষণ"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state is AiTaskState.Success) {
                        Surface(
                            shape = CircleShape,
                            color = if (state.data.isFromOnlineAi) semantic.aiBg else MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = if (state.data.isFromOnlineAi) "অনলাইন AI" else "স্মার্ট বিশ্লেষণ",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.data.isFromOnlineAi) semantic.aiFg else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "পুনরায় বিশ্লেষণ করুন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "সাজেশন বন্ধ করুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn(motion.tweenSpec(180)) togetherWith fadeOut(motion.tweenSpec(120)) },
                contentKey = { it::class },
                label = "ai_sug_preview_content",
            ) { currentState ->
                when (currentState) {
                    is AiTaskState.Loading -> {
                        AiSuggestionSkeleton(rowCount = 2)
                    }

                    is AiTaskState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            OutlinedButton(
                                onClick = onRefresh,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("আবার চেষ্টা করুন")
                            }
                        }
                    }

                    is AiTaskState.Success -> {
                        val bundle = currentState.data
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = bundle.summaryBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (bundle.items.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "এই মুহূর্তে নতুন কোনো ঘাটতি পাওয়া যায়নি—সবকিছু সুন্দরভাবে সাজানো রয়েছে।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            } else {
                                bundle.items.forEach { item ->
                                    val itemBorder by animateColorAsState(
                                        targetValue = if (item.isApplied) {
                                            semantic.verifiedFg.copy(alpha = 0.50f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        animationSpec = motion.tweenSpec(180),
                                        label = "sug_item_border_${item.id}",
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f)),
                                        border = BorderStroke(0.85.dp, itemBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("${testTagPrefix}_sug_item_${item.id}"),
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(12.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                                        ) {
                                                            Text(
                                                                text = item.badgeBn,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                        if (item.subtitleBn.isNotBlank()) {
                                                            Text(
                                                                text = item.subtitleBn,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.align(Alignment.CenterVertically),
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = item.titleBn,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Button(
                                                    onClick = { onApplyItem(item) },
                                                    enabled = !item.isApplied,
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .pressScaleFeedback(enabled = !item.isApplied)
                                                        .testTag("${testTagPrefix}_apply_${item.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = if (item.isApplied) Icons.Outlined.Check else Icons.Outlined.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (item.isApplied) {
                                                            "যুক্ত হয়েছে"
                                                        } else {
                                                            item.actionLabelBn.removePrefix("+ ").trim().let {
                                                                if (item.actionLabelBn.startsWith("+")) "+ $it" else it
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = item.reasonBn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is AiTaskState.Idle -> Unit
                }
            }
        }
    }
}
