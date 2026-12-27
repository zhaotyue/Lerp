package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LerpSolverTest {

    private fun baseInputs(missing: ParamKey? = null): Map<ParamKey, String> {
        val all = mapOf(
            ParamKey.X0 to "0",
            ParamKey.XC to "25",
            ParamKey.X1 to "100",
            ParamKey.Y0 to "10",
            ParamKey.YC to "35",
            ParamKey.Y1 to "110"
        )
        return all.mapValues { (k, v) -> if (k == missing) "" else v }
    }

    @Test
    fun solveAllSixParameters() {
        val expected = mapOf(
            ParamKey.YC to 35.0,
            ParamKey.XC to 25.0,
            ParamKey.X1 to 100.0,
            ParamKey.Y1 to 110.0,
            ParamKey.X0 to 0.0,
            ParamKey.Y0 to 10.0
        )
        for ((key, expVal) in expected) {
            val outcome = LerpSolver.solve(baseInputs(missing = key))
            assertTrue("Expected Success for $key, got $outcome", outcome is SolveOutcome.Success)
            val success = outcome as SolveOutcome.Success
            assertEquals(key, success.target)
            assertEquals(expVal, success.value, 1e-9)
        }
    }

    @Test
    fun divisionByZeroReturnsTypedFailure() {
        val zeroDx = baseInputs(ParamKey.YC).toMutableMap().apply { put(ParamKey.X1, "0") }
        val resYc = LerpSolver.solve(zeroDx)
        assertEquals(SolveOutcome.Failure(SolveError.DivisionByZero(ParamKey.YC)), resYc)

        val zeroDy = baseInputs(ParamKey.XC).toMutableMap().apply { put(ParamKey.Y1, "10") }
        val resXc = LerpSolver.solve(zeroDy)
        assertEquals(SolveOutcome.Failure(SolveError.DivisionByZero(ParamKey.XC)), resXc)

        val zeroNumY = baseInputs(ParamKey.X1).toMutableMap().apply { put(ParamKey.YC, "10") }
        val resX1 = LerpSolver.solve(zeroNumY)
        assertEquals(SolveOutcome.Failure(SolveError.DivisionByZero(ParamKey.X1)), resX1)

        val zeroNumX = baseInputs(ParamKey.Y1).toMutableMap().apply { put(ParamKey.XC, "0") }
        val resY1 = LerpSolver.solve(zeroNumX)
        assertEquals(SolveOutcome.Failure(SolveError.DivisionByZero(ParamKey.Y1)), resY1)

        val zeroX0Denom = baseInputs(ParamKey.X0).toMutableMap().apply { put(ParamKey.YC, "110") }
        val resX0 = LerpSolver.solve(zeroX0Denom)
        assertEquals(SolveOutcome.Failure(SolveError.DivisionByZero(ParamKey.X0)), resX0)

        val zeroY0Denom = baseInputs(ParamKey.Y0).toMutableMap().apply { put(ParamKey.XC, "100") }
        val resY0 = LerpSolver.solve(zeroY0Denom)
        assertEquals(SolveOutcome.Failure(SolveError.DivisionByZero(ParamKey.Y0)), resY0)
    }

    @Test
    fun invalidAndIncompleteInputs() {
        assertEquals(
            SolveOutcome.Failure(SolveError.AllFilled),
            LerpSolver.solve(baseInputs(missing = null))
        )

        val twoMissing = baseInputs(ParamKey.YC).toMutableMap().apply { put(ParamKey.XC, "") }
        assertEquals(
            SolveOutcome.Failure(SolveError.NotEnoughParameters(4)),
            LerpSolver.solve(twoMissing)
        )

        val invalidNum = baseInputs(ParamKey.YC).toMutableMap().apply { put(ParamKey.X0, "abc") }
        assertEquals(
            SolveOutcome.Failure(SolveError.InvalidNumber(ParamKey.X0)),
            LerpSolver.solve(invalidNum)
        )
    }

    @Test
    fun formatNumberStripsTrailingZerosAndCleansEpsilon() {
        assertEquals("0", LerpSolver.formatNumber(-1e-15))
        assertEquals("12.5", LerpSolver.formatNumber(12.50000000))
        assertEquals("3.33333333", LerpSolver.formatNumber(10.0 / 3.0))
        assertEquals("-42", LerpSolver.formatNumber(-42.0))
    }
}
