package com.example.data

import androidx.annotation.DrawableRes

enum class PhysicsDomain(
    val label: String,
    val shortLabel: String,
    val defaultRegimeOfValidity: String,
) {
    CLASSICAL(
        "Classical Mechanics",
        "Classical",
        "Non-relativistic speeds (v ≪ c), macroscopic action (S ≫ ℏ), and weak gravitational potential (|Φ|/c² ≪ 1).",
    ),
    RELATIVITY(
        "Relativity & Gravity",
        "Relativity",
        "Continuous spacetime manifold above the Planck scale (ℓ_P ≈ 1.616 × 10⁻³⁵ m, t_P ≈ 5.391 × 10⁻⁴⁴ s); quantum-gravity corrections negligible.",
    ),
    QUANTUM(
        "Quantum Mechanics",
        "Quantum",
        "Microscopic and mesoscopic regimes where system action is comparable to ℏ (≈ 1.055 × 10⁻³⁴ J·s); relativistic or QFT formulation required at high energies (E ≳ mc²).",
    ),
    THERMODYNAMICS(
        "Thermodynamics",
        "Thermo",
        "Macroscopic equilibrium or near-equilibrium ensembles with large particle number (N ≫ 1) obeying statistical averaging.",
    ),
    ELECTROMAGNETISM(
        "Electromagnetism",
        "EM",
        "Macroscopic classical field regime with high photon occupation number; quantum electrodynamics (QED) governs single-photon and strong-field (E ≳ E_S) limits.",
    ),
    WAVES_OPTICS(
        "Waves & Optics",
        "Waves",
        "Linear superposition regime with small relative amplitude perturbations inside homogeneous or piecewise-smooth media.",
    ),
    FLUID_NUCLEAR(
        "Fluid & Nuclear",
        "Nuclear",
        "Continuum regime (Knudsen number Kn ≪ 1) for hydrodynamics; independent subatomic/nuclear regimes for decay kinetics.",
    ),
}

enum class EntryKind(val label: String) {
    LAW("Law"),
    THEORY("Theory"),
    PRINCIPLE("Principle"),
    EQUATION("Equation"),
}

enum class SimType(val title: String, val shortTitle: String) {
    ORBITS("Keplerian Orbits", "Orbits"),
    SPACETIME("Spacetime Well", "Spacetime"),
    QUANTUM_ORBITAL("Atomic Orbital", "Quantum"),
    EM_WAVE("EM Wave", "EM Wave"),
    BLACK_HOLE("Black Hole Disk", "Black Hole"),
}

data class VariableDesc(
    val symbol: String,
    val meaning: String,
    val unit: String,
)

data class PhysicsEntry(
    val id: String,
    val title: String,
    val kind: EntryKind,
    val domain: PhysicsDomain,
    val formula: String,
    val secondaryFormula: String? = null,
    val author: String,
    val year: String,
    val summary: String,
    val explanation: String,
    val derivationNote: String,
    val variables: List<VariableDesc>,
    val realWorldExample: String,
    val domainOfValidity: String = domain.defaultRegimeOfValidity,
    val calculatorExpr: String? = null,
    val solverId: String? = null,
    val relatedSim: SimType? = null,
)

enum class CosmosCategory(val label: String) {
    COMPACT_OBJECTS("Compact Objects"),
    EXPLOSIONS("High-Energy Events"),
    COSMOLOGY("Origin & Structure"),
    GRAVITY_OPTICS("Relativity in Space"),
    STELLAR("Stellar & Planetary"),
    THEORETICAL("Theoretical Frontiers"),
}

data class CosmicPhenomenon(
    val id: String,
    val title: String,
    val category: CosmosCategory,
    @DrawableRes val imageRes: Int,
    val scaleLabel: String,
    val keyEquation: String,
    val summary: String,
    val theoreticalCause: String,
    val mechanismSteps: List<String>,
    val observationalEvidence: String,
    val openQuestions: String,
    val relatedSim: SimType? = null,
    val solverId: String? = null,
)

data class LanguageOption(
    val code: String,
    val name: String,
    val nativeName: String,
)

val PRESET_LANGUAGES = listOf(
    LanguageOption("en", "English", "English"),
    LanguageOption("es", "Spanish", "Español"),
    LanguageOption("fr", "French", "Français"),
    LanguageOption("de", "German", "Deutsch"),
    LanguageOption("zh", "Chinese (Simplified)", "简体中文"),
    LanguageOption("ja", "Japanese", "日本語"),
    LanguageOption("ko", "Korean", "한국어"),
    LanguageOption("ar", "Arabic", "العربية"),
    LanguageOption("hi", "Hindi", "हिन्दी"),
    LanguageOption("pt", "Portuguese", "Português"),
    LanguageOption("ru", "Russian", "Русский"),
    LanguageOption("it", "Italian", "Italiano"),
    LanguageOption("id", "Indonesian", "Bahasa Indonesia"),
    LanguageOption("tr", "Turkish", "Türkçe"),
    LanguageOption("bn", "Bengali", "বাংলা"),
    LanguageOption("sw", "Swahili", "Kiswahili"),
)

sealed interface TranslationUiState {
    data object Idle : TranslationUiState
    data object Loading : TranslationUiState
    data class Streaming(val text: String, val languageName: String) : TranslationUiState
    data class Success(
        val text: String,
        val languageName: String,
        val fromCache: Boolean = false,
    ) : TranslationUiState
    data class Error(val message: String) : TranslationUiState
}
