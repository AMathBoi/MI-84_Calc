package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.expm1
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.max
import kotlin.math.sqrt

/**
 * The functions of the DISTR menu for plain numbers, with their domains. A difference of two probabilities is
 * taken between the smaller pair of tails, and a tail is never 1 less a rounded value. Accuracy and the
 * comparison with TI: docs/reference/distributions.md.
 */
internal class ProbabilityDistributions(private val work: CalculationWork) {
    private val functions = IncompleteFunctions(work)

    fun value(function: CalculatorFunction, arguments: List<BigDecimal>): BigDecimal {
        fun last(count: Int) = arguments.takeLast(count)
        val result = when (function) {
            CalculatorFunction.NORMAL_DENSITY -> normalDensity(arguments)
            CalculatorFunction.NORMAL_PROBABILITY -> {
                val (mean, deviation) = normalShape(arguments, 2)
                between(arguments[0], arguments[1]) { from, to ->
                    between(normal(standard(from, mean, deviation)), normal(standard(to, mean, deviation)))
                }
            }
            CalculatorFunction.T_DENSITY -> tDensity(size(arguments[0]), freedom(arguments[1]))
            CalculatorFunction.T_PROBABILITY -> {
                val freedom = freedom(arguments[2])
                between(arguments[0], arguments[1]) { from, to -> between(t(from, freedom), t(to, freedom)) }
            }
            CalculatorFunction.CHI_SQUARE_DENSITY -> {
                val shape = freedom(arguments[1]) / 2.0
                positiveDensity(arguments[0], arguments[1], 0.5) { functions.gammaScale(shape, it / 2.0) / it }
            }
            CalculatorFunction.CHI_SQUARE_PROBABILITY -> {
                val shape = freedom(arguments[2]) / 2.0
                between(arguments[0], arguments[1]) { from, to ->
                    between(functions.gamma(shape, positive(from) / 2.0), functions.gamma(shape, positive(to) / 2.0))
                }
            }
            CalculatorFunction.F_DENSITY -> {
                val shape = last(2).map(::ratioFreedom)
                positiveDensity(arguments[0], arguments[1], 1.0) { at ->
                    val (x, y) = ratioParts(arguments[0], last(2))
                    functions.betaScale(shape[0], shape[1], x, y) / at
                }
            }
            CalculatorFunction.F_PROBABILITY -> {
                val shape = last(2).map(::ratioFreedom)
                between(arguments[0], arguments[1]) { from, to ->
                    fun tails(at: BigDecimal): Tails {
                        val (x, y) = ratioParts(at.max(BigDecimal.ZERO), last(2))
                        return functions.beta(shape[0], shape[1], x, y)
                    }
                    between(tails(from), tails(to))
                }
            }
            CalculatorFunction.BINOMIAL_DENSITY -> {
                val binomial = Binomial(arguments[0], arguments[1])
                binomial.density(whole(arguments[2]))
            }
            CalculatorFunction.BINOMIAL_PROBABILITY -> Binomial(arguments[0], arguments[1]).tails(arguments[2]).lower
            CalculatorFunction.POISSON_DENSITY -> poissonDensity(positiveNumber(arguments[0]), whole(arguments[1]))
            CalculatorFunction.POISSON_PROBABILITY -> {
                val mean = positiveNumber(arguments[0])
                val count = floor(arguments[1])
                if (count < 0.0) 0.0 else functions.gamma(count + 1.0, mean).upper
            }
            CalculatorFunction.GEOMETRIC_DENSITY -> {
                val probability = probability(arguments[0])
                val trial = whole(arguments[1])
                if (trial < 1.0) 0.0 else probability * failures(probability, trial - 1.0)
            }
            CalculatorFunction.GEOMETRIC_PROBABILITY -> {
                val probability = probability(arguments[0])
                val trial = floor(arguments[1])
                if (trial < 1.0) 0.0 else if (probability == 1.0) 1.0 else -expm1(trial * ln1p(-probability))
            }
            CalculatorFunction.INVERSE_T -> return inverseT(arguments[0], freedom(arguments[1]))
            CalculatorFunction.INVERSE_BINOMIAL -> return inverseBinomial(arguments[0], Binomial(arguments[1], arguments[2]))
            else -> error("Not a distribution: ${function.storage}")
        }
        return rounded(result)
    }

    /** binompdf( and binomcdf( without a last argument, for every count from 0 to all trials. */
    fun everyCount(function: CalculatorFunction, trials: BigDecimal, probability: BigDecimal): List<BigDecimal> {
        val binomial = Binomial(trials, probability)
        if (trials >= BigDecimal(CalculatorListValue.MAX_LIST_LENGTH)) fail(CalculatorError.INVALID_DIMENSION)
        return List(trials.toInt() + 1) { count ->
            work.step()
            rounded(
                if (function == CalculatorFunction.BINOMIAL_DENSITY) binomial.density(count.toDouble())
                else binomial.tails(BigDecimal(count)).lower
            )
        }
    }

