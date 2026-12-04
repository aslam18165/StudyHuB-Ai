package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.AiProvider
import com.example.data.local.ChapterDraftItem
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
 * Optional online AI client supporting BOTH Google Gemini and OpenAI API keys.
 * All AI outputs are strictly returned as unverified drafts for user review before saving to SQLite.
 */
class GeminiRestService(private val context: Context) {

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
        return when (preferredProvider) {
            AiProvider.OPENAI -> AiProvider.OPENAI
            AiProvider.GEMINI -> AiProvider.GEMINI
            AiProvider.AUTO -> SecureApiKeyManager.detectProviderFromKey(apiKey)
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
            AiProvider.OPENAI -> callOpenAiChat(cleanKey, prompt)
            AiProvider.GEMINI, AiProvider.AUTO -> callGeminiWithFallback(cleanKey, prompt, expectJson)
        }
    }

    private fun testOpenAiKey(cleanKey: String): Result<String> {
        return runCatching {
            val payload = JSONObject().apply {
                put("model", OPENAI_MODEL)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", "Reply with OK")
                    )
                )
                put("max_tokens", 5)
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
                if (response.isSuccessful) {
                    "সংযোগ সফল! OpenAI API কী কার্যকর রয়েছে।"
                } else {
                    throw IllegalStateException(extractApiError("OpenAI", rawBody, response.code))
                }
            }
        }.recoverCatching { throw mapToReadableError(it) }
    }

    private fun testGeminiKey(cleanKey: String): Result<String> {
        val result = callGeminiModel(cleanKey, GEMINI_PRIMARY_MODEL, "Reply with OK", expectJson = false, maxTokens = 8)
        if (result.isSuccess) {
            return Result.success("সংযোগ সফল! Google Gemini API কী কার্যকর রয়েছে।")
        }
        val firstErr = result.exceptionOrNull()
        val msg = firstErr?.message.orEmpty()
        if (msg.contains("404") || msg.contains("not found", ignoreCase = true)) {
            val fallback = callGeminiModel(cleanKey, GEMINI_FALLBACK_MODEL, "Reply with OK", expectJson = false, maxTokens = 8)
            if (fallback.isSuccess) {
                return Result.success("সংযোগ সফল! Google Gemini API কী কার্যকর রয়েছে।")
            }
            return Result.failure(fallback.exceptionOrNull() ?: firstErr!!)
        }
        return Result.failure(firstErr ?: IllegalStateException("Gemini API সংযোগ পরীক্ষা ব্যর্থ হয়েছে।"))
    }

    private fun callOpenAiChat(cleanKey: String, prompt: String): Result<String> {
        return runCatching {
            val payload = JSONObject().apply {
                put("model", OPENAI_MODEL)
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
                put("temperature", 0.3)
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

    private fun callGeminiWithFallback(
        cleanKey: String,
        prompt: String,
        expectJson: Boolean
    ): Result<String> {
        val primary = callGeminiModel(cleanKey, GEMINI_PRIMARY_MODEL, prompt, expectJson, maxTokens = null)
        if (primary.isSuccess) return primary

        val errMsg = primary.exceptionOrNull()?.message.orEmpty()
        if (errMsg.contains("404") || errMsg.contains("not found", ignoreCase = true)) {
            return callGeminiModel(cleanKey, GEMINI_FALLBACK_MODEL, prompt, expectJson, maxTokens = null)
        }
        return primary
    }

    private fun callGeminiModel(
        cleanKey: String,
        modelId: String,
        prompt: String,
        expectJson: Boolean,
        maxTokens: Int?
    ): Result<String> {
        val encodedKey = URLEncoder.encode(cleanKey, StandardCharsets.UTF_8.name())
        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey"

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

        return when {
            errorCode == "insufficient_quota" ->
                "$providerLabel অ্যাকাউন্টের কোটা বা বিলিং ব্যালেন্স শেষ হয়ে গেছে।"
            statusCode == 401 ->
                "$providerLabel API কী সঠিক নয় বা মেয়াদোত্তীর্ণ হয়েছে (কোড 401)।"
            statusCode == 403 ->
                "$providerLabel API কী-এর এই মডেলের অনুমতি নেই (কোড 403)।" +
                    if (parsedMsg.isNotEmpty()) " ($parsedMsg)" else ""
            statusCode == 400 ->
                "$providerLabel API কী বা অনুরোধ সঠিক নয় (কোড 400)।" +
                    if (parsedMsg.isNotEmpty()) " ($parsedMsg)" else ""
            statusCode == 429 ->
                "$providerLabel অনুরোধের সীমা বা কোটা অতিক্রম করেছে (কোড 429)।"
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
        private const val OPENAI_MODEL = "gpt-4o-mini"
        private const val GEMINI_PRIMARY_MODEL = "gemini-2.5-flash"
        private const val GEMINI_FALLBACK_MODEL = "gemini-2.0-flash"
    }
}
