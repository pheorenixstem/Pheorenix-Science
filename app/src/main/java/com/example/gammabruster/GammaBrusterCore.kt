package com.example.gammabruster

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.BuildConfig
import com.example.data.DeepSeekModel
import com.example.data.MissingDeepSeekKeyException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "GammaBruster"
private const val DEEPSEEK_ENDPOINT = "https://api.deepseek.com/chat/completions"
private const val PLACEHOLDER_KEY = "MY_DEEPSEEK_API_KEY"

/**
 * Drop-in configuration for embedding Gamma Bruster into any Jetpack Compose application.
 */
@Immutable
data class GammaBrusterConfig(
    val botName: String = "Gamma Bruster",
    val tagline: String = "DeepSeek Engine · Embeddable AI",
    val systemPrompt: String = "You are Gamma Bruster, a sharp, accurate, and concise AI assistant powered by the DeepSeek Engine. Help users clearly, rigorously, and directly without filler or raw markdown hashtags.",
    val defaultModel: DeepSeekModel = DeepSeekModel.FLASH,
    val accentColor: Color = Color(0xFF38BDF8),
    val secondaryAccent: Color = Color(0xFFA78BFA),
    val starterPrompts: List<String> = listOf(
        "Explain this topic with key equations",
        "Walk me through a worked example",
        "Summarize the core scientific concepts",
    ),
    val hostContextLabel: String? = null,
    val hostContextText: String? = null,
    val languageName: String = "English",
    val enableIntegrationGuide: Boolean = true,
)

enum class GammaMessageRole { USER, ASSISTANT }

@Immutable
data class GammaChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: GammaMessageRole,
    val content: String,
    val reasoning: String = "",
    val modelLabel: String = "",
    val attachments: List<GammaAttachment> = emptyList(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
)

/**
 * Host-app-agnostic streaming chat engine interface for Gamma Bruster.
 * Swap implementations or use [DeepSeekGammaBrusterEngine] out of the box.
 */
interface GammaBrusterEngine {
    fun isConfigured(): Boolean
    suspend fun streamChat(
        history: List<GammaChatMessage>,
        config: GammaBrusterConfig,
        model: DeepSeekModel,
        pinnedAttachments: List<GammaAttachment> = emptyList(),
        onUpdate: (reasoning: String, content: String) -> Unit,
    ): Pair<String, String>
}

/**
 * Production DeepSeek Engine implementation using OkHttp Server-Sent Events (SSE).
 * Reads `BuildConfig.DEEPSEEK_API_KEY` injected via the AI Studio Secrets panel.
 */
