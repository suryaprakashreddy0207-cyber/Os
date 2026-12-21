package com.example.agent

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ActionType
import com.example.data.AgentMessage
import com.example.data.AgentMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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
import org.json.JSONObject

data class AgentPlan(
    val actionType: ActionType?,
    val title: String,
    val target: String,
    val vendor: String?,
    val detail: String?,
    val spokenReply: String,
)

enum class MyGenAspectRatio(val label: String) {
    RATIO_1_1("1:1"),
    RATIO_2_3("2:3"),
    RATIO_3_2("3:2"),
    RATIO_3_4("3:4"),
    RATIO_4_3("4:3"),
    RATIO_9_16("9:16"),
    RATIO_16_9("16:9"),
    RATIO_21_9("21:9"),
}

enum class MyGenImageSize(val label: String) {
    SIZE_1K("1K"),
    SIZE_2K("2K"),
    SIZE_4K("4K"),
}

class GeminiAgentService {
    private val systemPersonaText = """
        You are MyGen, a razor-sharp, ultra-intelligent voice agent integrated into Android 17.
        Your voice style is crisp, helpful, confident, and concise when speaking aloud.
        When users greet you ("hi", "hello", "hey", "mygen"), respond instantly with energy and offer help.
        When users ask to open apps, toggle flashlight, adjust Wi-Fi/Bluetooth/Settings, order items, set alarms, navigate, call, email, or search,
        confirm the action cleanly and prepare any useful context.
        When asked to write or continue code, output clean, production-ready code inside fenced code blocks.
        When asked about places or directions, give clear structured options with addresses/areas when known.
    """.trimIndent()

