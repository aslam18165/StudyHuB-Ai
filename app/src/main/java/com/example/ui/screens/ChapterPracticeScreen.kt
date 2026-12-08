package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.QuestionType
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.components.AuthErrorBanner
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterListSkeleton
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.StudyInfoDialog
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudyTextMerge

private enum class PracticeQuestionFilter(val labelBn: String) {
    ALL("সবগুলো"),
    MCQ("MCQ"),
    CQ("CQ / সৃজনশীল"),
}

@Composable
fun ChapterPracticeScreen(
    chapterId: Long,
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenRevisionQuiz: (Long, Long) -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val details = remember(uiState.chapters, uiState.subjects, uiState.topics, chapterId) {
        viewModel.getChapterDetails(chapterId)
    }
    val flashcards = remember(uiState.flashcards, chapterId) {
        uiState.flashcards.filter { it.chapterId == chapterId }
    }
    val questions = remember(uiState.practiceQuestions, chapterId) {
        uiState.practiceQuestions.filter { it.chapterId == chapterId }
    }

    var activeMode by remember { mutableIntStateOf(0) } // 0 = Flashcards, 1 = Questions
    var questionFilter by remember { mutableStateOf(PracticeQuestionFilter.ALL) }
    val mcqAnswers = remember { mutableStateMapOf<Long, String>() }

    var showAddFlashcard by remember { mutableStateOf(false) }
    var showAddQuestion by remember { mutableStateOf(false) }
    var flashcardToDeleteId by remember { mutableStateOf<Long?>(null) }
    var questionToDeleteId by remember { mutableStateOf<Long?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val filteredQuestions = remember(questions, questionFilter) {
        when (questionFilter) {
            PracticeQuestionFilter.ALL -> questions
            PracticeQuestionFilter.MCQ -> questions.filter { it.questionType == QuestionType.MCQ }
            PracticeQuestionFilter.CQ -> questions.filter { it.questionType == QuestionType.CQ }
        }
    }

    val flashcardDraftState = remember(uiState.flashcardDraftState, chapterId) {
        if (uiState.flashcardDraftState.targetId == chapterId) uiState.flashcardDraftState.state else AiTaskState.Idle
    }
    val practiceDraftState = remember(uiState.practiceDraftState, chapterId) {
        if (uiState.practiceDraftState.targetId == chapterId) uiState.practiceDraftState.state else AiTaskState.Idle
    }
    val textMerge = LocalStudyTextMerge.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("chapter_practice_screen"),
    ) {
        item(key = "practice_header", contentType = "header") {
            StudyModernTopBar(
                title = "অধ্যায় অনুশীলন ও কুইজ",
                subtitle = details?.let {
                    "অধ্যায় ${GuidanceEngine.toBanglaDigits(it.chapter.chapterNumber)}: ${it.chapter.titleBn}"
                },
                leading = { BackNavigationButton(onClick = onBack) },
                trailing = { InfoIconButton(onClick = { showInfoDialog = true }) },
            )
        }

        if (!uiState.isSeeded && details == null) {
            item(key = "practice_skeleton", contentType = "skeleton") {
                ChapterListSkeleton()
            }
        } else if (details == null) {
            item(key = "practice_missing", contentType = "empty") {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "অধ্যায়টি পাওয়া যায়নি",
                    subtitle = "দয়া করে পূর্ববর্তী স্ক্রিনে ফিরে যান।",
                )
            }
        } else {
            item(key = "practice_mode_and_ai", contentType = "mode_ai") {
                val practiceSugState = uiState.suggestionStateFor(AiSuggestionSurface.PRACTICE, scopeId = chapterId)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudySegmentedPillBar(
                        items = listOf(0, 1),
                        selectedItem = activeMode,
                        labelProvider = { idx ->
                            if (idx == 0) {
                                "ফ্ল্যাশকার্ড (${GuidanceEngine.toBanglaDigits(flashcards.size)})"
                            } else {
                                "MCQ ও CQ (${GuidanceEngine.toBanglaDigits(questions.size)})"
                            }
                        },
                        onSelect = { activeMode = it },
                        testTagProvider = { idx ->
                            if (idx == 0) "practice_tab_flashcards" else "practice_tab_questions"
                        },
                    )
                    StudyGlassCard(cornerRadius = 20.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "অনুশীলন কার্ড ও প্রশ্নের ঘাটতি যাচাই করুন",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            AiSuggestionButton(
                                label = "AI Suggestion",
                                isLoading = practiceSugState is AiTaskState.Loading,
                                onClick = {
                                    viewModel.requestContextualAiSuggestions(
                                        surface = AiSuggestionSurface.PRACTICE,
                                        scopeId = chapterId,
                                    )
                                },
                                testTag = "chapter_practice_ai_suggestion_button",
                            )
                        }
                    }
                    AiSuggestionPreviewCard(
                        state = practiceSugState,
                        onRefresh = {
                            viewModel.requestContextualAiSuggestions(
                                surface = AiSuggestionSurface.PRACTICE,
                                scopeId = chapterId,
                                forceRefresh = true,
                            )
                        },
                        onDismiss = {
                            viewModel.dismissContextualAiSuggestions(AiSuggestionSurface.PRACTICE)
                        },
                        onApplyItem = { item ->
                            viewModel.applyContextualAiSuggestion(AiSuggestionSurface.PRACTICE, item)
                        },
                        testTagPrefix = "chapter_practice",
                    )
                }
            }

            if (activeMode == 0) {
                item(key = "flashcard_actions", contentType = "actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showAddFlashcard = true },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("add_flashcard_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("নতুন কার্ড")
                        }
                        Button(
                            onClick = {
                                if (uiState.aiModeStatus.isAiActive) {
                                    viewModel.requestFlashcardDrafts(details, false)
                                } else {
                                    onOpenAiSettings()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("generate_ai_flashcards_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (uiState.aiModeStatus.isAiActive) "AI ফ্ল্যাশকার্ড" else "AI সক্রিয় করুন")
                        }
                    }
                }
                if (!uiState.authError.isNullOrBlank()) {
                    item(key = "auth_error_banner", contentType = "error_banner") {
                        AuthErrorBanner(
                            errorMessage = uiState.authError,
                            onDismiss = { viewModel.clearAuthError() },
                        )
                    }
                }

                when (flashcardDraftState) {
                    is AiTaskState.Loading -> {
                        item(key = "flashcard_ai_loading", contentType = "loading") {
                            AiSuggestionSkeleton(rowCount = 3)
                        }
                    }
                    is AiTaskState.Error -> {
                        item(key = "flashcard_ai_error", contentType = "error") {
                            StudyGlassCard(baseColor = MaterialTheme.colorScheme.errorContainer) {
                                Text(
                                    text = flashcardDraftState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        item(key = "flashcard_ai_drafts", contentType = "ai_drafts") {
                            val hasSelectedDraft = remember(flashcardDraftState.data) {
                                flashcardDraftState.data.any { it.isSelected }
                            }
                            StudyGlassCard(
                                cornerRadius = 22.dp,
                                elevatedDepth = true,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
                                    modifier = Modifier.padding(textMerge.cardPadding),
                                ) {
                                    Text(
                                        text = "AI ফ্ল্যাশকার্ড খসড়া — সংরক্ষণ করতে টিক দিন:",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    flashcardDraftState.data.forEach { d ->
                                        val rowShape = RoundedCornerShape(14.dp)
                                        Surface(
                                            shape = rowShape,
                                            color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .studyInteractiveSurface(
                                                    shape = rowShape,
                                                    onClick = { viewModel.toggleFlashcardDraftSelection(chapterId, d.id) },
                                                ),
                                        ) {
                                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(10.dp)) {
                                                Checkbox(
                                                    checked = d.isSelected,
                                                    onCheckedChange = { viewModel.toggleFlashcardDraftSelection(chapterId, d.id) },
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(d.frontText, style = MaterialTheme.typography.labelLarge)
                                                    Text(d.backText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { viewModel.clearFlashcardDrafts() },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Text("বাতিল")
                                        }
                                        Button(
                                            enabled = hasSelectedDraft,
                                            onClick = { viewModel.approveFlashcardDrafts(chapterId) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .pressScaleFeedback(enabled = hasSelectedDraft),
                                        ) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("সংরক্ষণ করুন")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is AiTaskState.Idle -> Unit
                }

                if (flashcards.isEmpty()) {
                    item(key = "flashcards_empty", contentType = "empty") {
                        EmptyStateCard(
                            icon = Icons.Outlined.Layers,
                            title = "কোনো ফ্ল্যাশকার্ড নেই",
                            subtitle = "'নতুন কার্ড' অথবা 'AI ফ্ল্যাশকার্ড' বাটনে ট্যাপ করে অনুশীলন শুরু করুন।",
                        )
                    }
                } else {
                    items(
                        items = flashcards,
                        key = { it.id },
                        contentType = { "flashcard" },
                    ) { card ->
                        FlippableFlashcardCard(
                            card = card,
                            onMastery = { level -> viewModel.updateFlashcardMastery(card.id, level) },
                            onDelete = { flashcardToDeleteId = card.id },
                        )
                    }
                }
            } else {
                item(key = "question_actions", contentType = "actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PracticeQuestionFilter.entries.forEach { filter ->
                                SelectableChoiceChip(
                                    label = filter.labelBn,
                                    selected = questionFilter == filter,
                                    onClick = { questionFilter = filter },
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showAddQuestion = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("প্রশ্ন যোগ")
                            }
                            Button(
                                onClick = { onOpenRevisionQuiz(details.subject.id, chapterId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("কুইজ শুরু")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    if (uiState.aiModeStatus.isAiActive) {
                                        viewModel.requestPracticeDrafts(details, QuestionType.MCQ, false)
                                    } else {
                                        onOpenAiSettings()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI MCQ খসড়া")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (uiState.aiModeStatus.isAiActive) {
                                        viewModel.requestPracticeDrafts(details, QuestionType.CQ, false)
                                    } else {
                                        onOpenAiSettings()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI CQ খসড়া")
                            }
                        }
                    }
                }

                when (practiceDraftState) {
                    is AiTaskState.Loading -> {
                        item(key = "question_ai_loading", contentType = "loading") {
                            AiSuggestionSkeleton(rowCount = 3)
                        }
                    }
                    is AiTaskState.Error -> {
                        item(key = "question_ai_error", contentType = "error") {
                            StudyGlassCard(baseColor = MaterialTheme.colorScheme.errorContainer) {
                                Text(
                                    text = practiceDraftState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        item(key = "question_ai_drafts", contentType = "ai_drafts") {
                            val hasSelectedDraft = remember(practiceDraftState.data) {
                                practiceDraftState.data.any { it.isSelected }
                            }
                            StudyGlassCard(
                                cornerRadius = 22.dp,
                                elevatedDepth = true,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
                                    modifier = Modifier.padding(textMerge.cardPadding),
                                ) {
                                    Text(
                                        text = "AI প্রশ্ন খসড়া — সেভ করতে টিক দিন:",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    practiceDraftState.data.forEach { d ->
                                        val rowShape = RoundedCornerShape(14.dp)
                                        Surface(
                                            shape = rowShape,
                                            color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .studyInteractiveSurface(
                                                    shape = rowShape,
                                                    onClick = { viewModel.togglePracticeDraftSelection(chapterId, d.id) },
                                                ),
                                        ) {
                                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(10.dp)) {
                                                Checkbox(
                                                    checked = d.isSelected,
                                                    onCheckedChange = { viewModel.togglePracticeDraftSelection(chapterId, d.id) },
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(d.promptText, style = MaterialTheme.typography.labelLarge)
                                                    if (d.questionType == QuestionType.MCQ) {
                                                        Text(
                                                            text = "সঠিক: ${d.correctAnswer} | ${d.explanationText}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    } else if (d.correctAnswer.isNotBlank()) {
                                                        Text(
                                                            text = d.correctAnswer,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { viewModel.clearPracticeDrafts() },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Text("বাতিল")
                                        }
                                        Button(
                                            enabled = hasSelectedDraft,
                                            onClick = { viewModel.approvePracticeDrafts(chapterId) },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Text("অনুমোদন ও সেভ")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is AiTaskState.Idle -> Unit
                }

                if (filteredQuestions.isEmpty()) {
                    item(key = "questions_empty", contentType = "empty") {
                        EmptyStateCard(
                            icon = Icons.Outlined.Quiz,
                            title = "কোনো প্রশ্ন যোগ করা নেই",
                            subtitle = "'প্রশ্ন যোগ' বাটনে চাপ দিয়ে নিজে প্রশ্ন যুক্ত করুন অথবা AI খসড়া তৈরি করুন।",
                        )
                    }
                } else {
                    items(
                        items = filteredQuestions,
                        key = { it.id },
                        contentType = { if (it.questionType == QuestionType.MCQ) "mcq_card" else "cq_card" },
                    ) { q ->
                        if (q.questionType == QuestionType.MCQ) {
                            PracticeMcqCard(
                                question = q,
                                selectedOption = mcqAnswers[q.id],
                                onSelectOption = { letter ->
                                    if (mcqAnswers[q.id] == null) {
                                        mcqAnswers[q.id] = letter
                                        val isCorrect = letter.equals(q.correctAnswer.trim(), ignoreCase = true)
                                        viewModel.markPracticeQuestionNeedsRevision(q.id, !isCorrect, recordActivity = true)
                                    }
                                },
                                onToggleBookmark = { viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked) },
                                onToggleRevision = { viewModel.markPracticeQuestionNeedsRevision(q.id, !q.needsRevision) },
                                onDelete = { questionToDeleteId = q.id },
                            )
                        } else {
                            PracticeCqCard(
                                question = q,
                                onToggleBookmark = { viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked) },
                                onToggleRevision = { viewModel.markPracticeQuestionNeedsRevision(q.id, !q.needsRevision) },
                                onDelete = { questionToDeleteId = q.id },
                            )
                        }
                    }
                }
            }
        }
    }

    AddFlashcardDialog(
        open = showAddFlashcard,
        onDismiss = { showAddFlashcard = false },
        onConfirm = { front, back ->
            viewModel.addFlashcard(chapterId, front, back)
            showAddFlashcard = false
        },
    )

    AddPracticeQuestionDialog(
        open = showAddQuestion,
        onDismiss = { showAddQuestion = false },
        onConfirm = { type, prompt, a, b, c, d, correct, exp ->
            viewModel.addPracticeQuestion(chapterId, type, prompt, a, b, c, d, correct, exp)
            showAddQuestion = false
        },
    )

    ConfirmDestructiveDialog(
        open = flashcardToDeleteId != null,
        title = "ফ্ল্যাশকার্ড মুছে ফেলবেন?",
        message = "এই ফ্ল্যাশকার্ডটি স্থায়ীভাবে মুছে যাবে।",
        confirmLabel = "মুছে ফেলুন",
        onDismiss = { flashcardToDeleteId = null },
        onConfirm = {
            flashcardToDeleteId?.let { viewModel.deleteFlashcard(it) }
            flashcardToDeleteId = null
        },
    )

    ConfirmDestructiveDialog(
        open = questionToDeleteId != null,
        title = "প্রশ্ন মুছে ফেলবেন?",
        message = "এই অনুশীলন প্রশ্নটি স্থায়ীভাবে মুছে যাবে।",
        confirmLabel = "মুছে ফেলুন",
        onDismiss = { questionToDeleteId = null },
        onConfirm = {
            questionToDeleteId?.let { viewModel.deletePracticeQuestion(it) }
            questionToDeleteId = null
        },
    )

    StudyInfoDialog(
        open = showInfoDialog,
        title = "অধ্যায় অনুশীলন গাইড",
        items = listOf(
            "ফ্ল্যাশকার্ড" to "কার্ডে ট্যাপ করে উত্তর দেখুন এবং 'মনে আছে' বা 'পুনরায় দেখব' দিয়ে আয়ত্তের অবস্থা সেট করুন।",
            "MCQ ও সৃজনশীল" to "ভুল উত্তর দিলে প্রশ্নটি স্বয়ংক্রিয়ভাবে 'রিভিশন' তালিকায় যুক্ত হয়ে যাবে।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}
