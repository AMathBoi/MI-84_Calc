package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.BigInteger

/** Reduced rational value used only to present fraction results. */
internal class ExactFraction private constructor(
    val numerator: BigInteger,
    val denominator: BigInteger
) {
    fun add(other: ExactFraction): ExactFraction =
        of(
            numerator.multiply(other.denominator).add(other.numerator.multiply(denominator)),
            denominator.multiply(other.denominator)
        )

    fun subtract(other: ExactFraction): ExactFraction =
        add(of(other.numerator.negate(), other.denominator))

    fun multiply(other: ExactFraction): ExactFraction =
        of(numerator.multiply(other.numerator), denominator.multiply(other.denominator))

    fun divide(other: ExactFraction): ExactFraction {
        check(other.numerator.signum() != 0) { "Division by zero" }
        return of(numerator.multiply(other.denominator), denominator.multiply(other.numerator))
    }

    fun negate(): ExactFraction = of(numerator.negate(), denominator)

    fun abs(): ExactFraction = of(numerator.abs(), denominator)

    fun pow(exponent: Int): ExactFraction = when {
        exponent == 0 -> ONE
        exponent > 0 -> of(numerator.pow(exponent), denominator.pow(exponent))
        else -> {
            check(numerator.signum() != 0) { "Division by zero" }
            of(denominator.pow(-exponent), numerator.pow(-exponent))
        }
    }

    /** Whether the calculator shows this value as a fraction rather than a decimal. */
    fun isShowable(): Boolean = numerator.abs() <= LARGEST_NUMERATOR && denominator <= LARGEST_DENOMINATOR

    fun display(): String =
        if (denominator == BigInteger.ONE) numerator.toString()
        else "$numerator/$denominator"

    companion object {
        val ONE = of(BigInteger.ONE, BigInteger.ONE)
        private val LARGEST_NUMERATOR = BigInteger.valueOf(999_999)
        private val LARGEST_DENOMINATOR = BigInteger.valueOf(9_999)

        /** Decimal exponents of the smallest and largest showable values, 1/9999 and 999999. */
        private val SHOWABLE_EXPONENTS = -4..5

        /**
         * The first continued-fraction convergent of [value] that is showable and differs by less than
         * one unit of its [digits]th significant digit, or null. Nothing is calculated from it.
         */
        fun near(value: BigDecimal, digits: Int): ExactFraction? {
            if (value.signum() == 0) return of(BigInteger.ZERO, BigInteger.ONE)
            val exponent = value.precision() - value.scale() - 1
            if (exponent !in SHOWABLE_EXPONENTS) return null
            val size = value.abs()
            val tolerance = BigDecimal.ONE.scaleByPowerOfTen(exponent - digits + 1)
            var (rest, divisor) = fromDecimal(size).let { it.numerator to it.denominator }
            var previous = BigInteger.ONE to BigInteger.ZERO
            var current = BigInteger.ZERO to BigInteger.ONE
            while (divisor.signum() != 0) {
                val (quotient, remainder) = rest.divideAndRemainder(divisor)
                val next = quotient * previous.first + current.first to quotient * previous.second + current.second
                if (next.first > LARGEST_NUMERATOR || next.second > LARGEST_DENOMINATOR) return null
                val denominator = next.second.toBigDecimal()
                if ((size * denominator - next.first.toBigDecimal()).abs() < tolerance * denominator) {
                    return of(if (value.signum() < 0) next.first.negate() else next.first, next.second)
                }
                current = previous
                previous = next
                rest = divisor
                divisor = remainder
            }
            return null
        }

        fun of(numerator: BigInteger, denominator: BigInteger): ExactFraction {
            check(denominator.signum() != 0) { "Division by zero" }
            val sign = if (denominator.signum() < 0) BigInteger.ONE.negate() else BigInteger.ONE
            val signedNumerator = numerator.multiply(sign)
            val positiveDenominator = denominator.multiply(sign)
            val gcd = signedNumerator.gcd(positiveDenominator)
            return ExactFraction(
                signedNumerator.divide(gcd),
                positiveDenominator.divide(gcd)
            )
        }

        fun fromDecimal(value: BigDecimal): ExactFraction {
            val stripped = value.stripTrailingZeros()
            return if (stripped.scale() >= 0) {
                of(stripped.unscaledValue(), BigInteger.TEN.pow(stripped.scale()))
            } else {
                of(
                    stripped.unscaledValue().multiply(BigInteger.TEN.pow(-stripped.scale())),
                    BigInteger.ONE
                )
            }
        }
    }
}

