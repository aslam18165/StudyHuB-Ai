package com.example

import com.example.data.backup.BackupExportManager
import com.example.data.local.AiProvider
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterPriority
import com.example.data.local.DailyIntensity
import com.example.data.local.FlashcardEntity
import com.example.data.local.FocusProblemType
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.QuestionType
import com.example.data.local.StudyActivityDayEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.VerificationStatus
import com.example.data.repository.OfflineStudyGuidanceEngine
import com.example.data.security.SecureApiKeyManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class OfflineStudyGuidanceTest {

    @Test
    fun offlineGuidancePrioritizesPartiallyCompletedAndBookmarkedChapters() {
        val subjects = listOf(
            SubjectEntity(1, "হিসাববিজ্ঞান", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৫৩", 1),
            SubjectEntity(2, "ফিন্যান্স, ব্যাংকিং ও বিমা", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৯২", 2)
        )
        val chapters = listOf(
            ChapterEntity(10, 1, 1, "হিসাববিজ্ঞান পরিচিতি", isCompleted = false, isBookmarked = false, orderIndex = 1),
            ChapterEntity(20, 2, 2, "অর্থের সময়মূল্য", isCompleted = false, isBookmarked = true, orderIndex = 2)
        )
        val topics = listOf(
            SyllabusTopicEntity(101, 10, "টপিক ১", isCompleted = false),
            SyllabusTopicEntity(201, 20, "চক্রবৃদ্ধিকরণ", isCompleted = true),
            SyllabusTopicEntity(202, 20, "বাট্টাকরণ", isCompleted = false)
        )

        val guidance = OfflineStudyGuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            intensity = DailyIntensity.BALANCED
        )

        assertFalse(guidance.isAllCompleted)
        assertEquals(2, guidance.recommendations.size)
        assertEquals(20L, guidance.recommendations.first().chapterId)
        assertTrue(guidance.headlineBn.contains("২টি অধ্যায়"))
    }

    @Test
    fun offlineGuidanceHandlesAllCompletedGracefully() {
        val subjects = listOf(SubjectEntity(1, "হিসাববিজ্ঞান", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৫৩", 1))
        val chapters = listOf(ChapterEntity(10, 1, 1, "হিসাববিজ্ঞান পরিচিতি", isCompleted = true))

        val guidance = OfflineStudyGuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = emptyList(),
            intensity = DailyIntensity.LIGHT
        )

        assertTrue(guidance.isAllCompleted)
        assertTrue(guidance.recommendations.isEmpty())
    }

    @Test
    fun offlineGuidanceHandlesEmptySubjectsGracefully() {
        val guidance = OfflineStudyGuidanceEngine.computeDailyGuidance(
            subjects = emptyList(),
            chapters = emptyList(),
            topics = emptyList(),
            intensity = DailyIntensity.BALANCED
        )

        assertFalse(guidance.isAllCompleted)
        assertEquals(0, guidance.recommendedChapterCount)
        assertEquals(0, guidance.recommendedTopicCount)
        assertTrue(guidance.recommendations.isEmpty())
    }

    @Test
    fun offlineGuidanceExcludesTopicsFromCompletedChaptersAndHandlesZeroTopics() {
        val subjects = listOf(SubjectEntity(1, "বাংলা", "১ম পত্র", "আবশ্যিক", "১০১", 1))
        val chapters = listOf(
            ChapterEntity(10, 1, 1, "অধ্যায় ১", isCompleted = true, orderIndex = 1),
            ChapterEntity(11, 1, 2, "অধ্যায় ২", isCompleted = false, orderIndex = 2)
        )
        // Orphaned incomplete topic under completed chapter 10 should not inflate remaining count
        val topics = listOf(
            SyllabusTopicEntity(101, 10, "পুরোনো টপিক", isCompleted = false)
        )

        val guidance = OfflineStudyGuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            intensity = DailyIntensity.BALANCED
        )

        assertEquals(1, guidance.recommendedChapterCount)
        assertEquals(0, guidance.recommendedTopicCount)
        assertEquals("আজ ১টি অধ্যায় পড়ুন", guidance.headlineBn)
        assertTrue(guidance.summaryBn.contains("০টি টপিক বাকি আছে"))
    }

    @Test
    fun offlineGuidanceAllocatesFullTopicQuotaWhenOneChapterRemains() {
        val subjects = listOf(SubjectEntity(1, "হিসাববিজ্ঞান", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৫৩", 1))
        val chapters = listOf(ChapterEntity(10, 1, 1, "হিসাববিজ্ঞান পরিচিতি", isCompleted = false))
        val topics = (1..5).map { idx ->
            SyllabusTopicEntity(idx.toLong(), 10, "টপিক $idx", isCompleted = false)
        }

        val guidance = OfflineStudyGuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            intensity = DailyIntensity.BALANCED // quota = 4
        )

        assertEquals(1, guidance.recommendedChapterCount)
        assertEquals(4, guidance.recommendedTopicCount)
        assertEquals(4, guidance.recommendations.single().pendingTopicTitles.size)
    }

    @Test
    fun offlineGuidanceCalculatesDailyQuotaFromManualTargetDays() {
        val subjects = listOf(
            SubjectEntity(1, "হিসাববিজ্ঞান", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৫৩", 1),
            SubjectEntity(2, "ফিন্যান্স", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৯২", 2)
        )
        // 10 incomplete chapters over 2 target days -> ceil(10 / 2) = 5 chapters/day
        val chapters = (1..10).map { idx ->
            ChapterEntity(
                id = idx.toLong(),
                subjectId = if (idx % 2 == 0) 2L else 1L,
                chapterNumber = idx,
                titleBn = "অধ্যায় $idx",
                isCompleted = false,
                orderIndex = idx
            )
        }

        val guidance = OfflineStudyGuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = emptyList(),
            intensity = DailyIntensity.LIGHT,
            targetDays = 2
        )

        assertEquals(2, guidance.targetDays)
        assertEquals(5, guidance.recommendedChapterCount)
        assertEquals(5, guidance.recommendations.size)
        assertTrue(guidance.headlineBn.contains("লক্ষ্য ২ দিন"))
        assertTrue(guidance.dailyPaceNoteBn.contains("প্রতিদিন অন্তত ৫টি অধ্যায়"))
    }

    @Test
    fun focusProblemsSurfacesPartialBookmarkedNoTopicAndUnverifiedChapters() {
        val subjects = listOf(
            SubjectEntity(1, "হিসাববিজ্ঞান", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৫৩", 1)
        )
        val chapters = listOf(
            ChapterEntity(10, 1, 1, "চলমান অধ্যায়", verificationStatus = VerificationStatus.USER_VERIFIED),
            ChapterEntity(20, 1, 2, "বুকমার্ক অধ্যায়", isBookmarked = true, verificationStatus = VerificationStatus.USER_VERIFIED),
            ChapterEntity(30, 1, 3, "টপিকহীন অধ্যায়", verificationStatus = VerificationStatus.USER_VERIFIED),
            ChapterEntity(40, 1, 4, "অযাচাইকৃত অধ্যায়", verificationStatus = VerificationStatus.STARTER_UNVERIFIED)
        )
        val topics = listOf(
            SyllabusTopicEntity(101, 10, "শেষ টপিক", isCompleted = true),
            SyllabusTopicEntity(102, 10, "বাকি টপিক", isCompleted = false),
            SyllabusTopicEntity(201, 20, "বুকমার্ক টপিক", isCompleted = false),
            SyllabusTopicEntity(401, 40, "অযাচাইকৃত টপিক", isCompleted = false)
        )

        val problems = OfflineStudyGuidanceEngine.computeFocusProblems(subjects, chapters, topics)

        assertEquals(4, problems.size)
        assertEquals(FocusProblemType.PARTIAL_CHAPTER, problems[0].type)
        assertEquals(10L, problems[0].chapterId)
        assertEquals(FocusProblemType.BOOKMARKED_PRIORITY, problems[1].type)
        assertEquals(20L, problems[1].chapterId)
        assertEquals(FocusProblemType.NO_TOPICS, problems[2].type)
        assertEquals(30L, problems[2].chapterId)
        assertEquals(FocusProblemType.UNVERIFIED_SYLLABUS, problems[3].type)
        assertEquals(40L, problems[3].chapterId)
    }

    @Test
    fun apiKeySanitizerAndProviderDetectionSupportsOpenAiAndGemini() {
        val cleanedOpenAi = SecureApiKeyManager.sanitizeKey("  \"Bearer sk-proj-abc123456789\" \n")
        assertEquals("sk-proj-abc123456789", cleanedOpenAi)
        assertEquals(AiProvider.OPENAI, SecureApiKeyManager.detectProviderFromKey(cleanedOpenAi))

        val cleanedGemini = SecureApiKeyManager.sanitizeKey(" 'AIzaSyTestKey12345' ")
        assertEquals("AIzaSyTestKey12345", cleanedGemini)
        assertEquals(AiProvider.GEMINI, SecureApiKeyManager.detectProviderFromKey(cleanedGemini))
    }

    @Test
    fun banglaDigitsFormatsNumbersAccurately() {
        assertEquals("০", OfflineStudyGuidanceEngine.toBanglaDigits(0))
        assertEquals("১২৩৪৫৬৭৮৯০", OfflineStudyGuidanceEngine.toBanglaDigits(1234567890))
    }

    @Test
    fun offlineGuidancePrioritizesBoardFocusAndImportantChapters() {
        val subjects = listOf(
            SubjectEntity(1, "হিসাববিজ্ঞান", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৫৩", 1)
        )
        val chapters = listOf(
            ChapterEntity(1, 1, 1, "সাধারণ অধ্যায়", priorityLevel = ChapterPriority.NORMAL, orderIndex = 1),
            ChapterEntity(2, 1, 2, "গুরুত্বপূর্ণ অধ্যায়", priorityLevel = ChapterPriority.IMPORTANT, orderIndex = 2),
            ChapterEntity(3, 1, 3, "বোর্ড ফোকাস অধ্যায়", priorityLevel = ChapterPriority.BOARD_FOCUS, orderIndex = 3)
        )

        val guidance = OfflineStudyGuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = emptyList(),
            intensity = DailyIntensity.BALANCED
        )

        assertEquals(2, guidance.recommendations.size)
        assertEquals(3L, guidance.recommendations[0].chapterId)
        assertEquals(ChapterPriority.BOARD_FOCUS, guidance.recommendations[0].priorityLevel)
        assertEquals(2L, guidance.recommendations[1].chapterId)
        assertEquals(ChapterPriority.IMPORTANT, guidance.recommendations[1].priorityLevel)
    }

    @Test
    fun computeStudyStreakCountsConsecutiveDaysAndSevenDayWindow() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = baseCal.timeInMillis

        fun keyDaysAgo(daysAgo: Int): String {
            val c = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            return OfflineStudyGuidanceEngine.todayDateKey(c.timeInMillis)
        }

        val activityDays = listOf(
            StudyActivityDayEntity(dateKey = keyDaysAgo(0), completedCount = 2),
            StudyActivityDayEntity(dateKey = keyDaysAgo(1), completedCount = 1),
            StudyActivityDayEntity(dateKey = keyDaysAgo(2), completedCount = 3),
            // gap on day 3
            StudyActivityDayEntity(dateKey = keyDaysAgo(4), completedCount = 1)
        )

        val summary = OfflineStudyGuidanceEngine.computeStudyStreak(activityDays, nowMs)

        assertEquals(3, summary.currentStreakDays)
        assertEquals(4, summary.activeThisWeekCount)
        assertEquals(7, summary.weekDays.size)
        assertTrue(summary.weekDays.last().isToday)
        assertTrue(summary.weekDays.last().isActive)
    }

    @Test
    fun buildFormattedNotesTextIncludesPriorityNoteAndFlashcard() {
        val subjects = listOf(SubjectEntity(1L, "হিসাববিজ্ঞান", "১ম পত্র", "ব্যবসায় শিক্ষা", "২৫৩", 1))
        val chapters = listOf(
            ChapterEntity(
                id = 10L,
                subjectId = 1L,
                chapterNumber = 1,
                titleBn = "পরিচিতি",
                noteText = "মূল হিসাব সমীকরণ",
                priorityLevel = ChapterPriority.BOARD_FOCUS
            )
        )
        val flashcards = listOf(
            FlashcardEntity(1L, 10L, "দায় বাড়লে?", "ক্রেডিট", 2)
        )

        val formatted = BackupExportManager.buildFormattedNotesText(subjects, chapters, flashcards)
        assertTrue(formatted.contains("হিসাববিজ্ঞান (১ম পত্র)"))
        assertTrue(formatted.contains("বোর্ড ফোকাস"))
        assertTrue(formatted.contains("মূল হিসাব সমীকরণ"))
        assertTrue(formatted.contains("দায় বাড়লে?"))
    }

    @Test
    fun practiceQuestionDefaultsAndRevisionBookmarkFlagsWorkAsExpected() {
        val question = PracticeQuestionEntity(
            id = 5L,
            chapterId = 10L,
            questionType = QuestionType.MCQ,
            promptText = "রেওয়ামিলের মূল উদ্দেশ্য কী?",
            optionA = "গাণিতিক শুদ্ধতা যাচাই",
            optionB = "মুনাফা নির্ণয়",
            optionC = "সম্পদ মূল্যায়ন",
            optionD = "কর নির্ধারণ",
            correctAnswer = "A"
        )

        assertFalse(question.isBookmarked)
        assertFalse(question.needsRevision)

        val flagged = question.copy(isBookmarked = true, needsRevision = true)
        assertTrue(flagged.isBookmarked)
        assertTrue(flagged.needsRevision)
    }
}
