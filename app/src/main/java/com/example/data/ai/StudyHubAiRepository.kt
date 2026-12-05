package com.example.data.ai

import android.util.Log
import com.example.data.local.AiResponseCacheStore
import com.example.domain.AiDailyTargetPlan
import com.example.domain.AiPlannedChapterItem
import com.example.domain.ChapterDraftItem
import com.example.domain.DailyPlannerChatMessage
import com.example.domain.FlashcardDraftItem
import com.example.domain.PracticeQuestionDraftItem
import com.example.domain.QuestionType
import com.example.domain.SyllabusDraftItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "StudyHubAiRepo"
private const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class StudyHubAiRepository(
    private val cacheStore: AiResponseCacheStore,
) {
    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_ID,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_ID,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
        )
    }

    private val primaryDailyInsightModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_ID,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are a helpful academic study assistant for HSC Business Studies students in Bangladesh. Respond concisely in natural Bengali."
                )
            },
        )
    }

    private val fallbackDailyInsightModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_ID,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are a helpful academic study assistant for HSC Business Studies students in Bangladesh. Respond concisely in natural Bengali."
                )
            },
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): Pair<T, String> {
        try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            return res to PRIMARY_MODEL_ID
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        val res = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        return res to FALLBACK_MODEL_ID
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
            }
        }
        return sb.toString().trim()
    }

    private fun structuredModelPair(
        schema: Schema,
        maxTokens: Int = 4096,
    ): Pair<GenerativeModel, GenerativeModel> {
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_ID,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_ID,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
        )
        return primary to fallback
    }

    private fun mapUserErrorMessage(e: Exception): String {
        if (e is TimeoutCancellationException || e is RequestTimeoutException) {
            return "AI অনুরোধের সময়সীমা শেষ হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
        }
        if (e is QuotaExceededException) {
            return "অনুরোধের সীমা অতিক্রম করেছে (429)। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
        }
        val msg = e.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                "Firebase App Check যাচাই সম্পন্ন হয়নি (403)। অনুগ্রহ করে পরে আবার চেষ্টা করুন।"
            "503" in lower || "overloaded" in lower || "high demand" in lower ->
                "এই মুহূর্তে Gemini সার্ভারে অতিরিক্ত চাপ (503) রয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            "429" in lower || "quota" in lower ->
                "অনুরোধের সীমা অতিক্রম করেছে (429)। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
            msg.isNotBlank() -> msg
            else -> "AI অনুরোধ প্রক্রিয়ায় ত্রুটি হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
        }
    }

    fun countCacheForUser(uidScope: String): Int = cacheStore.countEntriesForScope(uidScope)

    fun clearCacheForUser(uidScope: String) {
        cacheStore.clearForScope(uidScope)
    }

    fun clearAllCache() {
        cacheStore.clearAll()
    }

    suspend fun pingServerAi(): String {
        return try {
            val (text, modelUsed) = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                streamText(model, "Reply with OK")
            }
            if (text.isBlank()) {
                throw IllegalStateException("Gemini থেকে খালি উত্তর পাওয়া গেছে।")
            }
            "সংযোগ সফল! Google Gemini ($modelUsed) কার্যকর রয়েছে।"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI ping failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generateDailyAiInsight(
        uidScope: String,
        localProgressSummary: String,
        forceRefresh: Boolean = false,
    ): String {
        val cacheKey = "${uidScope}:daily:${cacheStore.stableHash(localProgressSummary)}"
        if (!forceRefresh) {
            cacheStore.getCachedString(cacheKey)?.let { return it }
        }

        val prompt = """
বাংলাদেশের একজন HSC ব্যবসায় শিক্ষা শিক্ষার্থীর আজকের পড়াশোনার অবস্থা নিচে দেওয়া হলো:
$localProgressSummary

এই তথ্যের ভিত্তিতে ৩-৪টি সংক্ষিপ্ত, বাস্তবসম্মত বাংলা পরামর্শ দিন—আজ কীভাবে অধ্যায়গুলো ভাগ করে পড়লে ভালো হবে। কোনো স্টাডি টাইমার বা পমোডোরো ঘড়ির পরামর্শ দেবেন না, শুধু বিষয়ভিত্তিক পড়া ও রিভিশনের কৌশল দিন।
""".trim()

        return try {
            val (text, _) = runWithFallback(primaryDailyInsightModel, fallbackDailyInsightModel) { model ->
                streamText(model, prompt)
            }
            if (text.isBlank()) {
                throw IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি।")
            }
            cacheStore.putCachedString(cacheKey, text)
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Daily insight failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generateChapterStudyDraft(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>,
        forceRefresh: Boolean = false,
    ): String {
        val cacheInput = "$subjectName|$paperLabel|$chapterTitle|${existingTopics.joinToString(",")}"
        val cacheKey = "${uidScope}:chapter:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedString(cacheKey)?.let { return it }
        }

        val topicContext = if (existingTopics.isNotEmpty()) {
            existingTopics.joinToString(", ")
        } else {
            "কোনো টপিক তালিকাভুক্ত নেই"
        }

        val prompt = """
আপনি বাংলাদেশের HSC (ব্যবসায় শিক্ষা / একাদশ-দ্বাদশ শ্রেণি) শিক্ষার্থীদের জন্য সহজ বাংলায় নোট তৈরিতে সাহায্য করছেন।
বিষয়: $subjectName ($paperLabel)
অধ্যায়: $chapterTitle
উল্লিখিত টপিক: $topicContext

অনুগ্রহ করে নিচের কাঠামো অনুযায়ী সংক্ষিপ্ত ও পরীক্ষার উপযোগী অধ্যয়ন নোট বাংলায় লিখুন:
১. মূল ধারণা (২-৩ বাক্যে)
২. গুরুত্বপূর্ণ পয়েন্ট ও সূত্র/নীতি (বুলেট আকারে ৪-৫টি)
৩. সৃজনশীল পরীক্ষার জন্য কৌশল বা মনে রাখার টিপস (২টি)

সতর্কতা: কোনো অনুমাননির্ভর অপ্রমাণিত বোর্ড নির্দেশনা বা ভুয়া তথ্য দেবেন না।
""".trim()

        return try {
            val (text, _) = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                streamText(model, prompt)
            }
            if (text.isBlank()) {
                throw IllegalStateException("AI নোট খসড়া তৈরি করা যায়নি।")
            }
            cacheStore.putCachedString(cacheKey, text)
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chapter draft failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generateSyllabusDraft(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        chapterHint: String,
        forceRefresh: Boolean = false,
    ): List<SyllabusDraftItem> {
        val cacheInput = "$subjectName|$paperLabel|$chapterHint"
        val cacheKey = "${uidScope}:syllabus:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parseSyllabusDraftArray(arr)
                if (list.isNotEmpty()) return list
            }
        }

        val schema = Schema.obj(
            properties = mapOf(
                "items" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "titleBn" to Schema.string(description = "Concise topic title in Bengali"),
                            "subtopicsText" to Schema.string(description = "Comma-separated key subtopics in Bengali"),
                        )
                    ),
                    description = "3 to 5 syllabus topics for review",
                )
            )
        )

        val prompt = """
Bangladesh HSC level subject: $subjectName ($paperLabel).
Chapter / Area requested: $chapterHint.
Provide 3 to 5 concise study topics and subtopics in natural Bengali for student review.
IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board syllabus status.
""".trim()

        val (primary, fallback) = structuredModelPair(schema)

        return try {
            val (rawJson, _) = runWithFallback(primary, fallback) { model ->
                streamText(model, prompt)
            }
            val arr = JSONObject(rawJson).getJSONArray("items")
            val items = parseSyllabusDraftArray(arr)
            if (items.isEmpty()) {
                throw IllegalStateException("কোনো খসড়া টপিক তৈরি হয়নি।")
            }
            cacheStore.putCachedJsonArray(cacheKey, arr)
            items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Syllabus draft failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generateChapterSuggestions(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        existingChapterTitles: List<String>,
        hint: String = "",
        forceRefresh: Boolean = false,
    ): List<ChapterDraftItem> {
        val cacheInput = "$subjectName|$paperLabel|${existingChapterTitles.joinToString("|")}|$hint"
        val cacheKey = "${uidScope}:chaptersug:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parseChapterSuggestionsArray(arr, existingChapterTitles)
                if (list.isNotEmpty()) return list
            }
        }

        val schema = Schema.obj(
            properties = mapOf(
                "items" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "chapterNumber" to Schema.integer(description = "Suggested chapter number"),
                            "titleBn" to Schema.string(description = "Chapter title in natural Bengali"),
                            "summaryBn" to Schema.string(description = "Concise 1-sentence chapter summary in Bengali"),
                        )
                    ),
                    description = "3 to 5 missing study chapters",
                )
            )
        )

        val existingText = if (existingChapterTitles.isNotEmpty()) {
            existingChapterTitles.joinToString("; ")
        } else {
            "None yet"
        }
        val extraHint = hint.ifBlank { "Suggest next logical chapters for HSC preparation" }

        val prompt = """
Bangladesh HSC level subject: $subjectName ($paperLabel).
Already added chapters (do NOT repeat these): $existingText.
Student focus/hint: $extraHint.
Suggest 3 to 5 missing study chapters in natural Bengali for student review.
IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board syllabus status.
""".trim()

        val (primary, fallback) = structuredModelPair(schema)

        return try {
            val (rawJson, _) = runWithFallback(primary, fallback) { model ->
                streamText(model, prompt)
            }
            val arr = JSONObject(rawJson).getJSONArray("items")
            val items = parseChapterSuggestionsArray(arr, existingChapterTitles)
            if (items.isEmpty()) {
                throw IllegalStateException("নতুন কোনো অনুপস্থিত অধ্যায় পাওয়া যায়নি।")
            }
            cacheStore.putCachedJsonArray(cacheKey, arr)
            items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chapter suggestions failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generateFlashcardDrafts(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>,
        forceRefresh: Boolean = false,
    ): List<FlashcardDraftItem> {
        val cacheInput = "$subjectName|$paperLabel|$chapterTitle|${existingTopics.joinToString(",")}"
        val cacheKey = "${uidScope}:flashcards:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parseFlashcardsArray(arr)
                if (list.isNotEmpty()) return list
            }
        }

        val schema = Schema.obj(
            properties = mapOf(
                "items" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "frontText" to Schema.string(description = "Question or prompt term in Bengali"),
                            "backText" to Schema.string(description = "Concise answer or definition in Bengali"),
                        )
                    ),
                    description = "4 concise active-recall flashcards",
                )
            )
        )

        val topicsContext = if (existingTopics.isNotEmpty()) {
            existingTopics.joinToString(", ")
        } else {
            "সাধারণ বিষয়বস্তু"
        }

        val prompt = """
Bangladesh HSC student studying: $subjectName ($paperLabel) - Chapter: $chapterTitle.
Topics: $topicsContext.
Create 4 concise Bengali active-recall study flashcards (definition, formula, key difference, or principle).
IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board exam questions.
""".trim()

        val (primary, fallback) = structuredModelPair(schema)

        return try {
            val (rawJson, _) = runWithFallback(primary, fallback) { model ->
                streamText(model, prompt)
            }
            val arr = JSONObject(rawJson).getJSONArray("items")
            val items = parseFlashcardsArray(arr)
            if (items.isEmpty()) {
                throw IllegalStateException("কোনো খসড়া ফ্ল্যাশকার্ড তৈরি হয়নি।")
            }
            cacheStore.putCachedJsonArray(cacheKey, arr)
            items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Flashcard generation failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generatePracticeQuestionDrafts(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        questionType: QuestionType,
        existingTopics: List<String>,
        forceRefresh: Boolean = false,
    ): List<PracticeQuestionDraftItem> {
        val cacheInput =
            "$subjectName|$paperLabel|$chapterTitle|${questionType.name}|${existingTopics.joinToString(",")}"
        val cacheKey = "${uidScope}:practice:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parsePracticeQuestionsArray(arr, questionType)
                if (list.isNotEmpty()) return list
            }
        }

        val schema = Schema.obj(
            properties = mapOf(
                "items" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "promptText" to Schema.string(description = "Question prompt or full CQ stem and sub-questions"),
                            "optionA" to Schema.string(description = "Option A text or empty string for CQ"),
                            "optionB" to Schema.string(description = "Option B text or empty string for CQ"),
                            "optionC" to Schema.string(description = "Option C text or empty string for CQ"),
                            "optionD" to Schema.string(description = "Option D text or empty string for CQ"),
                            "correctAnswer" to Schema.string(description = "Strictly A, B, C, or D for MCQ, or brief answer indicator for CQ"),
                            "explanationText" to Schema.string(description = "Explanation for MCQ or solution outline for CQ"),
                        )
                    ),
                    description = "List of practice questions",
                )
            )
        )

        val topicsContext = if (existingTopics.isNotEmpty()) {
            existingTopics.joinToString(", ")
        } else {
            chapterTitle
        }

        val prompt = if (questionType == QuestionType.CQ) {
            """
Bangladesh HSC practice Creative Question (সৃজনশীল প্রশ্ন - CQ) for $subjectName ($paperLabel), Chapter: $chapterTitle.
Topics: $topicsContext.
Create 2 HSC-style Bengali CQ items (উদ্দীপক ও ক, খ, গ, ঘ প্রশ্ন + সংক্ষিপ্ত মূল সমাধান নির্দেশিকা) for practice review.
Put the full উদ্দীপক + ক, খ, গ, ঘ in promptText, set optionA/optionB/optionC/optionD to empty strings, and put the solution outline in explanationText.
IMPORTANT: Do NOT invent fake official NCTB board year citations.
""".trim()
        } else {
            """
Bangladesh HSC practice MCQ for $subjectName ($paperLabel), Chapter: $chapterTitle.
Topics: $topicsContext.
Create 4 clear Bengali multiple-choice questions for practice review.
Note: correctAnswer MUST be strictly one of "A", "B", "C", or "D".
IMPORTANT: Do NOT invent fake official NCTB board year citations.
""".trim()
        }

        val (primary, fallback) = structuredModelPair(schema, maxTokens = 8192)

        return try {
            val (rawJson, _) = runWithFallback(primary, fallback) { model ->
                streamText(model, prompt)
            }
            val arr = JSONObject(rawJson).getJSONArray("items")
            val items = parsePracticeQuestionsArray(arr, questionType)
            if (items.isEmpty()) {
                throw IllegalStateException("কোনো খসড়া প্রশ্ন তৈরি হয়নি।")
            }
            cacheStore.putCachedJsonArray(cacheKey, arr)
            items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Practice question generation failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generateLiveQuizMcqs(
        uidScope: String,
        scopeTitle: String,
        topicsContext: List<String>,
        questionCount: Int,
        hint: String = "",
        forceRefresh: Boolean = false,
    ): List<PracticeQuestionDraftItem> {
        val clampedCount = if (questionCount >= 10) 10 else 5
        val cleanHint = hint.trim()
        val cacheInput = "$scopeTitle|$clampedCount|$cleanHint|${topicsContext.take(15).joinToString(",")}"
        val cacheKey = "${uidScope}:livequiz:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parsePracticeQuestionsArray(arr, QuestionType.MCQ)
                if (list.isNotEmpty()) return list
            }
        }

        val schema = Schema.obj(
            properties = mapOf(
                "items" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "promptText" to Schema.string(description = "Clear HSC-level Bengali MCQ question prompt"),
                            "optionA" to Schema.string(description = "Option A text in Bengali"),
                            "optionB" to Schema.string(description = "Option B text in Bengali"),
                            "optionC" to Schema.string(description = "Option C text in Bengali"),
                            "optionD" to Schema.string(description = "Option D text in Bengali"),
                            "correctAnswer" to Schema.string(description = "Strictly A, B, C, or D"),
                            "explanationText" to Schema.string(description = "Concise Bengali explanation of why the answer is right"),
                        )
                    ),
                    description = "Exactly $clampedCount distinct HSC Bengali MCQs",
                )
            )
        )

        val topicFocus = if (topicsContext.isNotEmpty()) {
            topicsContext.take(15).joinToString(", ")
        } else {
            scopeTitle
        }
        val focusHintLine = if (cleanHint.isNotBlank()) "Student focus request: $cleanHint." else ""

        val prompt = """
Bangladesh HSC Business Studies live quiz for: $scopeTitle.
Relevant topics/chapters: $topicFocus.
$focusHintLine
Generate exactly $clampedCount distinct, exam-oriented Bengali MCQ questions with 4 distinct options (A, B, C, D).
Note: correctAnswer MUST be strictly one of "A", "B", "C", or "D".
Provide clear, concise Bengali explanationText for every question.
IMPORTANT: Do NOT invent fake official NCTB board year citations.
""".trim()

        val (primary, fallback) = structuredModelPair(schema, maxTokens = 8192)

        return try {
            val (rawJson, _) = runWithFallback(primary, fallback) { model ->
                streamText(model, prompt)
            }
            val arr = JSONObject(rawJson).getJSONArray("items")
            val items = parsePracticeQuestionsArray(arr, QuestionType.MCQ).take(clampedCount)
            if (items.isEmpty()) {
                throw IllegalStateException("AI কুইজের জন্য প্রশ্ন তৈরি করা যায়নি।")
            }
            cacheStore.putCachedJsonArray(cacheKey, arr)
            items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live quiz MCQ generation failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    suspend fun generateQuizWeaknessAnalysis(
        uidScope: String,
        scopeLabel: String,
        totalCount: Int,
        correctCount: Int,
        missedSummary: String,
        forceRefresh: Boolean = false,
    ): String {
        val cacheInput = "$scopeLabel|$totalCount|$correctCount|$missedSummary"
        val cacheKey = "${uidScope}:quizanalysis:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedString(cacheKey)?.let { return it }
        }

        val wrongCount = maxOf(0, totalCount - correctCount)
        val prompt = """
বাংলাদেশের একজন HSC ব্যবসায় শিক্ষা শিক্ষার্থীর কুইজ ফলাফল নিচে দেওয়া হলো:
কুইজের পরিধি: $scopeLabel
মোট প্রশ্ন: $totalCount, সঠিক উত্তর: $correctCount, ভুল উত্তর: $wrongCount
ভুল হওয়া বা দুর্বল প্রশ্নসমূহ:
${missedSummary.ifBlank { "সব প্রশ্নের উত্তর সঠিক হয়েছে!" }}

অনুগ্রহ করে সংক্ষিপ্ত ও স্পষ্ট বাংলায় নিচের ৩টি অংশে কুইজ-পরবর্তী দুর্বলতা বিশ্লেষণ ও পরামর্শ দিন:
১. ফলাফল মূল্যায়ন (১-২ বাক্যে)
২. যেসব ধারণা বা টপিকে আরও গুরুত্ব দেওয়া দরকার (২-৩টি বুলেট পয়েন্ট)
৩. পরবর্তী রিভিশন পরামর্শ (২টি কার্যকর টিপস)

সতর্কতা: কোনো ভুয়া বোর্ড তথ্য দেবেন না।
""".trim()

        return try {
            val (text, _) = runWithFallback(primaryDailyInsightModel, fallbackDailyInsightModel) { model ->
                streamText(model, prompt)
            }
            if (text.isBlank()) {
                throw IllegalStateException("AI দুর্বলতা বিশ্লেষণ তৈরি করা যায়নি।")
            }
            cacheStore.putCachedString(cacheKey, text)
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz weakness analysis failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    data class DailyPlanGenerationResult(
        val assistantReplyBn: String,
        val plan: AiDailyTargetPlan,
    )

    data class PlannerChapterInput(
        val chapterId: Long,
        val subjectNameBn: String,
        val paperLabel: String,
        val chapterNumber: Int,
        val chapterTitleBn: String,
        val priorityLabel: String,
        val isBookmarked: Boolean,
        val pendingTopics: List<String>,
    )

    suspend fun generateDailyTargetPlan(
        uidScope: String,
        dateKey: String,
        dailyMinutes: Int,
        availableChapters: List<PlannerChapterInput>,
        chatHistory: List<DailyPlannerChatMessage>,
        userInstruction: String?,
        forceRefresh: Boolean = false,
    ): DailyPlanGenerationResult {
        if (availableChapters.isEmpty()) {
            throw IllegalStateException("সব অধ্যায় ইতিমধ্যে সম্পন্ন হয়েছে অথবা কোনো অসমাপ্ত অধ্যায় নেই।")
        }

        val clampedMinutes = dailyMinutes.coerceIn(30, 480)
        val validIds = availableChapters.map { it.chapterId }.toSet()
        val trimmedInstruction = userInstruction?.trim().orEmpty()

        val chaptersContext = availableChapters.take(45).joinToString("\n") { ch ->
            val topicsPart = if (ch.pendingTopics.isNotEmpty()) {
                ch.pendingTopics.take(5).joinToString(", ")
            } else {
                "মূল ধারণা ও অনুশীলন"
            }
            val tags = buildList {
                if (ch.isBookmarked) add("বুকমার্ক")
                if (ch.priorityLabel != "সাধারণ") add(ch.priorityLabel)
            }.joinToString(", ")
            val tagText = if (tags.isNotEmpty()) " [$tags]" else ""
            "- id=${ch.chapterId} | ${ch.subjectNameBn} (${ch.paperLabel}) | অধ্যায় ${ch.chapterNumber}: ${ch.chapterTitleBn}$tagText | বাকি টপিক: $topicsPart"
        }

        val recentChatText = chatHistory.takeLast(6).joinToString("\n") { msg ->
            if (msg.isUser) "শিক্ষার্থী: ${msg.text}" else "সহকারী: ${msg.text}"
        }

        val instructionBlock = if (trimmedInstruction.isNotBlank()) {
            "শিক্ষার্থীর বর্তমান অনুরোধ: \"$trimmedInstruction\""
        } else {
            "শিক্ষার্থী আজ মোট $clampedMinutes মিনিট পড়ার সময় নির্ধারণ করেছেন। এই সময়ের মধ্যে সবচেয়ে কার্যকর ও ভারসাম্যপূর্ণ দৈনিক রুটিন তৈরি করুন।"
        }

        val cacheKey = "${uidScope}:dailyplan:${cacheStore.stableHash("$dateKey|$clampedMinutes|$trimmedInstruction|${availableChapters.map { it.chapterId }}")}"
        if (!forceRefresh && trimmedInstruction.isBlank()) {
            cacheStore.getCachedJsonObject(cacheKey)?.let { cachedObj ->
                val parsed = parseDailyPlanJson(
                    obj = cachedObj,
                    dateKey = dateKey,
                    dailyMinutes = clampedMinutes,
                    validChapterIds = validIds,
                    isFromChat = false,
                )
                if (parsed != null) return parsed
            }
        }

        val itemSchema = Schema.obj(
            mapOf(
                "chapterId" to Schema.integer(),
                "allocatedMinutes" to Schema.integer(),
                "reasonBn" to Schema.string(),
                "topicTitles" to Schema.array(Schema.string()),
            )
        )
        val schema = Schema.obj(
            mapOf(
                "assistantReplyBn" to Schema.string(),
                "headlineBn" to Schema.string(),
                "summaryBn" to Schema.string(),
                "paceNoteBn" to Schema.string(),
                "selectedChapters" to Schema.array(itemSchema),
            )
        )

        val prompt = """
আপনি বাংলাদেশের HSC ব্যবসায় শিক্ষা শিক্ষার্থীদের স্মার্ট ডেইলি স্টাডি প্ল্যানার।
শিক্ষার্থীর আজকের নির্ধারিত পড়ার মোট সময়: $clampedMinutes মিনিট।

নিচে শিক্ষার্থীর সিলেবাসের অসমাপ্ত অধ্যায়গুলো (সঠিক chapterId সহ) দেওয়া হলো:
$chaptersContext

${if (recentChatText.isNotBlank()) "পূর্ববর্তী কথোপকথন:\n$recentChatText\n" else ""}
$instructionBlock

কঠোর নিয়মাবলি:
১. অবশ্যই কেবল উপরের তালিকায় থাকা প্রকৃত integer `chapterId` ব্যবহার করুন—কখনোই নতুন বা বানানো chapterId দেবেন না।
২. শিক্ষার্থী যদি নির্দিষ্ট বিষয় (যেমন: শুধু দুটি বই/বিষয়) বা নির্দিষ্ট অধ্যায় পড়তে চান বা বাদ দিতে চান, সেই নির্দেশ হুবহু অনুসরণ করুন।
৩. নির্বাচিত অধ্যায়গুলোর `allocatedMinutes`-এর যোগফল মোটামুটি $clampedMinutes মিনিটের কাছাকাছি রাখুন (সাধারণত ২ থেকে ৬টি অধ্যায় বা সময় অনুযায়ী ১-৬টি অধ্যায়)।
৪. `assistantReplyBn`-এ বাংলায় বন্ধুত্বপূর্ণভাবে (২-৩ বাক্যে) কী পরিবর্তন বা রুটিন তৈরি করা হলো তা জানান।
৫. `headlineBn` সংক্ষিপ্ত রাখুন (যেমন: "আজ ২ ঘণ্টার লক্ষ্য: ২টি বিষয় ও ৩টি অধ্যায়"), `summaryBn` ও `paceNoteBn` বাংলায় স্পষ্ট লিখুন।
৬. প্রতিটি নির্বাচিত অধ্যায়ের `topicTitles`-এ আজকের উপযোগী ২-৪টি টপিক রাখুন।
""".trim()

        val (primary, fallback) = structuredModelPair(schema, maxTokens = 4096)
        return try {
            val (rawJson, _) = runWithFallback(primary, fallback) { model ->
                streamText(model, prompt)
            }
            val root = JSONObject(rawJson)
            val parsed = parseDailyPlanJson(
                obj = root,
                dateKey = dateKey,
                dailyMinutes = clampedMinutes,
                validChapterIds = validIds,
                isFromChat = trimmedInstruction.isNotBlank(),
            ) ?: throw IllegalStateException("AI থেকে উপযুক্ত অধ্যায় নির্বাচন পাওয়া যায়নি। আবার চেষ্টা করুন।")

            cacheStore.putCachedJsonObject(cacheKey, root)
            parsed
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Daily target AI planning failed", e)
            throw IllegalStateException(mapUserErrorMessage(e), e)
        }
    }

    fun saveActiveDailyPlan(uidScope: String, plan: AiDailyTargetPlan) {
        val chaptersArr = JSONArray()
        plan.plannedChapters.forEach { item ->
            val topicsArr = JSONArray()
            item.topicTitles.forEach { topicsArr.put(it) }
            chaptersArr.put(
                JSONObject()
                    .put("chapterId", item.chapterId)
                    .put("allocatedMinutes", item.allocatedMinutes)
                    .put("reasonBn", item.reasonBn)
                    .put("topicTitles", topicsArr)
            )
        }
        val root = JSONObject()
            .put("dateKey", plan.dateKey)
            .put("dailyMinutes", plan.dailyMinutes)
            .put("headlineBn", plan.headlineBn)
            .put("summaryBn", plan.summaryBn)
            .put("paceNoteBn", plan.paceNoteBn)
            .put("isFromChat", plan.isFromChat)
            .put("selectedChapters", chaptersArr)
        cacheStore.putCachedJsonObject("${uidScope}:active_daily_plan", root)
    }

    fun loadActiveDailyPlan(uidScope: String, todayDateKey: String): AiDailyTargetPlan? {
        val root = cacheStore.getCachedJsonObject("${uidScope}:active_daily_plan") ?: return null
        if (root.optString("dateKey") != todayDateKey) return null
        val arr = root.optJSONArray("selectedChapters") ?: return null
        val items = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optLong("chapterId", -1L)
                if (id <= 0L) continue
                val topicsArr = obj.optJSONArray("topicTitles")
                val topics = buildList {
                    if (topicsArr != null) {
                        for (t in 0 until topicsArr.length()) {
                            val title = topicsArr.optString(t).trim()
                            if (title.isNotEmpty()) add(title)
                        }
                    }
                }
                add(
                    AiPlannedChapterItem(
                        chapterId = id,
                        allocatedMinutes = maxOf(15, obj.optInt("allocatedMinutes", 30)),
                        reasonBn = obj.optString("reasonBn").trim(),
                        topicTitles = topics,
                    )
                )
            }
        }
        if (items.isEmpty()) return null
        return AiDailyTargetPlan(
            dateKey = todayDateKey,
            dailyMinutes = root.optInt("dailyMinutes", 120).coerceIn(30, 480),
            headlineBn = root.optString("headlineBn").trim(),
            summaryBn = root.optString("summaryBn").trim(),
            paceNoteBn = root.optString("paceNoteBn").trim(),
            plannedChapters = items,
            isFromChat = root.optBoolean("isFromChat", false),
        )
    }

    fun clearActiveDailyPlan(uidScope: String) {
        cacheStore.removeKey("${uidScope}:active_daily_plan")
    }

    private fun parseDailyPlanJson(
        obj: JSONObject,
        dateKey: String,
        dailyMinutes: Int,
        validChapterIds: Set<Long>,
        isFromChat: Boolean,
    ): DailyPlanGenerationResult? {
        val arr = obj.optJSONArray("selectedChapters") ?: return null
        val seenIds = mutableSetOf<Long>()
        val planned = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val chId = item.optLong("chapterId", -1L)
                if (chId !in validChapterIds || !seenIds.add(chId)) continue
                val mins = item.optInt("allocatedMinutes", 30).coerceIn(15, 240)
                val reason = item.optString("reasonBn").trim().ifBlank { "আপনার দৈনিক লক্ষ্য অনুযায়ী নির্বাচিত" }
                val topicsArr = item.optJSONArray("topicTitles")
                val topics = buildList {
                    if (topicsArr != null) {
                        for (t in 0 until topicsArr.length()) {
                            val s = topicsArr.optString(t).trim()
                            if (s.isNotEmpty()) add(s)
                        }
                    }
                }
                add(
                    AiPlannedChapterItem(
                        chapterId = chId,
                        allocatedMinutes = mins,
                        reasonBn = reason,
                        topicTitles = topics,
                    )
                )
            }
        }
        if (planned.isEmpty()) return null

        val reply = obj.optString("assistantReplyBn").trim()
            .ifBlank { "আপনার সময় ও পছন্দ অনুযায়ী আজকের পড়া তালিকা আপডেট করা হয়েছে।" }
        val headline = obj.optString("headlineBn").trim()
            .ifBlank { "আজকের AI লক্ষ্য: ${planned.size}টি অধ্যায়" }
        val summary = obj.optString("summaryBn").trim()
            .ifBlank { "আপনার নির্ধারিত সময়ের জন্য অধ্যায়গুলো সাজানো হয়েছে।" }
        val paceNote = obj.optString("paceNoteBn").trim()

        return DailyPlanGenerationResult(
            assistantReplyBn = reply,
            plan = AiDailyTargetPlan(
                dateKey = dateKey,
                dailyMinutes = dailyMinutes,
                headlineBn = headline,
                summaryBn = summary,
                paceNoteBn = paceNote,
                plannedChapters = planned,
                isFromChat = isFromChat,
            ),
        )
    }

    private fun parseSyllabusDraftArray(arr: JSONArray): List<SyllabusDraftItem> {
        val out = mutableListOf<SyllabusDraftItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("titleBn").trim()
            if (title.isEmpty()) continue
            out.add(
                SyllabusDraftItem(
                    id = "draft_${System.currentTimeMillis()}_$i",
                    titleBn = title,
                    subtopicsText = obj.optString("subtopicsText").trim(),
                    isSelected = true,
                    isFromAi = true,
                )
            )
        }
        return out
    }

    private fun parseChapterSuggestionsArray(
        arr: JSONArray,
        existingChapterTitles: List<String>,
    ): List<ChapterDraftItem> {
        val normalizedExisting = existingChapterTitles.map { raw ->
            val dotIdx = raw.indexOf(". ")
            (if (dotIdx >= 0) raw.substring(dotIdx + 2) else raw).trim().lowercase()
        }.toSet()

        val out = mutableListOf<ChapterDraftItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("titleBn").trim()
            if (title.isEmpty() || normalizedExisting.contains(title.lowercase())) continue
            out.add(
                ChapterDraftItem(
                    id = "ch_draft_${System.currentTimeMillis()}_$i",
                    chapterNumber = maxOf(1, obj.optInt("chapterNumber", i + 1)),
                    titleBn = title,
                    summaryBn = obj.optString("summaryBn").trim(),
                    isSelected = true,
                )
            )
        }
        return out
    }

    private fun parseFlashcardsArray(arr: JSONArray): List<FlashcardDraftItem> {
        val out = mutableListOf<FlashcardDraftItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val front = obj.optString("frontText").trim()
            val back = obj.optString("backText").trim()
            if (front.isEmpty() || back.isEmpty()) continue
            out.add(
                FlashcardDraftItem(
                    id = "fc_draft_${System.currentTimeMillis()}_$i",
                    frontText = front,
                    backText = back,
                    isSelected = true,
                )
            )
        }
        return out
    }

    private fun parsePracticeQuestionsArray(
        arr: JSONArray,
        type: QuestionType,
    ): List<PracticeQuestionDraftItem> {
        val out = mutableListOf<PracticeQuestionDraftItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val promptText = obj.optString("promptText").trim()
            if (promptText.isEmpty()) continue

            val rawAns = obj.optString("correctAnswer").trim()
            val normalizedAns = if (type == QuestionType.MCQ) {
                val upper = rawAns.uppercase()
                when {
                    upper.startsWith("A") || rawAns.startsWith("ক") -> "A"
                    upper.startsWith("B") || rawAns.startsWith("খ") -> "B"
                    upper.startsWith("C") || rawAns.startsWith("গ") -> "C"
                    upper.startsWith("D") || rawAns.startsWith("ঘ") -> "D"
                    else -> "A"
                }
            } else {
                rawAns
            }

            out.add(
                PracticeQuestionDraftItem(
                    id = "pq_draft_${System.currentTimeMillis()}_$i",
                    questionType = type,
                    promptText = promptText,
                    optionA = obj.optString("optionA").trim(),
                    optionB = obj.optString("optionB").trim(),
                    optionC = obj.optString("optionC").trim(),
                    optionD = obj.optString("optionD").trim(),
                    correctAnswer = normalizedAns,
                    explanationText = obj.optString("explanationText").trim(),
                    isSelected = true,
                )
            )
        }
        return out
    }
}
