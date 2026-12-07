package com.example.data.ai

import android.util.Log
import com.example.data.local.AiResponseCacheStore
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiDailyTargetPlan
import com.example.domain.AiEngineMode
import com.example.domain.AiModelSelection
import com.example.domain.AiPlannedChapterItem
import com.example.domain.AiTaskTier
import com.example.domain.ChapterDraftItem
import com.example.domain.ChapterRevisionRecord
import com.example.domain.ChapterTopicAuditResult
import com.example.domain.DailyPlannerChatMessage
import com.example.domain.FlashcardDraftItem
import com.example.domain.PracticeQuestionDraftItem
import com.example.domain.QuestionType
import com.example.domain.RevisionAiGuideResult
import com.example.domain.RevisionConfidence
import com.example.domain.RevisionRecallItem
import com.example.domain.RevisionScopeMode
import com.example.domain.SubjectDifficulty
import com.example.domain.SyllabusDraftItem
import com.example.domain.TopicRecheckItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLException

data class AiRuntimeConfig(
    val engineMode: AiEngineMode = AiEngineMode.FIREBASE_AI_LOGIC,
    val modelSelection: AiModelSelection = AiModelSelection.AUTO,
    val customApiKey: String = "",
)

data class AiModelSpec(
    val modelId: String,
    val thinkingLevel: ThinkingLevel,
    val thinkingLevelRestName: String,
)

internal fun resolveModelRoute(
    selection: AiModelSelection,
    taskTier: AiTaskTier,
): Pair<AiModelSpec, AiModelSpec> {
    val hydrogen = AiModelSpec("gemini-4-hydrogen", ThinkingLevel.LOW, "LOW")
    val flash38 = AiModelSpec("gemini-3.8-flash", ThinkingLevel.LOW, "LOW")
    val flashLite = AiModelSpec("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, "MINIMAL")
    val argon = AiModelSpec("gemini-4-argon", ThinkingLevel.LOW, "LOW")

    return when (selection) {
        AiModelSelection.AUTO -> when (taskTier) {
            AiTaskTier.LIGHTWEIGHT -> flashLite to hydrogen
            AiTaskTier.BALANCED -> hydrogen to flashLite
            AiTaskTier.DEEP_REASONING -> argon to hydrogen
        }
        AiModelSelection.GEMINI_4_HYDROGEN -> hydrogen to flashLite
        AiModelSelection.GEMINI_3_8_FLASH -> flash38 to hydrogen
        AiModelSelection.GEMINI_3_5_FLASH_LITE -> flashLite to hydrogen
        AiModelSelection.GEMINI_4_ARGON -> argon to hydrogen
    }
}

private const val TAG = "StudyHubAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val GEMINI_REST_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:404|429|500|502|503|504)\\b")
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
    "not found",
)

internal class GeminiRestException(
    val statusCode: Int,
    override val message: String,
) : Exception(message)

internal fun collectAiErrorCauses(e: Throwable): List<Throwable> =
    generateSequence(e) { it.cause }.take(8).toList()

internal fun collectAiErrorChainText(e: Throwable): String =
    collectAiErrorCauses(e)
        .joinToString(" | ") { "${it::class.java.simpleName}: ${it.message.orEmpty()}" }
        .lowercase()

internal fun isAppCheckFailureText(chainLower: String): Boolean =
    "app check" in chainLower ||
        "appcheck" in chainLower ||
        "app attestation" in chainLower ||
        "firebaseappcheck" in chainLower ||
        "attestation" in chainLower ||
        "play integrity" in chainLower ||
        "safetynet" in chainLower

internal fun isOfflineNetworkError(causes: List<Throwable>, chainLower: String): Boolean =
    causes.any { it is UnknownHostException || it is NoRouteToHostException } ||
        "unable to resolve host" in chainLower ||
        "network is unreachable" in chainLower ||
        "nodename nor servname" in chainLower ||
        "unresolvedaddress" in chainLower

internal fun isNonTransientAiFailure(e: Throwable): Boolean {
    val causes = collectAiErrorCauses(e)
    val chainLower = collectAiErrorChainText(e)
    if (isAppCheckFailureText(chainLower) || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainLower)) {
        return true
    }
    if (causes.any { it is GeminiRestException && it.statusCode in setOf(400, 401, 403) }) {
        return true
    }
    if (
        "permission_denied" in chainLower ||
        "permission denied" in chainLower ||
        "unauthorized" in chainLower ||
        "forbidden" in chainLower ||
        "api key not valid" in chainLower ||
        "api_key_invalid" in chainLower ||
        "invalid api key" in chainLower ||
        "service_disabled" in chainLower ||
        "has not been used in project" in chainLower
    ) {
        return true
    }
    if (
        causes.any {
            it::class.java.simpleName in setOf(
                "InvalidAPIKeyException",
                "PromptBlockedException",
                "ContentBlockedException",
                "UnsupportedUserLocationException",
                "InvalidStateException",
            )
        }
    ) {
        return true
    }
    return isOfflineNetworkError(causes, chainLower)
}

internal fun isTransientAiFailure(e: Exception): Boolean {
    if (isNonTransientAiFailure(e)) return false
    val causes = collectAiErrorCauses(e)
    val chainLower = collectAiErrorChainText(e)
    if (
        causes.any {
            it is TimeoutCancellationException ||
                it is RequestTimeoutException ||
                it is QuotaExceededException ||
                it is SocketTimeoutException ||
                "Timeout" in it::class.java.simpleName
        }
    ) {
        return true
    }
    val restCause = causes.filterIsInstance<GeminiRestException>().firstOrNull()
    if (restCause != null) {
        return restCause.statusCode in setOf(404, 429, 500, 502, 503, 504) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in restCause.message.lowercase() }
    }
    if (causes.any { it is ServerException }) {
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainLower) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in chainLower }
    }
    return causes.any {
        it is UnknownException ||
            it is EOFException ||
            it is InterruptedIOException ||
            it is SocketException ||
            "Serialization" in it::class.java.simpleName ||
            it::class.java.simpleName == "UnknownException"
    } || "something unexpected happened" in chainLower
}

