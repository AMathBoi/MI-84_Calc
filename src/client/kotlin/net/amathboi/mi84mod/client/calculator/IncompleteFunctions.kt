package net.amathboi.mi84mod.client.calculator

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.sqrt

/** Both parts of a total probability of 1. The part calculated by itself keeps its digits however small it is. */
internal class Tails(val lower: Double, val upper: Double) {
    fun swapped() = Tails(upper, lower)
}

/**
 * The incomplete gamma and beta functions that every distribution is made of. The powers in front of them are
 * written with Loader's deviance and Stirling remainder, so large arguments do not cancel each other. Every
 * term is a step of [work]. Method, sources and accuracy: docs/reference/distributions.md.
 */
internal class IncompleteFunctions(private val work: CalculationWork) {
    /** The gamma function up to and from [x], with shape [a] above 0. */
    fun gamma(a: Double, x: Double): Tails {
        if (x <= 0.0) return Tails(0.0, 1.0)
        if (x.isInfinite()) return Tails(1.0, 0.0)
        val scale = gammaScale(a, x)
        if (scale == 0.0) return if (x < a) Tails(0.0, 1.0) else Tails(1.0, 0.0)
        if (x <= a || x < SMALL_ARGUMENT) {
            val lower = scale * gammaSeries(a, x)
            return Tails(lower, 1.0 - lower)
        }
        val upper = scale / gammaFraction(a, x)
        return Tails(1.0 - upper, upper)
    }

    /**
     * The beta function up to and from [x]. [y] is 1 - [x], given by the caller because a difference would lose
     * the digits of a small one.
     */
    fun beta(a: Double, b: Double, x: Double, y: Double): Tails {
        if (x <= 0.0) return Tails(0.0, 1.0)
        if (y <= 0.0) return Tails(1.0, 0.0)
        if (a * y < b * x) return beta(b, a, y, x).swapped()
        val scale = betaScale(a, b, x, y)
        val lower = if (scale == 0.0) 0.0 else scale / betaFraction(a, b, x, y)
        return Tails(lower, 1.0 - lower)
    }

    /** `x^a e^-x / Γ(a)` */
    fun gammaScale(a: Double, x: Double): Double =
        if (x <= 0.0) 0.0 else sqrt(a / TWO_PI) * exp(-stirlingRemainder(a) - deviance(a, x))

    /** `x^a y^b / B(a,b)` */
    fun betaScale(a: Double, b: Double, x: Double, y: Double): Double {
        if (x <= 0.0 || y <= 0.0) return 0.0
        val total = a + b
        return sqrt(a * (b / total) / TWO_PI) * exp(
            stirlingRemainder(total) - stirlingRemainder(a) - stirlingRemainder(b) -
                deviance(a, total * x) - deviance(b, total * y)
        )
    }

    private fun gammaSeries(a: Double, x: Double): Double {
        var term = 1.0 / a
        var sum = term
        var divisor = a
        do {
            work.step()
            divisor += 1.0
            term *= x / divisor
            sum += term
        } while (term > sum * TERM_LIMIT)
        return sum
    }

    /** Legendre's fraction for the upper gamma function, whose terms stay positive from [x] = [a] on. */
    private fun gammaFraction(a: Double, x: Double): Double =
        fraction(x + 1.0 - a) { step -> Pair(-step * (step - a), x + 1.0 - a + 2.0 * step) }

    /** The fraction of DiDonato and Morris. Below the mean, where it is used, no two terms cancel. */
    private fun betaFraction(a: Double, b: Double, x: Double, y: Double): Double {
        val gap = a * y - b * x + 1.0
        return fraction(a * gap / (a + 1.0)) { step ->
            val place = a + 2.0 * step - 1.0
            Pair(
                ((a + step - 1.0) / place) * ((a + b + step - 1.0) / place) * step * (b - step) * x * x,
                step + step * (b - step) * x / place + (a + step) * (gap + step * (1.0 + y)) / (place + 2.0)
            )
        }
    }

    /** `first + a₁/(b₁ + a₂/(b₂ + …))` by Lentz, until a step no longer changes it. [term] gives each a and b. */
    private inline fun fraction(first: Double, term: (Double) -> Pair<Double, Double>): Double {
        var value = first
        var above = first
        var below = 0.0
        var step = 0.0
        while (true) {
            work.step()
            step += 1.0
            val (numerator, denominator) = term(step)
            below = 1.0 / (denominator + numerator * below)
            above = denominator + numerator / above
            val change = above * below
            value *= change
            if (!value.isFinite()) fail(CalculatorError.ITERATIONS)
            if (abs(change - 1.0) < CHANGE_LIMIT) return value
        }
    }

    companion object {
        const val TWO_PI = 2.0 * Math.PI

        /** Below this a gamma fraction needs many terms, and the series hardly any. */
        private const val SMALL_ARGUMENT = 0.3
        private const val TERM_LIMIT = 1.0e-17
        private const val CHANGE_LIMIT = 5.0e-16

        /** From here on five terms of the remainder's series are exact in a Double. */
        private const val SERIES_START = 16.0

        /** `ln Γ(z+1)` less Stirling's `(z+½) ln z - z + ½ ln 2π`. Small [z] are stepped up to the series. */
        fun stirlingRemainder(z: Double): Double {
            var sum = 0.0
            var at = z
            while (at < SERIES_START) {
                sum += (at + 0.5) * ln1p(1.0 / at) - 1.0
                at += 1.0
            }
            val w = 1.0 / (at * at)
            return sum + (1.0 / 12 - w * (1.0 / 360 - w * (1.0 / 1260 - w * (1.0 / 1680 - w / 1188)))) / at
        }

        /** `x ln(x/mean) + mean - x`, without the loss of digits where both are nearly equal. */
        fun deviance(x: Double, mean: Double): Double {
            val gap = x - mean
            if (abs(gap) >= 0.1 * (x + mean)) return x * ln(x / mean) + mean - x
            val ratio = gap / (x + mean)
            var sum = gap * ratio
            var power = 2.0 * x * ratio
            var odd = 1.0
            while (true) {
                power *= ratio * ratio
                odd += 2.0
                val next = sum + power / odd
                if (next == sum) return sum
                sum = next
            }
        }
    }
}
