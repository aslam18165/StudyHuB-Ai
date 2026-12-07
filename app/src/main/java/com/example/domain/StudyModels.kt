package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.data.local.ChapterEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity

enum class ThemeMode(val labelBn: String) {
    SYSTEM("সিস্টেম"),
    LIGHT("লাইট"),
    DARK("ডার্ক"),
}

enum class MaterialThemeStyle(
    val labelBn: String,
    val subtitleBn: String,
) {
    MATERIAL_YOU("Material You", "সিস্টেম ডাইনামিক রঙ"),
    MATERIAL_3_CLASSIC("Material 3 ক্লাসিক", "বিশুদ্ধ M3 টোনাল স্টাইল"),
    CUSTOM_ACCENT("কাস্টম রঙ", "পছন্দমতো অ্যাকসেন্ট প্যালেট"),
    PAPER_SEPIA("পেপার / সেপিয়া", "বই পড়ার আরামদায়ক থিম"),
}

enum class ThemeColorPreset(val labelBn: String) {
    DYNAMIC("ডাইনামিক"),
    INDIGO("ইন্ডিগো"),
    EMERALD("এমেরাল্ড"),
    PURPLE("পার্পল"),
    TEAL("টিল"),
    AMBER("অ্যাম্বার"),
    ROSE("রোজ"),
}

enum class TextMergeMode(
    val labelBn: String,
    val shortTagBn: String,
    val subtitleBn: String,
) {
    OFF(
        labelBn = "সাধারণ",
        shortTagBn = "স্ট্যান্ডার্ড",
        subtitleBn = "স্বাভাবিক হেডিং ও বডি ফন্ট এবং স্ট্যান্ডার্ড স্পেসিং",
    ),
    COMPACT(
        labelBn = "কম্প্যাক্ট",
        shortTagBn = "দ্রুত রিভিশন",
        subtitleBn = "একক ফন্ট, ঘন জাস্টিফাইড প্যারা ও এক স্ক্রিনে বেশি তথ্য",
    ),
    READER_FOCUS(
        labelBn = "রিডার ফোকাস",
        shortTagBn = "আরামদায়ক পড়া",
        subtitleBn = "বড় বাংলা লেখা, প্রশস্ত লাইন গ্যাপ ও চোখে আরামদায়ক মার্জিন",
    ),
    ACADEMIC(
        labelBn = "একাডেমিক",
        shortTagBn = "বই ও নোট স্টাইল",
        subtitleBn = "সুসংগঠিত হেডিং, ফরমাল জাস্টিফাইড লেআউট ও সুষম স্পেসিং",
    );

    val isEnabled: Boolean get() = this != OFF

    companion object {
        val activeModes: List<TextMergeMode>
            get() = listOf(COMPACT, READER_FOCUS, ACADEMIC)
    }
}

enum class UiLightingPreset(
    val labelBn: String,
    val subtitleBn: String,
) {
    CLASSIC("ক্লাসিক ক্লিন", "স্ট্যান্ডার্ড পরিচ্ছন্ন লুক"),
    FROST_STUDIO("ফ্রস্ট স্টুডিও", "নরম গ্লাস ও থিম-ম্যাচড গ্লো"),
    AURORA_GLOW("অরোরা গ্লো", "বহুবর্ণের অ্যাম্বিয়েন্ট লাইটিং"),
    NEON_CYBER("নিয়ন সাইবার", "উজ্জ্বল সাইবার এজ গ্লো ও স্পটলাইট"),
    SUNSET_AMBER("ওয়ার্ম সানসেট", "উষ্ণ সোনালি আভা ও গ্লাস কার্ড"),
    CUSTOM("কাস্টম", "আপনার নিজের সাজানো সেটিংস"),
}

enum class UiLightingPalette(val labelBn: String) {
    AUTO_THEME("থিম অনুযায়ী"),
    AURORA("অরোরা"),
    CYBER_NEON("সাইবার নিয়ন"),
    SUNSET_GOLD("সানসেট গোল্ড"),
    COSMIC_VIOLET("কসমিক ভায়োলেট"),
}

