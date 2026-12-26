package net.amathboi.mi84mod.client.calculator

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The values from [first] towards [last] in steps of [step], both ends included, which a curve is sampled and traced at. A
 * step that does not meet [last] ends before it. [step] has the sign of the way.
 */
class ParameterRange private constructor(val first: Double, private val last: Double, private val step: Double) {
    /** The number of steps, which is one less than that of the values. */
    val steps: Int = if (first == last) 0 else floor((last - first) / step + TOLERANCE).toInt()

    /** Rounding in a step like π/24 must neither lose the end nor go beyond it. */
    fun at(index: Int): Double {
        val value = first + index * step
        return if (index == steps && abs(value - last) <= abs(step) * TOLERANCE) last else value
    }

    /** Whether [value] is between the ends, on a step or not. */
    operator fun contains(value: Double): Boolean = value in min(first, last)..max(first, last)

    /** The value one step from [value] in [direction], or the end there. One between two steps goes to the nearer of its neighbors that way. */
    fun next(value: Double, direction: Int): Double {
        if (steps == 0) return first
        val place = (value - first) / step
        val nearest = place.roundToInt()
        val index = when {
            abs(place - nearest) <= TOLERANCE -> nearest + direction
            direction > 0 -> floor(place).toInt() + 1
            else -> floor(place).toInt()
        }
        return at(index.coerceIn(0, steps))
    }

    companion object {
        /** More than any screen can show, and few enough to go through. */
        const val MAXIMUM_STEPS = 5_000
        private const val TOLERANCE = 1.0E-6

        /** The range, or a [LocatedFailure] at the WINDOW row to correct. A null is a row without a number. */
        fun of(
            first: Double?, last: Double?, step: Double?, rows: List<CalculatorWindowVariable>
        ): ParameterRange {
            fun refuse(error: CalculatorError, row: Int): Nothing =
                throw LocatedFailure(CalculatorEvaluation.Failure(error, CalculatorErrorLocation.WindowField(rows[row])))
            val values = listOf(first, last, step)
            values.indexOfFirst { it == null || !it.isFinite() }.let { if (it >= 0) refuse(CalculatorError.WINDOW_RANGE, it) }
            val (from, to, by) = values.map { checkNotNull(it) }
            if (by == 0.0) refuse(CalculatorError.DOMAIN, 2)
            val count = (to - from) / by
            if (from != to && !(count > 0.0 && count <= MAXIMUM_STEPS)) refuse(CalculatorError.WINDOW_RANGE, 2)
            return ParameterRange(from, to, by)
        }
    }
}
