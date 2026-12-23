package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.sqrt
import kotlin.math.withSign

/** Pure real counting and hyperbolic functions. Whole-number results are exact; every loop is bounded. */
internal object RealScalarFunctions {
    /** Accepts whole numbers and halves from -1/2 up, like the CE. */
    fun factorial(value: BigDecimal, context: MathContext): BigDecimal {
        val halves = value.add(value)
        if (!isInteger(halves) || halves < MINUS_ONE) fail(CalculatorError.DOMAIN)
        if (halves > MAX_FACTORIAL_HALVES) fail(CalculatorError.RESULT_TOO_LARGE)
        val doubled = halves.intValueExact()
        if (doubled % 2 == 0) {
            return BigDecimal((2..doubled / 2).fold(BigInteger.ONE) { product, factor -> product * factor.toBigInteger() })
        }
        // (m - 1/2)! = 1*3*...*(2m-1) * sqrt(pi) / 2^m, rounded once at the end.
        val m = (doubled + 1) / 2
        val oddProduct = (1..m).fold(BigInteger.ONE) { product, step -> product * (2 * step - 1).toBigInteger() }
        return BigDecimal(oddProduct).multiply(SQRT_PI)
            .divide(BigDecimal(BigInteger.ONE.shiftLeft(m)), context)
    }

    fun permutations(n: BigDecimal, r: BigDecimal): BigDecimal {
        requireCounts(n, r)
        if (r > n) return BigDecimal.ZERO
        val top = countable(n, r)
        // r! alone passes the size limit long before this many factors, so the loop always ends early.
        return BigDecimal(multiplied(BigInteger.ONE, r) { product, step ->
            product * (top - (step - 1).toBigInteger())
        })
    }

    fun combinations(n: BigDecimal, r: BigDecimal): BigDecimal {
        requireCounts(n, r)
        if (r > n) return BigDecimal.ZERO
        val smaller = r.min(n.subtract(r))
        val base = countable(n, smaller) - smaller.toBigInteger()
        // After each step the value is C(base + step, step): a whole number that only grows.
        return BigDecimal(multiplied(BigInteger.ONE, smaller) { result, step ->
            result * (base + step.toBigInteger()) / step.toBigInteger()
        })
    }

    private inline fun multiplied(
        start: BigInteger,
        count: BigDecimal,
        next: (BigInteger, Int) -> BigInteger
    ): BigInteger {
        var result = start
        var step = 0
        while (count > step.toBigDecimal()) {
            result = next(result, ++step)
            if (result.bitLength() > MAX_RESULT_BITS) fail(CalculatorError.RESULT_TOO_LARGE)
        }
        return result
    }

    private fun requireCounts(n: BigDecimal, r: BigDecimal) {
        if (listOf(n, r).any { !isInteger(it) || it.signum() < 0 }) fail(CalculatorError.DOMAIN)
    }

    /** [n] as an exact integer; one too long to expand can only be used to choose nothing. */
    private fun countable(n: BigDecimal, chosen: BigDecimal): BigInteger = when {
        chosen.signum() == 0 -> BigInteger.ZERO
        n.precision().toLong() - n.scale() > MAX_RESULT_DIGITS -> fail(CalculatorError.RESULT_TOO_LARGE)
        else -> n.toBigIntegerExact()
    }

    /** Infinite when the result is outside a Double. The angle mode never applies here. */
    fun hyperbolic(function: CalculatorFunction, argument: BigDecimal): Double {
        val value = requireSupportedDouble(argument)
        val size = abs(value)
        return when (function) {
            CalculatorFunction.HYPERBOLIC_SINE -> Math.sinh(value)
            CalculatorFunction.HYPERBOLIC_COSINE -> Math.cosh(value)
            CalculatorFunction.HYPERBOLIC_TANGENT -> Math.tanh(value)
            // ln1p forms keep small results that ln(1 + tiny) would round away.
            CalculatorFunction.INVERSE_HYPERBOLIC_SINE -> {
                val result = if (size > SQUARE_LIMIT) ln(size) + LN_TWO
                else ln1p(size + size * size / (1.0 + sqrt(1.0 + size * size)))
                result.withSign(value)
            }
            CalculatorFunction.INVERSE_HYPERBOLIC_COSINE -> {
                val excess = argument.subtract(BigDecimal.ONE)
                if (excess.signum() < 0) fail(CalculatorError.DOMAIN)
                val above = excess.toDouble()
                if (size > SQUARE_LIMIT) ln(size) + LN_TWO else ln1p(above + sqrt(above * (above + 2.0)))
            }
            CalculatorFunction.INVERSE_HYPERBOLIC_TANGENT -> {
                val gap = BigDecimal.ONE.subtract(argument.abs())
                if (gap.signum() <= 0) fail(CalculatorError.DOMAIN)
                (0.5 * ln1p(2.0 * size / gap.toDouble())).withSign(value)
            }
            else -> error("Not a hyperbolic function: ${function.storage}")
        }
    }

    fun isInteger(value: BigDecimal): Boolean = value.stripTrailingZeros().scale() <= 0

    /** The same size limit as powers, about twice the digits of the largest accepted factorial. */
    const val MAX_RESULT_DIGITS = 4_096L
    private const val MAX_RESULT_BITS = 13_606
    private const val SQUARE_LIMIT = 1.0e8
    private val LN_TWO = ln(2.0)
    private val MINUS_ONE = BigDecimal(-1)
    private val MAX_FACTORIAL_HALVES = BigDecimal(2_000)
    private val SQRT_PI = BigDecimal("1.77245385090551602729816748334114518279754945612238712821381")
}
