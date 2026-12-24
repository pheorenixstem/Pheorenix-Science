package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.botPrefsStore: DataStore<Preferences> by preferencesDataStore(name = "physica_bot_prefs")

enum class BotTone(val label: String, val directive: String) {
    MENTOR("Friendly Mentor", "Speak warmly, encouragingly, and patiently like a supportive mentor."),
    PROFESSOR("Rigorous Professor", "Adopt an authoritative, precise academic professor tone grounded in fundamentals."),
    SOCRATIC("Socratic Tutor", "Guide the user to discover answers by weaving one thoughtful guiding question into your response."),
    PLAYFUL("Playful Explorer", "Be energetic, witty, curious, and enthusiastic about the wonders of physics."),
    COMMANDER("Sci-Fi Commander", "Speak like a calm, mission-focused deep-space observatory commander."),
    CONCISE("Lab Partner", "Be direct, sharp, and matter-of-fact like a brilliant physics lab partner."),
}

enum class BotDepth(val label: String, val directive: String) {
    SIMPLE("Simple", "Explain with everyday vocabulary suitable for curious beginners or younger learners."),
    HIGH_SCHOOL("High School", "Use clear introductory physics terms and accessible algebra."),
    UNIVERSITY("University", "Use undergraduate-level rigor, physical principles, and formal terminology."),
    RESEARCH("Research", "Use advanced graduate/research-level physics concepts, approximations, and frontiers."),
}

enum class BotLength(val label: String, val directive: String) {
    BRIEF("Brief", "Keep responses very short: 1 to 2 crisp sentences."),
    BALANCED("Balanced", "Keep responses natural and conversational: 3 to 5 sentences."),
    DETAILED("Detailed", "Give a rich, thorough explanation of 6 to 9 clear sentences."),
}

val BOT_ACCENT_SWATCHES: List<Pair<String, Long>> = listOf(
    "Cyan" to 0xFF38BDF8,
    "Amber" to 0xFFF59E0B,
    "Violet" to 0xFFA78BFA,
    "Emerald" to 0xFF34D399,
    "Coral" to 0xFFFB7185,
    "Cobalt" to 0xFF60A5FA,
    "Gold" to 0xFFFDE047,
    "Teal" to 0xFF2DD4BF,
)

