package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/** Converts for `Math` functions, reporting magnitudes a Double cannot represent. */
internal fun requireSupportedDouble(value: BigDecimal): Double {
    val converted = value.toDouble()
    if (converted.isInfinite()) {
        fail(CalculatorError.RESULT_TOO_LARGE)
    }
    if (converted == 0.0 && value.compareTo(BigDecimal.ZERO) != 0) {
        fail(CalculatorError.RESULT_OUT_OF_RANGE)
    }
    return converted
}

/** The reference divides only for `0^-1`; every other power of zero that is not positive is a domain error. */
internal fun zeroPowerError(exponent: BigDecimal): CalculatorError =
    if (exponent.compareTo(BigDecimal.ONE.negate()) == 0) CalculatorError.DIVISION_BY_ZERO
    else CalculatorError.DOMAIN

/** A lone scalar passed to a list form is a wrong type; any other count is a wrong count. */
internal fun argumentCountError(function: CalculatorFunction, count: Int): CalculatorError =
    if (function.listArguments?.contains(count) == true) CalculatorError.DATA_TYPE
    else CalculatorError.ARGUMENT

/** The nearest Double as a stored value; a result no Double can hold is out of the calculator's range. */
internal fun decimal(value: Double): BigDecimal {
    if (!value.isFinite()) fail(CalculatorError.RESULT_TOO_LARGE)
    return BigDecimal.valueOf(value)
}

/** Rounding of every exact arithmetic step, for real values and for each complex component. */
internal val CALCULATION_CONTEXT = MathContext(34, RoundingMode.HALF_UP)

/** Real-only functions and powers. Complex operands never reach these rules. */
internal class RealFunctionEvaluator(private val usesDegrees: Boolean) {
    /** With [oddRoots] a negative [base] has the real power that a fraction with an odd denominator gives it: `(-8)^(1/3)` is -2. */
    fun power(base: BigDecimal, exponent: BigDecimal, oddRoots: Boolean = false): BigDecimal {
        if (base.signum() == 0 && exponent.signum() <= 0) fail(zeroPowerError(exponent))
        if (isInteger(exponent)) return integerPower(base, exponent)
        if (base.signum() < 0 && oddRoots) {
            val fraction = ExactFraction.near(exponent, ODD_ROOT_DIGITS)?.takeIf { it.denominator.testBit(0) }
                ?: fail(CalculatorError.NONREAL_ANSWERS)
            val size = power(base.negate(), exponent)
            return if (fraction.numerator.testBit(0)) size.negate() else size
        }
        val powered = Math.pow(requireSupportedDouble(base), requireSupportedDouble(exponent))
        if (powered.isInfinite()) fail(CalculatorError.RESULT_TOO_LARGE)
        if (powered.isNaN()) fail(CalculatorError.NONREAL_ANSWERS)
        if (powered == 0.0 && base.signum() != 0) fail(CalculatorError.RESULT_OUT_OF_RANGE)
        return BigDecimal.valueOf(powered)
    }

