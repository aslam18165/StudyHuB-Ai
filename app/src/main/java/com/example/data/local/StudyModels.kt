package com.example.data.local

enum class ThemeMode(val labelBn: String) {
    SYSTEM("সিস্টেম"),
    LIGHT("লাইট"),
    DARK("ডার্ক")
}

enum class ThemeColorPreset(val labelBn: String) {
    DYNAMIC("ডাইনামিক"),
    INDIGO("ইন্ডিগো"),
    EMERALD("এমেরাল্ড"),
    PURPLE("পার্পল"),
    TEAL("টিল"),
    AMBER("অ্যাম্বার")
}

enum class AiProvider(val labelBn: String, val shortLabel: String) {
    AUTO("স্বয়ংক্রিয় (Gemini / OpenAI)", "স্বয়ংক্রিয়"),
    OPENAI("OpenAI (ChatGPT)", "OpenAI"),
    GEMINI("Google Gemini", "Gemini")
}

enum class DailyIntensity(
    val labelBn: String,
    val chapterQuota: Int,
    val topicQuota: Int,
    val descriptionBn: String
) {
    LIGHT("হালকা লক্ষ্য", 1, 2, "দিনে ১টি অধ্যায় বা ২টি মূল টপিক"),
    BALANCED("স্বাভাবিক লক্ষ্য", 2, 4, "দিনে ২টি অধ্যায় বা ৪টি মূল টপিক"),
    INTENSIVE("নিবিড় প্রস্তুতি", 3, 6, "দিনে ৩টি অধ্যায় বা ৬টি মূল টপিক")
}

enum class FocusProblemType(val labelBn: String) {
    PARTIAL_CHAPTER("চলমান অসমাপ্ত অধ্যায়"),
    BOOKMARKED_PRIORITY("গুরুত্বপূর্ণ / বুকমার্ক"),
    NO_TOPICS("টপিক যোগ বাকি"),
    UNVERIFIED_SYLLABUS("সিলেবাস যাচাই বাকি")
}

data class FocusProblemItem(
    val id: String,
    val type: FocusProblemType,
    val subjectId: Long,
    val subjectNameBn: String,
    val paperLabel: String,
    val chapterId: Long,
    val chapterNumber: Int,
    val chapterTitleBn: String,
    val detailBn: String
)

data class SubjectWithStats(
    val subject: SubjectEntity,
    val totalChapters: Int,
    val completedChapters: Int,
    val totalTopics: Int,
    val completedTopics: Int,
    val bookmarkedChapters: Int,
    val notesCount: Int,
    val verifiedChapters: Int
) {
    val progressFraction: Float
        get() = when {
            totalTopics > 0 -> completedTopics.toFloat() / totalTopics.toFloat()
            totalChapters > 0 -> completedChapters.toFloat() / totalChapters.toFloat()
            else -> 0f
        }

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

data class ChapterWithDetails(
    val chapter: ChapterEntity,
    val subject: SubjectEntity,
    val topics: List<SyllabusTopicEntity>
) {
    val completedTopicCount: Int get() = topics.count { it.isCompleted }
    val totalTopicCount: Int get() = topics.size
}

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
    val priorityLevel: String = ChapterPriority.NORMAL
)

data class DailyStudyGuidance(
    val intensity: DailyIntensity,
    val targetDays: Int? = null,
    val headlineBn: String,
    val summaryBn: String,
    val dailyPaceNoteBn: String = "",
    val recommendedChapterCount: Int,
    val recommendedTopicCount: Int,
    val recommendations: List<DailyRecommendationItem>,
    val isAllCompleted: Boolean
)

data class SyllabusDraftItem(
    val id: String,
    val titleBn: String,
    val subtopicsText: String,
    val isSelected: Boolean = true,
    val isFromAi: Boolean = true
)

data class ChapterDraftItem(
    val id: String,
    val chapterNumber: Int,
    val titleBn: String,
    val summaryBn: String,
    val isSelected: Boolean = true
)

data class FlashcardDraftItem(
    val id: String,
    val frontText: String,
    val backText: String,
    val isSelected: Boolean = true
)

data class PracticeQuestionDraftItem(
    val id: String,
    val questionType: String,
    val promptText: String,
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctAnswer: String = "",
    val explanationText: String = "",
    val isSelected: Boolean = true
)

data class StreakDayUi(
    val dateKey: String,
    val dayShortBn: String,
    val isActive: Boolean,
    val isToday: Boolean,
    val activityCount: Int
)

data class StudyStreakSummary(
    val currentStreakDays: Int = 0,
    val activeThisWeekCount: Int = 0,
    val weekDays: List<StreakDayUi> = emptyList()
)

data class StudySummaryStats(
    val totalSubjects: Int,
    val totalChapters: Int,
    val completedChapters: Int,
    val totalTopics: Int,
    val completedTopics: Int,
    val verifiedItemsCount: Int,
    val unverifiedItemsCount: Int,
    val savedNotesCount: Int,
    val bookmarkedCount: Int
) {
    val overallProgressFraction: Float
        get() = when {
            totalChapters > 0 && totalTopics > 0 -> {
                val chapterRatio = completedChapters.toFloat() / totalChapters
                val topicRatio = completedTopics.toFloat() / totalTopics
                ((chapterRatio + topicRatio) / 2f).coerceIn(0f, 1f)
            }
            totalChapters > 0 -> completedChapters.toFloat() / totalChapters
            else -> 0f
        }

    val overallPercent: Int
        get() = (overallProgressFraction * 100f).toInt().coerceIn(0, 100)
}

data class ApiKeyStatus(
    val isSaved: Boolean = false,
    val maskedPreview: String = "সংরক্ষিত নয়",
    val preferOfflineMode: Boolean = false,
    val selectedProvider: AiProvider = AiProvider.AUTO,
    val activeProviderLabel: String = "অফলাইন"
)