@Immutable
data class UiEffectSettings(
    val preset: UiLightingPreset = UiLightingPreset.FROST_STUDIO,
    val palette: UiLightingPalette = UiLightingPalette.AUTO_THEME,
    val edgeGlowEnabled: Boolean = false,
    val gradientLightingEnabled: Boolean = true,
    val glassmorphismEnabled: Boolean = true,
    val cardTransparency: Float = 0.16f,
    val glassBlurLevel: Float = 0.35f,
    val glowIntensity: Float = 0.42f,
    val animationSpeed: Float = 1.0f,
    val touchSpotlightEnabled: Boolean = false,
) {
    /**
     * Smooth Light Mode: continuous background phase loop runs only when user chooses
     * explicitly animated glow presets (Aurora Glow, Neon Cyber, or Custom high-intensity/speed).
     */
    val shouldAnimateAmbient: Boolean
        get() = (edgeGlowEnabled || gradientLightingEnabled) &&
            (preset == UiLightingPreset.AURORA_GLOW ||
                preset == UiLightingPreset.NEON_CYBER ||
                preset == UiLightingPreset.CUSTOM)

    companion object {
        fun forPreset(preset: UiLightingPreset): UiEffectSettings = when (preset) {
            UiLightingPreset.CLASSIC -> UiEffectSettings(
                preset = UiLightingPreset.CLASSIC,
                palette = UiLightingPalette.AUTO_THEME,
                edgeGlowEnabled = false,
                gradientLightingEnabled = false,
                glassmorphismEnabled = false,
                cardTransparency = 0.0f,
                glassBlurLevel = 0.0f,
                glowIntensity = 0.30f,
                animationSpeed = 1.0f,
                touchSpotlightEnabled = false,
            )
            UiLightingPreset.FROST_STUDIO -> UiEffectSettings(
                preset = UiLightingPreset.FROST_STUDIO,
                palette = UiLightingPalette.AUTO_THEME,
                edgeGlowEnabled = false,
                gradientLightingEnabled = true,
                glassmorphismEnabled = true,
                cardTransparency = 0.16f,
                glassBlurLevel = 0.35f,
                glowIntensity = 0.42f,
                animationSpeed = 1.0f,
                touchSpotlightEnabled = false,
            )
            UiLightingPreset.AURORA_GLOW -> UiEffectSettings(
                preset = UiLightingPreset.AURORA_GLOW,
                palette = UiLightingPalette.AURORA,
                edgeGlowEnabled = true,
                gradientLightingEnabled = true,
                glassmorphismEnabled = true,
                cardTransparency = 0.18f,
                glassBlurLevel = 0.45f,
                glowIntensity = 0.68f,
                animationSpeed = 1.10f,
                touchSpotlightEnabled = true,
            )
            UiLightingPreset.NEON_CYBER -> UiEffectSettings(
                preset = UiLightingPreset.NEON_CYBER,
                palette = UiLightingPalette.CYBER_NEON,
                edgeGlowEnabled = true,
                gradientLightingEnabled = true,
                glassmorphismEnabled = true,
                cardTransparency = 0.22f,
                glassBlurLevel = 0.50f,
                glowIntensity = 0.85f,
                animationSpeed = 1.40f,
                touchSpotlightEnabled = true,
            )
            UiLightingPreset.SUNSET_AMBER -> UiEffectSettings(
                preset = UiLightingPreset.SUNSET_AMBER,
                palette = UiLightingPalette.SUNSET_GOLD,
                edgeGlowEnabled = true,
                gradientLightingEnabled = true,
                glassmorphismEnabled = true,
                cardTransparency = 0.16f,
                glassBlurLevel = 0.40f,
                glowIntensity = 0.58f,
                animationSpeed = 0.85f,
                touchSpotlightEnabled = false,
            )
            UiLightingPreset.CUSTOM -> UiEffectSettings(preset = UiLightingPreset.CUSTOM)
        }
    }
}

