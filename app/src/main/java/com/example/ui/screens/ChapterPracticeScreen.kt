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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FlashcardEntity
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.QuestionType
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterPracticeScreen(
    chapterId: Long,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val details by viewModel.observeChapterDetails(chapterId).collectAsStateWithLifecycle(initialValue = null)
    val flashcards by viewModel.observeFlashcardsForChapter(chapterId).collectAsStateWithLifecycle(initialValue = emptyList())
    val practiceQuestions by viewModel.observePracticeQuestionsForChapter(chapterId).collectAsStateWithLifecycle(initialValue = emptyList())
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val flashcardDraftScoped by viewModel.flashcardDraftState.collectAsStateWithLifecycle()
    val practiceDraftScoped by viewModel.practiceDraftState.collectAsStateWithLifecycle()

    val flashcardDraftState = flashcardDraftScoped.stateFor(chapterId)
    val practiceDraftState = practiceDraftScoped.stateFor(chapterId)
    val isAiReady = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Flashcards, 1 = CQ/MCQ
    var questionFilter by remember { mutableStateOf("ALL") } // ALL, MCQ, CQ
    var showAddFlashcardDialog by remember { mutableStateOf(false) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }

    val filteredQuestions = remember(practiceQuestions, questionFilter) {
        when (questionFilter) {
            QuestionType.MCQ -> practiceQuestions.filter { it.questionType == QuestionType.MCQ }
            QuestionType.CQ -> practiceQuestions.filter { it.questionType == QuestionType.CQ }
            else -> practiceQuestions
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = {
                    Column {
                        Text(
                            text = "রিভিশন ও প্র্যাকটিস",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        details?.let {
                            Text(
                                text = "${it.subject.nameBn} • অধ্যায় ${toBanglaDigits(it.chapter.chapterNumber)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val d = details
        if (d == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mode Selector
                item(key = "practice_tabs") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            leadingIcon = { Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("ফ্ল্যাশকার্ড (${toBanglaDigits(flashcards.size)})") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_tab_flashcards")
                        )
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            leadingIcon = { Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("CQ ও MCQ (${toBanglaDigits(practiceQuestions.size)})") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("practice_tab_questions")
                        )
                    }
                }

                if (selectedTab == 0) {
                    val masteredCount = flashcards.count { it.masteryLevel >= 2 }
                    item(key = "flashcard_controls") {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "মোট কার্ড: ${toBanglaDigits(flashcards.size)}টি • মনে আছে: ${toBanglaDigits(masteredCount)}টি",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showAddFlashcardDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("add_flashcard_button")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("কার্ড যোগ")
                                    }
                                    if (isAiReady) {
                                        OutlinedButton(
                                            onClick = { viewModel.requestFlashcardDrafts(d) },
                                            enabled = flashcardDraftState !is AiTaskState.Loading,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("ai_flashcards_button")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("AI কার্ড খসড়া")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onOpenApiKeySettings,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("API কী সেট")
                                        }
                                    }
                                }

                                when (flashcardDraftState) {
                                    is AiTaskState.Loading -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Text("AI ফ্ল্যাশকার্ড খসড়া তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    is AiTaskState.Error -> {
                                        Text(
                                            text = flashcardDraftState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    is AiTaskState.Success -> {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = "অযাচাইকৃত AI খসড়া — সংরক্ষণের আগে বাছাই করুন:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        flashcardDraftState.data.forEach { draft ->
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Checkbox(
                                                        checked = draft.isSelected,
                                                        onCheckedChange = {
                                                            viewModel.toggleFlashcardDraftSelection(chapterId, draft.id)
                                                        }
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = draft.frontText,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = draft.backText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { viewModel.clearFlashcardDrafts() },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("বাতিল")
                                            }
                                            Button(
                                                onClick = { viewModel.approveFlashcardDrafts(chapterId) },
                                                enabled = flashcardDraftState.data.any { it.isSelected },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("approve_flashcard_drafts_button")
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("অনুমোদন ও সংরক্ষণ")
                                            }
                                        }
                                    }
                                    AiTaskState.Idle -> Unit
                                }
                            }
                        }
                    }

                    if (flashcards.isEmpty()) {
                        item(key = "flashcards_empty") {
                            EmptyStateCard(
                                icon = Icons.Filled.Style,
                                title = "কোনো ফ্ল্যাশকার্ড নেই",
                                subtitle = "'কার্ড যোগ' বোতাম থেকে নিজে গুরুত্বপূর্ণ সংজ্ঞা/সূত্র যোগ করুন অথবা AI খসড়া ব্যবহার করুন।"
                            )
                        }
                    } else {
                        item(key = "flashcards_list_header") {
                            SectionHeaderRow(
                                icon = Icons.Filled.Flip,
                                title = "কার্ডে ট্যাপ করে উত্তর দেখুন",
                                badgeText = "${toBanglaDigits(flashcards.size)}টি"
                            )
                        }
                        items(flashcards, key = { "fc_${it.id}" }) { card ->
                            FlashcardFlipCard(
                                card = card,
                                onMarkMastered = { viewModel.updateFlashcardMastery(card.id, 2) },
                                onMarkReviewAgain = { viewModel.updateFlashcardMastery(card.id, 1) },
                                onDelete = { viewModel.deleteFlashcard(card.id) }
                            )
                        }
                    }
                } else {
                    item(key = "practice_controls") {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "ALL" to "সবগুলো",
                                        QuestionType.MCQ to "বহুনির্বাচনি (MCQ)",
                                        QuestionType.CQ to "সৃজনশীল (CQ)"
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = questionFilter == key,
                                            onClick = { questionFilter = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showAddQuestionDialog = true },
                                        modifier = Modifier.testTag("add_practice_question_button")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("নিজে যোগ করুন")
                                    }
                                    if (isAiReady) {
                                        OutlinedButton(
                                            onClick = { viewModel.requestPracticeDrafts(d, QuestionType.MCQ) },
                                            enabled = practiceDraftState !is AiTaskState.Loading,
                                            modifier = Modifier.testTag("ai_mcq_button")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("AI MCQ")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.requestPracticeDrafts(d, QuestionType.CQ) },
                                            enabled = practiceDraftState !is AiTaskState.Loading,
                                            modifier = Modifier.testTag("ai_cq_button")
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("AI CQ")
                                        }
                                    } else {
                                        OutlinedButton(onClick = onOpenApiKeySettings) {
                                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("API কী সেট")
                                        }
                                    }
                                }

                                when (practiceDraftState) {
                                    is AiTaskState.Loading -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Text("AI প্র্যাকটিস প্রশ্ন তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    is AiTaskState.Error -> {
                                        Text(
                                            text = practiceDraftState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    is AiTaskState.Success -> {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = "অযাচাইকৃত AI খসড়া প্রশ্ন — অনুমোদন করে সংরক্ষণ করুন:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        practiceDraftState.data.forEach { draft ->
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Checkbox(
                                                        checked = draft.isSelected,
                                                        onCheckedChange = {
                                                            viewModel.togglePracticeDraftSelection(chapterId, draft.id)
                                                        }
                                                    )
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Text(
                                                            text = "[${draft.questionType}] ${draft.promptText}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        if (draft.questionType == QuestionType.MCQ) {
                                                            Text(
                                                                text = "ক) ${draft.optionA}  খ) ${draft.optionB}\nগ) ${draft.optionC}  ঘ) ${draft.optionD}\nসঠিক উত্তর: ${draft.correctAnswer}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        } else if (draft.explanationText.isNotBlank()) {
                                                            Text(
                                                                text = draft.explanationText,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { viewModel.clearPracticeDrafts() },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("বাতিল")
                                            }
                                            Button(
                                                onClick = { viewModel.approvePracticeDrafts(chapterId) },
                                                enabled = practiceDraftState.data.any { it.isSelected },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("approve_practice_drafts_button")
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("অনুমোদন ও সংরক্ষণ")
                                            }
                                        }
                                    }
                                    AiTaskState.Idle -> Unit
                                }
                            }
                        }
                    }

                    if (filteredQuestions.isEmpty()) {
                        item(key = "questions_empty") {
                            EmptyStateCard(
                                icon = Icons.Filled.Quiz,
                                title = "কোনো প্র্যাকটিস প্রশ্ন নেই",
                                subtitle = "'নিজে যোগ করুন' অথবা AI CQ/MCQ অপশন থেকে প্র্যাকটিস প্রশ্ন তৈরি করুন।"
                            )
                        }
                    } else {
                        items(filteredQuestions, key = { "pq_${it.id}" }) { question ->
                            if (question.questionType == QuestionType.MCQ) {
                                McqPracticeCard(
                                    question = question,
                                    onAnswerEvaluated = { isCorrect ->
                                        viewModel.markPracticeQuestionNeedsRevision(
                                            questionId = question.id,
                                            needsRevision = !isCorrect,
                                            recordActivity = true
                                        )
                                    },
                                    onToggleBookmark = {
                                        viewModel.togglePracticeQuestionBookmark(question.id, !question.isBookmarked)
                                    },
                                    onDelete = { viewModel.deletePracticeQuestion(question.id) }
                                )
                            } else {
                                CqPracticeCard(
                                    question = question,
                                    onViewedSolution = { viewModel.recordStudyActivityToday() },
                                    onToggleBookmark = {
                                        viewModel.togglePracticeQuestionBookmark(question.id, !question.isBookmarked)
                                    },
                                    onDelete = { viewModel.deletePracticeQuestion(question.id) }
                                )
                            }
                        }
                    }
                }

                item(key = "practice_bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showAddFlashcardDialog) {
        AddFlashcardDialog(
            onDismiss = { showAddFlashcardDialog = false },
            onConfirm = { front, back ->
                viewModel.addFlashcard(chapterId, front, back)
                showAddFlashcardDialog = false
            }
        )
    }

    if (showAddQuestionDialog) {
        AddPracticeQuestionDialog(
            onDismiss = { showAddQuestionDialog = false },
            onConfirm = { type, prompt, a, b, c, dOpt, ans, exp ->
                viewModel.addPracticeQuestion(chapterId, type, prompt, a, b, c, dOpt, ans, exp)
                showAddQuestionDialog = false
            }
        )
    }
}

@Composable
private fun FlashcardFlipCard(
    card: FlashcardEntity,
    onMarkMastered: () -> Unit,
    onMarkReviewAgain: () -> Unit,
    onDelete: () -> Unit
) {
    var flipped by remember(card.id) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .clip(MaterialTheme.shapes.large)
            .clickable { flipped = !flipped }
            .testTag("flashcard_item_${card.id}"),
        shape = MaterialTheme.shapes.large,
        color = if (flipped) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.5.dp,
            color = if (card.masteryLevel >= 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (flipped) "উত্তর / ব্যাখ্যা" else "প্রশ্ন / বিষয় (ট্যাপ করুন)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VerificationBadge(status = card.verificationStatus)
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "কার্ড মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = if (flipped) card.backText else card.frontText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (flipped) FontWeight.Normal else FontWeight.SemiBold
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onMarkReviewAgain,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("পুনরায় দেখব")
                }
                Button(
                    onClick = onMarkMastered,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (card.masteryLevel >= 2) "আয়ত্ত হয়েছে" else "মনে আছে")
                }
            }
        }
    }
}

