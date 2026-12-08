package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.SubjectEntity
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.springSpec
import com.example.ui.designsystem.studyCardBorder
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun RevisionSummaryStatGrid(
    totalQuestions: Int,
    revisionNeeded: Int,
    bookmarked: Int,
    flashcardsCount: Int,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        QuizStatBox(value = GuidanceEngine.toBanglaDigits(totalQuestions), label = "মোট প্রশ্ন", modifier = Modifier.weight(1f))
        QuizStatBox(value = GuidanceEngine.toBanglaDigits(revisionNeeded), label = "রিভিশন", modifier = Modifier.weight(1f))
        QuizStatBox(value = GuidanceEngine.toBanglaDigits(bookmarked), label = "বুকমার্ক", modifier = Modifier.weight(1f))
        QuizStatBox(value = GuidanceEngine.toBanglaDigits(flashcardsCount), label = "ফ্ল্যাশকার্ড", modifier = Modifier.weight(1f))
    }
}

@Composable
private fun QuizStatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = studyCardContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = studyCardBorder(),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSubjectChapterSelectors(
    subjects: List<SubjectEntity>,
    chapters: List<ChapterEntity>,
    selectedSubjectId: Long?,
    selectedChapterId: Long?,
    onSelectSubject: (Long?) -> Unit,
    onSelectChapter: (Long?) -> Unit,
) {
    var subjectExpanded by remember { mutableStateOf(false) }
    var chapterExpanded by remember { mutableStateOf(false) }

    val selectedSubjectLabel = remember(subjects, selectedSubjectId) {
        subjects.firstOrNull { it.id == selectedSubjectId }
            ?.let { "${it.nameBn} (${it.paperLabel})" } ?: "সব বিষয়"
    }
    val selectedChapterLabel = remember(chapters, selectedChapterId) {
        chapters.firstOrNull { it.id == selectedChapterId }
            ?.let { "অধ্যায় ${GuidanceEngine.toBanglaDigits(it.chapterNumber)}: ${it.titleBn}" } ?: "সব অধ্যায়"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(
            expanded = subjectExpanded,
            onExpandedChange = { subjectExpanded = !subjectExpanded },
        ) {
            OutlinedTextField(
                value = selectedSubjectLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text("বিষয় বাছাই করুন") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectExpanded) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = subjectExpanded,
                onDismissRequest = { subjectExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("সব বিষয়") },
                    onClick = {
                        onSelectSubject(null)
                        subjectExpanded = false
                    },
                )
                subjects.forEach { sub ->
                    DropdownMenuItem(
                        text = { Text("${sub.nameBn} (${sub.paperLabel})") },
                        onClick = {
                            onSelectSubject(sub.id)
                            subjectExpanded = false
                        },
                    )
                }
            }
        }

        if (selectedSubjectId != null) {
            ExposedDropdownMenuBox(
                expanded = chapterExpanded,
                onExpandedChange = { chapterExpanded = !chapterExpanded },
            ) {
                OutlinedTextField(
                    value = selectedChapterLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("অধ্যায় বাছাই করুন") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = chapterExpanded) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = chapterExpanded,
                    onDismissRequest = { chapterExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("সব অধ্যায়") },
                        onClick = {
                            onSelectChapter(null)
                            chapterExpanded = false
                        },
                    )
                    chapters.forEach { ch ->
                        DropdownMenuItem(
                            text = { Text("অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}") },
                            onClick = {
                                onSelectChapter(ch.id)
                                chapterExpanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveQuizRunnerCard(
    questions: List<PracticeQuestionEntity>,
    currentIndex: Int,
    selectedAnswers: Map<Long, String>,
    onSelectIndex: (Int) -> Unit,
    onAnswerQuestion: (PracticeQuestionEntity, String) -> Unit,
    onToggleBookmark: (PracticeQuestionEntity) -> Unit,
    onRestartQuiz: () -> Unit,
) {
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current
    val motion = LocalStudyMotionConfig.current
    val safeIndex = currentIndex.coerceIn(0, maxOf(0, questions.lastIndex))
    val activeQuestion = questions[safeIndex]
    val answeredCount by remember(questions) {
        derivedStateOf { questions.count { selectedAnswers.containsKey(it.id) } }
    }
    val correctCount by remember(questions) {
        derivedStateOf {
            questions.count { q ->
                val ans = selectedAnswers[q.id] ?: return@count false
                ans.equals(q.correctAnswer.trim(), ignoreCase = true)
            }
        }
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
                        text = "প্রশ্ন ${GuidanceEngine.toBanglaDigits(safeIndex + 1)} / ${GuidanceEngine.toBanglaDigits(questions.size)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "সঠিক: ${GuidanceEngine.toBanglaDigits(correctCount)}/${GuidanceEngine.toBanglaDigits(answeredCount)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.verifiedFg,
                    )
                }

                val animatedProgress by animateFloatAsState(
                    targetValue = (safeIndex + 1).toFloat() / questions.size.toFloat(),
                    animationSpec = motion.springSpec(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "quiz_runner_progress",
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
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
                        items = questions,
                        key = { _, q -> q.id },
                        contentType = { _, _ -> "quiz_q_pill" },
                    ) { idx, q ->
                        val ans = selectedAnswers[q.id]
                        val isCur = idx == safeIndex
                        val pillBg = when {
                            isCur -> MaterialTheme.colorScheme.primary
                            ans == null -> MaterialTheme.colorScheme.surfaceVariant
                            ans.equals(q.correctAnswer.trim(), ignoreCase = true) -> semantic.verifiedBg
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                        val pillFg = when {
                            isCur -> MaterialTheme.colorScheme.onPrimary
                            ans == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            ans.equals(q.correctAnswer.trim(), ignoreCase = true) -> semantic.verifiedFg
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

        PracticeMcqCard(
            question = activeQuestion,
            selectedOption = selectedAnswers[activeQuestion.id],
            onSelectOption = { letter -> onAnswerQuestion(activeQuestion, letter) },
            onToggleBookmark = { onToggleBookmark(activeQuestion) },
            onToggleRevision = {},
            onDelete = {},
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
                    .testTag("quiz_prev_button"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("পূর্ববর্তী")
            }
            if (safeIndex < questions.lastIndex) {
                Button(
                    onClick = { onSelectIndex(safeIndex + 1) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("quiz_next_button"),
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
                        .testTag("quiz_restart_button"),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন করে শুরু")
                }
            }
        }

        if (answeredCount == questions.size && questions.isNotEmpty()) {
            val accuracy = ((correctCount.toFloat() / questions.size.toFloat()) * 100f).toInt()
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "কুইজ সম্পন্ন হয়েছে!",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "স্কোর: ${GuidanceEngine.toBanglaDigits(correctCount)}/${GuidanceEngine.toBanglaDigits(questions.size)} (${GuidanceEngine.toBanglaDigits(accuracy)}% নির্ভুল)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}