    private fun integerPower(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        // These bases need no size limit, however large the exponent is.
        if (base.signum() == 0) return BigDecimal.ZERO
        if (base.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ONE
        if (base.compareTo(BigDecimal.ONE.negate()) == 0) {
            return if (isEven(exponent)) BigDecimal.ONE else BigDecimal.ONE.negate()
        }
        val integerExponent = smallIntegerOrNull(exponent) ?: fail(CalculatorError.RESULT_TOO_LARGE)

        val magnitude = kotlin.math.abs(integerExponent.toLong())
        val estimatedPrecision = base.precision().toLong() * magnitude
        val estimatedScale = base.scale().toLong() * magnitude
        val estimatedPlainCharacters = if (estimatedScale >= 0L) {
            maxOf(estimatedPrecision, estimatedScale) + 2L
        } else {
            estimatedPrecision - estimatedScale + 1L
        }
        if (estimatedPlainCharacters > MAX_POWER_RESULT_CHARACTERS) {
            fail(CalculatorError.RESULT_TOO_LARGE)
        }

        val powered = base.pow(magnitude.toInt(), CALCULATION_CONTEXT)
        return if (integerExponent >= 0) {
            powered
        } else {
            BigDecimal.ONE.divide(powered, CALCULATION_CONTEXT)
        }
    }

    /** A whole number with trailing zeros is a multiple of ten; only the other digits are expanded. */
    private fun isEven(integer: BigDecimal): Boolean {
        val digits = integer.stripTrailingZeros()
        return digits.scale() < 0 || !digits.unscaledValue().testBit(0)
    }

    fun evaluate(
        function: CalculatorFunction,
        arguments: List<BigDecimal>
    ): BigDecimal {
        if (function == CalculatorFunction.FRACTION) {
            val denominator = arguments[1]
            if (denominator.compareTo(BigDecimal.ZERO) == 0) {
                fail(CalculatorError.DIVISION_BY_ZERO)
            }
            return arguments[0].divide(denominator, CALCULATION_CONTEXT)
        }
        if (function == CalculatorFunction.MIXED_FRACTION) {
            val denominator = arguments[2]
            if (denominator.compareTo(BigDecimal.ZERO) == 0) {
                fail(CalculatorError.DIVISION_BY_ZERO)
            }
            // A mixed number is made of whole parts, and only the whole number carries the sign.
            if (arguments.any { it.stripTrailingZeros().scale() > 0 } ||
                arguments[1].signum() < 0 || denominator.signum() < 0
            ) {
                fail(CalculatorError.SYNTAX)
            }
            val fractionalPart = arguments[1].divide(denominator, CALCULATION_CONTEXT)
            return if (arguments[0].signum() < 0) {
                arguments[0].subtract(fractionalPart, CALCULATION_CONTEXT)
            } else {
                arguments[0].add(fractionalPart, CALCULATION_CONTEXT)
            }
        }
        if (function in COORDINATE_FUNCTIONS) {
            val first = requireSupportedDouble(arguments[0])
            val second = requireSupportedDouble(arguments[1])
            val result = when (function) {
                CalculatorFunction.RECTANGULAR_TO_RADIUS -> Math.hypot(first, second)
                CalculatorFunction.RECTANGULAR_TO_ANGLE ->
                    inverseAngle(Math.atan2(second, first))
                CalculatorFunction.POLAR_TO_X ->
                    first * Math.cos(if (usesDegrees) Math.toRadians(second) else second)
                CalculatorFunction.POLAR_TO_Y ->
                    first * Math.sin(if (usesDegrees) Math.toRadians(second) else second)
                else -> error("Unsupported coordinate function: ${function.storage}")
            }
            requireFinite(result)
            return BigDecimal.valueOf(normalizeCoordinateResult(result))
        }
        if (function == CalculatorFunction.NOT) {
            return booleanResult(!isTrue(arguments.single()))
        }
        if (function == CalculatorFunction.ABSOLUTE_VALUE) {
            return arguments.single().abs()
        }
        if (function == CalculatorFunction.ROUND) {
            val scale = arguments.getOrNull(1)?.let(::decimalPlaceCount)
            return if (scale == null) {
                arguments.first().round(
                    MathContext(DEFAULT_ROUND_SIGNIFICANT_DIGITS, RoundingMode.HALF_UP)
                )
            } else {
                arguments.first().setScale(scale, RoundingMode.HALF_UP)
            }
        }
        if (function == CalculatorFunction.INTEGER_PART) {
            return arguments.single().setScale(0, RoundingMode.DOWN)
        }
        if (function == CalculatorFunction.FRACTIONAL_PART) {
            val value = arguments.single()
            return value.subtract(value.setScale(0, RoundingMode.DOWN), CALCULATION_CONTEXT)
        }
        if (function == CalculatorFunction.GREATEST_INTEGER) {
            return arguments.single().setScale(0, RoundingMode.FLOOR)
        }
        if (function == CalculatorFunction.MINIMUM || function == CalculatorFunction.MAXIMUM) {
            return if ((function == CalculatorFunction.MINIMUM && arguments[1] < arguments[0]) ||
                (function == CalculatorFunction.MAXIMUM && arguments[1] > arguments[0])
            ) arguments[1] else arguments[0]
        }
        if (function == CalculatorFunction.GREATEST_COMMON_DIVISOR ||
            function == CalculatorFunction.LEAST_COMMON_MULTIPLE
        ) {
            val left = nonnegativeGcdLcmArgument(arguments[0])
            val right = nonnegativeGcdLcmArgument(arguments[1])
            val gcd = left.gcd(right)
            return BigDecimal(
                if (function == CalculatorFunction.GREATEST_COMMON_DIVISOR) gcd
                else if (left.signum() == 0 || right.signum() == 0) BigInteger.ZERO
                else left.divide(gcd).multiply(right)
            )
        }
        if (function == CalculatorFunction.REMAINDER) {
            val dividend = integerArgument(arguments[0])
            val divisor = integerArgument(arguments[1])
            if (dividend.signum() < 0) fail(CalculatorError.DOMAIN)
            if (divisor.signum() == 0) {
                fail(CalculatorError.DIVISION_BY_ZERO)
            }
            if (divisor.signum() < 0) fail(CalculatorError.DOMAIN)
            return BigDecimal(dividend.remainder(divisor))
        }
        if (function == CalculatorFunction.LOG_BASE) {
            val value = requireSupportedDouble(arguments[0])
            val base = requireSupportedDouble(arguments[1])
            if (value == 0.0 || base == 0.0 || base == 1.0) fail(CalculatorError.DOMAIN)
            if (value < 0.0 || base < 0.0) fail(CalculatorError.NONREAL_ANSWERS)
            val result = Math.log(value) / Math.log(base)
            requireFinite(result)
            return BigDecimal.valueOf(result)
        }
        if (function == CalculatorFunction.NTH_ROOT || function == CalculatorFunction.INDEXED_ROOT) {
            val valueArgument =
                if (function == CalculatorFunction.INDEXED_ROOT) arguments[1] else arguments[0]
            val rootArgument =
                if (function == CalculatorFunction.INDEXED_ROOT) arguments[0] else arguments[1]
            val value = requireSupportedDouble(valueArgument)
            val root = requireSupportedDouble(rootArgument)
            if (root == 0.0) fail(CalculatorError.DOMAIN)
            if (value == 0.0 && root < 0.0) fail(CalculatorError.DIVISION_BY_ZERO)
            val result = if (value < 0.0) {
                if (!isInteger(rootArgument)) fail(CalculatorError.NONREAL_ANSWERS)
                val integerRoot = smallIntegerOrNull(rootArgument) ?: fail(CalculatorError.UNSUPPORTED_VALUE)
                if (integerRoot % 2 == 0) fail(CalculatorError.NONREAL_ANSWERS)
                -Math.pow(-value, 1.0 / integerRoot)
            } else {
                Math.pow(value, 1.0 / root)
            }
            requireFinite(result)
            return BigDecimal.valueOf(normalizeCoordinateResult(result))
        }
        if (function == CalculatorFunction.CUBE_ROOT) {
            val result = Math.cbrt(requireSupportedDouble(arguments.single()))
            requireFinite(result)
            return BigDecimal.valueOf(normalizeCoordinateResult(result))
        }
        if (function == CalculatorFunction.PERMUTATION || function == CalculatorFunction.COMBINATION) {
            return if (function == CalculatorFunction.PERMUTATION) {
                RealScalarFunctions.permutations(arguments[0], arguments[1])
            } else {
                RealScalarFunctions.combinations(arguments[0], arguments[1])
            }
        }
        if (function in CalculatorFunction.hyperbolic) {
            val result = RealScalarFunctions.hyperbolic(function, arguments.single())
            requireFinite(result)
            return BigDecimal.valueOf(result)
        }

        val argument = arguments.single()
        exactForwardTrig(function, argument)?.let {
            return BigDecimal.valueOf(it)
        }
        exactInverseTrig(function, argument)?.let {
            return BigDecimal.valueOf(it)
        }

        val value = requireSupportedDouble(argument)
        when (function) {
            CalculatorFunction.SQUARE_ROOT -> if (value < 0.0) fail(CalculatorError.NONREAL_ANSWERS)
            CalculatorFunction.COMMON_LOGARITHM, CalculatorFunction.NATURAL_LOGARITHM -> {
                if (value == 0.0) fail(CalculatorError.DOMAIN)
                if (value < 0.0) fail(CalculatorError.NONREAL_ANSWERS)
            }
            CalculatorFunction.INVERSE_SINE, CalculatorFunction.INVERSE_COSINE ->
                if (kotlin.math.abs(value) > 1.0) fail(CalculatorError.DOMAIN)
            else -> Unit
        }
        val angle = if (usesDegrees) Math.toRadians(value) else value
        val result = when (function) {
            CalculatorFunction.SINE -> Math.sin(angle)
            CalculatorFunction.COSINE -> Math.cos(angle)
            CalculatorFunction.TANGENT -> Math.tan(angle)
            CalculatorFunction.COMMON_LOGARITHM -> Math.log10(value)
            CalculatorFunction.NATURAL_LOGARITHM -> Math.log(value)
            CalculatorFunction.INVERSE_SINE -> inverseAngle(Math.asin(value))
            CalculatorFunction.INVERSE_COSINE -> inverseAngle(Math.acos(value))
            CalculatorFunction.INVERSE_TANGENT -> inverseAngle(Math.atan(value))
            CalculatorFunction.SQUARE_ROOT -> Math.sqrt(value)
            else -> error("Unsupported calculator function: ${function.storage}")
        }
        requireFinite(result)
        return BigDecimal.valueOf(result)
    }

    private fun requireFinite(value: Double) {
        if (!value.isFinite()) fail(CalculatorError.RESULT_TOO_LARGE)
    }

    private fun isInteger(value: BigDecimal): Boolean = RealScalarFunctions.isInteger(value)

    private fun smallIntegerOrNull(value: BigDecimal): Int? =
        try { value.intValueExact() } catch (_: ArithmeticException) { null }

    private fun integerArgument(value: BigDecimal): BigInteger =
        if (isInteger(value)) value.toBigIntegerExact() else fail(CalculatorError.DOMAIN)

    private fun decimalPlaceCount(value: BigDecimal): Int {
        return smallIntegerOrNull(value)?.takeIf { it in 0..9 } ?: fail(CalculatorError.DOMAIN)
    }

    private fun normalizeCoordinateResult(value: Double): Double {
        val nearestInteger = Math.rint(value)
        return when {
            kotlin.math.abs(value) < ANGLE_IDENTITY_EPSILON -> 0.0
            kotlin.math.abs(value - nearestInteger) < ANGLE_IDENTITY_EPSILON -> nearestInteger
            else -> value
        }
    }

    private fun nonnegativeGcdLcmArgument(value: BigDecimal): BigInteger {
        val integer = integerArgument(value)
        if (integer.signum() < 0) fail(CalculatorError.DOMAIN)
        if (integer > MAX_GCD_LCM_ARGUMENT) fail(CalculatorError.UNSUPPORTED_VALUE)
        return integer
    }

    private fun isTrue(value: BigDecimal): Boolean = value.compareTo(BigDecimal.ZERO) != 0

    private fun booleanResult(value: Boolean): BigDecimal =
        if (value) BigDecimal.ONE else BigDecimal.ZERO

    private fun inverseAngle(radians: Double): Double =
        if (usesDegrees) Math.toDegrees(radians) else radians

    private fun exactForwardTrig(function: CalculatorFunction, argument: BigDecimal): Double? {
        if (function !in TRIG_FUNCTIONS) return null
        val degrees = specialAngleDegrees(argument) ?: return null
        return when (function) {
            CalculatorFunction.SINE -> when (degrees) {
                0, 180 -> 0.0
                30, 150 -> 0.5
                45, 135 -> SQRT_TWO_OVER_TWO
                60, 120 -> SQRT_THREE_OVER_TWO
                90 -> 1.0
                210, 330 -> -0.5
                225, 315 -> -SQRT_TWO_OVER_TWO
                240, 300 -> -SQRT_THREE_OVER_TWO
                270 -> -1.0
                else -> null
            }
            CalculatorFunction.COSINE -> when (degrees) {
                0 -> 1.0
                30, 330 -> SQRT_THREE_OVER_TWO
                45, 315 -> SQRT_TWO_OVER_TWO
                60, 300 -> 0.5
                90, 270 -> 0.0
                120, 240 -> -0.5
                135, 225 -> -SQRT_TWO_OVER_TWO
                150, 210 -> -SQRT_THREE_OVER_TWO
                180 -> -1.0
                else -> null
            }
            CalculatorFunction.TANGENT -> when (degrees) {
                90, 270 -> fail(CalculatorError.DOMAIN)
                0, 180 -> 0.0
                30, 210 -> ONE_OVER_SQRT_THREE
                45, 225 -> 1.0
                60, 240 -> SQRT_THREE
                120, 300 -> -SQRT_THREE
                135, 315 -> -1.0
                150, 330 -> -ONE_OVER_SQRT_THREE
                else -> null
            }
            else -> null
        }
    }

    private fun exactInverseTrig(function: CalculatorFunction, argument: BigDecimal): Double? {
        val identities = when (function) {
            CalculatorFunction.INVERSE_SINE -> listOf(
                -1.0 to -90,
                -SQRT_THREE_OVER_TWO to -60,
                -SQRT_TWO_OVER_TWO to -45,
                -0.5 to -30,
                0.0 to 0,
                0.5 to 30,
                SQRT_TWO_OVER_TWO to 45,
                SQRT_THREE_OVER_TWO to 60,
                1.0 to 90
            )
            CalculatorFunction.INVERSE_COSINE -> listOf(
                -1.0 to 180,
                -SQRT_THREE_OVER_TWO to 150,
                -SQRT_TWO_OVER_TWO to 135,
                -0.5 to 120,
                0.0 to 90,
                0.5 to 60,
                SQRT_TWO_OVER_TWO to 45,
                SQRT_THREE_OVER_TWO to 30,
                1.0 to 0
            )
            CalculatorFunction.INVERSE_TANGENT -> listOf(
                -SQRT_THREE to -60,
                -1.0 to -45,
                -ONE_OVER_SQRT_THREE to -30,
                0.0 to 0,
                ONE_OVER_SQRT_THREE to 30,
                1.0 to 45,
                SQRT_THREE to 60
            )
            else -> return null
        }
        val degrees = identities.firstOrNull { (knownValue, _) ->
            argument.subtract(BigDecimal.valueOf(knownValue)).abs() <=
                INVERSE_IDENTITY_TOLERANCE
        }?.second ?: return null
        return if (usesDegrees) degrees.toDouble() else Math.toRadians(degrees.toDouble())
    }

    private fun specialAngleDegrees(argument: BigDecimal): Int? {
        if (usesDegrees) {
            var normalized = argument.remainder(FULL_TURN_DEGREES)
            if (normalized.signum() < 0) normalized = normalized.add(FULL_TURN_DEGREES)
            return SPECIAL_ANGLE_DEGREES.firstOrNull {
                normalized.compareTo(BigDecimal.valueOf(it.toLong())) == 0
            }
        }

        val normalized =
            ((Math.toDegrees(requireSupportedDouble(argument)) % 360.0) + 360.0) % 360.0
        return SPECIAL_ANGLE_DEGREES.firstOrNull {
            kotlin.math.abs(normalized - it) <= RADIAN_ANGLE_TOLERANCE_DEGREES ||
                kotlin.math.abs(normalized - it - 360.0) <= RADIAN_ANGLE_TOLERANCE_DEGREES
        }
    }

    private companion object {
        val TRIG_FUNCTIONS =
            setOf(CalculatorFunction.SINE, CalculatorFunction.COSINE, CalculatorFunction.TANGENT)
        val COORDINATE_FUNCTIONS = setOf(
            CalculatorFunction.RECTANGULAR_TO_RADIUS,
            CalculatorFunction.RECTANGULAR_TO_ANGLE,
            CalculatorFunction.POLAR_TO_X,
            CalculatorFunction.POLAR_TO_Y
        )
        const val MAX_POWER_RESULT_CHARACTERS = RealScalarFunctions.MAX_RESULT_DIGITS
        const val DEFAULT_ROUND_SIGNIFICANT_DIGITS = 10

        /** `.3333333333333` still counts as 1/3 for an odd root, and one digit less does not. */
        const val ODD_ROOT_DIGITS = 13
        const val RADIAN_ANGLE_TOLERANCE_DEGREES = 1.0e-10
        const val ANGLE_IDENTITY_EPSILON = 1.0e-12
        val FULL_TURN_DEGREES = BigDecimal("360")
        val INVERSE_IDENTITY_TOLERANCE = BigDecimal("1E-14")
        val SPECIAL_ANGLE_DEGREES =
            listOf(0, 30, 45, 60, 90, 120, 135, 150, 180, 210, 225, 240, 270, 300, 315, 330)
        val SQRT_TWO_OVER_TWO = Math.sqrt(0.5)
        val SQRT_THREE = Math.sqrt(3.0)
        val SQRT_THREE_OVER_TWO = SQRT_THREE / 2.0
        val ONE_OVER_SQRT_THREE = 1.0 / SQRT_THREE
        val MAX_GCD_LCM_ARGUMENT = BigDecimal("1000000000000").toBigInteger()
    }
}
