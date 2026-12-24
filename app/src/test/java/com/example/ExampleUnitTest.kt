package com.example

import com.example.calc.MathExpressionParser
import com.example.data.FormulaSolverCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun evaluatesScientificExpressionsAndConstants() {
        assertEquals(12.0, MathExpressionParser.evaluate("2*(3+3)"), 1e-9)
        assertEquals(0.5, MathExpressionParser.evaluate("sin(30)", useDegrees = true), 1e-9)
        assertEquals(120.0, MathExpressionParser.evaluate("5!"), 1e-9)
        assertEquals(12.0, MathExpressionParser.evaluate("sqrt(144)"), 1e-9)
        assertEquals(2.0 * Math.PI, MathExpressionParser.evaluate("2π"), 1e-9)
        val emc2 = MathExpressionParser.evaluate("1*c^2")
        assertTrue(emc2 > 8.98e16 && emc2 < 8.99e16)
    }

    @Test
    fun solvesRelativityAndBlackHoleEquations() {
        val emc2Solver = FormulaSolverCatalog.findById("emc2")!!
        val (energy, _) = emc2Solver.solve(mapOf("m" to 1.0))
        assertTrue(energy > 8.98e16 && energy < 8.99e16)

        val rsSolver = FormulaSolverCatalog.findById("schwarzschild_radius")!!
        val (sunRs, _) = rsSolver.solve(mapOf("M" to 1.989e30))
        assertEquals(2953.0, sunRs, 5.0)
    }
}
