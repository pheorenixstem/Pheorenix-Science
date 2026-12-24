package com.example.ui.screens.graph

import androidx.compose.ui.graphics.Color
import com.example.calc.MathExpressionParser
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class PlottedEquation(
    val id: Int,
    val expression: String,
    val color: Color,
    val visible: Boolean = true,
)

data class GraphViewport(
    val xMin: Double = -8.0,
    val xMax: Double = 8.0,
    val yMin: Double = -5.5,
    val yMax: Double = 5.5,
) {
    val xSpan: Double get() = (xMax - xMin).coerceAtLeast(1e-6)
    val ySpan: Double get() = (yMax - yMin).coerceAtLeast(1e-6)
    val centerX: Double get() = (xMin + xMax) * 0.5
    val centerY: Double get() = (yMin + yMax) * 0.5

    fun zoomed(factor: Double): GraphViewport {
        val newHalfX = (xSpan * 0.5 * factor).coerceIn(0.05, 5000.0)
        val newHalfY = (ySpan * 0.5 * factor).coerceIn(0.05, 5000.0)
        return GraphViewport(
            xMin = centerX - newHalfX,
            xMax = centerX + newHalfX,
            yMin = centerY - newHalfY,
            yMax = centerY + newHalfY,
        )
    }

    fun panned(dx: Double, dy: Double): GraphViewport = GraphViewport(
        xMin = xMin + dx,
        xMax = xMax + dx,
        yMin = yMin + dy,
        yMax = yMax + dy,
    )
}

data class GraphPoint(val x: Double, val y: Double)

data class GraphPreset(
    val label: String,
    val equations: List<String>,
    val viewport: GraphViewport = GraphViewport(),
    val useDegrees: Boolean = false,
)

val GraphPalette = listOf(
    Color(0xFF38BDF8), // Cyan
    Color(0xFFFBBF24), // Amber
    Color(0xFF34D399), // Emerald
    Color(0xFFA78BFA), // Violet
    Color(0xFFFB7185), // Rose
)

val GraphPresets = listOf(
    GraphPreset(
        label = "Wave Packet",
        equations = listOf("exp(-0.15*x^2)*cos(4*x)", "exp(-0.15*x^2)", "-exp(-0.15*x^2)"),
        viewport = GraphViewport(-7.0, 7.0, -1.6, 1.6),
    ),
    GraphPreset(
        label = "Damped Osc.",
        equations = listOf("a*exp(-k*x)*cos(b*x)"),
        viewport = GraphViewport(-1.0, 12.0, -3.2, 3.2),
    ),
    GraphPreset(
        label = "Harmonic",
        equations = listOf("a*sin(b*x)", "a*cos(b*x)"),
        viewport = GraphViewport(-7.0, 7.0, -3.5, 3.5),
    ),
    GraphPreset(
        label = "Parabola",
        equations = listOf("x^2 - 4", "0.5*x + 1"),
        viewport = GraphViewport(-6.0, 6.0, -5.5, 8.0),
    ),
    GraphPreset(
        label = "Gaussian",
        equations = listOf("exp(-x^2/2)", "exp(-x^2/8)"),
        viewport = GraphViewport(-6.0, 6.0, -0.3, 1.4),
    ),
    GraphPreset(
        label = "Inverse Sq.",
        equations = listOf("1/(x^2 + 0.15)", "1/x"),
        viewport = GraphViewport(-6.0, 6.0, -5.0, 7.5),
    ),
    GraphPreset(
        label = "Tangent",
        equations = listOf("tan(x)"),
        viewport = GraphViewport(-6.5, 6.5, -5.0, 5.0),
    ),
    GraphPreset(
        label = "Log & Exp",
        equations = listOf("ln(x)", "exp(x)"),
        viewport = GraphViewport(-4.0, 6.0, -4.0, 6.0),
    ),
    GraphPreset(
        label = "Cubic",
        equations = listOf("0.2*x^3 - x"),
        viewport = GraphViewport(-5.0, 5.0, -4.5, 4.5),
    ),
    GraphPreset(
        label = "Quantum |ψ|²",
        equations = listOf("x^2 * exp(-0.8*x^2)"),
        viewport = GraphViewport(-5.0, 5.0, -0.2, 1.0),
    ),
)

