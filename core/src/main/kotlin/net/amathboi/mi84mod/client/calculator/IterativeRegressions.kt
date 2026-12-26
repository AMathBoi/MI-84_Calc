package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sin

/**
 * The regressions without a formula. Each tries curves that are spread over everything the data can show, and follows
 * the best of them to the smallest sum of squared residuals. x is centered and both axes are scaled for the search,
 * so that it does not depend on units or offsets. A search that finds nothing is an error, never a poor curve.
 */
internal class IterativeRegressions(private val points: List<StatisticsPoint>, private val work: CalculationWork) {
    private val xs = points.map { requireSupportedDouble(it.x) }.toDoubleArray()
    private val weights = points.map { requireSupportedDouble(it.count) }.toDoubleArray()
    private val center = (xs.min() / 2 + xs.max() / 2)
    private val reach = (xs.max() / 2 - xs.min() / 2)
    private val height = points.maxOf { abs(requireSupportedDouble(it.y)) }

    /** The elements with x from −1 to 1 and y of at most 1. */
    private val times = DoubleArray(points.size) { (xs[it] - center) / reach }
    private val targets = points.map { requireSupportedDouble(it.y) / height }.toDoubleArray()
    private val distinct = xs.distinct().size
    private val isConstant = points.all { it.y.compareTo(points[0].y) == 0 }

    /** y=c/(1+ae^(-bx)), searched as c/(1+e^(m-kt)), whose middle is at t=m/k. So a is always positive. */
    fun logistic(): RegressionFit {
        if (distinct < LOGISTIC_PARAMETERS) fail(CalculatorError.STAT)
        // Equal values are the flat part of any number of curves.
        if (isConstant) fail(CalculatorError.SINGULAR_MATRIX)
        val search = LeastSquaresSearch(targets, weights, work) { i, (c, m, k), slopes ->
            val growth = exp(m - k * times[i])
            val share = 1 / (1 + growth)
            slopes[0] = share
            // growth may be infinite far below the middle, where the curve is flat.
            slopes[1] = if (growth.isInfinite()) 0.0 else -c * share * share * growth
            slopes[2] = -slopes[1] * times[i]
            c * share
        }
        val starts = STEEPNESS.flatMap { k -> MIDDLES.map { middle -> k * middle to k } }.map { (m, k) ->
            // The height that fits best with this middle and steepness.
            work.step(targets.size)
            var products = 0.0
            var squares = 0.0
            for (i in targets.indices) {
                val share = 1 / (1 + exp(m - k * times[i]))
                products += weights[i] * share * targets[i]
                squares += weights[i] * share * share
            }
            doubleArrayOf(if (squares > 0) products / squares else 0.0, m, k)
        }
        val best = starts.map { it to search.error(it) }.filter { it.second.isFinite() }.sortedBy { it.second }.take(LOGISTIC_STARTS)
            .mapNotNull { search.from(it.first) }.minByOrNull { it.error } ?: fail(CalculatorError.ITERATIONS)
        val (c, m, k) = best.parameters
        if (k == 0.0 || c == 0.0) fail(CalculatorError.ITERATIONS)
        val shift = m + k / reach * center
        val a = result(exp(shift))
        val b = result(k / reach)
        val top = result(c * height)
        return RegressionFit(
            regressionCoefficients(listOf(a, b, top)),
            "${coefficient(top)}/(1+${coefficient(a)}${CalculatorSymbol.EULER_POWER.storage}${coefficient(b.negate())}X))", emptyMap()
        ) { x -> decimal(c * height / (1 + exp(m - k * (requireSupportedDouble(x) - center) / reach))) }
    }

