package net.amathboi.mi84mod.client.calculator

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Finds parameters of a curve that no formula gives, by steps that make the sum of squared residuals smaller. [weights]
 * say how often each element counts. [value] writes the slopes of the curve at an element for each parameter, and
 * returns the curve there. Every element read is a step of [work], so ON and Clear stop a search.
 */
internal class LeastSquaresSearch(
    private val targets: DoubleArray,
    private val weights: DoubleArray,
    private val work: CalculationWork,
    private val value: (element: Int, parameters: DoubleArray, slopes: DoubleArray) -> Double
) {
    class Result(val parameters: DoubleArray, val error: Double)

    /**
     * Follows damped Gauss-Newton steps from [start]. Null when they do not settle within [MAXIMUM_STEPS], or where they
     * settle leaves a direction in which the parameters are not determined.
     */
    fun from(start: DoubleArray): Result? {
        var parameters = start
        var system = System(parameters).takeIf { it.error.isFinite() } ?: return null
        var damping = 1E-3
        repeat(MAXIMUM_STEPS) {
            // Near the smallest error the full step says how far away it still is.
            val full = system.step(0.0)
            if (full != null && isSettled(parameters, full)) return Result(parameters, system.error)
            while (true) {
                val step = system.step(damping) ?: return null
                val next = DoubleArray(parameters.size) { parameters[it] + step[it] }
                val better = System(next)
                if (better.error < system.error) {
                    parameters = next
                    system = better
                    damping = max(damping / 10, 1E-12)
                    break
                }
                damping *= 10
                // No step is short enough to improve: this is as exact as the values are.
                if (damping > 1E12) return full?.takeIf { isSettled(parameters, it, ROUGHLY) }?.let { Result(parameters, system.error) }
            }
        }
        return null
    }

    fun error(parameters: DoubleArray): Double {
        val slopes = DoubleArray(parameters.size)
        work.step(targets.size)
        return targets.indices.sumOf { i -> (targets[i] - value(i, parameters, slopes)).let { weights[i] * it * it } }
    }

    private fun isSettled(parameters: DoubleArray, step: DoubleArray, tolerance: Double = EXACTLY): Boolean =
        parameters.indices.all { abs(step[it]) <= tolerance * max(abs(parameters[it]), 1E-3) }

    /** The equations of one step at [parameters], and the [error] there. */
    private inner class System(parameters: DoubleArray) {
        private val size = parameters.size
        private val products = Array(size) { DoubleArray(size) }
        private val right = DoubleArray(size)
        val error: Double

        init {
            work.step(targets.size)
            val slopes = DoubleArray(size)
            var sum = 0.0
            for (i in targets.indices) {
                val residual = targets[i] - value(i, parameters, slopes)
                sum += weights[i] * residual * residual
                for (row in 0 until size) {
                    right[row] += weights[i] * slopes[row] * residual
                    for (column in 0..row) products[row][column] += weights[i] * slopes[row] * slopes[column]
                }
            }
            error = sum
        }

        /** The step, or null when the parameters are not determined here. Scaled, so that their sizes do not matter. */
        fun step(damping: Double): DoubleArray? {
            val scale = DoubleArray(size) { sqrt(products[it][it]) }
            if (scale.any { !(it > 0.0) || !it.isFinite() }) return null
            val lower = Array(size) { DoubleArray(size) }
            for (row in 0 until size) for (column in 0..row) {
                var sum = products[row][column] / scale[row] / scale[column] + if (row == column) damping else 0.0
                for (k in 0 until column) sum -= lower[row][k] * lower[column][k]
                if (row == column) {
                    if (!(sum > SMALLEST_PIVOT)) return null
                    lower[row][row] = sqrt(sum)
                } else {
                    lower[row][column] = sum / lower[column][column]
                }
            }
            val solution = DoubleArray(size) { right[it] / scale[it] }
            for (row in 0 until size) {
                for (k in 0 until row) solution[row] -= lower[row][k] * solution[k]
                solution[row] /= lower[row][row]
            }
            for (row in size - 1 downTo 0) {
                for (k in row + 1 until size) solution[row] -= lower[k][row] * solution[k]
                solution[row] /= lower[row][row]
            }
            return DoubleArray(size) { solution[it] / scale[it] }
        }
    }

    companion object {
        const val MAXIMUM_STEPS = 200
        private const val EXACTLY = 1E-13
        private const val ROUGHLY = 1E-6

        /** Below this a parameter follows from the others, so that many values of it fit equally well. */
        private const val SMALLEST_PIVOT = 1E-13
    }
}
