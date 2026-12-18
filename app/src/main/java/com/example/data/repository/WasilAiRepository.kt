package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.SenderRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "WasilAiRepository"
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

class WasilAiRepository {

    private fun createGeneralModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemPrompt?.takeIf { it.isNotBlank() }?.let { content { text(it) } }
    )

    private val smartRepliesSchema = Schema.obj(
        properties = mapOf(
            "replies" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 short natural smart reply suggestions matching the conversation language."
            )
        )
    )

    private fun smartReplyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = smartRepliesSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryGeneralModel by lazy {
        createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackGeneralModel by lazy {
        createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primarySmartReplyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = smartReplyConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSmartReplyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = smartReplyConfig(ThinkingLevel.MINIMAL)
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
        primary: GenerativeModel = primaryGeneralModel,
        fallback: GenerativeModel = fallbackGeneralModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamAssistantReply(
        persona: String,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap? = null
    ): Flow<String> = flow {
        val primaryWithPersona = createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW, persona)
        val fallbackWithPersona = createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, persona)

        val history: List<Content> = historyMessages
            .takeLast(12)
            .filter { it.text.isNotBlank() }
            .map { msg ->
                val role = if (msg.parsedSenderRole == SenderRole.AI) "model" else "user"
                content(role) { text(msg.text) }
            }

        val accumulated = StringBuilder()
        runWithFallback(primaryWithPersona, fallbackWithPersona) { model ->
            accumulated.clear()
            if (attachedImage != null) {
                val multimodalPrompt = content {
                    image(attachedImage)
                    text(userPrompt.ifBlank { "حلل هذه الصورة واشرح محتواها باختصار." })
                }
                model.generateContentStream(multimodalPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            } else {
                val chat = model.startChat(history = history)
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("لم يرجع المساعد الذكي أي رد.")
        }
    }

    suspend fun generateSmartReplies(recentMessages: List<ChatMessage>): Result<List<String>> {
        return try {
            val contextLines = recentMessages.takeLast(6).joinToString("\n") {
                "${it.senderName}: ${it.text}"
            }
            val prompt = "Based on this messaging conversation, suggest 3 short, natural, polite smart replies in the same language (Arabic if Arabic, English if English). Conversation:\n$contextLines"
            val jsonString = runWithFallback(primarySmartReplyModel, fallbackSmartReplyModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) return Result.failure(IllegalStateException("Empty smart reply response"))
            val obj = JSONObject(jsonString)
            val arr = obj.getJSONArray("replies")
            val list = (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx).takeIf { it.isNotBlank() }
            }.take(3)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart reply generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun summarizeConversation(messages: List<ChatMessage>, targetLanguage: String = "Arabic"): Result<String> {
        return try {
            val transcript = messages.takeLast(25).joinToString("\n") {
                "${it.senderName}: ${it.text}"
            }
            val prompt = "لخّص هذه المحادثة في نقاط واضحة وموجزة بلغة ($targetLanguage):\n\n$transcript"
            val summary = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (summary.isBlank()) Result.failure(IllegalStateException("Empty summary"))
            else Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Conversation summary failed", e)
            Result.failure(e)
        }
    }

    suspend fun translateMessage(text: String, targetLanguage: String): Result<String> {
        return try {
            val prompt = "Translate the following message naturally to $targetLanguage. Return ONLY the translated text:\n\n$text"
            val translated = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (translated.isBlank()) Result.failure(IllegalStateException("Empty translation"))
            else Result.success(translated.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeModerationText(sampleText: String, blockedKeywords: String): Result<String> {
        return try {
            val prompt = """
                أنت محلل أمان ورقابة لمحرك خادم WasilChat.
                افحص النص التالي بناءً على قواعد السلامة والكلمات المحظورة ($blockedKeywords):
                النص: "$sampleText"
                أعطني تقييماً مختصراً من سطرين: الحالة (آمن / تحذير / محظور) والسبب والتوصية.
            """.trimIndent()
            val verdict = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (verdict.isBlank()) Result.failure(IllegalStateException("Empty moderation result"))
            else Result.success(verdict.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Moderation analysis failed", e)
            Result.failure(e)
        }
    }
}