    /** The value below which [area] lies, above which it lies, or both ends around the mean. */
    fun inverseNormal(area: BigDecimal, shape: List<BigDecimal>, tail: CalculatorSymbol): List<BigDecimal> {
        val (mean, deviation) = normalShape(shape, 0)
        fun at(lower: BigDecimal, upper: BigDecimal): BigDecimal {
            if (lower.signum() == 0) return LOWEST
            if (upper.signum() == 0) return HIGHEST
            val standard = BigDecimal.valueOf(symmetricInverse(lower, upper, { normal(it) }) { exp(-it * it / 2.0) / SQRT_TWO_PI })
            return mean.add(deviation.multiply(standard, CALCULATION_CONTEXT), CALCULATION_CONTEXT).round(PRECISION)
        }
        val other = BigDecimal.ONE.subtract(requireArea(area))
        return when (tail) {
            CalculatorSymbol.LEFT_TAIL -> listOf(at(area, other))
            CalculatorSymbol.RIGHT_TAIL -> listOf(at(other, area))
            else -> {
                val outside = other.divide(TWO)
                val inside = BigDecimal.ONE.subtract(outside)
                listOf(at(outside, inside), at(inside, outside))
            }
        }
    }

    private fun inverseT(area: BigDecimal, freedom: Double): BigDecimal {
        val other = BigDecimal.ONE.subtract(requireArea(area))
        if (area.signum() == 0) return LOWEST
        if (other.signum() == 0) return HIGHEST
        return rounded(symmetricInverse(area, other, { t(BigDecimal.valueOf(it), freedom) }) { tDensity(it, freedom) })
    }

    /** The fewest successes whose probability up to them reaches [area]. */
    private fun inverseBinomial(area: BigDecimal, binomial: Binomial): BigDecimal {
        val other = BigDecimal.ONE.subtract(requireArea(area))
        if (area.signum() == 0) fail(CalculatorError.DOMAIN)
        // A sum has 14 digits like an area typed from one. Only an area closer to 1 than those needs the other tail.
        fun reaches(count: BigDecimal): Boolean = binomial.tails(count).let {
            if (other < NEARLY_ALL) rounded(it.upper) <= other else rounded(it.lower) >= area
        }
        if (reaches(BigDecimal.ZERO)) return BigDecimal.ZERO
        var short = BigDecimal.ZERO
        var enough = binomial.trials
        while (enough.subtract(short) > BigDecimal.ONE) {
            work.step()
            val middle = short.add(enough).divideToIntegralValue(TWO)
            if (reaches(middle)) enough = middle else short = middle
        }
        return enough
    }

    /** One side of a distribution that is symmetric around 0: from 0 to [size], and beyond it. */
    private class Half(val sign: Int, val central: Double, val outer: Double)

    private fun between(from: Half, to: Half): Double {
        if (from.sign * to.sign <= 0) return from.central + to.central
        val (near, far) = if (from.sign > 0) from to to else to to from
        return if (far.central < near.outer) far.central - near.central else near.outer - far.outer
    }

    private fun between(from: Tails, to: Tails): Double =
        if (to.lower < from.upper) to.lower - from.lower else from.upper - to.upper

    /** Reversed limits give the opposite probability, as on the reference. */
    private inline fun between(from: BigDecimal, to: BigDecimal, probability: (BigDecimal, BigDecimal) -> Double): Double =
        if (from <= to) max(0.0, probability(from, to)) else -max(0.0, probability(to, from))

    private fun standard(value: BigDecimal, mean: BigDecimal, deviation: BigDecimal): BigDecimal =
        value.subtract(mean, CALCULATION_CONTEXT).divide(deviation, CALCULATION_CONTEXT)

    private fun normal(at: BigDecimal): Half {
        val half = at.multiply(at, CALCULATION_CONTEXT).divide(TWO, CALCULATION_CONTEXT).toDouble()
        if (half < TINY) return nearCenter(at, 1.0 / SQRT_TWO_PI)
        val tails = functions.gamma(0.5, half)
        return Half(at.signum(), tails.lower / 2.0, tails.upper / 2.0)
    }

    private fun normal(at: Double) = normal(BigDecimal.valueOf(at))

    private fun nearCenter(at: BigDecimal, density: Double): Half {
        val central = density * abs(at.toDouble())
        return Half(at.signum(), central, 0.5 - central)
    }