enum class DailyIntensity(
    val labelBn: String,
    val chapterQuota: Int,
    val topicQuota: Int,
    val descriptionBn: String,
) {
    LIGHT("হালকা লক্ষ্য", 1, 2, "দিনে ১টি অধ্যায় বা ২টি মূল টপিক"),
    BALANCED("স্বাভাবিক লক্ষ্য", 2, 4, "দিনে ২টি অধ্যায় বা ৪টি মূল টপিক"),
    INTENSIVE("নিবিড় প্রস্তুতি", 3, 6, "দিনে ৩টি অধ্যায় বা ৬টি মূল টপিক"),
}

enum class VerificationStatus {
    USER_VERIFIED,
    STARTER_UNVERIFIED,
    AI_APPROVED,
}

enum class ChapterPriority(val labelBn: String) {
    NORMAL("সাধারণ"),
    IMPORTANT("গুরুত্বপূর্ণ"),
    BOARD_FOCUS("বোর্ড ফোকাস"),
}

enum class QuestionType {
    MCQ,
    CQ,
}

enum class FocusProblemType(val labelBn: String) {
    PARTIAL_CHAPTER("চলমান অসমাপ্ত অধ্যায়"),
    BOOKMARKED_PRIORITY("গুরুত্বপূর্ণ / বুকমার্ক"),
    NO_TOPICS("টপিক যোগ বাকি"),
    UNVERIFIED_SYLLABUS("সিলেবাস যাচাই বাকি"),
}

enum class SubjectDifficulty(
    val labelBn: String,
    val baseWeight: Float,
    val descriptionBn: String,
) {
    EASY("সহজ", 0.75f, "কম সময়ে আয়ত্তযোগ্য বই"),
    MEDIUM("মাঝারি", 1.0f, "স্বাভাবিক গুরুত্ব ও মাঝারি সময়"),
    HARD("কঠিন", 1.35f, "জটিল বা বেশি চর্চার বই — তুলনামূলক বেশি সময়"),
}

@Immutable
data class SubjectDifficultyProfile(
    val subjectId: Long,
    val manualDifficulty: SubjectDifficulty,
    val effectiveDifficulty: SubjectDifficulty,
    val effectiveWeight: Float,
    val autoAdjusted: Boolean = false,
    val autoReasonBn: String = "",
)

@Immutable
data class BookStudyAllocation(
    val subjectId: Long,
    val subjectNameBn: String,
    val paperLabel: String,
    val allocatedMinutes: Int,
    val manualDifficulty: SubjectDifficulty,
    val effectiveDifficulty: SubjectDifficulty,
    val autoAdjusted: Boolean = false,
    val autoNoteBn: String = "",
    val chapterCount: Int = 1,
)

@Immutable
data class SubjectWithStats(
    val subject: SubjectEntity,
    val totalChapters: Int,
    val completedChapters: Int,
    val totalTopics: Int,
    val completedTopics: Int,
    val bookmarkedChapters: Int,
    val notesCount: Int,
    val verifiedChapters: Int,
    val progressFraction: Float,
    val progressPercent: Int,
    val manualDifficulty: SubjectDifficulty = SubjectDifficulty.MEDIUM,
    val effectiveDifficulty: SubjectDifficulty = SubjectDifficulty.MEDIUM,
    val isDifficultyAutoAdjusted: Boolean = false,
    val difficultyAutoNoteBn: String = "",
)

@Immutable
data class ChapterWithDetails(
    val chapter: ChapterEntity,
    val subject: SubjectEntity,
    val topics: List<SyllabusTopicEntity>,
    val completedTopicCount: Int,
    val totalTopicCount: Int,
)