/** Exact rational subset used only when a completed expression contains a FRAC template. */
internal class ExactFractionParser(
    private val expression: String,
    private val previousAnswer: () -> BigDecimal?,
    private val variableValue: (CalculatorVariable) -> BigDecimal?
) {
    private var index = 0

    fun parse(): ExactFraction {
        val result = parseSum()
        check(index == expression.length) { "Unsupported exact-fraction expression" }
        return result
    }

    private fun parseSum(): ExactFraction {
        var result = parseProduct()
        while (index < expression.length && expression[index] in "+-") {
            result = if (expression[index++] == '+') {
                result.add(parseProduct())
            } else {
                result.subtract(parseProduct())
            }
        }
        return result
    }

    private fun parseProduct(): ExactFraction {
        var result = parseUnary()
        while (index < expression.length) {
            result = when {
                expression[index] == '*' -> {
                    index++
                    result.multiply(parseUnary())
                }
                expression[index] == '/' -> {
                    index++
                    result.divide(parseUnary())
                }
                startsPrimaryAt(index) -> result.multiply(parseUnary())
                else -> return result
            }
        }
        return result
    }

    private fun parseUnary(): ExactFraction =
        if (index < expression.length && expression[index] == '-') {
            index++
            parseUnary().negate()
        } else {
            parsePower()
        }

    private fun parsePower(): ExactFraction {
        check(!ExpressionEditingTokens.startsSignedPower(expression, index)) { "Its value is enough for a fraction" }
        var base = parsePrimary()
        while (true) {
            val (sign, power) = CalculatorSymbol.powerSigns.entries.firstOrNull { expression.startsWith(it.key.storage, index) } ?: break
            base = base.pow(power)
            index += sign.storage.length
        }
        if (index >= expression.length || expression[index] != '^') return base
        index++
        val exponent = parseUnary()
        check(exponent.denominator == BigInteger.ONE) { "Fractional powers are not exact" }
        val integerExponent = exponent.numerator.intValueExact()
        check(integerExponent in -1_000..1_000) { "Exact exponent is too large" }
        return base.pow(integerExponent)
    }

    private fun parsePrimary(): ExactFraction {
        if (expression.startsWith(ANSWER_TOKEN, index)) {
            index += ANSWER_TOKEN.length
            return ExactFraction.fromDecimal(
                checkNotNull(previousAnswer()) { "No previous answer is available" }
            )
        }

        if (expression.startsWith(FRACTION_FUNCTION, index) ||
            expression.startsWith(MIXED_FRACTION_FUNCTION, index)
        ) {
            val function = if (expression.startsWith(MIXED_FRACTION_FUNCTION, index)) {
                MIXED_FRACTION_FUNCTION
            } else {
                FRACTION_FUNCTION
            }
            index += function.length
            check(index < expression.length && expression[index++] == '(')
            val arguments = parseArguments()
            check(index < expression.length && expression[index++] == ')')
            return when (function) {
                FRACTION_FUNCTION -> {
                    check(arguments.size == 2)
                    arguments[0].divide(arguments[1])
                }
                MIXED_FRACTION_FUNCTION -> {
                    check(arguments.size == 3)
                    val part = arguments[1].abs().divide(arguments[2].abs())
                    if (arguments[0].numerator.signum() < 0) {
                        arguments[0].subtract(part)
                    } else {
                        arguments[0].add(part)
                    }
                }
                else -> error("Unsupported exact function")
            }
        }

        if (index < expression.length) {
            CalculatorVariable.fromSymbol(expression[index])?.let { variable ->
                index++
                return ExactFraction.fromDecimal(
                    checkNotNull(variableValue(variable)) {
                        "Complex variables are not exact real fractions"
                    }
                )
            }
        }

        if (index < expression.length && expression[index] == '(') {
            index++
            val result = parseSum()
            check(index < expression.length && expression[index++] == ')')
            return result
        }

        val start = index
        while (index < expression.length && expression[index].isDigit()) index++
        check(start != index) { "Expected an exact integer" }
        return ExactFraction.of(
            BigInteger(expression.substring(start, index)),
            BigInteger.ONE
        )
    }

    private fun parseArguments(): List<ExactFraction> {
        val arguments = mutableListOf<ExactFraction>()
        do {
            arguments += parseSum()
            if (index >= expression.length || expression[index] != ',') break
            index++
        } while (true)
        return arguments
    }

    private fun startsPrimaryAt(position: Int): Boolean =
        position < expression.length && (
            expression[position].isDigit() ||
                expression[position] == '(' ||
                CalculatorVariable.fromSymbol(expression[position]) != null ||
                expression.startsWith(ANSWER_TOKEN, position) ||
                expression.startsWith(FRACTION_FUNCTION, position) ||
                expression.startsWith(MIXED_FRACTION_FUNCTION, position)
            )

    private companion object {
        val ANSWER_TOKEN = CalculatorSymbol.ANSWER.storage
        val FRACTION_FUNCTION = CalculatorFunction.FRACTION.storage
        val MIXED_FRACTION_FUNCTION = CalculatorFunction.MIXED_FRACTION.storage
    }
}