class DeepSeekGammaBrusterEngine(
    private val apiKeyProvider: () -> String = { BuildConfig.DEEPSEEK_API_KEY },
) : GammaBrusterEngine {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    override fun isConfigured(): Boolean {
        val key = apiKeyProvider().trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    override suspend fun streamChat(
        history: List<GammaChatMessage>,
        config: GammaBrusterConfig,
        model: DeepSeekModel,
        pinnedAttachments: List<GammaAttachment>,
        onUpdate: (reasoning: String, content: String) -> Unit,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            throw MissingDeepSeekKeyException()
        }

        val systemText = buildString {
            append(config.systemPrompt.trim())
            append("\nRespond in ${config.languageName} while preserving mathematical symbols, equations, and SI units accurately.")
            if (!config.hostContextText.isNullOrBlank()) {
                append("\n\nActive host app context")
                if (!config.hostContextLabel.isNullOrBlank()) {
                    append(" (${config.hostContextLabel})")
                }
                append(":\n")
                append(config.hostContextText.take(2400))
            }
            if (pinnedAttachments.isNotEmpty()) {
                append("\n\nPinned reference files:\n")
                pinnedAttachments.take(4).forEach { att ->
                    append(att.toPromptBlock())
                    append("\n")
                }
            }
        }

        val messagesArray = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemText))
            history
                .filter { !it.isError && (it.content.isNotBlank() || it.attachments.isNotEmpty()) }
                .takeLast(14)
                .forEach { msg ->
                    val role = if (msg.role == GammaMessageRole.USER) "user" else "assistant"
                    val enrichedContent = if (msg.role == GammaMessageRole.USER && msg.attachments.isNotEmpty()) {
                        buildString {
                            msg.attachments.take(5).forEach { att ->
                                append(att.toPromptBlock())
                                append("\n\n")
                            }
                            append(msg.content.ifBlank { "Analyze the attached file(s)." })
                        }
                    } else {
                        msg.content
                    }
                    put(JSONObject().put("role", role).put("content", enrichedContent))
                }
        }

        val payload = JSONObject().apply {
            put("model", model.modelId)
            put("stream", true)
            put("max_tokens", 4096)
            put("messages", messagesArray)
            if (model == DeepSeekModel.V4_PRO || model == DeepSeekModel.FLASH) {
                put("thinking", JSONObject().put("type", "enabled"))
            }
        }

        val request = Request.Builder()
            .url(DEEPSEEK_ENDPOINT)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val reasoningBuffer = StringBuilder()
        val contentBuffer = StringBuilder()
        val call = client.newCall(request)

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty()
                    val detail = parseApiError(errBody)
                    val friendly = when (response.code) {
                        401 -> "DeepSeek API key rejected (HTTP 401). Verify DEEPSEEK_API_KEY in the Secrets panel."
                        402 -> "Insufficient DeepSeek API balance (HTTP 402). Check your DeepSeek billing."
                        429 -> "DeepSeek rate limit reached (HTTP 429). Please retry in a moment."
                        else -> "DeepSeek request failed (HTTP ${response.code})${if (detail.isNotBlank()) ": $detail" else "."}"
                    }
                    Log.e(TAG, "Gamma Bruster HTTP ${response.code}: $errBody")
                    throw IOException(friendly)
                }

                val body = response.body ?: throw IOException("Empty response body from DeepSeek Engine.")
                body.charStream().buffered().use { reader ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]" || data.isEmpty()) break

                        val chunk = runCatching { JSONObject(data) }.getOrNull() ?: continue
                        val choices = chunk.optJSONArray("choices") ?: continue
                        if (choices.length() == 0) continue
                        val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: continue

                        val rDelta = if (delta.isNull("reasoning_content")) "" else delta.optString("reasoning_content", "")
                        val cDelta = if (delta.isNull("content")) "" else delta.optString("content", "")

                        if (rDelta.isNotEmpty() || cDelta.isNotEmpty()) {
                            reasoningBuffer.append(rDelta)
                            contentBuffer.append(cDelta)
                            onUpdate(reasoningBuffer.toString(), contentBuffer.toString())
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        }

        val finalReasoning = reasoningBuffer.toString().trim()
        val finalContent = contentBuffer.toString().trim()
        if (finalContent.isEmpty() && finalReasoning.isEmpty()) {
            throw IOException("DeepSeek Engine returned an empty response.")
        }
        finalReasoning to finalContent
    }

    private fun parseApiError(raw: String): String = runCatching {
        JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
    }.getOrDefault("")
}

/** Formats the Gamma Bruster conversation into a clean plain-text transcript for sharing/exporting. */
fun formatGammaTranscript(config: GammaBrusterConfig, messages: List<GammaChatMessage>): String = buildString {
    appendLine("${config.botName} — DeepSeek Engine Transcript")
    if (!config.hostContextLabel.isNullOrBlank()) {
        appendLine("Context: ${config.hostContextLabel}")
    }
    appendLine("----------------------------------------")
    messages.filter { !it.isError }.forEach { msg ->
        val speaker = if (msg.role == GammaMessageRole.USER) "You" else "${config.botName} (${msg.modelLabel})"
        appendLine("\n[$speaker]")
        if (msg.attachments.isNotEmpty()) {
            appendLine("Attachments: ${msg.attachments.joinToString(", ") { "${it.displayName} (${it.source.shortLabel})" }}")
        }
        appendLine(msg.content)
    }
}