@Immutable
data class FocusProblemItem(
    val id: String,
    val type: FocusProblemType,
    val subjectId: Long,
    val subjectNameBn: String,
    val paperLabel: String,
    val chapterId: Long,
    val chapterNumber: Int,
    val chapterTitleBn: String,
    val detailBn: String,
)

@Immutable
data class DailyTargetTopicItem(
    val topicId: Long?,
    val titleBn: String,
    val isCompleted: Boolean,
)

@Immutable
data class DailyRecommendationItem(
    val subjectId: Long,
    val subjectNameBn: String,
    val paperLabel: String,
    val chapterId: Long,
    val chapterNumber: Int,
    val chapterTitleBn: String,
    val pendingTopicTitles: List<String>,
    val reasonBn: String,
    val isBookmarked: Boolean,
    val priorityLevel: ChapterPriority,
    val allocatedMinutes: Int? = null,
    val targetTopics: List<DailyTargetTopicItem> = emptyList(),
    val isChapterCompleted: Boolean = false,
    val isTodayTargetCompleted: Boolean = false,
    val totalTopicsInChapter: Int = 0,
    val completedTopicsInChapter: Int = 0,
    val isManuallyAdded: Boolean = false,
    val subjectDifficulty: SubjectDifficulty = SubjectDifficulty.MEDIUM,
    val isDifficultyAutoAdjusted: Boolean = false,
)

@Immutable
data class DailyStudyGuidance(
    val intensity: DailyIntensity,
    val targetDays: Int?,
    val headlineBn: String,
    val summaryBn: String,
    val dailyPaceNoteBn: String,
    val recommendedChapterCount: Int,
    val recommendedTopicCount: Int,
    val recommendations: List<DailyRecommendationItem>,
    val isAllCompleted: Boolean,
    val isAiPlanned: Boolean = false,
    val plannedMinutes: Int? = null,
    val isTodayTargetCompleted: Boolean = false,
    val completedTodayCount: Int = 0,
    val bookTimeAllocations: List<BookStudyAllocation> = emptyList(),
)

@Immutable
data class AiPlannedChapterItem(
    val chapterId: Long,
    val allocatedMinutes: Int,
    val reasonBn: String,
    val topicTitles: List<String>,
    val targetTopicIds: List<Long> = emptyList(),
    val isManuallyAdded: Boolean = false,
)

@Immutable
data class AiDailyTargetPlan(
    val dateKey: String,
    val dailyMinutes: Int,
    val headlineBn: String,
    val summaryBn: String,
    val paceNoteBn: String,
    val plannedChapters: List<AiPlannedChapterItem>,
    val isFromChat: Boolean = false,
    val isAiPlanned: Boolean = true,
    val completedFallbackTopicKeys: Set<String> = emptySet(),
)

@Immutable
data class DailyPlannerChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

@Immutable
data class DailyTargetPlannerUiState(
    val isPlanning: Boolean = false,
    val planningStatusBn: String = "",
    val errorMessage: String? = null,
    val activePlan: AiDailyTargetPlan? = null,
    val chatMessages: List<DailyPlannerChatMessage> = emptyList(),
    val isGeneratingExtra: Boolean = false,
    val extraErrorMessage: String? = null,
)

@Immutable
data class SyllabusDraftItem(
    val id: String,
    val titleBn: String,
    val subtopicsText: String,
    val isSelected: Boolean = true,
    val isFromAi: Boolean = true,
    val rationaleBn: String = "",
)

@Immutable
data class TopicRecheckItem(
    val topicId: Long,
    val originalTitleBn: String,
    val isComplete: Boolean,
    val statusLabelBn: String,
    val feedbackBn: String,
    val suggestedSubtopicsText: String,
    val applyUpdate: Boolean,
)

@Immutable
data class ChapterTopicAuditResult(
    val chapterId: Long,
    val overallSummaryBn: String,
    val existingReviews: List<TopicRecheckItem>,
    val missingTopics: List<SyllabusDraftItem>,
)

