package com.example

import com.example.data.local.ChapterEntity
import com.example.data.local.DailyIntensity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.repository.OfflineStudyGuidanceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
