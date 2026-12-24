package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "AiConversationRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

class AiConversationRepository {
    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemText) },
    )

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    suspend fun streamCharacterReply(
        character: PhysicsCharacter,
        language: LanguageOption,
        history: List<VoiceTurnMessage>,
        userMessage: String,
        customization: BotCustomization = BotCustomization(),
        onChunk: (String) -> Unit,
    ): String {
        val systemText = buildString {
            append(customization.buildPromptDirectives(character))
            append(" Always reply naturally in ${language.name} (${language.nativeName}). ")
            append("Do not use markdown symbols like # or ** because your reply will be read aloud by a voice synthesizer. ")
            append("Keep sentences crisp and natural to hear.")
        }

        val chatHistory: List<Content> = history.takeLast(12).map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }

        suspend fun runOn(model: GenerativeModel): String {
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            return buffer.toString()
        }

        val primary = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemText)
        val fallback = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemText)

        val reply = try {
            withTimeout(PRIMARY_TIMEOUT_MS) { runOn(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary voice model timed out; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runOn(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary voice model transient failure; falling back", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runOn(fallback) }
        }

        if (reply.isBlank()) {
            throw IllegalStateException("Character returned an empty response.")
        }
        return reply.trim()
    }
}