@Composable
private fun McqPracticeCard(
    question: PracticeQuestionEntity,
    onAnswerEvaluated: (isCorrect: Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit
) {
    var selectedOption by remember(question.id) { mutableStateOf<String?>(null) }
    val normalizedCorrect = question.correctAnswer.trim().uppercase().take(1)
    val options = listOf(
        "A" to "ক) ${question.optionA}",
        "B" to "খ) ${question.optionB}",
        "C" to "গ) ${question.optionC}",
        "D" to "ঘ) ${question.optionD}"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("mcq_card_${question.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (question.needsRevision) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "MCQ",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    VerificationBadge(status = question.verificationStatus)
                    if (question.needsRevision) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "রিভিশন",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("mcq_bookmark_${question.id}")
                    ) {
                        Icon(
                            imageVector = if (question.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "বুকমার্ক টগল",
                            tint = if (question.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "প্রশ্ন মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            options.forEach { (key, label) ->
                val isSelected = selectedOption == key
                val isCorrect = key == normalizedCorrect
                val containerColor = when {
                    selectedOption == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    isCorrect -> MaterialTheme.colorScheme.primaryContainer
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                }
                val borderColor = when {
                    selectedOption == null -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> MaterialTheme.colorScheme.primary
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            selectedOption = key
                            onAnswerEvaluated(key == normalizedCorrect)
                        },
                    shape = MaterialTheme.shapes.small,
                    color = containerColor,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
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

            if (selectedOption != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (selectedOption == normalizedCorrect) {
                                "সঠিক উত্তর!"
                            } else {
                                "সঠিক উত্তর: $normalizedCorrect"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedOption == normalizedCorrect) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        if (question.explanationText.isNotBlank()) {
                            Text(
                                text = question.explanationText,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CqPracticeCard(
    question: PracticeQuestionEntity,
    onViewedSolution: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit
) {
    var showAnswer by remember(question.id) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("cq_card_${question.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "সৃজনশীল (CQ)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    VerificationBadge(status = question.verificationStatus)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("cq_bookmark_${question.id}")
                    ) {
                        Icon(
                            imageVector = if (question.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "বুকমার্ক টগল",
                            tint = if (question.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "প্রশ্ন মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedButton(
                onClick = {
                    val next = !showAnswer
                    showAnswer = next
                    if (next) onViewedSolution()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (showAnswer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showAnswer) "সমাধান নির্দেশিকা লুকান" else "সমাধান নির্দেশিকা দেখুন")
            }

            if (showAnswer) {
                val solutionText = buildString {
                    if (question.correctAnswer.isNotBlank()) appendLine(question.correctAnswer)
                    if (question.explanationText.isNotBlank()) append(question.explanationText)
                }.trim()
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = solutionText.ifBlank { "নিজের বই ও নোটের সাথে মিলিয়ে ক, খ, গ, ঘ ধাপে উত্তর অনুশীলন করুন।" },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddFlashcardDialog(
    onDismiss: () -> Unit,
    onConfirm: (front: String, back: String) -> Unit
) {
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন ফ্ল্যাশকার্ড যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("প্রশ্ন / মূল ধারণা (সামনে)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_front_input")
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("উত্তর / সূত্র / ব্যাখ্যা (পিছনে)") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_back_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (front.isNotBlank() && back.isNotBlank()) {
                        onConfirm(front, back)
                    }
                },
                enabled = front.isNotBlank() && back.isNotBlank(),
                modifier = Modifier.testTag("save_flashcard_button")
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun AddPracticeQuestionDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        type: String,
        prompt: String,
        a: String,
        b: String,
        c: String,
        dOpt: String,
        ans: String,
        exp: String
    ) -> Unit
) {
    var qType by remember { mutableStateOf(QuestionType.MCQ) }
    var prompt by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctAns by remember { mutableStateOf("A") }
    var explanation by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন প্র্যাকটিস প্রশ্ন যোগ করুন") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = qType == QuestionType.MCQ,
                        onClick = { qType = QuestionType.MCQ },
                        label = { Text("MCQ") }
                    )
                    FilterChip(
                        selected = qType == QuestionType.CQ,
                        onClick = { qType = QuestionType.CQ },
                        label = { Text("সৃজনশীল (CQ)") }
                    )
                }

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = {
                        Text(
                            if (qType == QuestionType.MCQ) "প্রশ্ন লিখুন"
                            else "উদ্দীপক এবং ক, খ, গ, ঘ প্রশ্ন লিখুন"
                        )
                    },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("practice_prompt_input")
                )

                if (qType == QuestionType.MCQ) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("ক) বিকল্প A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("খ) বিকল্প B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("গ) বিকল্প C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("ঘ) বিকল্প D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A" to "ক", "B" to "খ", "C" to "গ", "D" to "ঘ").forEach { (key, bn) ->
                            FilterChip(
                                selected = correctAns == key,
                                onClick = { correctAns = key },
                                label = { Text(bn) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = {
                        Text(if (qType == QuestionType.MCQ) "ব্যাখ্যা (ঐচ্ছিক)" else "সমাধানের মূল পয়েন্টসমূহ")
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val canSave = if (qType == QuestionType.MCQ) {
                        prompt.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()
                    } else {
                        prompt.isNotBlank()
                    }
                    if (canSave) {
                        onConfirm(
                            qType,
                            prompt,
                            optA,
                            optB,
                            optC,
                            optD,
                            if (qType == QuestionType.MCQ) correctAns else "",
                            explanation
                        )
                    }
                },
                enabled = if (qType == QuestionType.MCQ) {
                    prompt.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()
                } else {
                    prompt.isNotBlank()
                },
                modifier = Modifier.testTag("save_practice_question_button")
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