    /**
     * y=a·sin(bx+c)+d with a and b positive and c from −π to π. For any b the rest is an ordinary fit, so the error
     * depends on b alone: it is followed from a quarter of a wave in the data up to two elements for each wave, and the
     * lowest valleys are searched, as many as [options] has iterations. A period moves those next to it to the front.
     */
    fun sinusoidal(options: SineOptions): RegressionFit {
        if (points.size < SINE_PARAMETERS) fail(CalculatorError.INVALID_DIMENSION)
        if (distinct < SINE_PARAMETERS || isConstant) fail(CalculatorError.SINGULAR_MATRIX)
        val slowest = PI / 4
        val fastest = PI * (distinct - 1) / 2
        val count = ceil((fastest - slowest) / (PI / SCANS_PER_WAVE)).toInt()
        val speeds = DoubleArray(count) { slowest + (fastest - slowest) * it / count }
        val errors = DoubleArray(count) { waveOf(speeds[it])?.second ?: Double.POSITIVE_INFINITY }
        val valleys = errors.indices.filter {
            errors[it].isFinite() && listOf(it - 1, it + 1).all { next -> errors[it] <= (errors.getOrNull(next) ?: errors[it]) }
        }
        val wanted = options.period?.let { ln(2 * PI / requireSupportedDouble(it) * reach) }
        val starts = (if (wanted == null) valleys.sortedBy { errors[it] } else valleys.sortedBy { abs(ln(speeds[it]) - wanted) })
            .take(options.iterations)
        val search = LeastSquaresSearch(targets, weights, work) { i, (p, q, speed, d), slopes ->
            val sine = sin(speed * times[i])
            val cosine = cos(speed * times[i])
            slopes[0] = sine
            slopes[1] = cosine
            slopes[2] = (p * cosine - q * sine) * times[i]
            slopes[3] = 1.0
            p * sine + q * cosine + d
        }
        val best = starts.mapNotNull { start ->
            waveOf(speeds[start])?.first?.let { (p, q, d) -> search.from(doubleArrayOf(p, q, speeds[start], d)) }
        }.filter { abs(it.parameters[2]) > 0 }.minByOrNull { it.error } ?: fail(CalculatorError.SINGULAR_MATRIX)
        // Values that ever slower waves fit better, such as a line, have no best wave.
        if (wanted == null && best.error > errors[0]) fail(CalculatorError.SINGULAR_MATRIX)
        // A wave that runs backwards is the same as one that runs forwards.
        val (sine, q, signed, d) = best.parameters
        val p = if (signed < 0) -sine else sine
        val speed = abs(signed)
        val size = hypot(p, q)
        if (size < FLAT) fail(CalculatorError.SINGULAR_MATRIX)
        val perUnit = speed / reach
        val phase = atan2(q, p) - perUnit * center
        val a = result(size * height)
        val b = result(perUnit)
        val c = result(atan2(sin(phase), cos(phase)))
        val middle = result(d * height)
        return RegressionFit(
            regressionCoefficients(listOf(a, b, c, middle)),
            "${coefficient(a)}*sin(${coefficient(b)}X+${coefficient(c)})+${coefficient(middle)}", emptyMap()
        ) { x ->
            val angle = speed * (requireSupportedDouble(x) - center) / reach
            decimal((p * sin(angle) + q * cos(angle) + d) * height)
        }
    }

    /** The sine, cosine and constant parts that fit best at one [speed], with their squared residuals. */
    private fun waveOf(speed: Double): Pair<DoubleArray, Double>? {
        work.step(targets.size)
        val sines = DoubleArray(times.size) { sin(speed * times[it]) }
        val cosines = DoubleArray(times.size) { cos(speed * times[it]) }
        val total = weights.sum()
        fun mean(values: DoubleArray): Double = values.indices.sumOf { weights[it] * values[it] } / total
        val (sine, cosine, target) = listOf(mean(sines), mean(cosines), mean(targets))
        var ss = 0.0
        var sc = 0.0
        var cc = 0.0
        var sy = 0.0
        var cy = 0.0
        for (i in targets.indices) {
            val s = sines[i] - sine
            val c = cosines[i] - cosine
            val y = targets[i] - target
            ss += weights[i] * s * s
            sc += weights[i] * s * c
            cc += weights[i] * c * c
            sy += weights[i] * s * y
            cy += weights[i] * c * y
        }
        val divisor = ss * cc - sc * sc
        if (!(divisor > 1E-12 * ss * cc)) return null
        val p = (sy * cc - cy * sc) / divisor
        val q = (cy * ss - sy * sc) / divisor
        val d = target - p * sine - q * cosine
        val error = targets.indices.sumOf { i -> (targets[i] - p * sines[i] - q * cosines[i] - d).let { weights[i] * it * it } }
        return doubleArrayOf(p, q, d) to error
    }

    private fun result(value: Double): BigDecimal {
        if (value == 0.0) return BigDecimal.ZERO
        return rounded(decimal(value))
    }

    private companion object {
        const val LOGISTIC_PARAMETERS = 3
        const val SINE_PARAMETERS = 4
        const val LOGISTIC_STARTS = 6

        /** A valley of the error is about as wide as one wave more or less in the data, which is 16 scans. */
        const val SCANS_PER_WAVE = 16

        /** A wave smaller than this part of the largest y is rounding. */
        const val FLAT = 1E-12

        /** Steepness and middles of the curves to start from, where the data reach from −1 to 1. */
        val STEEPNESS = listOf(0.5, 1.0, 2.0, 4.0, 8.0, 16.0, 40.0).flatMap { listOf(it, -it) }
        val MIDDLES = listOf(-3.0, -1.5, -0.75, -0.5, -0.25, 0.0, 0.25, 0.5, 0.75, 1.5, 3.0)
    }
}
