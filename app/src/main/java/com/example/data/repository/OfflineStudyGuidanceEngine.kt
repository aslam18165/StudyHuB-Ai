package com.example.data.repository

import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterPriority
import com.example.data.local.DailyIntensity
import com.example.data.local.DailyRecommendationItem
import com.example.data.local.DailyStudyGuidance
import com.example.data.local.FocusProblemItem
import com.example.data.local.FocusProblemType
import com.example.data.local.StreakDayUi
import com.example.data.local.StudyActivityDayEntity
import com.example.data.local.StudyStreakSummary
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.VerificationStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

/**
 * Deterministic, 100% offline rule-based daily study guidance & focus-problem engine.
 * Works purely from local SQLite subjects, chapters, topics, and bookmarks—no internet or timers required.
 */
object OfflineStudyGuidanceEngine {

    fun computeDailyGuidance(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        intensity: DailyIntensity,
        targetDays: Int? = null
    ): DailyStudyGuidance {
        if (subjects.isEmpty() || chapters.isEmpty()) {
            return DailyStudyGuidance(
                intensity = intensity,
                targetDays = targetDays,
                headlineBn = "আজ নতুন বিষয় বা অধ্যায় যোগ করুন",
                summaryBn = "আপনার সিলেবাস থেকে অধ্যায় যোগ করলে অফলাইনেই দৈনিক পড়ার পরিকল্পনা তৈরি হবে।",
                recommendedChapterCount = 0,
                recommendedTopicCount = 0,
                recommendations = emptyList(),
                isAllCompleted = false
            )
        }

        val subjectMap = subjects.associateBy { it.id }
        val topicsByChapter = topics.groupBy { it.chapterId }

        val subjectCompletionRatio: Map<Long, Float> = subjects.associate { subject ->
            val subChapters = chapters.filter { it.subjectId == subject.id }
            val ratio = if (subChapters.isEmpty()) 1f
            else subChapters.count { it.isCompleted }.toFloat() / subChapters.size.toFloat()
            subject.id to ratio
        }

        val incompleteChapters = chapters.filter { !it.isCompleted }

        if (incompleteChapters.isEmpty()) {
            return DailyStudyGuidance(
                intensity = intensity,
                targetDays = targetDays,
                headlineBn = "সব নির্ধারিত অধ্যায় সম্পন্ন হয়েছে!",
                summaryBn = "আজ বুকমার্ক করা অধ্যায় ও নোটগুলো রিভিশন দিন অথবা সিলেবাস সেকশন থেকে নতুন অধ্যায় যোগ করুন।",
                dailyPaceNoteBn = if (targetDays != null) {
                    "আপনার ${toBanglaDigits(targetDays)} দিনের লক্ষ্যমাত্রার সব অধ্যায় ইতিমধ্যে সম্পন্ন।"
                } else "",
                recommendedChapterCount = 0,
                recommendedTopicCount = 0,
                recommendations = emptyList(),
                isAllCompleted = true
            )
        }

        val totalRemainingChapters = incompleteChapters.size
        val totalRemainingTopics = incompleteChapters.sumOf { ch ->
            topicsByChapter[ch.id].orEmpty().count { !it.isCompleted }
        }

        val effectiveChapterQuota: Int
        val effectiveTopicQuota: Int
        val paceNote: String

        if (targetDays != null && targetDays > 0) {
            effectiveChapterQuota = ceil(totalRemainingChapters / targetDays.toDouble())
                .toInt()
                .coerceIn(1, totalRemainingChapters.coerceAtMost(8))
            effectiveTopicQuota = if (totalRemainingTopics > 0) {
                ceil(totalRemainingTopics / targetDays.toDouble())
                    .toInt()
                    .coerceIn(1, totalRemainingTopics.coerceAtMost(15))
            } else {
                0
            }
            paceNote = "${toBanglaDigits(targetDays)} দিনে বাকি ${toBanglaDigits(totalRemainingChapters)}টি অধ্যায়" +
                (if (totalRemainingTopics > 0) " (${toBanglaDigits(totalRemainingTopics)}টি টপিক)" else "") +
                " শেষ করতে প্রতিদিন অন্তত ${toBanglaDigits(effectiveChapterQuota)}টি অধ্যায় পড়া প্রয়োজন।"
        } else {
            effectiveChapterQuota = intensity.chapterQuota
            effectiveTopicQuota = intensity.topicQuota
            paceNote = ""
        }

        // Deterministic priority scoring:
        // 1) Partially completed topics inside a chapter (finish started chapter first)
        // 2) Chapter Priority level (BOARD_FOCUS > IMPORTANT > NORMAL)
        // 3) Bookmarked chapter (student marked as priority)
        // 4) Business Studies core subject & lower subject completion ratio
        // 5) Earlier chapter order
        val prioritized = incompleteChapters.sortedWith(
            compareByDescending<ChapterEntity> { ch ->
                val chTopics = topicsByChapter[ch.id].orEmpty()
                val hasPartialProgress = chTopics.any { it.isCompleted } && chTopics.any { !it.isCompleted }
                if (hasPartialProgress) 1 else 0
            }.thenByDescending { ch ->
                when (ch.priorityLevel) {
                    ChapterPriority.BOARD_FOCUS -> 2
                    ChapterPriority.IMPORTANT -> 1
                    else -> 0
                }
            }.thenByDescending { ch ->
                if (ch.isBookmarked) 1 else 0
            }.thenBy { ch ->
                subjectCompletionRatio[ch.subjectId] ?: 1f
            }.thenBy { ch ->
                val sub = subjectMap[ch.subjectId]
                if (sub?.category == "ব্যবসায় শিক্ষা") 0 else 1
            }.thenBy { ch ->
                ch.orderIndex
            }.thenBy { ch ->
                ch.chapterNumber
            }
        )

        // Pick diverse subjects where possible so student balances multiple HSC subjects daily
        val picked = mutableListOf<ChapterEntity>()
        val usedSubjectIds = mutableSetOf<Long>()

        for (ch in prioritized) {
            if (picked.size >= effectiveChapterQuota) break
            if (ch.subjectId !in usedSubjectIds) {
                picked.add(ch)
                usedSubjectIds.add(ch.subjectId)
            }
        }
        if (picked.size < effectiveChapterQuota) {
            for (ch in prioritized) {
                if (picked.size >= effectiveChapterQuota) break
                if (ch !in picked) {
                    picked.add(ch)
                }
            }
        }

        var remainingTopicBudget = effectiveTopicQuota
        val maxPerChapter = if (picked.size == 1) effectiveTopicQuota else maxOf(2, ceil(effectiveTopicQuota / picked.size.toDouble()).toInt())
        val recommendationItems = picked.map { ch ->
            val sub = subjectMap[ch.subjectId]
            val chTopics = topicsByChapter[ch.id].orEmpty()
            val pendingTopics = chTopics.filter { !it.isCompleted }
            val allocatedTopics = if (remainingTopicBudget > 0 && pendingTopics.isNotEmpty()) {
                pendingTopics.take(minOf(maxPerChapter, remainingTopicBudget)).also {
                    remainingTopicBudget -= it.size
                }
            } else {
                emptyList()
            }

            val reason = when {
                chTopics.any { it.isCompleted } && pendingTopics.isNotEmpty() ->
                    "আংশিক পড়া শুরু হয়েছে — আজই শেষ করার জন্য উপযুক্ত"
                ch.priorityLevel == ChapterPriority.BOARD_FOCUS ->
                    "বোর্ড ফোকাস অধ্যায় — পরীক্ষার জন্য সর্বোচ্চ গুরুত্ব দিন"
                ch.isBookmarked ->
                    "আপনি এটি বুকমার্ক করেছেন — অগ্রাধিকার তালিকায় রয়েছে"
                ch.priorityLevel == ChapterPriority.IMPORTANT ->
                    "গুরুত্বপূর্ণ চিহ্নিত অধ্যায় — নিয়মিত অনুশীলন করুন"
                targetDays != null ->
                    "${toBanglaDigits(targetDays)} দিনের লক্ষ্যমাত্রা পূরণে আজকের অংশ"
                (subjectCompletionRatio[ch.subjectId] ?: 0f) < 0.25f ->
                    "এই বিষয়ে অগ্রগতি কম থাকায় আজ পড়া জরুরি"
                else ->
                    "ধারাবাহিক সিলেবাস অগ্রগতির জন্য প্রস্তাবিত"
            }

            DailyRecommendationItem(
                subjectId = ch.subjectId,
                subjectNameBn = sub?.nameBn ?: "বিষয়",
                paperLabel = sub?.paperLabel ?: "",
                chapterId = ch.id,
                chapterNumber = ch.chapterNumber,
                chapterTitleBn = ch.titleBn,
                pendingTopicTitles = allocatedTopics.map { it.titleBn },
                reasonBn = reason,
                isBookmarked = ch.isBookmarked,
                priorityLevel = ch.priorityLevel
            )
        }

        val topicTargetCount = recommendationItems
            .sumOf { it.pendingTopicTitles.size }
            .coerceAtMost(effectiveTopicQuota)

        val headline = when {
            targetDays != null && topicTargetCount > 0 ->
                "লক্ষ্য ${toBanglaDigits(targetDays)} দিন: আজ ${toBanglaDigits(picked.size)}টি অধ্যায় (${toBanglaDigits(topicTargetCount)}টি টপিক)"
            targetDays != null ->
                "লক্ষ্য ${toBanglaDigits(targetDays)} দিন: আজ ${toBanglaDigits(picked.size)}টি অধ্যায় পড়ুন"
            topicTargetCount > 0 ->
                "আজ ${toBanglaDigits(picked.size)}টি অধ্যায় (${toBanglaDigits(topicTargetCount)}টি মূল টপিক) পড়ুন"
            else ->
                "আজ ${toBanglaDigits(picked.size)}টি অধ্যায় পড়ুন"
        }

        val summary = if (targetDays != null) {
            paceNote
        } else {
            "মোট ${toBanglaDigits(totalRemainingChapters)}টি অধ্যায় ও ${toBanglaDigits(totalRemainingTopics)}টি টপিক বাকি আছে। ${intensity.labelBn} অনুযায়ী নিচের অংশগুলো আজ সম্পন্ন করুন।"
        }

        return DailyStudyGuidance(
            intensity = intensity,
            targetDays = targetDays,
            headlineBn = headline,
            summaryBn = summary,
            dailyPaceNoteBn = paceNote,
            recommendedChapterCount = picked.size,
            recommendedTopicCount = topicTargetCount,
            recommendations = recommendationItems,
            isAllCompleted = false
        )
    }