    private fun t(at: BigDecimal, freedom: Double): Half {
        if (freedom >= NORMAL_FREEDOM) return normal(at)
        val ratio = at.multiply(at, CALCULATION_CONTEXT).divide(BigDecimal.valueOf(freedom), CALCULATION_CONTEXT).toDouble()
        if (ratio < TINY) return nearCenter(at, tDensity(0.0, freedom))
        if (ratio > FAR_RATIO) {
            // So far out the tail is a pure power of the distance.
            val steps = ln(size(at)) - 0.5 * ln(freedom) - 0.5 * ln(FAR_RATIO)
            val outer = tTails(FAR_RATIO, freedom).lower / 2.0 * exp(-freedom * steps)
            return Half(at.signum(), 0.5 - outer, outer)
        }
        val tails = tTails(ratio, freedom)
        return Half(at.signum(), tails.upper / 2.0, tails.lower / 2.0)
    }

    private fun tTails(ratio: Double, freedom: Double): Tails =
        functions.beta(freedom / 2.0, 0.5, 1.0 / (1.0 + ratio), ratio / (1.0 + ratio))

    private fun tDensity(size: Double, freedom: Double): Double {
        val half = freedom / 2.0
        val top = half * ln1p(0.5 / half) - 0.5 + IncompleteFunctions.stirlingRemainder(half + 0.5) -
            IncompleteFunctions.stirlingRemainder(half)
        return exp(top - (half + 0.5) * ln1p(size / freedom * size)) / SQRT_TWO_PI
    }

    private fun normalDensity(arguments: List<BigDecimal>): Double {
        val (mean, deviation) = normalShape(arguments, 1)
        val distance = standard(arguments[0], mean, deviation)
        val half = distance.multiply(distance, CALCULATION_CONTEXT).divide(TWO, CALCULATION_CONTEXT).toDouble()
        return exp(-half) / requireSupportedDouble(deviation) / SQRT_TWO_PI
    }

    /** χ² and F have no values below 0. At 0 their density is infinite, [atTwo] or 0 as [freedom] is below, at or above 2. */
    private inline fun positiveDensity(
        at: BigDecimal,
        freedom: BigDecimal,
        atTwo: Double,
        density: (Double) -> Double
    ): Double = when {
        at.signum() < 0 -> 0.0
        at.signum() > 0 -> density(requireSupportedDouble(at))
        freedom < TWO -> fail(CalculatorError.DOMAIN)
        else -> if (freedom > TWO) 0.0 else atTwo
    }

    /** The two parts of 1 that stand for an F value, each with its own digits. */
    private fun ratioParts(at: BigDecimal, freedom: List<BigDecimal>): Pair<Double, Double> {
        val ratio = requireSupportedDouble(
            at.multiply(freedom[0], CALCULATION_CONTEXT).divide(freedom[1], CALCULATION_CONTEXT)
        )
        return Pair(ratio / (1.0 + ratio), 1.0 / (1.0 + ratio))
    }

    private fun poissonDensity(mean: Double, count: Double): Double = when {
        count < 0.0 -> 0.0
        count == 0.0 -> exp(-mean)
        else -> functions.gammaScale(count, mean) / count
    }

    private fun failures(probability: Double, count: Double): Double =
        if (count == 0.0) 1.0 else exp(count * ln1p(-probability))

    private inner class Binomial(val trials: BigDecimal, probability: BigDecimal) {
        private val count = whole(trials).also { if (it < 1.0) fail(CalculatorError.DOMAIN) }
        private val success = probability(probability)
        private val failure = BigDecimal.ONE.subtract(probability).toDouble()

        fun density(successes: Double): Double = when {
            successes < 0.0 || successes > count -> 0.0
            success == 0.0 || failure == 0.0 -> if (successes == (if (success == 0.0) 0.0 else count)) 1.0 else 0.0
            successes == 0.0 -> exp(count * ln1p(-success))
            successes == count -> exp(count * ln1p(-failure))
            else -> functions.betaScale(successes, count - successes, success, failure) / successes * (count / (count - successes))
        }

        /** Of the probability of at most [successes], where a broken number of them counts as its whole part. */
        fun tails(successes: BigDecimal): Tails = when {
            successes.signum() < 0 -> Tails(0.0, 1.0)
            successes >= trials -> Tails(1.0, 0.0)
            else -> floor(successes).let { functions.beta(count - it, it + 1.0, failure, success) }
        }
    }

