package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiProvider
import com.example.data.local.ApiKeyStatus
import com.example.data.local.ChapterDraftItem
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterWithDetails
import com.example.data.local.DailyIntensity
import com.example.data.local.DailyStudyGuidance
import com.example.data.local.FlashcardDraftItem
import com.example.data.local.FlashcardEntity
import com.example.data.local.FocusProblemItem
import com.example.data.local.PracticeQuestionDraftItem
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.StudyStreakSummary
import com.example.data.local.StudySummaryStats
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithStats
import com.example.data.local.SyllabusDraftItem
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.ThemeColorPreset
import com.example.data.local.ThemeMode
import com.example.data.local.VerificationStatus
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class ScopedAiState<out T>(
    val targetId: Long = -1L,
    val state: AiTaskState<T> = AiTaskState.Idle
) {
    fun stateFor(id: Long): AiTaskState<T> = if (targetId == id) state else AiTaskState.Idle
}

class StudyHubViewModel(private val repository: StudyRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val themeMode: StateFlow<ThemeMode> = repository.themeMode.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ThemeMode.SYSTEM
    )

    val themeColorPreset: StateFlow<ThemeColorPreset> = repository.themeColorPreset.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ThemeColorPreset.DYNAMIC
    )

    val dailyIntensity: StateFlow<DailyIntensity> = repository.dailyIntensity.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        DailyIntensity.BALANCED
    )

    val targetDays: StateFlow<Int?> = repository.targetDays.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        null
    )

    val apiKeyStatus: StateFlow<ApiKeyStatus> = repository.apiKeyStatus.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ApiKeyStatus()
    )

    val subjectsWithStats: StateFlow<List<SubjectWithStats>> = repository.subjectsWithStats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val allSubjects: StateFlow<List<SubjectEntity>> = repository.observeAllSubjects().stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val allChapters: StateFlow<List<ChapterEntity>> = repository.observeAllChapters().stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val allTopics: StateFlow<List<SyllabusTopicEntity>> = repository.observeAllTopics().stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val allFlashcards: StateFlow<List<FlashcardEntity>> = repository.observeAllFlashcards().stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val allPracticeQuestions: StateFlow<List<PracticeQuestionEntity>> = repository.observeAllPracticeQuestions().stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val studyStreakSummary: StateFlow<StudyStreakSummary> = repository.studyStreakSummary.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StudyStreakSummary()
    )

    val summaryStats: StateFlow<StudySummaryStats> = repository.summaryStats.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        StudySummaryStats(0, 0, 0, 0, 0, 0, 0, 0, 0)
    )

    val dailyStudyGuidance: StateFlow<DailyStudyGuidance> = repository.dailyStudyGuidance.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        DailyStudyGuidance(
            intensity = DailyIntensity.BALANCED,
            headlineBn = "লোড হচ্ছে...",
            summaryBn = "",
            recommendedChapterCount = 0,
            recommendedTopicCount = 0,
            recommendations = emptyList(),
            isAllCompleted = false
        )
    )

    val focusProblems: StateFlow<List<FocusProblemItem>> = repository.focusProblems.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    private val _keyTestState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val keyTestState: StateFlow<AiTaskState<String>> = _keyTestState.asStateFlow()

    private val _dailyAiInsightState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val dailyAiInsightState: StateFlow<AiTaskState<String>> = _dailyAiInsightState.asStateFlow()

    private val _chapterAiDraftState = MutableStateFlow<ScopedAiState<String>>(ScopedAiState())
    val chapterAiDraftState: StateFlow<ScopedAiState<String>> = _chapterAiDraftState.asStateFlow()

    private val _syllabusAiDraftState = MutableStateFlow<ScopedAiState<List<SyllabusDraftItem>>>(ScopedAiState())
    val syllabusAiDraftState: StateFlow<ScopedAiState<List<SyllabusDraftItem>>> = _syllabusAiDraftState.asStateFlow()

    private val _chapterSuggestionState = MutableStateFlow<ScopedAiState<List<ChapterDraftItem>>>(ScopedAiState())
    val chapterSuggestionState: StateFlow<ScopedAiState<List<ChapterDraftItem>>> = _chapterSuggestionState.asStateFlow()

    private val _flashcardDraftState = MutableStateFlow<ScopedAiState<List<FlashcardDraftItem>>>(ScopedAiState())
    val flashcardDraftState: StateFlow<ScopedAiState<List<FlashcardDraftItem>>> = _flashcardDraftState.asStateFlow()

    private val _practiceDraftState = MutableStateFlow<ScopedAiState<List<PracticeQuestionDraftItem>>>(ScopedAiState())
    val practiceDraftState: StateFlow<ScopedAiState<List<PracticeQuestionDraftItem>>> = _practiceDraftState.asStateFlow()

    private val _backupFeedbackState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val backupFeedbackState: StateFlow<AiTaskState<String>> = _backupFeedbackState.asStateFlow()

    private var keyTestJob: Job? = null
    private var dailyInsightJob: Job? = null
    private var chapterDraftJob: Job? = null
    private var syllabusDraftJob: Job? = null
    private var chapterSuggestionJob: Job? = null
    private var flashcardDraftJob: Job? = null
    private var practiceDraftJob: Job? = null

    fun observeSubject(subjectId: Long): Flow<SubjectEntity?> = repository.observeSubject(subjectId)

    fun observeChaptersForSubject(subjectId: Long): Flow<List<ChapterEntity>> =
        repository.observeChaptersForSubject(subjectId)

    fun observeChapterDetails(chapterId: Long): Flow<ChapterWithDetails?> =
        repository.observeChapterDetails(chapterId)

    fun observeFlashcardsForChapter(chapterId: Long): Flow<List<FlashcardEntity>> =
        repository.observeFlashcardsForChapter(chapterId)

    fun observePracticeQuestionsForChapter(chapterId: Long): Flow<List<PracticeQuestionEntity>> =
        repository.observePracticeQuestionsForChapter(chapterId)

    fun cycleThemeMode() {
        viewModelScope.launch {
            val next = when (themeMode.value) {
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.SYSTEM
            }
            repository.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setThemeColorPreset(preset: ThemeColorPreset) {
        viewModelScope.launch { repository.setThemeColorPreset(preset) }
    }

    fun setDailyIntensity(intensity: DailyIntensity) {
        viewModelScope.launch { repository.setDailyIntensity(intensity) }
    }

    fun setTargetDays(days: Int?) {
        viewModelScope.launch { repository.setTargetDays(days) }
    }

    fun setPreferOfflineMode(enabled: Boolean) {
        viewModelScope.launch { repository.setPreferOfflineMode(enabled) }
    }

    fun setAiProvider(provider: AiProvider) {
        viewModelScope.launch { repository.setAiProvider(provider) }
    }

    fun isOnline(): Boolean = repository.isOnline()

    fun addSubject(nameBn: String, paperLabel: String, category: String, codeLabel: String) {
        if (nameBn.isBlank()) return
        viewModelScope.launch {
            repository.addSubject(nameBn, paperLabel, category, codeLabel)
        }
    }

    fun deleteSubject(subjectId: Long) {
        viewModelScope.launch {
            repository.deleteSubject(subjectId)
            if (_syllabusAiDraftState.value.targetId == subjectId) {
                clearSyllabusAiDraft()
            }
            if (_chapterSuggestionState.value.targetId == subjectId) {
                clearChapterSuggestions()
            }
        }
    }

    fun addChapter(subjectId: Long, chapterNumber: Int, titleBn: String, summaryBn: String) {
        if (titleBn.isBlank()) return
        viewModelScope.launch {
            repository.addChapter(subjectId, chapterNumber, titleBn, summaryBn, VerificationStatus.USER_VERIFIED)
        }
    }

    fun toggleChapterCompleted(chapterId: Long, isCompleted: Boolean) {
        viewModelScope.launch { repository.toggleChapterCompleted(chapterId, isCompleted) }
    }

    fun toggleChapterBookmarked(chapterId: Long, isBookmarked: Boolean) {
        viewModelScope.launch { repository.toggleChapterBookmarked(chapterId, isBookmarked) }
    }

    fun saveChapterNote(chapterId: Long, noteText: String) {
        viewModelScope.launch { repository.saveChapterNote(chapterId, noteText) }
    }

    fun markChapterVerified(chapterId: Long, verified: Boolean) {
        viewModelScope.launch {
            val status = if (verified) VerificationStatus.USER_VERIFIED else VerificationStatus.STARTER_UNVERIFIED
            repository.setChapterVerification(chapterId, status)
        }
    }

    fun setChapterPriority(chapterId: Long, priorityLevel: String) {
        viewModelScope.launch { repository.setChapterPriority(chapterId, priorityLevel) }
    }

    fun deleteChapter(chapterId: Long) {
        viewModelScope.launch {
            repository.deleteChapter(chapterId)
            if (_chapterAiDraftState.value.targetId == chapterId) {
                clearChapterAiDraft()
            }
            if (_flashcardDraftState.value.targetId == chapterId) {
                clearFlashcardDrafts()
            }
            if (_practiceDraftState.value.targetId == chapterId) {
                clearPracticeDrafts()
            }
        }
    }

    fun addVerifiedTopic(chapterId: Long, titleBn: String, subtopicsText: String) {
        if (titleBn.isBlank()) return
        viewModelScope.launch {
            repository.addTopic(chapterId, titleBn, subtopicsText, VerificationStatus.USER_VERIFIED)
        }
    }

    fun toggleTopicCompleted(topicId: Long, isCompleted: Boolean) {
        viewModelScope.launch { repository.toggleTopicCompleted(topicId, isCompleted) }
    }

    fun toggleTopicBookmarked(topicId: Long, isBookmarked: Boolean) {
        viewModelScope.launch { repository.toggleTopicBookmarked(topicId, isBookmarked) }
    }

    fun markTopicVerified(topicId: Long, verified: Boolean) {
        viewModelScope.launch {
            val status = if (verified) VerificationStatus.USER_VERIFIED else VerificationStatus.STARTER_UNVERIFIED
            repository.setTopicVerification(topicId, status)
        }
    }

    fun deleteTopic(topicId: Long) {
        viewModelScope.launch { repository.deleteTopic(topicId) }
    }

    // API Key Actions
    fun saveApiKey(rawKey: String) {
        viewModelScope.launch {
            repository.saveApiKeyAndEnableAi(rawKey)
            keyTestJob?.cancel()
            _keyTestState.value = AiTaskState.Idle
        }
    }

    fun clearApiKey() {
        repository.clearApiKey()
        keyTestJob?.cancel()
        _keyTestState.value = AiTaskState.Idle
    }

    fun testApiKey(inputKey: String? = null, providerOverride: AiProvider? = null) {
        keyTestJob?.cancel()
        keyTestJob = viewModelScope.launch {
            _keyTestState.value = AiTaskState.Loading
            val result = repository.testSavedOrInputApiKey(inputKey, providerOverride)
            _keyTestState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "সংযোগ পরীক্ষা ব্যর্থ হয়েছে।") }
            )
        }
    }

    fun resetKeyTestState() {
        keyTestJob?.cancel()
        _keyTestState.value = AiTaskState.Idle
    }

    // Optional AI Daily Insight
    fun requestDailyAiInsight() {
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _dailyAiInsightState.value = AiTaskState.Error("অফলাইন মোড চালু বা API কী অনুপস্থিত। স্থানীয় অফলাইন গাইড অনুসরণ করুন।")
            return
        }
        val guidance = dailyStudyGuidance.value
        val summaryContext = buildString {
            appendLine(guidance.headlineBn)
            appendLine(guidance.summaryBn)
            guidance.recommendations.forEach { rec ->
                appendLine("- ${rec.subjectNameBn} (${rec.paperLabel}): অধ্যায় ${rec.chapterNumber} ${rec.chapterTitleBn}")
            }
        }
        dailyInsightJob?.cancel()
        dailyInsightJob = viewModelScope.launch {
            _dailyAiInsightState.value = AiTaskState.Loading
            val result = repository.generateDailyAiInsight(summaryContext)
            _dailyAiInsightState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "AI পরামর্শ আনা যায়নি।") }
            )
        }
    }

    fun dismissDailyAiInsight() {
        dailyInsightJob?.cancel()
        _dailyAiInsightState.value = AiTaskState.Idle
    }

    // Chapter AI Draft Review (saved ONLY on explicit approval, scoped per chapterId)
    fun requestChapterAiNoteDraft(details: ChapterWithDetails) {
        val targetChapterId = details.chapter.id
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _chapterAiDraftState.value = ScopedAiState(
                targetChapterId,
                AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            )
            return
        }
        chapterDraftJob?.cancel()
        chapterDraftJob = viewModelScope.launch {
            _chapterAiDraftState.value = ScopedAiState(targetChapterId, AiTaskState.Loading)
            val result = repository.generateChapterStudyDraft(
                subjectName = details.subject.nameBn,
                paperLabel = details.subject.paperLabel,
                chapterTitle = details.chapter.titleBn,
                existingTopics = details.topics.map { it.titleBn }
            )
            if (_chapterAiDraftState.value.targetId == targetChapterId) {
                _chapterAiDraftState.value = ScopedAiState(
                    targetChapterId,
                    result.fold(
                        onSuccess = { AiTaskState.Success(it) },
                        onFailure = { AiTaskState.Error(it.message ?: "AI নোট তৈরি করা যায়নি।") }
                    )
                )
            }
        }
    }

    fun clearChapterAiDraft() {
        chapterDraftJob?.cancel()
        _chapterAiDraftState.value = ScopedAiState()
    }

    // Syllabus AI Draft Review (saved ONLY on explicit user approval, scoped per subjectId)
    fun requestSyllabusAiDraft(subject: SubjectEntity, chapterHint: String) {
        val targetSubjectId = subject.id
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _syllabusAiDraftState.value = ScopedAiState(
                targetSubjectId,
                AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            )
            return
        }
        syllabusDraftJob?.cancel()
        syllabusDraftJob = viewModelScope.launch {
            _syllabusAiDraftState.value = ScopedAiState(targetSubjectId, AiTaskState.Loading)
            val result = repository.generateSyllabusDraft(
                subjectName = subject.nameBn,
                paperLabel = subject.paperLabel,
                chapterHint = chapterHint
            )
            if (_syllabusAiDraftState.value.targetId == targetSubjectId) {
                _syllabusAiDraftState.value = ScopedAiState(
                    targetSubjectId,
                    result.fold(
                        onSuccess = { AiTaskState.Success(it) },
                        onFailure = { AiTaskState.Error(it.message ?: "AI সিলেবাস খসড়া তৈরি হয়নি।") }
                    )
                )
            }
        }
    }

    fun toggleDraftItemSelection(subjectId: Long, draftId: String) {
        val scoped = _syllabusAiDraftState.value
        if (scoped.targetId == subjectId && scoped.state is AiTaskState.Success) {
            _syllabusAiDraftState.value = ScopedAiState(
                subjectId,
                AiTaskState.Success(
                    scoped.state.data.map {
                        if (it.id == draftId) it.copy(isSelected = !it.isSelected) else it
                    }
                )
            )
        }
    }

    fun approveAndSaveSyllabusDrafts(subjectId: Long, chapterId: Long) {
        val scoped = _syllabusAiDraftState.value
        if (scoped.targetId == subjectId && scoped.state is AiTaskState.Success) {
            val selected = scoped.state.data.filter { it.isSelected }
            if (selected.isNotEmpty()) {
                viewModelScope.launch {
                    repository.approveSyllabusDrafts(chapterId, selected)
                    _syllabusAiDraftState.value = ScopedAiState()
                }
            }
        }
    }

    fun clearSyllabusAiDraft() {
        syllabusDraftJob?.cancel()
        _syllabusAiDraftState.value = ScopedAiState()
    }

    // AI Chapter Suggestions (reviewed & approved before saving to SQLite, scoped per subjectId)
    fun requestChapterSuggestions(
        subject: SubjectEntity,
        existingChapters: List<ChapterEntity>,
        hint: String
    ) {
        val targetSubjectId = subject.id
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _chapterSuggestionState.value = ScopedAiState(
                targetSubjectId,
                AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            )
            return
        }
        chapterSuggestionJob?.cancel()
        chapterSuggestionJob = viewModelScope.launch {
            _chapterSuggestionState.value = ScopedAiState(targetSubjectId, AiTaskState.Loading)
            val result = repository.generateChapterSuggestions(
                subjectName = subject.nameBn,
                paperLabel = subject.paperLabel,
                existingChapterTitles = existingChapters.map { "${it.chapterNumber}. ${it.titleBn}" },
                hint = hint
            )
            if (_chapterSuggestionState.value.targetId == targetSubjectId) {
                _chapterSuggestionState.value = ScopedAiState(
                    targetSubjectId,
                    result.fold(
                        onSuccess = { AiTaskState.Success(it) },
                        onFailure = { AiTaskState.Error(it.message ?: "AI অধ্যায় সাজেশন তৈরি করা যায়নি।") }
                    )
                )
            }
        }
    }

    fun toggleChapterDraftSelection(subjectId: Long, draftId: String) {
        val scoped = _chapterSuggestionState.value
        if (scoped.targetId == subjectId && scoped.state is AiTaskState.Success) {
            _chapterSuggestionState.value = ScopedAiState(
                subjectId,
                AiTaskState.Success(
                    scoped.state.data.map {
                        if (it.id == draftId) it.copy(isSelected = !it.isSelected) else it
                    }
                )
            )
        }
    }

    fun approveAndSaveChapterDrafts(subjectId: Long) {
        val scoped = _chapterSuggestionState.value
        if (scoped.targetId == subjectId && scoped.state is AiTaskState.Success) {
            val selected = scoped.state.data.filter { it.isSelected }
            if (selected.isNotEmpty()) {
                viewModelScope.launch {
                    repository.approveChapterDrafts(subjectId, selected)
                    _chapterSuggestionState.value = ScopedAiState()
                }
            }
        }
    }

    fun clearChapterSuggestions() {
        chapterSuggestionJob?.cancel()
        _chapterSuggestionState.value = ScopedAiState()
    }

    // Flashcards (Offline + Optional AI Draft Review)
    fun addFlashcard(chapterId: Long, frontText: String, backText: String) {
        if (frontText.isBlank() || backText.isBlank()) return
        viewModelScope.launch {
            repository.addFlashcard(chapterId, frontText, backText, VerificationStatus.USER_VERIFIED)
        }
    }

    fun updateFlashcardMastery(flashcardId: Long, masteryLevel: Int) {
        viewModelScope.launch {
            repository.updateFlashcardMastery(flashcardId, masteryLevel)
        }
    }

    fun deleteFlashcard(flashcardId: Long) {
        viewModelScope.launch { repository.deleteFlashcard(flashcardId) }
    }

    fun requestFlashcardDrafts(details: ChapterWithDetails) {
        val targetChapterId = details.chapter.id
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _flashcardDraftState.value = ScopedAiState(
                targetChapterId,
                AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            )
            return
        }
        flashcardDraftJob?.cancel()
        flashcardDraftJob = viewModelScope.launch {
            _flashcardDraftState.value = ScopedAiState(targetChapterId, AiTaskState.Loading)
            val result = repository.generateFlashcardDrafts(
                subjectName = details.subject.nameBn,
                paperLabel = details.subject.paperLabel,
                chapterTitle = details.chapter.titleBn,
                existingTopics = details.topics.map { it.titleBn }
            )
            if (_flashcardDraftState.value.targetId == targetChapterId) {
                _flashcardDraftState.value = ScopedAiState(
                    targetChapterId,
                    result.fold(
                        onSuccess = { AiTaskState.Success(it) },
                        onFailure = { AiTaskState.Error(it.message ?: "AI ফ্ল্যাশকার্ড তৈরি হয়নি।") }
                    )
                )
            }
        }
    }

    fun toggleFlashcardDraftSelection(chapterId: Long, draftId: String) {
        val scoped = _flashcardDraftState.value
        if (scoped.targetId == chapterId && scoped.state is AiTaskState.Success) {
            _flashcardDraftState.value = ScopedAiState(
                chapterId,
                AiTaskState.Success(
                    scoped.state.data.map {
                        if (it.id == draftId) it.copy(isSelected = !it.isSelected) else it
                    }
                )
            )
        }
    }

    fun approveFlashcardDrafts(chapterId: Long) {
        val scoped = _flashcardDraftState.value
        if (scoped.targetId == chapterId && scoped.state is AiTaskState.Success) {
            val selected = scoped.state.data.filter { it.isSelected }
            if (selected.isNotEmpty()) {
                viewModelScope.launch {
                    repository.approveFlashcardDrafts(chapterId, selected)
                    _flashcardDraftState.value = ScopedAiState()
                }
            }
        }
    }

    fun clearFlashcardDrafts() {
        flashcardDraftJob?.cancel()
        _flashcardDraftState.value = ScopedAiState()
    }

    // CQ & MCQ Practice Questions (Offline + Optional AI Draft Review)
    fun addPracticeQuestion(
        chapterId: Long,
        questionType: String,
        promptText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String,
        explanationText: String
    ) {
        if (promptText.isBlank()) return
        viewModelScope.launch {
            repository.addPracticeQuestion(
                chapterId = chapterId,
                questionType = questionType,
                promptText = promptText,
                optionA = optionA,
                optionB = optionB,
                optionC = optionC,
                optionD = optionD,
                correctAnswer = correctAnswer,
                explanationText = explanationText,
                verificationStatus = VerificationStatus.USER_VERIFIED
            )
        }
    }

    fun togglePracticeQuestionBookmark(questionId: Long, isBookmarked: Boolean) {
        viewModelScope.launch { repository.togglePracticeQuestionBookmark(questionId, isBookmarked) }
    }

    fun markPracticeQuestionNeedsRevision(
        questionId: Long,
        needsRevision: Boolean,
        recordActivity: Boolean = true
    ) {
        viewModelScope.launch {
            repository.markPracticeQuestionNeedsRevision(questionId, needsRevision, recordActivity)
        }
    }

    fun deletePracticeQuestion(questionId: Long) {
        viewModelScope.launch { repository.deletePracticeQuestion(questionId) }
    }

    fun requestPracticeDrafts(details: ChapterWithDetails, questionType: String) {
        val targetChapterId = details.chapter.id
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _practiceDraftState.value = ScopedAiState(
                targetChapterId,
                AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            )
            return
        }
        practiceDraftJob?.cancel()
        practiceDraftJob = viewModelScope.launch {
            _practiceDraftState.value = ScopedAiState(targetChapterId, AiTaskState.Loading)
            val result = repository.generatePracticeQuestionDrafts(
                subjectName = details.subject.nameBn,
                paperLabel = details.subject.paperLabel,
                chapterTitle = details.chapter.titleBn,
                questionType = questionType,
                existingTopics = details.topics.map { it.titleBn }
            )
            if (_practiceDraftState.value.targetId == targetChapterId) {
                _practiceDraftState.value = ScopedAiState(
                    targetChapterId,
                    result.fold(
                        onSuccess = { AiTaskState.Success(it) },
                        onFailure = { AiTaskState.Error(it.message ?: "AI প্রশ্ন তৈরি হয়নি।") }
                    )
                )
            }
        }
    }

    fun togglePracticeDraftSelection(chapterId: Long, draftId: String) {
        val scoped = _practiceDraftState.value
        if (scoped.targetId == chapterId && scoped.state is AiTaskState.Success) {
            _practiceDraftState.value = ScopedAiState(
                chapterId,
                AiTaskState.Success(
                    scoped.state.data.map {
                        if (it.id == draftId) it.copy(isSelected = !it.isSelected) else it
                    }
                )
            )
        }
    }

    fun approvePracticeDrafts(chapterId: Long) {
        val scoped = _practiceDraftState.value
        if (scoped.targetId == chapterId && scoped.state is AiTaskState.Success) {
            val selected = scoped.state.data.filter { it.isSelected }
            if (selected.isNotEmpty()) {
                viewModelScope.launch {
                    repository.approvePracticeQuestionDrafts(chapterId, selected)
                    _practiceDraftState.value = ScopedAiState()
                }
            }
        }
    }

    fun clearPracticeDrafts() {
        practiceDraftJob?.cancel()
        _practiceDraftState.value = ScopedAiState()
    }

    fun recordStudyActivityToday() {
        viewModelScope.launch { repository.recordStudyActivityToday() }
    }

    // Offline JSON Backup / Restore & Formatted Notes Export
    suspend fun exportBackupJson(): String = repository.createBackupJson()

    suspend fun exportNotesText(): String = repository.createFormattedNotesText()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            _backupFeedbackState.value = AiTaskState.Loading
            val result = repository.restoreFromBackupJson(rawJson)
            _backupFeedbackState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "ব্যাকআপ পুনরুদ্ধার ব্যর্থ হয়েছে।") }
            )
        }
    }

    fun notifyBackupSuccess(message: String) {
        _backupFeedbackState.value = AiTaskState.Success(message)
    }

    fun notifyBackupError(message: String) {
        _backupFeedbackState.value = AiTaskState.Error(message)
    }

    fun clearBackupFeedback() {
        _backupFeedbackState.value = AiTaskState.Idle
    }

    class Factory(private val repository: StudyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyHubViewModel(repository) as T
        }
    }
}