internal fun mapAiErrorMessage(
    e: Exception,
    engineMode: AiEngineMode = AiEngineMode.FIREBASE_AI_LOGIC,
): String {
    val causes = collectAiErrorCauses(e)
    val chainLower = collectAiErrorChainText(e)
    val restCause = causes.filterIsInstance<GeminiRestException>().firstOrNull()
    if (restCause != null) {
        return when (restCause.statusCode) {
            400, 401, 403 ->
                "আপনার দেওয়া Gemini API Key সঠিক নয় বা অনুমতি নেই (${restCause.statusCode})। সেটিংস থেকে Key যাচাই করে আবার চেষ্টা করুন।"
            404 ->
                "এই API Key-তে নির্বাচিত Gemini মডেলটি পাওয়া যায়নি (404)। অন্য মডেল বেছে আবার চেষ্টা করুন।"
            429 ->
                "API Key-এর অনুরোধের সীমা অতিক্রম করেছে (429)। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            500, 502, 503, 504 ->
                "এই মুহূর্তে Gemini সার্ভারে অতিরিক্ত চাপ (${restCause.statusCode}) রয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            else -> restCause.message.ifBlank { "Gemini REST অনুরোধে ত্রুটি (${restCause.statusCode})।" }
        }
    }

    if (isAppCheckFailureText(chainLower) || "not registered" in chainLower) {
        return if (engineMode == AiEngineMode.FIREBASE_AI_LOGIC) {
            "Firebase App Check যাচাই সম্পন্ন হয়নি। উপরের 'AI মোড' চিপ থেকে 'নিজস্ব API Key' ব্যবহার করুন অথবা 'AI ও অফলাইন মোড' স্ক্রিনে App Check ডায়াগনস্টিকস দেখুন।"
        } else {
            "API Key যাচাই ব্যর্থ হয়েছে। সেটিংস থেকে আপনার Gemini API Key পরীক্ষা করুন।"
        }
    }

    if (
        NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(chainLower) ||
        "permission_denied" in chainLower ||
        "permission denied" in chainLower ||
        "unauthorized" in chainLower ||
        "forbidden" in chainLower ||
        "service_disabled" in chainLower ||
        "has not been used in project" in chainLower ||
        "api key not valid" in chainLower ||
        "api_key_invalid" in chainLower ||
        "invalid api key" in chainLower ||
        causes.any { it::class.java.simpleName == "InvalidAPIKeyException" }
    ) {
        return if (engineMode == AiEngineMode.FIREBASE_AI_LOGIC) {
            "Firebase AI অনুমতি যাচাই সম্পন্ন হয়নি (403/400)। 'AI ও অফলাইন মোড' স্ক্রিনে App Check ডায়াগনস্টিকস দেখুন অথবা উপরের 'AI মোড' থেকে 'নিজস্ব API Key' দিয়ে চালান।"
        } else {
            "আপনার দেওয়া Gemini API Key সঠিক নয় বা অনুমতি নেই। সেটিংস থেকে Key যাচাই করে আবার চেষ্টা করুন।"
        }
    }

    if (
        causes.any {
            it is TimeoutCancellationException ||
                it is RequestTimeoutException ||
                it is SocketTimeoutException ||
                "Timeout" in it::class.java.simpleName
        } ||
        "timed out" in chainLower ||
        "timeout" in chainLower ||
        "deadline exceeded" in chainLower
    ) {
        return "AI অনুরোধের সময়সীমা শেষ হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন অথবা 'AI মোড' থেকে '3.5 Lite' বেছে নিন।"
    }

    if (
        causes.any { it is QuotaExceededException } ||
        "429" in chainLower ||
        "quota" in chainLower ||
        "resource_exhausted" in chainLower ||
        "resource exhausted" in chainLower ||
        "rate limit" in chainLower ||
        "too many requests" in chainLower
    ) {
        return "অনুরোধের সীমা অতিক্রম করেছে (429)। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
    }

    if (
        "503" in chainLower ||
        "502" in chainLower ||
        "504" in chainLower ||
        "500" in chainLower ||
        "overloaded" in chainLower ||
        "high demand" in chainLower ||
        "unavailable" in chainLower ||
        causes.any { it is ServerException }
    ) {
        return "এই মুহূর্তে Gemini সার্ভারে অতিরিক্ত চাপ রয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন অথবা 'AI মোড' থেকে অন্য মডেল বেছে নিন।"
    }

    if (
        isOfflineNetworkError(causes, chainLower) ||
        causes.any {
            it is ConnectException ||
                it is SSLException ||
                it is EOFException ||
                it is SocketException ||
                it is IOException
        } ||
        "failed to connect" in chainLower ||
        "connection reset" in chainLower ||
        "sslhandshake" in chainLower
    ) {
        return "নেটওয়ার্ক সংযোগ পাওয়া যায়নি বা সংযোগ বিচ্ছিন্ন হয়েছে। ইন্টারনেট চালু আছে কিনা পরীক্ষা করে আবার চেষ্টা করুন।"
    }

    if (
        causes.any {
            it::class.java.simpleName in setOf("PromptBlockedException", "ContentBlockedException")
        }
    ) {
        return "নিরাপত্তা নীতির কারণে এই অনুরোধের উত্তর তৈরি করা যায়নি। নির্দেশনা সামান্য বদলে আবার চেষ্টা করুন।"
    }

    if (
        causes.any {
            it is JSONException ||
                it::class.java.simpleName in setOf("ResponseStoppedException", "SerializationException") ||
                "Serialization" in it::class.java.simpleName
        }
    ) {
        return "AI উত্তর অসম্পূর্ণ বা অপ্রত্যাশিত ফরম্যাটে এসেছে। 'আবার চেষ্টা' চাপুন অথবা 'AI মোড' থেকে '3.5 Lite' বেছে নিন।"
    }

    if (
        causes.any { it is UnknownException || it::class.java.simpleName == "UnknownException" } ||
        "something unexpected happened" in chainLower
    ) {
        return if (engineMode == AiEngineMode.FIREBASE_AI_LOGIC) {
            "Firebase AI সংযোগে অপ্রত্যাশিত ত্রুটি হয়েছে। ইন্টারনেট ও App Check ডায়াগনস্টিকস পরীক্ষা করে আবার চেষ্টা করুন অথবা 'AI মোড' থেকে 'নিজস্ব API Key' ব্যবহার করুন।"
        } else {
            "AI অনুরোধ প্রক্রিয়ায় অপ্রত্যাশিত ত্রুটি হয়েছে। ইন্টারনেট ও API Key পরীক্ষা করে আবার চেষ্টা করুন।"
        }
    }

    val msg = e.message.orEmpty().trim()
    return if (msg.any { it in '\u0980'..'\u09FF' }) {
        msg
    } else {
        "AI অনুরোধ প্রক্রিয়ায় ত্রুটি হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
    }
}