    /**
     * The value with [lower] below and [upper] above it. The part between it and 0, or beyond it, is matched on
     * logarithmic scales, where Newton's method also crosses many powers of ten. A bracket keeps every step.
     */
    private fun symmetricInverse(
        lower: BigDecimal,
        upper: BigDecimal,
        half: (Double) -> Half,
        density: (Double) -> Double
    ): Double {
        val sign = if (lower < upper) -1.0 else 1.0
        val outside = lower.min(upper)
        val inside = HALF.subtract(outside)
        if (inside.signum() == 0) return 0.0
        val matchesInside = inside < outside
        val target = requireSupportedDouble(if (matchesInside) inside else outside)
        var low = 0.0
        var high = Double.POSITIVE_INFINITY
        var at = 1.0
        var previous = Double.POSITIVE_INFINITY
        repeat(MAXIMUM_STEPS) {
            work.step()
            val found = half(at).let { if (matchesInside) it.central else it.outer }
            if (found == target) return sign * at
            if ((found < target) == matchesInside) low = at else high = at
            val change = ln(target / found) * found / (at * density(at)) * (if (matchesInside) 1.0 else -1.0)
            if (abs(change) < SETTLED || abs(change) < NEARLY_SETTLED && abs(change) >= previous) return sign * at * exp(change)
            previous = abs(change)
            val next = at * exp(change)
            at = when {
                next > low && next < high -> next
                high.isInfinite() -> at * GROWTH
                low == 0.0 -> at / GROWTH
                else -> sqrt(low) * sqrt(high)
            }
            if (at.isInfinite()) fail(CalculatorError.RESULT_TOO_LARGE)
        }
        fail(CalculatorError.ITERATIONS)
    }

    private fun normalShape(arguments: List<BigDecimal>, from: Int): Pair<BigDecimal, BigDecimal> {
        val deviation = arguments.getOrNull(from + 1) ?: BigDecimal.ONE
        if (deviation.signum() <= 0) fail(CalculatorError.DOMAIN)
        return Pair(arguments.getOrNull(from) ?: BigDecimal.ZERO, deviation)
    }

    private fun requireArea(area: BigDecimal): BigDecimal =
        area.also { if (it.signum() < 0 || it > BigDecimal.ONE) fail(CalculatorError.DOMAIN) }

    private fun probability(value: BigDecimal): Double = requireSupportedDouble(requireArea(value))

    private fun freedom(value: BigDecimal): Double = positiveNumber(value)

    private fun positiveNumber(value: BigDecimal): Double {
        if (value.signum() <= 0) fail(CalculatorError.DOMAIN)
        return requireSupportedDouble(value)
    }

    /** Half the degrees of freedom of an F value, whose two parts cannot be told apart beyond this size. */
    private fun ratioFreedom(value: BigDecimal): Double {
        if (value > LARGEST_RATIO_FREEDOM) fail(CalculatorError.UNSUPPORTED_VALUE)
        return freedom(value) / 2.0
    }

    private fun positive(value: BigDecimal): Double = value.max(BigDecimal.ZERO).toDouble()
    private fun size(value: BigDecimal): Double = abs(value.toDouble())

    /** A count that a Double holds exactly, so that neighbors stay different. */
    private fun whole(value: BigDecimal): Double {
        if (!RealScalarFunctions.isInteger(value)) fail(CalculatorError.DOMAIN)
        if (value.abs() > LARGEST_COUNT) fail(CalculatorError.UNSUPPORTED_VALUE)
        return value.toDouble()
    }

    /** A probability up to a count takes any limit, also `1E99` for every count. */
    private fun floor(value: BigDecimal): Double = value.setScale(0, RoundingMode.FLOOR).toDouble()

    /** To the 14 digits TI calculates with; a Double's last ones would turn .3087 into .30870000000000003. */
    private fun rounded(value: Double): BigDecimal = decimal(value).round(PRECISION)

    private companion object {
        val PRECISION = MathContext(14, RoundingMode.HALF_UP)
        val TWO = BigDecimal(2)
        val HALF = BigDecimal("0.5")
        val HIGHEST = BigDecimal("1E99")
        val LOWEST: BigDecimal = HIGHEST.negate()
        val LARGEST_COUNT = BigDecimal(1L shl 53)
        val LARGEST_RATIO_FREEDOM = BigDecimal("1E15")
        val NEARLY_ALL = BigDecimal("1E-10")
        val SQRT_TWO_PI = sqrt(IncompleteFunctions.TWO_PI)

        /** A squared distance this small leaves the density at the center unchanged. */
        const val TINY = 1.0e-32
        const val FAR_RATIO = 1.0e200

        /** The t distribution then differs from the normal one by less than a Double shows. */
        const val NORMAL_FREEDOM = 1.0e18
        const val MAXIMUM_STEPS = 200
        const val SETTLED = 1.0e-15
        const val NEARLY_SETTLED = 1.0e-9
        const val GROWTH = 1.0e3
    }
}
