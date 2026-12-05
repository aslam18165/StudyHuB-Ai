package com.example.data.local

import com.example.domain.ChapterPriority
import com.example.domain.QuestionType
import com.example.domain.VerificationStatus
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date
import java.util.Locale

object BackupExportManager {
    private const val BACKUP_FORMAT_TAG = "STUDYHUB_HSC_OFFLINE_BACKUP"
    private const val BACKUP_SCHEMA_VERSION = 3

    fun serializeToJson(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        flashcards: List<FlashcardEntity>,
        practiceQuestions: List<PracticeQuestionEntity>,
        activityDays: List<StudyActivityDayEntity>,
        exportedAt: Long = System.currentTimeMillis(),
    ): String {
        val chaptersBySubject = chapters.groupBy { it.subjectId }
        val topicsByChapter = topics.groupBy { it.chapterId }
        val cardsByChapter = flashcards.groupBy { it.chapterId }
        val questionsByChapter = practiceQuestions.groupBy { it.chapterId }

        val subjectsArray = JSONArray()
        subjects.forEach { subject ->
            val chaptersArray = JSONArray()
            chaptersBySubject[subject.id].orEmpty().forEach { ch ->
                val topicsArray = JSONArray()
                topicsByChapter[ch.id].orEmpty().forEach { top ->
                    topicsArray.put(
                        JSONObject()
                            .put("titleBn", top.titleBn)
                            .put("subtopicsText", top.subtopicsText)
                            .put("isCompleted", top.isCompleted)
                            .put("isBookmarked", top.isBookmarked)
                            .put("verificationStatus", top.verificationStatus.name)
                            .put("orderIndex", top.orderIndex)
                    )
                }

                val flashcardsArray = JSONArray()
                cardsByChapter[ch.id].orEmpty().forEach { fc ->
                    flashcardsArray.put(
                        JSONObject()
                            .put("frontText", fc.frontText)
                            .put("backText", fc.backText)
                            .put("masteryLevel", fc.masteryLevel)
                            .put("verificationStatus", fc.verificationStatus.name)
                            .put("updatedAt", fc.updatedAt)
                    )
                }

                val questionsArray = JSONArray()
                questionsByChapter[ch.id].orEmpty().forEach { pq ->
                    questionsArray.put(
                        JSONObject()
                            .put("questionType", pq.questionType.name)
                            .put("promptText", pq.promptText)
                            .put("optionA", pq.optionA)
                            .put("optionB", pq.optionB)
                            .put("optionC", pq.optionC)
                            .put("optionD", pq.optionD)
                            .put("correctAnswer", pq.correctAnswer)
                            .put("explanationText", pq.explanationText)
                            .put("verificationStatus", pq.verificationStatus.name)
                            .put("createdAt", pq.createdAt)
                            .put("isBookmarked", pq.isBookmarked)
                            .put("needsRevision", pq.needsRevision)
                    )
                }

                chaptersArray.put(
                    JSONObject()
                        .put("chapterNumber", ch.chapterNumber)
                        .put("titleBn", ch.titleBn)
                        .put("summaryBn", ch.summaryBn)
                        .put("isCompleted", ch.isCompleted)
                        .put("isBookmarked", ch.isBookmarked)
                        .put("noteText", ch.noteText)
                        .put("noteUpdatedAt", ch.noteUpdatedAt)
                        .put("verificationStatus", ch.verificationStatus.name)
                        .put("orderIndex", ch.orderIndex)
                        .put("priorityLevel", ch.priorityLevel.name)
                        .put("topics", topicsArray)
                        .put("flashcards", flashcardsArray)
                        .put("practiceQuestions", questionsArray)
                )
            }

            subjectsArray.put(
                JSONObject()
                    .put("nameBn", subject.nameBn)
                    .put("paperLabel", subject.paperLabel)
                    .put("category", subject.category)
                    .put("codeLabel", subject.codeLabel)
                    .put("displayOrder", subject.displayOrder)
                    .put("isStarterTemplate", subject.isStarterTemplate)
                    .put("chapters", chaptersArray)
            )
        }

        val activityArray = JSONArray()
        activityDays.forEach { day ->
            activityArray.put(
                JSONObject()
                    .put("dateKey", day.dateKey)
                    .put("completedCount", day.completedCount)
                    .put("updatedAt", day.updatedAt)
            )
        }

        return JSONObject()
            .put("app", BACKUP_FORMAT_TAG)
            .put("schemaVersion", BACKUP_SCHEMA_VERSION)
            .put("exportedAt", exportedAt)
            .put("subjects", subjectsArray)
            .put("activityDays", activityArray)
            .toString(2)
    }

    private fun asVerificationStatus(raw: String?, fallback: VerificationStatus): VerificationStatus =
        VerificationStatus.entries.firstOrNull { it.name == raw } ?: fallback

    private fun asChapterPriority(raw: String?): ChapterPriority =
        ChapterPriority.entries.firstOrNull { it.name == raw } ?: ChapterPriority.NORMAL

