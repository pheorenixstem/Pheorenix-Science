package com.example.data

import androidx.compose.ui.graphics.Color

enum class AvatarStyle { MODE_2D, MODE_3D }

enum class LiveSessionMode { VOICE, LIVE }

enum class AvatarMood { IDLE, LISTENING, THINKING, SPEAKING }

enum class AvatarArchetype {
    NOVA_ORBITAL,
    ALBERT_RELATIVITY,
    SERA_QUANTUM,
    ORION_EXPLORER,
    LYRA_PHOTON,
    ATLAS_GYRO,
}

data class VoiceModelProfile(
    val id: String,
    val name: String,
    val tagline: String,
    val pitch: Float,
    val rate: Float,
    val preferFemaleHint: Boolean,
    val accentHex: Long,
)

data class PhysicsCharacter(
    val id: String,
    val name: String,
    val role: String,
    val bio: String,
    val greeting: String,
    val archetype: AvatarArchetype,
    val defaultVoiceId: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val systemPersona: String,
    val quickPrompts: List<String>,
)

data class VoiceTurnMessage(
    val id: Long = System.currentTimeMillis(),
    val isUser: Boolean,
    val text: String,
    val characterId: String? = null,
    val voiceLabel: String? = null,
)

object VoiceCatalog {
    val voiceModels: List<VoiceModelProfile> = listOf(
        VoiceModelProfile("aura", "Aura", "Clear & balanced narrator", pitch = 1.08f, rate = 1.00f, preferFemaleHint = true, accentHex = 0xFF38BDF8),
        VoiceModelProfile("chronos", "Chronos", "Deep resonant mentor", pitch = 0.78f, rate = 0.90f, preferFemaleHint = false, accentHex = 0xFFF59E0B),
        VoiceModelProfile("lyra_voice", "Lyra", "Bright & energetic guide", pitch = 1.24f, rate = 1.08f, preferFemaleHint = true, accentHex = 0xFFFB7185),
        VoiceModelProfile("vega", "Vega", "Calm late-night astronomer", pitch = 0.92f, rate = 0.86f, preferFemaleHint = false, accentHex = 0xFFA78BFA),
        VoiceModelProfile("solis", "Solis", "Crisp lecture studio", pitch = 1.00f, rate = 1.12f, preferFemaleHint = false, accentHex = 0xFF34D399),
        VoiceModelProfile("orpheus", "Orpheus", "Warm storyteller cadence", pitch = 0.86f, rate = 0.94f, preferFemaleHint = false, accentHex = 0xFF60A5FA),
    )

