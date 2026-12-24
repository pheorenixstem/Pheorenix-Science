package com.example.data

import android.util.Log
import com.example.BuildConfig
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
import java.util.concurrent.TimeUnit

private const val TAG = "DeepSeekRepository"
private const val DEEPSEEK_ENDPOINT = "https://api.deepseek.com/chat/completions"
private const val PLACEHOLDER_KEY = "MY_DEEPSEEK_API_KEY"

enum class DeepSeekModel(val modelId: String, val label: String, val subtitle: String) {
    V4_PRO("deepseek-v4-pro", "V4 Pro", "Deepest reasoning"),
    FLASH("deepseek-flash", "V4.1 Flash", "Fast reasoning"),
    REASONER("deepseek-reasoner", "Reasoner", "Dedicated CoT"),
}

sealed interface ProblemSolverUiState {
    data object Idle : ProblemSolverUiState
    data object MissingApiKey : ProblemSolverUiState
    data class Streaming(
        val reasoning: String,
        val solution: String,
        val modelLabel: String,
    ) : ProblemSolverUiState
    data class Success(
        val reasoning: String,
        val solution: String,
        val modelLabel: String,
        val durationSeconds: Double,
    ) : ProblemSolverUiState
    data class Error(val message: String) : ProblemSolverUiState
}

data class SolvedProblemRecord(
    val id: Long = System.currentTimeMillis(),
    val problem: String,
    val modelLabel: String,
    val languageName: String,
    val reasoning: String,
    val solution: String,
    val durationSeconds: Double,
)

class DeepSeekRepository {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.DEEPSEEK_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    suspend fun streamSolveProblem(
        problem: String,
        model: DeepSeekModel,
        targetLanguage: LanguageOption,
        botCustomization: BotCustomization? = null,
        onUpdate: (reasoning: String, solution: String) -> Unit,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.DEEPSEEK_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            throw MissingDeepSeekKeyException()
        }

        val systemInstruction = buildString {
            append("You are an elite theoretical physicist, astrophysicist, and mathematical problem solver. ")
            append("Solve the user's complex physics or cosmology problem with complete mathematical rigor. ")
            if (botCustomization != null && botCustomization.applyToSolver) {
                append(botCustomization.buildSolverDirectives())
            }
            append("Respond in ${targetLanguage.name} (${targetLanguage.nativeName}) while preserving exact mathematical symbols, units, and equations. ")
            append("Structure your final answer cleanly with plain text headings: Given & Assumptions, Governing Equations, Step-by-Step Derivation, Numerical / Symbolic Result, and Physical Sanity Check. ")
            append("Avoid raw markdown hash headers or unnecessary asterisks around prose.")
        }

        val payload = JSONObject().apply {
            put("model", model.modelId)
            put("stream", true)
            put("max_tokens", 8192)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemInstruction))
                    put(JSONObject().put("role", "user").put("content", problem.trim()))
                },
            )
            // Explicitly enable thinking mode for V4 unified models that support toggling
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
        val solutionBuffer = StringBuilder()

        val call = client.newCall(request)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty()
                    val detail = parseApiErrorMessage(errBody)
                    val friendly = when (response.code) {
                        401 -> "DeepSeek API key was rejected (HTTP 401). Please verify DEEPSEEK_API_KEY in the Secrets panel."
                        402 -> "Insufficient DeepSeek API balance (HTTP 402). Check billing on your DeepSeek account."
                        429 -> "DeepSeek rate limit reached (HTTP 429). Please retry shortly."
                        else -> "DeepSeek request failed (HTTP ${response.code})${if (detail.isNotBlank()) ": $detail" else "."}"
                    }
                    Log.e(TAG, "DeepSeek HTTP ${response.code}: $errBody")
                    throw IOException(friendly)
                }

                val body = response.body ?: throw IOException("Empty response body from DeepSeek.")
                body.charStream().buffered().use { reader ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val line = reader.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]" || data.isEmpty()) break

                        val chunkJson = runCatching { JSONObject(data) }.getOrNull() ?: continue
                        val choices = chunkJson.optJSONArray("choices") ?: continue
                        if (choices.length() == 0) continue
                        val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: continue

                        val rDelta = if (delta.isNull("reasoning_content")) "" else delta.optString("reasoning_content", "")
                        val cDelta = if (delta.isNull("content")) "" else delta.optString("content", "")

                        if (rDelta.isNotEmpty() || cDelta.isNotEmpty()) {
                            reasoningBuffer.append(rDelta)
                            solutionBuffer.append(cDelta)
                            onUpdate(reasoningBuffer.toString(), solutionBuffer.toString())
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        }

        val finalReasoning = reasoningBuffer.toString().trim()
        val finalSolution = solutionBuffer.toString().trim()
        if (finalSolution.isEmpty() && finalReasoning.isEmpty()) {
            throw IOException("DeepSeek returned an empty response. Please try again.")
        }
        finalReasoning to finalSolution
    }

    private fun parseApiErrorMessage(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching {
            val obj = JSONObject(raw)
            obj.optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
    }
}

class MissingDeepSeekKeyException : IllegalStateException(
    "Add your DEEPSEEK_API_KEY in the AI Studio Secrets panel to enable DeepSeek complex problem solving."
)

val SAMPLE_COMPLEX_PROBLEMS = listOf(
    "Relativistic Twin Paradox" to
        "A spacecraft travels from Earth to a star 12 light-years away at 0.80c and returns immediately at 0.80c. Derive exact elapsed time for Earth and the traveler, calculate the Lorentz factor, and explain how the acceleration turnaround resolves the apparent symmetry.",
    "Black Hole Tidal Forces" to
        "Compare the Newtonian tidal acceleration across a 1.8 m astronaut at the event horizon of a 10 M☉ stellar black hole versus a 4.3×10⁶ M☉ supermassive black hole like Sagittarius A*. Which horizon can be crossed intact?",
    "Quantum Potential Well" to
        "An electron is trapped in a 1D infinite square well of width L = 0.5 nm. Derive the energy eigenvalues, compute the wavelength of the photon emitted in the n=3 to n=1 transition, and identify its electromagnetic spectrum band.",
    "Orbital Hohmann Transfer" to
        "Calculate the total Δv and transfer flight duration for a Hohmann transfer ellipse from a circular 400 km low Earth orbit to geostationary orbit (42,164 km orbital radius). Show every orbital velocity step.",
    "Hawking Evaporation Time" to
        "Using Hawking temperature T_H = ℏc³/(8πGMk_B) and Stefan-Boltzmann power loss, derive the differential equation for black hole evaporation lifetime and estimate the lifetime of a 1-billion-kg primordial black hole.",
)