    private fun asQuestionType(raw: String?): QuestionType =
        if (raw == QuestionType.CQ.name) QuestionType.CQ else QuestionType.MCQ

    fun parseBackupJson(rawJson: String): BackupPayload {
        val root = try {
            JSONObject(rawJson.trim())
        } catch (_: Exception) {
            throw IllegalArgumentException(
                "ব্যাকআপ JSON ফাইলটি পড়া যায়নি। অনুগ্রহ করে বৈধ JSON ফাইল নির্বাচন করুন।"
            )
        }

        if (root.optString("app") != BACKUP_FORMAT_TAG) {
            throw IllegalArgumentException("এটি StudyHub-এর বৈধ ব্যাকআপ ফাইল নয়।")
        }

        val schemaVersion = root.optInt("schemaVersion", 1)
        val exportedAt = root.optLong("exportedAt", 0L)
        val rawSubjects = root.optJSONArray("subjects")
            ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে কোনো বিষয়ের তথ্য পাওয়া যায়নি।")

        val subjectNodes = mutableListOf<BackupSubjectNode>()

        for (i in 0 until rawSubjects.length()) {
            val subObj = rawSubjects.optJSONObject(i) ?: continue
            val nameBn = subObj.optString("nameBn").trim()
            if (nameBn.isEmpty()) continue

            val rawChapters = subObj.optJSONArray("chapters") ?: JSONArray()
            val chapterNodes = mutableListOf<BackupChapterNode>()

            for (c in 0 until rawChapters.length()) {
                val chObj = rawChapters.optJSONObject(c) ?: continue
                val titleBn = chObj.optString("titleBn").trim()
                if (titleBn.isEmpty()) continue

                val rawTopics = chObj.optJSONArray("topics") ?: JSONArray()
                val topicsList = mutableListOf<SyllabusTopicEntity>()
                for (t in 0 until rawTopics.length()) {
                    val tObj = rawTopics.optJSONObject(t) ?: continue
                    val tTitle = tObj.optString("titleBn").trim()
                    if (tTitle.isEmpty()) continue
                    topicsList.add(
                        SyllabusTopicEntity(
                            chapterId = 0,
                            titleBn = tTitle,
                            subtopicsText = tObj.optString("subtopicsText", ""),
                            isCompleted = tObj.optBoolean("isCompleted", false),
                            isBookmarked = tObj.optBoolean("isBookmarked", false),
                            verificationStatus = asVerificationStatus(
                                tObj.optString("verificationStatus"),
                                VerificationStatus.STARTER_UNVERIFIED,
                            ),
                            orderIndex = tObj.optInt("orderIndex", t + 1),
                        )
                    )
                }

                val rawCards = chObj.optJSONArray("flashcards") ?: JSONArray()
                val cardsList = mutableListOf<FlashcardEntity>()
                for (f in 0 until rawCards.length()) {
                    val fObj = rawCards.optJSONObject(f) ?: continue
                    val frontText = fObj.optString("frontText").trim()
                    val backText = fObj.optString("backText").trim()
                    if (frontText.isEmpty() || backText.isEmpty()) continue
                    cardsList.add(
                        FlashcardEntity(
                            chapterId = 0,
                            frontText = frontText,
                            backText = backText,
                            masteryLevel = fObj.optInt("masteryLevel", 0).coerceIn(0, 2),
                            verificationStatus = asVerificationStatus(
                                fObj.optString("verificationStatus"),
                                VerificationStatus.USER_VERIFIED,
                            ),
                            updatedAt = fObj.optLong("updatedAt", 0L),
                        )
                    )
                }

                val rawPqs = chObj.optJSONArray("practiceQuestions") ?: JSONArray()
                val pqList = mutableListOf<PracticeQuestionEntity>()
                for (p in 0 until rawPqs.length()) {
                    val pObj = rawPqs.optJSONObject(p) ?: continue
                    val promptText = pObj.optString("promptText").trim()
                    if (promptText.isEmpty()) continue
                    pqList.add(
                        PracticeQuestionEntity(
                            chapterId = 0,
                            questionType = asQuestionType(pObj.optString("questionType")),
                            promptText = promptText,
                            optionA = pObj.optString("optionA", ""),
                            optionB = pObj.optString("optionB", ""),
                            optionC = pObj.optString("optionC", ""),
                            optionD = pObj.optString("optionD", ""),
                            correctAnswer = pObj.optString("correctAnswer", ""),
                            explanationText = pObj.optString("explanationText", ""),
                            verificationStatus = asVerificationStatus(
                                pObj.optString("verificationStatus"),
                                VerificationStatus.USER_VERIFIED,
                            ),
                            createdAt = pObj.optLong("createdAt", 0L),
                            isBookmarked = pObj.optBoolean("isBookmarked", false),
                            needsRevision = pObj.optBoolean("needsRevision", false),
                        )
                    )
                }

                chapterNodes.add(
                    BackupChapterNode(
                        chapter = ChapterEntity(
                            subjectId = 0,
                            chapterNumber = maxOf(1, chObj.optInt("chapterNumber", c + 1)),
                            titleBn = titleBn,
                            summaryBn = chObj.optString("summaryBn", ""),
                            isCompleted = chObj.optBoolean("isCompleted", false),
                            isBookmarked = chObj.optBoolean("isBookmarked", false),
                            noteText = chObj.optString("noteText", ""),
                            noteUpdatedAt = chObj.optLong("noteUpdatedAt", 0L),
                            verificationStatus = asVerificationStatus(
                                chObj.optString("verificationStatus"),
                                VerificationStatus.STARTER_UNVERIFIED,
                            ),
                            orderIndex = chObj.optInt("orderIndex", c + 1),
                            priorityLevel = asChapterPriority(chObj.optString("priorityLevel")),
                        ),
                        topics = topicsList,
                        flashcards = cardsList,
                        practiceQuestions = pqList,
                    )
                )
            }

            subjectNodes.add(
                BackupSubjectNode(
                    subject = SubjectEntity(
                        nameBn = nameBn,
                        paperLabel = subObj.optString("paperLabel", "আবশ্যিক").ifBlank { "আবশ্যিক" },
                        category = subObj.optString("category", "ব্যবসায় শিক্ষা").ifBlank { "ব্যবসায় শিক্ষা" },
                        codeLabel = subObj.optString("codeLabel", "কাস্টম").ifBlank { "কাস্টম" },
                        displayOrder = subObj.optInt("displayOrder", i + 1),
                        isStarterTemplate = subObj.optBoolean("isStarterTemplate", false),
                    ),
                    chapters = chapterNodes,
                )
            )
        }

        if (subjectNodes.isEmpty()) {
            throw IllegalArgumentException("ব্যাকআপ ফাইলে পুনরুদ্ধারযোগ্য কোনো বিষয় নেই।")
        }

        val rawActivities = root.optJSONArray("activityDays") ?: JSONArray()
        val activityDays = mutableListOf<StudyActivityDayEntity>()
        for (a in 0 until rawActivities.length()) {
            val aObj = rawActivities.optJSONObject(a) ?: continue
            val dateKey = aObj.optString("dateKey").trim()
            if (dateKey.isEmpty()) continue
            activityDays.add(
                StudyActivityDayEntity(
                    dateKey = dateKey,
                    completedCount = maxOf(1, aObj.optInt("completedCount", 1)),
                    updatedAt = aObj.optLong("updatedAt", 0L),
                )
            )
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            subjects = subjectNodes,
            activityDays = activityDays,
        )
    }

