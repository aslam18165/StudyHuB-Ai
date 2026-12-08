package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.PracticeQuestionDraftItem
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.springSpec
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun LiveAiQuizRunnerCard(
    drafts: List<PracticeQuestionDraftItem>,
    currentIndex: Int,
    selectedAnswers: Map<String, String>,
    savedDraftIds: Set<String>,
    targetChapterLabel: String?,
    onSelectIndex: (Int) -> Unit,
    onAnswerQuestion: (PracticeQuestionDraftItem, String) -> Unit,
    onSaveSingleDraft: (PracticeQuestionDraftItem, Boolean) -> Unit,
    onSaveAllDrafts: () -> Unit,
    onSaveWrongDrafts: () -> Unit,
    onRestartQuiz: () -> Unit,
) {
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current
    val motion = LocalStudyMotionConfig.current
    val safeIndex = currentIndex.coerceIn(0, maxOf(0, drafts.lastIndex))
    val activeDraft = drafts[safeIndex]
    val answeredCount by remember(drafts) {
        derivedStateOf { drafts.count { selectedAnswers.containsKey(it.id) } }
    }
    val correctCount by remember(drafts) {
        derivedStateOf {
            drafts.count { d ->
                val ans = selectedAnswers[d.id] ?: return@count false
                ans.equals(d.correctAnswer.trim(), ignoreCase = true)
            }
        }
    }
    val wrongDrafts by remember(drafts) {
        derivedStateOf {
            drafts.filter { d ->
                val ans = selectedAnswers[d.id] ?: return@filter false
                !ans.equals(d.correctAnswer.trim(), ignoreCase = true)
            }
        }
    }
    val allSaved = remember(drafts, savedDraftIds) { drafts.all { it.id in savedDraftIds } }
    val wrongUnsavedCount = remember(wrongDrafts, savedDraftIds) {
        wrongDrafts.count { it.id !in savedDraftIds }
    }

    Column(verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing)) {
        StudyGlassCard(
            cornerRadius = 22.dp,
            elevatedDepth = true,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
                modifier = Modifier.padding(textMerge.cardPadding),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "AI লাইভ প্রশ্ন ${GuidanceEngine.toBanglaDigits(safeIndex + 1)} / ${GuidanceEngine.toBanglaDigits(drafts.size)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "সঠিক: ${GuidanceEngine.toBanglaDigits(correctCount)}/${GuidanceEngine.toBanglaDigits(answeredCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.verifiedFg,
                    )
                }

                val animatedLiveProgress by animateFloatAsState(
                    targetValue = (safeIndex + 1).toFloat() / drafts.size.toFloat(),
                    animationSpec = motion.springSpec(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "live_ai_quiz_progress",
                )
                LinearProgressIndicator(
                    progress = { animatedLiveProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                    strokeCap = StrokeCap.Round,
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(
                        items = drafts,
                        key = { _, d -> d.id },
                        contentType = { _, _ -> "ai_quiz_q_pill" },
                    ) { idx, d ->
                        val ans = selectedAnswers[d.id]
                        val isCur = idx == safeIndex
                        val pillBg = when {
                            isCur -> MaterialTheme.colorScheme.primary
                            ans == null -> MaterialTheme.colorScheme.surfaceVariant
                            ans.equals(d.correctAnswer.trim(), ignoreCase = true) -> semantic.verifiedBg
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                        val pillFg = when {
                            isCur -> MaterialTheme.colorScheme.onPrimary
                            ans == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            ans.equals(d.correctAnswer.trim(), ignoreCase = true) -> semantic.verifiedFg
                            else -> MaterialTheme.colorScheme.error
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .pressScaleFeedback()
                                .background(pillBg)
                                .clickable { onSelectIndex(idx) },
                        ) {
                            Text(
                                text = GuidanceEngine.toBanglaDigits(idx + 1),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = pillFg,
                            )
                        }
                    }
                }
            }
        }

        val isSingleSaved = activeDraft.id in savedDraftIds
        val singleAns = selectedAnswers[activeDraft.id]
        val isSingleWrong = singleAns != null && !singleAns.equals(activeDraft.correctAnswer.trim(), ignoreCase = true)

        LiveAiMcqQuestionCard(
            draft = activeDraft,
            selectedOption = singleAns,
            isSaved = isSingleSaved,
            canSave = targetChapterLabel != null,
            onSelectOption = { letter -> onAnswerQuestion(activeDraft, letter) },
            onSaveQuestion = { onSaveSingleDraft(activeDraft, isSingleWrong) },
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                enabled = safeIndex > 0,
                onClick = { onSelectIndex(safeIndex - 1) },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .pressScaleFeedback(enabled = safeIndex > 0)
                    .testTag("ai_quiz_prev_button"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("পূর্ববর্তী")
            }
            if (safeIndex < drafts.lastIndex) {
                Button(
                    onClick = { onSelectIndex(safeIndex + 1) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("ai_quiz_next_button"),
                ) {
                    Text("পরবর্তী")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            } else {
                Button(
                    onClick = onRestartQuiz,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("ai_quiz_restart_button"),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পুনরায় অনুশীলন")
                }
            }
        }

        if (answeredCount == drafts.size && drafts.isNotEmpty()) {
            val accuracy = ((correctCount.toFloat() / drafts.size.toFloat()) * 100f).toInt()
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI লাইভ কুইজ সম্পন্ন হয়েছে!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "স্কোর: ${GuidanceEngine.toBanglaDigits(correctCount)}/${GuidanceEngine.toBanglaDigits(drafts.size)} (${GuidanceEngine.toBanglaDigits(accuracy)}% নির্ভুল)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    if (targetChapterLabel != null) {
                        Text(
                            text = "সংরক্ষণ লক্ষ্য: $targetChapterLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (wrongUnsavedCount > 0) {
                                OutlinedButton(
                                    onClick = onSaveWrongDrafts,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pressScaleFeedback()
                                        .testTag("save_wrong_ai_quiz_button"),
                                ) {
                                    Text("ভুলগুলো সেভ (${GuidanceEngine.toBanglaDigits(wrongUnsavedCount)})")
                                }
                            }
                            Button(
                                enabled = !allSaved,
                                onClick = onSaveAllDrafts,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(enabled = !allSaved)
                                    .testTag("save_all_ai_quiz_button"),
                            ) {
                                Icon(
                                    imageVector = if (allSaved) Icons.Filled.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (allSaved) "সবগুলো সংরক্ষিত ✓" else "সবগুলো ব্যাংকে সেভ")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveAiMcqQuestionCard(
    draft: PracticeQuestionDraftItem,
    selectedOption: String?,
    isSaved: Boolean,
    canSave: Boolean,
    onSelectOption: (String) -> Unit,
    onSaveQuestion: () -> Unit,
) {
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current
    val options = listOf(
        "A" to draft.optionA,
        "B" to draft.optionB,
        "C" to draft.optionC,
        "D" to draft.optionD,
    ).filter { it.second.isNotBlank() }
    val hasAnswered = selectedOption != null
    val normalizedCorrect = draft.correctAnswer.trim().uppercase()

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_ai_mcq_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(color = semantic.aiBg, shape = CircleShape) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = semantic.aiFg,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "AI লাইভ MCQ",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = semantic.aiFg,
                        )
                    }
                }

                if (canSave) {
                    TextButton(
                        enabled = !isSaved,
                        onClick = onSaveQuestion,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_single_ai_question_button"),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSaved) "সংরক্ষিত ✓" else "ব্যাংকে সেভ")
                    }
                }
            }

            Text(
                text = draft.promptText,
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
                val optShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = optShape,
                    color = bg,
                    border = BorderStroke(0.85.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .studyInteractiveSurface(shape = optShape, onClick = { onSelectOption(letter) })
                        .testTag("live_ai_option_$letter"),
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
                            text = "সঠিক উত্তর: ${draft.correctAnswer}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (draft.explanationText.isNotBlank()) {
                            Text(
                                text = draft.explanationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textMerge.bodyTextAlign,
                            )
                        }
                    }
                }
            }
        }
    }
}
