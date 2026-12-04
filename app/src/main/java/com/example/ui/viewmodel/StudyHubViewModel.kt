package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ApiKeyStatus
import com.example.data.local.ChapterDraftItem
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterWithDetails
import com.example.data.local.DailyIntensity
import com.example.data.local.DailyStudyGuidance
import com.example.data.local.StudySummaryStats
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithStats
import com.example.data.local.SyllabusDraftItem
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.ThemeMode
import com.example.data.local.VerificationStatus
import com.example.data.repository.StudyRepository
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

class StudyHubViewModel(private val repository: StudyRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val themeMode: StateFlow<ThemeMode> = repository.themeMode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ThemeMode.SYSTEM
    )

    val dailyIntensity: StateFlow<DailyIntensity> = repository.dailyIntensity.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DailyIntensity.BALANCED
    )

    val apiKeyStatus: StateFlow<ApiKeyStatus> = repository.apiKeyStatus.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ApiKeyStatus()
    )

    val subjectsWithStats: StateFlow<List<SubjectWithStats>> = repository.subjectsWithStats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val allSubjects: StateFlow<List<SubjectEntity>> = repository.observeAllSubjects().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val allChapters: StateFlow<List<ChapterEntity>> = repository.observeAllChapters().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val allTopics: StateFlow<List<SyllabusTopicEntity>> = repository.observeAllTopics().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val summaryStats: StateFlow<StudySummaryStats> = repository.summaryStats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StudySummaryStats(0, 0, 0, 0, 0, 0, 0, 0, 0)
    )

    val dailyStudyGuidance: StateFlow<DailyStudyGuidance> = repository.dailyStudyGuidance.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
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

    private val _keyTestState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val keyTestState: StateFlow<AiTaskState<String>> = _keyTestState.asStateFlow()

    private val _dailyAiInsightState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val dailyAiInsightState: StateFlow<AiTaskState<String>> = _dailyAiInsightState.asStateFlow()

    private val _chapterAiDraftState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val chapterAiDraftState: StateFlow<AiTaskState<String>> = _chapterAiDraftState.asStateFlow()

    private val _syllabusAiDraftState = MutableStateFlow<AiTaskState<List<SyllabusDraftItem>>>(AiTaskState.Idle)
    val syllabusAiDraftState: StateFlow<AiTaskState<List<SyllabusDraftItem>>> = _syllabusAiDraftState.asStateFlow()

    private val _chapterSuggestionState = MutableStateFlow<AiTaskState<List<ChapterDraftItem>>>(AiTaskState.Idle)
    val chapterSuggestionState: StateFlow<AiTaskState<List<ChapterDraftItem>>> = _chapterSuggestionState.asStateFlow()

    fun observeSubject(subjectId: Long): Flow<SubjectEntity?> = repository.observeSubject(subjectId)

    fun observeChaptersForSubject(subjectId: Long): Flow<List<ChapterEntity>> =
        repository.observeChaptersForSubject(subjectId)

    fun observeChapterDetails(chapterId: Long): Flow<ChapterWithDetails?> =
        repository.observeChapterDetails(chapterId)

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

    fun setDailyIntensity(intensity: DailyIntensity) {
        viewModelScope.launch { repository.setDailyIntensity(intensity) }
    }

    fun setPreferOfflineMode(enabled: Boolean) {
        viewModelScope.launch { repository.setPreferOfflineMode(enabled) }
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

    fun deleteChapter(chapterId: Long) {
        viewModelScope.launch { repository.deleteChapter(chapterId) }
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
        repository.saveApiKey(rawKey)
        _keyTestState.value = AiTaskState.Idle
    }

    fun clearApiKey() {
        repository.clearApiKey()
        _keyTestState.value = AiTaskState.Idle
    }

    fun testApiKey(inputKey: String? = null) {
        viewModelScope.launch {
            _keyTestState.value = AiTaskState.Loading
            val result = repository.testSavedOrInputApiKey(inputKey)
            _keyTestState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "সংযোগ পরীক্ষা ব্যর্থ হয়েছে।") }
            )
        }
    }

    fun resetKeyTestState() {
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
        viewModelScope.launch {
            _dailyAiInsightState.value = AiTaskState.Loading
            val result = repository.generateDailyAiInsight(summaryContext)
            _dailyAiInsightState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "AI পরামর্শ আনা যায়নি।") }
            )
        }
    }

    fun dismissDailyAiInsight() {
        _dailyAiInsightState.value = AiTaskState.Idle
    }

    // Chapter AI Draft Review (saved ONLY on explicit approval)
    fun requestChapterAiNoteDraft(details: ChapterWithDetails) {
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _chapterAiDraftState.value = AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            return
        }
        viewModelScope.launch {
            _chapterAiDraftState.value = AiTaskState.Loading
            val result = repository.generateChapterStudyDraft(
                subjectName = details.subject.nameBn,
                paperLabel = details.subject.paperLabel,
                chapterTitle = details.chapter.titleBn,
                existingTopics = details.topics.map { it.titleBn }
            )
            _chapterAiDraftState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "AI নোট তৈরি করা যায়নি।") }
            )
        }
    }

    fun clearChapterAiDraft() {
        _chapterAiDraftState.value = AiTaskState.Idle
    }

    // Syllabus AI Draft Review (saved ONLY on explicit user approval)
    fun requestSyllabusAiDraft(subject: SubjectEntity, chapterHint: String) {
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _syllabusAiDraftState.value = AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            return
        }
        viewModelScope.launch {
            _syllabusAiDraftState.value = AiTaskState.Loading
            val result = repository.generateSyllabusDraft(
                subjectName = subject.nameBn,
                paperLabel = subject.paperLabel,
                chapterHint = chapterHint
            )
            _syllabusAiDraftState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "AI সিলেবাস খসড়া তৈরি হয়নি।") }
            )
        }
    }

    fun toggleDraftItemSelection(draftId: String) {
        val current = _syllabusAiDraftState.value
        if (current is AiTaskState.Success) {
            _syllabusAiDraftState.value = AiTaskState.Success(
                current.data.map {
                    if (it.id == draftId) it.copy(isSelected = !it.isSelected) else it
                }
            )
        }
    }

    fun approveAndSaveSyllabusDrafts(chapterId: Long) {
        val current = _syllabusAiDraftState.value
        if (current is AiTaskState.Success) {
            val selected = current.data.filter { it.isSelected }
            if (selected.isNotEmpty()) {
                viewModelScope.launch {
                    repository.approveSyllabusDrafts(chapterId, selected)
                    _syllabusAiDraftState.value = AiTaskState.Idle
                }
            }
        }
    }

    fun clearSyllabusAiDraft() {
        _syllabusAiDraftState.value = AiTaskState.Idle
    }

    // AI Chapter Suggestions (reviewed & approved before saving to SQLite)
    fun requestChapterSuggestions(
        subject: SubjectEntity,
        existingChapters: List<ChapterEntity>,
        hint: String
    ) {
        val status = apiKeyStatus.value
        if (status.preferOfflineMode || !status.isSaved) {
            _chapterSuggestionState.value = AiTaskState.Error("অফলাইন মোড চালু বা API কী সংরক্ষিত নেই।")
            return
        }
        viewModelScope.launch {
            _chapterSuggestionState.value = AiTaskState.Loading
            val result = repository.generateChapterSuggestions(
                subjectName = subject.nameBn,
                paperLabel = subject.paperLabel,
                existingChapterTitles = existingChapters.map { "${it.chapterNumber}. ${it.titleBn}" },
                hint = hint
            )
            _chapterSuggestionState.value = result.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.message ?: "AI অধ্যায় সাজেশন তৈরি করা যায়নি।") }
            )
        }
    }

    fun toggleChapterDraftSelection(draftId: String) {
        val current = _chapterSuggestionState.value
        if (current is AiTaskState.Success) {
            _chapterSuggestionState.value = AiTaskState.Success(
                current.data.map {
                    if (it.id == draftId) it.copy(isSelected = !it.isSelected) else it
                }
            )
        }
    }

    fun approveAndSaveChapterDrafts(subjectId: Long) {
        val current = _chapterSuggestionState.value
        if (current is AiTaskState.Success) {
            val selected = current.data.filter { it.isSelected }
            if (selected.isNotEmpty()) {
                viewModelScope.launch {
                    repository.approveChapterDrafts(subjectId, selected)
                    _chapterSuggestionState.value = AiTaskState.Idle
                }
            }
        }
    }

    fun clearChapterSuggestions() {
        _chapterSuggestionState.value = AiTaskState.Idle
    }

    class Factory(private val repository: StudyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyHubViewModel(repository) as T
        }
    }
}
