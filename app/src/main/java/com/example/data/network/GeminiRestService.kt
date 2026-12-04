package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.ChapterDraftItem
import com.example.data.local.SyllabusDraftItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Optional online Gemini REST client using the user's own encrypted API key.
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

    suspend fun testApiKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            return@withContext Result.failure(IllegalStateException("ইন্টারনেট সংযোগ নেই। অফলাইন মোড ব্যবহার করুন।"))
        }
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("অনুগ্রহ করে একটি বৈধ API কী লিখুন।"))
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models?key=$cleanKey"
        val request = Request.Builder().url(url).get().build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    "সংযোগ সফল! API কী কার্যকর রয়েছে।"
                } else {
                    val bodyStr = response.body?.string().orEmpty()
                    val msg = extractApiError(bodyStr, response.code)
                    throw IllegalStateException(msg)
                }
            }
        }
    }

    suspend fun generateChapterStudyDraft(
        apiKey: String,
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

        callGeminiText(apiKey, prompt)
    }

    suspend fun generateSyllabusDraft(
        apiKey: String,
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

        val textResult = callGeminiText(apiKey, prompt)
        textResult.mapCatching { rawText ->
            val cleaned = rawText
                .replace("```json", "")
                .replace("```", "")
                .trim()
            val startIdx = cleaned.indexOf('[')
            val endIdx = cleaned.lastIndexOf(']')
            if (startIdx == -1 || endIdx <= startIdx) {
                throw IllegalStateException("AI থেকে সঠিক সিলেবাস ফরম্যাট পাওয়া যায়নি। আবার চেষ্টা করুন।")
            }
            val jsonArray = JSONArray(cleaned.substring(startIdx, endIdx + 1))
            val items = mutableListOf<SyllabusDraftItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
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

        val prompt = """
            Bangladesh HSC level subject: $subjectName ($paperLabel).
            Already added chapters (do NOT repeat these): $existingText.
            Student focus/hint: $extraHint.
            Suggest 3 to 5 missing study chapters in natural Bengali for student review.
            IMPORTANT: Never invent fake official NCTB circular numbers or claim guaranteed board syllabus status.
            Respond ONLY with valid JSON array, no markdown fences, using this exact schema:
            [{"chapterNumber":1,"titleBn":"...","summaryBn":"..."}]
        """.trimIndent()

        val textResult = callGeminiText(apiKey, prompt)
        textResult.mapCatching { rawText ->
            val cleaned = rawText
                .replace("```json", "")
                .replace("```", "")
                .trim()
            val startIdx = cleaned.indexOf('[')
            val endIdx = cleaned.lastIndexOf(']')
            if (startIdx == -1 || endIdx <= startIdx) {
                throw IllegalStateException("AI থেকে সঠিক অধ্যায় তালিকা পাওয়া যায়নি। আবার চেষ্টা করুন।")
            }
            val jsonArray = JSONArray(cleaned.substring(startIdx, endIdx + 1))
            val items = mutableListOf<ChapterDraftItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val title = obj.optString("titleBn").trim()
                val summary = obj.optString("summaryBn").trim()
                val num = obj.optInt("chapterNumber", i + 1).coerceAtLeast(1)
                if (title.isNotEmpty()) {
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
                throw IllegalStateException("কোনো অধ্যায় সাজেশন তৈরি হয়নি।")
            }
            items
        }
    }

    suspend fun generateDailyGuidanceInsight(
        apiKey: String,
        localProgressSummary: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val prompt = """
            বাংলাদেশের একজন HSC ব্যবসায় শিক্ষা শিক্ষার্থীর আজকের পড়াশোনার অবস্থা নিচে দেওয়া হলো:
            $localProgressSummary

            এই তথ্যের ভিত্তিতে ৩-৪টি সংক্ষিপ্ত, বাস্তবসম্মত বাংলা পরামর্শ দিন—আজ কীভাবে অধ্যায়গুলো ভাগ করে পড়লে ভালো হবে। কোনো স্টাডি টাইমার বা পমোডোরো ঘড়ির পরামর্শ দেবেন না, শুধু বিষয়ভিত্তিক পড়া ও রিভিশনের কৌশল দিন।
        """.trimIndent()

        callGeminiText(apiKey, prompt)
    }

    private fun callGeminiText(apiKey: String, prompt: String): Result<String> {
        if (!isOnline()) {
            return Result.failure(IllegalStateException("ইন্টারনেট সংযোগ নেই। অফলাইন মোডে অ্যাপ ব্যবহার করুন।"))
        }
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return Result.failure(IllegalStateException("API কী কনফিগার করা নেই।"))
        }

        val url =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$cleanKey"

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
                }
            )
        }

        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder().url(url).post(body).build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(extractApiError(rawBody, response.code))
                }
                val json = JSONObject(rawBody)
                val candidates = json.optJSONArray("candidates")
                    ?: throw IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি।")
                if (candidates.length() == 0) {
                    throw IllegalStateException("AI উত্তর খালি রয়েছে।")
                }
                val parts = candidates.getJSONObject(0)
                    .optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: throw IllegalStateException("AI উত্তর পাঠযোগ্য নয়।")
                val text = buildString {
                    for (i in 0 until parts.length()) {
                        append(parts.getJSONObject(i).optString("text"))
                    }
                }.trim()
                if (text.isEmpty()) {
                    throw IllegalStateException("AI থেকে খালি টেক্সট এসেছে।")
                }
                text
            }
        }
    }

    private fun extractApiError(bodyStr: String, statusCode: Int): String {
        val parsedMsg = runCatching {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message")
        }.getOrNull()
        return when (statusCode) {
            400, 401, 403 -> "API কী সঠিক নয় বা অনুমতি পাওয়া যায়নি (কোড $statusCode)।"
            429 -> "অনুরোধের সীমা অতিক্রম করেছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            else -> if (!parsedMsg.isNullOrBlank()) {
                "সার্ভার ত্রুটি ($statusCode): $parsedMsg"
            } else {
                "AI সেবায় সংযোগ ব্যর্থ হয়েছে (কোড $statusCode)।"
            }
        }
    }
}