    fun computeFocusProblems(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        limit: Int = 8
    ): List<FocusProblemItem> {
        if (subjects.isEmpty() || chapters.isEmpty()) return emptyList()

        val subjectMap = subjects.associateBy { it.id }
        val topicsByChapter = topics.groupBy { it.chapterId }
        val results = mutableListOf<FocusProblemItem>()
        val seenChapterIds = mutableSetOf<Long>()

        // 1) Partially completed chapters (started but stuck/unfinished)
        for (ch in chapters) {
            if (ch.isCompleted) continue
            val chTopics = topicsByChapter[ch.id].orEmpty()
            val doneCount = chTopics.count { it.isCompleted }
            val pendingCount = chTopics.size - doneCount
            if (doneCount > 0 && pendingCount > 0) {
                val sub = subjectMap[ch.subjectId] ?: continue
                results.add(
                    FocusProblemItem(
                        id = "partial_${ch.id}",
                        type = FocusProblemType.PARTIAL_CHAPTER,
                        subjectId = sub.id,
                        subjectNameBn = sub.nameBn,
                        paperLabel = sub.paperLabel,
                        chapterId = ch.id,
                        chapterNumber = ch.chapterNumber,
                        chapterTitleBn = ch.titleBn,
                        detailBn = "${toBanglaDigits(doneCount)}টি টপিক শেষ, আর ${toBanglaDigits(pendingCount)}টি বাকি"
                    )
                )
                seenChapterIds.add(ch.id)
            }
        }

        // 2) Bookmarked incomplete chapters (priority / difficult areas flagged by student)
        for (ch in chapters) {
            if (ch.isCompleted || !ch.isBookmarked || ch.id in seenChapterIds) continue
            val sub = subjectMap[ch.subjectId] ?: continue
            val noteHint = if (ch.noteText.isBlank()) "রিভিশন ও নোট যোগ করুন" else "বুকমার্ক করা — দ্রুত রিভিশন দিন"
            results.add(
                FocusProblemItem(
                    id = "bookmark_${ch.id}",
                    type = FocusProblemType.BOOKMARKED_PRIORITY,
                    subjectId = sub.id,
                    subjectNameBn = sub.nameBn,
                    paperLabel = sub.paperLabel,
                    chapterId = ch.id,
                    chapterNumber = ch.chapterNumber,
                    chapterTitleBn = ch.titleBn,
                    detailBn = noteHint
                )
            )
            seenChapterIds.add(ch.id)
        }

        // 3) Incomplete chapters that have 0 topics (need syllabus breakdown)
        for (ch in chapters) {
            if (ch.isCompleted || ch.id in seenChapterIds) continue
            val chTopics = topicsByChapter[ch.id].orEmpty()
            if (chTopics.isEmpty()) {
                val sub = subjectMap[ch.subjectId] ?: continue
                results.add(
                    FocusProblemItem(
                        id = "notopic_${ch.id}",
                        type = FocusProblemType.NO_TOPICS,
                        subjectId = sub.id,
                        subjectNameBn = sub.nameBn,
                        paperLabel = sub.paperLabel,
                        chapterId = ch.id,
                        chapterNumber = ch.chapterNumber,
                        chapterTitleBn = ch.titleBn,
                        detailBn = "এই অধ্যায়ে এখনো কোনো টপিক যোগ করা হয়নি"
                    )
                )
                seenChapterIds.add(ch.id)
            }
        }

        // 4) Unverified chapters still waiting textbook verification
        for (ch in chapters) {
            if (ch.verificationStatus == VerificationStatus.USER_VERIFIED || ch.id in seenChapterIds) continue
            val sub = subjectMap[ch.subjectId] ?: continue
            results.add(
                FocusProblemItem(
                    id = "unverified_${ch.id}",
                    type = FocusProblemType.UNVERIFIED_SYLLABUS,
                    subjectId = sub.id,
                    subjectNameBn = sub.nameBn,
                    paperLabel = sub.paperLabel,
                    chapterId = ch.id,
                    chapterNumber = ch.chapterNumber,
                    chapterTitleBn = ch.titleBn,
                    detailBn = "আপনার NCTB বইয়ের সাথে মিলিয়ে যাচাই বাকি"
                )
            )
            seenChapterIds.add(ch.id)
        }

        return results.take(limit)
    }

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }

    fun computeStudyStreak(
        activityDays: List<StudyActivityDayEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): StudyStreakSummary {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayMap = activityDays.associateBy { it.dateKey }
        val todayKey = formatter.format(Date(nowMs))

        val weekDays = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val key = formatter.format(cal.time)
            val count = dayMap[key]?.completedCount ?: 0
            StreakDayUi(
                dateKey = key,
                dayShortBn = dayOfWeekShortBn(cal.get(Calendar.DAY_OF_WEEK)),
                isActive = count > 0,
                isToday = key == todayKey,
                activityCount = count
            )
        }

        // Compute consecutive streak backwards from today (or yesterday if today hasn't logged yet)
        val checkCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        if ((dayMap[todayKey]?.completedCount ?: 0) == 0) {
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (true) {
            val key = formatter.format(checkCal.time)
            if ((dayMap[key]?.completedCount ?: 0) > 0) {
                streak++
                checkCal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        return StudyStreakSummary(
            currentStreakDays = streak,
            activeThisWeekCount = weekDays.count { it.isActive },
            weekDays = weekDays
        )
    }

    private fun dayOfWeekShortBn(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.SATURDAY -> "শনি"
        Calendar.SUNDAY -> "রবি"
        Calendar.MONDAY -> "সোম"
        Calendar.TUESDAY -> "মঙ্গল"
        Calendar.WEDNESDAY -> "বুধ"
        Calendar.THURSDAY -> "বৃহঃ"
        Calendar.FRIDAY -> "শুক্র"
        else -> ""
    }

    fun toBanglaDigits(number: Int): String {
        val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        return number.toString().map { ch ->
            if (ch in '0'..'9') banglaDigits[ch - '0'] else ch
        }.joinToString("")
    }
}
