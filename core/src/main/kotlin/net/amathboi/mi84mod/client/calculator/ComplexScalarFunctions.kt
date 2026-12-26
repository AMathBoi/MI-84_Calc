package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Principal-value arithmetic on rectangular components. Sums, products, quotients and whole powers
 * round each component once at [CALCULATION_CONTEXT]; roots, logarithms and other powers use
 * Doubles. Results keep the complex type even when a component is zero.
 */
internal object ComplexScalarFunctions {
    fun add(left: CalculatorScalarValue, right: CalculatorScalarValue) = complex(
        left.real.add(right.real, CALCULATION_CONTEXT),
        left.imaginaryPart.add(right.imaginaryPart, CALCULATION_CONTEXT)
    )

    /** Exact, and real for a real value. */
    fun opposite(value: CalculatorScalarValue) =
        CalculatorScalarValue(value.real.negate(), value.imaginary?.negate())

    fun multiply(
        left: CalculatorScalarValue,
        right: CalculatorScalarValue,
        context: MathContext = CALCULATION_CONTEXT
    ) = complex(
        left.real.multiply(right.real)
            .subtract(left.imaginaryPart.multiply(right.imaginaryPart), context),
        left.real.multiply(right.imaginaryPart)
            .add(left.imaginaryPart.multiply(right.real), context)
    )

    fun divide(left: CalculatorScalarValue, right: CalculatorScalarValue): CalculatorScalarValue {
        if (isZero(right)) fail(CalculatorError.DIVISION_BY_ZERO)
        val numerator = multiply(left, conjugate(right))
        val denominator = squaredMagnitude(right)
        return complex(
            numerator.real.divide(denominator, CALCULATION_CONTEXT),
            numerator.imaginaryPart.divide(denominator, CALCULATION_CONTEXT)
        )
    }

    /** Either operand may be real, including two real operands without a real result. */
    fun power(base: CalculatorScalarValue, exponent: CalculatorScalarValue): CalculatorScalarValue {
        val realExponent = exponent.real.takeIf { exponent.imaginaryPart.signum() == 0 }
        if (isZero(base)) {
            if (realExponent == null) fail(CalculatorError.DOMAIN)
            if (realExponent.signum() <= 0) fail(zeroPowerError(realExponent))
            return complex(BigDecimal.ZERO, BigDecimal.ZERO)
        }
        if (realExponent != null) {
            if (RealScalarFunctions.isInteger(realExponent)) return wholePower(base, realExponent)
            // A square root is exact for the common cases, which e^(ln(z)/2) would only approach.
            if (realExponent.abs().compareTo(HALF) == 0) {
                val root = squareRoot(base)
                return if (realExponent.signum() > 0) root else divide(ONE, root)
            }
        }
        return exponential(multiply(exponent, naturalLogarithm(base)))
    }

    private fun wholePower(base: CalculatorScalarValue, exponent: BigDecimal): CalculatorScalarValue {
        // Powers of ±1 and ±i only turn, so any whole exponent is allowed.
        val quarterTurns = QUARTER_TURNS.indexOfFirst { (real, imaginary) ->
            base.real.compareTo(real) == 0 && base.imaginaryPart.compareTo(imaginary) == 0
        }
        if (quarterTurns >= 0) {
            val turns = quarterTurns * exponent.remainder(FOUR).intValueExact()
            val (real, imaginary) = QUARTER_TURNS[Math.floorMod(turns, QUARTER_TURNS.size)]
            return complex(real, imaginary)
        }
        val digits = logarithmOfMagnitude(base, 1.0 / ln(10.0), ::log10) * exponent.toDouble()
        if (digits > RealScalarFunctions.MAX_RESULT_DIGITS) fail(CalculatorError.RESULT_TOO_LARGE)
        if (digits < -RealScalarFunctions.MAX_RESULT_DIGITS) fail(CalculatorError.RESULT_OUT_OF_RANGE)
        // Beyond this the accumulated angle error would leave no correct digits.
        if (exponent.abs() > MAX_TURNING_EXPONENT) fail(CalculatorError.UNSUPPORTED_VALUE)
        var remaining = exponent.abs().longValueExact()
        var factor = base
        var result = ONE
        while (remaining > 0L) {
            if (remaining and 1L == 1L) result = multiply(result, factor, POWER_CONTEXT)
            remaining = remaining shr 1
            if (remaining > 0L) factor = multiply(factor, factor, POWER_CONTEXT)
        }
        return divide(if (exponent.signum() < 0) ONE else result, if (exponent.signum() < 0) result else ONE)
    }