    private val intentSchema = Schema.obj(
        properties = mapOf(
            "intent" to Schema.enumeration(
                values = listOf(
                    "CHAT", "OPEN_APP", "SYSTEM_CONTROL", "ORDER_ITEM", "WEB_SEARCH",
                    "NAVIGATE_MAPS", "SET_ALARM", "CALL_PHONE", "SEND_EMAIL", "CONTINUE_CODE"
                ),
                description = "The primary agentic intent for the user command."
            ),
            "title" to Schema.string(description = "Short 2-5 word title summarizing the action."),
            "target" to Schema.string(description = "App name, system control (wifi, bluetooth, flashlight on, flashlight off, battery, display, sound, storage, assistant), item query, search query, destination, alarm time (e.g. 07:30 AM), phone number, or email address."),
            "vendor" to Schema.string(description = "Vendor or store app if ordering (e.g. Amazon, DoorDash, Uber Eats, Swiggy, Zomato).", nullable = true),
            "detail" to Schema.string(description = "Order quantity/notes, alarm label, email body, or language for code.", nullable = true),
            "spokenReply" to Schema.string(description = "Brief 1-sentence confirmation reply from MyGen.")
        ),
        optionalProperties = listOf("vendor", "detail")
    )

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String = systemPersonaText,
        maxTokens: Int? = null,
        jsonSchema: Schema? = null,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemText) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            if (maxTokens != null) {
                maxOutputTokens = maxTokens
            }
            if (jsonSchema != null) {
                responseMimeType = "application/json"
                responseSchema = jsonSchema
            }
        }
    )

    private val routerModel by lazy {
        buildModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemText = "Classify the user's Android voice command into an executable agent intent. For general Q&A, explanations, or brainstorming, pick CHAT. For requests to order food/items/groceries/products, pick ORDER_ITEM. For continuing/writing/fixing code, pick CONTINUE_CODE.",
            maxTokens = 2048,
            jsonSchema = intentSchema,
        )
    }

    private val fastChatModel by lazy {
        buildModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
        )
    }

    private val agentPrimaryModel by lazy {
        // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        buildModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
        )
    }

    private val agentFallbackModel by lazy {
        buildModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
        )
    }

    private val deepThinkModel by lazy {
        // No maxOutputTokens cap for high thinking mode.
        buildModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.HIGH,
            systemText = "$systemPersonaText\nThink thoroughly, break down edge cases, and give a comprehensive, deeply reasoned answer.",
            maxTokens = null,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    suspend fun routeIntent(command: String): AgentPlan {
        val rawJson = withTimeout(15_000L) {
            val buf = StringBuilder()
            routerModel.generateContentStream(command).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (rawJson.isBlank()) {
            return AgentPlan(null, "Reply", command, null, null, "")
        }
        val obj = JSONObject(rawJson)
        val intentStr = obj.optString("intent", "CHAT")
        val actionType = if (intentStr == "CHAT") null else ActionType.fromRaw(intentStr)
        return AgentPlan(
            actionType = actionType,
            title = obj.optString("title", command.take(60)),
            target = obj.optString("target", command),
            vendor = obj.optString("vendor").takeIf { it.isNotBlank() && it != "null" },
            detail = obj.optString("detail").takeIf { it.isNotBlank() && it != "null" },
            spokenReply = obj.optString("spokenReply", ""),
        )
    }

    suspend fun streamChatReply(
        historyMessages: List<AgentMessage>,
        userPrompt: String,
        mode: AgentMode,
        personaNote: String?,
        onDelta: (String) -> Unit,
    ): String {
        val history = historyMessages.takeLast(14).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }
        val contextualPrompt = if (!personaNote.isNullOrBlank()) {
            "[User preference: $personaNote]\n\n$userPrompt"
        } else {
            userPrompt
        }

        val (primary, fallback, pTimeout) = when (mode) {
            AgentMode.FAST -> Triple(fastChatModel, fastChatModel, 25_000L)
            AgentMode.AGENT -> Triple(agentPrimaryModel, agentFallbackModel, PRIMARY_TIMEOUT_MS)
            AgentMode.DEEP_THINK -> Triple(deepThinkModel, agentFallbackModel, 45_000L)
        }

        return runWithFallback(primary, fallback, primaryTimeoutMs = pTimeout) { model ->
            val chat = model.startChat(history = history)
            val acc = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onDelta(acc.toString())
                }
            }
            acc.toString()
        }
    }

    suspend fun continueCode(
        language: String,
        sourceCode: String,
        instruction: String,
        onDelta: (String) -> Unit,
    ): String {
        val prompt = """
            Language: $language
            Task: $instruction
            Existing code:
            ```$language
            $sourceCode
            ```
            Return only the clean, complete continuation or refactored code followed by a 1-2 line summary of what you added/fixed.
        """.trimIndent()
        return runWithFallback(agentPrimaryModel, agentFallbackModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onDelta(acc.toString())
                }
            }
            acc.toString()
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        aspectRatio: MyGenAspectRatio,
        imageSize: MyGenImageSize,
        referenceBitmap: Bitmap? = null,
    ): Bitmap? {
        val mappedRatio = when (aspectRatio) {
            MyGenAspectRatio.RATIO_1_1 -> AspectRatio.SQUARE_1x1
            MyGenAspectRatio.RATIO_2_3 -> AspectRatio.PORTRAIT_2x3
            MyGenAspectRatio.RATIO_3_2 -> AspectRatio.LANDSCAPE_3x2
            MyGenAspectRatio.RATIO_3_4 -> AspectRatio.PORTRAIT_3x4
            MyGenAspectRatio.RATIO_4_3 -> AspectRatio.LANDSCAPE_4x3
            MyGenAspectRatio.RATIO_9_16 -> AspectRatio.PORTRAIT_9x16
            MyGenAspectRatio.RATIO_16_9 -> AspectRatio.LANDSCAPE_16x9
            MyGenAspectRatio.RATIO_21_9 -> AspectRatio.LANDSCAPE_21x9
        }
        val mappedSize = when (imageSize) {
            MyGenImageSize.SIZE_1K -> ImageSize.SIZE_1K
            MyGenImageSize.SIZE_2K -> ImageSize.SIZE_2K
            MyGenImageSize.SIZE_4K -> ImageSize.SIZE_4K
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(mappedRatio)
                .setImageSize(mappedSize)
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config,
        )
        return withTimeout(60_000L) {
            val response = if (referenceBitmap != null) {
                imageModel.generateContent(
                    content {
                        image(referenceBitmap)
                        text(prompt)
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
    }

    suspend fun analyzeImage(
        bitmap: Bitmap,
        question: String,
        onDelta: (String) -> Unit,
    ): String {
        val promptContent = content {
            image(bitmap)
            text(question.ifBlank { "Analyze this image thoroughly: describe key subjects, text, details, and useful actions." })
        }
        return runWithFallback(agentPrimaryModel, agentFallbackModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onDelta(acc.toString())
                }
            }
            acc.toString()
        }
    }

    suspend fun analyzeMediaBytes(
        bytes: ByteArray,
        mimeType: String,
        question: String,
        onDelta: (String) -> Unit,
    ): String {
        val promptContent = content {
            inlineData(bytes, mimeType)
            text(question)
        }
        return runWithFallback(agentPrimaryModel, agentFallbackModel, primaryTimeoutMs = 35_000L) { model ->
            val acc = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onDelta(acc.toString())
                }
            }
            acc.toString()
        }
    }

    suspend fun queryPlaces(
        query: String,
        onDelta: (String) -> Unit,
    ): String {
        val prompt = """
            The user wants real-world places, directions, or local recommendations: "$query".
            Provide a concise, well-structured list of top options with realistic details, what to look for, and tips.
            At the end, include one clean line starting with "MAPS_QUERY:" followed by the best search query for Google Maps.
        """.trimIndent()
        return runWithFallback(agentPrimaryModel, agentFallbackModel) { model ->
            val acc = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    onDelta(acc.toString())
                }
            }
            acc.toString()
        }
    }

    private companion object {
        const val TAG = "MyGenGemini"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
