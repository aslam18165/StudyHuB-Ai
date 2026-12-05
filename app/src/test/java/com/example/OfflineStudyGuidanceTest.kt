package com.example

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ai.resolveModelRoute
import com.example.data.local.BackupExportManager
import com.example.data.local.BackupPreferencesSnapshot
import com.example.data.local.ChapterEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.StudyActivityDayEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiEngineMode
import com.example.domain.AiModelSelection
import com.example.domain.AiTaskTier
import com.example.domain.ChapterPriority
import com.example.domain.DailyIntensity
import com.example.domain.FocusProblemType
import com.example.domain.MaterialThemeStyle
import com.example.domain.QuestionType
import com.example.domain.TextMergeMode
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.domain.UiEffectSettings
import com.example.domain.UiLightingPalette
import com.example.domain.UiLightingPreset
import com.example.domain.VerificationStatus
import com.example.ui.theme.PaperSepiaDarkScheme
import com.example.ui.theme.PaperSepiaLightScheme
import com.example.ui.theme.StudyTextMergeConfig
import com.example.ui.theme.presetColorScheme
import com.google.firebase.ai.type.ThinkingLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun `text merge modes and paper sepia plus rose theme resolve distinct configurations`() {
        assertEquals(
            listOf(TextMergeMode.COMPACT, TextMergeMode.READER_FOCUS, TextMergeMode.ACADEMIC),
            TextMergeMode.activeModes,
        )

        val offConfig = StudyTextMergeConfig(TextMergeMode.OFF)
        val compactConfig = StudyTextMergeConfig(TextMergeMode.COMPACT)
        val readerConfig = StudyTextMergeConfig(TextMergeMode.READER_FOCUS)
        val academicConfig = StudyTextMergeConfig(TextMergeMode.ACADEMIC)

        assertFalse(offConfig.enabled)
        assertEquals(TextAlign.Start, offConfig.bodyTextAlign)
        assertTrue(compactConfig.enabled && readerConfig.enabled && academicConfig.enabled)
        assertEquals(TextAlign.Justify, compactConfig.bodyTextAlign)
        assertEquals(TextAlign.Justify, readerConfig.bodyTextAlign)
        assertEquals(TextAlign.Justify, academicConfig.bodyTextAlign)

        assertTrue(compactConfig.cardSpacing < academicConfig.cardSpacing)
        assertTrue(academicConfig.cardSpacing < readerConfig.cardSpacing)
        assertEquals(18.dp, readerConfig.cardPadding)

        assertTrue(MaterialThemeStyle.entries.contains(MaterialThemeStyle.PAPER_SEPIA))
        assertTrue(ThemeColorPreset.entries.contains(ThemeColorPreset.ROSE))
        assertNotEquals(PaperSepiaLightScheme.background, PaperSepiaDarkScheme.background)
        assertNotEquals(
            presetColorScheme(ThemeColorPreset.INDIGO, darkTheme = false).primary,
            presetColorScheme(ThemeColorPreset.ROSE, darkTheme = false).primary,
        )
    }

    @Test
    fun `ai model selector routes auto tasks by tier and respects manual model constraints`() {
        val (lightPrimary, lightFallback) = resolveModelRoute(AiModelSelection.AUTO, AiTaskTier.LIGHTWEIGHT)
        assertEquals("gemini-3.5-flash-lite", lightPrimary.modelId)
        assertEquals(ThinkingLevel.MINIMAL, lightPrimary.thinkingLevel)
        assertEquals("gemini-4-hydrogen", lightFallback.modelId)
        assertEquals(ThinkingLevel.LOW, lightFallback.thinkingLevel)

        val (balancedPrimary, balancedFallback) = resolveModelRoute(AiModelSelection.AUTO, AiTaskTier.BALANCED)
        assertEquals("gemini-4-hydrogen", balancedPrimary.modelId)
        assertEquals(ThinkingLevel.LOW, balancedPrimary.thinkingLevel)
        assertEquals("gemini-3.5-flash-lite", balancedFallback.modelId)

        val (deepPrimary, deepFallback) = resolveModelRoute(AiModelSelection.AUTO, AiTaskTier.DEEP_REASONING)
        assertEquals("gemini-4-argon", deepPrimary.modelId)
        assertEquals(ThinkingLevel.LOW, deepPrimary.thinkingLevel)
        assertEquals("gemini-4-hydrogen", deepFallback.modelId)

        val (flash38Primary, _) = resolveModelRoute(AiModelSelection.GEMINI_3_8_FLASH, AiTaskTier.LIGHTWEIGHT)
        assertEquals("gemini-3.8-flash", flash38Primary.modelId)
        assertEquals(ThinkingLevel.LOW, flash38Primary.thinkingLevel)
    }

    @Test
    fun `offline backup export and parse round trip preserves curriculum, goals, preferences, BOM, and v3 compatibility`() {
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
        )
        val chapters = listOf(
            ChapterEntity(
                id = 10L,
                subjectId = 1L,
                chapterNumber = 2,
                titleBn = "হিসাবের বইসমূহ",
                summaryBn = "জাবেদা ও খতিয়ান",
                isCompleted = true,
                isBookmarked = true,
                noteText = "নগদান বই ও জাবেদার নিয়ম",
                noteUpdatedAt = 1700000000000L,
                verificationStatus = VerificationStatus.USER_VERIFIED,
                orderIndex = 2,
                priorityLevel = ChapterPriority.BOARD_FOCUS,
            ),
        )
        val topics = listOf(
            SyllabusTopicEntity(
                id = 100L,
                chapterId = 10L,
                titleBn = "দুতরফা দাখিলা",
                subtopicsText = "ডেবিট, ক্রেডিট",
                isCompleted = true,
                isBookmarked = false,
                verificationStatus = VerificationStatus.USER_VERIFIED,
                orderIndex = 1,
            ),
        )
        val flashcards = listOf(
            FlashcardEntity(
                id = 200L,
                chapterId = 10L,
                frontText = "সম্পদ বৃদ্ধি পেলে?",
                backText = "ডেবিট হয়",
                masteryLevel = 2,
                verificationStatus = VerificationStatus.USER_VERIFIED,
                updatedAt = 1700000000000L,
            ),
        )
        val questions = listOf(
            PracticeQuestionEntity(
                id = 300L,
                chapterId = 10L,
                questionType = QuestionType.MCQ,
                promptText = "দায় বৃদ্ধি পেলে কী হয়?",
                optionA = "ডেবিট",
                optionB = "ক্রেডিট",
                optionC = "নগদ",
                optionD = "কোনোটিই নয়",
                correctAnswer = "B",
                explanationText = "দায় ক্রেডিট উদ্বৃত্ত প্রকাশ করে।",
                verificationStatus = VerificationStatus.USER_VERIFIED,
                createdAt = 1700000000000L,
                isBookmarked = true,
                needsRevision = true,
            ),
        )
        val activityDays = listOf(
            StudyActivityDayEntity("2026-12-05", completedCount = 3, updatedAt = 1700000000000L),
        )
        val prefsSnapshot = BackupPreferencesSnapshot(
            dailyIntensity = DailyIntensity.INTENSIVE,
            targetDays = 45,
            dailyStudyMinutes = 150,
            themeMode = ThemeMode.DARK,
            materialThemeStyle = MaterialThemeStyle.PAPER_SEPIA,
            themeColorPreset = ThemeColorPreset.ROSE,
            textMergeMode = TextMergeMode.READER_FOCUS,
            aiModelSelection = AiModelSelection.GEMINI_4_ARGON,
            aiEngineMode = AiEngineMode.FIREBASE_AI_LOGIC,
            preferOfflineMode = false,
            uiEffects = UiEffectSettings(
                preset = UiLightingPreset.CUSTOM,
                palette = UiLightingPalette.AURORA,
                cardTransparency = 0.35f,
            ),
        )

        val json = BackupExportManager.serializeToJson(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            flashcards = flashcards,
            practiceQuestions = questions,
            activityDays = activityDays,
            preferences = prefsSnapshot,
            exportedAt = 1700000000000L,
        )

        // Include UTF-8 BOM prefix to verify real-world Android document resilience
        val parsed = BackupExportManager.parseBackupJson("\uFEFF$json")
        assertEquals(4, parsed.schemaVersion)
        assertEquals(1, parsed.subjects.size)
        assertEquals("নগদান বই ও জাবেদার নিয়ম", parsed.subjects[0].chapters[0].chapter.noteText)
        assertEquals(1, parsed.subjects[0].chapters[0].topics.size)
        assertEquals(1, parsed.subjects[0].chapters[0].flashcards.size)
        assertEquals(1, parsed.subjects[0].chapters[0].practiceQuestions.size)
        assertEquals(1, parsed.activityDays.size)

        val restoredPrefs = parsed.preferences
        assertNotNull(restoredPrefs)
        assertEquals(DailyIntensity.INTENSIVE, restoredPrefs!!.dailyIntensity)
        assertEquals(45, restoredPrefs.targetDays)
        assertEquals(150, restoredPrefs.dailyStudyMinutes)
        assertEquals(ThemeMode.DARK, restoredPrefs.themeMode)
        assertEquals(MaterialThemeStyle.PAPER_SEPIA, restoredPrefs.materialThemeStyle)
        assertEquals(ThemeColorPreset.ROSE, restoredPrefs.themeColorPreset)
        assertEquals(TextMergeMode.READER_FOCUS, restoredPrefs.textMergeMode)
        assertEquals(AiModelSelection.GEMINI_4_ARGON, restoredPrefs.aiModelSelection)
        assertEquals(0.35f, restoredPrefs.uiEffects!!.cardTransparency, 0.001f)

        // Verify v3 backup (without preferences block) still restores cleanly
        val v3Json = BackupExportManager.serializeToJson(
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            flashcards = flashcards,
            practiceQuestions = questions,
            activityDays = activityDays,
            preferences = null,
        )
        val parsedV3 = BackupExportManager.parseBackupJson(v3Json)
        assertEquals(1, parsedV3.subjects.size)
        assertNull(parsedV3.preferences)
    }
}