    private fun exponential(value: CalculatorScalarValue): CalculatorScalarValue {
        val magnitude = exp(value.real.toDouble())
        if (magnitude == 0.0) fail(CalculatorError.RESULT_OUT_OF_RANGE)
        val angle = value.imaginaryPart.toDouble()
        return complex(decimal(magnitude * cos(angle)), decimal(magnitude * sin(angle)))
    }

    /** The root with a nonnegative real part; negative values give a positive imaginary root. */
    fun squareRoot(value: CalculatorScalarValue): CalculatorScalarValue {
        val (real, imaginary) = components(value)
        if (imaginary == 0.0) {
            val root = decimal(sqrt(abs(real)))
            return if (real < 0.0) complex(BigDecimal.ZERO, root) else complex(root, BigDecimal.ZERO)
        }
        // A quarter of the value keeps the magnitude finite; its root is doubled again below.
        val half = sqrt((abs(real) / 4.0 + Math.hypot(real / 4.0, imaginary / 4.0)) / 2.0)
        val other = abs(imaginary) / 8.0 / half
        val sign = if (imaginary < 0.0) -1.0 else 1.0
        return if (real >= 0.0) complex(decimal(2.0 * half), decimal(sign * 2.0 * other))
        else complex(decimal(2.0 * other), decimal(sign * 2.0 * half))
    }

    fun naturalLogarithm(value: CalculatorScalarValue): CalculatorScalarValue {
        if (isZero(value)) fail(CalculatorError.DOMAIN)
        return complex(decimal(logarithmOfMagnitude(value, 1.0, ::ln)), decimal(radians(value)))
    }

    private fun commonLogarithm(value: CalculatorScalarValue): CalculatorScalarValue {
        if (isZero(value)) fail(CalculatorError.DOMAIN)
        val scale = 1.0 / ln(10.0)
        return complex(decimal(logarithmOfMagnitude(value, scale, ::log10)), decimal(radians(value) * scale))
    }

    /** log|z| in the base of [log], whose natural logarithms are multiplied by [scale]. */
    private fun logarithmOfMagnitude(
        value: CalculatorScalarValue,
        scale: Double,
        log: (Double) -> Double
    ): Double {
        val (real, imaginary) = components(value)
        val larger = maxOf(abs(real), abs(imaginary))
        if (larger in 0.5..2.0) {
            // Near |z| = 1 the exact distance from 1 keeps digits that ln(hypot) would cancel.
            val excess = squaredMagnitudeExact(value).subtract(BigDecimal.ONE).toDouble()
            return 0.5 * ln1p(excess) * scale
        }
        val ratio = minOf(abs(real), abs(imaginary)) / larger
        return log(larger) + 0.5 * ln1p(ratio * ratio) * scale
    }

    fun magnitude(value: CalculatorScalarValue): BigDecimal =
        squaredMagnitude(value).sqrt(CALCULATION_CONTEXT)

    /** Principal angle in (-π, π]; zero has angle 0. Scaling keeps any two components comparable. */
    fun radians(value: CalculatorScalarValue): Double {
        if (isZero(value)) return 0.0
        val exponent = listOf(value.real, value.imaginaryPart).filter { it.signum() != 0 }
            .maxOf { it.precision() - it.scale() }
        return atan2(
            value.imaginaryPart.movePointLeft(exponent).toDouble(),
            value.real.movePointLeft(exponent).toDouble()
        )
    }