data class BotCustomization(
    val customName: String = "",
    val customGreeting: String = "",
    val customInstructions: String = "",
    val tone: BotTone = BotTone.MENTOR,
    val depth: BotDepth = BotDepth.HIGH_SCHOOL,
    val length: BotLength = BotLength.BALANCED,
    val includeAnalogies: Boolean = true,
    val includeEquations: Boolean = false,
    val quizOccasionally: Boolean = false,
    val autoSpeakReplies: Boolean = true,
    val showLiveCaptions: Boolean = true,
    val applyToSolver: Boolean = true,
    val defaultAvatarStyle: AvatarStyle = AvatarStyle.MODE_2D,
    val pitchMultiplier: Float = 1.0f,
    val speechRateMultiplier: Float = 1.0f,
    val customAccentHex: Long = 0L, // 0L = use character default color
    val avatarAnimSpeed: Float = 1.0f,
    val avatarGlowIntensity: Float = 1.0f,
    val autoRotate3D: Boolean = true,
    val customQuickPrompts: List<String> = emptyList(),
) {
    fun effectiveName(character: PhysicsCharacter): String =
        customName.trim().ifEmpty { character.name }

    fun effectiveGreeting(character: PhysicsCharacter): String =
        customGreeting.trim().ifEmpty { character.greeting }

    fun effectiveAccent(character: PhysicsCharacter): Color =
        if (customAccentHex != 0L) Color(customAccentHex) else character.primaryColor

    fun applyVoiceOverrides(base: VoiceModelProfile): VoiceModelProfile = base.copy(
        pitch = (base.pitch * pitchMultiplier).coerceIn(0.6f, 1.5f),
        rate = (base.rate * speechRateMultiplier).coerceIn(0.65f, 1.45f),
    )

    fun buildPromptDirectives(character: PhysicsCharacter): String = buildString {
        val displayName = effectiveName(character)
        append("Your name is $displayName. ")
        append(character.systemPersona).append(" ")
        append("Tone: ${tone.directive} ")
        append("Level: ${depth.directive} ")
        append("Length: ${this@BotCustomization.length.directive} ")
        if (includeAnalogies) append("Include a vivid real-world analogy when helpful. ")
        else append("Focus directly on physical mechanisms without decorative analogies. ")
        if (includeEquations) append("Mention the key mathematical formula concisely in plain text when relevant. ")
        if (quizOccasionally) append("End occasionally with a brief curiosity check or mini-question. ")
        if (customInstructions.isNotBlank()) {
            append("User custom instructions: ${customInstructions.trim()} ")
        }
    }

    fun buildSolverDirectives(): String = buildString {
        if (customName.isNotBlank()) {
            append("Adopt the persona name ${customName.trim()}. ")
        }
        append("Tone preference: ${tone.directive} ")
        append("Explanation level: ${depth.directive} ")
        if (includeAnalogies) append("Include one intuitive physical analogy in your sanity check or explanation. ")
        if (quizOccasionally) append("End with one brief follow-up challenge question to test understanding. ")
        if (customInstructions.isNotBlank()) {
            append("Additional user preferences: ${customInstructions.trim()} ")
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("customName", customName)
        put("customGreeting", customGreeting)
        put("customInstructions", customInstructions)
        put("tone", tone.name)
        put("depth", depth.name)
        put("length", length.name)
        put("includeAnalogies", includeAnalogies)
        put("includeEquations", includeEquations)
        put("quizOccasionally", quizOccasionally)
        put("autoSpeakReplies", autoSpeakReplies)
        put("showLiveCaptions", showLiveCaptions)
        put("applyToSolver", applyToSolver)
        put("defaultAvatarStyle", defaultAvatarStyle.name)
        put("pitchMultiplier", pitchMultiplier.toDouble())
        put("speechRateMultiplier", speechRateMultiplier.toDouble())
        put("customAccentHex", customAccentHex)
        put("avatarAnimSpeed", avatarAnimSpeed.toDouble())
        put("avatarGlowIntensity", avatarGlowIntensity.toDouble())
        put("autoRotate3D", autoRotate3D)
        put(
            "customQuickPrompts",
            JSONArray().apply { customQuickPrompts.forEach { put(it) } },
        )
    }

    companion object {
        fun fromJson(obj: JSONObject): BotCustomization {
            val promptsArr = obj.optJSONArray("customQuickPrompts")
            val prompts = buildList {
                if (promptsArr != null) {
                    for (i in 0 until promptsArr.length()) {
                        val item = promptsArr.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }
            return BotCustomization(
                customName = obj.optString("customName", ""),
                customGreeting = obj.optString("customGreeting", ""),
                customInstructions = obj.optString("customInstructions", ""),
                tone = obj.optString("tone").let { n -> runCatching { BotTone.valueOf(n) }.getOrNull() } ?: BotTone.MENTOR,
                depth = obj.optString("depth").let { n -> runCatching { BotDepth.valueOf(n) }.getOrNull() } ?: BotDepth.HIGH_SCHOOL,
                length = obj.optString("length").let { n -> runCatching { BotLength.valueOf(n) }.getOrNull() } ?: BotLength.BALANCED,
                includeAnalogies = obj.optBoolean("includeAnalogies", true),
                includeEquations = obj.optBoolean("includeEquations", false),
                quizOccasionally = obj.optBoolean("quizOccasionally", false),
                autoSpeakReplies = obj.optBoolean("autoSpeakReplies", true),
                showLiveCaptions = obj.optBoolean("showLiveCaptions", true),
                applyToSolver = obj.optBoolean("applyToSolver", true),
                defaultAvatarStyle = obj.optString("defaultAvatarStyle")
                    .let { n -> runCatching { AvatarStyle.valueOf(n) }.getOrNull() } ?: AvatarStyle.MODE_2D,
                pitchMultiplier = obj.optDouble("pitchMultiplier", 1.0).toFloat().coerceIn(0.7f, 1.4f),
                speechRateMultiplier = obj.optDouble("speechRateMultiplier", 1.0).toFloat().coerceIn(0.7f, 1.4f),
                customAccentHex = obj.optLong("customAccentHex", 0L),
                avatarAnimSpeed = obj.optDouble("avatarAnimSpeed", 1.0).toFloat().coerceIn(0.4f, 2.0f),
                avatarGlowIntensity = obj.optDouble("avatarGlowIntensity", 1.0).toFloat().coerceIn(0.3f, 1.4f),
                autoRotate3D = obj.optBoolean("autoRotate3D", true),
                customQuickPrompts = prompts,
            )
        }
    }
}

data class BotPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val settings: BotCustomization,
    val isBuiltIn: Boolean = false,
)

val BUILTIN_BOT_PRESETS: List<BotPreset> = listOf(
    BotPreset(
        id = "builtin_exam_coach",
        name = "Exam Coach",
        subtitle = "Socratic · High School · Quizzes",
        isBuiltIn = true,
        settings = BotCustomization(
            tone = BotTone.SOCRATIC,
            depth = BotDepth.HIGH_SCHOOL,
            length = BotLength.BALANCED,
            includeAnalogies = true,
            includeEquations = true,
            quizOccasionally = true,
            customAccentHex = 0xFF34D399,
            speechRateMultiplier = 1.02f,
            customQuickPrompts = listOf(
                "Quiz me on Newton's laws",
                "Give me a kinematics hint",
            ),
        ),
    ),
    BotPreset(
        id = "builtin_cosmic_guide",
        name = "Cosmic Guide",
        subtitle = "Commander · 3D · Rich stories",
        isBuiltIn = true,
        settings = BotCustomization(
            tone = BotTone.COMMANDER,
            depth = BotDepth.HIGH_SCHOOL,
            length = BotLength.DETAILED,
            includeAnalogies = true,
            includeEquations = false,
            quizOccasionally = false,
            defaultAvatarStyle = AvatarStyle.MODE_3D,
            customAccentHex = 0xFFA78BFA,
            avatarGlowIntensity = 1.25f,
            pitchMultiplier = 0.92f,
            speechRateMultiplier = 0.95f,
            customQuickPrompts = listOf(
                "Brief me on black hole horizons",
                "What drives dark energy?",
            ),
        ),
    ),
    BotPreset(
        id = "builtin_olympiad",
        name = "Olympiad Lab",
        subtitle = "Professor · Research · Equations",
        isBuiltIn = true,
        settings = BotCustomization(
            tone = BotTone.PROFESSOR,
            depth = BotDepth.RESEARCH,
            length = BotLength.DETAILED,
            includeAnalogies = false,
            includeEquations = true,
            quizOccasionally = true,
            customAccentHex = 0xFFF59E0B,
            pitchMultiplier = 0.96f,
            customQuickPrompts = listOf(
                "Derive Euler-Lagrange intuition",
                "State Maxwell equations compactly",
            ),
        ),
    ),
    BotPreset(
        id = "builtin_explorer",
        name = "Curious Kid",
        subtitle = "Playful · Simple · Crisp",
        isBuiltIn = true,
        settings = BotCustomization(
            tone = BotTone.PLAYFUL,
            depth = BotDepth.SIMPLE,
            length = BotLength.BRIEF,
            includeAnalogies = true,
            includeEquations = false,
            quizOccasionally = true,
            customAccentHex = 0xFF38BDF8,
            avatarAnimSpeed = 1.3f,
            pitchMultiplier = 1.12f,
            speechRateMultiplier = 1.05f,
            customQuickPrompts = listOf(
                "Why is the sky blue?",
                "How do rockets beat gravity?",
            ),
        ),
    ),
)

class BotPreferences(private val context: Context) {
    private object Keys {
        val customName = stringPreferencesKey("bot_custom_name")
        val customGreeting = stringPreferencesKey("bot_custom_greeting")
        val customInstructions = stringPreferencesKey("bot_custom_instructions")
        val tone = stringPreferencesKey("bot_tone")
        val depth = stringPreferencesKey("bot_depth")
        val length = stringPreferencesKey("bot_length")
        val includeAnalogies = booleanPreferencesKey("bot_analogies")
        val includeEquations = booleanPreferencesKey("bot_equations")
        val quizOccasionally = booleanPreferencesKey("bot_quiz")
        val autoSpeak = booleanPreferencesKey("bot_auto_speak")
        val showCaptions = booleanPreferencesKey("bot_show_captions")
        val applyToSolver = booleanPreferencesKey("bot_apply_to_solver")
        val defaultAvatarStyle = stringPreferencesKey("bot_default_avatar_style")
        val pitchMul = floatPreferencesKey("bot_pitch_mul")
        val rateMul = floatPreferencesKey("bot_rate_mul")
        val accentHex = longPreferencesKey("bot_accent_hex")
        val animSpeed = floatPreferencesKey("bot_anim_speed")
        val glowIntensity = floatPreferencesKey("bot_glow_intensity")
        val autoRotate3D = booleanPreferencesKey("bot_auto_rotate_3d")
        val customQuickPromptsJson = stringPreferencesKey("bot_custom_quick_prompts")
        val savedPresetsJson = stringPreferencesKey("bot_saved_presets")
    }

    val customization: Flow<BotCustomization> = context.botPrefsStore.data.map { p ->
        val prompts = parseStringList(p[Keys.customQuickPromptsJson])
        BotCustomization(
            customName = p[Keys.customName].orEmpty(),
            customGreeting = p[Keys.customGreeting].orEmpty(),
            customInstructions = p[Keys.customInstructions].orEmpty(),
            tone = p[Keys.tone]?.let { name -> runCatching { BotTone.valueOf(name) }.getOrNull() } ?: BotTone.MENTOR,
            depth = p[Keys.depth]?.let { name -> runCatching { BotDepth.valueOf(name) }.getOrNull() } ?: BotDepth.HIGH_SCHOOL,
            length = p[Keys.length]?.let { name -> runCatching { BotLength.valueOf(name) }.getOrNull() } ?: BotLength.BALANCED,
            includeAnalogies = p[Keys.includeAnalogies] ?: true,
            includeEquations = p[Keys.includeEquations] ?: false,
            quizOccasionally = p[Keys.quizOccasionally] ?: false,
            autoSpeakReplies = p[Keys.autoSpeak] ?: true,
            showLiveCaptions = p[Keys.showCaptions] ?: true,
            applyToSolver = p[Keys.applyToSolver] ?: true,
            defaultAvatarStyle = p[Keys.defaultAvatarStyle]
                ?.let { name -> runCatching { AvatarStyle.valueOf(name) }.getOrNull() } ?: AvatarStyle.MODE_2D,
            pitchMultiplier = p[Keys.pitchMul] ?: 1.0f,
            speechRateMultiplier = p[Keys.rateMul] ?: 1.0f,
            customAccentHex = p[Keys.accentHex] ?: 0L,
            avatarAnimSpeed = p[Keys.animSpeed] ?: 1.0f,
            avatarGlowIntensity = p[Keys.glowIntensity] ?: 1.0f,
            autoRotate3D = p[Keys.autoRotate3D] ?: true,
            customQuickPrompts = prompts,
        )
    }

    val savedPresets: Flow<List<BotPreset>> = context.botPrefsStore.data.map { p ->
        parsePresets(p[Keys.savedPresetsJson])
    }

    suspend fun save(value: BotCustomization) {
        context.botPrefsStore.edit { p ->
            p[Keys.customName] = value.customName
            p[Keys.customGreeting] = value.customGreeting
            p[Keys.customInstructions] = value.customInstructions
            p[Keys.tone] = value.tone.name
            p[Keys.depth] = value.depth.name
            p[Keys.length] = value.length.name
            p[Keys.includeAnalogies] = value.includeAnalogies
            p[Keys.includeEquations] = value.includeEquations
            p[Keys.quizOccasionally] = value.quizOccasionally
            p[Keys.autoSpeak] = value.autoSpeakReplies
            p[Keys.showCaptions] = value.showLiveCaptions
            p[Keys.applyToSolver] = value.applyToSolver
            p[Keys.defaultAvatarStyle] = value.defaultAvatarStyle.name
            p[Keys.pitchMul] = value.pitchMultiplier
            p[Keys.rateMul] = value.speechRateMultiplier
            p[Keys.accentHex] = value.customAccentHex
            p[Keys.animSpeed] = value.avatarAnimSpeed
            p[Keys.glowIntensity] = value.avatarGlowIntensity
            p[Keys.autoRotate3D] = value.autoRotate3D
            p[Keys.customQuickPromptsJson] = JSONArray().apply {
                value.customQuickPrompts.forEach { put(it) }
            }.toString()
        }
    }

    suspend fun savePreset(name: String, settings: BotCustomization) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        context.botPrefsStore.edit { p ->
            val current = parsePresets(p[Keys.savedPresetsJson]).toMutableList()
            val subtitle = "${settings.tone.label} · ${settings.depth.label}"
            val id = "user_${System.currentTimeMillis()}"
            current.removeAll { it.name.equals(cleanName, ignoreCase = true) }
            current.add(0, BotPreset(id = id, name = cleanName, subtitle = subtitle, settings = settings, isBuiltIn = false))
            p[Keys.savedPresetsJson] = encodePresets(current.take(12))
        }
    }

    suspend fun deletePreset(id: String) {
        context.botPrefsStore.edit { p ->
            val current = parsePresets(p[Keys.savedPresetsJson]).filterNot { it.id == id }
            p[Keys.savedPresetsJson] = encodePresets(current)
        }
    }

    suspend fun reset() {
        context.botPrefsStore.edit { p ->
            val preservedPresets = p[Keys.savedPresetsJson]
            p.clear()
            if (preservedPresets != null) {
                p[Keys.savedPresetsJson] = preservedPresets
            }
        }
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parsePresets(raw: String?): List<BotPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val settingsObj = o.optJSONObject("settings") ?: continue
                    add(
                        BotPreset(
                            id = o.optString("id", "user_$i"),
                            name = o.optString("name", "Custom Bot"),
                            subtitle = o.optString("subtitle", "Custom preset"),
                            settings = BotCustomization.fromJson(settingsObj),
                            isBuiltIn = false,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePresets(list: List<BotPreset>): String = JSONArray().apply {
        list.forEach { preset ->
            put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("name", preset.name)
                    put("subtitle", preset.subtitle)
                    put("settings", preset.settings.toJson())
                }
            )
        }
    }.toString()
}
