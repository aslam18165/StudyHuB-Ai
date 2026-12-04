package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FlashcardEntity
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.QuestionType
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.viewmodel.StudyHubViewModel

private enum class RevisionFilter(val labelBn: String) {
    WRONG_MCQ("ভুল হওয়া MCQ"),
    BOOKMARKED("বুকমার্ক প্রশ্ন"),
    FLASHCARDS("পুনরায় দেখার কার্ড")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionQuizScreen(
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenPractice: (Long) -> Unit
) {
    val subjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val chapters by viewModel.allChapters.collectAsStateWithLifecycle()
    val questions by viewModel.allPracticeQuestions.collectAsStateWithLifecycle()
    val flashcards by viewModel.allFlashcards.collectAsStateWithLifecycle()

    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val chapterMap = remember(chapters) { chapters.associateBy { it.id } }

    val wrongMcqs = remember(questions) {
        questions.filter { it.questionType == QuestionType.MCQ && it.needsRevision }
    }
    val bookmarkedQuestions = remember(questions) {
        questions.filter { it.isBookmarked }
    }
    val reviewFlashcards = remember(flashcards) {
        flashcards.filter { it.masteryLevel < 2 }
    }

    var selectedFilter by remember { mutableStateOf(RevisionFilter.WRONG_MCQ) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = {
                    Column {
                        Text(
                            text = "রিভিশন কুইজ মোড",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ভুল হওয়া MCQ, বুকমার্ক প্রশ্ন ও কার্ড অনুশীলন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "revision_summary_card") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "স্মার্ট রিভিশন ডেক (অফলাইন)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ভুল MCQ: ${toBanglaDigits(wrongMcqs.size)}টি • বুকমার্ক প্রশ্ন: ${toBanglaDigits(bookmarkedQuestions.size)}টি • বাকি কার্ড: ${toBanglaDigits(reviewFlashcards.size)}টি",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "revision_filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == RevisionFilter.WRONG_MCQ,
                            onClick = { selectedFilter = RevisionFilter.WRONG_MCQ },
                            leadingIcon = { Icon(Icons.Filled.ErrorOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${RevisionFilter.WRONG_MCQ.labelBn} (${toBanglaDigits(wrongMcqs.size)})") },
                            modifier = Modifier.testTag("revision_tab_wrong_mcq")
                        )
                        FilterChip(
                            selected = selectedFilter == RevisionFilter.BOOKMARKED,
                            onClick = { selectedFilter = RevisionFilter.BOOKMARKED },
                            leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${RevisionFilter.BOOKMARKED.labelBn} (${toBanglaDigits(bookmarkedQuestions.size)})") },
                            modifier = Modifier.testTag("revision_tab_bookmarked")
                        )
                        FilterChip(
                            selected = selectedFilter == RevisionFilter.FLASHCARDS,
                            onClick = { selectedFilter = RevisionFilter.FLASHCARDS },
                            leadingIcon = { Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${RevisionFilter.FLASHCARDS.labelBn} (${toBanglaDigits(reviewFlashcards.size)})") },
                            modifier = Modifier.testTag("revision_tab_flashcards")
                        )
                    }
                }

                when (selectedFilter) {
                    RevisionFilter.WRONG_MCQ -> {
                        if (wrongMcqs.isEmpty()) {
                            item(key = "wrong_mcq_empty") {
                                EmptyStateCard(
                                    icon = Icons.Filled.CheckCircle,
                                    title = "দারুণ! কোনো ভুল MCQ জমে নেই",
                                    subtitle = "অধ্যায় প্র্যাকটিস করার সময় কোনো MCQ ভুল হলে রিভিশনের জন্য এখানে জমা থাকবে।"
                                )
                            }
                        } else {
                            items(wrongMcqs, key = { "rev_wrong_${it.id}" }) { q ->
                                val ch = chapterMap[q.chapterId]
                                val sub = ch?.let { subjectMap[it.subjectId] }
                                val contextLabel = if (ch != null && sub != null) {
                                    "${sub.nameBn} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}"
                                } else "অধ্যায়"
                                RevisionQuestionCard(
                                    question = q,
                                    contextLabel = contextLabel,
                                    onAnswerChecked = { isCorrect ->
                                        viewModel.markPracticeQuestionNeedsRevision(q.id, !isCorrect)
                                    },
                                    onToggleBookmark = {
                                        viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked)
                                    },
                                    onMarkResolved = {
                                        viewModel.markPracticeQuestionNeedsRevision(q.id, false)
                                    },
                                    onOpenChapterPractice = { onOpenPractice(q.chapterId) }
                                )
                            }
                        }
                    }

                    RevisionFilter.BOOKMARKED -> {
                        if (bookmarkedQuestions.isEmpty()) {
                            item(key = "bookmarked_q_empty") {
                                EmptyStateCard(
                                    icon = Icons.Filled.Bookmark,
                                    title = "কোনো বুকমার্ক করা প্রশ্ন নেই",
                                    subtitle = "অধ্যায় প্র্যাকটিসে যেকোনো গুরুত্বপূর্ণ CQ বা MCQ-তে বুকমার্ক দিলে এখানে দ্রুত রিভিশন করতে পারবেন।"
                                )
                            }
                        } else {
                            items(bookmarkedQuestions, key = { "rev_bm_${it.id}" }) { q ->
                                val ch = chapterMap[q.chapterId]
                                val sub = ch?.let { subjectMap[it.subjectId] }
                                val contextLabel = if (ch != null && sub != null) {
                                    "${sub.nameBn} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}"
                                } else "অধ্যায়"
                                RevisionQuestionCard(
                                    question = q,
                                    contextLabel = contextLabel,
                                    onAnswerChecked = { isCorrect ->
                                        if (q.questionType == QuestionType.MCQ) {
                                            viewModel.markPracticeQuestionNeedsRevision(q.id, !isCorrect)
                                        } else {
                                            viewModel.recordStudyActivityToday()
                                        }
                                    },
                                    onToggleBookmark = {
                                        viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked)
                                    },
                                    onMarkResolved = null,
                                    onOpenChapterPractice = { onOpenPractice(q.chapterId) }
                                )
                            }
                        }
                    }

                    RevisionFilter.FLASHCARDS -> {
                        if (reviewFlashcards.isEmpty()) {
                            item(key = "rev_cards_empty") {
                                EmptyStateCard(
                                    icon = Icons.Filled.Style,
                                    title = "সব ফ্ল্যাশকার্ড আয়ত্ত হয়েছে!",
                                    subtitle = "নতুন ফ্ল্যাশকার্ড যোগ করলে বা 'পুনরায় দেখব' চিহ্নিত করলে এখানে দেখাবে।"
                                )
                            }
                        } else {
                            items(reviewFlashcards, key = { "rev_fc_${it.id}" }) { card ->
                                val ch = chapterMap[card.chapterId]
                                val sub = ch?.let { subjectMap[it.subjectId] }
                                val contextLabel = if (ch != null && sub != null) {
                                    "${sub.nameBn} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}"
                                } else "অধ্যায়"
                                RevisionFlashcardRow(
                                    card = card,
                                    contextLabel = contextLabel,
                                    onMarkMastered = { viewModel.updateFlashcardMastery(card.id, 2) },
                                    onOpenPractice = { onOpenPractice(card.chapterId) }
                                )
                            }
                        }
                    }
                }

                item(key = "revision_bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun RevisionQuestionCard(
    question: PracticeQuestionEntity,
    contextLabel: String,
    onAnswerChecked: (isCorrect: Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onMarkResolved: (() -> Unit)?,
    onOpenChapterPractice: () -> Unit
) {
    var selectedOption by remember(question.id) { mutableStateOf<String?>(null) }
    var showCqAnswer by remember(question.id) { mutableStateOf(false) }
    val normalizedCorrect = question.correctAnswer.trim().uppercase().take(1)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(spring()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${question.questionType} • $contextLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleBookmark, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (question.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "বুকমার্ক",
                        tint = if (question.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (question.questionType == QuestionType.MCQ) {
                listOf(
                    "A" to "ক) ${question.optionA}",
                    "B" to "খ) ${question.optionB}",
                    "C" to "গ) ${question.optionC}",
                    "D" to "ঘ) ${question.optionD}"
                ).forEach { (key, label) ->
                    val isSelected = selectedOption == key
                    val isCorrect = key == normalizedCorrect
                    val bgColor = when {
                        selectedOption == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        isCorrect -> MaterialTheme.colorScheme.primaryContainer
                        isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                selectedOption = key
                                onAnswerChecked(isCorrect)
                            },
                        shape = MaterialTheme.shapes.small,
                        color = bgColor,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (selectedOption != null && (isCorrect || isSelected)) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Filled.Check else Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedOption != null && question.explanationText.isNotBlank()) {
                    Text(
                        text = question.explanationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                OutlinedButton(
                    onClick = {
                        showCqAnswer = !showCqAnswer
                        if (showCqAnswer) onAnswerChecked(true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (showCqAnswer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showCqAnswer) "সমাধান লুকান" else "সমাধান নির্দেশিকা দেখুন")
                }
                if (showCqAnswer) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = question.explanationText.ifBlank { "মূল বইয়ের সাথে মিলিয়ে অনুশীলন করুন।" },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChapterPractice,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("অধ্যায় খুলুন")
                }
                if (onMarkResolved != null) {
                    Button(
                        onClick = onMarkResolved,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("আয়ত্ত হয়েছে")
                    }
                }
            }
        }
    }
}

@Composable
private fun RevisionFlashcardRow(
    card: FlashcardEntity,
    contextLabel: String,
    onMarkMastered: () -> Unit,
    onOpenPractice: () -> Unit
) {
    var flipped by remember(card.id) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable { flipped = !flipped },
        shape = MaterialTheme.shapes.large,
        color = if (flipped) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(spring()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "$contextLabel • ${if (flipped) "উত্তর" else "প্রশ্ন (ট্যাপ করুন)"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (flipped) card.backText else card.frontText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onOpenPractice, modifier = Modifier.weight(1f)) {
                    Text("অধ্যায় দেখুন")
                }
                Button(onClick = onMarkMastered, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("মনে আছে")
                }
            }
        }
    }
}