class StudyHubAiRepository(
    internal val cacheStore: AiResponseCacheStore,
) {
    private val textModelCache = ConcurrentHashMap<String, GenerativeModel>()

    fun clearModelCache() {
        textModelCache.clear()
    }

    private fun getOrCreateTextModel(
        spec: AiModelSpec,
        systemInstructionText: String?,
    ): GenerativeModel {
        val cacheKey = "${spec.modelId}|${spec.thinkingLevelRestName}|${systemInstructionText.orEmpty()}"
        return textModelCache.getOrPut(cacheKey) {
            Firebase.ai.generativeModel(
                modelName = spec.modelId,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = spec.thinkingLevel
                    }
                },
                systemInstruction = systemInstructionText?.let { inst ->
                    content { text(inst) }
                },
            )
        }
    }

    internal sealed interface DualSchema {
        fun toFirebaseSchema(): Schema
        fun toRestJson(): JSONObject

        data class Str(val description: String? = null) : DualSchema {
            override fun toFirebaseSchema(): Schema =
                if (description != null) Schema.string(description = description) else Schema.string()

            override fun toRestJson(): JSONObject = JSONObject().put("type", "STRING").apply {
                if (!description.isNullOrBlank()) put("description", description)
            }
        }

        data class IntNum(val description: String? = null) : DualSchema {
            override fun toFirebaseSchema(): Schema =
                if (description != null) Schema.integer(description = description) else Schema.integer()

            override fun toRestJson(): JSONObject = JSONObject().put("type", "INTEGER").apply {
                if (!description.isNullOrBlank()) put("description", description)
            }
        }

        data class Bool(val description: String? = null) : DualSchema {
            override fun toFirebaseSchema(): Schema =
                if (description != null) Schema.boolean(description = description) else Schema.boolean()

            override fun toRestJson(): JSONObject = JSONObject().put("type", "BOOLEAN").apply {
                if (!description.isNullOrBlank()) put("description", description)
            }
        }

        data class Arr(val items: DualSchema, val description: String? = null) : DualSchema {
            override fun toFirebaseSchema(): Schema =
                if (description != null) {
                    Schema.array(items = items.toFirebaseSchema(), description = description)
                } else {
                    Schema.array(items = items.toFirebaseSchema())
                }

            override fun toRestJson(): JSONObject = JSONObject()
                .put("type", "ARRAY")
                .put("items", items.toRestJson())
                .apply {
                    if (!description.isNullOrBlank()) put("description", description)
                }
        }

        data class Obj(val properties: Map<String, DualSchema>) : DualSchema {
            override fun toFirebaseSchema(): Schema =
                Schema.obj(properties = properties.mapValues { (_, v) -> v.toFirebaseSchema() })

            override fun toRestJson(): JSONObject {
                val propsJson = JSONObject()
                val requiredArr = JSONArray()
                properties.forEach { (key, node) ->
                    propsJson.put(key, node.toRestJson())
                    requiredArr.put(key)
                }
                return JSONObject()
                    .put("type", "OBJECT")
                    .put("properties", propsJson)
                    .put("required", requiredArr)
            }
        }
    }

    private suspend fun <T> runWithFallback(
        primarySpec: AiModelSpec,
        fallbackSpec: AiModelSpec,
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): Pair<T, String> {
        try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            return res to primarySpec.modelId
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model (${primarySpec.modelId}) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to ${fallbackSpec.modelId}", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model (${primarySpec.modelId}) hit transient error (${collectAiErrorChainText(e)}); falling back to ${fallbackSpec.modelId}", e)
        }
        val res = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        return res to fallbackSpec.modelId
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        try {
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isNonTransientAiFailure(e)) throw e
            Log.w(TAG, "Streaming failed (${collectAiErrorChainText(e)}); attempting unary generateContent fallback", e)
            val unaryText = model.generateContent(prompt).text.orEmpty().trim()
            if (unaryText.isNotEmpty()) {
                return unaryText
            }
            throw e
        }
        val streamed = sb.toString().trim()
        if (streamed.isNotEmpty()) {
            return streamed
        }
        Log.w(TAG, "Streaming returned empty text; attempting unary generateContent fallback")
        return model.generateContent(prompt).text.orEmpty().trim()
    }

    private fun structuredModelPair(
        primarySpec: AiModelSpec,
        fallbackSpec: AiModelSpec,
        schema: Schema,
        maxTokens: Int = 4096,
    ): Pair<GenerativeModel, GenerativeModel> {
        val primary = Firebase.ai.generativeModel(
            modelName = primarySpec.modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = primarySpec.thinkingLevel
                }
            },
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = fallbackSpec.modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = fallbackSpec.thinkingLevel
                }
            },
        )
        return primary to fallback
    }

    private suspend fun executeTextInference(
        runtimeConfig: AiRuntimeConfig,
        taskTier: AiTaskTier,
        prompt: String,
        systemInstructionText: String? = null,
    ): Pair<String, String> {
        val (primarySpec, fallbackSpec) = resolveModelRoute(runtimeConfig.modelSelection, taskTier)
        if (runtimeConfig.engineMode == AiEngineMode.CUSTOM_API_KEY) {
            return runRestWithFallback(
                apiKey = runtimeConfig.customApiKey,
                primarySpec = primarySpec,
                fallbackSpec = fallbackSpec,
                prompt = prompt,
                systemInstructionText = systemInstructionText,
                restSchemaJson = null,
                maxOutputTokens = 4096,
            )
        }
        val primary = getOrCreateTextModel(primarySpec, systemInstructionText)
        val fallback = getOrCreateTextModel(fallbackSpec, systemInstructionText)
        return runWithFallback(primarySpec, fallbackSpec, primary, fallback) { model ->
            streamText(model, prompt)
        }
    }

    internal suspend fun executeStructuredJsonInference(
        runtimeConfig: AiRuntimeConfig,
        taskTier: AiTaskTier,
        prompt: String,
        dualSchema: DualSchema,
        maxTokens: Int = 4096,
    ): String {
        val (primarySpec, fallbackSpec) = resolveModelRoute(runtimeConfig.modelSelection, taskTier)
        val raw = if (runtimeConfig.engineMode == AiEngineMode.CUSTOM_API_KEY) {
            runRestWithFallback(
                apiKey = runtimeConfig.customApiKey,
                primarySpec = primarySpec,
                fallbackSpec = fallbackSpec,
                prompt = prompt,
                systemInstructionText = null,
                restSchemaJson = dualSchema.toRestJson(),
                maxOutputTokens = maxTokens,
            ).first
        } else {
            val (primary, fallback) = structuredModelPair(
                primarySpec = primarySpec,
                fallbackSpec = fallbackSpec,
                schema = dualSchema.toFirebaseSchema(),
                maxTokens = maxTokens,
            )
            runWithFallback(primarySpec, fallbackSpec, primary, fallback) { model ->
                streamText(model, prompt)
            }.first
        }
        val cleaned = unwrapJsonFence(raw)
        if (cleaned.isBlank()) {
            throw IllegalStateException("AI থেকে খালি তথ্য পাওয়া গেছে।")
        }
        return cleaned
    }

    private fun unwrapJsonFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutStart = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        return withoutStart.removeSuffix("```").trim()
    }

    private suspend fun runRestWithFallback(
        apiKey: String,
        primarySpec: AiModelSpec,
        fallbackSpec: AiModelSpec,
        prompt: String,
        systemInstructionText: String?,
        restSchemaJson: JSONObject?,
        maxOutputTokens: Int,
    ): Pair<String, String> {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            throw IllegalStateException("নিজস্ব Gemini API Key দেওয়া হয়নি। AI ও অফলাইন মোড সেটিংস থেকে আপনার API Key যোগ করুন।")
        }
        try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) {
                callGeminiRest(
                    apiKey = cleanedKey,
                    modelId = primarySpec.modelId,
                    thinkingLevel = primarySpec.thinkingLevelRestName,
                    prompt = prompt,
                    systemInstructionText = systemInstructionText,
                    restSchemaJson = restSchemaJson,
                    maxOutputTokens = maxOutputTokens,
                    timeoutMs = PRIMARY_TIMEOUT_MS.toInt(),
                )
            }
            return res to primarySpec.modelId
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary REST model (${primarySpec.modelId}) timed out; falling back to ${fallbackSpec.modelId}", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary REST model (${primarySpec.modelId}) hit transient error; falling back to ${fallbackSpec.modelId}", e)
        }
        val res = withTimeout(FALLBACK_TIMEOUT_MS) {
            callGeminiRest(
                apiKey = cleanedKey,
                modelId = fallbackSpec.modelId,
                thinkingLevel = fallbackSpec.thinkingLevelRestName,
                prompt = prompt,
                systemInstructionText = systemInstructionText,
                restSchemaJson = restSchemaJson,
                maxOutputTokens = maxOutputTokens,
                timeoutMs = FALLBACK_TIMEOUT_MS.toInt(),
            )
        }
        return res to fallbackSpec.modelId
    }

    private suspend fun callGeminiRest(
        apiKey: String,
        modelId: String,
        thinkingLevel: String,
        prompt: String,
        systemInstructionText: String?,
        restSchemaJson: JSONObject?,
        maxOutputTokens: Int,
        timeoutMs: Int,
    ): String = withContext(Dispatchers.IO) {
        val encodedModel = URLEncoder.encode(modelId, "UTF-8")
        val endpoint = URL("$GEMINI_REST_BASE_URL/$encodedModel:generateContent")

        val genConfig = JSONObject()
            .put("maxOutputTokens", maxOutputTokens)
            .put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
        if (restSchemaJson != null) {
            genConfig.put("responseMimeType", "application/json")
            genConfig.put("responseSchema", restSchemaJson)
        }

        val payload = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )
            )
            .put("generationConfig", genConfig)

        if (!systemInstructionText.isNullOrBlank()) {
            payload.put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstructionText))
                )
            )
        }

        val conn = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            conn.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(bodyText).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("").ifBlank { bodyText.ifBlank { "HTTP $code" } }
                throw GeminiRestException(code, errMsg)
            }
            val json = JSONObject(bodyText)
            val candidates = json.optJSONArray("candidates")
            val first = candidates?.optJSONObject(0)
            val parts = first?.optJSONObject("content")?.optJSONArray("parts")
            val sb = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    if (part.optBoolean("thought", false)) continue
                    val partText = part.optString("text")
                    if (partText.isNotEmpty()) sb.append(partText)
                }
            }
            sb.toString().trim()
        } finally {
            conn.disconnect()
        }
    }

    private fun mapUserErrorMessage(
        e: Exception,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): String = mapAiErrorMessage(e, runtimeConfig.engineMode)

    fun countCacheForUser(uidScope: String): Int = cacheStore.countEntriesForScope(uidScope)

    fun clearCacheForUser(uidScope: String) {
        cacheStore.clearForScope(uidScope)
    }

    fun clearAllCache() {
        cacheStore.clearAll()
    }

    suspend fun pingServerAi(
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): String {
        return try {
            val pingTier = if (runtimeConfig.modelSelection == AiModelSelection.AUTO) {
                AiTaskTier.LIGHTWEIGHT
            } else {
                AiTaskTier.BALANCED
            }
            val (text, modelUsed) = executeTextInference(
                runtimeConfig = runtimeConfig,
                taskTier = pingTier,
                prompt = "Reply with OK",
            )
            if (text.isBlank()) {
                throw IllegalStateException("Gemini থেকে খালি উত্তর পাওয়া গেছে।")
            }
            val modeLabel = if (runtimeConfig.engineMode == AiEngineMode.CUSTOM_API_KEY) {
                "নিজস্ব API Key"
            } else {
                "Firebase AI Logic"
            }
            val selLabel = runtimeConfig.modelSelection.labelBn
            "সংযোগ সফল! Google Gemini ($modelUsed • $selLabel • $modeLabel) কার্যকর রয়েছে।"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI ping failed", e)
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun generateDailyAiInsight(
        uidScope: String,
        localProgressSummary: String,
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): String {
        val cacheKey = "${uidScope}:daily:${runtimeConfig.modelSelection.name}:${cacheStore.stableHash(localProgressSummary)}"
        if (!forceRefresh) {
            cacheStore.getCachedString(cacheKey)?.let { return it }
        }

        val prompt = """
বাংলাদেশের একজন HSC ব্যবসায় শিক্ষা শিক্ষার্থীর আজকের পড়াশোনার অবস্থা নিচে দেওয়া হলো:
$localProgressSummary

এই তথ্যের ভিত্তিতে ৩-৪টি সংক্ষিপ্ত, বাস্তবসম্মত বাংলা পরামর্শ দিন—আজ কীভাবে অধ্যায়গুলো ভাগ করে পড়লে ভালো হবে। কোনো স্টাডি টাইমার বা পমোডোরো ঘড়ির পরামর্শ দেবেন না, শুধু বিষয়ভিত্তিক পড়া ও রিভিশনের কৌশল দিন।
""".trim()

        return try {
            val (text, _) = executeTextInference(
                runtimeConfig = runtimeConfig,
                taskTier = AiTaskTier.LIGHTWEIGHT,
                prompt = prompt,
                systemInstructionText = "You are a helpful academic study assistant for HSC Business Studies students in Bangladesh. Respond concisely in natural Bengali.",
            )
            if (text.isBlank()) {
                throw IllegalStateException("AI থেকে কোনো উত্তর পাওয়া যায়নি।")
            }
            cacheStore.putCachedString(cacheKey, text)
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Daily insight failed", e)
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun generateChapterStudyDraft(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>,
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): String {
        val cacheInput = "${runtimeConfig.modelSelection.name}|$subjectName|$paperLabel|$chapterTitle|${existingTopics.joinToString(",")}"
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
            val (text, _) = executeTextInference(
                runtimeConfig = runtimeConfig,
                taskTier = AiTaskTier.BALANCED,
                prompt = prompt,
            )
            if (text.isBlank()) {
                throw IllegalStateException("AI নোট খসড়া তৈরি করা যায়নি।")
            }
            cacheStore.putCachedString(cacheKey, text)
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chapter draft failed", e)
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun generateSyllabusDraft(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        chapterHint: String,
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): List<SyllabusDraftItem> {
        val cacheInput = "${runtimeConfig.modelSelection.name}|$subjectName|$paperLabel|$chapterHint"
        val cacheKey = "${uidScope}:syllabus:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parseSyllabusDraftArray(arr)
                if (list.isNotEmpty()) return list
            }
        }

        val dualSchema = DualSchema.Obj(
            properties = mapOf(
                "items" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "titleBn" to DualSchema.Str("Concise topic title in Bengali"),
                            "subtopicsText" to DualSchema.Str("Comma-separated key subtopics in Bengali"),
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

        return try {
            val rawJson = executeStructuredJsonInference(runtimeConfig, AiTaskTier.BALANCED, prompt, dualSchema)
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
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun auditAndSuggestChapterTopics(
        uidScope: String,
        chapterId: Long,
        subjectName: String,
        paperLabel: String,
        chapterNumber: Int,
        chapterTitle: String,
        chapterSummary: String,
        existingTopics: List<SyllabusTopicEntity>,
        hint: String = "",
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): ChapterTopicAuditResult {
        val cleanHint = hint.trim()
        val topicsSignature = existingTopics.joinToString("|") {
            "${it.id}:${it.titleBn.trim()}:${it.subtopicsText.trim()}"
        }
        val cacheInput = "${runtimeConfig.modelSelection.name}|$chapterId|$subjectName|$paperLabel|$chapterNumber|$chapterTitle|$topicsSignature|$cleanHint"
        val cacheKey = "${uidScope}:topicaudit:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonObject(cacheKey)?.let { cachedObj ->
                val parsed = parseChapterTopicAuditJson(
                    obj = cachedObj,
                    chapterId = chapterId,
                    existingTopics = existingTopics,
                )
                if (parsed.existingReviews.isNotEmpty() || parsed.missingTopics.isNotEmpty()) {
                    return parsed
                }
            }
        }

        val dualSchema = DualSchema.Obj(
            properties = mapOf(
                "overallSummaryBn" to DualSchema.Str(
                    "Concise 1-2 sentence Bengali summary evaluating existing topic coverage and missing topics."
                ),
                "existingReviews" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "topicId" to DualSchema.IntNum("Exact numeric topicId from the provided list"),
                            "isComplete" to DualSchema.Bool("true if topic title and subtopics are already clear and complete for HSC, false if improvements or subtopics are needed"),
                            "statusLabelBn" to DualSchema.Str("Short Bengali status badge: 'সঠিক ও সম্পূর্ণ' or 'উন্নত করা যায়'"),
                            "feedbackBn" to DualSchema.Str("Short 1-sentence Bengali feedback explaining completeness or what is missing"),
                            "suggestedSubtopicsText" to DualSchema.Str("Complete improved comma-separated Bengali subtopics if improvements are needed, or empty string if already complete"),
                        )
                    ),
                    description = "Review for every provided existing topic",
                ),
                "missingTopics" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "titleBn" to DualSchema.Str("Concise Bengali title of an important missing HSC topic for this chapter"),
                            "subtopicsText" to DualSchema.Str("Comma-separated key Bengali subtopics"),
                            "rationaleBn" to DualSchema.Str("Short 1-sentence Bengali explanation of why this topic is needed for HSC"),
                        )
                    ),
                    description = "Additional important HSC topics missing from the chapter (0 to 5 items)",
                ),
            )
        )

        val existingBlock = if (existingTopics.isEmpty()) {
            "বর্তমানে এই অধ্যায়ে কোনো টপিক যোগ করা নেই। HSC বোর্ড ও পাঠ্যবইয়ের আলোকে এই অধ্যায়ের জন্য ৪-৬টি গুরুত্বপূর্ণ মৌলিক টপিক এবং উপ-টপিক প্রস্তাব করুন।"
        } else {
            existingTopics.joinToString("\n") { t ->
                val subs = t.subtopicsText.trim().ifBlank { "কোনো উপ-টপিক লেখা নেই" }
                "- topicId=${t.id} | শিরোনাম: ${t.titleBn} | বর্তমান উপ-টপিক: $subs"
            }
        }
        val hintLine = if (cleanHint.isNotBlank()) "শিক্ষার্থীর বিশেষ নির্দেশনা/ফোকাস: $cleanHint" else ""

        val prompt = """
আপনি বাংলাদেশের HSC (ব্যবসায় শিক্ষা / একাদশ-দ্বাদশ শ্রেণি) সিলেবাস ও অধ্যায়-টপিক অডিট সহকারী।
বিষয়: $subjectName ($paperLabel)
অধ্যায় ${chapterNumber}: $chapterTitle
${if (chapterSummary.isNotBlank()) "অধ্যায়ের বিবরণ: $chapterSummary" else ""}
$hintLine

অধ্যায়ে বর্তমানে সংরক্ষিত টপিকসমূহ:
$existingBlock

কাজ:
১. `existingReviews`: উপরের প্রতিটি `topicId` রিচেক করুন। টপিকের শিরোনাম ও উপ-টপিক HSC পরীক্ষার জন্য যথেষ্ট কিনা যাচাই করুন। উপ-টপিক খালি বা অসম্পূর্ণ হলে `isComplete = false` দিয়ে স্পষ্ট `feedbackBn` ও সমৃদ্ধ `suggestedSubtopicsText` (কমা-বিচ্ছিন্ন বাংলা উপ-টপিক) দিন। আর টপিক যথেষ্ট থাকলে `isComplete = true` ও `suggestedSubtopicsText = ""` দিন।
২. `missingTopics`: এই অধ্যায়ে HSC পরীক্ষার জন্য অত্যন্ত গুরুত্বপূর্ণ কিন্তু উপরের তালিকায় অনুপস্থিত এমন ১ থেকে ৫টি প্রয়োজনীয় নতুন টপিক (`titleBn`, `subtopicsText`, `rationaleBn`) যোগ করার জন্য প্রস্তাব করুন। সব গুরুত্বপূর্ণ টপিক ইতিমধ্যে থাকলে খালি অ্যারে দিন।
৩. `overallSummaryBn`-এ ১-২ বাক্যে অধ্যায়ের সামগ্রিক অবস্থান লিখুন।

সতর্কতা: বিদ্যমান টপিকগুলোর হুবহু পুনরাবৃত্তি `missingTopics`-এ করবেন না এবং কোনো অনুমাননির্ভর ভুয়া NCTB সার্কুলার নম্বর লিখবেন না।
""".trim()

        return try {
            val rawJson = executeStructuredJsonInference(
                runtimeConfig = runtimeConfig,
                taskTier = AiTaskTier.BALANCED,
                prompt = prompt,
                dualSchema = dualSchema,
                maxTokens = 6144,
            )
            val root = JSONObject(rawJson)
            val result = parseChapterTopicAuditJson(
                obj = root,
                chapterId = chapterId,
                existingTopics = existingTopics,
            )
            if (result.existingReviews.isEmpty() && result.missingTopics.isEmpty()) {
                throw IllegalStateException("টপিক রিচেক বা নতুন টপিক বিশ্লেষণ পাওয়া যায়নি।")
            }
            cacheStore.putCachedJsonObject(cacheKey, root)
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chapter topic audit failed: ${collectAiErrorChainText(e)}", e)
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun generateChapterSuggestions(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        existingChapterTitles: List<String>,
        hint: String = "",
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): List<ChapterDraftItem> {
        val cacheInput = "${runtimeConfig.modelSelection.name}|$subjectName|$paperLabel|${existingChapterTitles.joinToString("|")}|$hint"
        val cacheKey = "${uidScope}:chaptersug:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parseChapterSuggestionsArray(arr, existingChapterTitles)
                if (list.isNotEmpty()) return list
            }
        }

        val dualSchema = DualSchema.Obj(
            properties = mapOf(
                "items" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "chapterNumber" to DualSchema.IntNum("Suggested chapter number"),
                            "titleBn" to DualSchema.Str("Chapter title in natural Bengali"),
                            "summaryBn" to DualSchema.Str("Concise 1-sentence chapter summary in Bengali"),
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

        return try {
            val rawJson = executeStructuredJsonInference(runtimeConfig, AiTaskTier.BALANCED, prompt, dualSchema)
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
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun generateFlashcardDrafts(
        uidScope: String,
        subjectName: String,
        paperLabel: String,
        chapterTitle: String,
        existingTopics: List<String>,
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): List<FlashcardDraftItem> {
        val cacheInput = "${runtimeConfig.modelSelection.name}|$subjectName|$paperLabel|$chapterTitle|${existingTopics.joinToString(",")}"
        val cacheKey = "${uidScope}:flashcards:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parseFlashcardsArray(arr)
                if (list.isNotEmpty()) return list
            }
        }

        val dualSchema = DualSchema.Obj(
            properties = mapOf(
                "items" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "frontText" to DualSchema.Str("Question or prompt term in Bengali"),
                            "backText" to DualSchema.Str("Concise answer or definition in Bengali"),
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

        return try {
            val rawJson = executeStructuredJsonInference(runtimeConfig, AiTaskTier.BALANCED, prompt, dualSchema)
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
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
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
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): List<PracticeQuestionDraftItem> {
        val cacheInput =
            "${runtimeConfig.modelSelection.name}|$subjectName|$paperLabel|$chapterTitle|${questionType.name}|${existingTopics.joinToString(",")}"
        val cacheKey = "${uidScope}:practice:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parsePracticeQuestionsArray(arr, questionType)
                if (list.isNotEmpty()) return list
            }
        }

        val dualSchema = DualSchema.Obj(
            properties = mapOf(
                "items" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "promptText" to DualSchema.Str("Question prompt or full CQ stem and sub-questions"),
                            "optionA" to DualSchema.Str("Option A text or empty string for CQ"),
                            "optionB" to DualSchema.Str("Option B text or empty string for CQ"),
                            "optionC" to DualSchema.Str("Option C text or empty string for CQ"),
                            "optionD" to DualSchema.Str("Option D text or empty string for CQ"),
                            "correctAnswer" to DualSchema.Str("Strictly A, B, C, or D for MCQ, or brief answer indicator for CQ"),
                            "explanationText" to DualSchema.Str("Explanation for MCQ or solution outline for CQ"),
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

        return try {
            val rawJson = executeStructuredJsonInference(runtimeConfig, AiTaskTier.DEEP_REASONING, prompt, dualSchema, maxTokens = 8192)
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
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun generateLiveQuizMcqs(
        uidScope: String,
        scopeTitle: String,
        topicsContext: List<String>,
        questionCount: Int,
        hint: String = "",
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): List<PracticeQuestionDraftItem> {
        val clampedCount = if (questionCount >= 10) 10 else 5
        val cleanHint = hint.trim()
        val cacheInput = "${runtimeConfig.modelSelection.name}|$scopeTitle|$clampedCount|$cleanHint|${topicsContext.take(15).joinToString(",")}"
        val cacheKey = "${uidScope}:livequiz:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonArray(cacheKey)?.let { arr ->
                val list = parsePracticeQuestionsArray(arr, QuestionType.MCQ)
                if (list.isNotEmpty()) return list
            }
        }

        val dualSchema = DualSchema.Obj(
            properties = mapOf(
                "items" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "promptText" to DualSchema.Str("Clear HSC-level Bengali MCQ question prompt"),
                            "optionA" to DualSchema.Str("Option A text in Bengali"),
                            "optionB" to DualSchema.Str("Option B text in Bengali"),
                            "optionC" to DualSchema.Str("Option C text in Bengali"),
                            "optionD" to DualSchema.Str("Option D text in Bengali"),
                            "correctAnswer" to DualSchema.Str("Strictly A, B, C, or D"),
                            "explanationText" to DualSchema.Str("Concise Bengali explanation of why the answer is right"),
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

        return try {
            val rawJson = executeStructuredJsonInference(runtimeConfig, AiTaskTier.DEEP_REASONING, prompt, dualSchema, maxTokens = 8192)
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
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    suspend fun generateQuizWeaknessAnalysis(
        uidScope: String,
        scopeLabel: String,
        totalCount: Int,
        correctCount: Int,
        missedSummary: String,
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): String {
        val cacheInput = "${runtimeConfig.modelSelection.name}|$scopeLabel|$totalCount|$correctCount|$missedSummary"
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
            val (text, _) = executeTextInference(
                runtimeConfig = runtimeConfig,
                taskTier = AiTaskTier.DEEP_REASONING,
                prompt = prompt,
                systemInstructionText = "You are a helpful academic study assistant for HSC Business Studies students in Bangladesh. Respond concisely in natural Bengali.",
            )
            if (text.isBlank()) {
                throw IllegalStateException("AI দুর্বলতা বিশ্লেষণ তৈরি করা যায়নি।")
            }
            cacheStore.putCachedString(cacheKey, text)
            text
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz weakness analysis failed", e)
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    data class DailyPlanGenerationResult(
        val assistantReplyBn: String,
        val plan: AiDailyTargetPlan,
    )

    data class PlannerTopicInput(
        val topicId: Long,
        val titleBn: String,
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
        val totalTopicsCount: Int = 0,
        val pendingTopicItems: List<PlannerTopicInput> = emptyList(),
    )

    suspend fun generateDailyTargetPlan(
        uidScope: String,
        dateKey: String,
        dailyMinutes: Int,
        availableChapters: List<PlannerChapterInput>,
        chatHistory: List<DailyPlannerChatMessage>,
        userInstruction: String?,
        forceRefresh: Boolean = false,
        isExtraStudyAppend: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): DailyPlanGenerationResult {
        if (availableChapters.isEmpty()) {
            throw IllegalStateException("সব অধ্যায় ইতিমধ্যে সম্পন্ন হয়েছে অথবা কোনো অসমাপ্ত অধ্যায় নেই।")
        }

        val clampedMinutes = dailyMinutes.coerceIn(30, 480)
        val chaptersById = availableChapters.associateBy { it.chapterId }
        val validIds = chaptersById.keys
        val trimmedInstruction = userInstruction?.trim().orEmpty()

        val chaptersContext = availableChapters.take(45).joinToString("\n") { ch ->
            val topicSource = if (ch.pendingTopicItems.isNotEmpty()) {
                ch.pendingTopicItems.map { it.titleBn }
            } else {
                ch.pendingTopics
            }
            val topicsPart = if (topicSource.isNotEmpty()) {
                topicSource.take(8).joinToString(" | ")
            } else {
                "মূল ধারণা ও অনুশীলন"
            }
            val tags = buildList {
                if (ch.isBookmarked) add("বুকমার্ক")
                if (ch.priorityLabel != "সাধারণ") add(ch.priorityLabel)
                if (ch.totalTopicsCount > 0) {
                    add("মোট ${ch.totalTopicsCount} টপিক, বাকি ${topicSource.size}")
                }
            }.joinToString(", ")
            val tagText = if (tags.isNotEmpty()) " [$tags]" else ""
            "- id=${ch.chapterId} | ${ch.subjectNameBn} (${ch.paperLabel}) | অধ্যায় ${ch.chapterNumber}: ${ch.chapterTitleBn}$tagText | বাকি টপিক: $topicsPart"
        }

        val recentChatText = chatHistory.takeLast(6).joinToString("\n") { msg ->
            if (msg.isUser) "শিক্ষার্থী: ${msg.text}" else "সহকারী: ${msg.text}"
        }

        val instructionBlock = when {
            isExtraStudyAppend && trimmedInstruction.isNotBlank() ->
                "শিক্ষার্থী আজকের মূল টার্গেট শেষ করে অতিরিক্ত পড়া যোগ করতে চান। অনুরোধ: \"$trimmedInstruction\""
            isExtraStudyAppend ->
                "শিক্ষার্থী আজকের নির্ধারিত টার্গেট শেষ করে অতিরিক্ত $clampedMinutes মিনিট আরও পড়তে চান। শুধু বাকি অংশ থেকে ১টি (বা সর্বোচ্চ ২টি) নতুন অধ্যায় ও গভীর টপিক দিন।"
            trimmedInstruction.isNotBlank() ->
                "শিক্ষার্থীর বর্তমান অনুরোধ: \"$trimmedInstruction\""
            else ->
                "শিক্ষার্থী আজ মোট $clampedMinutes মিনিট পড়ার সময় নির্ধারণ করেছেন। এই সময়ে ১–২টি অধ্যায়ের গভীর টপিক ভাগ করে কার্যকর দৈনিক রুটিন তৈরি করুন।"
        }

        val cacheKey = "${uidScope}:dailyplan:${cacheStore.stableHash("${runtimeConfig.modelSelection.name}|$dateKey|$clampedMinutes|$isExtraStudyAppend|$trimmedInstruction|${availableChapters.map { it.chapterId to it.pendingTopics.size }}")}"
        if (!forceRefresh && !isExtraStudyAppend && trimmedInstruction.isBlank()) {
            cacheStore.getCachedJsonObject(cacheKey)?.let { cachedObj ->
                val parsed = parseDailyPlanJson(
                    obj = cachedObj,
                    dateKey = dateKey,
                    dailyMinutes = clampedMinutes,
                    validChapterIds = validIds,
                    chaptersById = chaptersById,
                    isFromChat = false,
                )
                if (parsed != null) return parsed
            }
        }

        val itemDualSchema = DualSchema.Obj(
            mapOf(
                "chapterId" to DualSchema.IntNum(),
                "allocatedMinutes" to DualSchema.IntNum(),
                "reasonBn" to DualSchema.Str(),
                "topicTitles" to DualSchema.Arr(DualSchema.Str()),
            )
        )
        val dualSchema = DualSchema.Obj(
            mapOf(
                "assistantReplyBn" to DualSchema.Str(),
                "headlineBn" to DualSchema.Str(),
                "summaryBn" to DualSchema.Str(),
                "paceNoteBn" to DualSchema.Str(),
                "selectedChapters" to DualSchema.Arr(itemDualSchema),
            )
        )

        val chapterRangeRule = when {
            isExtraStudyAppend -> "অতিরিক্ত পড়ার জন্য মাত্র ১টি (অথবা সময় ৯০+ মিনিট হলে সর্বোচ্চ ২টি) অধ্যায় নির্বাচন করুন।"
            clampedMinutes <= 90 -> "সময় কম থাকায় মাত্র ১টি অধ্যায়ের ২–৪টি মূল টপিক গভীরভাবে বাছাই করুন।"
            clampedMinutes <= 240 -> "HSC সিলেবাস অনেক বড়—তাই ১ থেকে সর্বোচ্চ ২টি অধ্যায় বাছাই করে প্রতিটি থেকে ২–৫টি গভীর টপিক দিন (অতিরিক্ত অধ্যায় চাপিয়ে দেবেন না)।"
            else -> "বেশি সময় থাকলেও সাধারণত ১ থেকে ২টি (সর্বোচ্চ ৩টি) অধ্যায়ে গভীর ও পূর্ণাঙ্গ টপিক ভাগ করে দিন।"
        }

        val prompt = """
আপনি বাংলাদেশের HSC ব্যবসায় শিক্ষা শিক্ষার্থীদের স্মার্ট ও বাস্তবসম্মত ডেইলি স্টাডি প্ল্যানার।
শিক্ষার্থীর ${if (isExtraStudyAppend) "অতিরিক্ত" else "আজকের নির্ধারিত"} পড়ার সময়: $clampedMinutes মিনিট।

নিচে শিক্ষার্থীর সিলেবাসের অসমাপ্ত অধ্যায়গুলো (সঠিক chapterId ও বাকি টপিকসহ) দেওয়া হলো:
$chaptersContext

${if (recentChatText.isNotBlank() && !isExtraStudyAppend) "পূর্ববর্তী কথোপকথন:\n$recentChatText\n" else ""}
$instructionBlock

কঠোর নিয়মাবলি (HSC বাস্তবসম্মত সিলেবাস নীতি):
১. অবশ্যই কেবল উপরের তালিকায় থাকা প্রকৃত integer `chapterId` ব্যবহার করুন—কখনোই নতুন বা বানানো chapterId দেবেন না।
২. HSC-এর প্রতিটি অধ্যায় অনেক বড়। প্রতিদিন একটি সম্পূর্ণ অধ্যায় শেষ করা বাধ্যতামূলক নয়; বরং $chapterRangeRule
৩. শিক্ষার্থী যদি নির্দিষ্ট বিষয় বা অধ্যায় পড়তে বা বাদ দিতে চান, সেই নির্দেশ হুবহু অনুসরণ করুন।
৪. প্রতিটি নির্বাচিত অধ্যায়ের `topicTitles`-এ উপরের `বাকি টপিক` তালিকা থেকে হুবহু টপিকের নাম নিয়ে গভীর ও নির্দিষ্ট ২–৫টি টপিক দিন (যেখানে টপিক না থাকে সেখানে নির্দিষ্ট মূল উপ-বিষয় দিন)।
৫. নির্বাচিত অধ্যায়গুলোর `allocatedMinutes`-এর যোগফল মোটামুটি $clampedMinutes মিনিটের কাছাকাছি রাখুন।
৬. `assistantReplyBn`-এ বাংলায় বন্ধুত্বপূর্ণভাবে (২-৩ বাক্যে) কী সাজানো হলো জানান; `headlineBn` সংক্ষিপ্ত রাখুন, এবং `summaryBn` ও `paceNoteBn` বাংলায় স্পষ্ট লিখুন।
""".trim()

        return try {
            val plannerTier = if (trimmedInstruction.isBlank() && !isExtraStudyAppend) {
                AiTaskTier.BALANCED
            } else {
                AiTaskTier.LIGHTWEIGHT
            }
            val rawJson = executeStructuredJsonInference(runtimeConfig, plannerTier, prompt, dualSchema, maxTokens = 4096)
            val root = JSONObject(rawJson)
            val parsed = parseDailyPlanJson(
                obj = root,
                dateKey = dateKey,
                dailyMinutes = clampedMinutes,
                validChapterIds = validIds,
                chaptersById = chaptersById,
                isFromChat = trimmedInstruction.isNotBlank() || isExtraStudyAppend,
            ) ?: throw IllegalStateException("AI থেকে উপযুক্ত অধ্যায় নির্বাচন পাওয়া যায়নি। আবার চেষ্টা করুন।")

            if (!isExtraStudyAppend) {
                cacheStore.putCachedJsonObject(cacheKey, root)
            }
            parsed
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Daily target AI planning failed", e)
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    fun saveActiveDailyPlan(uidScope: String, plan: AiDailyTargetPlan) {
        val chaptersArr = JSONArray()
        plan.plannedChapters.forEach { item ->
            val topicsArr = JSONArray()
            item.topicTitles.forEach { topicsArr.put(it) }
            val topicIdsArr = JSONArray()
            item.targetTopicIds.forEach { topicIdsArr.put(it) }
            chaptersArr.put(
                JSONObject()
                    .put("chapterId", item.chapterId)
                    .put("allocatedMinutes", item.allocatedMinutes)
                    .put("reasonBn", item.reasonBn)
                    .put("topicTitles", topicsArr)
                    .put("targetTopicIds", topicIdsArr)
                    .put("isManuallyAdded", item.isManuallyAdded)
            )
        }
        val completedFallbackArr = JSONArray()
        plan.completedFallbackTopicKeys.forEach { completedFallbackArr.put(it) }

        val root = JSONObject()
            .put("dateKey", plan.dateKey)
            .put("dailyMinutes", plan.dailyMinutes)
            .put("headlineBn", plan.headlineBn)
            .put("summaryBn", plan.summaryBn)
            .put("paceNoteBn", plan.paceNoteBn)
            .put("isFromChat", plan.isFromChat)
            .put("isAiPlanned", plan.isAiPlanned)
            .put("completedFallbackTopicKeys", completedFallbackArr)
            .put("selectedChapters", chaptersArr)
        cacheStore.putPersistentJsonObject("${uidScope}:active_daily_plan", root)
    }

    fun loadActiveDailyPlan(uidScope: String, todayDateKey: String): AiDailyTargetPlan? {
        val key = "${uidScope}:active_daily_plan"
        val root = cacheStore.getPersistentJsonObject(key)
            ?: cacheStore.getCachedJsonObject(key)?.also { legacy ->
                cacheStore.putPersistentJsonObject(key, legacy)
            }
            ?: return null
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
                val topicIdsArr = obj.optJSONArray("targetTopicIds")
                val topicIds = buildList {
                    if (topicIdsArr != null) {
                        for (t in 0 until topicIdsArr.length()) {
                            val tid = topicIdsArr.optLong(t, -1L)
                            if (tid > 0L) add(tid)
                        }
                    }
                }
                add(
                    AiPlannedChapterItem(
                        chapterId = id,
                        allocatedMinutes = maxOf(15, obj.optInt("allocatedMinutes", 30)),
                        reasonBn = obj.optString("reasonBn").trim(),
                        topicTitles = topics,
                        targetTopicIds = topicIds,
                        isManuallyAdded = obj.optBoolean("isManuallyAdded", false),
                    )
                )
            }
        }
        if (items.isEmpty()) return null
        val fallbackArr = root.optJSONArray("completedFallbackTopicKeys")
        val completedFallbackKeys = buildSet {
            if (fallbackArr != null) {
                for (i in 0 until fallbackArr.length()) {
                    val key = fallbackArr.optString(i).trim()
                    if (key.isNotEmpty()) add(key)
                }
            }
        }
        return AiDailyTargetPlan(
            dateKey = todayDateKey,
            dailyMinutes = root.optInt("dailyMinutes", 120).coerceIn(30, 480),
            headlineBn = root.optString("headlineBn").trim(),
            summaryBn = root.optString("summaryBn").trim(),
            paceNoteBn = root.optString("paceNoteBn").trim(),
            plannedChapters = items,
            isFromChat = root.optBoolean("isFromChat", false),
            isAiPlanned = root.optBoolean("isAiPlanned", true),
            completedFallbackTopicKeys = completedFallbackKeys,
        )
    }

    fun loadActiveDailyPlanWithGuestFallback(uidScope: String, todayDateKey: String): AiDailyTargetPlan? {
        loadActiveDailyPlan(uidScope, todayDateKey)?.let { return it }
        if (uidScope != "local_guest") {
            val guestPlan = loadActiveDailyPlan("local_guest", todayDateKey)
            if (guestPlan != null) {
                saveActiveDailyPlan(uidScope, guestPlan)
                return guestPlan
            }
        }
        return null
    }

    fun clearActiveDailyPlan(uidScope: String) {
        val key = "${uidScope}:active_daily_plan"
        cacheStore.removePersistentKey(key)
        cacheStore.removeKey(key)
    }

    fun loadRevisionRecords(uidScope: String): Map<Long, ChapterRevisionRecord> {
        val root = cacheStore.getPersistentJsonObject("${uidScope}:revision_records")
            ?: return emptyMap()
        val arr = root.optJSONArray("records") ?: return emptyMap()
        val out = LinkedHashMap<Long, ChapterRevisionRecord>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val chId = obj.optLong("chapterId", -1L)
            if (chId <= 0L) continue
            out[chId] = ChapterRevisionRecord(
                chapterId = chId,
                revisionCount = maxOf(0, obj.optInt("revisionCount", 0)),
                lastRevisedAtMs = maxOf(0L, obj.optLong("lastRevisedAtMs", 0L)),
                confidence = RevisionConfidence.fromLevel(obj.optInt("confidenceLevel", 2)),
            )
        }
        return out
    }

    fun saveRevisionRecords(uidScope: String, records: Map<Long, ChapterRevisionRecord>) {
        val arr = JSONArray()
        records.values.forEach { rec ->
            arr.put(
                JSONObject()
                    .put("chapterId", rec.chapterId)
                    .put("revisionCount", rec.revisionCount)
                    .put("lastRevisedAtMs", rec.lastRevisedAtMs)
                    .put("confidenceLevel", rec.confidence.level)
            )
        }
        cacheStore.putPersistentJsonObject(
            "${uidScope}:revision_records",
            JSONObject().put("records", arr),
        )
    }

    fun loadSubjectDifficulties(uidScope: String): Map<Long, SubjectDifficulty> {
        val root = cacheStore.getPersistentJsonObject("${uidScope}:subject_difficulties")
            ?: return emptyMap()
        val arr = root.optJSONArray("difficulties") ?: return emptyMap()
        val out = LinkedHashMap<Long, SubjectDifficulty>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val subjectId = obj.optLong("subjectId", -1L)
            if (subjectId <= 0L) continue
            val levelName = obj.optString("difficulty").trim()
            val difficulty = SubjectDifficulty.entries.firstOrNull { it.name == levelName } ?: continue
            out[subjectId] = difficulty
        }
        return out
    }

    fun saveSubjectDifficulties(uidScope: String, difficulties: Map<Long, SubjectDifficulty>) {
        val arr = JSONArray()
        difficulties.forEach { (subjectId, diff) ->
            arr.put(
                JSONObject()
                    .put("subjectId", subjectId)
                    .put("difficulty", diff.name)
            )
        }
        cacheStore.putPersistentJsonObject(
            "${uidScope}:subject_difficulties",
            JSONObject().put("difficulties", arr),
        )
    }

    suspend fun generateRevisionGuide(
        uidScope: String,
        scopeMode: RevisionScopeMode,
        scopeTitleBn: String,
        contextSummaryBn: String,
        studentHint: String = "",
        forceRefresh: Boolean = false,
        runtimeConfig: AiRuntimeConfig = AiRuntimeConfig(),
    ): RevisionAiGuideResult {
        val cleanHint = studentHint.trim()
        val cacheInput = "${runtimeConfig.modelSelection.name}|${scopeMode.name}|$scopeTitleBn|$contextSummaryBn|$cleanHint"
        val cacheKey = "${uidScope}:revguide:${cacheStore.stableHash(cacheInput)}"
        if (!forceRefresh) {
            cacheStore.getCachedJsonObject(cacheKey)?.let { cachedObj ->
                val parsed = parseRevisionAiGuideJson(
                    obj = cachedObj,
                    scopeMode = scopeMode,
                    scopeTitleBn = scopeTitleBn,
                )
                if (parsed.keyTakeaways.isNotEmpty() || parsed.selfCheckPrompts.isNotEmpty()) {
                    return parsed
                }
            }
        }

        val dualSchema = DualSchema.Obj(
            properties = mapOf(
                "headlineBn" to DualSchema.Str("Concise Bengali title for this revision plan/sheet"),
                "priorityFocusBn" to DualSchema.Str("2 sentences in Bengali explaining what needs immediate revision focus and why"),
                "keyTakeaways" to DualSchema.Arr(
                    items = DualSchema.Str("Concise high-yield Bengali revision point, rule, or formula"),
                    description = "4 to 6 high-yield revision points in Bengali",
                ),
                "selfCheckPrompts" to DualSchema.Arr(
                    items = DualSchema.Obj(
                        properties = mapOf(
                            "questionBn" to DualSchema.Str("Short Bengali active-recall revision question"),
                            "answerBn" to DualSchema.Str("Concise 1-2 sentence Bengali answer"),
                        )
                    ),
                    description = "3 to 4 rapid active-recall self-check Q&A items",
                ),
                "examTrapTipBn" to DualSchema.Str("1-2 sentences warning about common HSC board exam mistakes in this scope"),
            )
        )

        val scopeInstruction = if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
            "এটি একটি নির্দিষ্ট অধ্যায়ের র‍্যাপিড রিভিশন শিট। অধ্যায়ের মূল ধারণা, সূত্র/নীতি, টপিক এবং শিক্ষার্থীর নোট/দুর্বল প্রশ্ন অনুযায়ী দ্রুত রিভিশন কৌশল দিন।"
        } else {
            "এটি একটি সম্পূর্ণ বই/বিষয়ভিত্তিক রিভিশন গাইড। পুরো বইয়ের কোন অধ্যায়গুলো আগে রিভিশন দেওয়া উচিত, বোর্ড ফোকাস ও দুর্বল অংশ সামলানোর ধাপ এবং বই-ব্যাপী সংক্ষিপ্ত সারাংশ দিন।"
        }
        val hintLine = if (cleanHint.isNotBlank()) "শিক্ষার্থীর বিশেষ অনুরোধ: $cleanHint" else ""

        val prompt = """
আপনি বাংলাদেশের HSC ব্যবসায় শিক্ষা শিক্ষার্থীদের স্মার্ট রিভিশন সহকারী।
রিভিশন ধরন: ${scopeMode.labelBn}
পরিধি: $scopeTitleBn
$scopeInstruction
$hintLine

বর্তমান অবস্থা ও উপাত্ত:
$contextSummaryBn

সতর্কতা: সম্পূর্ণ প্রাকৃতিক বাংলায় সংক্ষিপ্ত ও পরীক্ষার উপযোগী উত্তর দিন। কোনো ভুয়া বা অনুমাননির্ভর বোর্ড সার্কুলার বা সাল উল্লেখ করবেন না।
""".trim()

        return try {
            val rawJson = executeStructuredJsonInference(
                runtimeConfig = runtimeConfig,
                taskTier = AiTaskTier.BALANCED,
                prompt = prompt,
                dualSchema = dualSchema,
                maxTokens = 6144,
            )
            val root = JSONObject(rawJson)
            val result = parseRevisionAiGuideJson(
                obj = root,
                scopeMode = scopeMode,
                scopeTitleBn = scopeTitleBn,
            )
            if (result.keyTakeaways.isEmpty() && result.selfCheckPrompts.isEmpty()) {
                throw IllegalStateException("AI রিভিশন গাইড তৈরি করা যায়নি।")
            }
            cacheStore.putCachedJsonObject(cacheKey, root)
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Revision guide failed: ${collectAiErrorChainText(e)}", e)
            throw IllegalStateException(mapUserErrorMessage(e, runtimeConfig), e)
        }
    }

    private fun parseDailyPlanJson(
        obj: JSONObject,
        dateKey: String,
        dailyMinutes: Int,
        validChapterIds: Set<Long>,
        chaptersById: Map<Long, PlannerChapterInput>,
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
                val rawTitles = buildList {
                    if (topicsArr != null) {
                        for (t in 0 until topicsArr.length()) {
                            val s = topicsArr.optString(t).trim()
                            if (s.isNotEmpty()) add(s)
                        }
                    }
                }
                val sourceTopics = chaptersById[chId]?.pendingTopicItems.orEmpty()
                val matchedIds = mutableListOf<Long>()
                val finalTitles = mutableListOf<String>()
                rawTitles.forEach { rawTitle ->
                    val normalizedRaw = rawTitle.lowercase().replace("\\s+".toRegex(), " ").trim()
                    val exact = sourceTopics.firstOrNull {
                        it.topicId !in matchedIds &&
                            it.titleBn.lowercase().replace("\\s+".toRegex(), " ").trim() == normalizedRaw
                    }
                    val fuzzy = exact ?: sourceTopics.firstOrNull {
                        val normSrc = it.titleBn.lowercase().replace("\\s+".toRegex(), " ").trim()
                        it.topicId !in matchedIds &&
                            (normSrc.contains(normalizedRaw) || normalizedRaw.contains(normSrc))
                    }
                    if (fuzzy != null) {
                        matchedIds.add(fuzzy.topicId)
                        finalTitles.add(fuzzy.titleBn)
                    } else {
                        finalTitles.add(rawTitle)
                    }
                }
                if (matchedIds.isEmpty() && sourceTopics.isNotEmpty()) {
                    val fallbackTopics = sourceTopics.take(3)
                    matchedIds.addAll(fallbackTopics.map { it.topicId })
                    if (finalTitles.isEmpty()) {
                        finalTitles.addAll(fallbackTopics.map { it.titleBn })
                    }
                }
                add(
                    AiPlannedChapterItem(
                        chapterId = chId,
                        allocatedMinutes = mins,
                        reasonBn = reason,
                        topicTitles = finalTitles,
                        targetTopicIds = matchedIds,
                    )
                )
            }
        }
        if (planned.isEmpty()) return null

        val reply = obj.optString("assistantReplyBn").trim()
            .ifBlank { "আপনার সময় ও HSC সিলেবাস অনুযায়ী আজকের পড়া তালিকা সাজানো হয়েছে।" }
        val headline = obj.optString("headlineBn").trim()
            .ifBlank { "আজকের AI লক্ষ্য: ${planned.size}টি অধ্যায়" }
        val summary = obj.optString("summaryBn").trim()
            .ifBlank { "আপনার নির্ধারিত সময়ের জন্য গভীর টপিক অনুযায়ী অধ্যায়গুলো ভাগ করা হয়েছে।" }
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
                isAiPlanned = true,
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

internal fun parseChapterTopicAuditJson(
    obj: JSONObject,
    chapterId: Long,
    existingTopics: List<SyllabusTopicEntity>,
): ChapterTopicAuditResult {
    val existingById = existingTopics.associateBy { it.id }
    val normalizedExistingTitles = existingTopics.map {
        it.titleBn.lowercase().replace("\\s+".toRegex(), " ").trim()
    }.toMutableSet()

    val rawReviews = obj.optJSONArray("existingReviews")
    val parsedById = LinkedHashMap<Long, TopicRecheckItem>()
    if (rawReviews != null) {
        for (i in 0 until rawReviews.length()) {
            val item = rawReviews.optJSONObject(i) ?: continue
            val topicId = item.optLong("topicId", -1L)
            val entity = existingById[topicId] ?: continue
            val suggestedSubs = item.optString("suggestedSubtopicsText").trim()
            val hasMeaningfulSuggestion = suggestedSubs.isNotBlank() &&
                suggestedSubs.replace("\\s+".toRegex(), " ") !=
                entity.subtopicsText.trim().replace("\\s+".toRegex(), " ")
            val isComplete = item.optBoolean("isComplete", !hasMeaningfulSuggestion)
            val statusLabel = item.optString("statusLabelBn").trim().ifBlank {
                if (isComplete && !hasMeaningfulSuggestion) "সঠিক ও সম্পূর্ণ" else "উন্নত করা যায়"
            }
            val feedback = item.optString("feedbackBn").trim().ifBlank {
                if (hasMeaningfulSuggestion) {
                    "আরও স্পষ্টতার জন্য অতিরিক্ত উপ-টপিক যোগ করার পরামর্শ দেওয়া হলো।"
                } else {
                    "টপিকটি অধ্যায়ের মূল আলোচনার সাথে সামঞ্জস্যপূর্ণ।"
                }
            }
            parsedById[topicId] = TopicRecheckItem(
                topicId = topicId,
                originalTitleBn = entity.titleBn,
                isComplete = isComplete && !hasMeaningfulSuggestion,
                statusLabelBn = statusLabel,
                feedbackBn = feedback,
                suggestedSubtopicsText = if (hasMeaningfulSuggestion) suggestedSubs else "",
                applyUpdate = hasMeaningfulSuggestion,
            )
        }
    }

    val reviews = existingTopics.map { entity ->
        parsedById[entity.id] ?: TopicRecheckItem(
            topicId = entity.id,
            originalTitleBn = entity.titleBn,
            isComplete = entity.subtopicsText.isNotBlank(),
            statusLabelBn = if (entity.subtopicsText.isNotBlank()) "যাচাইকৃত" else "উপ-টপিক খালি",
            feedbackBn = if (entity.subtopicsText.isNotBlank()) {
                "টপিকটি অধ্যায়ে অন্তর্ভুক্ত রয়েছে।"
            } else {
                "এই টপিকে মূল উপ-টপিক যোগ করলে পড়া সহজ হবে।"
            },
            suggestedSubtopicsText = "",
            applyUpdate = false,
        )
    }

    val rawMissing = obj.optJSONArray("missingTopics")
    val missingList = mutableListOf<SyllabusDraftItem>()
    if (rawMissing != null) {
        for (i in 0 until rawMissing.length()) {
            val item = rawMissing.optJSONObject(i) ?: continue
            val title = item.optString("titleBn").trim()
            if (title.isEmpty()) continue
            val normalized = title.lowercase().replace("\\s+".toRegex(), " ").trim()
            if (!normalizedExistingTitles.add(normalized)) continue
            missingList.add(
                SyllabusDraftItem(
                    id = "audit_missing_${chapterId}_$i",
                    titleBn = title,
                    subtopicsText = item.optString("subtopicsText").trim(),
                    isSelected = true,
                    isFromAi = true,
                    rationaleBn = item.optString("rationaleBn").trim(),
                )
            )
        }
    }

    val summary = obj.optString("overallSummaryBn").trim().ifBlank {
        when {
            existingTopics.isEmpty() && missingList.isNotEmpty() ->
                "এই অধ্যায়ে এখনো কোনো টপিক নেই—HSC প্রস্তুতির জন্য ${missingList.size}টি মূল টপিক প্রস্তাব করা হয়েছে।"
            missingList.isNotEmpty() ->
                "বিদ্যমান ${reviews.size}টি টপিক পর্যালোচনা করা হয়েছে এবং আরও ${missingList.size}টি প্রয়োজনীয় টপিক প্রস্তাব করা হয়েছে।"
            else ->
                "বিদ্যমান ${reviews.size}টি টপিক পর্যালোচনা সম্পন্ন হয়েছে।"
        }
    }

    return ChapterTopicAuditResult(
        chapterId = chapterId,
        overallSummaryBn = summary,
        existingReviews = reviews,
        missingTopics = missingList,
    )
}

internal fun parseRevisionAiGuideJson(
    obj: JSONObject,
    scopeMode: RevisionScopeMode,
    scopeTitleBn: String,
): RevisionAiGuideResult {
    val takeaways = buildList {
        val arr = obj.optJSONArray("keyTakeaways")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val text = arr.optString(i).trim()
                if (text.isNotEmpty()) add(text)
            }
        }
    }
    val prompts = buildList {
        val arr = obj.optJSONArray("selfCheckPrompts")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val q = item.optString("questionBn").trim()
                val a = item.optString("answerBn").trim()
                if (q.isNotEmpty() && a.isNotEmpty()) {
                    add(RevisionRecallItem(questionBn = q, answerBn = a))
                }
            }
        }
    }
    val headline = obj.optString("headlineBn").trim().ifBlank {
        if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
            "$scopeTitleBn — দ্রুত রিভিশন শিট"
        } else {
            "$scopeTitleBn — বই-ভিত্তিক রিভিশন পরিকল্পনা"
        }
    }
    val focus = obj.optString("priorityFocusBn").trim().ifBlank {
        "গুরুত্বপূর্ণ টপিক, দুর্বল প্রশ্ন এবং সংরক্ষিত নোটগুলো একনজরে রিভিশন করুন।"
    }
    val trap = obj.optString("examTrapTipBn").trim()

    return RevisionAiGuideResult(
        scopeMode = scopeMode,
        scopeTitleBn = scopeTitleBn,
        headlineBn = headline,
        priorityFocusBn = focus,
        keyTakeaways = takeaways,
        selfCheckPrompts = prompts,
        examTrapTipBn = trap,
    )
}
