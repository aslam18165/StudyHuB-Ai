package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiTaskState
import com.example.domain.QuestionType
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.RevisionSkeleton
import com.example.ui.components.StudyInfoDialog
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.theme.LocalStudyTextMerge

private enum class RevisionTab(val labelBn: String) {
    QUIZ("অনুশীলন কুইজ"),
    WRONG("রিভিশন বাকি"),
    BOOKMARKED("বুকমার্ক"),
    CARDS("ফ্ল্যাশকার্ড"),
}

private enum class QuizScopeFilter(val labelBn: String) {
    ALL("সব MCQ"),
    REVISION_ONLY("শুধু রিভিশন"),
    BOOKMARKED_ONLY("শুধু বুকমার্ক"),
}

private enum class QuizSourceMode(val labelBn: String) {
    SAVED_BANK("সংরক্ষিত প্রশ্ন"),
    AI_LIVE("AI লাইভ কুইজ"),
}

@Composable
fun RevisionQuizScreen(
    initialSubjectId: Long?,
    initialChapterId: Long?,
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val textMerge = LocalStudyTextMerge.current
    var activeTab by remember { mutableStateOf(RevisionTab.QUIZ) }
    var quizSource by remember { mutableStateOf(QuizSourceMode.SAVED_BANK) }
    var selectedSubjectId by remember(initialSubjectId) {
        mutableStateOf(initialSubjectId?.takeIf { it > 0L })
    }
    var selectedChapterId by remember(initialChapterId) {
        mutableStateOf(initialChapterId?.takeIf { it > 0L })
    }
    var scopeFilter by remember { mutableStateOf(QuizScopeFilter.ALL) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<Long, String>() }

    var aiQuestionCount by remember { mutableIntStateOf(5) }
    var aiHintText by remember { mutableStateOf("") }
    var aiCurrentIndex by remember { mutableIntStateOf(0) }
    val aiSelectedAnswers = remember { mutableStateMapOf<String, String>() }
    var showInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.liveAiQuizState) {
        if (uiState.liveAiQuizState is AiTaskState.Loading) {
            aiCurrentIndex = 0
            aiSelectedAnswers.clear()
        }
    }

    val selectedSubject = remember(uiState.subjects, selectedSubjectId) {
        uiState.subjects.firstOrNull { it.id == selectedSubjectId }
    }
    val subjectChapters = remember(uiState.chapters, selectedSubjectId) {
        if (selectedSubjectId == null) emptyList()
        else viewModel.getChaptersForSubject(selectedSubjectId!!)
    }
    val selectedChapter = remember(subjectChapters, selectedChapterId) {
        subjectChapters.firstOrNull { it.id == selectedChapterId }
    }

    val scopeLabel = remember(selectedSubject, selectedChapter) {
        when {
            selectedSubject != null && selectedChapter != null ->
                "${selectedSubject.nameBn} • অধ্যায় ${GuidanceEngine.toBanglaDigits(selectedChapter.chapterNumber)}: ${selectedChapter.titleBn}"
            selectedSubject != null -> "${selectedSubject.nameBn} (${selectedSubject.paperLabel})"
            else -> "সব HSC ব্যবসায় শিক্ষা বিষয়"
        }
    }

    val saveTargetChapter = remember(selectedChapter, subjectChapters, uiState.chapters) {
        selectedChapter ?: subjectChapters.firstOrNull() ?: uiState.chapters.firstOrNull()
    }
    val saveTargetLabel = remember(saveTargetChapter, uiState.subjects) {
        saveTargetChapter?.let { ch ->
            val sub = uiState.subjects.firstOrNull { it.id == ch.subjectId }
            "${sub?.nameBn.orEmpty()} • অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}"
        }
    }

    val chapterIdsForFilter = remember(uiState.chapters, selectedSubjectId, selectedChapterId) {
        when {
            selectedChapterId != null -> setOf(selectedChapterId!!)
            selectedSubjectId != null -> uiState.chapters.filter { it.subjectId == selectedSubjectId }.map { it.id }.toSet()
            else -> null
        }
    }

    val scopedQuestions = remember(uiState.practiceQuestions, chapterIdsForFilter) {
        if (chapterIdsForFilter == null) uiState.practiceQuestions
        else uiState.practiceQuestions.filter { it.chapterId in chapterIdsForFilter }
    }

    val quizQuestions = remember(scopedQuestions, scopeFilter) {
        val mcqs = scopedQuestions.filter { it.questionType == QuestionType.MCQ }
        when (scopeFilter) {
            QuizScopeFilter.ALL -> mcqs
            QuizScopeFilter.REVISION_ONLY -> mcqs.filter { it.needsRevision }
            QuizScopeFilter.BOOKMARKED_ONLY -> mcqs.filter { it.isBookmarked }
        }
    }

    val wrongQuestions = remember(scopedQuestions) { scopedQuestions.filter { it.needsRevision } }
    val bookmarkedQuestions = remember(scopedQuestions) { scopedQuestions.filter { it.isBookmarked } }
    val scopedFlashcards = remember(uiState.flashcards, chapterIdsForFilter) {
        if (chapterIdsForFilter == null) uiState.flashcards
        else uiState.flashcards.filter { it.chapterId in chapterIdsForFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("revision_quiz_screen"),
    ) {
        item(key = "revision_quiz_header", contentType = "header") {
            StudyModernTopBar(
                title = "দৈনিক রিভিশন ও কুইজ",
                subtitle = scopeLabel,
                leading = { BackNavigationButton(onClick = onBack) },
                trailing = { InfoIconButton(onClick = { showInfoDialog = true }) },
            )
        }

        if (!uiState.isSeeded && uiState.chapters.isEmpty()) {
            item(key = "revision_quiz_skeleton", contentType = "skeleton") {
                RevisionSkeleton()
            }
        } else {
            item(key = "revision_quiz_stats", contentType = "summary_stats") {
                RevisionSummaryStatGrid(
                    totalQuestions = scopedQuestions.size,
                    revisionNeeded = wrongQuestions.size,
                    bookmarked = bookmarkedQuestions.size,
                    flashcardsCount = scopedFlashcards.size,
                )
            }

            item(key = "revision_quiz_tabs", contentType = "tab_bar") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = RevisionTab.entries,
                        key = { it.name },
                        contentType = { "rev_tab_chip" },
                    ) { tab ->
                        SelectableChoiceChip(
                            label = tab.labelBn,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            modifier = Modifier.testTag("revision_tab_${tab.name}"),
                        )
                    }
                }
            }

            item(key = "revision_quiz_selectors", contentType = "selectors") {
                QuizSubjectChapterSelectors(
                    subjects = uiState.subjects,
                    chapters = subjectChapters,
                    selectedSubjectId = selectedSubjectId,
                    selectedChapterId = selectedChapterId,
                    onSelectSubject = { id ->
                        selectedSubjectId = id
                        selectedChapterId = null
                        currentIndex = 0
                        viewModel.clearQuizWeaknessAnalysis()
                    },
                    onSelectChapter = { id ->
                        selectedChapterId = id
                        currentIndex = 0
                        viewModel.clearQuizWeaknessAnalysis()
                    },
                )
            }

            when (activeTab) {
                RevisionTab.QUIZ -> {
                    item(key = "quiz_source_toggle", contentType = "source_toggle") {
                        StudySegmentedPillBar(
                            items = QuizSourceMode.entries,
                            selectedItem = quizSource,
                            labelProvider = { it.labelBn },
                            onSelect = { mode ->
                                quizSource = mode
                                viewModel.clearQuizWeaknessAnalysis()
                            },
                            testTagProvider = { mode ->
                                if (mode == QuizSourceMode.SAVED_BANK) "quiz_source_saved" else "quiz_source_ai"
                            },
                        )
                    }

                    if (quizSource == QuizSourceMode.SAVED_BANK) {
                        item(key = "quiz_scope_filters", contentType = "filter_bar") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                QuizScopeFilter.entries.forEach { filter ->
                                    SelectableChoiceChip(
                                        label = filter.labelBn,
                                        selected = scopeFilter == filter,
                                        onClick = {
                                            scopeFilter = filter
                                            currentIndex = 0
                                            viewModel.clearQuizWeaknessAnalysis()
                                        },
                                    )
                                }
                            }
                        }
                        if (quizQuestions.isEmpty()) {
                            item(key = "quiz_saved_empty", contentType = "empty_card") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.Quiz,
                                        title = "এই ফিল্টারে কোনো সংরক্ষিত MCQ নেই",
                                        subtitle = "চাইলে এখনই বিষয় বা অধ্যায় অনুযায়ী AI দিয়ে ৫টি বা ১০টি MCQ লাইভ কুইজ তৈরি করতে পারেন।",
                                    )
                                    Button(
                                        onClick = { quizSource = QuizSourceMode.AI_LIVE },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .pressScaleFeedback()
                                            .testTag("switch_to_ai_quiz_cta"),
                                    ) {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("AI লাইভ কুইজ তৈরি করুন")
                                    }
                                }
                            }
                        } else {
                            item(key = "quiz_saved_runner", contentType = "quiz_runner") {
                                InteractiveQuizRunnerCard(
                                    questions = quizQuestions,
                                    currentIndex = currentIndex,
                                    selectedAnswers = selectedAnswers,
                                    onSelectIndex = { currentIndex = it },
                                    onAnswerQuestion = { q, letter ->
                                        if (selectedAnswers[q.id] == null) {
                                            selectedAnswers[q.id] = letter
                                            val isCorrect = letter.equals(q.correctAnswer.trim(), ignoreCase = true)
                                            viewModel.markPracticeQuestionNeedsRevision(q.id, !isCorrect, recordActivity = true)
                                        }
                                    },
                                    onToggleBookmark = { q ->
                                        viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked)
                                    },
                                    onRestartQuiz = {
                                        selectedAnswers.clear()
                                        currentIndex = 0
                                        viewModel.clearQuizWeaknessAnalysis()
                                    },
                                )
                            }

                            item(key = "quiz_saved_weakness", contentType = "quiz_analysis") {
                                val savedSummary by remember(quizQuestions) {
                                    derivedStateOf {
                                        val answered = quizQuestions.filter { selectedAnswers.containsKey(it.id) }
                                        val correctCount = answered.count { q ->
                                            selectedAnswers[q.id].equals(q.correctAnswer.trim(), ignoreCase = true)
                                        }
                                        val missed = answered.filter { q ->
                                            !selectedAnswers[q.id].equals(q.correctAnswer.trim(), ignoreCase = true)
                                        }.map { it.promptText to it.correctAnswer }
                                        Triple(answered.size, correctCount, missed)
                                    }
                                }

                                QuizWeaknessAnalysisCard(
                                    answeredCount = savedSummary.first,
                                    totalCount = quizQuestions.size,
                                    aiModeStatus = uiState.aiModeStatus,
                                    authActionBusy = uiState.authActionBusy,
                                    authError = uiState.authError,
                                    analysisState = uiState.quizAnalysisState,
                                    onRequestAnalysis = { force ->
                                        viewModel.requestQuizWeaknessAnalysis(
                                            scopeLabel = scopeLabel,
                                            totalCount = savedSummary.first,
                                            correctCount = savedSummary.second,
                                            missedItems = savedSummary.third,
                                            forceRefresh = force,
                                        )
                                    },
                                    onDismissAnalysis = { viewModel.clearQuizWeaknessAnalysis() },
                                    onSignIn = { viewModel.signInWithGoogle(context) },
                                    onDismissAuthError = { viewModel.clearAuthError() },
                                    onOpenAiSettings = onOpenAiSettings,
                                )
                            }
                        }
                    } else {
                        item(key = "quiz_ai_generator", contentType = "ai_quiz_generator") {
                            AiQuizGeneratorCard(
                                scopeLabel = scopeLabel,
                                selectedCount = aiQuestionCount,
                                hintText = aiHintText,
                                aiModeStatus = uiState.aiModeStatus,
                                authActionBusy = uiState.authActionBusy,
                                authError = uiState.authError,
                                liveQuizState = uiState.liveAiQuizState,
                                onSelectCount = { aiQuestionCount = it },
                                onHintChange = { aiHintText = it },
                                onGenerateQuiz = { force ->
                                    viewModel.requestLiveAiQuiz(
                                        subject = selectedSubject,
                                        chapter = selectedChapter,
                                        questionCount = aiQuestionCount,
                                        hint = aiHintText,
                                        forceRefresh = force,
                                    )
                                },
                                onSignIn = { viewModel.signInWithGoogle(context) },
                                onDismissAuthError = { viewModel.clearAuthError() },
                                onOpenAiSettings = onOpenAiSettings,
                            )
                        }

                        val liveState = uiState.liveAiQuizState
                        if (liveState is AiTaskState.Success && liveState.data.isNotEmpty()) {
                            val drafts = liveState.data

                            item(key = "quiz_ai_runner", contentType = "ai_quiz_runner") {
                                val wrongDraftIds by remember(drafts) {
                                    derivedStateOf {
                                        drafts.filter { d ->
                                            val ans = aiSelectedAnswers[d.id] ?: return@filter false
                                            !ans.equals(d.correctAnswer.trim(), ignoreCase = true)
                                        }.map { it.id }.toSet()
                                    }
                                }
                                LiveAiQuizRunnerCard(
                                    drafts = drafts,
                                    currentIndex = aiCurrentIndex,
                                    selectedAnswers = aiSelectedAnswers,
                                    savedDraftIds = uiState.savedLiveDraftIds,
                                    targetChapterLabel = saveTargetLabel,
                                    onSelectIndex = { aiCurrentIndex = it },
                                    onAnswerQuestion = { draft, letter ->
                                        if (aiSelectedAnswers[draft.id] == null) {
                                            aiSelectedAnswers[draft.id] = letter
                                            viewModel.recordStudyActivityToday()
                                        }
                                    },
                                    onSaveSingleDraft = { draft, isWrong ->
                                        saveTargetChapter?.let { ch ->
                                            viewModel.saveLiveQuizDraftsToBank(
                                                chapterId = ch.id,
                                                drafts = listOf(draft),
                                                wrongDraftIds = if (isWrong) setOf(draft.id) else emptySet(),
                                            )
                                        }
                                    },
                                    onSaveAllDrafts = {
                                        saveTargetChapter?.let { ch ->
                                            viewModel.saveLiveQuizDraftsToBank(
                                                chapterId = ch.id,
                                                drafts = drafts,
                                                wrongDraftIds = wrongDraftIds,
                                            )
                                        }
                                    },
                                    onSaveWrongDrafts = {
                                        saveTargetChapter?.let { ch ->
                                            val wrongOnly = drafts.filter { it.id in wrongDraftIds }
                                            viewModel.saveLiveQuizDraftsToBank(
                                                chapterId = ch.id,
                                                drafts = wrongOnly,
                                                wrongDraftIds = wrongDraftIds,
                                            )
                                        }
                                    },
                                    onRestartQuiz = {
                                        aiSelectedAnswers.clear()
                                        aiCurrentIndex = 0
                                        viewModel.clearQuizWeaknessAnalysis()
                                    },
                                )
                            }

                            item(key = "quiz_ai_weakness", contentType = "quiz_analysis") {
                                val liveSummary by remember(drafts) {
                                    derivedStateOf {
                                        val answered = drafts.filter { aiSelectedAnswers.containsKey(it.id) }
                                        val correctCount = answered.count { d ->
                                            aiSelectedAnswers[d.id].equals(d.correctAnswer.trim(), ignoreCase = true)
                                        }
                                        val missed = answered.filter { d ->
                                            !aiSelectedAnswers[d.id].equals(d.correctAnswer.trim(), ignoreCase = true)
                                        }.map { it.promptText to it.correctAnswer }
                                        Triple(answered.size, correctCount, missed)
                                    }
                                }
                                QuizWeaknessAnalysisCard(
                                    answeredCount = liveSummary.first,
                                    totalCount = drafts.size,
                                    aiModeStatus = uiState.aiModeStatus,
                                    authActionBusy = uiState.authActionBusy,
                                    authError = uiState.authError,
                                    analysisState = uiState.quizAnalysisState,
                                    onRequestAnalysis = { force ->
                                        viewModel.requestQuizWeaknessAnalysis(
                                            scopeLabel = scopeLabel,
                                            totalCount = liveSummary.first,
                                            correctCount = liveSummary.second,
                                            missedItems = liveSummary.third,
                                            forceRefresh = force,
                                        )
                                    },
                                    onDismissAnalysis = { viewModel.clearQuizWeaknessAnalysis() },
                                    onSignIn = { viewModel.signInWithGoogle(context) },
                                    onDismissAuthError = { viewModel.clearAuthError() },
                                    onOpenAiSettings = onOpenAiSettings,
                                )
                            }
                        }
                    }
                }
                RevisionTab.WRONG -> {
                    if (wrongQuestions.isEmpty()) {
                        item(key = "quiz_wrong_empty", contentType = "empty_card") {
                            EmptyStateCard(
                                icon = Icons.Outlined.CheckCircle,
                                title = "কোনো ভুল বা রিভিশন বাকি প্রশ্ন নেই",
                                subtitle = "কুইজে ভুল উত্তর দিলে বা প্রশ্ন 'রিভিশনে রাখুন' চিহ্নিত করলে এখানে দেখাবে।",
                            )
                        }
                    } else {
                        items(wrongQuestions, key = { it.id }, contentType = { "wrong_question_card" }) { q ->
                            if (q.questionType == QuestionType.MCQ) {
                                PracticeMcqCard(
                                    question = q,
                                    selectedOption = selectedAnswers[q.id],
                                    onSelectOption = { letter ->
                                        selectedAnswers[q.id] = letter
                                        val isCorrect = letter.equals(q.correctAnswer.trim(), ignoreCase = true)
                                        viewModel.markPracticeQuestionNeedsRevision(q.id, !isCorrect, recordActivity = true)
                                    },
                                    onToggleBookmark = { viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked) },
                                    onToggleRevision = { viewModel.markPracticeQuestionNeedsRevision(q.id, false) },
                                    onDelete = { viewModel.deletePracticeQuestion(q.id) },
                                )
                            } else {
                                PracticeCqCard(
                                    question = q,
                                    onToggleBookmark = { viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked) },
                                    onToggleRevision = { viewModel.markPracticeQuestionNeedsRevision(q.id, false) },
                                    onDelete = { viewModel.deletePracticeQuestion(q.id) },
                                )
                            }
                        }
                    }
                }
                RevisionTab.BOOKMARKED -> {
                    if (bookmarkedQuestions.isEmpty()) {
                        item(key = "quiz_bookmarked_empty", contentType = "empty_card") {
                            EmptyStateCard(
                                icon = Icons.Outlined.BookmarkBorder,
                                title = "কোনো বুকমার্ক করা প্রশ্ন নেই",
                                subtitle = "গুরুত্বপূর্ণ MCQ বা CQ বুকমার্ক করে রাখলে দ্রুত রিভিশন করতে পারবেন।",
                            )
                        }
                    } else {
                        items(bookmarkedQuestions, key = { it.id }, contentType = { "bookmarked_question_card" }) { q ->
                            if (q.questionType == QuestionType.MCQ) {
                                PracticeMcqCard(
                                    question = q,
                                    selectedOption = selectedAnswers[q.id],
                                    onSelectOption = { letter -> selectedAnswers[q.id] = letter },
                                    onToggleBookmark = { viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked) },
                                    onToggleRevision = { viewModel.markPracticeQuestionNeedsRevision(q.id, !q.needsRevision) },
                                    onDelete = { viewModel.deletePracticeQuestion(q.id) },
                                )
                            } else {
                                PracticeCqCard(
                                    question = q,
                                    onToggleBookmark = { viewModel.togglePracticeQuestionBookmark(q.id, !q.isBookmarked) },
                                    onToggleRevision = { viewModel.markPracticeQuestionNeedsRevision(q.id, !q.needsRevision) },
                                    onDelete = { viewModel.deletePracticeQuestion(q.id) },
                                )
                            }
                        }
                    }
                }
                RevisionTab.CARDS -> {
                    if (scopedFlashcards.isEmpty()) {
                        item(key = "quiz_cards_empty", contentType = "empty_card") {
                            EmptyStateCard(
                                icon = Icons.Outlined.Layers,
                                title = "কোনো ফ্ল্যাশকার্ড পাওয়া যায়নি",
                                subtitle = "অধ্যায় অনুশীলন স্ক্রিন থেকে ফ্ল্যাশকার্ড যোগ করুন।",
                            )
                        }
                    } else {
                        items(scopedFlashcards, key = { it.id }, contentType = { "flashcard_card" }) { card ->
                            FlippableFlashcardCard(
                                card = card,
                                onMastery = { level -> viewModel.updateFlashcardMastery(card.id, level) },
                                onDelete = { viewModel.deleteFlashcard(card.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    StudyInfoDialog(
        open = showInfoDialog,
        title = "রিভিশন ও AI কুইজ গাইড",
        items = listOf(
            "AI লাইভ কুইজ" to "যেকোনো বিষয় বা অধ্যায় বেছে ৫টি বা ১০টি প্রশ্নের লাইভ কুইজ চালু করুন এবং পছন্দমতো প্রশ্নগুলো আপনার ব্যাংকে সেভ করুন।",
            "দুর্বলতা বিশ্লেষণ" to "কুইজ শেষে AI আপনার ভুল ও সঠিক উত্তর দেখে দুর্বল দিক এবং রিভিশন টিপস দেবে।",
            "স্বয়ংক্রিয় রিভিশন" to "সংরক্ষিত কুইজে ভুল হলে প্রশ্নগুলো স্বয়ংক্রিয়ভাবে 'রিভিশন বাকি' তালিকায় জমা হয়।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}
