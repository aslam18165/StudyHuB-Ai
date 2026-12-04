package com.example.data.repository

import com.example.data.backup.BackupExportManager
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
import com.example.data.local.StudyDao
import com.example.data.local.StudyDatabase
import com.example.data.local.StudyStreakSummary
import com.example.data.local.StudySummaryStats
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithStats
import com.example.data.local.SyllabusDraftItem
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.ThemeColorPreset
import com.example.data.local.ThemeMode
import com.example.data.local.VerificationStatus
import com.example.data.network.GeminiRestService
import com.example.data.preferences.AppPreferences
import com.example.data.security.SecureApiKeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class StudyRepository(
    private val dao: StudyDao,
    private val preferences: AppPreferences,
    private val secureApiKeyManager: SecureApiKeyManager,
    private val geminiService: GeminiRestService
) {

    suspend fun ensureSeeded() {
        if (!preferences.isInitialSeedDone()) {
            StudyDatabase.ensureSeeded(dao)
            preferences.markInitialSeedDone()
        }
    }

    val themeMode: Flow<ThemeMode> = preferences.themeMode
    val themeColorPreset: Flow<ThemeColorPreset> = preferences.themeColorPreset
    val dailyIntensity: Flow<DailyIntensity> = preferences.dailyIntensity
    val targetDays: Flow<Int?> = preferences.targetDays
    val preferOfflineMode: Flow<Boolean> = preferences.preferOfflineMode
    val aiProvider: Flow<AiProvider> = preferences.aiProvider

    val apiKeyStatus: Flow<ApiKeyStatus> = combine(
        secureApiKeyManager.snapshotFlow,
        preferences.preferOfflineMode,
        preferences.aiProvider
    ) { snapshot, offlinePreferred, selectedProvider ->
        val resolvedLabel = when {
            offlinePreferred -> "অফলাইন"
            !snapshot.isSaved -> "অফলাইন"
            selectedProvider == AiProvider.OPENAI -> "OpenAI"
            selectedProvider == AiProvider.GEMINI -> "Gemini"
            else -> snapshot.detectedProvider?.shortLabel ?: "AI প্রস্তুত"
        }
        ApiKeyStatus(
            isSaved = snapshot.isSaved,
            maskedPreview = snapshot.maskedPreview,
            preferOfflineMode = offlinePreferred,
            selectedProvider = selectedProvider,
            activeProviderLabel = resolvedLabel
        )
    }.distinctUntilChanged()

    val subjectsWithStats: Flow<List<SubjectWithStats>> = combine(
        dao.observeSubjects(),
        dao.observeAllChapters(),
        dao.observeAllTopics()
    ) { subjects, chapters, topics ->
        val chaptersBySubject = chapters.groupBy { it.subjectId }
        val topicsByChapter = topics.groupBy { it.chapterId }

        subjects.map { subject ->
            val subChapters = chaptersBySubject[subject.id].orEmpty()
            val subTopics = subChapters.flatMap { topicsByChapter[it.id].orEmpty() }
            SubjectWithStats(
                subject = subject,
                totalChapters = subChapters.size,
                completedChapters = subChapters.count { it.isCompleted },
                totalTopics = subTopics.size,
                completedTopics = subTopics.count { it.isCompleted },
                bookmarkedChapters = subChapters.count { it.isBookmarked },
                notesCount = subChapters.count { it.noteText.isNotBlank() },
                verifiedChapters = subChapters.count { it.verificationStatus == VerificationStatus.USER_VERIFIED }
            )
        }
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val summaryStats: Flow<StudySummaryStats> = combine(
        dao.observeSubjects(),
        dao.observeAllChapters(),
        dao.observeAllTopics()
    ) { subjects, chapters, topics ->
        StudySummaryStats(
            totalSubjects = subjects.size,
            totalChapters = chapters.size,
            completedChapters = chapters.count { it.isCompleted },
            totalTopics = topics.size,
            completedTopics = topics.count { it.isCompleted },
            verifiedItemsCount = chapters.count { it.verificationStatus == VerificationStatus.USER_VERIFIED } +
                topics.count { it.verificationStatus == VerificationStatus.USER_VERIFIED },
            unverifiedItemsCount = chapters.count { it.verificationStatus != VerificationStatus.USER_VERIFIED } +
                topics.count { it.verificationStatus != VerificationStatus.USER_VERIFIED },
            savedNotesCount = chapters.count { it.noteText.isNotBlank() },
            bookmarkedCount = chapters.count { it.isBookmarked } + topics.count { it.isBookmarked }
        )
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val dailyStudyGuidance: Flow<DailyStudyGuidance> = combine(
        dao.observeSubjects(),
        dao.observeAllChapters(),
        dao.observeAllTopics(),
        preferences.dailyIntensity,
        preferences.targetDays
    ) { subjects, chapters, topics, intensity, targetDays ->
        OfflineStudyGuidanceEngine.computeDailyGuidance(subjects, chapters, topics, intensity, targetDays)
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val focusProblems: Flow<List<FocusProblemItem>> = combine(
        dao.observeSubjects(),
        dao.observeAllChapters(),
        dao.observeAllTopics()
    ) { subjects, chapters, topics ->
        OfflineStudyGuidanceEngine.computeFocusProblems(subjects, chapters, topics)
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    val studyStreakSummary: Flow<StudyStreakSummary> = dao.observeStudyActivityDays()
        .map { days -> OfflineStudyGuidanceEngine.computeStudyStreak(days) }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()

    fun observeSubject(subjectId: Long): Flow<SubjectEntity?> = dao.observeSubjectById(subjectId)

    fun observeChaptersForSubject(subjectId: Long): Flow<List<ChapterEntity>> =
        dao.observeChaptersBySubject(subjectId)

    fun observeAllSubjects(): Flow<List<SubjectEntity>> = dao.observeSubjects()

    fun observeAllChapters(): Flow<List<ChapterEntity>> = dao.observeAllChapters()

    fun observeAllTopics(): Flow<List<SyllabusTopicEntity>> = dao.observeAllTopics()

    fun observeAllFlashcards(): Flow<List<FlashcardEntity>> = dao.observeAllFlashcards()

    fun observeAllPracticeQuestions(): Flow<List<PracticeQuestionEntity>> = dao.observeAllPracticeQuestions()

    fun observeFlashcardsForChapter(chapterId: Long): Flow<List<FlashcardEntity>> =
        dao.observeFlashcardsByChapter(chapterId)

    fun observePracticeQuestionsForChapter(chapterId: Long): Flow<List<PracticeQuestionEntity>> =
        dao.observePracticeQuestionsByChapter(chapterId)

    fun observeChapterDetails(chapterId: Long): Flow<ChapterWithDetails?> = combine(
        dao.observeChapterById(chapterId),
        dao.observeSubjects(),
        dao.observeTopicsByChapter(chapterId)
    ) { chapter, subjects, topics ->
        val ch = chapter ?: return@combine null
        val sub = subjects.firstOrNull { it.id == ch.subjectId } ?: return@combine null
        ChapterWithDetails(chapter = ch, subject = sub, topics = topics)
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    suspend fun setThemeColorPreset(preset: ThemeColorPreset) = preferences.setThemeColorPreset(preset)

    suspend fun setDailyIntensity(intensity: DailyIntensity) = preferences.setDailyIntensity(intensity)

    suspend fun setTargetDays(days: Int?) = preferences.setTargetDays(days)

    suspend fun setPreferOfflineMode(enabled: Boolean) = preferences.setPreferOfflineMode(enabled)

    suspend fun setAiProvider(provider: AiProvider) = preferences.setAiProvider(provider)

    suspend fun addSubject(nameBn: String, paperLabel: String, category: String, codeLabel: String): Long {
        return dao.insertSubject(
            SubjectEntity(
                nameBn = nameBn.trim(),
                paperLabel = paperLabel.trim(),
                category = category.trim(),
                codeLabel = codeLabel.trim(),
                displayOrder = 99,
                isStarterTemplate = false
            )
        )
    }

    suspend fun deleteSubject(subjectId: Long) = dao.deleteSubjectById(subjectId)

    suspend fun addChapter(
        subjectId: Long,
        chapterNumber: Int,
        titleBn: String,
        summaryBn: String,
        verificationStatus: String = VerificationStatus.USER_VERIFIED
    ): Long {
        val nextOrder = dao.getMaxChapterOrder(subjectId) + 1
        return dao.insertChapter(
            ChapterEntity(
                subjectId = subjectId,
                chapterNumber = chapterNumber.coerceAtLeast(1),
                titleBn = titleBn.trim(),
                summaryBn = summaryBn.trim(),
                verificationStatus = verificationStatus,
                orderIndex = nextOrder
            )
        )
    }

    suspend fun toggleChapterCompleted(chapterId: Long, isCompleted: Boolean) {
        dao.setChapterCompletedCascade(chapterId, isCompleted)
        if (isCompleted) {
            recordStudyActivityToday()
        }
    }

    suspend fun toggleChapterBookmarked(chapterId: Long, isBookmarked: Boolean) =
        dao.setChapterBookmarked(chapterId, isBookmarked)

    suspend fun setChapterPriority(chapterId: Long, priorityLevel: String) =
        dao.updateChapterPriority(chapterId, priorityLevel)

    suspend fun saveChapterNote(chapterId: Long, noteText: String) =
        dao.updateChapterNote(chapterId, noteText.trim(), System.currentTimeMillis())

    suspend fun setChapterVerification(chapterId: Long, status: String) =
        dao.updateChapterVerification(chapterId, status)

    suspend fun deleteChapter(chapterId: Long) = dao.deleteChapterById(chapterId)

    suspend fun approveChapterDrafts(subjectId: Long, approvedDrafts: List<ChapterDraftItem>) {
        var nextOrder = dao.getMaxChapterOrder(subjectId) + 1
        val entities = approvedDrafts.filter { it.isSelected && it.titleBn.isNotBlank() }.map { draft ->
            ChapterEntity(
                subjectId = subjectId,
                chapterNumber = draft.chapterNumber.coerceAtLeast(1),
                titleBn = draft.titleBn.trim(),
                summaryBn = draft.summaryBn.trim(),
                verificationStatus = VerificationStatus.AI_APPROVED,
                orderIndex = nextOrder++
            )
        }
        if (entities.isNotEmpty()) {
            dao.insertChapters(entities)
        }
    }

    suspend fun addTopic(
        chapterId: Long,
        titleBn: String,
        subtopicsText: String,
        verificationStatus: String = VerificationStatus.USER_VERIFIED
    ): Long {
        val nextOrder = dao.getMaxTopicOrder(chapterId) + 1
        return dao.insertTopicAndSyncChapter(
            SyllabusTopicEntity(
                chapterId = chapterId,
                titleBn = titleBn.trim(),
                subtopicsText = subtopicsText.trim(),
                verificationStatus = verificationStatus,
                orderIndex = nextOrder
            )
        )
    }

    suspend fun approveSyllabusDrafts(chapterId: Long, approvedDrafts: List<SyllabusDraftItem>) {
        var nextOrder = dao.getMaxTopicOrder(chapterId) + 1
        val entities = approvedDrafts.filter { it.isSelected && it.titleBn.isNotBlank() }.map { draft ->
            SyllabusTopicEntity(
                chapterId = chapterId,
                titleBn = draft.titleBn.trim(),
                subtopicsText = draft.subtopicsText.trim(),
                verificationStatus = if (draft.isFromAi) {
                    VerificationStatus.AI_APPROVED
                } else {
                    VerificationStatus.USER_VERIFIED
                },
                orderIndex = nextOrder++
            )
        }
        dao.insertTopicsForChapter(chapterId, entities)
    }

    suspend fun toggleTopicCompleted(topicId: Long, isCompleted: Boolean) {
        dao.setTopicCompletedAndSyncChapter(topicId, isCompleted)
        if (isCompleted) {
            recordStudyActivityToday()
        }
    }

    suspend fun toggleTopicBookmarked(topicId: Long, isBookmarked: Boolean) =
        dao.setTopicBookmarked(topicId, isBookmarked)

    suspend fun setTopicVerification(topicId: Long, status: String) =
        dao.updateTopicVerification(topicId, status)

    suspend fun deleteTopic(topicId: Long) = dao.deleteTopicAndSyncChapter(topicId)

    // Flashcards & Practice Questions
    suspend fun addFlashcard(
        chapterId: Long,
        frontText: String,
        backText: String,
        verificationStatus: String = VerificationStatus.USER_VERIFIED
    ): Long {
        return dao.insertFlashcard(
            FlashcardEntity(
                chapterId = chapterId,
                frontText = frontText.trim(),
                backText = backText.trim(),
                masteryLevel = 0,
                verificationStatus = verificationStatus,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateFlashcardMastery(flashcardId: Long, masteryLevel: Int) {
        dao.updateFlashcardMastery(flashcardId, masteryLevel, System.currentTimeMillis())
        recordStudyActivityToday()
    }

    suspend fun deleteFlashcard(flashcardId: Long) = dao.deleteFlashcardById(flashcardId)

    suspend fun approveFlashcardDrafts(chapterId: Long, drafts: List<FlashcardDraftItem>) {
        val now = System.currentTimeMillis()
        val entities = drafts.filter { it.isSelected && it.frontText.isNotBlank() && it.backText.isNotBlank() }.map {
            FlashcardEntity(
                chapterId = chapterId,
                frontText = it.frontText.trim(),
                backText = it.backText.trim(),
                masteryLevel = 0,
                verificationStatus = VerificationStatus.AI_APPROVED,
                updatedAt = now
            )
        }
        if (entities.isNotEmpty()) {
            dao.insertFlashcards(entities)
        }
    }

    suspend fun addPracticeQuestion(
        chapterId: Long,
        questionType: String,
        promptText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String,
        explanationText: String,
        verificationStatus: String = VerificationStatus.USER_VERIFIED
    ): Long {
        return dao.insertPracticeQuestion(
            PracticeQuestionEntity(
                chapterId = chapterId,
                questionType = questionType,
                promptText = promptText.trim(),
                optionA = optionA.trim(),
                optionB = optionB.trim(),
                optionC = optionC.trim(),
                optionD = optionD.trim(),
                correctAnswer = correctAnswer.trim(),
                explanationText = explanationText.trim(),
                verificationStatus = verificationStatus,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun togglePracticeQuestionBookmark(questionId: Long, isBookmarked: Boolean) =
        dao.setPracticeQuestionBookmarked(questionId, isBookmarked)

    suspend fun markPracticeQuestionNeedsRevision(
        questionId: Long,
        needsRevision: Boolean,
        recordActivity: Boolean = true
    ) {
        dao.setPracticeQuestionNeedsRevision(questionId, needsRevision)
        if (recordActivity) {
            recordStudyActivityToday()
        }
    }

    suspend fun deletePracticeQuestion(questionId: Long) = dao.deletePracticeQuestionById(questionId)

    suspend fun approvePracticeQuestionDrafts(chapterId: Long, drafts: List<PracticeQuestionDraftItem>) {
        val now = System.currentTimeMillis()
        val entities = drafts.filter { it.isSelected && it.promptText.isNotBlank() }.map {
            PracticeQuestionEntity(
                chapterId = chapterId,
                questionType = it.questionType,
                promptText = it.promptText.trim(),
                optionA = it.optionA.trim(),
                optionB = it.optionB.trim(),
                optionC = it.optionC.trim(),
                optionD = it.optionD.trim(),
                correctAnswer = it.correctAnswer.trim(),
                explanationText = it.explanationText.trim(),
                verificationStatus = VerificationStatus.AI_APPROVED,
                createdAt = now
            )
        }
        if (entities.isNotEmpty()) {
            dao.insertPracticeQuestions(entities)
        }
    }

    suspend fun recordStudyActivityToday() {
        val now = System.currentTimeMillis()
        dao.recordStudyActivity(OfflineStudyGuidanceEngine.todayDateKey(now), now)
    }

    // Backup & Notes Export (100% offline JSON / Text)
    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        BackupExportManager.serializeToJson(
            subjects = dao.getAllSubjectsOnce(),
            chapters = dao.getAllChaptersOnce(),
            topics = dao.getAllTopicsOnce(),
            flashcards = dao.getAllFlashcardsOnce(),
            practiceQuestions = dao.getAllPracticeQuestionsOnce(),
            activityDays = dao.getAllStudyActivityDaysOnce()
        )
    }

    suspend fun restoreFromBackupJson(rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        val parsed = BackupExportManager.parseBackupJson(rawJson)
        parsed.mapCatching { payload ->
            dao.restoreBackup(payload)
            preferences.markInitialSeedDone()
            "সফলভাবে ${OfflineStudyGuidanceEngine.toBanglaDigits(payload.subjects.size)}টি বিষয়ের অফলাইন ব্যাকআপ পুনরুদ্ধার হয়েছে।"
        }
    }

    suspend fun createFormattedNotesText(): String = withContext(Dispatchers.IO) {
        BackupExportManager.buildFormattedNotesText(
            subjects = dao.getAllSubjectsOnce(),
            chapters = dao.getAllChaptersOnce(),
            flashcards = dao.getAllFlashcardsOnce()
        )
    }

    // Secure API Key Management
    suspend fun saveApiKeyAndEnableAi(rawKey: String) = withContext(Dispatchers.IO) {
        secureApiKeyManager.saveApiKey(rawKey)
        preferences.setPreferOfflineMode(false)
        preferences.setAiProvider(AiProvider.AUTO)
    }

    fun clearApiKey() = secureApiKeyManager.clearApiKey()
    fun getMaskedApiKey(): String = secureApiKeyManager.getMaskedPreview()
    fun isOnline(): Boolean = geminiService.isOnline()

    suspend fun testSavedOrInputApiKey(inputKey: String?, providerOverride: AiProvider? = null): Result<String> {
        val cleanedInput = inputKey?.let { SecureApiKeyManager.sanitizeKey(it) }?.takeIf { it.isNotEmpty() }
        val key = cleanedInput ?: withContext(Dispatchers.IO) { secureApiKeyManager.getApiKey() }
        if (key.isNullOrEmpty()) {
            return Result.failure(IllegalStateException("পরীক্ষা করার জন্য কোনো API কী পাওয়া যায়নি।"))
        }
        val provider = if (cleanedInput != null && providerOverride == null) {
            AiProvider.AUTO
        } else {
            providerOverride ?: preferences.aiProvider.first()
        }
        return geminiService.testApiKey(key, provider)
    }

    suspend fun generateChapterStudyDraft(
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>
    ): Result<String> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI সহায়তা ব্যবহার করতে API কী সেটিংসে একটি কী সংরক্ষণ করুন।"))
        val provider = preferences.aiProvider.first()
        return geminiService.generateChapterStudyDraft(key, provider, subjectName, paperLabel, chapterTitle, existingTopics)
    }

    suspend fun generateFlashcardDrafts(
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>
    ): Result<List<FlashcardDraftItem>> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI ফ্ল্যাশকার্ড তৈরি করতে API কী সেটিংসে একটি কী সংরক্ষণ করুন।"))
        val provider = preferences.aiProvider.first()
        return geminiService.generateFlashcardDrafts(key, provider, subjectName, paperLabel, chapterTitle, existingTopics)
    }

    suspend fun generatePracticeQuestionDrafts(
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        questionType: String,
        existingTopics: List<String>
    ): Result<List<PracticeQuestionDraftItem>> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI প্রশ্ন তৈরি করতে API কী সেটিংসে একটি কী সংরক্ষণ করুন।"))
        val provider = preferences.aiProvider.first()
        return geminiService.generatePracticeQuestionDrafts(
            key,
            provider,
            subjectName,
            paperLabel,
            chapterTitle,
            questionType,
            existingTopics
        )
    }

    suspend fun generateSyllabusDraft(
        subjectName: String,
        paperLabel: String,
        chapterHint: String
    ): Result<List<SyllabusDraftItem>> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI সিলেবাস খসড়া তৈরি করতে API কী সংরক্ষণ করুন।"))
        val provider = preferences.aiProvider.first()
        return geminiService.generateSyllabusDraft(key, provider, subjectName, paperLabel, chapterHint)
    }

    suspend fun generateDailyAiInsight(localProgressSummary: String): Result<String> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI পরামর্শ পেতে API কী সংরক্ষণ করুন।"))
        val provider = preferences.aiProvider.first()
        return geminiService.generateDailyGuidanceInsight(key, provider, localProgressSummary)
    }

    suspend fun generateChapterSuggestions(
        subjectName: String,
        paperLabel: String,
        existingChapterTitles: List<String>,
        hint: String
    ): Result<List<ChapterDraftItem>> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI অধ্যায় সাজেশন পেতে API কী সেটিংসে একটি কী সংরক্ষণ করুন।"))
        val provider = preferences.aiProvider.first()
        return geminiService.generateChapterSuggestions(key, provider, subjectName, paperLabel, existingChapterTitles, hint)
    }
}
