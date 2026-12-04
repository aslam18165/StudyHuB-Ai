package com.example.data.repository

import com.example.data.local.ChapterEntity
import com.example.data.local.DailyIntensity
import com.example.data.local.DailyRecommendationItem
import com.example.data.local.DailyStudyGuidance
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity

/**
 * Deterministic, 100% offline rule-based daily study guidance engine.
 * Works purely from local SQLite subjects, chapters, topics, and bookmarks—no internet or timers required.
 */
object OfflineStudyGuidanceEngine {

    fun computeDailyGuidance(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        intensity: DailyIntensity
    ): DailyStudyGuidance {
        if (subjects.isEmpty() || chapters.isEmpty()) {
            return DailyStudyGuidance(
                intensity = intensity,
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
                headlineBn = "সব নির্ধারিত অধ্যায় সম্পন্ন হয়েছে!",
                summaryBn = "আজ বুকমার্ক করা অধ্যায় ও নোটগুলো রিভিশন দিন অথবা সিলেবাস সেকশন থেকে নতুন অধ্যায় যোগ করুন।",
                recommendedChapterCount = 0,
                recommendedTopicCount = 0,
                recommendations = emptyList(),
                isAllCompleted = true
            )
        }

        // Deterministic priority scoring:
        // 1) Partially completed topics inside a chapter (finish started chapter first)
        // 2) Bookmarked chapter (student marked as priority)
        // 3) Business Studies core subject & lower subject completion ratio
        // 4) Earlier chapter order
        val prioritized = incompleteChapters.sortedWith(
            compareByDescending<ChapterEntity> { ch ->
                val chTopics = topicsByChapter[ch.id].orEmpty()
                val hasPartialProgress = chTopics.any { it.isCompleted } && chTopics.any { !it.isCompleted }
                if (hasPartialProgress) 1 else 0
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
            if (picked.size >= intensity.chapterQuota) break
            if (ch.subjectId !in usedSubjectIds) {
                picked.add(ch)
                usedSubjectIds.add(ch.subjectId)
            }
        }
        if (picked.size < intensity.chapterQuota) {
            for (ch in prioritized) {
                if (picked.size >= intensity.chapterQuota) break
                if (ch !in picked) {
                    picked.add(ch)
                }
            }
        }

        val totalRemainingChapters = incompleteChapters.size
        val totalRemainingTopics = topics.count { !it.isCompleted }

        var remainingTopicBudget = intensity.topicQuota
        val recommendationItems = picked.map { ch ->
            val sub = subjectMap[ch.subjectId]
            val chTopics = topicsByChapter[ch.id].orEmpty()
            val pendingTopics = chTopics.filter { !it.isCompleted }
            val allocatedTopics = if (remainingTopicBudget > 0) {
                pendingTopics.take(minOf(2, remainingTopicBudget)).also {
                    remainingTopicBudget -= it.size.coerceAtLeast(1)
                }
            } else {
                pendingTopics.take(1)
            }

            val reason = when {
                chTopics.any { it.isCompleted } && pendingTopics.isNotEmpty() ->
                    "আংশিক পড়া শুরু হয়েছে — আজই শেষ করার জন্য উপযুক্ত"
                ch.isBookmarked ->
                    "আপনি এটি বুকমার্ক করেছেন — অগ্রাধিকার তালিকায় রয়েছে"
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
                isBookmarked = ch.isBookmarked
            )
        }

        val topicTargetCount = recommendationItems.sumOf {
            it.pendingTopicTitles.size.coerceAtLeast(1)
        }.coerceAtMost(intensity.topicQuota)

        val headline = "আজ ${toBanglaDigits(picked.size)}টি অধ্যায় (${toBanglaDigits(topicTargetCount)}টি মূল টপিক) পড়ুন"
        val summary = "মোট ${toBanglaDigits(totalRemainingChapters)}টি অধ্যায় ও ${toBanglaDigits(totalRemainingTopics)}টি টপিক বাকি আছে। ${intensity.labelBn} অনুযায়ী নিচের অংশগুলো আজ সম্পন্ন করলে প্রস্তুতি ভারসাম্যপূর্ণ থাকবে।"

        return DailyStudyGuidance(
            intensity = intensity,
            headlineBn = headline,
            summaryBn = summary,
            recommendedChapterCount = picked.size,
            recommendedTopicCount = topicTargetCount,
            recommendations = recommendationItems,
            isAllCompleted = false
        )
    }

    fun toBanglaDigits(number: Int): String {
        val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        return number.toString().map { ch ->
            if (ch in '0'..'9') banglaDigits[ch - '0'] else ch
        }.joinToString("")
    }
}