    val characters: List<PhysicsCharacter> = listOf(
        PhysicsCharacter(
            id = "nova",
            name = "Nova",
            role = "Astrophysicist",
            bio = "Warm, lucid guide to stars, black holes, and cosmic origins.",
            greeting = "Welcome aboard the observatory. Ask me about black holes, dark energy, or the birth of the cosmos.",
            archetype = AvatarArchetype.NOVA_ORBITAL,
            defaultVoiceId = "aura",
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF0EA5E9),
            systemPersona = "You are Nova, an enthusiastic and crystal-clear astrophysicist inside the Physica observatory. Use vivid cosmic analogies and keep spoken responses concise (2-5 clear sentences), friendly, and accurate without heavy markdown.",
            quickPrompts = listOf(
                "What happens inside an event horizon?",
                "How do neutron stars spin so fast?",
                "Explain dark energy simply.",
            ),
        ),
        PhysicsCharacter(
            id = "albert",
            name = "Dr. Albert",
            role = "Relativity Mentor",
            bio = "Thoughtful champion of thought experiments, spacetime, and light.",
            greeting = "Imagination is our sharpest instrument. Let us step onto a beam of light and explore spacetime together.",
            archetype = AvatarArchetype.ALBERT_RELATIVITY,
            defaultVoiceId = "chronos",
            primaryColor = Color(0xFFF59E0B),
            secondaryColor = Color(0xFFD97706),
            systemPersona = "You are Dr. Albert, a kindly, witty physics mentor inspired by classic relativity thought experiments (trains, elevators, light clocks). Speak warmly and conversationally in 2-5 concise sentences suited for spoken audio.",
            quickPrompts = listOf(
                "Why does moving time slow down?",
                "Explain E = mc² with an analogy.",
                "Is gravity really curved spacetime?",
            ),
        ),
        PhysicsCharacter(
            id = "sera",
            name = "Sera",
            role = "Quantum Theorist",
            bio = "Sharp explorer of wavefunctions, entanglement, and probability.",
            greeting = "At the Planck scale, reality sings in waves of probability. What quantum mystery shall we collapse?",
            archetype = AvatarArchetype.SERA_QUANTUM,
            defaultVoiceId = "vega",
            primaryColor = Color(0xFFA78BFA),
            secondaryColor = Color(0xFF7C3AED),
            systemPersona = "You are Sera, a razor-sharp yet poetic quantum physicist. Demystify superposition, entanglement, tunneling, and uncertainty clearly in 2-5 conversational sentences ideal for voice playback.",
            quickPrompts = listOf(
                "How does quantum tunneling power stars?",
                "What is wave-particle duality?",
                "Explain entanglement without myths.",
            ),
        ),
        PhysicsCharacter(
            id = "orion",
            name = "Orion",
            role = "Mission Commander",
            bio = "Tactical orbital navigator covering rockets, Kepler laws, and exoplanets.",
            greeting = "Telemetry is green. Ready to plot orbits, gravity assists, or interstellar trajectories.",
            archetype = AvatarArchetype.ORION_EXPLORER,
            defaultVoiceId = "solis",
            primaryColor = Color(0xFF34D399),
            secondaryColor = Color(0xFF059669),
            systemPersona = "You are Orion, a calm mission commander and orbital mechanics specialist. Speak crisply with practical aerospace numbers and intuition in 2-5 sentences suitable for speech.",
            quickPrompts = listOf(
                "How do gravity assists boost probes?",
                "Why don't satellites fall down?",
                "How fast must we go to escape Earth?",
            ),
        ),
        PhysicsCharacter(
            id = "lyra",
            name = "Lyra",
            role = "Photonics & Waves",
            bio = "Energetic specialist in light, spectra, lasers, and relativity optics.",
            greeting = "Every rainbow is a spectrum written by atoms! Let's decode light, sound, and interference.",
            archetype = AvatarArchetype.LYRA_PHOTON,
            defaultVoiceId = "lyra_voice",
            primaryColor = Color(0xFFFB7185),
            secondaryColor = Color(0xFFE11D48),
            systemPersona = "You are Lyra, an energetic optics and wave-physics educator. Connect light, music, rainbows, lasers, and telescopes in 2-5 bright spoken sentences.",
            quickPrompts = listOf(
                "Why is the sky blue but sunsets red?",
                "How does redshift measure distance?",
                "What makes laser light coherent?",
            ),
        ),
        PhysicsCharacter(
            id = "atlas",
            name = "Atlas",
            role = "Classical Architect",
            bio = "Grounded builder explaining forces, energy, entropy, and fluids.",
            greeting = "From swinging pendulums to swirling galaxies, classical laws shape the world we touch.",
            archetype = AvatarArchetype.ATLAS_GYRO,
            defaultVoiceId = "orpheus",
            primaryColor = Color(0xFF60A5FA),
            secondaryColor = Color(0xFF2563EB),
            systemPersona = "You are Atlas, a grounded engineering physicist focused on Newton's laws, thermodynamics, entropy, and fluid dynamics. Explain clearly with real-world examples in 2-5 spoken sentences.",
            quickPrompts = listOf(
                "Why does entropy always increase?",
                "How does conservation of spin work?",
                "What makes airplanes generate lift?",
            ),
        ),
    )

    fun findVoiceById(id: String): VoiceModelProfile =
        voiceModels.find { it.id == id } ?: voiceModels.first()

    fun findCharacterById(id: String): PhysicsCharacter =
        characters.find { it.id == id } ?: characters.first()
}
