package com.example.data.repository

import com.example.data.local.ApiKeyStatus
import com.example.data.local.ChapterDraftItem
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterWithDetails
import com.example.data.local.DailyIntensity
import com.example.data.local.DailyStudyGuidance
import com.example.data.local.StudyDao
import com.example.data.local.StudyDatabase
import com.example.data.local.StudySummaryStats
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithStats
import com.example.data.local.SyllabusDraftItem
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.ThemeMode
import com.example.data.local.VerificationStatus
import com.example.data.network.GeminiRestService
import com.example.data.preferences.AppPreferences
import com.example.data.security.SecureApiKeyManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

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
    val dailyIntensity: Flow<DailyIntensity> = preferences.dailyIntensity
    val preferOfflineMode: Flow<Boolean> = preferences.preferOfflineMode

    val apiKeyStatus: Flow<ApiKeyStatus> = combine(
        secureApiKeyManager.hasKeyFlow,
        preferences.preferOfflineMode
    ) { hasKey, offlinePreferred ->
        ApiKeyStatus(
            isSaved = hasKey,
            maskedPreview = if (hasKey) secureApiKeyManager.getMaskedPreview() else "সংরক্ষিত নয়",
            preferOfflineMode = offlinePreferred
        )
    }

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
    }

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
    }

    val dailyStudyGuidance: Flow<DailyStudyGuidance> = combine(
        dao.observeSubjects(),
        dao.observeAllChapters(),
        dao.observeAllTopics(),
        preferences.dailyIntensity
    ) { subjects, chapters, topics, intensity ->
        OfflineStudyGuidanceEngine.computeDailyGuidance(subjects, chapters, topics, intensity)
    }

    fun observeSubject(subjectId: Long): Flow<SubjectEntity?> = dao.observeSubjectById(subjectId)

    fun observeChaptersForSubject(subjectId: Long): Flow<List<ChapterEntity>> =
        dao.observeChaptersBySubject(subjectId)

    fun observeAllSubjects(): Flow<List<SubjectEntity>> = dao.observeSubjects()

    fun observeAllChapters(): Flow<List<ChapterEntity>> = dao.observeAllChapters()

    fun observeAllTopics(): Flow<List<SyllabusTopicEntity>> = dao.observeAllTopics()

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

    suspend fun setDailyIntensity(intensity: DailyIntensity) = preferences.setDailyIntensity(intensity)

    suspend fun setPreferOfflineMode(enabled: Boolean) = preferences.setPreferOfflineMode(enabled)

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
                chapterNumber = chapterNumber,
                titleBn = titleBn.trim(),
                summaryBn = summaryBn.trim(),
                verificationStatus = verificationStatus,
                orderIndex = nextOrder
            )
        )
    }

    suspend fun toggleChapterCompleted(chapterId: Long, isCompleted: Boolean) =
        dao.setChapterCompleted(chapterId, isCompleted)

    suspend fun toggleChapterBookmarked(chapterId: Long, isBookmarked: Boolean) =
        dao.setChapterBookmarked(chapterId, isBookmarked)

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
                chapterNumber = draft.chapterNumber,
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
        return dao.insertTopic(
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

    suspend fun toggleTopicCompleted(topicId: Long, isCompleted: Boolean) =
        dao.setTopicCompleted(topicId, isCompleted)

    suspend fun toggleTopicBookmarked(topicId: Long, isBookmarked: Boolean) =
        dao.setTopicBookmarked(topicId, isBookmarked)

    suspend fun setTopicVerification(topicId: Long, status: String) =
        dao.updateTopicVerification(topicId, status)

    suspend fun deleteTopic(topicId: Long) = dao.deleteTopicById(topicId)

    // Secure API Key Management
    fun saveApiKey(rawKey: String) = secureApiKeyManager.saveApiKey(rawKey)
    fun clearApiKey() = secureApiKeyManager.clearApiKey()
    fun getMaskedApiKey(): String = secureApiKeyManager.getMaskedPreview()
    fun isOnline(): Boolean = geminiService.isOnline()

    suspend fun testSavedOrInputApiKey(inputKey: String?): Result<String> {
        val key = inputKey?.trim()?.takeIf { it.isNotEmpty() } ?: secureApiKeyManager.getApiKey()
        if (key.isNullOrEmpty()) {
            return Result.failure(IllegalStateException("পরীক্ষা করার জন্য কোনো API কী পাওয়া যায়নি।"))
        }
        return geminiService.testApiKey(key)
    }

    suspend fun generateChapterStudyDraft(
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>
    ): Result<String> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI সহায়তা ব্যবহার করতে API কী সেটিংসে একটি কী সংরক্ষণ করুন।"))
        return geminiService.generateChapterStudyDraft(key, subjectName, paperLabel, chapterTitle, existingTopics)
    }

    suspend fun generateSyllabusDraft(
        subjectName: String,
        paperLabel: String,
        chapterHint: String
    ): Result<List<SyllabusDraftItem>> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI সিলেবাস খসড়া তৈরি করতে API কী সংরক্ষণ করুন।"))
        return geminiService.generateSyllabusDraft(key, subjectName, paperLabel, chapterHint)
    }

    suspend fun generateDailyAiInsight(localProgressSummary: String): Result<String> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI পরামর্শ পেতে API কী সংরক্ষণ করুন।"))
        return geminiService.generateDailyGuidanceInsight(key, localProgressSummary)
    }

    suspend fun generateChapterSuggestions(
        subjectName: String,
        paperLabel: String,
        existingChapterTitles: List<String>,
        hint: String
    ): Result<List<ChapterDraftItem>> {
        val key = secureApiKeyManager.getApiKey()
            ?: return Result.failure(IllegalStateException("AI অধ্যায় সাজেশন পেতে API কী সেটিংসে একটি কী সংরক্ষণ করুন।"))
        return geminiService.generateChapterSuggestions(key, subjectName, paperLabel, existingChapterTitles, hint)
    }
}
