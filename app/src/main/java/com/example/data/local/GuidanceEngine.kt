package com.example.data.local

import com.example.domain.ChapterPriority
import com.example.domain.DailyIntensity
import com.example.domain.DailyRecommendationItem
import com.example.domain.DailyStudyGuidance
import com.example.domain.FocusProblemItem
import com.example.domain.FocusProblemType
import com.example.domain.StreakDayUi
import com.example.domain.StudyStreakSummary
import com.example.domain.VerificationStatus
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object GuidanceEngine {
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun toBanglaDigits(value: Int): String = toBanglaDigits(value.toString())

    fun toBanglaDigits(value: Long): String = toBanglaDigits(value.toString())

    fun toBanglaDigits(value: String): String {
        val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(value.length)
        for (ch in value) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeDigitsToAscii(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch - '০')).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val localDate = Instant.ofEpochMilli(nowMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        return localDate.format(DATE_FORMATTER)
    }

    private fun dayOfWeekShortBn(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SUNDAY -> "রবি"
        DayOfWeek.MONDAY -> "সোম"
        DayOfWeek.TUESDAY -> "মঙ্গল"
        DayOfWeek.WEDNESDAY -> "বুধ"
        DayOfWeek.THURSDAY -> "বৃহঃ"
        DayOfWeek.FRIDAY -> "শুক্র"
        DayOfWeek.SATURDAY -> "শনি"
    }

    fun computeDailyGuidance(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        intensity: DailyIntensity,
        targetDays: Int? = null,
    ): DailyStudyGuidance {
        if (subjects.isEmpty() || chapters.isEmpty()) {
            return DailyStudyGuidance(
                intensity = intensity,
                targetDays = targetDays,
                headlineBn = "আজ নতুন বিষয় বা অধ্যায় যোগ করুন",
                summaryBn = "আপনার সিলেবাস থেকে অধ্যায় যোগ করলে অফলাইনেই দৈনিক পড়ার পরিকল্পনা তৈরি হবে।",
                dailyPaceNoteBn = "",
                recommendedChapterCount = 0,
                recommendedTopicCount = 0,
                recommendations = emptyList(),
                isAllCompleted = false,
            )
        }

        val subjectMap = subjects.associateBy { it.id }
        val topicsByChapter = topics.groupBy { it.chapterId }
        val subjectCompletionRatio = subjects.associate { subject ->
            val subChapters = chapters.filter { it.subjectId == subject.id }
            val ratio = if (subChapters.isEmpty()) {
                1.0
            } else {
                subChapters.count { it.isCompleted }.toDouble() / subChapters.size
            }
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
                } else {
                    ""
                },
                recommendedChapterCount = 0,
                recommendedTopicCount = 0,
                recommendations = emptyList(),
                isAllCompleted = true,
            )
        }

        val totalRemainingChapters = incompleteChapters.size
        val totalRemainingTopics = incompleteChapters.sumOf { ch ->
            topicsByChapter[ch.id].orEmpty().count { !it.isCompleted }
        }

        val effectiveChapterQuota: Int
        val effectiveTopicQuota: Int
        var paceNote = ""

        if (targetDays != null && targetDays > 0) {
            val maxCh = min(totalRemainingChapters, 8)
            effectiveChapterQuota = max(
                1,
                min(maxCh, ceil(totalRemainingChapters.toDouble() / targetDays).toInt()),
            )
            effectiveTopicQuota = if (totalRemainingTopics > 0) {
                val maxTop = min(totalRemainingTopics, 15)
                max(1, min(maxTop, ceil(totalRemainingTopics.toDouble() / targetDays).toInt()))
            } else {
                0
            }
            val topicPart = if (totalRemainingTopics > 0) {
                " (${toBanglaDigits(totalRemainingTopics)}টি টপিক)"
            } else {
                ""
            }
            paceNote = "${toBanglaDigits(targetDays)} দিনে বাকি ${toBanglaDigits(totalRemainingChapters)}টি অধ্যায়$topicPart শেষ করতে প্রতিদিন অন্তত ${toBanglaDigits(effectiveChapterQuota)}টি অধ্যায় পড়া প্রয়োজন।"
        } else {
            effectiveChapterQuota = intensity.chapterQuota
            effectiveTopicQuota = intensity.topicQuota
        }

        fun priorityRank(priority: ChapterPriority): Int = when (priority) {
            ChapterPriority.BOARD_FOCUS -> 2
            ChapterPriority.IMPORTANT -> 1
            ChapterPriority.NORMAL -> 0
        }

        val prioritized = incompleteChapters.sortedWith { a, b ->
            val aTopics = topicsByChapter[a.id].orEmpty()
            val bTopics = topicsByChapter[b.id].orEmpty()
            val aPartial = if (aTopics.any { it.isCompleted } && aTopics.any { !it.isCompleted }) 1 else 0
            val bPartial = if (bTopics.any { it.isCompleted } && bTopics.any { !it.isCompleted }) 1 else 0
            if (bPartial != aPartial) return@sortedWith bPartial - aPartial

            val pDiff = priorityRank(b.priorityLevel) - priorityRank(a.priorityLevel)
            if (pDiff != 0) return@sortedWith pDiff

            val bmDiff = (if (b.isBookmarked) 1 else 0) - (if (a.isBookmarked) 1 else 0)
            if (bmDiff != 0) return@sortedWith bmDiff

            val ratioA = subjectCompletionRatio[a.subjectId] ?: 1.0
            val ratioB = subjectCompletionRatio[b.subjectId] ?: 1.0
            val ratioDiff = ratioA.compareTo(ratioB)
            if (ratioDiff != 0) return@sortedWith ratioDiff

            val catA = if (subjectMap[a.subjectId]?.category == "ব্যবসায় শিক্ষা") 0 else 1
            val catB = if (subjectMap[b.subjectId]?.category == "ব্যবসায় শিক্ষা") 0 else 1
            if (catA != catB) return@sortedWith catA - catB

            if (a.orderIndex != b.orderIndex) return@sortedWith a.orderIndex - b.orderIndex
            a.chapterNumber - b.chapterNumber
        }

        val picked = mutableListOf<ChapterEntity>()
        val usedSubjectIds = mutableSetOf<Long>()
        for (ch in prioritized) {
            if (picked.size >= effectiveChapterQuota) break
            if (usedSubjectIds.add(ch.subjectId)) {
                picked.add(ch)
            }
        }
        if (picked.size < effectiveChapterQuota) {
            for (ch in prioritized) {
                if (picked.size >= effectiveChapterQuota) break
                if (picked.none { it.id == ch.id }) {
                    picked.add(ch)
                }
            }
        }

        var remainingTopicBudget = effectiveTopicQuota
        val maxPerChapter = if (picked.size <= 1) {
            effectiveTopicQuota
        } else {
            max(2, ceil(effectiveTopicQuota.toDouble() / picked.size).toInt())
        }

        val recommendations = picked.map { ch ->
            val sub = subjectMap[ch.subjectId]
            val chTopics = topicsByChapter[ch.id].orEmpty()
            val pendingTopics = chTopics.filter { !it.isCompleted }
            val takeCount = if (remainingTopicBudget > 0 && pendingTopics.isNotEmpty()) {
                minOf(maxPerChapter, remainingTopicBudget, pendingTopics.size)
            } else {
                0
            }
            val allocatedTopics = pendingTopics.take(takeCount)
            remainingTopicBudget -= allocatedTopics.size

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
                (subjectCompletionRatio[ch.subjectId] ?: 0.0) < 0.25 ->
                    "এই বিষয়ে অগ্রগতি কম থাকায় আজ পড়া জরুরি"
                else -> "ধারাবাহিক সিলেবাস অগ্রগতির জন্য প্রস্তাবিত"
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
                priorityLevel = ch.priorityLevel,
            )
        }

        val topicTargetCount = min(
            effectiveTopicQuota,
            recommendations.sumOf { it.pendingTopicTitles.size },
        )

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
            recommendations = recommendations,
            isAllCompleted = false,
        )
    }

    fun computeFocusProblems(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        limit: Int = 8,
    ): List<FocusProblemItem> {
        if (subjects.isEmpty() || chapters.isEmpty()) return emptyList()

        val subjectMap = subjects.associateBy { it.id }
        val topicsByChapter = topics.groupBy { it.chapterId }
        val results = mutableListOf<FocusProblemItem>()
        val seenChapterIds = mutableSetOf<Long>()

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
                        detailBn = "${toBanglaDigits(doneCount)}টি টপিক শেষ, আর ${toBanglaDigits(pendingCount)}টি বাকি",
                    )
                )
                seenChapterIds.add(ch.id)
            }
        }

        for (ch in chapters) {
            if (ch.isCompleted || !ch.isBookmarked || seenChapterIds.contains(ch.id)) continue
            val sub = subjectMap[ch.subjectId] ?: continue
            val noteHint = if (ch.noteText.isBlank()) {
                "রিভিশন ও নোট যোগ করুন"
            } else {
                "বুকমার্ক করা — দ্রুত রিভিশন দিন"
            }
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
                    detailBn = noteHint,
                )
            )
            seenChapterIds.add(ch.id)
        }

        for (ch in chapters) {
            if (ch.isCompleted || seenChapterIds.contains(ch.id)) continue
            if (topicsByChapter[ch.id].isNullOrEmpty()) {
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
                        detailBn = "এই অধ্যায়ে এখনো কোনো টপিক যোগ করা হয়নি",
                    )
                )
                seenChapterIds.add(ch.id)
            }
        }

        for (ch in chapters) {
            if (ch.verificationStatus == VerificationStatus.USER_VERIFIED || seenChapterIds.contains(ch.id)) {
                continue
            }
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
                    detailBn = "আপনার NCTB বইয়ের সাথে মিলিয়ে যাচাই বাকি",
                )
            )
            seenChapterIds.add(ch.id)
        }

        return results.take(limit)
    }

    fun computeStudyStreak(
        activityDays: List<StudyActivityDayEntity>,
        nowMs: Long = System.currentTimeMillis(),
    ): StudyStreakSummary {
        val dayMap = activityDays.associateBy { it.dateKey }
        val today = Instant.ofEpochMilli(nowMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val todayKey = today.format(DATE_FORMATTER)

        val weekDays = (6L downTo 0L).map { daysAgo ->
            val date = today.minusDays(daysAgo)
            val key = date.format(DATE_FORMATTER)
            val count = dayMap[key]?.completedCount ?: 0
            StreakDayUi(
                dateKey = key,
                dayShortBn = dayOfWeekShortBn(date.dayOfWeek),
                isActive = count > 0,
                isToday = key == todayKey,
                activityCount = count,
            )
        }

        var checkDate: LocalDate = if ((dayMap[todayKey]?.completedCount ?: 0) == 0) {
            today.minusDays(1)
        } else {
            today
        }

        var streak = 0
        for (safety in 0 until 1000) {
            val key = checkDate.format(DATE_FORMATTER)
            if ((dayMap[key]?.completedCount ?: 0) > 0) {
                streak++
                checkDate = checkDate.minusDays(1)
            } else {
                break
            }
        }

        return StudyStreakSummary(
            currentStreakDays = streak,
            activeThisWeekCount = weekDays.count { it.isActive },
            weekDays = weekDays,
        )
    }
}