    fun buildFormattedNotesText(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        flashcards: List<FlashcardEntity>,
    ): String {
        val subjectMap = subjects.associateBy { it.id }
        val flashcardsByChapter = flashcards.groupBy { it.chapterId }

        val dateStr = DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM,
            DateFormat.SHORT,
            Locale.forLanguageTag("bn-BD"),
        ).format(Date())

        val lines = mutableListOf(
            "# StudyHub — HSC অফলাইন নোট ও ফ্ল্যাশকার্ড সংগ্রহ",
            "তৈরির সময়: $dateStr",
            "============================================",
            "",
        )

        val relevantChapters = chapters.filter {
            it.noteText.isNotBlank() || flashcardsByChapter[it.id].orEmpty().isNotEmpty()
        }

        if (relevantChapters.isEmpty()) {
            lines.add("এখনো কোনো অধ্যায়ে নোট বা ফ্ল্যাশকার্ড সংরক্ষিত হয়নি।")
            return lines.joinToString("\n")
        }

        relevantChapters.forEach { ch ->
            val sub = subjectMap[ch.subjectId]
            val subHeader = if (sub != null) "${sub.nameBn} (${sub.paperLabel})" else "বিষয়"
            lines.add("## $subHeader — অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}")
            when (ch.priorityLevel) {
                ChapterPriority.BOARD_FOCUS -> lines.add("গুরুত্ব: [বোর্ড ফোকাস]")
                ChapterPriority.IMPORTANT -> lines.add("গুরুত্ব: [গুরুত্বপূর্ণ]")
                ChapterPriority.NORMAL -> Unit
            }

            if (ch.noteText.isNotBlank()) {
                lines.add("### নোট:")
                lines.add(ch.noteText.trim())
                lines.add("")
            }

            val cards = flashcardsByChapter[ch.id].orEmpty()
            if (cards.isNotEmpty()) {
                lines.add("### ফ্ল্যাশকার্ড (${GuidanceEngine.toBanglaDigits(cards.size)}টি):")
                cards.forEachIndexed { idx, fc ->
                    lines.add("${GuidanceEngine.toBanglaDigits(idx + 1)}. প্রশ্ন: ${fc.frontText}")
                    lines.add("   উত্তর: ${fc.backText}")
                }
                lines.add("")
            }
            lines.add("--------------------------------------------")
        }

        return lines.joinToString("\n")
    }
}
