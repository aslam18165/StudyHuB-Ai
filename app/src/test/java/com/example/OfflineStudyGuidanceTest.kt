package com.example

import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.StudyActivityDayEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.ChapterPriority
import com.example.domain.DailyIntensity
import com.example.domain.FocusProblemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class OfflineStudyGuidanceTest {

    @Test
    fun `bangla digit conversion and normalization round trip`() {
        assertEquals("১২৩৪৫", GuidanceEngine.toBanglaDigits(12345))
        assertEquals("2026-12-04", GuidanceEngine.normalizeDigitsToAscii("২০২৬-১২-০৪"))
    }

    @Test
    fun `daily guidance prioritizes partially completed and board focus chapters`() {
        val subjects = listOf(
            SubjectEntity(
                id = 1L,
                nameBn = "হিসাববিজ্ঞান",
                paperLabel = "১ম পত্র",
                category = "ব্যবসায় শিক্ষা",
                codeLabel = "২৫৩",
                displayOrder = 1,
                isStarterTemplate = true,
            ),
            SubjectEntity(
                id = 2L,
                nameBn = "ব্যবসায় সংগঠন ও ব্যবস্থাপনা",
                paperLabel = "১ম পত্র",
                category = "ব্যবসায় শিক্ষা",
                codeLabel = "২৭৭",
                displayOrder = 2,
                isStarterTemplate = true,
            ),
        )
        val chapters = listOf(
            ChapterEntity(
                id = 10L,
                subjectId = 1L,
                chapterNumber = 1,
                titleBn = "হিসাববিজ্ঞান পরিচিতি",
                summaryBn = "মৌলিক ধারণা",
                isCompleted = false,
                orderIndex = 1,
                priorityLevel = ChapterPriority.NORMAL,
            ),
            ChapterEntity(
                id = 11L,
                subjectId = 1L,
                chapterNumber = 2,
                titleBn = "হিসাবের বইসমূহ",
                summaryBn = "জাবেদা ও খতিয়ান",
                isCompleted = false,
                orderIndex = 2,
                priorityLevel = ChapterPriority.BOARD_FOCUS,
            ),
            ChapterEntity(
                id = 20L,
                subjectId = 2L,
                chapterNumber = 1,
                titleBn = "ব্যবসায়ের মৌলিক ধারণা",
                summaryBn = "শিল্প ও বাণিজ্য",
                isCompleted = false,
                orderIndex = 1,
                priorityLevel = ChapterPriority.NORMAL,
            ),
        )
        val topics = listOf(
            SyllabusTopicEntity(
                id = 100L,
                chapterId = 20L,
                titleBn = "ব্যবসায়ের বৈশিষ্ট্য",
                subtopicsText = "",
                isCompleted = true,
                orderIndex = 1,
            ),
            SyllabusTopicEntity(
                id = 101L,
                chapterId = 20L,
                titleBn = "শিল্পের প্রকারভেদ",
                subtopicsText = "",
                isCompleted = false,
                orderIndex = 2,
            ),
            SyllabusTopicEntity(
                id = 102L,
                chapterId = 11L,
                titleBn = "জাবেদা দাখিলা",
                subtopicsText = "",
                isCompleted = false,
                orderIndex = 1,
            ),
        )

        val guidance = GuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            intensity = DailyIntensity.BALANCED,
            targetDays = null,
        )

        assertFalse(guidance.isAllCompleted)
        assertEquals(2, guidance.recommendations.size)
        assertEquals(20L, guidance.recommendations.first().chapterId)
        assertEquals(11L, guidance.recommendations[1].chapterId)
    }

    @Test
    fun `all completed chapters returns completion guidance`() {
        val subjects = listOf(
            SubjectEntity(
                id = 1L,
                nameBn = "ফিন্যান্স ও ব্যাংকিং",
                paperLabel = "১ম পত্র",
                category = "ব্যবসায় শিক্ষা",
                codeLabel = "২৯২",
                displayOrder = 1,
                isStarterTemplate = true,
            ),
        )
        val chapters = listOf(
            ChapterEntity(
                id = 1L,
                subjectId = 1L,
                chapterNumber = 1,
                titleBn = "অর্থায়নের সূচনা",
                summaryBn = "অর্থের সময়মূল্য",
                isCompleted = true,
                orderIndex = 1,
            ),
        )

        val guidance = GuidanceEngine.computeDailyGuidance(
            subjects = subjects,
            chapters = chapters,
            topics = emptyList(),
            intensity = DailyIntensity.LIGHT,
            targetDays = 10,
        )

        assertTrue(guidance.isAllCompleted)
        assertTrue(guidance.recommendations.isEmpty())
    }

    @Test
    fun `focus problems and streak summarize pending and active days accurately`() {
        val subjects = listOf(
            SubjectEntity(
                id = 1L,
                nameBn = "তথ্য ও যোগাযোগ প্রযুক্তি",
                paperLabel = "একক পত্র",
                category = "আবশ্যিক",
                codeLabel = "২৭৫",
                displayOrder = 1,
                isStarterTemplate = true,
            ),
        )
        val chapters = listOf(
            ChapterEntity(
                id = 5L,
                subjectId = 1L,
                chapterNumber = 3,
                titleBn = "সংখ্যা পদ্ধতি ও ডিজিটাল ডিভাইস",
                summaryBn = "বাইনারি রূপান্তর",
                isCompleted = false,
                isBookmarked = true,
                orderIndex = 3,
            ),
        )

        val problems = GuidanceEngine.computeFocusProblems(subjects, chapters, emptyList())
        assertTrue(problems.any { it.type == FocusProblemType.BOOKMARKED_PRIORITY })

        val fixedDate = LocalDate.of(2026, 12, 4)
        val nowMs = fixedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 1000L
        val activityDays = listOf(
            StudyActivityDayEntity("2026-12-04", completedCount = 2, updatedAt = nowMs),
            StudyActivityDayEntity("2026-12-03", completedCount = 1, updatedAt = nowMs),
            StudyActivityDayEntity("2026-12-02", completedCount = 1, updatedAt = nowMs),
        )

        val streak = GuidanceEngine.computeStudyStreak(activityDays, nowMs = nowMs)
        assertEquals(3, streak.currentStreakDays)
        assertEquals(3, streak.activeThisWeekCount)
        assertEquals(7, streak.weekDays.size)
        assertTrue(Instant.ofEpochMilli(nowMs).toEpochMilli() > 0L)
    }
}