@Immutable
data class ChapterDraftItem(
    val id: String,
    val chapterNumber: Int,
    val titleBn: String,
    val summaryBn: String,
    val isSelected: Boolean = true,
)

@Immutable
data class FlashcardDraftItem(
    val id: String,
    val frontText: String,
    val backText: String,
    val isSelected: Boolean = true,
)

@Immutable
data class PracticeQuestionDraftItem(
    val id: String,
    val questionType: QuestionType,
    val promptText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String,
    val explanationText: String,
    val isSelected: Boolean = true,
)

@Immutable
data class StreakDayUi(
    val dateKey: String,
    val dayShortBn: String,
    val isActive: Boolean,
    val isToday: Boolean,
    val activityCount: Int,
)

@Immutable
data class StudyStreakSummary(
    val currentStreakDays: Int,
    val activeThisWeekCount: Int,
    val weekDays: List<StreakDayUi>,
)

@Immutable
data class StudySummaryStats(
    val totalSubjects: Int,
    val totalChapters: Int,
    val completedChapters: Int,
    val totalTopics: Int,
    val completedTopics: Int,
    val verifiedItemsCount: Int,
    val unverifiedItemsCount: Int,
    val savedNotesCount: Int,
    val bookmarkedCount: Int,
    val overallProgressFraction: Float,
    val overallPercent: Int,
)

@Immutable
data class AuthUserSummary(
    val uid: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?,
)

enum class AiEngineMode(
    val labelBn: String,
    val subtitleBn: String,
) {
    FIREBASE_AI_LOGIC("Firebase AI (লগইন ছাড়াই)", "Google লগইন ছাড়াই সরাসরি অ্যাপ থেকে চলবে"),
    CUSTOM_API_KEY("নিজস্ব Gemini API Key", "আপনার Google AI Studio Key দিয়ে সরাসরি চলবে"),
}

enum class AiTaskTier {
    LIGHTWEIGHT,
    BALANCED,
    DEEP_REASONING,
}

enum class AiModelSelection(
    val labelBn: String,
    val badgeBn: String,
    val subtitleBn: String,
    val fixedModelId: String?,
) {
    AUTO(
        labelBn = "অটো (স্মার্ট নির্বাচন)",
        badgeBn = "স্মার্ট",
        subtitleBn = "সহজ কাজে দ্রুত ও গভীর প্রশ্নে শক্তিশালী মডেল নিজেই বেছে নেবে",
        fixedModelId = null,
    ),
    GEMINI_4_HYDROGEN(
        labelBn = "Gemini 4 Hydrogen",
        badgeBn = "ভারসাম্যপূর্ণ",
        subtitleBn = "দৈনন্দিন নোট, সারাংশ ও পরিকল্পনার জন্য নির্ভরযোগ্য প্রধান মডেল",
        fixedModelId = "gemini-4-hydrogen",
    ),
    GEMINI_3_8_FLASH(
        labelBn = "Gemini 3.8 Flash",
        badgeBn = "দ্রুত",
        subtitleBn = "মাঝারি জটিল কাজে দ্রুত ও পরিচ্ছন্ন উত্তর তৈরির জন্য উপযোগী",
        fixedModelId = "gemini-3.8-flash",
    ),
    GEMINI_3_5_FLASH_LITE(
        labelBn = "Gemini 3.5 Flash Lite",
        badgeBn = "সবচেয়ে হালকা",
        subtitleBn = "কম সময়ে ও কম ডেটায় দ্রুত টিপস ও সংক্ষিপ্ত উত্তর",
        fixedModelId = "gemini-3.5-flash-lite",
    ),
    GEMINI_4_ARGON(
        labelBn = "Gemini 4 Argon",
        badgeBn = "গভীর বিশ্লেষণ",
        subtitleBn = "জটিল সৃজনশীল প্রশ্ন, কুইজ ও বিশদ ব্যাখ্যার জন্য উচ্চ ক্ষমতাসম্পন্ন",
        fixedModelId = "gemini-4-argon",
    );
}

