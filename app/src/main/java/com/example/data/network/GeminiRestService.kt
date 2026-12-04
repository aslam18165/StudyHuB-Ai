package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.AiProvider
import com.example.data.local.ChapterDraftItem
import com.example.data.local.FlashcardDraftItem
import com.example.data.local.PracticeQuestionDraftItem
import com.example.data.local.QuestionType
import com.example.data.local.SyllabusDraftItem
import com.example.data.security.SecureApiKeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Optional online AI client supporting BOTH Google Gemini (with live model discovery)
 * and OpenAI API keys. All AI outputs remain unverified drafts until user approval.
 */
class GeminiRestService(private val context: Context) {

    @Volatile
    private var cachedGeminiModel: String? = null

    @Volatile
    private var cachedOpenAiModel: String? = null

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun resolveProvider(apiKey: String, preferredProvider: AiProvider): AiProvider {
        val clean = SecureApiKeyManager.sanitizeKey(apiKey)
        // Unambiguous key prefixes always route to the matching provider when AUTO is selected
        return when (preferredProvider) {
            AiProvider.OPENAI -> AiProvider.OPENAI
            AiProvider.GEMINI -> AiProvider.GEMINI
            AiProvider.AUTO -> SecureApiKeyManager.detectProviderFromKey(clean)
        }
    }

