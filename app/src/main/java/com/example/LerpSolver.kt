package com.example

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

enum class ParamKey(val label: String) {
    X0("X0"),
    XC("Xc"),
    X1("X1"),
    Y0("Y0"),
    YC("Yc"),
    Y1("Y1")
}

sealed class SolveError {
    data class InvalidNumber(val key: ParamKey) : SolveError()
    data object AllFilled : SolveError()
    data class NotEnoughParameters(val filledCount: Int) : SolveError()
    data class DivisionByZero(val target: ParamKey) : SolveError()
    data object InvalidResult : SolveError()
}

sealed class SolveOutcome {
    data class Success(
        val target: ParamKey,
        val value: Double,
        val formatted: String,
        val values: Map<ParamKey, Double>
    ) : SolveOutcome()

    data class Failure(val error: SolveError) : SolveOutcome()
}

/**
 * 纯 Kotlin 线性插值求解器：
 * 公式: (Xc - X0) / (X1 - X0) = (Yc - Y0) / (Y1 - Y0)
 */
object LerpSolver {
    const val EPS = 1e-12
    private const val DECIMAL_SCALE = 8

    fun solve(rawInputs: Map<ParamKey, String>): SolveOutcome {
        val parsed = LinkedHashMap<ParamKey, Double>(ParamKey.entries.size)
        val emptyKeys = mutableListOf<ParamKey>()

        for (key in ParamKey.entries) {
            val raw = rawInputs[key]?.trim().orEmpty()
            if (raw.isEmpty()) {
                emptyKeys.add(key)
            } else {
                val num = raw.toDoubleOrNull()
                if (num == null || num.isNaN() || num.isInfinite()) {
                    return SolveOutcome.Failure(SolveError.InvalidNumber(key))
                }
                parsed[key] = num
            }
        }

        if (emptyKeys.isEmpty()) {
            return SolveOutcome.Failure(SolveError.AllFilled)
        }
        if (emptyKeys.size != 1) {
            return SolveOutcome.Failure(SolveError.NotEnoughParameters(ParamKey.entries.size - emptyKeys.size))
        }

        val targetKey = emptyKeys.first()
        val solvedValue = solveMissing(targetKey, parsed)
            ?: return SolveOutcome.Failure(SolveError.DivisionByZero(targetKey))

        if (solvedValue.isNaN() || solvedValue.isInfinite()) {
            return SolveOutcome.Failure(SolveError.InvalidResult)
        }

        val cleanResult = if (abs(solvedValue) < EPS) 0.0 else solvedValue
        parsed[targetKey] = cleanResult
        return SolveOutcome.Success(
            target = targetKey,
            value = cleanResult,
            formatted = formatNumber(cleanResult),
            values = parsed
        )
    }

    internal fun solveMissing(target: ParamKey, values: Map<ParamKey, Double>): Double? {
        return when (target) {
            ParamKey.YC -> {
                val x0 = values.getValue(ParamKey.X0)
                val xc = values.getValue(ParamKey.XC)
                val x1 = values.getValue(ParamKey.X1)
                val y0 = values.getValue(ParamKey.Y0)
                val y1 = values.getValue(ParamKey.Y1)
                val dx = x1 - x0
                if (abs(dx) < EPS) null else y0 + (xc - x0) * (y1 - y0) / dx
            }
            ParamKey.XC -> {
                val x0 = values.getValue(ParamKey.X0)
                val x1 = values.getValue(ParamKey.X1)
                val y0 = values.getValue(ParamKey.Y0)
                val yc = values.getValue(ParamKey.YC)
                val y1 = values.getValue(ParamKey.Y1)
                val dy = y1 - y0
                if (abs(dy) < EPS) null else x0 + (yc - y0) * (x1 - x0) / dy
            }
            ParamKey.X1 -> {
                val x0 = values.getValue(ParamKey.X0)
                val xc = values.getValue(ParamKey.XC)
                val y0 = values.getValue(ParamKey.Y0)
                val yc = values.getValue(ParamKey.YC)
                val y1 = values.getValue(ParamKey.Y1)
                val numY = yc - y0
                if (abs(numY) < EPS) null else x0 + (xc - x0) * (y1 - y0) / numY
            }
            ParamKey.Y1 -> {
                val x0 = values.getValue(ParamKey.X0)
                val xc = values.getValue(ParamKey.XC)
                val x1 = values.getValue(ParamKey.X1)
                val y0 = values.getValue(ParamKey.Y0)
                val yc = values.getValue(ParamKey.YC)
                val numX = xc - x0
                if (abs(numX) < EPS) null else y0 + (yc - y0) * (x1 - x0) / numX
            }
            ParamKey.X0 -> {
                // Xc*(Y1 - Y0) - Yc*X1 + Y0*X1 = X0 * (Y1 - Yc)
                val xc = values.getValue(ParamKey.XC)
                val x1 = values.getValue(ParamKey.X1)
                val y0 = values.getValue(ParamKey.Y0)
                val yc = values.getValue(ParamKey.YC)
                val y1 = values.getValue(ParamKey.Y1)
                val denom = y1 - yc
                if (abs(denom) < EPS) null else (xc * (y1 - y0) - x1 * (yc - y0)) / denom
            }
            ParamKey.Y0 -> {
                // Yc*(X1 - X0) - Xc*Y1 + X0*Y1 = Y0 * (X1 - Xc)
                val x0 = values.getValue(ParamKey.X0)
                val xc = values.getValue(ParamKey.XC)
                val x1 = values.getValue(ParamKey.X1)
                val yc = values.getValue(ParamKey.YC)
                val y1 = values.getValue(ParamKey.Y1)
                val denom = x1 - xc
                if (abs(denom) < EPS) null else (yc * (x1 - x0) - y1 * (xc - x0)) / denom
            }
        }
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return value.toString()
        val clean = if (abs(value) < EPS) 0.0 else value
        return try {
            BigDecimal.valueOf(clean)
                .setScale(DECIMAL_SCALE, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        } catch (_: Exception) {
            clean.toString()
        }
    }
}