object EquationGraphMath {
    private val paramTokenRegex = Regex("""(?<![a-zA-Z0-9_])([abk])(?![a-zA-Z0-9_])""")

    fun detectParameters(equations: List<PlottedEquation>): Set<String> {
        val found = mutableSetOf<String>()
        equations.filter { it.visible && it.expression.isNotBlank() }.forEach { eq ->
            val rhs = MathExpressionParser.stripEquationPrefix(eq.expression)
            paramTokenRegex.findAll(rhs).forEach { match ->
                found.add(match.groupValues[1])
            }
        }
        return found
    }

    fun buildVariables(
        x: Double,
        paramA: Double,
        paramB: Double,
        paramK: Double,
    ): Map<String, Double> = mapOf(
        "x" to x,
        "t" to x,
        "a" to paramA,
        "b" to paramB,
        "k" to paramK,
    )

    fun safeEval(
        expression: String,
        x: Double,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
    ): Double? = try {
        val v = MathExpressionParser.evaluateWithVariables(
            rawExpression = expression,
            variables = buildVariables(x, paramA, paramB, paramK),
            useDegrees = useDegrees,
        )
        if (v.isFinite()) v else null
    } catch (_: Exception) {
        null
    }

    /** Returns null if expression parses cleanly, or an error string describing the syntax problem. */
    fun validateEquation(
        expression: String,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
    ): String? {
        if (expression.isBlank()) return null
        val probePoints = listOf(1.0, 0.5, -1.0, 2.0)
        var lastError: String? = null
        for (p in probePoints) {
            try {
                MathExpressionParser.evaluateWithVariables(
                    rawExpression = expression,
                    variables = buildVariables(p, paramA, paramB, paramK),
                    useDegrees = useDegrees,
                )
                return null
            } catch (e: ArithmeticException) {
                // Valid syntax, just domain/division at this probe point
                return null
            } catch (e: Exception) {
                lastError = e.message ?: "Invalid syntax"
            }
        }
        return lastError
    }

    fun numericalDerivative(
        expression: String,
        x: Double,
        h: Double,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
    ): Double? {
        val fPlus = safeEval(expression, x + h, paramA, paramB, paramK, useDegrees) ?: return null
        val fMinus = safeEval(expression, x - h, paramA, paramB, paramK, useDegrees) ?: return null
        val slope = (fPlus - fMinus) / (2.0 * h)
        return if (slope.isFinite()) slope else null
    }

    /** Finds approximate x-intercepts inside viewport via sign change + bisection. */
    fun findRoots(
        expression: String,
        viewport: GraphViewport,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
        samples: Int = 260,
    ): List<GraphPoint> {
        val roots = mutableListOf<GraphPoint>()
        val dx = viewport.xSpan / samples
        var prevX = viewport.xMin
        var prevY = safeEval(expression, prevX, paramA, paramB, paramK, useDegrees)

        for (i in 1..samples) {
            val curX = viewport.xMin + i * dx
            val curY = safeEval(expression, curX, paramA, paramB, paramK, useDegrees)
            val pY = prevY
            val cY = curY
            if (pY != null && cY != null) {
                if (abs(pY) < 1e-6) {
                    addRootUnique(roots, prevX, dx)
                } else if (pY * cY < 0.0 && abs(cY - pY) < viewport.ySpan * 3.0) {
                    var lo = prevX
                    var hi = curX
                    var fLo: Double = pY
                    repeat(18) {
                        val mid = (lo + hi) * 0.5
                        val fMid = safeEval(expression, mid, paramA, paramB, paramK, useDegrees)
                            ?: return@repeat
                        if (abs(fMid) < 1e-9) {
                            lo = mid
                            hi = mid
                            return@repeat
                        }
                        if (fLo * fMid <= 0.0) {
                            hi = mid
                        } else {
                            lo = mid
                            fLo = fMid
                        }
                    }
                    val rootX = (lo + hi) * 0.5
                    val checkY = safeEval(expression, rootX, paramA, paramB, paramK, useDegrees)
                    if (checkY != null && abs(checkY) < viewport.ySpan * 0.15) {
                        addRootUnique(roots, rootX, dx * 0.5)
                    }
                }
            }
            prevX = curX
            prevY = curY
        }
        return roots.take(16)
    }

