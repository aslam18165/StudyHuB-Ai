package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiModeStatus
import com.example.domain.AiTaskState
import com.example.domain.PracticeQuestionDraftItem
import com.example.ui.components.AuthErrorBanner
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun AiQuizGeneratorCard(
    scopeLabel: String,
    selectedCount: Int,
    hintText: String,
    aiModeStatus: AiModeStatus,
    authActionBusy: Boolean,
    authError: String? = null,
    liveQuizState: AiTaskState<List<PracticeQuestionDraftItem>>,
    onSelectCount: (Int) -> Unit,
    onHintChange: (String) -> Unit,
    onGenerateQuiz: (Boolean) -> Unit,
    onSignIn: () -> Unit,
    onDismissAuthError: () -> Unit = {},
    onOpenAiSettings: () -> Unit,
) {
    val isLoading = liveQuizState is AiTaskState.Loading
    val textMerge = LocalStudyTextMerge.current

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("ai_quiz_generator_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI লাইভ কুইজ তৈরি করুন",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "পরিধি: $scopeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectableChoiceChip(
                    label = "৫টি প্রশ্ন",
                    selected = selectedCount == 5,
                    onClick = { onSelectCount(5) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_quiz_count_5"),
                )
                SelectableChoiceChip(
                    label = "১০টি প্রশ্ন",
                    selected = selectedCount == 10,
                    onClick = { onSelectCount(10) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_quiz_count_10"),
                )
            }

            OutlinedTextField(
                value = hintText,
                onValueChange = onHintChange,
                label = { Text("বিশেষ নির্দেশনা (ঐচ্ছিক, যেমন: জাবেদা বা কঠিন প্রশ্ন)") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_quiz_hint_input"),
            )

            if (!aiModeStatus.isAiActive) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = if (aiModeStatus.preferOfflineMode) {
                                "অফলাইন মোড চালু আছে। লাইভ AI কুইজ তৈরি করতে অনলাইন মোড সক্রিয় করুন।"
                            } else {
                                "লাইভ AI কুইজ তৈরি করতে অনুগ্রহ করে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = textMerge.bodyTextAlign,
                        )
                        if (!aiModeStatus.preferOfflineMode && !aiModeStatus.isSignedIn) {
                            AuthErrorBanner(
                                errorMessage = authError,
                                onDismiss = onDismissAuthError,
                            )
                            Button(
                                enabled = !authActionBusy,
                                onClick = onSignIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_quiz_signin_button"),
                            ) {
                                if (authActionBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (authActionBusy) "সাইন-ইন হচ্ছে..." else "Google দিয়ে সাইন-ইন করুন")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenAiSettings,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI মোড সেটিংস খুলুন")
                            }
                        }
                    }
                }
            } else {
                if (liveQuizState is AiTaskState.Error) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = liveQuizState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Button(
                    enabled = !isLoading,
                    onClick = { onGenerateQuiz(liveQuizState is AiTaskState.Success || liveQuizState is AiTaskState.Error) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("generate_live_ai_quiz_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${GuidanceEngine.toBanglaDigits(selectedCount)}টি AI প্রশ্ন তৈরি হচ্ছে...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (liveQuizState is AiTaskState.Success) {
                                "নতুন ${GuidanceEngine.toBanglaDigits(selectedCount)}টি AI কুইজ তৈরি করুন"
                            } else {
                                "${GuidanceEngine.toBanglaDigits(selectedCount)}টি প্রশ্নের AI কুইজ শুরু করুন"
                            }
                        )
                    }
                }
            }
        }
    }
}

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
    val safeIndex = currentIndex.coerceIn(0, maxOf(0, drafts.lastIndex))
    val activeDraft = drafts[safeIndex]
    val answeredCount = drafts.count { selectedAnswers.containsKey(it.id) }
    val correctCount = drafts.count { d ->
        val ans = selectedAnswers[d.id] ?: return@count false
        ans.equals(d.correctAnswer.trim(), ignoreCase = true)
    }
    val wrongDrafts = drafts.filter { d ->
        val ans = selectedAnswers[d.id] ?: return@filter false
        !ans.equals(d.correctAnswer.trim(), ignoreCase = true)
    }
    val allSaved = drafts.all { it.id in savedDraftIds }
    val wrongUnsavedCount = wrongDrafts.count { it.id !in savedDraftIds }

    Column(verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing)) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = studyCardColors(),
            border = studyCardBorder(),
            modifier = Modifier
                .fillMaxWidth()
                .studyCardGlow(18.dp),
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

                LinearProgressIndicator(
                    progress = { (safeIndex + 1).toFloat() / drafts.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    strokeCap = StrokeCap.Round,
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(drafts) { idx, d ->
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
                                .size(34.dp)
                                .clip(CircleShape)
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
                    .testTag("ai_quiz_prev_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("পূর্ববর্তী")
            }
            if (safeIndex < drafts.lastIndex) {
                Button(
                    onClick = { onSelectIndex(safeIndex + 1) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ai_quiz_next_button"),
                ) {
                    Text("পরবর্তী")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            } else {
                Button(
                    onClick = onRestartQuiz,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ai_quiz_restart_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পুনরায় অনুশীলন")
                }
            }
        }

        if (answeredCount == drafts.size && drafts.isNotEmpty()) {
            val accuracy = ((correctCount.toFloat() / drafts.size.toFloat()) * 100f).toInt()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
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
                            imageVector = Icons.Filled.CheckCircle,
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
                                    .testTag("save_all_ai_quiz_button"),
                            ) {
                                Icon(
                                    imageVector = if (allSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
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

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = semantic.aiBg, shape = RoundedCornerShape(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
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
                }

                if (canSave) {
                    TextButton(
                        enabled = !isSaved,
                        onClick = onSaveQuestion,
                        modifier = Modifier.testTag("save_single_ai_question_button"),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd,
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
                    !hasAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    isCorrect -> semantic.verifiedBg
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface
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

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectOption(letter) }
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
                enter = fadeIn(tween(220)) + expandVertically(tween(220)),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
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

@Composable
fun QuizWeaknessAnalysisCard(
    answeredCount: Int,
    totalCount: Int,
    aiModeStatus: AiModeStatus,
    authActionBusy: Boolean,
    authError: String? = null,
    analysisState: AiTaskState<String>,
    onRequestAnalysis: (Boolean) -> Unit,
    onDismissAnalysis: () -> Unit,
    onSignIn: () -> Unit,
    onDismissAuthError: () -> Unit = {},
    onOpenAiSettings: () -> Unit,
) {
    if (answeredCount == 0 || totalCount == 0) return
    val textMerge = LocalStudyTextMerge.current

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("quiz_weakness_analysis_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "কুইজ-পরবর্তী AI দুর্বলতা বিশ্লেষণ",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (!aiModeStatus.isAiActive) {
                Text(
                    text = if (aiModeStatus.preferOfflineMode) {
                        "অফলাইন মোড চালু আছে। দুর্বলতা বিশ্লেষণ ও পরামর্শ পেতে অনলাইন মোড চালু করুন।"
                    } else {
                        "দুর্বলতা বিশ্লেষণ পেতে Google দিয়ে সাইন-ইন করুন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textMerge.bodyTextAlign,
                )
                if (!aiModeStatus.preferOfflineMode && !aiModeStatus.isSignedIn) {
                    AuthErrorBanner(
                        errorMessage = authError,
                        onDismiss = onDismissAuthError,
                    )
                    Button(
                        enabled = !authActionBusy,
                        onClick = onSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(if (authActionBusy) "সাইন-ইন হচ্ছে..." else "Google দিয়ে সাইন-ইন করুন")
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenAiSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("AI মোড সেটিংস")
                    }
                }
            } else {
                when (analysisState) {
                    is AiTaskState.Idle -> {
                        Text(
                            text = if (answeredCount < totalCount) {
                                "এখন পর্যন্ত ${GuidanceEngine.toBanglaDigits(answeredCount)}টি উত্তর দেওয়া হয়েছে—চাইলে এখনি অথবা পুরো কুইজ শেষে AI বিশ্লেষণ দেখতে পারেন।"
                            } else {
                                "আপনার ভুল ও সঠিক উত্তরের ভিত্তিতে AI থেকে দুর্বলতা ও পরবর্তী রিভিশন পরামর্শ নিন।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onRequestAnalysis(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("analyze_quiz_weakness_button"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI দুর্বলতা বিশ্লেষণ দেখুন")
                        }
                    }
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = "আপনার কুইজ পারফরম্যান্স বিশ্লেষণ করা হচ্ছে...",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    is AiTaskState.Error -> {
                        Text(
                            text = analysisState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onRequestAnalysis(true) }) {
                                Text("আবার চেষ্টা করুন")
                            }
                            TextButton(onClick = onDismissAnalysis) {
                                Text("বন্ধ করুন")
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = analysisState.data,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = textMerge.bodyTextAlign,
                                    modifier = Modifier.padding(textMerge.cardPadding),
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = { onRequestAnalysis(true) }) {
                                Text("নতুন বিশ্লেষণ")
                            }
                            TextButton(onClick = onDismissAnalysis) {
                                Text("লুকান")
                            }
                        }
                    }
                }
            }
        }
    }
}