    suspend fun testApiKey(
        apiKey: String,
        preferredProvider: AiProvider = AiProvider.AUTO
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            return@withContext Result.failure(IllegalStateException("ইন্টারনেট সংযোগ নেই। অফলাইন মোড ব্যবহার করুন।"))
        }
        val cleanKey = SecureApiKeyManager.sanitizeKey(apiKey)
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("অনুগ্রহ করে একটি বৈধ API কী লিখুন।"))
        }

        // Clear stale cached models on explicit re-test
        cachedGeminiModel = null
        cachedOpenAiModel = null

        val provider = resolveProvider(cleanKey, preferredProvider)
        when (provider) {
            AiProvider.OPENAI -> testOpenAiKey(cleanKey)
            AiProvider.GEMINI, AiProvider.AUTO -> testGeminiKey(cleanKey)
        }
    }

    suspend fun generateChapterStudyDraft(
        apiKey: String,
        preferredProvider: AiProvider,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>
    ): Result<String> = withContext(Dispatchers.IO) {
        val topicContext = if (existingTopics.isEmpty()) {
            "কোনো টপিক তালিকাভুক্ত নেই"
        } else {
            existingTopics.joinToString(", ")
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
        """.trimIndent()

        callAiText(apiKey, preferredProvider, prompt, expectJson = false)
    }

    suspend fun generateSyllabusDraft(
        apiKey: String,
        preferredProvider: AiProvider,
        subjectName: String,
        paperLabel: String,
        chapterHint: String
    ): Result<List<SyllabusDraftItem>> = withContext(Dispatchers.IO) {
        val prompt = """
            Bangladesh HSC level subject: $subjectName ($paperLabel).
            Chapter / Area requested: $chapterHint.
            Provide 3 to 5 concise study topics and subtopics in natural Bengali for student review.
            IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board syllabus status.
            Respond ONLY with valid JSON array, no markdown fences, using this exact schema:
            [{"titleBn":"...","subtopicsText":"..."}]
        """.trimIndent()

        val textResult = callAiText(apiKey, preferredProvider, prompt, expectJson = true)
        textResult.mapCatching { rawText ->
            val jsonArray = extractJsonArray(rawText)
                ?: throw IllegalStateException("AI থেকে সঠিক সিলেবাস ফরম্যাট পাওয়া যায়নি। আবার চেষ্টা করুন।")
            val items = mutableListOf<SyllabusDraftItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val title = obj.optString("titleBn").trim()
                val subtopics = obj.optString("subtopicsText").trim()
                if (title.isNotEmpty()) {
                    items.add(
                        SyllabusDraftItem(
                            id = UUID.randomUUID().toString(),
                            titleBn = title,
                            subtopicsText = subtopics,
                            isSelected = true,
                            isFromAi = true
                        )
                    )
                }
            }
            if (items.isEmpty()) {
                throw IllegalStateException("কোনো খসড়া টপিক তৈরি হয়নি।")
            }
            items
        }
    }

    suspend fun generateChapterSuggestions(
        apiKey: String,
        preferredProvider: AiProvider,
        subjectName: String,
        paperLabel: String,
        existingChapterTitles: List<String>,
        hint: String
    ): Result<List<ChapterDraftItem>> = withContext(Dispatchers.IO) {
        val existingText = if (existingChapterTitles.isEmpty()) {
            "None yet"
        } else {
            existingChapterTitles.joinToString("; ")
        }
        val extraHint = if (hint.isBlank()) "Suggest next logical chapters for HSC preparation" else hint.trim()

        val normalizedExistingTitles = existingChapterTitles
            .map { raw -> raw.substringAfter(". ", raw).trim().lowercase() }
            .toSet()

        val prompt = """
            Bangladesh HSC level subject: $subjectName ($paperLabel).
            Already added chapters (do NOT repeat these): $existingText.
            Student focus/hint: $extraHint.
            Suggest 3 to 5 missing study chapters in natural Bengali for student review.
            IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board syllabus status.
            Respond ONLY with valid JSON array, no markdown fences, using this exact schema:
            [{"chapterNumber":1,"titleBn":"...","summaryBn":"..."}]
        """.trimIndent()

        val textResult = callAiText(apiKey, preferredProvider, prompt, expectJson = true)
        textResult.mapCatching { rawText ->
            val jsonArray = extractJsonArray(rawText)
                ?: throw IllegalStateException("AI থেকে সঠিক অধ্যায় তালিকা পাওয়া যায়নি। আবার চেষ্টা করুন।")
            val items = mutableListOf<ChapterDraftItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val title = obj.optString("titleBn").trim()
                val summary = obj.optString("summaryBn").trim()
                val num = obj.optInt("chapterNumber", i + 1).coerceAtLeast(1)
                if (title.isNotEmpty() && title.lowercase() !in normalizedExistingTitles) {
                    items.add(
                        ChapterDraftItem(
                            id = UUID.randomUUID().toString(),
                            chapterNumber = num,
                            titleBn = title,
                            summaryBn = summary,
                            isSelected = true
                        )
                    )
                }
            }
            if (items.isEmpty()) {
                throw IllegalStateException("নতুন কোনো অনুপস্থিত অধ্যায় পাওয়া যায়নি।")
            }
            items
        }
    }

    suspend fun generateDailyGuidanceInsight(
        apiKey: String,
        preferredProvider: AiProvider,
        localProgressSummary: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val prompt = """
            বাংলাদেশের একজন HSC ব্যবসায় শিক্ষা শিক্ষার্থীর আজকের পড়াশোনার অবস্থা নিচে দেওয়া হলো:
            $localProgressSummary

            এই তথ্যের ভিত্তিতে ৩-৪টি সংক্ষিপ্ত, বাস্তবসম্মত বাংলা পরামর্শ দিন—আজ কীভাবে অধ্যায়গুলো ভাগ করে পড়লে ভালো হবে। কোনো স্টাডি টাইমার বা পমোডোরো ঘড়ির পরামর্শ দেবেন না, শুধু বিষয়ভিত্তিক পড়া ও রিভিশনের কৌশল দিন।
        """.trimIndent()

        callAiText(apiKey, preferredProvider, prompt, expectJson = false)
    }

    suspend fun generateFlashcardDrafts(
        apiKey: String,
        preferredProvider: AiProvider,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>
    ): Result<List<FlashcardDraftItem>> = withContext(Dispatchers.IO) {
        val topicsContext = if (existingTopics.isEmpty()) "সাধারণ বিষয়বস্তু" else existingTopics.joinToString(", ")
        val prompt = """
            Bangladesh HSC student studying: $subjectName ($paperLabel) - Chapter: $chapterTitle.
            Topics: $topicsContext.
            Create 4 concise Bengali active-recall study flashcards (definition, formula, key difference, or principle).
            IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board exam questions.
            Respond ONLY with valid JSON array, no markdown fences, using this exact schema:
            [{"frontText":"...","backText":"..."}]
        """.trimIndent()

        val textResult = callAiText(apiKey, preferredProvider, prompt, expectJson = true)
        textResult.mapCatching { rawText ->
            val jsonArray = extractJsonArray(rawText)
                ?: throw IllegalStateException("AI থেকে সঠিক ফ্ল্যাশকার্ড ফরম্যাট পাওয়া যায়নি।")
            val items = mutableListOf<FlashcardDraftItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val front = obj.optString("frontText").trim()
                val back = obj.optString("backText").trim()
                if (front.isNotEmpty() && back.isNotEmpty()) {
                    items.add(
                        FlashcardDraftItem(
                            id = UUID.randomUUID().toString(),
                            frontText = front,
                            backText = back,
                            isSelected = true
                        )
                    )
                }
            }
            if (items.isEmpty()) {
                throw IllegalStateException("কোনো খসড়া ফ্ল্যাশকার্ড তৈরি হয়নি।")
            }
            items
        }
    }

    suspend fun generatePracticeQuestionDrafts(
        apiKey: String,
        preferredProvider: AiProvider,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        questionType: String,
        existingTopics: List<String>
    ): Result<List<PracticeQuestionDraftItem>> = withContext(Dispatchers.IO) {
        val topicsContext = if (existingTopics.isEmpty()) chapterTitle else existingTopics.joinToString(", ")
        val prompt = if (questionType == QuestionType.CQ) {
            """
            Bangladesh HSC practice Creative Question (সৃজনশীল প্রশ্ন - CQ) for $subjectName ($paperLabel), Chapter: $chapterTitle.
            Topics: $topicsContext.
            Create 2 HSC-style Bengali CQ items (উদ্দীপক ও ক, খ, গ, ঘ প্রশ্ন + সংক্ষিপ্ত মূল সমাধান নির্দেশিকা) for practice review.
            IMPORTANT: Do NOT invent fake official NCTB board year citations.
            Respond ONLY with valid JSON array, no markdown fences, using this exact schema:
            [{"promptText":"উদ্দীপক...","optionA":"ক) ...","optionB":"খ) ...","optionC":"গ) ...","optionD":"ঘ) ...","correctAnswer":"সংক্ষিপ্ত মূল পয়েন্ট","explanationText":"গ ও ঘ সমাধানের ধাপ"}]
            """.trimIndent()
        } else {
            """
            Bangladesh HSC practice MCQ for $subjectName ($paperLabel), Chapter: $chapterTitle.
            Topics: $topicsContext.
            Create 4 clear Bengali multiple-choice questions for practice review.
            IMPORTANT: Do NOT invent fake official NCTB board year citations.
            Respond ONLY with valid JSON array, no markdown fences, using this exact schema:
            [{"promptText":"প্রশ্ন...","optionA":"...","optionB":"...","optionC":"...","optionD":"...","correctAnswer":"A","explanationText":"ব্যাখ্যা..."}]
            Note: correctAnswer MUST be strictly one of "A", "B", "C", or "D".
            """.trimIndent()
        }

        val textResult = callAiText(apiKey, preferredProvider, prompt, expectJson = true)
        textResult.mapCatching { rawText ->
            val jsonArray = extractJsonArray(rawText)
                ?: throw IllegalStateException("AI থেকে সঠিক প্রশ্ন ফরম্যাট পাওয়া যায়নি।")
            val items = mutableListOf<PracticeQuestionDraftItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val promptText = obj.optString("promptText").trim()
                if (promptText.isEmpty()) continue
                val rawAns = obj.optString("correctAnswer").trim()
                val normalizedAns = if (questionType == QuestionType.MCQ) {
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
                items.add(
                    PracticeQuestionDraftItem(
                        id = UUID.randomUUID().toString(),
                        questionType = questionType,
                        promptText = promptText,
                        optionA = obj.optString("optionA").trim(),
                        optionB = obj.optString("optionB").trim(),
                        optionC = obj.optString("optionC").trim(),
                        optionD = obj.optString("optionD").trim(),
                        correctAnswer = normalizedAns,
                        explanationText = obj.optString("explanationText").trim(),
                        isSelected = true
                    )
                )
            }
            if (items.isEmpty()) {
                throw IllegalStateException("কোনো খসড়া প্রশ্ন তৈরি হয়নি।")
            }
            items
        }
    }

    private fun extractJsonArray(rawText: String): JSONArray? {
        val cleaned = rawText
            .replace("```json", "")
            .replace("```", "")
            .trim()
        val startIdx = cleaned.indexOf('[')
        val endIdx = cleaned.lastIndexOf(']')
        if (startIdx != -1 && endIdx > startIdx) {
            return runCatching { JSONArray(cleaned.substring(startIdx, endIdx + 1)) }.getOrNull()
        }
        val objStart = cleaned.indexOf('{')
        val objEnd = cleaned.lastIndexOf('}')
        if (objStart != -1 && objEnd > objStart) {
            val obj = runCatching { JSONObject(cleaned.substring(objStart, objEnd + 1)) }.getOrNull()
            if (obj != null) {
                for (key in listOf("items", "chapters", "topics", "data")) {
                    val arr = obj.optJSONArray(key)
                    if (arr != null) return arr
                }
            }
        }
        return null
    }

    private fun callAiText(
        apiKey: String,
        preferredProvider: AiProvider,
        prompt: String,
        expectJson: Boolean
    ): Result<String> {
        if (!isOnline()) {
            return Result.failure(IllegalStateException("ইন্টারনেট সংযোগ নেই। অফলাইন মোডে অ্যাপ ব্যবহার করুন।"))
        }
        val cleanKey = SecureApiKeyManager.sanitizeKey(apiKey)
        if (cleanKey.isEmpty()) {
            return Result.failure(IllegalStateException("API কী কনফিগার করা নেই।"))
        }

        val provider = resolveProvider(cleanKey, preferredProvider)
        return when (provider) {
            AiProvider.OPENAI -> callOpenAiWithFallback(cleanKey, prompt, maxTokens = null)
            AiProvider.GEMINI, AiProvider.AUTO -> callGeminiWithDiscovery(cleanKey, prompt, expectJson, maxTokens = null)
        }
    }

    private fun testOpenAiKey(cleanKey: String): Result<String> {
        val res = callOpenAiWithFallback(cleanKey, "Reply with OK", maxTokens = 16)
        return res.map {
            val modelLabel = cachedOpenAiModel ?: OPENAI_CANDIDATE_MODELS.first()
            "সংযোগ সফল! OpenAI ($modelLabel) কার্যকর রয়েছে।"
        }
    }

    private fun testGeminiKey(cleanKey: String): Result<String> {
        val res = callGeminiWithDiscovery(cleanKey, "Reply with OK", expectJson = false, maxTokens = 12)
        return res.map {
            val modelLabel = cachedGeminiModel ?: GEMINI_CANDIDATE_MODELS.first()
            "সংযোগ সফল! Google Gemini ($modelLabel) কার্যকর রয়েছে।"
        }
    }

    private fun callOpenAiWithFallback(
        cleanKey: String,
        prompt: String,
        maxTokens: Int?
    ): Result<String> {
        val candidates = buildList {
            cachedOpenAiModel?.let { add(it) }
            OPENAI_CANDIDATE_MODELS.forEach { if (it !in this) add(it) }
        }

        var lastResult: Result<String> = Result.failure(IllegalStateException("OpenAI অনুরোধ ব্যর্থ হয়েছে।"))
        for (model in candidates) {
            val result = callOpenAiModel(cleanKey, model, prompt, maxTokens)
            if (result.isSuccess) {
                cachedOpenAiModel = model
                return result
            }
            lastResult = result
            val msg = result.exceptionOrNull()?.message.orEmpty()
            val shouldTryNextModel = msg.contains("model", ignoreCase = true) &&
                (msg.contains("404") || msg.contains("not found", ignoreCase = true) || msg.contains("does not exist", ignoreCase = true))
            if (!shouldTryNextModel) {
                return result
            }
        }
        return lastResult
    }

    private fun callOpenAiModel(
        cleanKey: String,
        modelId: String,
        prompt: String,
        maxTokens: Int?
    ): Result<String> {
        return runCatching {
            val payload = JSONObject().apply {
                put("model", modelId)
                put(
                    "messages",
                    JSONArray()
                        .put(
                            JSONObject()
                                .put("role", "system")
                                .put("content", "You are a helpful academic study assistant for HSC Business Studies students in Bangladesh. Respond concisely in natural Bengali when asked.")
                        )
                        .put(
                            JSONObject()
                                .put("role", "user")
                                .put("content", prompt)
                        )
                )
                if (maxTokens != null) {
                    put("max_completion_tokens", maxTokens)
                }
            }

            val body = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
            val request = Request.Builder()
                .url(OPENAI_CHAT_URL)
                .addHeader("Authorization", "Bearer $cleanKey")
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(extractApiError("OpenAI", rawBody, response.code))
                }
                val json = JSONObject(rawBody)
                val choices = json.optJSONArray("choices")
                    ?: throw IllegalStateException("OpenAI থেকে কোনো উত্তর পাওয়া যায়নি।")
                if (choices.length() == 0) {
                    throw IllegalStateException("OpenAI উত্তর খালি রয়েছে।")
                }
                val text = choices.getJSONObject(0)
                    .optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                    .orEmpty()
                if (text.isEmpty()) {
                    throw IllegalStateException("OpenAI থেকে খালি টেক্সট এসেছে।")
                }
                text
            }
        }.recoverCatching { throw mapToReadableError(it) }
    }

    private fun callGeminiWithDiscovery(
        cleanKey: String,
        prompt: String,
        expectJson: Boolean,
        maxTokens: Int?
    ): Result<String> {
        val candidates = buildList {
            cachedGeminiModel?.let { add(it) }
            GEMINI_CANDIDATE_MODELS.forEach { if (it !in this) add(it) }
        }.toMutableList()

        var lastResult: Result<String> = Result.failure(IllegalStateException("Gemini API সংযোগ ব্যর্থ হয়েছে।"))
        var triedDiscovery = false

        var index = 0
        while (index < candidates.size) {
            val modelId = candidates[index++]
            val result = callGeminiModel(cleanKey, modelId, prompt, expectJson, maxTokens)
            if (result.isSuccess) {
                cachedGeminiModel = modelId
                return result
            }
            lastResult = result
            val msg = result.exceptionOrNull()?.message.orEmpty()
            val isModelMissing = msg.contains("404") ||
                msg.contains("not found", ignoreCase = true) ||
                msg.contains("no longer available", ignoreCase = true) ||
                msg.contains("not supported for generateContent", ignoreCase = true)

            if (!isModelMissing) {
                // Retry once without responseMimeType if a preview model rejected JSON mime type (400)
                if (expectJson && msg.contains("400") && msg.contains("responseMimeType", ignoreCase = true)) {
                    val plainRetry = callGeminiModel(cleanKey, modelId, prompt, expectJson = false, maxTokens = maxTokens)
                    if (plainRetry.isSuccess) {
                        cachedGeminiModel = modelId
                        return plainRetry
                    }
                    return plainRetry
                }
                return result
            }

            // On first 404, query Google's live /v1beta/models list for this key and append active models
            if (!triedDiscovery) {
                triedDiscovery = true
                val discovered = discoverActiveGeminiModels(cleanKey)
                discovered.forEach { m ->
                    if (m !in candidates) candidates.add(index, m)
                }
            }
        }
        return lastResult
    }

    private fun discoverActiveGeminiModels(cleanKey: String): List<String> {
        val encodedKey = URLEncoder.encode(cleanKey, StandardCharsets.UTF_8.name())
        val url = "https://generativelanguage.googleapis.com/v1beta/models?key=$encodedKey"
        val request = Request.Builder().url(url).get().build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val rawBody = response.body?.string().orEmpty()
                val modelsArr = JSONObject(rawBody).optJSONArray("models") ?: return emptyList()
                val eligible = mutableListOf<String>()
                for (i in 0 until modelsArr.length()) {
                    val obj = modelsArr.optJSONObject(i) ?: continue
                    val fullName = obj.optString("name").removePrefix("models/").trim()
                    if (!fullName.startsWith("gemini", ignoreCase = true)) continue
                    // Skip image/embedding/tts/robotics specialized models
                    if (fullName.contains("embedding", ignoreCase = true) ||
                        fullName.contains("tts", ignoreCase = true) ||
                        fullName.contains("image", ignoreCase = true) ||
                        fullName.contains("robotics", ignoreCase = true)
                    ) continue

                    val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                    var supportsGenerateContent = false
                    for (m in 0 until methods.length()) {
                        if (methods.optString(m) == "generateContent") {
                            supportsGenerateContent = true
                            break
                        }
                    }
                    if (supportsGenerateContent) {
                        eligible.add(fullName)
                    }
                }
                // Prefer newest Flash models first, then other Gemini models
                eligible.sortedWith(
                    compareByDescending<String> { it.contains("flash", ignoreCase = true) }
                        .thenByDescending { it }
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun callGeminiModel(
        cleanKey: String,
        modelId: String,
        prompt: String,
        expectJson: Boolean,
        maxTokens: Int?
    ): Result<String> {
        val normalizedId = modelId.removePrefix("models/")
        val encodedKey = URLEncoder.encode(cleanKey, StandardCharsets.UTF_8.name())
        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/$normalizedId:generateContent?key=$encodedKey"

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.3)
                    if (expectJson) {
                        put("responseMimeType", "application/json")
                    }
                    if (maxTokens != null) {
                        put("maxOutputTokens", maxTokens)
                    }
                }
            )
        }

        val body = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder().url(url).post(body).build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(extractApiError("Gemini", rawBody, response.code))
                }
                val json = JSONObject(rawBody)
                val candidates = json.optJSONArray("candidates")
                    ?: throw IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি।")
                if (candidates.length() == 0) {
                    throw IllegalStateException("AI উত্তর খালি রয়েছে।")
                }
                val firstCandidate = candidates.getJSONObject(0)
                val finishReason = firstCandidate.optString("finishReason")
                val parts = firstCandidate
                    .optJSONObject("content")
                    ?.optJSONArray("parts")
                if (parts == null || parts.length() == 0) {
                    val reasonMsg = when (finishReason) {
                        "SAFETY", "RECITATION" -> "নিরাপত্তা নীতির কারণে উত্তর দেখানো যায়নি। অন্যভাবে লিখুন।"
                        else -> "AI উত্তর পাঠযোগ্য নয়।"
                    }
                    throw IllegalStateException(reasonMsg)
                }
                val text = buildString {
                    for (i in 0 until parts.length()) {
                        append(parts.optJSONObject(i)?.optString("text").orEmpty())
                    }
                }.trim()
                if (text.isEmpty()) {
                    throw IllegalStateException("AI থেকে খালি টেক্সট এসেছে।")
                }
                text
            }
        }.recoverCatching { throw mapToReadableError(it) }
    }

    private fun mapToReadableError(throwable: Throwable): Throwable {
        if (throwable is IllegalStateException || throwable is IllegalArgumentException) {
            return throwable
        }
        val msg = when (throwable) {
            is SocketTimeoutException -> "সংযোগের সময়সীমা শেষ হয়েছে। ইন্টারনেট গতি পরীক্ষা করে আবার চেষ্টা করুন।"
            is UnknownHostException -> "সার্ভারের সাথে সংযোগ করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।"
            is IOException -> "নেটওয়ার্ক ত্রুটি হয়েছে। অফলাইন মোডে পড়া চালিয়ে যেতে পারেন।"
            else -> "AI অনুরোধ প্রক্রিয়ায় ত্রুটি হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
        }
        return IllegalStateException(msg, throwable)
    }

    private fun extractApiError(providerLabel: String, bodyStr: String, statusCode: Int): String {
        val errorObj = runCatching { JSONObject(bodyStr).optJSONObject("error") }.getOrNull()
        val parsedMsg = errorObj?.optString("message")?.trim().orEmpty()
        val errorCode = errorObj?.optString("code")?.trim().orEmpty()
        val errorType = errorObj?.optString("type")?.trim().orEmpty()

        val isQuotaExhausted = errorCode.equals("insufficient_quota", ignoreCase = true) ||
            errorType.equals("insufficient_quota", ignoreCase = true) ||
            parsedMsg.contains("insufficient_quota", ignoreCase = true) ||
            parsedMsg.contains("exceeded your current quota", ignoreCase = true) ||
            parsedMsg.contains("check your plan and billing", ignoreCase = true)

        return when {
            isQuotaExhausted ->
                "$providerLabel অ্যাকাউন্টের ফ্রি ক্রেডিট বা বিলিং ব্যালেন্স শেষ ($statusCode)। $providerLabel বিলিংয়ে ক্রেডিট যোগ করুন অথবা ফ্রি Google Gemini API কী ব্যবহার করুন।"
            statusCode == 401 ->
                "$providerLabel API কী সঠিক নয় বা মেয়াদোত্তীর্ণ হয়েছে (কোড 401)।"
            statusCode == 403 ->
                "$providerLabel API কী-এর এই মডেলের অনুমতি নেই (কোড 403)।" +
                    if (parsedMsg.isNotEmpty()) " ($parsedMsg)" else ""
            statusCode == 400 ->
                "$providerLabel API কী বা অনুরোধ সঠিক নয় (কোড 400)।" +
                    if (parsedMsg.isNotEmpty()) " ($parsedMsg)" else ""
            statusCode == 429 ->
                "$providerLabel অনুরোধের সীমা অতিক্রম করেছে (কোড 429)।" +
                    if (parsedMsg.isNotEmpty()) " ($parsedMsg)" else ""
            else -> if (parsedMsg.isNotEmpty()) {
                "$providerLabel সার্ভার ত্রুটি ($statusCode): $parsedMsg"
            } else {
                "$providerLabel সেবায় সংযোগ ব্যর্থ হয়েছে (কোড $statusCode)।"
            }
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions"
        private val OPENAI_CANDIDATE_MODELS = listOf(
            "gpt-4o-mini",
            "gpt-4.1-mini",
            "gpt-4.1-nano"
        )
        private val GEMINI_CANDIDATE_MODELS = listOf(
            "gemini-3.8-flash",
            "gemini-3-flash",
            "gemini-2.5-flash"
        )
    }
}
