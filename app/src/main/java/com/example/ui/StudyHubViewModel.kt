package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRuntimeConfig
import com.example.data.ai.ContextualAiSuggestionEngine
import com.example.data.ai.StudyHubAiRepository
import com.example.data.auth.GoogleAuthManager
import com.example.data.local.AiResponseCacheStore
import com.example.data.local.BackupExportManager
import com.example.data.local.BackupPreferencesSnapshot
import com.example.data.local.ChapterEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.StudyActivityDayEntity
import com.example.data.local.StudyDatabase
import com.example.data.local.StudyPreferencesData
import com.example.data.local.StudyPreferencesStore
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiContextSuggestionBundle
import com.example.domain.AiDailyTargetPlan
import com.example.domain.AiEngineMode
import com.example.domain.AiModelSelection
import com.example.domain.AiModeStatus
import com.example.domain.AiPlannedChapterItem
import com.example.domain.AiSuggestionActionType
import com.example.domain.AiSuggestionItem
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.AuthUserSummary
import com.example.domain.ChapterDraftItem
import com.example.domain.ChapterPriority
import com.example.domain.ChapterTopicAuditResult
import com.example.domain.ChapterWithDetails
import com.example.domain.DailyIntensity
import com.example.domain.DailyPlannerChatMessage
import com.example.domain.DailyRecommendationItem
import com.example.domain.DailyStudyGuidance
import com.example.domain.DailyTargetPlannerUiState
import com.example.domain.DailyTargetTopicItem
import com.example.domain.FlashcardDraftItem
import com.example.domain.FocusProblemItem
import com.example.domain.MaterialThemeStyle
import com.example.domain.PracticeQuestionDraftItem
import com.example.domain.QuestionType
import com.example.domain.RevisionAiGuideResult
import com.example.domain.RevisionConfidence
import com.example.domain.RevisionScopeMode
import com.example.domain.ChapterRevisionRecord
import com.example.domain.ScopedAiState
import com.example.domain.StudyStreakSummary
import com.example.domain.StudySummaryStats
import com.example.domain.SubjectDifficulty
import com.example.domain.SubjectDifficultyProfile
import com.example.domain.SubjectWithStats
import com.example.domain.SyllabusDraftItem
import com.example.domain.TextMergeMode
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.domain.UiLightingPalette
import com.example.domain.UiLightingPreset
import com.example.domain.VerificationStatus
import com.example.security.AppCheckDiagnosticInfo
import com.example.security.readLocalAppCheckMetadata
import com.example.security.verifyAppCheckTokenLive
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Immutable
data class StudyHubUiState(
    val isSeeded: Boolean = false,
    val preferences: StudyPreferencesData = StudyPreferencesData(),
    val authUser: AuthUserSummary? = null,
    val authLoading: Boolean = true,
    val authActionBusy: Boolean = false,
    val authError: String? = null,
    val cachedAiCount: Int = 0,
    val aiModeStatus: AiModeStatus = AiModeStatus(
        preferOfflineMode = false,
        isSignedIn = false,
        isAiActive = true,
        activeProviderLabel = "Firebase AI (লগইন ছাড়াই)",
        engineMode = AiEngineMode.FIREBASE_AI_LOGIC,
        hasCustomApiKey = false,
    ),
    val subjects: List<SubjectEntity> = emptyList(),
    val chapters: List<ChapterEntity> = emptyList(),
    val topics: List<SyllabusTopicEntity> = emptyList(),
    val flashcards: List<FlashcardEntity> = emptyList(),
    val practiceQuestions: List<PracticeQuestionEntity> = emptyList(),
    val activityDays: List<StudyActivityDayEntity> = emptyList(),
    val subjectsWithStats: List<SubjectWithStats> = emptyList(),
    val summaryStats: StudySummaryStats = StudySummaryStats(
        totalSubjects = 0,
        totalChapters = 0,
        completedChapters = 0,
        totalTopics = 0,
        completedTopics = 0,
        verifiedItemsCount = 0,
        unverifiedItemsCount = 0,
        savedNotesCount = 0,
        bookmarkedCount = 0,
        overallProgressFraction = 0f,
        overallPercent = 0,
    ),
    val dailyStudyGuidance: DailyStudyGuidance = GuidanceEngine.computeDailyGuidance(
        subjects = emptyList(),
        chapters = emptyList(),
        topics = emptyList(),
        intensity = DailyIntensity.BALANCED,
        targetDays = null,
    ),
    val focusProblems: List<FocusProblemItem> = emptyList(),
    val studyStreakSummary: StudyStreakSummary = GuidanceEngine.computeStudyStreak(emptyList()),
    val backupFeedbackState: AiTaskState<String> = AiTaskState.Idle,
    val aiPingState: AiTaskState<String> = AiTaskState.Idle,
    val appCheckDiagnostic: AppCheckDiagnosticInfo = AppCheckDiagnosticInfo(),
    val isCheckingAppCheck: Boolean = false,
    val dailyAiInsightState: AiTaskState<String> = AiTaskState.Idle,
    val chapterAiDraftState: ScopedAiState<String> = ScopedAiState(-1L, AiTaskState.Idle),
    val topicAuditState: ScopedAiState<ChapterTopicAuditResult> = ScopedAiState(-1L, AiTaskState.Idle),
    val syllabusAiDraftState: ScopedAiState<List<SyllabusDraftItem>> = ScopedAiState(-1L, AiTaskState.Idle),
    val chapterSuggestionState: ScopedAiState<List<ChapterDraftItem>> = ScopedAiState(-1L, AiTaskState.Idle),
    val flashcardDraftState: ScopedAiState<List<FlashcardDraftItem>> = ScopedAiState(-1L, AiTaskState.Idle),
    val practiceDraftState: ScopedAiState<List<PracticeQuestionDraftItem>> = ScopedAiState(-1L, AiTaskState.Idle),
    val liveAiQuizState: AiTaskState<List<PracticeQuestionDraftItem>> = AiTaskState.Idle,
    val savedLiveDraftIds: Set<String> = emptySet(),
    val quizAnalysisState: AiTaskState<String> = AiTaskState.Idle,
    val dailyTargetPlanner: DailyTargetPlannerUiState = DailyTargetPlannerUiState(),
    val revisionRecords: Map<Long, ChapterRevisionRecord> = emptyMap(),
    val revisionAiGuideState: AiTaskState<RevisionAiGuideResult> = AiTaskState.Idle,
    val subjectDifficultyProfiles: Map<Long, SubjectDifficultyProfile> = emptyMap(),
    val contextSuggestionsBySurface: Map<AiSuggestionSurface, ScopedAiState<AiContextSuggestionBundle>> = emptyMap(),
    val isRefreshingApp: Boolean = false,
) {
    fun suggestionStateFor(
        surface: AiSuggestionSurface,
        scopeId: Long = -1L,
    ): AiTaskState<AiContextSuggestionBundle> {
        val entry = contextSuggestionsBySurface[surface] ?: return AiTaskState.Idle
        return if (scopeId == -1L || entry.targetId == scopeId) entry.state else AiTaskState.Idle
    }
}

class StudyHubViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = StudyDatabase.getInstance(application).studyDao()
    private val prefsStore = StudyPreferencesStore(application)
    private val cacheStore = AiResponseCacheStore(application)
    private val aiRepository = StudyHubAiRepository(cacheStore)
    private val authManager = GoogleAuthManager(application)

    private val isSeeded = MutableStateFlow(false)
    private val authUserFlow = MutableStateFlow<AuthUserSummary?>(null)
    private val authLoading = MutableStateFlow(true)
    private val authActionBusy = MutableStateFlow(false)
    private val authError = MutableStateFlow<String?>(null)
    private val cachedAiCount = MutableStateFlow(0)
    private val backupFeedbackState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    private val aiPingState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    private val appCheckDiagnosticState = MutableStateFlow(readLocalAppCheckMetadata(application))
    private val isCheckingAppCheck = MutableStateFlow(false)
    private val dailyAiInsightState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    private val chapterAiDraftState = MutableStateFlow(ScopedAiState<String>(-1L, AiTaskState.Idle))
    private val topicAuditState = MutableStateFlow(ScopedAiState<ChapterTopicAuditResult>(-1L, AiTaskState.Idle))
    private val syllabusAiDraftState = MutableStateFlow(ScopedAiState<List<SyllabusDraftItem>>(-1L, AiTaskState.Idle))
    private val chapterSuggestionState = MutableStateFlow(ScopedAiState<List<ChapterDraftItem>>(-1L, AiTaskState.Idle))
    private val flashcardDraftState = MutableStateFlow(ScopedAiState<List<FlashcardDraftItem>>(-1L, AiTaskState.Idle))
    private val practiceDraftState = MutableStateFlow(ScopedAiState<List<PracticeQuestionDraftItem>>(-1L, AiTaskState.Idle))
    private val quizAiSessionState = MutableStateFlow(QuizAiSessionSnapshot())
    private val revisionSessionState = MutableStateFlow(RevisionSessionSnapshot())
    private val uxSessionState = MutableStateFlow(StudyUxSessionSnapshot())
    private val dailyTargetPlannerState = MutableStateFlow(DailyTargetPlannerUiState())
    private val isRefreshingApp = MutableStateFlow(false)

    private data class QuizAiSessionSnapshot(
        val liveQuiz: AiTaskState<List<PracticeQuestionDraftItem>> = AiTaskState.Idle,
        val savedIds: Set<String> = emptySet(),
        val analysis: AiTaskState<String> = AiTaskState.Idle,
    )

    private data class RevisionSessionSnapshot(
        val records: Map<Long, ChapterRevisionRecord> = emptyMap(),
        val aiGuide: AiTaskState<RevisionAiGuideResult> = AiTaskState.Idle,
    )

    private data class StudyUxSessionSnapshot(
        val manualDifficulties: Map<Long, SubjectDifficulty> = emptyMap(),
        val suggestionsBySurface: Map<AiSuggestionSurface, ScopedAiState<AiContextSuggestionBundle>> = emptyMap(),
    )

    private var activeChapterDraftTargetId: Long = -1L
    private var activeTopicAuditTargetId: Long = -1L
    private var activeSyllabusDraftTargetId: Long = -1L
    private var activeChapterSuggestionTargetId: Long = -1L
    private var activeFlashcardDraftTargetId: Long = -1L
    private var activePracticeDraftTargetId: Long = -1L

    private val dailyLockMutex = Mutex()

    private var pingJob: Job? = null
    private var appCheckProbeJob: Job? = null
    private var dailyInsightJob: Job? = null
    private var dailyPlannerJob: Job? = null
    private var extraStudyJob: Job? = null
    private var chapterDraftJob: Job? = null
    private var topicAuditJob: Job? = null
    private var syllabusDraftJob: Job? = null
    private var chapterSuggestionJob: Job? = null
    private var flashcardDraftJob: Job? = null
    private var practiceDraftJob: Job? = null
    private var liveQuizJob: Job? = null
    private var quizAnalysisJob: Job? = null
    private var revisionGuideJob: Job? = null
    private val suggestionJobs = mutableMapOf<AiSuggestionSurface, Job>()

    private data class CoreDbSnapshot(
        val subjects: List<SubjectEntity>,
        val chapters: List<ChapterEntity>,
        val topics: List<SyllabusTopicEntity>,
        val flashcards: List<FlashcardEntity>,
        val practiceQuestions: List<PracticeQuestionEntity>,
        val activityDays: List<StudyActivityDayEntity>,
    )

    private data class AuthStatusSnapshot(
        val user: AuthUserSummary?,
        val loading: Boolean,
        val busy: Boolean,
        val error: String?,
        val cachedCount: Int,
        val prefs: StudyPreferencesData,
        val seeded: Boolean,
    )

    private data class AiAndFeedbackSnapshot(
        val backup: AiTaskState<String>,
        val ping: AiTaskState<String>,
        val appCheckDiag: AppCheckDiagnosticInfo,
        val checkingAppCheck: Boolean,
        val dailyInsight: AiTaskState<String>,
        val chapterDraft: ScopedAiState<String>,
        val topicAudit: ScopedAiState<ChapterTopicAuditResult>,
        val syllabusDraft: ScopedAiState<List<SyllabusDraftItem>>,
        val chapterSug: ScopedAiState<List<ChapterDraftItem>>,
        val flashcardDraft: ScopedAiState<List<FlashcardDraftItem>>,
        val practiceDraft: ScopedAiState<List<PracticeQuestionDraftItem>>,
        val refreshing: Boolean,
    )

    private val coreDbFlow = combine(
        dao.observeSubjects(),
        dao.observeChapters(),
        dao.observeTopics(),
        dao.observeFlashcards(),
        dao.observePracticeQuestions(),
        dao.observeActivityDays(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CoreDbSnapshot(
            subjects = values[0] as List<SubjectEntity>,
            chapters = values[1] as List<ChapterEntity>,
            topics = values[2] as List<SyllabusTopicEntity>,
            flashcards = values[3] as List<FlashcardEntity>,
            practiceQuestions = values[4] as List<PracticeQuestionEntity>,
            activityDays = values[5] as List<StudyActivityDayEntity>,
        )
    }

    private val authStatusFlow = combine(
        authUserFlow,
        authLoading,
        authActionBusy,
        authError,
        cachedAiCount,
        prefsStore.preferencesFlow,
        isSeeded,
    ) { values ->
        AuthStatusSnapshot(
            user = values[0] as AuthUserSummary?,
            loading = values[1] as Boolean,
            busy = values[2] as Boolean,
            error = values[3] as String?,
            cachedCount = values[4] as Int,
            prefs = values[5] as StudyPreferencesData,
            seeded = values[6] as Boolean,
        )
    }

    private val aiAndFeedbackFlow = combine(
        backupFeedbackState,
        aiPingState,
        appCheckDiagnosticState,
        isCheckingAppCheck,
        dailyAiInsightState,
        chapterAiDraftState,
        topicAuditState,
        syllabusAiDraftState,
        chapterSuggestionState,
        flashcardDraftState,
        practiceDraftState,
        isRefreshingApp,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        AiAndFeedbackSnapshot(
            backup = values[0] as AiTaskState<String>,
            ping = values[1] as AiTaskState<String>,
            appCheckDiag = values[2] as AppCheckDiagnosticInfo,
            checkingAppCheck = values[3] as Boolean,
            dailyInsight = values[4] as AiTaskState<String>,
            chapterDraft = values[5] as ScopedAiState<String>,
            topicAudit = values[6] as ScopedAiState<ChapterTopicAuditResult>,
            syllabusDraft = values[7] as ScopedAiState<List<SyllabusDraftItem>>,
            chapterSug = values[8] as ScopedAiState<List<ChapterDraftItem>>,
            flashcardDraft = values[9] as ScopedAiState<List<FlashcardDraftItem>>,
            practiceDraft = values[10] as ScopedAiState<List<PracticeQuestionDraftItem>>,
            refreshing = values[11] as Boolean,
        )
    }

    private data class DerivedStudyCoreSnapshot(
        val db: CoreDbSnapshot,
        val subjectsWithStats: List<SubjectWithStats>,
        val summaryStats: StudySummaryStats,
        val dailyGuidance: DailyStudyGuidance,
        val focusProblems: List<FocusProblemItem>,
        val studyStreakSummary: StudyStreakSummary,
        val difficultyProfiles: Map<Long, SubjectDifficultyProfile>,
    )

    private val planningPrefsFlow = prefsStore.preferencesFlow
        .map { Triple(it.dailyIntensity, it.targetDays, it.dailyStudyMinutes) }
        .distinctUntilChanged()

    private val revisionRecordsFlow = revisionSessionState
        .map { it.records }
        .distinctUntilChanged()

    private val manualDifficultiesFlow = uxSessionState
        .map { it.manualDifficulties }
        .distinctUntilChanged()

    private val activePlanFlow = dailyTargetPlannerState
        .map { it.activePlan }
        .distinctUntilChanged()

    private val derivedCoreFlow = combine(
        coreDbFlow,
        planningPrefsFlow,
        revisionRecordsFlow,
        manualDifficultiesFlow,
        activePlanFlow,
    ) { dbSnap, prefTriple, revisionRecords, manualDifficulties, activePlan ->
        val (dailyIntensity, targetDays, dailyStudyMinutes) = prefTriple
        val subjects = dbSnap.subjects
        val chapters = dbSnap.chapters
        val topics = dbSnap.topics
        val flashcards = dbSnap.flashcards
        val practiceQuestions = dbSnap.practiceQuestions
        val activityDays = dbSnap.activityDays

        val chaptersBySubject = chapters.groupBy { it.subjectId }
        val topicsByChapter = topics.groupBy { it.chapterId }
        val difficultyProfiles = GuidanceEngine.computeSubjectDifficultyProfiles(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            manualDifficulties = manualDifficulties,
            revisionRecords = revisionRecords,
            flashcards = flashcards,
            practiceQuestions = practiceQuestions,
        )

        val subjectsWithStats = subjects.map { subject ->
            val subChapters = chaptersBySubject[subject.id].orEmpty()
            val subTopics = subChapters.flatMap { topicsByChapter[it.id].orEmpty() }
            val completedChapters = subChapters.count { it.isCompleted }
            val completedTopics = subTopics.count { it.isCompleted }
            val fraction = when {
                subTopics.isNotEmpty() -> completedTopics.toFloat() / subTopics.size.toFloat()
                subChapters.isNotEmpty() -> completedChapters.toFloat() / subChapters.size.toFloat()
                else -> 0f
            }
            val diffProfile = difficultyProfiles[subject.id]
            SubjectWithStats(
                subject = subject,
                totalChapters = subChapters.size,
                completedChapters = completedChapters,
                totalTopics = subTopics.size,
                completedTopics = completedTopics,
                bookmarkedChapters = subChapters.count { it.isBookmarked },
                notesCount = subChapters.count { it.noteText.isNotBlank() },
                verifiedChapters = subChapters.count { it.verificationStatus == VerificationStatus.USER_VERIFIED },
                progressFraction = fraction,
                progressPercent = (fraction * 100f).roundToInt().coerceIn(0, 100),
                manualDifficulty = diffProfile?.manualDifficulty ?: GuidanceEngine.defaultDifficultyForSubject(subject),
                effectiveDifficulty = diffProfile?.effectiveDifficulty ?: GuidanceEngine.defaultDifficultyForSubject(subject),
                isDifficultyAutoAdjusted = diffProfile?.autoAdjusted ?: false,
                difficultyAutoNoteBn = diffProfile?.autoReasonBn.orEmpty(),
            )
        }

        val completedChCount = chapters.count { it.isCompleted }
        val completedTopCount = topics.count { it.isCompleted }
        val overallFraction = when {
            topics.isNotEmpty() -> completedTopCount.toFloat() / topics.size.toFloat()
            chapters.isNotEmpty() -> completedChCount.toFloat() / chapters.size.toFloat()
            else -> 0f
        }

        val summaryStats = StudySummaryStats(
            totalSubjects = subjects.size,
            totalChapters = chapters.size,
            completedChapters = completedChCount,
            totalTopics = topics.size,
            completedTopics = completedTopCount,
            verifiedItemsCount =
                chapters.count { it.verificationStatus == VerificationStatus.USER_VERIFIED } +
                    topics.count { it.verificationStatus == VerificationStatus.USER_VERIFIED },
            unverifiedItemsCount =
                chapters.count { it.verificationStatus != VerificationStatus.USER_VERIFIED } +
                    topics.count { it.verificationStatus != VerificationStatus.USER_VERIFIED },
            savedNotesCount = chapters.count { it.noteText.isNotBlank() },
            bookmarkedCount =
                chapters.count { it.isBookmarked } +
                    topics.count { it.isBookmarked } +
                    practiceQuestions.count { it.isBookmarked },
            overallProgressFraction = overallFraction,
            overallPercent = (overallFraction * 100f).roundToInt().coerceIn(0, 100),
        )

        val todayKey = GuidanceEngine.todayDateKey()
        val activeLockedPlan = activePlan?.takeIf { it.dateKey == todayKey }
        val resolvedLocked = activeLockedPlan?.let { plan ->
            GuidanceEngine.resolveLockedDailyGuidance(
                plan = plan,
                subjects = subjects,
                chapters = chapters,
                topics = topics,
                intensity = dailyIntensity,
                targetDays = targetDays,
                preferredDailyMinutes = dailyStudyMinutes,
                difficultyProfiles = difficultyProfiles,
            )
        }

        val computedDailyGuidance = resolvedLocked ?: GuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            intensity = dailyIntensity,
            targetDays = targetDays,
            difficultyProfiles = difficultyProfiles,
            preferredDailyMinutes = dailyStudyMinutes,
        )

        DerivedStudyCoreSnapshot(
            db = dbSnap,
            subjectsWithStats = subjectsWithStats,
            summaryStats = summaryStats,
            dailyGuidance = computedDailyGuidance,
            focusProblems = GuidanceEngine.computeFocusProblems(subjects, chapters, topics),
            studyStreakSummary = GuidanceEngine.computeStudyStreak(activityDays),
            difficultyProfiles = difficultyProfiles,
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<StudyHubUiState> = combine(
        derivedCoreFlow,
        authStatusFlow,
        aiAndFeedbackFlow,
        combine(quizAiSessionState, revisionSessionState, uxSessionState) { q, r, u -> Triple(q, r, u) },
        dailyTargetPlannerState,
    ) { coreSnap, authSnap, aiSnap, sessionTriple, plannerSnap ->
        val (quizAiSnap, revisionSnap, uxSnap) = sessionTriple
        val dbSnap = coreSnap.db

        val isSignedIn = authSnap.user != null
        val engineMode = authSnap.prefs.aiEngineMode
        val hasCustomKey = authSnap.prefs.customGeminiApiKey.isNotBlank()
        val isAiActive = !authSnap.prefs.preferOfflineMode &&
            (engineMode == AiEngineMode.FIREBASE_AI_LOGIC || hasCustomKey)
        val providerLabel = when {
            authSnap.prefs.preferOfflineMode -> "অফলাইন মোড"
            engineMode == AiEngineMode.CUSTOM_API_KEY && !hasCustomKey -> "নিজস্ব API Key প্রয়োজন"
            engineMode == AiEngineMode.CUSTOM_API_KEY -> "নিজস্ব Gemini API Key সক্রিয়"
            else -> "Firebase AI (লগইন ছাড়াই)"
        }

        StudyHubUiState(
            isSeeded = authSnap.seeded,
            preferences = authSnap.prefs,
            authUser = authSnap.user,
            authLoading = authSnap.loading,
            authActionBusy = authSnap.busy,
            authError = authSnap.error,
            cachedAiCount = authSnap.cachedCount,
            aiModeStatus = AiModeStatus(
                preferOfflineMode = authSnap.prefs.preferOfflineMode,
                isSignedIn = isSignedIn,
                isAiActive = isAiActive,
                activeProviderLabel = providerLabel,
                engineMode = engineMode,
                modelSelection = authSnap.prefs.aiModelSelection,
                hasCustomApiKey = hasCustomKey,
            ),
            subjects = dbSnap.subjects,
            chapters = dbSnap.chapters,
            topics = dbSnap.topics,
            flashcards = dbSnap.flashcards,
            practiceQuestions = dbSnap.practiceQuestions,
            activityDays = dbSnap.activityDays,
            subjectsWithStats = coreSnap.subjectsWithStats,
            summaryStats = coreSnap.summaryStats,
            dailyStudyGuidance = coreSnap.dailyGuidance,
            focusProblems = coreSnap.focusProblems,
            studyStreakSummary = coreSnap.studyStreakSummary,
            backupFeedbackState = aiSnap.backup,
            aiPingState = aiSnap.ping,
            appCheckDiagnostic = aiSnap.appCheckDiag,
            isCheckingAppCheck = aiSnap.checkingAppCheck,
            dailyAiInsightState = aiSnap.dailyInsight,
            chapterAiDraftState = aiSnap.chapterDraft,
            topicAuditState = aiSnap.topicAudit,
            syllabusAiDraftState = aiSnap.syllabusDraft,
            chapterSuggestionState = aiSnap.chapterSug,
            flashcardDraftState = aiSnap.flashcardDraft,
            practiceDraftState = aiSnap.practiceDraft,
            liveAiQuizState = quizAiSnap.liveQuiz,
            savedLiveDraftIds = quizAiSnap.savedIds,
            quizAnalysisState = quizAiSnap.analysis,
            dailyTargetPlanner = plannerSnap,
            revisionRecords = revisionSnap.records,
            revisionAiGuideState = revisionSnap.aiGuide,
            subjectDifficultyProfiles = coreSnap.difficultyProfiles,
            contextSuggestionsBySurface = uxSnap.suggestionsBySurface,
            isRefreshingApp = aiSnap.refreshing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyHubUiState(),
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            dao.seedStarterCurriculum()
            isSeeded.value = true
        }

        viewModelScope.launch {
            authManager.observeAuthUser().collect { user ->
                authUserFlow.value = user
                authLoading.value = false
                val scope = activeCacheScope(user)
                cachedAiCount.value = withContext(Dispatchers.IO) {
                    aiRepository.countCacheForUser(scope)
                }
                val loadedRevisions = withContext(Dispatchers.IO) {
                    val primary = aiRepository.loadRevisionRecords(scope)
                    if (primary.isEmpty() && user != null) {
                        val guest = aiRepository.loadRevisionRecords("local_guest")
                        if (guest.isNotEmpty()) {
                            aiRepository.saveRevisionRecords(scope, guest)
                            guest
                        } else {
                            primary
                        }
                    } else {
                        primary
                    }
                }
                val loadedDifficulties = withContext(Dispatchers.IO) {
                    val primary = aiRepository.loadSubjectDifficulties(scope)
                    if (primary.isEmpty() && user != null) {
                        val guest = aiRepository.loadSubjectDifficulties("local_guest")
                        if (guest.isNotEmpty()) {
                            aiRepository.saveSubjectDifficulties(scope, guest)
                            guest
                        } else {
                            primary
                        }
                    } else {
                        primary
                    }
                }
                revisionSessionState.value = revisionSessionState.value.copy(records = loadedRevisions)
                uxSessionState.value = uxSessionState.value.copy(manualDifficulties = loadedDifficulties)
                dailyLockMutex.withLock {
                    val todayKey = GuidanceEngine.todayDateKey()
                    val current = dailyTargetPlannerState.value.activePlan
                    if (current == null || current.dateKey != todayKey) {
                        val savedPlan = withContext(Dispatchers.IO) {
                            aiRepository.loadActiveDailyPlanWithGuestFallback(
                                uidScope = scope,
                                todayDateKey = todayKey,
                            )
                        }
                        if (savedPlan != null) {
                            dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                                activePlan = savedPlan,
                            )
                        }
                    } else if (user != null) {
                        withContext(Dispatchers.IO) {
                            if (aiRepository.loadActiveDailyPlan(scope, todayKey) == null) {
                                aiRepository.saveActiveDailyPlan(scope, current)
                            }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            authManager.attemptAutoSignIn()
            authLoading.value = false
        }

        // Automatically lock today's initial offline target once seeded (and whenever reset/date changes)
        // so completing a chapter or topic never auto-pulls tomorrow's tasks into today's list.
        viewModelScope.launch {
            combine(
                coreDbFlow,
                authStatusFlow,
                dailyTargetPlannerState.map { it.activePlan?.dateKey }.distinctUntilChanged(),
            ) { dbSnap, authSnap, _ ->
                dbSnap to authSnap
            }.collect { (dbSnap, authSnap) ->
                if (!authSnap.seeded || dbSnap.subjects.isEmpty() || dbSnap.chapters.isEmpty()) return@collect
                val scope = activeCacheScope(authSnap.user)
                dailyLockMutex.withLock {
                    ensureTodayLockedPlanLocked(
                        scopeOverride = scope,
                        subjectsOverride = dbSnap.subjects,
                        chaptersOverride = dbSnap.chapters,
                        topicsOverride = dbSnap.topics,
                        prefsOverride = authSnap.prefs,
                    )
                }
            }
        }
    }

    // Lookup helpers
    fun getSubjectById(subjectId: Long): SubjectEntity? =
        uiState.value.subjects.firstOrNull { it.id == subjectId }

    fun getChaptersForSubject(subjectId: Long): List<ChapterEntity> =
        uiState.value.chapters
            .filter { it.subjectId == subjectId }
            .sortedWith(compareBy<ChapterEntity> { it.orderIndex }.thenBy { it.chapterNumber })

    fun getChapterDetails(chapterId: Long): ChapterWithDetails? {
        val state = uiState.value
        val chapter = state.chapters.firstOrNull { it.id == chapterId } ?: return null
        val subject = state.subjects.firstOrNull { it.id == chapter.subjectId } ?: return null
        val chTopics = state.topics
            .filter { it.chapterId == chapterId }
            .sortedWith(compareBy<SyllabusTopicEntity> { it.orderIndex }.thenBy { it.id })
        return ChapterWithDetails(
            chapter = chapter,
            subject = subject,
            topics = chTopics,
            completedTopicCount = chTopics.count { it.isCompleted },
            totalTopicCount = chTopics.size,
        )
    }

    fun getFlashcardsForChapter(chapterId: Long): List<FlashcardEntity> =
        uiState.value.flashcards.filter { it.chapterId == chapterId }

    fun getPracticeQuestionsForChapter(chapterId: Long): List<PracticeQuestionEntity> =
        uiState.value.practiceQuestions.filter { it.chapterId == chapterId }

    // Theme & Preferences
    fun cycleThemeMode() {
        val next = when (uiState.value.preferences.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsStore.setThemeMode(mode) }
    }

    fun setMaterialThemeStyle(style: MaterialThemeStyle) {
        viewModelScope.launch { prefsStore.setMaterialThemeStyle(style) }
    }

    fun setThemeColorPreset(preset: ThemeColorPreset) {
        viewModelScope.launch { prefsStore.setThemeColorPreset(preset) }
    }

    fun setCustomAccentColor(argb: Long) {
        viewModelScope.launch { prefsStore.setCustomAccentColorArgb(argb) }
    }

    fun setTextMergeMode(mode: TextMergeMode) {
        viewModelScope.launch { prefsStore.setTextMergeMode(mode) }
    }

    fun setProfessionalTextMergeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setProfessionalTextMergeEnabled(enabled) }
    }

    fun applyUiLightingPreset(preset: UiLightingPreset) {
        viewModelScope.launch { prefsStore.applyUiPreset(preset) }
    }

    fun setUiLightingPalette(palette: UiLightingPalette) {
        viewModelScope.launch { prefsStore.setUiPalette(palette) }
    }

    fun setEdgeGlowEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setEdgeGlowEnabled(enabled) }
    }

    fun setGradientLightingEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setGradientLightingEnabled(enabled) }
    }

    fun setGlassmorphismEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setGlassmorphismEnabled(enabled) }
    }

    fun setCardTransparency(transparency: Float) {
        viewModelScope.launch { prefsStore.setCardTransparency(transparency) }
    }

    fun setGlassBlurLevel(level: Float) {
        viewModelScope.launch { prefsStore.setGlassBlurLevel(level) }
    }

    fun setGlowIntensity(intensity: Float) {
        viewModelScope.launch { prefsStore.setGlowIntensity(intensity) }
    }

    fun setAnimationSpeed(speed: Float) {
        viewModelScope.launch { prefsStore.setAnimationSpeed(speed) }
    }

    fun setTouchSpotlightEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setTouchSpotlightEnabled(enabled) }
    }

    fun resetUiCustomization() {
        viewModelScope.launch { prefsStore.resetUiEffects() }
    }

    fun setDailyIntensity(intensity: DailyIntensity) {
        viewModelScope.launch {
            prefsStore.setDailyIntensity(intensity)
            prefsStore.setTargetDays(null)
            clearNonAiLockedPlanIfActive()
        }
    }

    fun setTargetDays(days: Int?) {
        viewModelScope.launch {
            prefsStore.setTargetDays(days)
            clearNonAiLockedPlanIfActive()
        }
    }

    fun setOfflineMode(enableOffline: Boolean) {
        viewModelScope.launch {
            prefsStore.setPreferOfflineMode(enableOffline)
            if (enableOffline) {
                authError.value = null
            }
        }
    }

    fun setOnlineMode(enableOnline: Boolean, activityContext: Context? = null) {
        if (!enableOnline) {
            setOfflineMode(true)
            return
        }
        viewModelScope.launch {
            prefsStore.setPreferOfflineMode(false)
        }
    }

    fun setAiEngineMode(mode: AiEngineMode) {
        viewModelScope.launch {
            prefsStore.setAiEngineMode(mode)
            aiPingState.value = AiTaskState.Idle
        }
    }

    fun setAiModelSelection(selection: AiModelSelection) {
        viewModelScope.launch {
            prefsStore.setAiModelSelection(selection)
            aiPingState.value = AiTaskState.Idle
        }
    }

    fun saveCustomGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            prefsStore.saveCustomGeminiApiKey(apiKey)
            aiPingState.value = AiTaskState.Idle
            backupFeedbackState.value = if (apiKey.trim().isNotBlank()) {
                AiTaskState.Success("নিজস্ব Gemini API Key সংরক্ষণ ও সক্রিয় করা হয়েছে।")
            } else {
                AiTaskState.Success("কাস্টম API Key মুছে Firebase AI মোড চালু করা হয়েছে।")
            }
        }
    }

    fun clearCustomGeminiApiKey() {
        viewModelScope.launch {
            prefsStore.clearCustomGeminiApiKey()
            aiPingState.value = AiTaskState.Idle
            backupFeedbackState.value = AiTaskState.Success("কাস্টম API Key মুছে ফেলা হয়েছে।")
        }
    }

    // Auth
    fun signInWithGoogle(activityContext: Context) {
        if (authActionBusy.value) return
        viewModelScope.launch {
            authActionBusy.value = true
            authError.value = null
            when (val result = authManager.signInWithGoogle(activityContext)) {
                is GoogleAuthManager.SignInResult.Success -> {
                    authUserFlow.value = result.user
                    prefsStore.setPreferOfflineMode(false)
                    cachedAiCount.value = withContext(Dispatchers.IO) {
                        aiRepository.countCacheForUser(result.user.uid)
                    }
                    dailyLockMutex.withLock {
                        val todayKey = GuidanceEngine.todayDateKey()
                        val current = dailyTargetPlannerState.value.activePlan
                        if (current != null && current.dateKey == todayKey) {
                            withContext(Dispatchers.IO) {
                                aiRepository.saveActiveDailyPlan(result.user.uid, current)
                            }
                        }
                    }
                }
                is GoogleAuthManager.SignInResult.Cancelled -> Unit
                is GoogleAuthManager.SignInResult.Error -> {
                    authError.value = result.message
                }
            }
            authActionBusy.value = false
        }
    }

    fun signOutAccount() {
        if (authActionBusy.value) return
        viewModelScope.launch {
            authActionBusy.value = true
            authManager.signOut()
            authError.value = null
            dailyAiInsightState.value = AiTaskState.Idle
            clearChapterAiDraft()
            clearTopicAudit()
            clearSyllabusAiDraft()
            clearChapterSuggestions()
            clearFlashcardDrafts()
            clearPracticeDrafts()
            clearLiveAiQuiz()
            clearQuizWeaknessAnalysis()
            clearRevisionAiGuide()
            val guestRevisions = withContext(Dispatchers.IO) {
                aiRepository.loadRevisionRecords("local_guest")
            }
            val guestDifficulties = withContext(Dispatchers.IO) {
                aiRepository.loadSubjectDifficulties("local_guest")
            }
            revisionSessionState.value = RevisionSessionSnapshot(records = guestRevisions)
            suggestionJobs.values.forEach { it.cancel() }
            suggestionJobs.clear()
            uxSessionState.value = StudyUxSessionSnapshot(manualDifficulties = guestDifficulties)
            dailyPlannerJob?.cancel()
            extraStudyJob?.cancel()
            dailyLockMutex.withLock {
                dailyTargetPlannerState.value = DailyTargetPlannerUiState()
            }
            aiPingState.value = AiTaskState.Idle
            authActionBusy.value = false
        }
    }

    fun clearAuthError() {
        authError.value = null
    }

    fun clearMyAiCache() {
        val scope = activeCacheScope()
        cachedAiCount.value = 0
        backupFeedbackState.value = AiTaskState.Success("AI ক্যাশ পরিষ্কার করা হয়েছে।")
        viewModelScope.launch(Dispatchers.IO) {
            aiRepository.clearCacheForUser(scope)
        }
    }

    fun refreshApp(showFeedback: Boolean = false) {
        if (isRefreshingApp.value) return
        viewModelScope.launch {
            isRefreshingApp.value = true
            aiPingState.value = AiTaskState.Idle
            val scope = activeCacheScope()
            cachedAiCount.value = withContext(Dispatchers.IO) {
                aiRepository.countCacheForUser(scope)
            }
            val revRecords = withContext(Dispatchers.IO) { aiRepository.loadRevisionRecords(scope) }
            val loadedDifficulties = withContext(Dispatchers.IO) { aiRepository.loadSubjectDifficulties(scope) }
            revisionSessionState.value = revisionSessionState.value.copy(records = revRecords)
            uxSessionState.value = uxSessionState.value.copy(manualDifficulties = loadedDifficulties)
            ensureTodayLockedPlanBeforeMutation()
            delay(250)
            isRefreshingApp.value = false
            if (showFeedback) {
                backupFeedbackState.value = AiTaskState.Success(
                    "অ্যাপ রিফ্রেশ সম্পন্ন হয়েছে (সকল নোট ও অগ্রগতি অক্ষুণ্ণ রয়েছে)।"
                )
            }
        }
    }

    // Study activity recording
    private suspend fun recordActivityTodayLocked() {
        val todayKey = GuidanceEngine.todayDateKey()
        val existing = dao.getActivityDay(todayKey)
        dao.upsertActivityDay(
            StudyActivityDayEntity(
                dateKey = todayKey,
                completedCount = (existing?.completedCount ?: 0) + 1,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    fun recordStudyActivityToday() {
        viewModelScope.launch(Dispatchers.IO) {
            recordActivityTodayLocked()
        }
    }

    // Subject CRUD
    fun setSubjectDifficulty(subjectId: Long, difficulty: SubjectDifficulty) {
        val scope = activeCacheScope()
        val updated = uxSessionState.value.manualDifficulties.toMutableMap()
        updated[subjectId] = difficulty
        uxSessionState.value = uxSessionState.value.copy(manualDifficulties = updated)
        viewModelScope.launch(Dispatchers.IO) {
            aiRepository.saveSubjectDifficulties(scope, updated)
        }
    }

    fun addSubject(
        nameBn: String,
        paperLabel: String,
        category: String,
        codeLabel: String,
        difficulty: SubjectDifficulty? = null,
    ) {
        val cleanName = nameBn.trim()
        if (cleanName.isEmpty()) return
        val scope = activeCacheScope()
        viewModelScope.launch(Dispatchers.IO) {
            val nextOrder = (uiState.value.subjects.maxOfOrNull { it.displayOrder } ?: 0) + 1
            val insertedId = dao.insertSubject(
                SubjectEntity(
                    nameBn = cleanName,
                    paperLabel = paperLabel.ifBlank { "আবশ্যিক" },
                    category = category.ifBlank { "ব্যবসায় শিক্ষা" },
                    codeLabel = codeLabel.trim().ifBlank { "কাস্টম" },
                    displayOrder = nextOrder,
                    isStarterTemplate = false,
                )
            )
            if (difficulty != null && insertedId > 0L) {
                val updated = uxSessionState.value.manualDifficulties.toMutableMap()
                updated[insertedId] = difficulty
                uxSessionState.value = uxSessionState.value.copy(manualDifficulties = updated)
                aiRepository.saveSubjectDifficulties(scope, updated)
            }
        }
    }

    fun deleteSubject(subjectId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteSubjectById(subjectId)
        }
    }

    // Chapter CRUD
    fun addChapter(subjectId: Long, chapterNumber: Int, titleBn: String, summaryBn: String) {
        val cleanTitle = titleBn.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getChaptersForSubject(subjectId)
            val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: 0) + 1
            dao.insertChapter(
                ChapterEntity(
                    subjectId = subjectId,
                    chapterNumber = maxOf(1, chapterNumber),
                    titleBn = cleanTitle,
                    summaryBn = summaryBn.trim(),
                    verificationStatus = VerificationStatus.USER_VERIFIED,
                    orderIndex = nextOrder,
                    priorityLevel = ChapterPriority.NORMAL,
                )
            )
        }
    }

    fun toggleChapterCompleted(chapterId: Long, completed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            ensureTodayLockedPlanBeforeMutation()
            val ch = dao.getChapterById(chapterId) ?: return@launch
            dao.updateChapter(ch.copy(isCompleted = completed))
            dao.setTopicsCompletedForChapter(chapterId, completed)
            if (completed) {
                recordActivityTodayLocked()
            }
        }
    }

    fun toggleChapterBookmarked(chapterId: Long, bookmarked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val ch = dao.getChapterById(chapterId) ?: return@launch
            dao.updateChapter(ch.copy(isBookmarked = bookmarked))
        }
    }

    fun setChapterPriority(chapterId: Long, priority: ChapterPriority) {
        viewModelScope.launch(Dispatchers.IO) {
            val ch = dao.getChapterById(chapterId) ?: return@launch
            dao.updateChapter(ch.copy(priorityLevel = priority))
        }
    }

    fun saveChapterNote(chapterId: Long, noteText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ch = dao.getChapterById(chapterId) ?: return@launch
            dao.updateChapter(
                ch.copy(
                    noteText = noteText,
                    noteUpdatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun markChapterVerified(chapterId: Long, verified: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val ch = dao.getChapterById(chapterId) ?: return@launch
            dao.updateChapter(
                ch.copy(
                    verificationStatus = if (verified) {
                        VerificationStatus.USER_VERIFIED
                    } else {
                        VerificationStatus.STARTER_UNVERIFIED
                    }
                )
            )
        }
    }

    fun deleteChapter(chapterId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteChapterById(chapterId)
        }
    }

    // Topic CRUD
    fun addVerifiedTopic(chapterId: Long, titleBn: String, subtopicsText: String) {
        val cleanTitle = titleBn.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getTopicsForChapter(chapterId)
            val nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: 0) + 1
            dao.insertTopic(
                SyllabusTopicEntity(
                    chapterId = chapterId,
                    titleBn = cleanTitle,
                    subtopicsText = subtopicsText.trim(),
                    isCompleted = false,
                    isBookmarked = false,
                    verificationStatus = VerificationStatus.USER_VERIFIED,
                    orderIndex = nextOrder,
                )
            )
            dao.getChapterById(chapterId)?.let { ch ->
                dao.updateChapter(ch.copy(isCompleted = false))
            }
        }
    }

    fun toggleTopicCompleted(topicId: Long, completed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            ensureTodayLockedPlanBeforeMutation()
            val topic = dao.getTopicById(topicId) ?: return@launch
            dao.updateTopic(topic.copy(isCompleted = completed))
            val siblings = dao.getTopicsForChapter(topic.chapterId)
            if (siblings.isNotEmpty()) {
                val allDone = siblings.all { if (it.id == topicId) completed else it.isCompleted }
                dao.getChapterById(topic.chapterId)?.let { ch ->
                    dao.updateChapter(ch.copy(isCompleted = allDone))
                }
            }
            if (completed) {
                recordActivityTodayLocked()
            }
        }
    }

    fun toggleTopicBookmarked(topicId: Long, bookmarked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val topic = dao.getTopicById(topicId) ?: return@launch
            dao.updateTopic(topic.copy(isBookmarked = bookmarked))
        }
    }

    fun markTopicVerified(topicId: Long, verified: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val topic = dao.getTopicById(topicId) ?: return@launch
            dao.updateTopic(
                topic.copy(
                    verificationStatus = if (verified) {
                        VerificationStatus.USER_VERIFIED
                    } else {
                        VerificationStatus.STARTER_UNVERIFIED
                    }
                )
            )
        }
    }

    fun deleteTopic(topicId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = dao.getTopicById(topicId) ?: return@launch
            dao.deleteTopicById(topicId)
            val remaining = dao.getTopicsForChapter(target.chapterId)
            if (remaining.isNotEmpty()) {
                val allDone = remaining.all { it.isCompleted }
                dao.getChapterById(target.chapterId)?.let { ch ->
                    dao.updateChapter(ch.copy(isCompleted = allDone))
                }
            }
        }
    }

    // Flashcards CRUD
    fun addFlashcard(chapterId: Long, frontText: String, backText: String) {
        val front = frontText.trim()
        val back = backText.trim()
        if (front.isEmpty() || back.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertFlashcard(
                FlashcardEntity(
                    chapterId = chapterId,
                    frontText = front,
                    backText = back,
                    masteryLevel = 0,
                    verificationStatus = VerificationStatus.USER_VERIFIED,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun updateFlashcardMastery(flashcardId: Long, masteryLevel: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val card = dao.getFlashcardById(flashcardId) ?: return@launch
            dao.updateFlashcard(
                card.copy(
                    masteryLevel = masteryLevel.coerceIn(0, 2),
                    updatedAt = System.currentTimeMillis(),
                )
            )
            recordActivityTodayLocked()
        }
    }

    fun deleteFlashcard(flashcardId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteFlashcardById(flashcardId)
        }
    }

    // Practice Questions CRUD
    fun addPracticeQuestion(
        chapterId: Long,
        questionType: QuestionType,
        promptText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String,
        explanationText: String,
    ) {
        val prompt = promptText.trim()
        if (prompt.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPracticeQuestion(
                PracticeQuestionEntity(
                    chapterId = chapterId,
                    questionType = questionType,
                    promptText = prompt,
                    optionA = optionA.trim(),
                    optionB = optionB.trim(),
                    optionC = optionC.trim(),
                    optionD = optionD.trim(),
                    correctAnswer = correctAnswer.trim(),
                    explanationText = explanationText.trim(),
                    verificationStatus = VerificationStatus.USER_VERIFIED,
                    createdAt = System.currentTimeMillis(),
                    isBookmarked = false,
                    needsRevision = false,
                )
            )
        }
    }

    fun togglePracticeQuestionBookmark(questionId: Long, bookmarked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val pq = dao.getPracticeQuestionById(questionId) ?: return@launch
            dao.updatePracticeQuestion(pq.copy(isBookmarked = bookmarked))
        }
    }

    fun markPracticeQuestionNeedsRevision(
        questionId: Long,
        needsRevision: Boolean,
        recordActivity: Boolean = true,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val pq = dao.getPracticeQuestionById(questionId) ?: return@launch
            dao.updatePracticeQuestion(pq.copy(needsRevision = needsRevision))
            if (recordActivity) {
                recordActivityTodayLocked()
            }
        }
    }

    fun deletePracticeQuestion(questionId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deletePracticeQuestionById(questionId)
        }
    }

    // Backup & Export
    private fun currentBackupPreferencesSnapshot(
        prefs: StudyPreferencesData = uiState.value.preferences,
    ): BackupPreferencesSnapshot = BackupPreferencesSnapshot(
        dailyIntensity = prefs.dailyIntensity,
        targetDays = prefs.targetDays,
        dailyStudyMinutes = prefs.dailyStudyMinutes,
        themeMode = prefs.themeMode,
        materialThemeStyle = prefs.materialThemeStyle,
        themeColorPreset = prefs.themeColorPreset,
        customAccentColorArgb = prefs.customAccentColorArgb,
        textMergeMode = prefs.textMergeMode,
        aiModelSelection = prefs.aiModelSelection,
        aiEngineMode = prefs.aiEngineMode,
        preferOfflineMode = prefs.preferOfflineMode,
        uiEffects = prefs.uiEffects,
    )

    fun exportBackupJson(): String {
        val state = uiState.value
        return BackupExportManager.serializeToJson(
            subjects = state.subjects,
            chapters = state.chapters,
            topics = state.topics,
            flashcards = state.flashcards,
            practiceQuestions = state.practiceQuestions,
            activityDays = state.activityDays,
            preferences = currentBackupPreferencesSnapshot(state.preferences),
        )
    }

    fun exportBackupToUri(uri: Uri, contentResolver: ContentResolver) {
        backupFeedbackState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val (json, subjectCount, chapterCount) = withContext(Dispatchers.IO) {
                    val subjects = dao.getAllSubjectsOnce()
                    val chapters = dao.getAllChaptersOnce()
                    val topics = dao.getAllTopicsOnce()
                    val flashcards = dao.getAllFlashcardsOnce()
                    val practiceQuestions = dao.getAllPracticeQuestionsOnce()
                    val activityDays = dao.getAllActivityDaysOnce()
                    val serialized = BackupExportManager.serializeToJson(
                        subjects = subjects,
                        chapters = chapters,
                        topics = topics,
                        flashcards = flashcards,
                        practiceQuestions = practiceQuestions,
                        activityDays = activityDays,
                        preferences = currentBackupPreferencesSnapshot(),
                    )
                    val out = contentResolver.openOutputStream(uri)
                        ?: error("নির্বাচিত ফাইলে লেখার অনুমতি পাওয়া যায়নি।")
                    out.use { stream ->
                        stream.write(serialized.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                    Triple(serialized, subjects.size, chapters.size)
                }
                if (json.isBlank()) {
                    error("ব্যাকআপ তথ্য তৈরি করা যায়নি।")
                }
                backupFeedbackState.value = AiTaskState.Success(
                    "সফল! ${GuidanceEngine.toBanglaDigits(subjectCount)}টি বিষয়, ${GuidanceEngine.toBanglaDigits(chapterCount)}টি অধ্যায়, নোট ও সেটিংস JSON ফাইলে সংরক্ষিত হয়েছে।"
                )
            } catch (e: Exception) {
                backupFeedbackState.value = AiTaskState.Error(
                    e.message ?: "ব্যাকআপ এক্সপোর্ট ব্যর্থ হয়েছে।"
                )
            }
        }
    }

    fun exportNotesText(): String {
        val state = uiState.value
        return BackupExportManager.buildFormattedNotesText(
            subjects = state.subjects,
            chapters = state.chapters,
            flashcards = state.flashcards,
        )
    }

    fun exportNotesToUri(uri: Uri, contentResolver: ContentResolver) {
        backupFeedbackState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val subjects = dao.getAllSubjectsOnce()
                    val chapters = dao.getAllChaptersOnce()
                    val flashcards = dao.getAllFlashcardsOnce()
                    val txt = BackupExportManager.buildFormattedNotesText(
                        subjects = subjects,
                        chapters = chapters,
                        flashcards = flashcards,
                    )
                    val out = contentResolver.openOutputStream(uri)
                        ?: error("নির্বাচিত .txt ফাইলে লেখার অনুমতি পাওয়া যায়নি।")
                    out.use { stream ->
                        stream.write(txt.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
                backupFeedbackState.value = AiTaskState.Success(
                    "সকল নোট ও ফ্ল্যাশকার্ড .txt ফাইলে এক্সপোর্ট হয়েছে।"
                )
            } catch (e: Exception) {
                backupFeedbackState.value = AiTaskState.Error(
                    e.message ?: "নোট এক্সপোর্ট করা যায়নি।"
                )
            }
        }
    }

    fun importBackupFromUri(uri: Uri, contentResolver: ContentResolver) {
        backupFeedbackState.value = AiTaskState.Loading
        viewModelScope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    val input = contentResolver.openInputStream(uri)
                        ?: error("ব্যাকআপ ফাইলটি খোলা যায়নি।")
                    input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
                importBackupJsonInternal(rawJson)
            } catch (e: Exception) {
                backupFeedbackState.value = AiTaskState.Error(
                    e.message ?: "ব্যাকআপ ফাইল পড়া যায়নি।"
                )
            }
        }
    }

    fun importBackupJson(rawJson: String) {
        backupFeedbackState.value = AiTaskState.Loading
        viewModelScope.launch {
            importBackupJsonInternal(rawJson)
        }
    }

    private suspend fun importBackupJsonInternal(rawJson: String) {
        try {
            val payload = withContext(Dispatchers.Default) {
                BackupExportManager.parseBackupJson(rawJson)
            }
            withContext(Dispatchers.IO) {
                dao.restoreFromBackup(payload)
            }
            payload.preferences?.let { restoredPrefs ->
                prefsStore.restorePreferencesFromBackup(restoredPrefs)
            }
            dailyLockMutex.withLock {
                withContext(Dispatchers.IO) {
                    aiRepository.clearActiveDailyPlan(activeCacheScope())
                }
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(activePlan = null)
            }
            val chapterTotal = payload.subjects.sumOf { it.chapters.size }
            val prefsSuffix = if (payload.preferences != null) " এবং লক্ষ্য ও সেটিংসসহ" else ""
            backupFeedbackState.value = AiTaskState.Success(
                "সফলভাবে ${GuidanceEngine.toBanglaDigits(payload.subjects.size)}টি বিষয় ও ${GuidanceEngine.toBanglaDigits(chapterTotal)}টি অধ্যায়$prefsSuffix পুনরুদ্ধার হয়েছে।"
            )
        } catch (e: Exception) {
            backupFeedbackState.value = AiTaskState.Error(
                e.message ?: "ব্যাকআপ পুনরুদ্ধার ব্যর্থ হয়েছে।"
            )
        }
    }

    fun resetStarterCurriculum() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.resetToStarterTemplate()
            dailyLockMutex.withLock {
                aiRepository.clearActiveDailyPlan(activeCacheScope())
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(activePlan = null)
            }
            backupFeedbackState.value = AiTaskState.Success(
                "প্রাথমিক নমুনা কারিকুলাম রিসেট করা হয়েছে।"
            )
        }
    }

    fun notifyBackupSuccess(message: String) {
        backupFeedbackState.value = AiTaskState.Success(message)
    }

    fun notifyBackupError(message: String) {
        backupFeedbackState.value = AiTaskState.Error(message)
    }

    fun clearBackupFeedback() {
        backupFeedbackState.value = AiTaskState.Idle
    }

    // AI Operations (Login-Free Firebase AI Logic OR Custom API Key + Smart Auto/Manual Model Selection)
    private fun activeCacheScope(user: AuthUserSummary? = authUserFlow.value): String =
        user?.uid ?: "local_guest"

    private fun currentAiRuntimeConfig(prefs: StudyPreferencesData = uiState.value.preferences): AiRuntimeConfig =
        AiRuntimeConfig(
            engineMode = prefs.aiEngineMode,
            modelSelection = prefs.aiModelSelection,
            customApiKey = prefs.customGeminiApiKey,
        )

    private fun aiInactiveErrorMessage(offlineFallbackNote: String): String {
        val state = uiState.value
        return when {
            state.preferences.preferOfflineMode -> offlineFallbackNote
            state.preferences.aiEngineMode == AiEngineMode.CUSTOM_API_KEY && state.preferences.customGeminiApiKey.isBlank() ->
                "নিজস্ব Gemini API Key মোড চালু আছে, কিন্তু কোনো Key যোগ করা নেই। AI ও অফলাইন মোড সেটিংসে Key দিন।"
            else -> "AI এই মুহূর্তে সক্রিয় নয়।"
        }
    }

    private fun refreshCacheCounter() {
        val scope = activeCacheScope()
        viewModelScope.launch(Dispatchers.IO) {
            cachedAiCount.value = aiRepository.countCacheForUser(scope)
        }
    }

    fun onAppCheckTokenUpdated() {
        aiRepository.clearModelCache()
        appCheckDiagnosticState.value = readLocalAppCheckMetadata(getApplication())
        aiPingState.value = AiTaskState.Idle
    }

    fun probeAppCheckDiagnostics(forceRefresh: Boolean = true) {
        appCheckProbeJob?.cancel()
        isCheckingAppCheck.value = true
        appCheckProbeJob = viewModelScope.launch {
            try {
                val info = verifyAppCheckTokenLive(getApplication(), forceRefresh = forceRefresh)
                appCheckDiagnosticState.value = info
            } finally {
                isCheckingAppCheck.value = false
            }
        }
    }

    fun testServerAiConnection() {
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            aiPingState.value = AiTaskState.Error(
                aiInactiveErrorMessage("অফলাইন মোড চালু আছে। পরীক্ষা করতে অনলাইন মোড চালু করুন।")
            )
            return
        }
        val config = currentAiRuntimeConfig(state.preferences)
        pingJob?.cancel()
        aiPingState.value = AiTaskState.Loading
        pingJob = viewModelScope.launch {
            try {
                if (config.engineMode == AiEngineMode.FIREBASE_AI_LOGIC) {
                    isCheckingAppCheck.value = true
                    val diag = verifyAppCheckTokenLive(getApplication(), forceRefresh = false)
                    appCheckDiagnosticState.value = diag
                    isCheckingAppCheck.value = false
                }
                val msg = aiRepository.pingServerAi(config)
                aiPingState.value = AiTaskState.Success(msg)
            } catch (e: Exception) {
                isCheckingAppCheck.value = false
                if (config.engineMode == AiEngineMode.FIREBASE_AI_LOGIC) {
                    appCheckDiagnosticState.value = verifyAppCheckTokenLive(getApplication(), forceRefresh = false)
                }
                aiPingState.value = AiTaskState.Error(e.message ?: "সংযোগ পরীক্ষা ব্যর্থ হয়েছে।")
            }
        }
    }

    fun resetAiPingState() {
        pingJob?.cancel()
        aiPingState.value = AiTaskState.Idle
    }

    fun requestDailyAiInsight(forceRefresh: Boolean = false) {
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            dailyAiInsightState.value = AiTaskState.Error(
                aiInactiveErrorMessage("অফলাইন মোড চালু আছে। স্থানীয় অফলাইন গাইড অনুসরণ করুন।")
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)
        val guidance = state.dailyStudyGuidance
        val summaryInput = buildList {
            add(guidance.headlineBn)
            add(guidance.summaryBn)
            guidance.recommendations.forEach { rec ->
                add("- ${rec.subjectNameBn} (${rec.paperLabel}): অধ্যায় ${rec.chapterNumber} ${rec.chapterTitleBn}")
            }
        }.joinToString("\n")
        val datedSummary = "${GuidanceEngine.todayDateKey()}|$summaryInput"

        dailyInsightJob?.cancel()
        dailyAiInsightState.value = AiTaskState.Loading
        dailyInsightJob = viewModelScope.launch {
            try {
                val text = aiRepository.generateDailyAiInsight(
                    uidScope = scope,
                    localProgressSummary = datedSummary,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                dailyAiInsightState.value = AiTaskState.Success(text)
            } catch (e: Exception) {
                dailyAiInsightState.value = AiTaskState.Error(e.message ?: "AI পরামর্শ আনা যায়নি।")
            }
        }
    }

    fun dismissDailyAiInsight() {
        dailyInsightJob?.cancel()
        dailyAiInsightState.value = AiTaskState.Idle
    }

    fun requestChapterAiNoteDraft(details: ChapterWithDetails, forceRefresh: Boolean = false) {
        val targetId = details.chapter.id
        activeChapterDraftTargetId = targetId
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            chapterAiDraftState.value = ScopedAiState(
                targetId,
                AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। AI ব্যবহার করতে সেটিংস থেকে অফলাইন মোড বন্ধ করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        chapterDraftJob?.cancel()
        chapterAiDraftState.value = ScopedAiState(targetId, AiTaskState.Loading)
        chapterDraftJob = viewModelScope.launch {
            try {
                val text = aiRepository.generateChapterStudyDraft(
                    uidScope = scope,
                    subjectName = details.subject.nameBn,
                    paperLabel = details.subject.paperLabel,
                    chapterTitle = details.chapter.titleBn,
                    existingTopics = details.topics.map { it.titleBn },
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                if (activeChapterDraftTargetId == targetId) {
                    chapterAiDraftState.value = ScopedAiState(targetId, AiTaskState.Success(text))
                }
            } catch (e: Exception) {
                if (activeChapterDraftTargetId == targetId) {
                    chapterAiDraftState.value = ScopedAiState(
                        targetId,
                        AiTaskState.Error(e.message ?: "AI নোট তৈরি করা যায়নি।"),
                    )
                }
            }
        }
    }

    fun clearChapterAiDraft() {
        chapterDraftJob?.cancel()
        activeChapterDraftTargetId = -1L
        chapterAiDraftState.value = ScopedAiState(-1L, AiTaskState.Idle)
    }

    fun requestChapterTopicAudit(
        details: ChapterWithDetails,
        hint: String = "",
        forceRefresh: Boolean = false,
    ) {
        val targetId = details.chapter.id
        activeTopicAuditTargetId = targetId
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            topicAuditState.value = ScopedAiState(
                targetId,
                AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। টপিক রিচেক ও নতুন টপিক পেতে অনলাইন AI বা নিজস্ব API Key চালু করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        topicAuditJob?.cancel()
        topicAuditState.value = ScopedAiState(targetId, AiTaskState.Loading)
        topicAuditJob = viewModelScope.launch {
            try {
                val result = aiRepository.auditAndSuggestChapterTopics(
                    uidScope = scope,
                    chapterId = targetId,
                    subjectName = details.subject.nameBn,
                    paperLabel = details.subject.paperLabel,
                    chapterNumber = details.chapter.chapterNumber,
                    chapterTitle = details.chapter.titleBn,
                    chapterSummary = details.chapter.summaryBn,
                    existingTopics = details.topics,
                    hint = hint,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                if (activeTopicAuditTargetId == targetId) {
                    topicAuditState.value = ScopedAiState(targetId, AiTaskState.Success(result))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (activeTopicAuditTargetId == targetId) {
                    topicAuditState.value = ScopedAiState(
                        targetId,
                        AiTaskState.Error(e.message ?: "টপিক রিচেক করা যায়নি।"),
                    )
                }
            }
        }
    }

    fun toggleTopicAuditExistingSelection(chapterId: Long, topicId: Long) {
        val current = topicAuditState.value
        if (current.targetId != chapterId || current.state !is AiTaskState.Success) return
        val updated = current.state.data.copy(
            existingReviews = current.state.data.existingReviews.map { item ->
                if (item.topicId == topicId) item.copy(applyUpdate = !item.applyUpdate) else item
            }
        )
        topicAuditState.value = ScopedAiState(chapterId, AiTaskState.Success(updated))
    }

    fun toggleTopicAuditMissingSelection(chapterId: Long, draftId: String) {
        val current = topicAuditState.value
        if (current.targetId != chapterId || current.state !is AiTaskState.Success) return
        val updated = current.state.data.copy(
            missingTopics = current.state.data.missingTopics.map { item ->
                if (item.id == draftId) item.copy(isSelected = !item.isSelected) else item
            }
        )
        topicAuditState.value = ScopedAiState(chapterId, AiTaskState.Success(updated))
    }

    fun approveAndApplyTopicAudit(chapterId: Long) {
        val current = topicAuditState.value
        if (current.targetId != chapterId || current.state !is AiTaskState.Success) return
        val audit = current.state.data
        val selectedUpdates = audit.existingReviews.filter { it.applyUpdate }
        val selectedMissing = audit.missingTopics.filter { it.isSelected && it.titleBn.isNotBlank() }
        if (selectedUpdates.isEmpty() && selectedMissing.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            selectedUpdates.forEach { review ->
                val topic = dao.getTopicById(review.topicId) ?: return@forEach
                val newSubtopics = review.suggestedSubtopicsText.trim().ifBlank { topic.subtopicsText }
                val newStatus = if (topic.verificationStatus == VerificationStatus.USER_VERIFIED) {
                    VerificationStatus.USER_VERIFIED
                } else {
                    VerificationStatus.AI_APPROVED
                }
                dao.updateTopic(
                    topic.copy(
                        subtopicsText = newSubtopics,
                        verificationStatus = newStatus,
                    )
                )
            }

            if (selectedMissing.isNotEmpty()) {
                val existing = dao.getTopicsForChapter(chapterId)
                var nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: 0) + 1
                val newTopics = selectedMissing.map { item ->
                    SyllabusTopicEntity(
                        chapterId = chapterId,
                        titleBn = item.titleBn.trim(),
                        subtopicsText = item.subtopicsText.trim(),
                        isCompleted = false,
                        isBookmarked = false,
                        verificationStatus = VerificationStatus.AI_APPROVED,
                        orderIndex = nextOrder++,
                    )
                }
                dao.insertTopics(newTopics)
                dao.getChapterById(chapterId)?.let { ch ->
                    if (ch.isCompleted) {
                        dao.updateChapter(ch.copy(isCompleted = false))
                    }
                }
            }
        }
        clearTopicAudit()
    }

    fun clearTopicAudit() {
        topicAuditJob?.cancel()
        activeTopicAuditTargetId = -1L
        topicAuditState.value = ScopedAiState(-1L, AiTaskState.Idle)
    }

    fun requestSyllabusAiDraft(subject: SubjectEntity, chapterHint: String, forceRefresh: Boolean = false) {
        val targetId = subject.id
        activeSyllabusDraftTargetId = targetId
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            syllabusAiDraftState.value = ScopedAiState(
                targetId,
                AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। AI খসড়া তৈরি করতে সেটিংস থেকে অফলাইন মোড বন্ধ করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        syllabusDraftJob?.cancel()
        syllabusAiDraftState.value = ScopedAiState(targetId, AiTaskState.Loading)
        syllabusDraftJob = viewModelScope.launch {
            try {
                val items = aiRepository.generateSyllabusDraft(
                    uidScope = scope,
                    subjectName = subject.nameBn,
                    paperLabel = subject.paperLabel,
                    chapterHint = chapterHint,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                if (activeSyllabusDraftTargetId == targetId) {
                    syllabusAiDraftState.value = ScopedAiState(targetId, AiTaskState.Success(items))
                }
            } catch (e: Exception) {
                if (activeSyllabusDraftTargetId == targetId) {
                    syllabusAiDraftState.value = ScopedAiState(
                        targetId,
                        AiTaskState.Error(e.message ?: "AI সিলেবাস খসড়া তৈরি হয়নি।"),
                    )
                }
            }
        }
    }

    fun toggleDraftItemSelection(subjectId: Long, draftId: String) {
        val current = syllabusAiDraftState.value
        if (current.targetId != subjectId || current.state !is AiTaskState.Success) return
        syllabusAiDraftState.value = ScopedAiState(
            targetId = subjectId,
            state = AiTaskState.Success(
                current.state.data.map { d ->
                    if (d.id == draftId) d.copy(isSelected = !d.isSelected) else d
                }
            ),
        )
    }

    fun approveAndSaveSyllabusDrafts(subjectId: Long, chapterId: Long) {
        val current = syllabusAiDraftState.value
        if (current.targetId != subjectId || current.state !is AiTaskState.Success) return
        val selected = current.state.data.filter { it.isSelected && it.titleBn.isNotBlank() }
        if (selected.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getTopicsForChapter(chapterId)
            var nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: 0) + 1
            val created = selected.map { item ->
                SyllabusTopicEntity(
                    chapterId = chapterId,
                    titleBn = item.titleBn.trim(),
                    subtopicsText = item.subtopicsText.trim(),
                    isCompleted = false,
                    isBookmarked = false,
                    verificationStatus = if (item.isFromAi) {
                        VerificationStatus.AI_APPROVED
                    } else {
                        VerificationStatus.USER_VERIFIED
                    },
                    orderIndex = nextOrder++,
                )
            }
            dao.insertTopics(created)
            dao.getChapterById(chapterId)?.let { ch ->
                dao.updateChapter(ch.copy(isCompleted = false))
            }
        }
        clearSyllabusAiDraft()
    }

    fun clearSyllabusAiDraft() {
        syllabusDraftJob?.cancel()
        activeSyllabusDraftTargetId = -1L
        syllabusAiDraftState.value = ScopedAiState(-1L, AiTaskState.Idle)
    }

    fun requestChapterSuggestions(
        subject: SubjectEntity,
        existingChapters: List<ChapterEntity>,
        hint: String,
        forceRefresh: Boolean = false,
    ) {
        val targetId = subject.id
        activeChapterSuggestionTargetId = targetId
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            chapterSuggestionState.value = ScopedAiState(
                targetId,
                AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। AI সাজেশন পেতে অফলাইন মোড বন্ধ করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        val existingTitles = existingChapters.map { "${it.chapterNumber}. ${it.titleBn}" }
        chapterSuggestionJob?.cancel()
        chapterSuggestionState.value = ScopedAiState(targetId, AiTaskState.Loading)
        chapterSuggestionJob = viewModelScope.launch {
            try {
                val items = aiRepository.generateChapterSuggestions(
                    uidScope = scope,
                    subjectName = subject.nameBn,
                    paperLabel = subject.paperLabel,
                    existingChapterTitles = existingTitles,
                    hint = hint,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                if (activeChapterSuggestionTargetId == targetId) {
                    chapterSuggestionState.value = ScopedAiState(targetId, AiTaskState.Success(items))
                }
            } catch (e: Exception) {
                if (activeChapterSuggestionTargetId == targetId) {
                    chapterSuggestionState.value = ScopedAiState(
                        targetId,
                        AiTaskState.Error(e.message ?: "AI অধ্যায় সাজেশন তৈরি করা যায়নি।"),
                    )
                }
            }
        }
    }

    fun toggleChapterDraftSelection(subjectId: Long, draftId: String) {
        val current = chapterSuggestionState.value
        if (current.targetId != subjectId || current.state !is AiTaskState.Success) return
        chapterSuggestionState.value = ScopedAiState(
            targetId = subjectId,
            state = AiTaskState.Success(
                current.state.data.map { d ->
                    if (d.id == draftId) d.copy(isSelected = !d.isSelected) else d
                }
            ),
        )
    }

    fun approveAndSaveChapterDrafts(subjectId: Long) {
        val current = chapterSuggestionState.value
        if (current.targetId != subjectId || current.state !is AiTaskState.Success) return
        val selected = current.state.data.filter { it.isSelected && it.titleBn.isNotBlank() }
        if (selected.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getChaptersForSubject(subjectId)
            var nextOrder = (existing.maxOfOrNull { it.orderIndex } ?: 0) + 1
            selected.forEachIndexed { idx, d ->
                dao.insertChapter(
                    ChapterEntity(
                        subjectId = subjectId,
                        chapterNumber = maxOf(1, if (d.chapterNumber > 0) d.chapterNumber else idx + 1),
                        titleBn = d.titleBn.trim(),
                        summaryBn = d.summaryBn.trim(),
                        verificationStatus = VerificationStatus.AI_APPROVED,
                        orderIndex = nextOrder++,
                        priorityLevel = ChapterPriority.NORMAL,
                    )
                )
            }
        }
        clearChapterSuggestions()
    }

    fun clearChapterSuggestions() {
        chapterSuggestionJob?.cancel()
        activeChapterSuggestionTargetId = -1L
        chapterSuggestionState.value = ScopedAiState(-1L, AiTaskState.Idle)
    }

    fun requestFlashcardDrafts(details: ChapterWithDetails, forceRefresh: Boolean = false) {
        val targetId = details.chapter.id
        activeFlashcardDraftTargetId = targetId
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            flashcardDraftState.value = ScopedAiState(
                targetId,
                AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। AI ফ্ল্যাশকার্ড তৈরি করতে অফলাইন মোড বন্ধ করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        flashcardDraftJob?.cancel()
        flashcardDraftState.value = ScopedAiState(targetId, AiTaskState.Loading)
        flashcardDraftJob = viewModelScope.launch {
            try {
                val items = aiRepository.generateFlashcardDrafts(
                    uidScope = scope,
                    subjectName = details.subject.nameBn,
                    paperLabel = details.subject.paperLabel,
                    chapterTitle = details.chapter.titleBn,
                    existingTopics = details.topics.map { it.titleBn },
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                if (activeFlashcardDraftTargetId == targetId) {
                    flashcardDraftState.value = ScopedAiState(targetId, AiTaskState.Success(items))
                }
            } catch (e: Exception) {
                if (activeFlashcardDraftTargetId == targetId) {
                    flashcardDraftState.value = ScopedAiState(
                        targetId,
                        AiTaskState.Error(e.message ?: "AI ফ্ল্যাশকার্ড তৈরি হয়নি।"),
                    )
                }
            }
        }
    }

    fun toggleFlashcardDraftSelection(chapterId: Long, draftId: String) {
        val current = flashcardDraftState.value
        if (current.targetId != chapterId || current.state !is AiTaskState.Success) return
        flashcardDraftState.value = ScopedAiState(
            targetId = chapterId,
            state = AiTaskState.Success(
                current.state.data.map { d ->
                    if (d.id == draftId) d.copy(isSelected = !d.isSelected) else d
                }
            ),
        )
    }

    fun approveFlashcardDrafts(chapterId: Long) {
        val current = flashcardDraftState.value
        if (current.targetId != chapterId || current.state !is AiTaskState.Success) return
        val selected = current.state.data.filter {
            it.isSelected && it.frontText.isNotBlank() && it.backText.isNotBlank()
        }
        if (selected.isEmpty()) return

        val now = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertFlashcards(
                selected.map { d ->
                    FlashcardEntity(
                        chapterId = chapterId,
                        frontText = d.frontText.trim(),
                        backText = d.backText.trim(),
                        masteryLevel = 0,
                        verificationStatus = VerificationStatus.AI_APPROVED,
                        updatedAt = now,
                    )
                }
            )
        }
        clearFlashcardDrafts()
    }

    fun clearFlashcardDrafts() {
        flashcardDraftJob?.cancel()
        activeFlashcardDraftTargetId = -1L
        flashcardDraftState.value = ScopedAiState(-1L, AiTaskState.Idle)
    }

    fun requestPracticeDrafts(
        details: ChapterWithDetails,
        questionType: QuestionType,
        forceRefresh: Boolean = false,
    ) {
        val targetId = details.chapter.id
        activePracticeDraftTargetId = targetId
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            practiceDraftState.value = ScopedAiState(
                targetId,
                AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। AI প্রশ্ন তৈরি করতে অফলাইন মোড বন্ধ করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        practiceDraftJob?.cancel()
        practiceDraftState.value = ScopedAiState(targetId, AiTaskState.Loading)
        practiceDraftJob = viewModelScope.launch {
            try {
                val items = aiRepository.generatePracticeQuestionDrafts(
                    uidScope = scope,
                    subjectName = details.subject.nameBn,
                    paperLabel = details.subject.paperLabel,
                    chapterTitle = details.chapter.titleBn,
                    questionType = questionType,
                    existingTopics = details.topics.map { it.titleBn },
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                if (activePracticeDraftTargetId == targetId) {
                    practiceDraftState.value = ScopedAiState(targetId, AiTaskState.Success(items))
                }
            } catch (e: Exception) {
                if (activePracticeDraftTargetId == targetId) {
                    practiceDraftState.value = ScopedAiState(
                        targetId,
                        AiTaskState.Error(e.message ?: "AI প্রশ্ন তৈরি হয়নি।"),
                    )
                }
            }
        }
    }

    fun togglePracticeDraftSelection(chapterId: Long, draftId: String) {
        val current = practiceDraftState.value
        if (current.targetId != chapterId || current.state !is AiTaskState.Success) return
        practiceDraftState.value = ScopedAiState(
            targetId = chapterId,
            state = AiTaskState.Success(
                current.state.data.map { d ->
                    if (d.id == draftId) d.copy(isSelected = !d.isSelected) else d
                }
            ),
        )
    }

    fun approvePracticeDrafts(chapterId: Long) {
        val current = practiceDraftState.value
        if (current.targetId != chapterId || current.state !is AiTaskState.Success) return
        val selected = current.state.data.filter { it.isSelected && it.promptText.isNotBlank() }
        if (selected.isEmpty()) return

        val now = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPracticeQuestions(
                selected.map { d ->
                    PracticeQuestionEntity(
                        chapterId = chapterId,
                        questionType = d.questionType,
                        promptText = d.promptText.trim(),
                        optionA = d.optionA.trim(),
                        optionB = d.optionB.trim(),
                        optionC = d.optionC.trim(),
                        optionD = d.optionD.trim(),
                        correctAnswer = d.correctAnswer.trim(),
                        explanationText = d.explanationText.trim(),
                        verificationStatus = VerificationStatus.AI_APPROVED,
                        createdAt = now,
                        isBookmarked = false,
                        needsRevision = false,
                    )
                }
            )
        }
        clearPracticeDrafts()
    }

    fun clearPracticeDrafts() {
        practiceDraftJob?.cancel()
        activePracticeDraftTargetId = -1L
        practiceDraftState.value = ScopedAiState(-1L, AiTaskState.Idle)
    }

    fun requestLiveAiQuiz(
        subject: SubjectEntity?,
        chapter: ChapterEntity?,
        questionCount: Int,
        hint: String = "",
        forceRefresh: Boolean = false,
    ) {
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            quizAiSessionState.value = quizAiSessionState.value.copy(
                liveQuiz = AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। AI কুইজ তৈরি করতে অফলাইন মোড বন্ধ করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        val scopeTitle = when {
            subject != null && chapter != null ->
                "${subject.nameBn} (${subject.paperLabel}) - অধ্যায় ${chapter.chapterNumber}: ${chapter.titleBn}"
            subject != null -> "${subject.nameBn} (${subject.paperLabel})"
            else -> "HSC ব্যবসায় শিক্ষা (সব বিষয়)"
        }

        val topicsContext = when {
            chapter != null -> state.topics
                .filter { it.chapterId == chapter.id }
                .map { it.titleBn }
                .ifEmpty { listOf(chapter.titleBn) }
            subject != null -> state.chapters
                .filter { it.subjectId == subject.id }
                .map { it.titleBn }
            else -> state.subjects.map { "${it.nameBn} (${it.paperLabel})" }
        }

        liveQuizJob?.cancel()
        quizAnalysisJob?.cancel()
        quizAiSessionState.value = QuizAiSessionSnapshot(
            liveQuiz = AiTaskState.Loading,
            savedIds = emptySet(),
            analysis = AiTaskState.Idle,
        )
        liveQuizJob = viewModelScope.launch {
            try {
                val items = aiRepository.generateLiveQuizMcqs(
                    uidScope = scope,
                    scopeTitle = scopeTitle,
                    topicsContext = topicsContext,
                    questionCount = questionCount,
                    hint = hint,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                quizAiSessionState.value = quizAiSessionState.value.copy(
                    liveQuiz = AiTaskState.Success(items),
                    savedIds = emptySet(),
                )
            } catch (e: Exception) {
                quizAiSessionState.value = quizAiSessionState.value.copy(
                    liveQuiz = AiTaskState.Error(e.message ?: "AI কুইজ তৈরি করা যায়নি।"),
                )
            }
        }
    }

    fun clearLiveAiQuiz() {
        liveQuizJob?.cancel()
        quizAiSessionState.value = quizAiSessionState.value.copy(
            liveQuiz = AiTaskState.Idle,
            savedIds = emptySet(),
        )
    }

    fun saveLiveQuizDraftsToBank(
        chapterId: Long,
        drafts: List<PracticeQuestionDraftItem>,
        wrongDraftIds: Set<String> = emptySet(),
    ) {
        val currentSaved = quizAiSessionState.value.savedIds
        val unsaved = drafts.filter { it.id !in currentSaved && it.promptText.isNotBlank() }
        if (unsaved.isEmpty()) return

        val now = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPracticeQuestions(
                unsaved.map { d ->
                    PracticeQuestionEntity(
                        chapterId = chapterId,
                        questionType = QuestionType.MCQ,
                        promptText = d.promptText.trim(),
                        optionA = d.optionA.trim(),
                        optionB = d.optionB.trim(),
                        optionC = d.optionC.trim(),
                        optionD = d.optionD.trim(),
                        correctAnswer = d.correctAnswer.trim(),
                        explanationText = d.explanationText.trim(),
                        verificationStatus = VerificationStatus.AI_APPROVED,
                        createdAt = now,
                        isBookmarked = false,
                        needsRevision = d.id in wrongDraftIds,
                    )
                }
            )
            recordActivityTodayLocked()
        }
        quizAiSessionState.value = quizAiSessionState.value.copy(
            savedIds = currentSaved + unsaved.map { it.id },
        )
    }

    fun requestQuizWeaknessAnalysis(
        scopeLabel: String,
        totalCount: Int,
        correctCount: Int,
        missedItems: List<Pair<String, String>>,
        forceRefresh: Boolean = false,
    ) {
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            quizAiSessionState.value = quizAiSessionState.value.copy(
                analysis = AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। দুর্বলতা বিশ্লেষণ পেতে অনলাইন মোড চালু করুন।")
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        val missedSummary = missedItems.take(10).mapIndexed { index, (prompt, rightAns) ->
            "${index + 1}. প্রশ্ন: $prompt (সঠিক উত্তর: $rightAns)"
        }.joinToString("\n")

        quizAnalysisJob?.cancel()
        quizAiSessionState.value = quizAiSessionState.value.copy(analysis = AiTaskState.Loading)
        quizAnalysisJob = viewModelScope.launch {
            try {
                val feedback = aiRepository.generateQuizWeaknessAnalysis(
                    uidScope = scope,
                    scopeLabel = scopeLabel,
                    totalCount = totalCount,
                    correctCount = correctCount,
                    missedSummary = missedSummary,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                quizAiSessionState.value = quizAiSessionState.value.copy(
                    analysis = AiTaskState.Success(feedback),
                )
            } catch (e: Exception) {
                quizAiSessionState.value = quizAiSessionState.value.copy(
                    analysis = AiTaskState.Error(e.message ?: "দুর্বলতা বিশ্লেষণ তৈরি করা যায়নি।"),
                )
            }
        }
    }

    fun clearQuizWeaknessAnalysis() {
        quizAnalysisJob?.cancel()
        quizAiSessionState.value = quizAiSessionState.value.copy(analysis = AiTaskState.Idle)
    }

    fun setDailyStudyMinutesAndPlan(
        minutes: Int,
        autoPlanWithAi: Boolean = true,
        forceRefresh: Boolean = false,
    ) {
        val clamped = minutes.coerceIn(30, 480)
        viewModelScope.launch {
            prefsStore.setDailyStudyMinutes(clamped)
        }
        if (autoPlanWithAi) {
            requestAiDailyTargetPlan(
                minutesOverride = clamped,
                userInstruction = null,
                forceRefresh = forceRefresh,
            )
        }
    }

    fun sendDailyPlannerChatMessage(messageText: String) {
        val trimmed = messageText.trim()
        if (trimmed.isEmpty()) return
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                errorMessage = aiInactiveErrorMessage(
                    "অফলাইন মোড চালু আছে। AI-এর সাথে কথা বলে ডেইলি টার্গেট সাজাতে অনলাইন মোড চালু করুন।"
                ),
            )
            return
        }
        val userMsg = DailyPlannerChatMessage(
            id = "usr_${System.currentTimeMillis()}",
            isUser = true,
            text = trimmed,
        )
        dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
            chatMessages = dailyTargetPlannerState.value.chatMessages + userMsg,
            errorMessage = null,
        )
        val minutes = state.preferences.dailyStudyMinutes ?: 120
        requestAiDailyTargetPlan(
            minutesOverride = minutes,
            userInstruction = trimmed,
            forceRefresh = true,
        )
    }

    fun requestAiDailyTargetPlan(
        minutesOverride: Int? = null,
        userInstruction: String? = null,
        forceRefresh: Boolean = false,
    ) {
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                errorMessage = aiInactiveErrorMessage(
                    "অফলাইন মোড চালু আছে। AI দিয়ে স্বয়ংক্রিয় ডেইলি টার্গেট পেতে অনলাইন মোড চালু করুন।"
                ),
            )
            return
        }
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)

        val targetMinutes = (minutesOverride ?: state.preferences.dailyStudyMinutes ?: 120).coerceIn(30, 480)
        val subjectMap = state.subjects.associateBy { it.id }
        val topicsByChapter = state.topics.groupBy { it.chapterId }
        val incompleteInputs = state.chapters
            .filter { !it.isCompleted }
            .mapNotNull { ch ->
                val sub = subjectMap[ch.subjectId] ?: return@mapNotNull null
                val allTopics = topicsByChapter[ch.id].orEmpty()
                val pending = allTopics.filter { !it.isCompleted }
                StudyHubAiRepository.PlannerChapterInput(
                    chapterId = ch.id,
                    subjectNameBn = sub.nameBn,
                    paperLabel = sub.paperLabel,
                    chapterNumber = ch.chapterNumber,
                    chapterTitleBn = ch.titleBn,
                    priorityLabel = ch.priorityLevel.labelBn,
                    isBookmarked = ch.isBookmarked,
                    pendingTopics = pending.map { it.titleBn },
                    totalTopicsCount = allTopics.size,
                    pendingTopicItems = pending.map {
                        StudyHubAiRepository.PlannerTopicInput(it.id, it.titleBn)
                    },
                )
            }

        if (incompleteInputs.isEmpty()) {
            dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                errorMessage = "আপনার সব অধ্যায় ইতিমধ্যে সম্পন্ন হয়েছে!",
            )
            return
        }

        val durationText = formatStudyMinutesBn(targetMinutes)
        val statusText = if (!userInstruction.isNullOrBlank()) {
            "আপনার নির্দেশ অনুযায়ী আজকের টার্গেট ঠিক করা হচ্ছে..."
        } else {
            "$durationText সময়ের জন্য AI আজকের ডেইলি টার্গেট তৈরি করছে..."
        }

        dailyPlannerJob?.cancel()
        dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
            isPlanning = true,
            planningStatusBn = statusText,
            errorMessage = null,
        )

        val todayKey = GuidanceEngine.todayDateKey()
        val historySnapshot = dailyTargetPlannerState.value.chatMessages

        dailyPlannerJob = viewModelScope.launch {
            try {
                val result = aiRepository.generateDailyTargetPlan(
                    uidScope = scope,
                    dateKey = todayKey,
                    dailyMinutes = targetMinutes,
                    availableChapters = incompleteInputs,
                    chatHistory = historySnapshot,
                    userInstruction = userInstruction,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                dailyLockMutex.withLock {
                    withContext(Dispatchers.IO) {
                        aiRepository.saveActiveDailyPlan(scope, result.plan)
                    }
                    refreshCacheCounter()

                    val aiReplyMsg = DailyPlannerChatMessage(
                        id = "ai_${System.currentTimeMillis()}",
                        isUser = false,
                        text = result.assistantReplyBn,
                    )
                    dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                        isPlanning = false,
                        planningStatusBn = "",
                        errorMessage = null,
                        activePlan = result.plan,
                        chatMessages = dailyTargetPlannerState.value.chatMessages + aiReplyMsg,
                    )
                }
            } catch (e: Exception) {
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                    isPlanning = false,
                    planningStatusBn = "",
                    errorMessage = e.message ?: "AI ডেইলি টার্গেট তৈরি করা যায়নি।",
                )
            }
        }
    }

    fun clearCustomAiDailyPlan() {
        dailyPlannerJob?.cancel()
        extraStudyJob?.cancel()
        val scope = activeCacheScope()
        viewModelScope.launch {
            dailyLockMutex.withLock {
                withContext(Dispatchers.IO) {
                    aiRepository.clearActiveDailyPlan(scope)
                }
                dailyTargetPlannerState.value = DailyTargetPlannerUiState()
                withContext(Dispatchers.IO) {
                    ensureTodayLockedPlanLocked(scopeOverride = scope)
                }
            }
        }
    }

    fun dismissDailyPlannerError() {
        dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(errorMessage = null)
    }

    fun dismissExtraStudyError() {
        dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(extraErrorMessage = null)
    }

    fun toggleDailyRecommendationCheck(item: DailyRecommendationItem) {
        if (!item.isTodayTargetCompleted) {
            toggleChapterCompleted(item.chapterId, true)
        } else if (item.isChapterCompleted) {
            toggleChapterCompleted(item.chapterId, false)
        } else {
            // Item completed via individual topics while leaving remaining chapter topics open:
            // tapping again marks all assigned today topics incomplete so user can re-study or adjust.
            viewModelScope.launch(Dispatchers.IO) {
                ensureTodayLockedPlanBeforeMutation()
                val topicIds = item.targetTopics.mapNotNull { it.topicId }
                if (topicIds.isNotEmpty()) {
                    topicIds.forEach { tid ->
                        dao.getTopicById(tid)?.let { topic ->
                            if (topic.isCompleted) {
                                dao.updateTopic(topic.copy(isCompleted = false))
                            }
                        }
                    }
                    dao.getChapterById(item.chapterId)?.let { ch ->
                        if (ch.isCompleted) dao.updateChapter(ch.copy(isCompleted = false))
                    }
                } else {
                    val scope = activeCacheScope()
                    dailyLockMutex.withLock {
                        val plan = dailyTargetPlannerState.value.activePlan ?: return@withLock
                        val updatedKeys = plan.completedFallbackTopicKeys.toMutableSet()
                        item.targetTopics.forEachIndexed { idx, t ->
                            updatedKeys.remove(GuidanceEngine.fallbackTopicKey(item.chapterId, idx, t.titleBn))
                        }
                        val updatedPlan = plan.copy(completedFallbackTopicKeys = updatedKeys)
                        aiRepository.saveActiveDailyPlan(scope, updatedPlan)
                        dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(activePlan = updatedPlan)
                    }
                }
            }
        }
    }

    fun restoreCompletedRecommendationToToday(item: DailyRecommendationItem) {
        toggleDailyRecommendationCheck(
            if (item.isTodayTargetCompleted) item else item.copy(isTodayTargetCompleted = true)
        )
    }

    fun reopenCompletedChapter(chapterId: Long, addToTodayPlan: Boolean) {
        val state = uiState.value
        val todayKey = GuidanceEngine.todayDateKey()
        val scope = activeCacheScope(state.authUser)
        viewModelScope.launch {
            ensureTodayLockedPlanBeforeMutation()
            val topicsForChapter = withContext(Dispatchers.IO) {
                val ch = dao.getChapterById(chapterId) ?: return@withContext null
                dao.updateChapter(ch.copy(isCompleted = false))
                dao.setTopicsCompletedForChapter(chapterId, false)
                ch to dao.getTopicsForChapter(chapterId)
            } ?: return@launch

            if (addToTodayPlan) {
                val (ch, topics) = topicsForChapter
                val currentPlan = dailyTargetPlannerState.value.activePlan?.takeIf { it.dateKey == todayKey }
                val alreadyInPlan = currentPlan?.plannedChapters?.any { it.chapterId == chapterId } == true
                if (!alreadyInPlan) {
                    val chosenTopics = topics.take(4)
                    val extraItem = AiPlannedChapterItem(
                        chapterId = ch.id,
                        allocatedMinutes = maxOf(25, chosenTopics.size * 15).coerceIn(25, 90),
                        reasonBn = "রিভিশন ও পুনরায় পড়ার জন্য আজকের প্রস্তাবিত তালিকায় ফেরানো হয়েছে",
                        topicTitles = chosenTopics.map { it.titleBn },
                        targetTopicIds = chosenTopics.map { it.id },
                        isManuallyAdded = true,
                    )
                    mergeAndSaveExtraItems(
                        scope = scope,
                        todayKey = todayKey,
                        extraMinutes = extraItem.allocatedMinutes,
                        newItems = listOf(extraItem),
                        markAsAi = currentPlan?.isAiPlanned ?: false,
                        assistantReply = null,
                    )
                }
            }
        }
    }

    fun reopenCompletedTopic(topicId: Long, addToTodayPlan: Boolean) {
        val state = uiState.value
        val todayKey = GuidanceEngine.todayDateKey()
        val scope = activeCacheScope(state.authUser)
        viewModelScope.launch {
            ensureTodayLockedPlanBeforeMutation()
            val topic = withContext(Dispatchers.IO) {
                val existing = dao.getTopicById(topicId) ?: return@withContext null
                dao.updateTopic(existing.copy(isCompleted = false))
                dao.getChapterById(existing.chapterId)?.let { ch ->
                    if (ch.isCompleted) {
                        dao.updateChapter(ch.copy(isCompleted = false))
                    }
                }
                existing
            } ?: return@launch

            if (addToTodayPlan) {
                val currentPlan = dailyTargetPlannerState.value.activePlan?.takeIf { it.dateKey == todayKey }
                val alreadyTargeted = currentPlan?.plannedChapters
                    ?.any { it.chapterId == topic.chapterId && topic.id in it.targetTopicIds } == true
                if (!alreadyTargeted) {
                    val extraItem = AiPlannedChapterItem(
                        chapterId = topic.chapterId,
                        allocatedMinutes = 25,
                        reasonBn = "পুনরায় পড়ার জন্য আজকের তালিকায় ফেরানো হয়েছে",
                        topicTitles = listOf(topic.titleBn),
                        targetTopicIds = listOf(topic.id),
                        isManuallyAdded = true,
                    )
                    mergeAndSaveExtraItems(
                        scope = scope,
                        todayKey = todayKey,
                        extraMinutes = 25,
                        newItems = listOf(extraItem),
                        markAsAi = currentPlan?.isAiPlanned ?: false,
                        assistantReply = null,
                    )
                }
            }
        }
    }

    fun toggleDailyTargetTopic(
        chapterId: Long,
        topicIndex: Int,
        topicItem: DailyTargetTopicItem,
    ) {
        val tid = topicItem.topicId
        if (tid != null) {
            toggleTopicCompleted(tid, !topicItem.isCompleted)
            return
        }
        val scope = activeCacheScope()
        viewModelScope.launch(Dispatchers.IO) {
            var nowCompleted = false
            dailyLockMutex.withLock {
                val plan = dailyTargetPlannerState.value.activePlan ?: return@withLock
                val fbKey = GuidanceEngine.fallbackTopicKey(chapterId, topicIndex, topicItem.titleBn)
                val updatedKeys = plan.completedFallbackTopicKeys.toMutableSet()
                nowCompleted = if (fbKey in updatedKeys) {
                    updatedKeys.remove(fbKey)
                    false
                } else {
                    updatedKeys.add(fbKey)
                    true
                }
                val updatedPlan = plan.copy(completedFallbackTopicKeys = updatedKeys)
                aiRepository.saveActiveDailyPlan(scope, updatedPlan)
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(activePlan = updatedPlan)
            }
            if (nowCompleted) {
                recordActivityTodayLocked()
            }
        }
    }

    fun requestExtraAiStudyTopics(
        extraMinutes: Int,
        customInstruction: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        val state = uiState.value
        val todayKey = GuidanceEngine.todayDateKey()
        val scope = activeCacheScope(state.authUser)
        val currentPlan = dailyTargetPlannerState.value.activePlan?.takeIf { it.dateKey == todayKey }
        val existingChapterMap = currentPlan?.plannedChapters.orEmpty().associateBy { it.chapterId }
        val alreadyTargetedTopicIds = currentPlan?.plannedChapters.orEmpty()
            .flatMap { it.targetTopicIds }
            .toSet()

        val subjectMap = state.subjects.associateBy { it.id }
        val topicsByChapter = state.topics.groupBy { it.chapterId }

        val candidateInputs = state.chapters
            .filter { !it.isCompleted }
            .mapNotNull { ch ->
                val sub = subjectMap[ch.subjectId] ?: return@mapNotNull null
                val allTopics = topicsByChapter[ch.id].orEmpty()
                val remainingTopics = allTopics.filter {
                    !it.isCompleted && it.id !in alreadyTargetedTopicIds
                }
                if (allTopics.isNotEmpty() && remainingTopics.isEmpty()) {
                    return@mapNotNull null
                }
                if (allTopics.isEmpty() && ch.id in existingChapterMap) {
                    return@mapNotNull null
                }
                StudyHubAiRepository.PlannerChapterInput(
                    chapterId = ch.id,
                    subjectNameBn = sub.nameBn,
                    paperLabel = sub.paperLabel,
                    chapterNumber = ch.chapterNumber,
                    chapterTitleBn = ch.titleBn,
                    priorityLabel = ch.priorityLevel.labelBn,
                    isBookmarked = ch.isBookmarked,
                    pendingTopics = remainingTopics.map { it.titleBn },
                    totalTopicsCount = allTopics.size,
                    pendingTopicItems = remainingTopics.map {
                        StudyHubAiRepository.PlannerTopicInput(it.id, it.titleBn)
                    },
                )
            }

        if (candidateInputs.isEmpty()) {
            dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                extraErrorMessage = "যোগ করার মতো আর কোনো অসমাপ্ত অধ্যায় বা টপিক বাকি নেই!",
            )
            return
        }

        val clampedExtraMin = extraMinutes.coerceIn(30, 240)
        if (!state.aiModeStatus.isAiActive) {
            // Smart offline extra fallback so the button still works smoothly offline.
            val fullyTargetedChapterIds = state.chapters.filter { ch ->
                val allTopics = topicsByChapter[ch.id].orEmpty()
                ch.isCompleted ||
                    (allTopics.isEmpty() && ch.id in existingChapterMap) ||
                    (allTopics.isNotEmpty() && allTopics.none { !it.isCompleted && it.id !in alreadyTargetedTopicIds })
            }.map { it.id }.toSet()

            val offlineExtra = GuidanceEngine.computeDailyGuidance(
                subjects = state.subjects,
                chapters = state.chapters,
                topics = state.topics,
                intensity = if (clampedExtraMin <= 60) DailyIntensity.LIGHT else DailyIntensity.BALANCED,
                targetDays = null,
                excludedChapterIds = fullyTargetedChapterIds,
                excludedTopicIds = alreadyTargetedTopicIds,
            )
            val newItems = offlineExtra.recommendations.map { rec ->
                AiPlannedChapterItem(
                    chapterId = rec.chapterId,
                    allocatedMinutes = (clampedExtraMin / maxOf(1, offlineExtra.recommendations.size)).coerceIn(20, 120),
                    reasonBn = "অতিরিক্ত পড়া • ${rec.reasonBn}",
                    topicTitles = rec.targetTopics.map { it.titleBn },
                    targetTopicIds = rec.targetTopics.mapNotNull { it.topicId },
                    isManuallyAdded = false,
                )
            }
            if (newItems.isEmpty()) {
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                    extraErrorMessage = "নতুন পড়া পাওয়া যায়নি।",
                )
                return
            }
            viewModelScope.launch {
                mergeAndSaveExtraItems(
                    scope = scope,
                    todayKey = todayKey,
                    extraMinutes = clampedExtraMin,
                    newItems = newItems,
                    markAsAi = currentPlan?.isAiPlanned ?: false,
                    assistantReply = null,
                )
                onSuccess()
            }
            return
        }

        extraStudyJob?.cancel()
        dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
            isGeneratingExtra = true,
            extraErrorMessage = null,
        )

        val config = currentAiRuntimeConfig(state.preferences)
        extraStudyJob = viewModelScope.launch {
            try {
                val result = aiRepository.generateDailyTargetPlan(
                    uidScope = scope,
                    dateKey = todayKey,
                    dailyMinutes = clampedExtraMin,
                    availableChapters = candidateInputs,
                    chatHistory = emptyList(),
                    userInstruction = customInstruction?.trim()?.ifBlank { null },
                    forceRefresh = true,
                    isExtraStudyAppend = true,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                mergeAndSaveExtraItems(
                    scope = scope,
                    todayKey = todayKey,
                    extraMinutes = clampedExtraMin,
                    newItems = result.plan.plannedChapters,
                    markAsAi = true,
                    assistantReply = result.assistantReplyBn,
                )
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                    isGeneratingExtra = false,
                    extraErrorMessage = null,
                )
                onSuccess()
            } catch (e: Exception) {
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                    isGeneratingExtra = false,
                    extraErrorMessage = e.message ?: "অতিরিক্ত পড়া যোগ করা যায়নি।",
                )
            }
        }
    }

    fun appendManualExtraStudyItems(
        wholeChapterIds: Set<Long>,
        topicIdsByChapter: Map<Long, List<Long>>,
    ) {
        val state = uiState.value
        val todayKey = GuidanceEngine.todayDateKey()
        val scope = activeCacheScope(state.authUser)
        val currentPlan = dailyTargetPlannerState.value.activePlan?.takeIf { it.dateKey == todayKey }
        val chaptersById = state.chapters.associateBy { it.id }
        val topicsByChapter = state.topics.groupBy { it.chapterId }

        val targetChapterIds = (wholeChapterIds + topicIdsByChapter.keys).distinct()
        val newItems = targetChapterIds.mapNotNull { chId ->
            val ch = chaptersById[chId] ?: return@mapNotNull null
            val allTopics = topicsByChapter[chId].orEmpty()
            val explicitTopicIds = topicIdsByChapter[chId].orEmpty().distinct()
            val chosenTopics = if (explicitTopicIds.isNotEmpty()) {
                allTopics.filter { it.id in explicitTopicIds }
            } else {
                allTopics.filter { !it.isCompleted }
            }
            AiPlannedChapterItem(
                chapterId = ch.id,
                allocatedMinutes = maxOf(20, chosenTopics.size * 15).coerceIn(20, 120),
                reasonBn = "আপনার নিজস্ব অতিরিক্ত লক্ষ্য হিসেবে যোগ করা হয়েছে",
                topicTitles = chosenTopics.map { it.titleBn },
                targetTopicIds = chosenTopics.map { it.id },
                isManuallyAdded = true,
            )
        }
        if (newItems.isEmpty()) return

        viewModelScope.launch {
            mergeAndSaveExtraItems(
                scope = scope,
                todayKey = todayKey,
                extraMinutes = newItems.sumOf { it.allocatedMinutes },
                newItems = newItems,
                markAsAi = currentPlan?.isAiPlanned ?: false,
                assistantReply = null,
            )
        }
    }

    private suspend fun mergeAndSaveExtraItems(
        scope: String,
        todayKey: String,
        extraMinutes: Int,
        newItems: List<AiPlannedChapterItem>,
        markAsAi: Boolean,
        assistantReply: String?,
    ) {
        dailyLockMutex.withLock {
            val basePlan = withContext(Dispatchers.IO) {
                ensureTodayLockedPlanLocked(scopeOverride = scope)?.takeIf { it.dateKey == todayKey }
            } ?: dailyTargetPlannerState.value.activePlan?.takeIf { it.dateKey == todayKey }
            val updatedPlan = GuidanceEngine.mergeExtraItemsIntoLockedPlan(
                todayKey = todayKey,
                basePlan = basePlan,
                extraMinutes = extraMinutes,
                newItems = newItems,
                markAsAi = markAsAi,
            )
            withContext(Dispatchers.IO) {
                aiRepository.saveActiveDailyPlan(scope, updatedPlan)
            }

            val updatedMessages = if (!assistantReply.isNullOrBlank()) {
                dailyTargetPlannerState.value.chatMessages + DailyPlannerChatMessage(
                    id = "ai_extra_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "অতিরিক্ত পড়া যোগ হয়েছে: $assistantReply",
                )
            } else {
                dailyTargetPlannerState.value.chatMessages
            }

            dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                activePlan = updatedPlan,
                chatMessages = updatedMessages,
                extraErrorMessage = null,
            )
        }
    }

    private suspend fun ensureTodayLockedPlanLocked(
        scopeOverride: String? = null,
        subjectsOverride: List<SubjectEntity>? = null,
        chaptersOverride: List<ChapterEntity>? = null,
        topicsOverride: List<SyllabusTopicEntity>? = null,
        prefsOverride: StudyPreferencesData? = null,
    ): AiDailyTargetPlan? {
        val todayKey = GuidanceEngine.todayDateKey()
        val current = dailyTargetPlannerState.value.activePlan
        if (current != null && current.dateKey == todayKey) {
            return current
        }

        val scope = scopeOverride ?: activeCacheScope(authUserFlow.value)
        val savedPlan = withContext(Dispatchers.IO) {
            aiRepository.loadActiveDailyPlanWithGuestFallback(scope, todayKey)
        }
        if (savedPlan != null) {
            dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
                activePlan = savedPlan,
            )
            return savedPlan
        }

        val subjects = subjectsOverride ?: withContext(Dispatchers.IO) { dao.getAllSubjectsOnce() }
        val chapters = chaptersOverride ?: withContext(Dispatchers.IO) { dao.getAllChaptersOnce() }
        if (subjects.isEmpty() || chapters.isEmpty()) return null
        val topics = topicsOverride ?: withContext(Dispatchers.IO) { dao.getAllTopicsOnce() }
        val prefs = prefsOverride ?: prefsStore.preferencesFlow.first()

        val profiles = GuidanceEngine.computeSubjectDifficultyProfiles(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            manualDifficulties = uxSessionState.value.manualDifficulties,
            revisionRecords = revisionSessionState.value.records,
        )
        val offlineGuidance = GuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            intensity = prefs.dailyIntensity,
            targetDays = prefs.targetDays,
            difficultyProfiles = profiles,
            preferredDailyMinutes = prefs.dailyStudyMinutes,
        )
        if (offlineGuidance.recommendations.isEmpty()) return null

        val lockedOfflinePlan = GuidanceEngine.buildOfflineLockedPlan(
            dateKey = todayKey,
            dailyMinutes = prefs.dailyStudyMinutes ?: 120,
            guidance = offlineGuidance,
        )
        withContext(Dispatchers.IO) {
            aiRepository.saveActiveDailyPlan(scope, lockedOfflinePlan)
        }
        dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(
            activePlan = lockedOfflinePlan,
        )
        return lockedOfflinePlan
    }

    private suspend fun ensureTodayLockedPlanBeforeMutation() {
        dailyLockMutex.withLock {
            ensureTodayLockedPlanLocked()
        }
    }

    private suspend fun clearNonAiLockedPlanIfActive() {
        val scope = activeCacheScope()
        dailyLockMutex.withLock {
            val current = dailyTargetPlannerState.value.activePlan ?: return@withLock
            if (!current.isAiPlanned) {
                val subjects = withContext(Dispatchers.IO) { dao.getAllSubjectsOnce() }
                val chapters = withContext(Dispatchers.IO) { dao.getAllChaptersOnce() }
                val topics = withContext(Dispatchers.IO) { dao.getAllTopicsOnce() }
                val prefs = prefsStore.preferencesFlow.first()
                val currentResolved = GuidanceEngine.resolveLockedDailyGuidance(
                    plan = current,
                    subjects = subjects,
                    chapters = chapters,
                    topics = topics,
                    intensity = prefs.dailyIntensity,
                    targetDays = prefs.targetDays,
                    preferredDailyMinutes = prefs.dailyStudyMinutes,
                )
                if (currentResolved != null &&
                    (currentResolved.isTodayTargetCompleted || currentResolved.completedTodayCount > 0)
                ) {
                    return@withLock
                }
                withContext(Dispatchers.IO) {
                    aiRepository.clearActiveDailyPlan(scope)
                }
                dailyTargetPlannerState.value = dailyTargetPlannerState.value.copy(activePlan = null)
                ensureTodayLockedPlanLocked(scopeOverride = scope)
            }
        }
    }

    // Chapter-wise & Book-wise Revision System
    fun recordChapterRevision(chapterId: Long, confidence: RevisionConfidence) {
        val scope = activeCacheScope()
        val now = System.currentTimeMillis()
        val currentMap = revisionSessionState.value.records.toMutableMap()
        val prev = currentMap[chapterId]
        currentMap[chapterId] = ChapterRevisionRecord(
            chapterId = chapterId,
            revisionCount = (prev?.revisionCount ?: 0) + 1,
            lastRevisedAtMs = now,
            confidence = confidence,
        )
        revisionSessionState.value = revisionSessionState.value.copy(records = currentMap)
        viewModelScope.launch(Dispatchers.IO) {
            aiRepository.saveRevisionRecords(scope, currentMap)
            recordActivityTodayLocked()
        }
    }

    fun recordBookRevision(subjectId: Long, confidence: RevisionConfidence) {
        val state = uiState.value
        val subjectChapters = state.chapters.filter { it.subjectId == subjectId }
        if (subjectChapters.isEmpty()) return
        val scope = activeCacheScope(state.authUser)
        val now = System.currentTimeMillis()
        val currentMap = revisionSessionState.value.records.toMutableMap()
        subjectChapters.forEach { ch ->
            val prev = currentMap[ch.id]
            currentMap[ch.id] = ChapterRevisionRecord(
                chapterId = ch.id,
                revisionCount = (prev?.revisionCount ?: 0) + 1,
                lastRevisedAtMs = now,
                confidence = confidence,
            )
        }
        revisionSessionState.value = revisionSessionState.value.copy(records = currentMap)
        viewModelScope.launch(Dispatchers.IO) {
            aiRepository.saveRevisionRecords(scope, currentMap)
            recordActivityTodayLocked()
        }
    }

    fun clearChapterRevision(chapterId: Long) {
        val scope = activeCacheScope()
        val currentMap = revisionSessionState.value.records.toMutableMap()
        if (currentMap.remove(chapterId) == null) return
        revisionSessionState.value = revisionSessionState.value.copy(records = currentMap)
        viewModelScope.launch(Dispatchers.IO) {
            aiRepository.saveRevisionRecords(scope, currentMap)
        }
    }

    fun requestRevisionAiGuide(
        scopeMode: RevisionScopeMode,
        subjectId: Long?,
        chapterId: Long?,
        studentHint: String = "",
        forceRefresh: Boolean = false,
    ) {
        val state = uiState.value
        if (!state.aiModeStatus.isAiActive) {
            revisionSessionState.value = revisionSessionState.value.copy(
                aiGuide = AiTaskState.Error(
                    aiInactiveErrorMessage("অফলাইন মোড চালু আছে। রিভিশন AI শিট পেতে অনলাইন মোড চালু করুন।")
                )
            )
            return
        }

        val subjectsById = state.subjects.associateBy { it.id }
        val topicsByChapter = state.topics.groupBy { it.chapterId }
        val flashcardsByChapter = state.flashcards.groupBy { it.chapterId }
        val questionsByChapter = state.practiceQuestions.groupBy { it.chapterId }
        val records = state.revisionRecords

        val (scopeTitleBn, contextSummaryBn) = when (scopeMode) {
            RevisionScopeMode.CHAPTER_WISE -> {
                val chapter = state.chapters.firstOrNull { it.id == chapterId }
                    ?: subjectId?.let { sid -> state.chapters.firstOrNull { it.subjectId == sid } }
                    ?: state.chapters.firstOrNull()
                if (chapter == null) {
                    revisionSessionState.value = revisionSessionState.value.copy(
                        aiGuide = AiTaskState.Error("রিভিশন গাইড তৈরির জন্য কোনো অধ্যায় পাওয়া যায়নি।")
                    )
                    return
                }
                val subject = subjectsById[chapter.subjectId]
                val title = "${subject?.nameBn ?: "বিষয়"} (${subject?.paperLabel.orEmpty()}) • অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}"
                val chTopics = topicsByChapter[chapter.id].orEmpty()
                val chCards = flashcardsByChapter[chapter.id].orEmpty()
                val chQuestions = questionsByChapter[chapter.id].orEmpty()
                val rec = records[chapter.id]

                val summary = buildString {
                    appendLine("বিষয়: ${subject?.nameBn ?: ""} (${subject?.paperLabel.orEmpty()})")
                    appendLine("অধ্যায় ${chapter.chapterNumber}: ${chapter.titleBn}")
                    if (chapter.summaryBn.isNotBlank()) {
                        appendLine("অধ্যায়ের সারাংশ: ${chapter.summaryBn}")
                    }
                    appendLine("অধ্যায়ের অবস্থা: ${if (chapter.isCompleted) "পড়া সম্পন্ন" else "চলমান"}, গুরুত্ব: ${chapter.priorityLevel.labelBn}")
                    if (rec != null && rec.revisionCount > 0) {
                        appendLine("রিভিশন সংখ্যা: ${rec.revisionCount} বার, আত্মবিশ্বাস: ${rec.confidence.labelBn}")
                    } else {
                        appendLine("রিভিশন সংখ্যা: এখনো রিভিশন দেওয়া হয়নি")
                    }
                    if (chTopics.isNotEmpty()) {
                        appendLine("মূল টপিকসমূহ:")
                        chTopics.take(10).forEach { topic ->
                            val status = if (topic.isCompleted) "পড়া হয়েছে" else "বাকি"
                            val subs = topic.subtopicsText.trim().takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                            appendLine("- ${topic.titleBn}$subs [$status]")
                        }
                    }
                    if (chapter.noteText.isNotBlank()) {
                        appendLine("শিক্ষার্থীর সংরক্ষিত নোট (সারাংশ): ${chapter.noteText.take(450)}")
                    }
                    val weakCards = chCards.filter { it.masteryLevel < 2 }
                    if (weakCards.isNotEmpty()) {
                        appendLine("দুর্বল ফ্ল্যাশকার্ড (${weakCards.size}টি):")
                        weakCards.take(4).forEach { card ->
                            appendLine("- প্রশ্ন: ${card.frontText} | উত্তর: ${card.backText.take(100)}")
                        }
                    }
                    val revQuestions = chQuestions.filter { it.needsRevision }
                    if (revQuestions.isNotEmpty()) {
                        appendLine("ভুল/রিভিশন প্রয়োজনীয় প্রশ্ন (${revQuestions.size}টি):")
                        revQuestions.take(4).forEach { q ->
                            appendLine("- ${q.promptText.take(140)}")
                        }
                    }
                }.trim()
                title to summary
            }

            RevisionScopeMode.BOOK_WISE -> {
                val targetSubject = subjectId?.let { subjectsById[it] }
                val targetSubjects = if (targetSubject != null) listOf(targetSubject) else state.subjects
                val targetChapters = if (targetSubject != null) {
                    state.chapters.filter { it.subjectId == targetSubject.id }
                } else {
                    state.chapters
                }
                if (targetChapters.isEmpty()) {
                    revisionSessionState.value = revisionSessionState.value.copy(
                        aiGuide = AiTaskState.Error("রিভিশন গাইড তৈরির জন্য কোনো বই বা অধ্যায় পাওয়া যায়নি।")
                    )
                    return
                }
                val title = if (targetSubject != null) {
                    "${targetSubject.nameBn} (${targetSubject.paperLabel})"
                } else {
                    "সব HSC ব্যবসায় শিক্ষা বইসমূহ (${GuidanceEngine.toBanglaDigits(targetSubjects.size)}টি)"
                }
                val summary = buildString {
                    appendLine("বই/বিষয়ের পরিধি: $title")
                    targetSubjects.take(8).forEach { sub ->
                        val subChapters = targetChapters.filter { it.subjectId == sub.id }
                        val revisedCount = subChapters.count { (records[it.id]?.revisionCount ?: 0) > 0 }
                        val weakCount = subChapters.count {
                            records[it.id]?.confidence == RevisionConfidence.NEEDS_WORK ||
                                questionsByChapter[it.id].orEmpty().any { q -> q.needsRevision }
                        }
                        appendLine("বই: ${sub.nameBn} (${sub.paperLabel}) — মোট অধ্যায় ${subChapters.size}, রিভিশন ${revisedCount}, দুর্বল/বাকি অংশ $weakCount")
                        subChapters
                            .sortedWith(compareBy<ChapterEntity> { records[it.id]?.confidence?.level ?: 0 }.thenByDescending { it.priorityLevel.ordinal })
                            .take(6)
                            .forEach { ch ->
                                val rec = records[ch.id]
                                val revInfo = if (rec != null && rec.revisionCount > 0) {
                                    "রিভিশন ${rec.revisionCount}বার (${rec.confidence.shortBn})"
                                } else {
                                    "রিভিশন বাকি"
                                }
                                val weakQCount = questionsByChapter[ch.id].orEmpty().count { it.needsRevision }
                                appendLine("  * অধ্যায় ${ch.chapterNumber} ${ch.titleBn} [$revInfo, গুরুত্ব: ${ch.priorityLevel.labelBn}, রিভিশন প্রশ্ন: $weakQCount]")
                            }
                    }
                }.trim()
                title to summary
            }
        }

        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)
        revisionGuideJob?.cancel()
        revisionSessionState.value = revisionSessionState.value.copy(aiGuide = AiTaskState.Loading)
        revisionGuideJob = viewModelScope.launch {
            try {
                val result = aiRepository.generateRevisionGuide(
                    uidScope = scope,
                    scopeMode = scopeMode,
                    scopeTitleBn = scopeTitleBn,
                    contextSummaryBn = contextSummaryBn,
                    studentHint = studentHint,
                    forceRefresh = forceRefresh,
                    runtimeConfig = config,
                )
                refreshCacheCounter()
                revisionSessionState.value = revisionSessionState.value.copy(
                    aiGuide = AiTaskState.Success(result),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                revisionSessionState.value = revisionSessionState.value.copy(
                    aiGuide = AiTaskState.Error(e.message ?: "AI রিভিশন গাইড তৈরি করা যায়নি।"),
                )
            }
        }
    }

    fun clearRevisionAiGuide() {
        revisionGuideJob?.cancel()
        revisionSessionState.value = revisionSessionState.value.copy(aiGuide = AiTaskState.Idle)
    }

    // Universal Context-Aware AI Suggestion System
    fun requestContextualAiSuggestions(
        surface: AiSuggestionSurface,
        scopeId: Long = -1L,
        forceRefresh: Boolean = false,
    ) {
        val state = uiState.value
        val scope = activeCacheScope(state.authUser)
        val config = currentAiRuntimeConfig(state.preferences)
        suggestionJobs[surface]?.cancel()

        val loadingMap = uxSessionState.value.suggestionsBySurface.toMutableMap()
        loadingMap[surface] = ScopedAiState(scopeId, AiTaskState.Loading)
        uxSessionState.value = uxSessionState.value.copy(suggestionsBySurface = loadingMap)

        suggestionJobs[surface] = viewModelScope.launch {
            try {
                val bundle = withContext(Dispatchers.IO) {
                    ContextualAiSuggestionEngine.generateSuggestions(
                        aiRepository = aiRepository,
                        surface = surface,
                        scopeId = scopeId,
                        uidScope = scope,
                        isAiOnlineEnabled = state.aiModeStatus.isAiActive,
                        runtimeConfig = config,
                        subjects = state.subjects,
                        chapters = state.chapters,
                        topics = state.topics,
                        flashcards = state.flashcards,
                        questions = state.practiceQuestions,
                        revisionRecords = state.revisionRecords,
                        difficultyProfiles = state.subjectDifficultyProfiles,
                        todayRecommendations = state.dailyStudyGuidance.recommendations,
                        dailyMinutes = state.preferences.dailyStudyMinutes ?: 120,
                        forceRefresh = forceRefresh,
                    )
                }
                refreshCacheCounter()
                val updatedMap = uxSessionState.value.suggestionsBySurface.toMutableMap()
                updatedMap[surface] = ScopedAiState(scopeId, AiTaskState.Success(bundle))
                uxSessionState.value = uxSessionState.value.copy(suggestionsBySurface = updatedMap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errorMap = uxSessionState.value.suggestionsBySurface.toMutableMap()
                errorMap[surface] = ScopedAiState(
                    scopeId,
                    AiTaskState.Error(e.message ?: "AI সাজেশন বিশ্লেষণ করা যায়নি।"),
                )
                uxSessionState.value = uxSessionState.value.copy(suggestionsBySurface = errorMap)
            }
        }
    }

    fun dismissContextualAiSuggestions(surface: AiSuggestionSurface) {
        suggestionJobs[surface]?.cancel()
        val updatedMap = uxSessionState.value.suggestionsBySurface.toMutableMap()
        updatedMap.remove(surface)
        uxSessionState.value = uxSessionState.value.copy(suggestionsBySurface = updatedMap)
    }

    fun applyContextualAiSuggestion(
        surface: AiSuggestionSurface,
        item: AiSuggestionItem,
        onNavigateToChapter: ((Long) -> Unit)? = null,
        onNavigateToRevisionQuiz: ((Long?, Long?) -> Unit)? = null,
    ) {
        // Mark item applied immediately for 1-tap visual feedback
        val currentMap = uxSessionState.value.suggestionsBySurface.toMutableMap()
        val existingScoped = currentMap[surface]
        val currentSuccess = existingScoped?.state as? AiTaskState.Success<AiContextSuggestionBundle>
        if (currentSuccess != null) {
            val updatedItems = currentSuccess.data.items.map {
                if (it.id == item.id) it.copy(isApplied = true) else it
            }
            currentMap[surface] = existingScoped.copy(
                state = AiTaskState.Success(currentSuccess.data.copy(items = updatedItems))
            )
            uxSessionState.value = uxSessionState.value.copy(suggestionsBySurface = currentMap)
        }

        when (item.actionType) {
            AiSuggestionActionType.ADD_SUBJECT -> {
                addSubject(
                    nameBn = item.subjectName.ifBlank { item.titleBn },
                    paperLabel = item.subjectPaper,
                    category = item.subjectCategory,
                    codeLabel = item.subjectCode,
                    difficulty = item.suggestedDifficulty,
                )
            }

            AiSuggestionActionType.ADD_CHAPTER -> {
                val targetSubjectId = item.targetSubjectId ?: return
                addChapter(
                    subjectId = targetSubjectId,
                    chapterNumber = item.chapterNumber,
                    titleBn = item.subjectName.ifBlank { item.titleBn },
                    summaryBn = item.extraText,
                )
            }

            AiSuggestionActionType.ADD_TO_TODAY_TARGET -> {
                val targetChapterId = item.targetChapterId ?: return
                appendManualExtraStudyItems(
                    wholeChapterIds = setOf(targetChapterId),
                    topicIdsByChapter = emptyMap(),
                )
            }

            AiSuggestionActionType.APPEND_CHAPTER_NOTE -> {
                val targetChapterId = item.targetChapterId ?: return
                val addition = item.extraText.trim().ifBlank { item.reasonBn.trim() }
                if (addition.isBlank()) return
                viewModelScope.launch(Dispatchers.IO) {
                    val ch = dao.getChapterById(targetChapterId) ?: return@launch
                    val merged = if (ch.noteText.isBlank()) {
                        addition
                    } else {
                        "${ch.noteText.trim()}\n\n$addition"
                    }
                    dao.updateChapter(
                        ch.copy(
                            noteText = merged,
                            noteUpdatedAt = System.currentTimeMillis(),
                        )
                    )
                }
            }

            AiSuggestionActionType.ADD_FLASHCARD -> {
                val targetChapterId = item.targetChapterId ?: return
                addFlashcard(
                    chapterId = targetChapterId,
                    frontText = item.subjectName.ifBlank { item.titleBn },
                    backText = item.extraText.ifBlank { item.reasonBn },
                )
            }

            AiSuggestionActionType.ADD_PRACTICE_QUESTION -> {
                val targetChapterId = item.targetChapterId ?: return
                addPracticeQuestion(
                    chapterId = targetChapterId,
                    questionType = item.questionType,
                    promptText = item.subjectName.ifBlank { item.titleBn },
                    optionA = item.optionA,
                    optionB = item.optionB,
                    optionC = item.optionC,
                    optionD = item.optionD,
                    correctAnswer = item.correctAnswer,
                    explanationText = item.extraText,
                )
            }

            AiSuggestionActionType.START_REVISION_CHAPTER -> {
                item.targetChapterId?.let { chId -> onNavigateToChapter?.invoke(chId) }
            }

            AiSuggestionActionType.START_REVISION_QUIZ -> {
                onNavigateToRevisionQuiz?.invoke(item.targetSubjectId, item.targetChapterId)
            }
        }
    }
}

fun formatStudyMinutesBn(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceAtLeast(0)
    val hours = clamped / 60
    val mins = clamped % 60
    return when {
        hours > 0 && mins > 0 -> "${GuidanceEngine.toBanglaDigits(hours)} ঘণ্টা ${GuidanceEngine.toBanglaDigits(mins)} মিনিট"
        hours > 0 -> "${GuidanceEngine.toBanglaDigits(hours)} ঘণ্টা"
        else -> "${GuidanceEngine.toBanglaDigits(mins)} মিনিট"
    }
}
