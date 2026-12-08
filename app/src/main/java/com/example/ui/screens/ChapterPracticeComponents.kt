package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FlashcardEntity
import com.example.data.local.PracticeQuestionEntity
import com.example.ui.components.VerificationBadge
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun FlippableFlashcardCard(
    card: FlashcardEntity,
    onMastery: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var flipped by remember(card.id) { mutableStateOf(false) }
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current
    val (masteryLabel, masteryBg, masteryFg) = when (card.masteryLevel) {
        2 -> Triple("আয়ত্ত", semantic.verifiedBg, semantic.verifiedFg)
        1 -> Triple("চর্চিত", semantic.aiBg, semantic.aiFg)
        else -> Triple("নতুন / কঠিন", semantic.unverifiedBg, semantic.unverifiedFg)
    }

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        onClick = { flipped = !flipped },
        modifier = modifier
            .fillMaxWidth()
            .testTag("flashcard_card_${card.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(color = masteryBg, shape = CircleShape) {
                        Text(
                            text = masteryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = masteryFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    VerificationBadge(status = card.verificationStatus)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "কার্ড মুছুন",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = studyCardContainerColor(
                    if (flipped) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f)
                    },
                ),
                border = BorderStroke(
                    0.85.dp,
                    if (flipped) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (flipped) "উত্তর / ব্যাখ্যা (উল্টাতে ট্যাপ করুন)" else "ধারণা / প্রশ্ন (উত্তর দেখতে ট্যাপ করুন)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = if (flipped) card.backText else card.frontText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = textMerge.bodyTextAlign,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = { onMastery(0) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback(),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পুনরায় দেখব")
                }
                Button(
                    onClick = { onMastery(2) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback(),
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("মনে আছে")
                }
            }
        }
    }
}

@Composable
fun PracticeMcqCard(
    question: PracticeQuestionEntity,
    selectedOption: String?,
    onSelectOption: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleRevision: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current
    val options = remember(question) {
        listOf(
            "A" to question.optionA,
            "B" to question.optionB,
            "C" to question.optionC,
            "D" to question.optionD,
        ).filter { it.second.isNotBlank() }
    }
    val hasAnswered = selectedOption != null
    val normalizedCorrect = question.correctAnswer.trim().uppercase()

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mcq_card_${question.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "MCQ",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    VerificationBadge(status = question.verificationStatus)
                    if (question.needsRevision) {
                        Surface(color = semantic.unverifiedBg, shape = CircleShape) {
                            Text(
                                text = "রিভিশন",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.unverifiedFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (question.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "প্রশ্ন বুকমার্ক",
                            tint = if (question.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "প্রশ্ন মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            options.forEach { (letter, optText) ->
                val isSelected = selectedOption == letter
                val isCorrect = normalizedCorrect == letter || normalizedCorrect == optText.trim().uppercase()
                val bg = when {
                    !hasAnswered -> studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
                    isCorrect -> semantic.verifiedBg
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> studyCardContainerColor(MaterialTheme.colorScheme.surface)
                }
                val fg = when {
                    !hasAnswered -> MaterialTheme.colorScheme.onSurface
                    isCorrect -> semantic.verifiedFg
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val border = when {
                    !hasAnswered -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> semantic.verifiedFg.copy(alpha = 0.5f)
                    isSelected -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                val shape = RoundedCornerShape(14.dp)
                Surface(
                    shape = shape,
                    color = bg,
                    border = BorderStroke(0.85.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .studyInteractiveSurface(shape = shape, onClick = { onSelectOption(letter) })
                        .testTag("mcq_option_${question.id}_$letter"),
                ) {
                    Text(
                        text = "$letter. $optText",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected || (hasAnswered && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = fg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = hasAnswered,
                enter = studyExpandTransition(),
                exit = studyCollapseTransition(),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = "সঠিক উত্তর: ${question.correctAnswer}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (question.explanationText.isNotBlank()) {
                            Text(
                                text = question.explanationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textMerge.bodyTextAlign,
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = onToggleRevision,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(
                        if (question.needsRevision) "রিভিশন তালিকা থেকে সরান" else "রিভিশনে রাখুন",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
fun PracticeCqCard(
    question: PracticeQuestionEntity,
    onToggleBookmark: () -> Unit,
    onToggleRevision: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(question.id) { mutableStateOf(false) }
    val textMerge = LocalStudyTextMerge.current

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = modifier
            .fillMaxWidth()
            .testTag("cq_card_${question.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "CQ / সৃজনশীল",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    VerificationBadge(status = question.verificationStatus)
                }
                Row {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (question.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "প্রশ্ন বুকমার্ক",
                            tint = if (question.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "প্রশ্ন মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = textMerge.bodyTextAlign,
            )

            OutlinedButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .pressScaleFeedback(),
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (expanded) "উত্তর নির্দেশিকা লুকান" else "উত্তর ও মূল পয়েন্ট দেখুন")
            }

            AnimatedVisibility(
                visible = expanded,
                enter = studyExpandTransition(),
                exit = studyCollapseTransition(),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        if (question.correctAnswer.isNotBlank()) {
                            Text(
                                text = question.correctAnswer,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = textMerge.bodyTextAlign,
                            )
                        }
                        if (question.explanationText.isNotBlank()) {
                            Text(
                                text = question.explanationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textMerge.bodyTextAlign,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = onToggleRevision,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(
                        if (question.needsRevision) "রিভিশন শেষ" else "রিভিশনে রাখুন",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
