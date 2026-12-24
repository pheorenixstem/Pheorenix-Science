package com.example.data

import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

data class SolverInputDef(
    val key: String,
    val symbol: String,
    val label: String,
    val unit: String,
    val defaultValue: String,
)

data class FormulaSolverItem(
    val id: String,
    val title: String,
    val formulaDisplay: String,
    val resultSymbol: String,
    val resultUnit: String,
    val inputs: List<SolverInputDef>,
    val solve: (Map<String, Double>) -> Pair<Double, String>,
)

object FormulaSolverCatalog {
    const val C = 2.99792458e8          // m/s
    const val G = 6.67430e-11           // N·m²/kg²
    const val H = 6.62607015e-34        // J·s
    const val K_B = 1.380649e-23        // J/K
    const val K_E = 8.9875517923e9      // N·m²/C²
    const val R_GAS = 8.314462618       // J/(mol·K)
    const val SIGMA = 5.670374419e-8    // W/(m²·K⁴)

    val solvers: List<FormulaSolverItem> = listOf(
        FormulaSolverItem(
            id = "emc2",
            title = "Einstein Mass–Energy",
            formulaDisplay = "E = m · c²",
            resultSymbol = "E",
            resultUnit = "J",
            inputs = listOf(
                SolverInputDef("m", "m", "Rest mass", "kg", "1.0"),
            ),
            solve = { v ->
                val m = v["m"] ?: 0.0
                val e = m * C * C
                e to "E = $m × (2.998×10⁸)²"
            },
        ),
        FormulaSolverItem(
            id = "lorentz_factor",
            title = "Lorentz Factor (Relativity)",
            formulaDisplay = "γ = 1 / √(1 − v²/c²)",
            resultSymbol = "γ",
            resultUnit = "× time dilation",
            inputs = listOf(
                SolverInputDef("beta", "v/c", "Speed fraction of light (0 to <1)", "c", "0.866"),
            ),
            solve = { v ->
                val b = (v["beta"] ?: 0.0)
                require(b >= 0.0 && b < 1.0) { "v/c must be between 0 and < 1" }
                val g = 1.0 / sqrt(1.0 - b * b)
                g to "γ = 1 / √(1 − ${b}²)"
            },
        ),
        FormulaSolverItem(
            id = "schwarzschild_radius",
            title = "Schwarzschild Event Horizon",
            formulaDisplay = "r_s = 2·G·M / c²",
            resultSymbol = "r_s",
            resultUnit = "m",
            inputs = listOf(
                SolverInputDef("M", "M", "Object mass (Sun = 1.989e30)", "kg", "1.989e30"),
            ),
            solve = { v ->
                val m = v["M"] ?: 0.0
                val rs = 2.0 * G * m / (C * C)
                rs to "r_s = 2 × 6.674×10⁻¹¹ × $m / c²"
            },
        ),
        FormulaSolverItem(
            id = "gravity_force",
            title = "Universal Gravitation",
            formulaDisplay = "F = G·m₁·m₂ / r²",
            resultSymbol = "F",
            resultUnit = "N",
            inputs = listOf(
                SolverInputDef("m1", "m₁", "Mass 1 (Earth = 5.972e24)", "kg", "5.972e24"),
                SolverInputDef("m2", "m₂", "Mass 2", "kg", "100"),
                SolverInputDef("r", "r", "Center distance (Earth R = 6.371e6)", "m", "6.371e6"),
            ),
            solve = { v ->
                val m1 = v["m1"] ?: 0.0
                val m2 = v["m2"] ?: 0.0
                val r = v["r"] ?: 0.0
                require(r > 0.0) { "Distance r must be > 0" }
                val f = G * m1 * m2 / (r * r)
                f to "F = G × $m1 × $m2 / ($r)²"
            },
        ),
        FormulaSolverItem(
            id = "newton_force",
            title = "Newton's Second Law",
            formulaDisplay = "F = m · a",
            resultSymbol = "F",
            resultUnit = "N",
            inputs = listOf(
                SolverInputDef("m", "m", "Mass", "kg", "75"),
                SolverInputDef("a", "a", "Acceleration", "m/s²", "9.81"),
            ),
            solve = { v ->
                val m = v["m"] ?: 0.0
                val a = v["a"] ?: 0.0
                (m * a) to "F = $m × $a"
            },
        ),
        FormulaSolverItem(
            id = "kinetic_energy",
            title = "Kinetic Energy",
            formulaDisplay = "K = ½ · m · v²",
            resultSymbol = "K",
            resultUnit = "J",
            inputs = listOf(
                SolverInputDef("m", "m", "Mass", "kg", "1500"),
                SolverInputDef("v", "v", "Velocity", "m/s", "27.8"),
            ),
            solve = { v ->
                val m = v["m"] ?: 0.0
                val vel = v["v"] ?: 0.0
                (0.5 * m * vel * vel) to "K = 0.5 × $m × ($vel)²"
            },
        ),
        FormulaSolverItem(
            id = "kepler_period",
            title = "Kepler's Third Law (Period)",
            formulaDisplay = "T = 2π·√(a³ / G·M)",
            resultSymbol = "T",
            resultUnit = "s",
            inputs = listOf(
                SolverInputDef("a", "a", "Semi-major axis (1 AU = 1.496e11)", "m", "1.496e11"),
                SolverInputDef("M", "M", "Central mass (Sun = 1.989e30)", "kg", "1.989e30"),
            ),
            solve = { v ->
                val a = v["a"] ?: 0.0
                val m = v["M"] ?: 0.0
                require(a > 0.0 && m > 0.0) { "a and M must be > 0" }
                val t = 2.0 * PI * sqrt(a.pow(3) / (G * m))
                val days = t / 86400.0
                t to "T = 2π√(a³/GM) ≈ ${"%.2f".format(days)} days"
            },
        ),
        FormulaSolverItem(
            id = "de_broglie_wave",
            title = "De Broglie Wavelength",
            formulaDisplay = "λ = h / (m · v)",
            resultSymbol = "λ",
            resultUnit = "m",
            inputs = listOf(
                SolverInputDef("m", "m", "Mass (electron = 9.109e-31)", "kg", "9.109e-31"),
                SolverInputDef("v", "v", "Velocity", "m/s", "2.19e6"),
            ),
            solve = { v ->
                val m = v["m"] ?: 0.0
                val vel = v["v"] ?: 0.0
                require(m * vel != 0.0) { "Mass × velocity cannot be 0" }
                (H / (m * vel)) to "λ = 6.626×10⁻³⁴ / ($m × $vel)"
            },
        ),
        FormulaSolverItem(
            id = "photon_energy",
            title = "Planck Photon Energy",
            formulaDisplay = "E = h · c / λ",
            resultSymbol = "E",
            resultUnit = "J",
            inputs = listOf(
                SolverInputDef("lambda", "λ", "Wavelength (green = 532e-9)", "m", "532e-9"),
            ),
            solve = { v ->
                val lam = v["lambda"] ?: 0.0
                require(lam > 0.0) { "Wavelength must be > 0" }
                val e = H * C / lam
                val ev = e / 1.602176634e-19
                e to "E = hc/λ ≈ ${"%.3f".format(ev)} eV"
            },
        ),
        FormulaSolverItem(
            id = "coulomb_force",
            title = "Coulomb Electrostatic Force",
            formulaDisplay = "F = k_e·|q₁·q₂| / r²",
            resultSymbol = "F",
            resultUnit = "N",
            inputs = listOf(
                SolverInputDef("q1", "q₁", "Charge 1", "C", "1.602e-19"),
                SolverInputDef("q2", "q₂", "Charge 2", "C", "1.602e-19"),
                SolverInputDef("r", "r", "Distance", "m", "5.29e-11"),
            ),
            solve = { v ->
                val q1 = kotlin.math.abs(v["q1"] ?: 0.0)
                val q2 = kotlin.math.abs(v["q2"] ?: 0.0)
                val r = v["r"] ?: 0.0
                require(r > 0.0) { "Distance r must be > 0" }
                (K_E * q1 * q2 / (r * r)) to "F = k_e × $q1 × $q2 / ($r)²"
            },
        ),
        FormulaSolverItem(
            id = "ideal_gas",
            title = "Ideal Gas Pressure",
            formulaDisplay = "P = n · R · T / V",
            resultSymbol = "P",
            resultUnit = "Pa",
            inputs = listOf(
                SolverInputDef("n", "n", "Amount of gas", "mol", "1.0"),
                SolverInputDef("T", "T", "Temperature", "K", "298.15"),
                SolverInputDef("V", "V", "Volume", "m³", "0.0245"),
            ),
            solve = { v ->
                val n = v["n"] ?: 0.0
                val t = v["T"] ?: 0.0
                val vol = v["V"] ?: 0.0
                require(vol > 0.0) { "Volume must be > 0" }
                (n * R_GAS * t / vol) to "P = $n × 8.314 × $t / $vol"
            },
        ),
        FormulaSolverItem(
            id = "stefan_flux",
            title = "Stefan–Boltzmann Luminosity",
            formulaDisplay = "L = 4πR² · σ · T⁴",
            resultSymbol = "L",
            resultUnit = "W",
            inputs = listOf(
                SolverInputDef("R", "R", "Star radius (Sun = 6.96e8)", "m", "6.96e8"),
                SolverInputDef("T", "T", "Surface temp (Sun = 5778)", "K", "5778"),
            ),
            solve = { v ->
                val r = v["R"] ?: 0.0
                val t = v["T"] ?: 0.0
                val l = 4.0 * PI * r * r * SIGMA * t.pow(4)
                l to "L = 4π($r)² × σ × ($t)⁴"
            },
        ),
        FormulaSolverItem(
            id = "hubble_law",
            title = "Hubble Recession Velocity",
            formulaDisplay = "v = H₀ · d",
            resultSymbol = "v",
            resultUnit = "km/s",
            inputs = listOf(
                SolverInputDef("H0", "H₀", "Hubble constant", "km/s/Mpc", "70"),
                SolverInputDef("d", "d", "Distance", "Mpc", "100"),
            ),
            solve = { v ->
                val h0 = v["H0"] ?: 0.0
                val d = v["d"] ?: 0.0
                (h0 * d) to "v = $h0 × $d"
            },
        ),
        FormulaSolverItem(
            id = "pendulum_period",
            title = "Simple Pendulum Period",
            formulaDisplay = "T = 2π · √(L / g)",
            resultSymbol = "T",
            resultUnit = "s",
            inputs = listOf(
                SolverInputDef("L", "L", "String length", "m", "1.0"),
                SolverInputDef("g", "g", "Gravity", "m/s²", "9.81"),
            ),
            solve = { v ->
                val l = v["L"] ?: 0.0
                val g = v["g"] ?: 0.0
                require(l >= 0.0 && g > 0.0) { "L must be ≥ 0 and g > 0" }
                (2.0 * PI * sqrt(l / g)) to "T = 2π√($l / $g)"
            },
        ),
        FormulaSolverItem(
            id = "ohms_power",
            title = "Ohm's Law & Power",
            formulaDisplay = "P = V² / R",
            resultSymbol = "P",
            resultUnit = "W",
            inputs = listOf(
                SolverInputDef("V", "V", "Voltage", "V", "12"),
                SolverInputDef("R", "R", "Resistance", "Ω", "4"),
            ),
            solve = { v ->
                val volt = v["V"] ?: 0.0
                val r = v["R"] ?: 0.0
                require(r > 0.0) { "Resistance must be > 0" }
                val p = (volt * volt) / r
                p to "I = ${"%.3f".format(volt / r)} A · P = V²/R"
            },
        ),
        FormulaSolverItem(
            id = "wave_speed",
            title = "Wave Speed Relation",
            formulaDisplay = "v = f · λ",
            resultSymbol = "v",
            resultUnit = "m/s",
            inputs = listOf(
                SolverInputDef("f", "f", "Frequency", "Hz", "440"),
                SolverInputDef("lambda", "λ", "Wavelength", "m", "0.78"),
            ),
            solve = { v ->
                val f = v["f"] ?: 0.0
                val lam = v["lambda"] ?: 0.0
                (f * lam) to "v = $f × $lam"
            },
        ),
        FormulaSolverItem(
            id = "half_life",
            title = "Radioactive Decay",
            formulaDisplay = "N(t) = N₀ · 2^(−t / t₁/₂)",
            resultSymbol = "N(t)",
            resultUnit = "remaining",
            inputs = listOf(
                SolverInputDef("N0", "N₀", "Initial amount", "units", "100"),
                SolverInputDef("t", "t", "Elapsed time", "yr", "11460"),
                SolverInputDef("half", "t₁/₂", "Half-life (C-14 = 5730)", "yr", "5730"),
            ),
            solve = { v ->
                val n0 = v["N0"] ?: 0.0
                val t = v["t"] ?: 0.0
                val half = v["half"] ?: 0.0
                require(half > 0.0) { "Half-life must be > 0" }
                val rem = n0 * kotlin.math.exp(-ln(2.0) * t / half)
                rem to "N = $n0 × e^(−ln2 × $t / $half)"
            },
        ),
    )

    fun findById(id: String?): FormulaSolverItem? = solvers.find { it.id == id }
}