@Immutable
data class AiModeStatus(
    val preferOfflineMode: Boolean,
    val isSignedIn: Boolean,
    val isAiActive: Boolean,
    val activeProviderLabel: String,
    val engineMode: AiEngineMode = AiEngineMode.FIREBASE_AI_LOGIC,
    val modelSelection: AiModelSelection = AiModelSelection.AUTO,
    val hasCustomApiKey: Boolean = false,
)

@Immutable
sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

@Immutable
data class ScopedAiState<T>(
    val targetId: Long,
    val state: AiTaskState<T>,
)

enum class RevisionScopeMode(val labelBn: String) {
    CHAPTER_WISE("অধ্যায়ভিত্তিক"),
    BOOK_WISE("বই ভিত্তিক"),
}

enum class RevisionConfidence(
    val level: Int,
    val labelBn: String,
    val shortBn: String,
) {
    NEEDS_WORK(1, "আবার দেখতে হবে", "দুর্বল"),
    MODERATE(2, "মোটামুটি আয়ত্ত", "মোটামুটি"),
    MASTERED(3, "ভালো আয়ত্ত", "আয়ত্ত");

    companion object {
        fun fromLevel(level: Int): RevisionConfidence =
            entries.firstOrNull { it.level == level } ?: MODERATE
    }
}

@Immutable
data class ChapterRevisionRecord(
    val chapterId: Long,
    val revisionCount: Int = 0,
    val lastRevisedAtMs: Long = 0L,
    val confidence: RevisionConfidence = RevisionConfidence.MODERATE,
)

@Immutable
data class RevisionRecallItem(
    val questionBn: String,
    val answerBn: String,
)

@Immutable
data class RevisionAiGuideResult(
    val scopeMode: RevisionScopeMode,
    val scopeTitleBn: String,
    val headlineBn: String,
    val priorityFocusBn: String,
    val keyTakeaways: List<String>,
    val selfCheckPrompts: List<RevisionRecallItem>,
    val examTrapTipBn: String,
)

enum class AiSuggestionSurface(val labelBn: String) {
    SUBJECTS("বিষয় বিশ্লেষণ"),
    CHAPTERS("অধ্যায় বিশ্লেষণ"),
    TODAY_TARGET("আজকের টার্গেট বিশ্লেষণ"),
    REVISION("রিভিশন বিশ্লেষণ"),
    CHAPTER_NOTES("অধ্যায় নোট বিশ্লেষণ"),
    PRACTICE("অনুশীলন ও ফ্ল্যাশকার্ড বিশ্লেষণ"),
}

enum class AiSuggestionActionType {
    ADD_SUBJECT,
    ADD_CHAPTER,
    ADD_TO_TODAY_TARGET,
    START_REVISION_CHAPTER,
    START_REVISION_QUIZ,
    APPEND_CHAPTER_NOTE,
    ADD_FLASHCARD,
    ADD_PRACTICE_QUESTION,
}

@Immutable
data class AiSuggestionItem(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val badgeBn: String,
    val reasonBn: String,
    val actionLabelBn: String,
    val actionType: AiSuggestionActionType,
    val subjectName: String = "",
    val subjectPaper: String = "",
    val subjectCategory: String = "",
    val subjectCode: String = "",
    val suggestedDifficulty: SubjectDifficulty = SubjectDifficulty.MEDIUM,
    val targetSubjectId: Long? = null,
    val targetChapterId: Long? = null,
    val chapterNumber: Int = 1,
    val extraText: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctAnswer: String = "",
    val questionType: QuestionType = QuestionType.MCQ,
    val isApplied: Boolean = false,
)

@Immutable
data class AiContextSuggestionBundle(
    val surface: AiSuggestionSurface,
    val scopeId: Long = -1L,
    val summaryBn: String,
    val isFromOnlineAi: Boolean,
    val items: List<AiSuggestionItem>,
)