    fun angle(value: CalculatorScalarValue, degrees: Boolean): BigDecimal =
        radians(value).let { decimal(if (degrees) Math.toDegrees(it) else it) }

    fun conjugate(value: CalculatorScalarValue) =
        CalculatorScalarValue(value.real, value.imaginary?.negate())

    /** Functions whose complex rule differs from applying the real one to each component. */
    fun evaluate(
        function: CalculatorFunction,
        arguments: List<CalculatorScalarValue>
    ): CalculatorScalarValue = when (function) {
        // Rounded like the square root of a real value, so that abs(1+i)=√(2) holds.
        CalculatorFunction.ABSOLUTE_VALUE ->
            CalculatorScalarValue(decimal(requireSupportedDouble(magnitude(arguments[0]))))
        CalculatorFunction.FRACTION -> divide(arguments[0], arguments[1])
        CalculatorFunction.SQUARE_ROOT -> squareRoot(arguments[0])
        CalculatorFunction.NATURAL_LOGARITHM -> naturalLogarithm(arguments[0])
        CalculatorFunction.COMMON_LOGARITHM -> commonLogarithm(arguments[0])
        CalculatorFunction.LOG_BASE -> {
            val divisor = naturalLogarithm(arguments[1])
            if (isZero(divisor)) fail(CalculatorError.DOMAIN)
            divide(naturalLogarithm(arguments[0]), divisor)
        }
        CalculatorFunction.CUBE_ROOT -> root(arguments[0], CalculatorScalarValue(BigDecimal(3)))
        CalculatorFunction.INDEXED_ROOT -> root(arguments[1], arguments[0])
        CalculatorFunction.NTH_ROOT -> root(arguments[0], arguments[1])
        else -> error("Not a complex function: ${function.storage}")
    }

    private fun root(value: CalculatorScalarValue, index: CalculatorScalarValue): CalculatorScalarValue {
        if (isZero(index)) fail(CalculatorError.DOMAIN)
        return power(value, divide(index.copy(real = BigDecimal.ONE, imaginary = BigDecimal.ZERO), index))
    }

    private fun isZero(value: CalculatorScalarValue): Boolean =
        value.real.signum() == 0 && value.imaginaryPart.signum() == 0

    private fun complex(real: BigDecimal, imaginary: BigDecimal) = CalculatorScalarValue(real, imaginary)

    private fun squaredMagnitudeExact(value: CalculatorScalarValue): BigDecimal =
        value.real.multiply(value.real).add(value.imaginaryPart.multiply(value.imaginaryPart))

    private fun squaredMagnitude(value: CalculatorScalarValue): BigDecimal =
        value.real.multiply(value.real)
            .add(value.imaginaryPart.multiply(value.imaginaryPart), CALCULATION_CONTEXT)

    /** Doubles for both components; one far smaller than the other may become zero. */
    private fun components(value: CalculatorScalarValue): Pair<Double, Double> {
        val real = value.real.toDouble()
        val imaginary = value.imaginaryPart.toDouble()
        if (real.isInfinite() || imaginary.isInfinite()) fail(CalculatorError.RESULT_TOO_LARGE)
        if (real == 0.0 && imaginary == 0.0 && !isZero(value)) fail(CalculatorError.RESULT_OUT_OF_RANGE)
        return real to imaginary
    }

    private val ONE = CalculatorScalarValue(BigDecimal.ONE, BigDecimal.ZERO)
    private val HALF = BigDecimal("0.5")
    private val FOUR = BigDecimal(4)
    private val POWER_CONTEXT = MathContext(50, CALCULATION_CONTEXT.roundingMode)
    private val MAX_TURNING_EXPONENT = BigDecimal("1E15")
    private val QUARTER_TURNS = listOf(
        BigDecimal.ONE to BigDecimal.ZERO, BigDecimal.ZERO to BigDecimal.ONE,
        BigDecimal.ONE.negate() to BigDecimal.ZERO, BigDecimal.ZERO to BigDecimal.ONE.negate()
    )
}
