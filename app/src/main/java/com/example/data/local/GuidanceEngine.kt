package com.example.data.local

import com.example.domain.AiDailyTargetPlan
import com.example.domain.AiPlannedChapterItem
import com.example.domain.ChapterPriority
import com.example.domain.DailyIntensity
import com.example.domain.DailyRecommendationItem
import com.example.domain.DailyStudyGuidance
import com.example.domain.DailyTargetTopicItem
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
        excludedChapterIds: Set<Long> = emptySet(),
        excludedTopicIds: Set<Long> = emptySet(),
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

        val incompleteChapters = chapters.filter { ch ->
            if (ch.isCompleted || ch.id in excludedChapterIds) return@filter false
            val chTopics = topicsByChapter[ch.id].orEmpty()
            if (chTopics.isEmpty()) true
            else chTopics.any { !it.isCompleted && it.id !in excludedTopicIds }
        }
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
                isAllCompleted = chapters.all { it.isCompleted },
            )
        }

        val totalRemainingChapters = incompleteChapters.size
        val totalRemainingTopics = incompleteChapters.sumOf { ch ->
            topicsByChapter[ch.id].orEmpty().count { !it.isCompleted && it.id !in excludedTopicIds }
        }

        val effectiveChapterQuota: Int
        val effectiveTopicQuota: Int
        var paceNote = ""

        if (targetDays != null && targetDays > 0) {
            // HSC chapters are large: keep daily focus to 1-2 chapters with deeper topic slices.
            val maxCh = min(totalRemainingChapters, 2)
            effectiveChapterQuota = max(
                1,
                min(maxCh, ceil(totalRemainingChapters.toDouble() / targetDays).toInt()),
            )
            effectiveTopicQuota = if (totalRemainingTopics > 0) {
                val maxTop = min(totalRemainingTopics, 8)
                max(2, min(maxTop, ceil(totalRemainingTopics.toDouble() / targetDays).toInt()))
            } else {
                0
            }
            val topicPart = if (totalRemainingTopics > 0) {
                " (${toBanglaDigits(totalRemainingTopics)}টি টপিক)"
            } else {
                ""
            }
            paceNote = "${toBanglaDigits(targetDays)} দিনে বাকি ${toBanglaDigits(totalRemainingChapters)}টি অধ্যায়$topicPart শেষ করতে প্রতিদিন ১–২টি অধ্যায়ের মূল টপিকগুলো গভীরভাবে পড়ুন।"
        } else {
            effectiveChapterQuota = min(totalRemainingChapters, min(2, intensity.chapterQuota))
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
            val pendingTopics = chTopics.filter { !it.isCompleted && it.id !in excludedTopicIds }
            val takeCount = if (remainingTopicBudget > 0 && pendingTopics.isNotEmpty()) {
                minOf(maxPerChapter, remainingTopicBudget, pendingTopics.size)
            } else {
                0
            }
            val allocatedTopics = pendingTopics.take(takeCount)
            remainingTopicBudget -= allocatedTopics.size

            val reason = when {
                chTopics.any { it.isCompleted } && pendingTopics.isNotEmpty() ->
                    "আংশিক পড়া শুরু হয়েছে — আজকের নির্বাচিত টপিকগুলো শেষ করুন"
                ch.priorityLevel == ChapterPriority.BOARD_FOCUS ->
                    "বোর্ড ফোকাস অধ্যায় — গুরুত্বপূর্ণ অংশগুলো গভীরভাবে পড়ুন"
                ch.isBookmarked ->
                    "আপনি এটি বুকমার্ক করেছেন — অগ্রাধিকার তালিকায় রয়েছে"
                ch.priorityLevel == ChapterPriority.IMPORTANT ->
                    "গুরুত্বপূর্ণ চিহ্নিত অধ্যায় — নির্দিষ্ট টপিক অনুশীলন করুন"
                targetDays != null ->
                    "${toBanglaDigits(targetDays)} দিনের লক্ষ্যমাত্রা অনুযায়ী আজকের টপিক অংশ"
                (subjectCompletionRatio[ch.subjectId] ?: 0.0) < 0.25 ->
                    "এই বিষয়ে অগ্রগতি কম থাকায় আজ পড়া জরুরি"
                else -> "HSC সিলেবাস অনুযায়ী ধারাবাহিক গভীর প্রস্তুতি"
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
                targetTopics = allocatedTopics.map { topic ->
                    DailyTargetTopicItem(
                        topicId = topic.id,
                        titleBn = topic.titleBn,
                        isCompleted = topic.isCompleted,
                    )
                },
                isChapterCompleted = ch.isCompleted,
                isTodayTargetCompleted = ch.isCompleted ||
                    (allocatedTopics.isNotEmpty() && allocatedTopics.all { it.isCompleted }),
                totalTopicsInChapter = chTopics.size,
                completedTopicsInChapter = chTopics.count { it.isCompleted },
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
                "আজ ${toBanglaDigits(picked.size)}টি অধ্যায়ের ${toBanglaDigits(topicTargetCount)}টি মূল টপিক"
            else ->
                "আজ ${toBanglaDigits(picked.size)}টি অধ্যায় পড়ুন"
        }

        val summary = if (targetDays != null) {
            paceNote
        } else {
            "বড় HSC সিলেবাস অনুযায়ী আজ ${toBanglaDigits(picked.size)}টি অধ্যায়ের নির্বাচিত টপিকগুলোতে গভীর মনোযোগ দিন।"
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
            isTodayTargetCompleted = recommendations.isNotEmpty() && recommendations.all { it.isTodayTargetCompleted },
            completedTodayCount = recommendations.count { it.isTodayTargetCompleted },
        )
    }

    fun fallbackTopicKey(chapterId: Long, index: Int, title: String): String =
        "${chapterId}_${index}_${title.trim()}"

    fun buildOfflineLockedPlan(
        dateKey: String,
        dailyMinutes: Int,
        guidance: DailyStudyGuidance,
    ): AiDailyTargetPlan {
        val planned = guidance.recommendations.map { rec ->
            AiPlannedChapterItem(
                chapterId = rec.chapterId,
                allocatedMinutes = rec.allocatedMinutes ?: 45,
                reasonBn = rec.reasonBn,
                topicTitles = rec.targetTopics.map { it.titleBn }.ifEmpty { rec.pendingTopicTitles },
                targetTopicIds = rec.targetTopics.mapNotNull { it.topicId },
                isManuallyAdded = rec.isManuallyAdded,
            )
        }
        return AiDailyTargetPlan(
            dateKey = dateKey,
            dailyMinutes = dailyMinutes.coerceIn(30, 480),
            headlineBn = guidance.headlineBn,
            summaryBn = guidance.summaryBn,
            paceNoteBn = guidance.dailyPaceNoteBn,
            plannedChapters = planned,
            isFromChat = false,
            isAiPlanned = false,
        )
    }

    fun resolveLockedDailyGuidance(
        plan: AiDailyTargetPlan,
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        intensity: DailyIntensity,
        targetDays: Int? = null,
        preferredDailyMinutes: Int? = null,
    ): DailyStudyGuidance? {
        val subjectsById = subjects.associateBy { it.id }
        val chaptersById = chapters.associateBy { it.id }
        val topicsByChapterId = topics.groupBy { it.chapterId }

        val lockedRecommendations = plan.plannedChapters.mapNotNull { planned ->
            val ch = chaptersById[planned.chapterId] ?: return@mapNotNull null
            val sub = subjectsById[ch.subjectId] ?: return@mapNotNull null
            val allChapterTopics = topicsByChapterId[ch.id].orEmpty()
            val topicsById = allChapterTopics.associateBy { it.id }

            val resolvedTopics = if (planned.targetTopicIds.isNotEmpty()) {
                planned.targetTopicIds.mapNotNull { tid ->
                    val t = topicsById[tid] ?: return@mapNotNull null
                    DailyTargetTopicItem(
                        topicId = t.id,
                        titleBn = t.titleBn,
                        isCompleted = ch.isCompleted || t.isCompleted,
                    )
                }
            } else {
                planned.topicTitles.mapIndexed { idx, title ->
                    val matched = allChapterTopics.firstOrNull {
                        it.titleBn.equals(title.trim(), ignoreCase = true)
                    }
                    if (matched != null) {
                        DailyTargetTopicItem(
                            topicId = matched.id,
                            titleBn = matched.titleBn,
                            isCompleted = ch.isCompleted || matched.isCompleted,
                        )
                    } else {
                        val fbKey = fallbackTopicKey(ch.id, idx, title)
                        DailyTargetTopicItem(
                            topicId = null,
                            titleBn = title,
                            isCompleted = ch.isCompleted || fbKey in plan.completedFallbackTopicKeys,
                        )
                    }
                }
            }

            val isItemDone = ch.isCompleted ||
                (resolvedTopics.isNotEmpty() && resolvedTopics.all { it.isCompleted })

            DailyRecommendationItem(
                subjectId = sub.id,
                subjectNameBn = sub.nameBn,
                paperLabel = sub.paperLabel,
                chapterId = ch.id,
                chapterNumber = ch.chapterNumber,
                chapterTitleBn = ch.titleBn,
                pendingTopicTitles = resolvedTopics.filter { !it.isCompleted }.map { it.titleBn },
                reasonBn = planned.reasonBn,
                isBookmarked = ch.isBookmarked,
                priorityLevel = ch.priorityLevel,
                allocatedMinutes = if (plan.isAiPlanned) planned.allocatedMinutes else null,
                targetTopics = resolvedTopics,
                isChapterCompleted = ch.isCompleted,
                isTodayTargetCompleted = isItemDone,
                totalTopicsInChapter = allChapterTopics.size,
                completedTopicsInChapter = allChapterTopics.count { it.isCompleted },
                isManuallyAdded = planned.isManuallyAdded,
            )
        }

        if (lockedRecommendations.isEmpty()) return null

        val doneCount = lockedRecommendations.count { it.isTodayTargetCompleted }
        val todayDone = lockedRecommendations.all { it.isTodayTargetCompleted }
        val resolvedHeadline = if (todayDone) {
            "আজকের টার্গেট সম্পন্ন হয়েছে!"
        } else {
            plan.headlineBn
        }
        val resolvedSummary = if (todayDone) {
            "আপনার আজকের নির্ধারিত ${toBanglaDigits(lockedRecommendations.size)}টি অধ্যায়ের পড়া সম্পন্ন হয়েছে। পরের দিনের অধ্যায় স্বয়ংক্রিয়ভাবে যোগ করা হয়নি — চাইলে \"আজকে আমি আরো পড়তে চাই\" চাপুন।"
        } else {
            plan.summaryBn
        }

        return DailyStudyGuidance(
            intensity = intensity,
            targetDays = targetDays,
            headlineBn = resolvedHeadline,
            summaryBn = resolvedSummary,
            dailyPaceNoteBn = plan.paceNoteBn,
            recommendedChapterCount = lockedRecommendations.size,
            recommendedTopicCount = lockedRecommendations.sumOf { it.targetTopics.size },
            recommendations = lockedRecommendations,
            isAllCompleted = chapters.isNotEmpty() && chapters.all { it.isCompleted },
            isAiPlanned = plan.isAiPlanned,
            plannedMinutes = if (plan.isAiPlanned) plan.dailyMinutes else preferredDailyMinutes,
            isTodayTargetCompleted = todayDone,
            completedTodayCount = doneCount,
        )
    }

    fun mergeExtraItemsIntoLockedPlan(
        todayKey: String,
        basePlan: AiDailyTargetPlan?,
        extraMinutes: Int,
        newItems: List<AiPlannedChapterItem>,
        markAsAi: Boolean,
    ): AiDailyTargetPlan {
        val existingList = basePlan?.plannedChapters.orEmpty().toMutableList()
        newItems.forEach { incoming ->
            val existingIdx = existingList.indexOfFirst { it.chapterId == incoming.chapterId }
            if (existingIdx >= 0) {
                val prev = existingList[existingIdx]
                val mergedIds = (prev.targetTopicIds + incoming.targetTopicIds).distinct()
                val mergedTitles = (prev.topicTitles + incoming.topicTitles).distinct()
                existingList[existingIdx] = prev.copy(
                    allocatedMinutes = (prev.allocatedMinutes + incoming.allocatedMinutes).coerceIn(15, 240),
                    targetTopicIds = mergedIds,
                    topicTitles = mergedTitles,
                    reasonBn = if (incoming.isManuallyAdded) incoming.reasonBn else prev.reasonBn,
                    isManuallyAdded = prev.isManuallyAdded || incoming.isManuallyAdded,
                )
            } else {
                existingList.add(incoming)
            }
        }

        val totalMinutes = ((basePlan?.dailyMinutes ?: 120) + extraMinutes).coerceIn(30, 480)
        val totalTopicCount = existingList.sumOf { maxOf(it.targetTopicIds.size, it.topicTitles.size) }
        val updatedHeadline = if (totalTopicCount > 0) {
            "আজকের বর্ধিত লক্ষ্য: ${toBanglaDigits(existingList.size)}টি অধ্যায় (${toBanglaDigits(totalTopicCount)}টি টপিক)"
        } else {
            "আজকের বর্ধিত লক্ষ্য: ${toBanglaDigits(existingList.size)}টি অধ্যায়"
        }

        return AiDailyTargetPlan(
            dateKey = todayKey,
            dailyMinutes = totalMinutes,
            headlineBn = updatedHeadline,
            summaryBn = "অতিরিক্ত পড়া যোগ করা হয়েছে — আপনার আজকের তালিকায় এখন ${toBanglaDigits(existingList.size)}টি অধ্যায় রয়েছে।",
            paceNoteBn = basePlan?.paceNoteBn.orEmpty(),
            plannedChapters = existingList,
            isFromChat = basePlan?.isFromChat ?: false,
            isAiPlanned = markAsAi,
            completedFallbackTopicKeys = basePlan?.completedFallbackTopicKeys ?: emptySet(),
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
