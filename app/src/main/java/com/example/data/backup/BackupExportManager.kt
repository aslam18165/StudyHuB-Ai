package com.example.data.backup

import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterPriority
import com.example.data.local.FlashcardEntity
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.QuestionType
import com.example.data.local.StudyActivityDayEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.VerificationStatus
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupChapterNode(
    val chapter: ChapterEntity,
    val topics: List<SyllabusTopicEntity>,
    val flashcards: List<FlashcardEntity>,
    val practiceQuestions: List<PracticeQuestionEntity>
)

data class BackupSubjectNode(
    val subject: SubjectEntity,
    val chapters: List<BackupChapterNode>
)

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val subjects: List<BackupSubjectNode>,
    val activityDays: List<StudyActivityDayEntity>
)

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
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val chaptersBySubject = chapters.groupBy { it.subjectId }
        val topicsByChapter = topics.groupBy { it.chapterId }
        val flashcardsByChapter = flashcards.groupBy { it.chapterId }
        val questionsByChapter = practiceQuestions.groupBy { it.chapterId }

        val subjectsArray = JSONArray()
        subjects.forEach { subject ->
            val subChaptersArray = JSONArray()
            chaptersBySubject[subject.id].orEmpty().forEach { ch ->
                val topicsArray = JSONArray()
                topicsByChapter[ch.id].orEmpty().forEach { top ->
                    topicsArray.put(
                        JSONObject().apply {
                            put("titleBn", top.titleBn)
                            put("subtopicsText", top.subtopicsText)
                            put("isCompleted", top.isCompleted)
                            put("isBookmarked", top.isBookmarked)
                            put("verificationStatus", top.verificationStatus)
                            put("orderIndex", top.orderIndex)
                        }
                    )
                }

                val cardsArray = JSONArray()
                flashcardsByChapter[ch.id].orEmpty().forEach { fc ->
                    cardsArray.put(
                        JSONObject().apply {
                            put("frontText", fc.frontText)
                            put("backText", fc.backText)
                            put("masteryLevel", fc.masteryLevel)
                            put("verificationStatus", fc.verificationStatus)
                            put("updatedAt", fc.updatedAt)
                        }
                    )
                }

                val pqArray = JSONArray()
                questionsByChapter[ch.id].orEmpty().forEach { pq ->
                    pqArray.put(
                        JSONObject().apply {
                            put("questionType", pq.questionType)
                            put("promptText", pq.promptText)
                            put("optionA", pq.optionA)
                            put("optionB", pq.optionB)
                            put("optionC", pq.optionC)
                            put("optionD", pq.optionD)
                            put("correctAnswer", pq.correctAnswer)
                            put("explanationText", pq.explanationText)
                            put("verificationStatus", pq.verificationStatus)
                            put("createdAt", pq.createdAt)
                            put("isBookmarked", pq.isBookmarked)
                            put("needsRevision", pq.needsRevision)
                        }
                    )
                }

                subChaptersArray.put(
                    JSONObject().apply {
                        put("chapterNumber", ch.chapterNumber)
                        put("titleBn", ch.titleBn)
                        put("summaryBn", ch.summaryBn)
                        put("isCompleted", ch.isCompleted)
                        put("isBookmarked", ch.isBookmarked)
                        put("noteText", ch.noteText)
                        put("noteUpdatedAt", ch.noteUpdatedAt)
                        put("verificationStatus", ch.verificationStatus)
                        put("orderIndex", ch.orderIndex)
                        put("priorityLevel", ch.priorityLevel)
                        put("topics", topicsArray)
                        put("flashcards", cardsArray)
                        put("practiceQuestions", pqArray)
                    }
                )
            }

            subjectsArray.put(
                JSONObject().apply {
                    put("nameBn", subject.nameBn)
                    put("paperLabel", subject.paperLabel)
                    put("category", subject.category)
                    put("codeLabel", subject.codeLabel)
                    put("displayOrder", subject.displayOrder)
                    put("isStarterTemplate", subject.isStarterTemplate)
                    put("chapters", subChaptersArray)
                }
            )
        }

        val activityArray = JSONArray()
        activityDays.forEach { day ->
            activityArray.put(
                JSONObject().apply {
                    put("dateKey", day.dateKey)
                    put("completedCount", day.completedCount)
                    put("updatedAt", day.updatedAt)
                }
            )
        }

        val root = JSONObject().apply {
            put("app", BACKUP_FORMAT_TAG)
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", exportedAt)
            put("subjects", subjectsArray)
            put("activityDays", activityArray)
        }
        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(rawJson.trim())
        if (root.optString("app") != BACKUP_FORMAT_TAG) {
            throw IllegalArgumentException("এটি StudyHub-এর বৈধ ব্যাকআপ ফাইল নয়।")
        }
        val schemaVersion = root.optInt("schemaVersion", 1)
        val exportedAt = root.optLong("exportedAt", 0L)
        val subjectsArr = root.optJSONArray("subjects")
            ?: throw IllegalArgumentException("ব্যাকআপ ফাইলে কোনো বিষয়ের তথ্য পাওয়া যায়নি।")

        val subjectNodes = mutableListOf<BackupSubjectNode>()
        for (i in 0 until subjectsArr.length()) {
            val subObj = subjectsArr.optJSONObject(i) ?: continue
            val nameBn = subObj.optString("nameBn").trim()
            if (nameBn.isEmpty()) continue

            val subjectEntity = SubjectEntity(
                nameBn = nameBn,
                paperLabel = subObj.optString("paperLabel", "আবশ্যিক"),
                category = subObj.optString("category", "ব্যবসায় শিক্ষা"),
                codeLabel = subObj.optString("codeLabel", "কাস্টম"),
                displayOrder = subObj.optInt("displayOrder", i + 1),
                isStarterTemplate = subObj.optBoolean("isStarterTemplate", false)
            )

            val chArr = subObj.optJSONArray("chapters") ?: JSONArray()
            val chapterNodes = mutableListOf<BackupChapterNode>()
            for (c in 0 until chArr.length()) {
                val chObj = chArr.optJSONObject(c) ?: continue
                val chTitle = chObj.optString("titleBn").trim()
                if (chTitle.isEmpty()) continue

                val chEntity = ChapterEntity(
                    subjectId = 0L,
                    chapterNumber = chObj.optInt("chapterNumber", c + 1).coerceAtLeast(1),
                    titleBn = chTitle,
                    summaryBn = chObj.optString("summaryBn", ""),
                    isCompleted = chObj.optBoolean("isCompleted", false),
                    isBookmarked = chObj.optBoolean("isBookmarked", false),
                    noteText = chObj.optString("noteText", ""),
                    noteUpdatedAt = chObj.optLong("noteUpdatedAt", 0L),
                    verificationStatus = chObj.optString("verificationStatus", VerificationStatus.STARTER_UNVERIFIED),
                    orderIndex = chObj.optInt("orderIndex", c + 1),
                    priorityLevel = chObj.optString("priorityLevel", ChapterPriority.NORMAL)
                )

                val topicsArr = chObj.optJSONArray("topics") ?: JSONArray()
                val topicsList = mutableListOf<SyllabusTopicEntity>()
                for (t in 0 until topicsArr.length()) {
                    val tObj = topicsArr.optJSONObject(t) ?: continue
                    val tTitle = tObj.optString("titleBn").trim()
                    if (tTitle.isEmpty()) continue
                    topicsList.add(
                        SyllabusTopicEntity(
                            chapterId = 0L,
                            titleBn = tTitle,
                            subtopicsText = tObj.optString("subtopicsText", ""),
                            isCompleted = tObj.optBoolean("isCompleted", false),
                            isBookmarked = tObj.optBoolean("isBookmarked", false),
                            verificationStatus = tObj.optString("verificationStatus", VerificationStatus.STARTER_UNVERIFIED),
                            orderIndex = tObj.optInt("orderIndex", t + 1)
                        )
                    )
                }

                val cardsArr = chObj.optJSONArray("flashcards") ?: JSONArray()
                val cardsList = mutableListOf<FlashcardEntity>()
                for (f in 0 until cardsArr.length()) {
                    val fObj = cardsArr.optJSONObject(f) ?: continue
                    val front = fObj.optString("frontText").trim()
                    val back = fObj.optString("backText").trim()
                    if (front.isEmpty() || back.isEmpty()) continue
                    cardsList.add(
                        FlashcardEntity(
                            chapterId = 0L,
                            frontText = front,
                            backText = back,
                            masteryLevel = fObj.optInt("masteryLevel", 0),
                            verificationStatus = fObj.optString("verificationStatus", VerificationStatus.USER_VERIFIED),
                            updatedAt = fObj.optLong("updatedAt", 0L)
                        )
                    )
                }

                val pqArr = chObj.optJSONArray("practiceQuestions") ?: JSONArray()
                val pqList = mutableListOf<PracticeQuestionEntity>()
                for (p in 0 until pqArr.length()) {
                    val pObj = pqArr.optJSONObject(p) ?: continue
                    val prompt = pObj.optString("promptText").trim()
                    if (prompt.isEmpty()) continue
                    pqList.add(
                        PracticeQuestionEntity(
                            chapterId = 0L,
                            questionType = pObj.optString("questionType", QuestionType.MCQ),
                            promptText = prompt,
                            optionA = pObj.optString("optionA", ""),
                            optionB = pObj.optString("optionB", ""),
                            optionC = pObj.optString("optionC", ""),
                            optionD = pObj.optString("optionD", ""),
                            correctAnswer = pObj.optString("correctAnswer", ""),
                            explanationText = pObj.optString("explanationText", ""),
                            verificationStatus = pObj.optString("verificationStatus", VerificationStatus.USER_VERIFIED),
                            createdAt = pObj.optLong("createdAt", 0L),
                            isBookmarked = pObj.optBoolean("isBookmarked", false),
                            needsRevision = pObj.optBoolean("needsRevision", false)
                        )
                    )
                }

                chapterNodes.add(
                    BackupChapterNode(
                        chapter = chEntity,
                        topics = topicsList,
                        flashcards = cardsList,
                        practiceQuestions = pqList
                    )
                )
            }

            subjectNodes.add(BackupSubjectNode(subject = subjectEntity, chapters = chapterNodes))
        }

        if (subjectNodes.isEmpty()) {
            throw IllegalArgumentException("ব্যাকআপ ফাইলে পুনরুদ্ধারযোগ্য কোনো বিষয় নেই।")
        }

        val activityArr = root.optJSONArray("activityDays") ?: JSONArray()
        val activityList = mutableListOf<StudyActivityDayEntity>()
        for (a in 0 until activityArr.length()) {
            val aObj = activityArr.optJSONObject(a) ?: continue
            val dateKey = aObj.optString("dateKey").trim()
            if (dateKey.isNotEmpty()) {
                activityList.add(
                    StudyActivityDayEntity(
                        dateKey = dateKey,
                        completedCount = aObj.optInt("completedCount", 1).coerceAtLeast(1),
                        updatedAt = aObj.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        BackupPayload(
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            subjects = subjectNodes,
            activityDays = activityList
        )
    }

    fun buildFormattedNotesText(
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        flashcards: List<FlashcardEntity>
    ): String {
        val subjectMap = subjects.associateBy { it.id }
        val flashcardsByChapter = flashcards.groupBy { it.chapterId }
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

        return buildString {
            appendLine("# StudyHub — HSC অফলাইন নোট ও ফ্ল্যাশকার্ড সংগ্রহ")
            appendLine("তৈরির সময়: $dateStr")
            appendLine("============================================")
            appendLine()

            val relevantChapters = chapters.filter {
                it.noteText.isNotBlank() || flashcardsByChapter[it.id].orEmpty().isNotEmpty()
            }

            if (relevantChapters.isEmpty()) {
                appendLine("এখনো কোনো অধ্যায়ে নোট বা ফ্ল্যাশকার্ড সংরক্ষিত হয়নি।")
                return@buildString
            }

            relevantChapters.forEach { ch ->
                val sub = subjectMap[ch.subjectId]
                val subHeader = if (sub != null) "${sub.nameBn} (${sub.paperLabel})" else "বিষয়"
                appendLine("## $subHeader — অধ্যায় ${toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}")
                if (ch.priorityLevel == ChapterPriority.BOARD_FOCUS) {
                    appendLine("গুরুত্ব: [বোর্ড ফোকাস]")
                } else if (ch.priorityLevel == ChapterPriority.IMPORTANT) {
                    appendLine("গুরুত্ব: [গুরুত্বপূর্ণ]")
                }

                if (ch.noteText.isNotBlank()) {
                    appendLine("### নোট:")
                    appendLine(ch.noteText.trim())
                    appendLine()
                }

                val cards = flashcardsByChapter[ch.id].orEmpty()
                if (cards.isNotEmpty()) {
                    appendLine("### ফ্ল্যাশকার্ড (${toBanglaDigits(cards.size)}টি):")
                    cards.forEachIndexed { idx, fc ->
                        appendLine("${toBanglaDigits(idx + 1)}. প্রশ্ন: ${fc.frontText}")
                        appendLine("   উত্তর: ${fc.backText}")
                    }
                    appendLine()
                }
                appendLine("--------------------------------------------")
            }
        }
    }
}
