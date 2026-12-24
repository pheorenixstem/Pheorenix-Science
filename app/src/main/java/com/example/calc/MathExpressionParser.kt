package com.example.calc

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Recursive-descent scientific expression evaluator supporting physics constants,
 * scientific notation, implicit multiplication, factorials, and DEG/RAD trig mode.
 */
object MathExpressionParser {
    val constants: Map<String, Double> = mapOf(
        "pi" to PI,
        "π" to PI,
        "e" to Math.E,
        "c" to 2.99792458e8,         // Speed of light (m/s)
        "g" to 9.80665,              // Standard gravity (m/s²)
        "G" to 6.67430e-11,          // Gravitational constant
        "h" to 6.62607015e-34,       // Planck constant
        "hbar" to 1.054571817e-34,   // Reduced Planck constant
        "ħ" to 1.054571817e-34,
        "kB" to 1.380649e-23,        // Boltzmann constant
        "NA" to 6.02214076e23,       // Avogadro number
        "qe" to 1.602176634e-19,     // Elementary charge (C)
        "me" to 9.1093837015e-31,    // Electron mass (kg)
        "mp" to 1.67262192369e-27,   // Proton mass (kg)
        "eps0" to 8.8541878128e-12,  // Vacuum permittivity
        "mu0" to 1.25663706212e-6,   // Vacuum permeability
        "sigma" to 5.670374419e-8,   // Stefan-Boltzmann constant
        "R" to 8.314462618,          // Ideal gas constant
    )

    fun stripEquationPrefix(rawExpression: String): String {
        val trimmed = rawExpression.trim()
        val match = Regex("""^[a-zA-Z]\s*(\([a-zA-Z]\))?\s*=\s*(.+)$""").matchEntire(trimmed)
        return match?.groupValues?.getOrNull(2)?.trim() ?: trimmed
    }

    fun evaluate(rawExpression: String, useDegrees: Boolean = true): Double =
        evaluateWithVariables(rawExpression, emptyMap(), useDegrees)

    fun evaluateWithVariables(
        rawExpression: String,
        variables: Map<String, Double>,
        useDegrees: Boolean = true,
    ): Double {
        val cleaned = stripEquationPrefix(rawExpression)
            .replace("×", "*")
            .replace("·", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .replace("√", "sqrt")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) throw IllegalArgumentException("Empty expression")
        return Parser(cleaned, variables, useDegrees).parse()
    }

    fun formatResult(value: Double): String {
        if (value.isNaN()) return "Undefined"
        if (value.isInfinite()) return if (value > 0) "+∞" else "−∞"
        if (value == 0.0) return "0"
        val absVal = abs(value)
        return if (absVal >= 1e7 || absVal < 1e-4) {
            String.format(java.util.Locale.US, "%.6E", value)
                .replace("E+0", "×10^")
                .replace("E+", "×10^")
                .replace("E-0", "×10^−")
                .replace("E-", "×10^−")
        } else {
            val formatted = String.format(java.util.Locale.US, "%.8f", value)
                .trimEnd('0')
                .trimEnd('.')
            if (formatted == "-0") "0" else formatted
        }
    }

    private class Parser(
        private val s: String,
        private val variables: Map<String, Double>,
        private val useDegrees: Boolean,
    ) {
        private var pos = 0

        fun parse(): Double {
            val x = parseExpression()
            if (pos < s.length) {
                throw IllegalArgumentException("Unexpected '${s[pos]}' at position ${pos + 1}")
            }
            return x
        }

        private fun eat(ch: Char): Boolean {
            if (pos < s.length && s[pos] == ch) {
                pos++
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+') -> x + parseTerm()
                    eat('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*') -> x *= parseFactor()
                    eat('/') -> {
                        val denom = parseFactor()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x /= denom
                    }
                    eat('%') -> x %= parseFactor()
                    // Implicit multiplication: e.g., 2pi, 2x, 2(3+4), (2)(3), 3c
                    pos < s.length && (s[pos] == '(' || s[pos].isLetter() || s[pos] == 'π' || s[pos] == 'ħ') -> {
                        x *= parseFactor()
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()

            var x: Double
            val start = pos
            if (eat('(')) {
                x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing closing ')'")
            } else if (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                // Scientific notation e.g. 1.5E-10
                if (pos < s.length && (s[pos] == 'E' || s[pos] == 'e')) {
                    val save = pos
                    val nextIdx = pos + 1
                    if (nextIdx < s.length && (s[nextIdx].isDigit() || s[nextIdx] == '+' || s[nextIdx] == '-')) {
                        pos++
                        if (pos < s.length && (s[pos] == '+' || s[pos] == '-')) pos++
                        if (pos < s.length && s[pos].isDigit()) {
                            while (pos < s.length && s[pos].isDigit()) pos++
                        } else {
                            pos = save
                        }
                    }
                }
                x = s.substring(start, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number")
            } else if (pos < s.length && (s[pos].isLetter() || s[pos] == 'π' || s[pos] == 'ħ')) {
                while (pos < s.length && (s[pos].isLetterOrDigit() || s[pos] == 'π' || s[pos] == 'ħ')) pos++
                val name = s.substring(start, pos)
                val varVal = variables[name] ?: variables[name.lowercase()]
                val constVal = constants[name] ?: constants[name.lowercase()]
                if (varVal != null && (pos >= s.length || s[pos] != '(')) {
                    x = varVal
                } else if (constVal != null && (pos >= s.length || s[pos] != '(')) {
                    x = constVal
                } else {
                    val arg = if (eat('(')) {
                        val v = parseExpression()
                        if (!eat(')')) throw IllegalArgumentException("Missing ')' after $name(")
                        v
                    } else {
                        parseFactor()
                    }
                    x = applyFunc(name.lowercase(), arg)
                }
            } else {
                val got = if (pos < s.length) "'${s[pos]}'" else "end of input"
                throw IllegalArgumentException("Unexpected $got")
            }

            // Factorial postfix
            while (eat('!')) {
                x = factorial(x)
            }
            // Power (right-associative)
            if (eat('^')) {
                x = x.pow(parseFactor())
            }
            return x
        }

        private fun toRad(v: Double): Double = if (useDegrees) Math.toRadians(v) else v
        private fun fromRad(v: Double): Double = if (useDegrees) Math.toDegrees(v) else v

        private fun applyFunc(func: String, arg: Double): Double = when (func) {
            "sqrt" -> {
                if (arg < 0.0) throw ArithmeticException("Square root of negative number")
                sqrt(arg)
            }
            "sin" -> sin(toRad(arg))
            "cos" -> cos(toRad(arg))
            "tan" -> tan(toRad(arg))
            "asin" -> fromRad(asin(arg))
            "acos" -> fromRad(acos(arg))
            "atan" -> fromRad(atan(arg))
            "sinh" -> sinh(arg)
            "cosh" -> cosh(arg)
            "tanh" -> tanh(arg)
            "ln" -> {
                if (arg <= 0.0) throw ArithmeticException("ln domain error (x > 0)")
                ln(arg)
            }
            "log" -> {
                if (arg <= 0.0) throw ArithmeticException("log domain error (x > 0)")
                log10(arg)
            }
            "exp" -> exp(arg)
            "abs" -> abs(arg)
            else -> throw IllegalArgumentException("Unknown function: $func")
        }

        private fun factorial(n: Double): Double {
            if (n < 0.0 || n != Math.floor(n)) throw ArithmeticException("Factorial requires integer ≥ 0")
            if (n > 170.0) throw ArithmeticException("Factorial overflow")
            var res = 1.0
            for (i in 2..n.toInt()) res *= i
            return res
        }
    }
}