    private fun addRootUnique(list: MutableList<GraphPoint>, x: Double, minSep: Double) {
        if (list.none { abs(it.x - x) < minSep }) {
            list.add(GraphPoint(x = if (abs(x) < 1e-7) 0.0 else x, y = 0.0))
        }
    }

    /** Computes a clean 1-2-5 grid step for approximately targetLines lines across span. */
    fun niceStep(span: Double, targetLines: Int = 7): Double {
        if (span <= 0.0) return 1.0
        val raw = span / targetLines
        val exp = floor(log10(raw))
        val frac = raw / 10.0.pow(exp)
        val niceFrac = when {
            frac <= 1.5 -> 1.0
            frac <= 3.0 -> 2.0
            frac <= 7.0 -> 5.0
            else -> 10.0
        }
        return niceFrac * 10.0.pow(exp)
    }

    fun formatAxisTick(value: Double): String {
        if (abs(value) < 1e-9) return "0"
        val a = abs(value)
        return when {
            a >= 1e4 || a < 1e-2 -> String.format(Locale.US, "%.1e", value)
            abs(value - floor(value)) < 1e-6 -> String.format(Locale.US, "%.0f", value)
            else -> String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun formatCoord(value: Double): String {
        if (!value.isFinite()) return "—"
        if (abs(value) < 1e-7) return "0"
        val a = abs(value)
        return if (a >= 1e5 || a < 1e-3) {
            String.format(Locale.US, "%.3e", value)
        } else {
            String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
        }
    }

    /** Robustly computes a Y viewport covering the visible curves while ignoring asymptote spikes. */
    fun autoFitY(
        equations: List<PlottedEquation>,
        viewport: GraphViewport,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
        samples: Int = 180,
    ): GraphViewport {
        val values = mutableListOf<Double>()
        val dx = viewport.xSpan / samples
        equations.filter { it.visible && it.expression.isNotBlank() }.forEach { eq ->
            for (i in 0..samples) {
                val x = viewport.xMin + i * dx
                val y = safeEval(eq.expression, x, paramA, paramB, paramK, useDegrees)
                if (y != null && abs(y) < 1e5) {
                    values.add(y)
                }
            }
        }
        if (values.size < 4) return viewport
        values.sort()
        val low = values[(values.size * 0.05).toInt().coerceIn(0, values.lastIndex)]
        val high = values[(values.size * 0.95).toInt().coerceIn(0, values.lastIndex)]
        val span = (high - low).coerceAtLeast(1.0)
        val pad = span * 0.16
        return viewport.copy(yMin = low - pad, yMax = high + pad)
    }

    /** Finds approximate intersection points between two expressions via sign change + bisection. */
    fun findIntersections(
        expr1: String,
        expr2: String,
        viewport: GraphViewport,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
        samples: Int = 240,
    ): List<GraphPoint> {
        val hits = mutableListOf<GraphPoint>()
        val dx = viewport.xSpan / samples
        fun diff(x: Double): Double? {
            val y1 = safeEval(expr1, x, paramA, paramB, paramK, useDegrees) ?: return null
            val y2 = safeEval(expr2, x, paramA, paramB, paramK, useDegrees) ?: return null
            return y1 - y2
        }

        var prevX = viewport.xMin
        var prevD = diff(prevX)
        for (i in 1..samples) {
            val curX = viewport.xMin + i * dx
            val curD = diff(curX)
            val pD = prevD
            val cD = curD
            if (pD != null && cD != null && pD * cD < 0.0 && abs(cD - pD) < viewport.ySpan * 3.0) {
                var lo = prevX
                var hi = curX
                var dLo: Double = pD
                repeat(18) {
                    val mid = (lo + hi) * 0.5
                    val dMid = diff(mid) ?: return@repeat
                    if (abs(dMid) < 1e-8) {
                        lo = mid
                        hi = mid
                        return@repeat
                    }
                    if (dLo * dMid <= 0.0) hi = mid else { lo = mid; dLo = dMid }
                }
                val ix = (lo + hi) * 0.5
                val iy = safeEval(expr1, ix, paramA, paramB, paramK, useDegrees)
                val checkD = diff(ix)
                if (iy != null && checkD != null && abs(checkD) < viewport.ySpan * 0.1 && iy in viewport.yMin..viewport.yMax) {
                    if (hits.none { abs(it.x - ix) < dx * 0.6 }) {
                        hits.add(GraphPoint(ix, iy))
                    }
                }
            }
            prevX = curX
            prevD = curD
        }
        return hits.take(10)
    }

    /** Generates evenly spaced x values across the viewport for a compact data table. */
    fun sampleTableX(viewport: GraphViewport, rows: Int = 7): List<Double> {
        val count = rows.coerceAtLeast(3)
        val step = viewport.xSpan / (count - 1)
        return List(count) { idx -> viewport.xMin + idx * step }
    }
}

data class GraphLaunchRequest(
    val expression: String,
    val viewport: GraphViewport = GraphViewport(),
    val secondaryExpression: String? = null,
    val extraEquations: List<String> = emptyList(),
    val paramA: Double? = null,
    val paramB: Double? = null,
    val paramK: Double? = null,
    val useDegrees: Boolean? = null,
    val id: Long = System.nanoTime(),
)

/** Maps catalog physics entries to normalized plottable curve representations (dimensionless x). */
fun physicsLawGraphForId(entryId: String): GraphLaunchRequest? = when (entryId) {
    "universal_gravitation" -> GraphLaunchRequest("1 / x^2", GraphViewport(0.25, 5.0, -0.2, 6.0))
    "coulombs_law" -> GraphLaunchRequest("1 / x^2", GraphViewport(0.25, 5.0, -0.2, 6.0), "-1 / x^2")
    "hookes_law" -> GraphLaunchRequest("a * cos(b * x)", GraphViewport(-6.5, 6.5, -3.5, 3.5))
    "special_relativity" -> GraphLaunchRequest("1 / sqrt(1 - x^2)", GraphViewport(-0.98, 0.98, 0.5, 6.5))
    "mass_energy" -> GraphLaunchRequest("sqrt(x^2 + 1)", GraphViewport(-5.0, 5.0, 0.0, 5.5), "abs(x)")
    "schwarzschild" -> GraphLaunchRequest("sqrt(1 / x)", GraphViewport(0.15, 6.0, 0.0, 3.0))
    "hubbles_law" -> GraphLaunchRequest("a * x", GraphViewport(0.0, 10.0, 0.0, 16.0))
    "schrodinger" -> GraphLaunchRequest("x^2 * exp(-0.8 * x^2)", GraphViewport(-4.5, 4.5, -0.2, 0.7))
    "heisenberg" -> GraphLaunchRequest("0.5 / x", GraphViewport(0.1, 5.0, 0.0, 5.0))
    "de_broglie" -> GraphLaunchRequest("1 / x", GraphViewport(0.15, 6.0, 0.0, 6.0))
    "planck_relation" -> GraphLaunchRequest("x^3 / (exp(x) - 1)", GraphViewport(0.05, 10.0, -0.1, 1.8))
    "stefan_boltzmann" -> GraphLaunchRequest("x^4", GraphViewport(0.0, 2.2, 0.0, 16.0))
    "ideal_gas" -> GraphLaunchRequest("a / x", GraphViewport(0.2, 6.0, 0.0, 6.0))
    "kepler_laws" -> GraphLaunchRequest("x^1.5", GraphViewport(0.0, 5.0, 0.0, 11.5))
    "conservation_energy" -> GraphLaunchRequest("0.5 * x^2", GraphViewport(-4.0, 4.0, -0.5, 8.5), "8 - 0.5 * x^2")
    "ohms_law" -> GraphLaunchRequest("a * x", GraphViewport(-4.0, 4.0, -6.5, 6.5))
    "snells_law" -> GraphLaunchRequest("sin(x)", GraphViewport(-3.2, 3.2, -1.5, 1.5), "0.67 * sin(x)")
    "wave_equation" -> GraphLaunchRequest("a * sin(b * x)", GraphViewport(-6.5, 6.5, -3.5, 3.5))
    "bernoulli" -> GraphLaunchRequest("5 - 0.5 * x^2", GraphViewport(-3.5, 3.5, -1.0, 6.0))
    "radioactive_decay" -> GraphLaunchRequest("exp(-k * x)", GraphViewport(0.0, 12.0, -0.1, 1.2))
    "newton_2" -> GraphLaunchRequest("a * x", GraphViewport(0.0, 6.0, 0.0, 10.0))
    "thermo_2" -> GraphLaunchRequest("ln(x)", GraphViewport(0.1, 10.0, -2.5, 2.6))
    else -> null
}
