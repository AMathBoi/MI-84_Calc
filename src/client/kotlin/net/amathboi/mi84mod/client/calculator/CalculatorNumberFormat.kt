package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class NumberNotation { NORMAL, SCIENTIFIC, ENGINEERING }

/**
 * The MODE row for complex results. [REAL] also refuses a nonreal result of real operands; complex
 * operands are calculated in every mode and shown in rectangular form there.
 */
enum class ComplexFormat { REAL, RECTANGULAR, POLAR }

/**
 * LCD text for a calculated value. This only reads the value: nothing here may be parsed back into
 * Ans, a store or a list. Rules and evidence: docs/reference/number-display.md.
 */
object CalculatorNumberFormat {
    /** Digits a result shows at most. */
    const val RESULT_DIGITS = 10

    /** Digits of the TABLE bottom line, which ignores the display modes. */
    const val FULL_DIGITS = 14

    /** [decimals] is null for Float; otherwise the fixed decimals, as far as [digits] allows. */
    fun format(
        value: BigDecimal,
        notation: NumberNotation = NumberNotation.NORMAL,
        decimals: Int? = null,
        digits: Int = RESULT_DIGITS
    ): String {
        if (notation == NumberNotation.NORMAL) plain(value, decimals, digits)?.let { return it }
        return exponential(value, notation, decimals, digits)
    }

    /**
     * Graph coordinate in at most [TRACE_CHARACTERS]. Fix limits its decimals; trailing zeros are
     * always dropped and the notation setting does not apply. Beside another half of the LCD it [fits] fewer digits.
     */
    fun trace(value: Double, decimals: Int?, fits: (String) -> Boolean = { true }): String {
        if (!value.isFinite()) return "ERR"
        for (places in minOf(decimals ?: TRACE_DECIMALS, TRACE_DECIMALS) downTo 0) {
            val rounded = BigDecimal.valueOf(value).setScale(places, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
            if (rounded.length > TRACE_CHARACTERS) continue
            if (fits(rounded)) return rounded
            if (places == 0) return fitting(fits) { digits -> format(BigDecimal.valueOf(value), digits = digits) }
        }
        return "OVERFLOW"
    }

    /**
     * Text for a complex value, with [number] formatting each part. A part too small to matter beside
     * the other is shown as zero here; the value itself always keeps it.
     */
    fun complex(
        value: CalculatorScalarValue,
        format: ComplexFormat,
        degrees: Boolean,
        number: (BigDecimal) -> String
    ): String {
        val shown = CalculatorScalarValue(
            unlessNegligible(value.real, value.imaginaryPart),
            unlessNegligible(value.imaginaryPart, value.real)
        )
        if (format == ComplexFormat.POLAR) {
            val radius = number(ComplexScalarFunctions.magnitude(shown))
            return "${radius}e^(${number(ComplexScalarFunctions.angle(shown, degrees))}i)"
        }
        // A part of 1 is written as `i` alone, also where another part of 1 is `1.00` or `1E0`.
        val size = shown.imaginaryPart.abs()
        val coefficient = number(size)
            .takeUnless { it == "1" || (size - BigDecimal.ONE).abs() < NEGLIGIBLE_RATIO }.orEmpty()
        val imaginary = coefficient + CalculatorSymbol.IMAGINARY_UNIT.storage
        return when {
            shown.imaginaryPart.signum() == 0 -> "${number(shown.real)}+$imaginary"
            shown.real.signum() == 0 -> if (shown.imaginaryPart.signum() < 0) "-$imaginary" else imaginary
            shown.imaginaryPart.signum() < 0 -> "${number(shown.real)}-$imaginary"
            else -> "${number(shown.real)}+$imaginary"
        }
    }

    /** [value] as text of at most [length] characters that can be edited and read again, with up to [digits] of its digits. */
    fun entryText(value: BigDecimal, length: Int, digits: Int = FULL_DIGITS): String {
        for (kept in digits downTo 1) {
            val rounded = value.round(MathContext(kept)).stripTrailingZeros()
            val exponent = rounded.precision() - rounded.scale() - 1
            if (exponent in -length..length) rounded.toPlainString().let { if (it.length <= length) return it }
            val scientific = rounded.movePointLeft(exponent).toPlainString() + CalculatorSymbol.SCIENTIFIC_EXPONENT.storage + exponent
            if (scientific.length <= length) return scientific
        }
        error("No room for a number in $length characters")
    }

    private fun unlessNegligible(part: BigDecimal, other: BigDecimal): BigDecimal =
        if (part.abs() < other.abs().multiply(NEGLIGIBLE_RATIO)) BigDecimal.ZERO else part

    /** The longest text of at most [RESULT_DIGITS] digits that [fits], or the shortest one if none does. */
    fun fitting(fits: (String) -> Boolean, text: (digits: Int) -> String): String {
        for (digits in RESULT_DIGITS downTo 2) text(digits).let { if (fits(it)) return it }
        return text(1)
    }

    /** Ordinary digits, or null when Normal notation switches to an exponent. */
    private fun plain(value: BigDecimal, decimals: Int?, digits: Int): String? {
        if (value.signum() != 0 && value.abs() < SMALLEST_PLAIN) return null
        val rounded = rounded(value, decimals, digits)
        return if (wholeDigits(rounded) > digits) null else text(value, rounded, decimals)
    }

    private fun exponential(value: BigDecimal, notation: NumberNotation, decimals: Int?, digits: Int): String {
        val step = if (notation == NumberNotation.ENGINEERING) 3 else 1
        var exponent = if (value.signum() == 0) 0 else Math.floorDiv(value.precision() - value.scale() - 1, step) * step
        var mantissa = rounded(value.movePointLeft(exponent), decimals, digits)
        // Rounding can carry 9.99… to 10, or 999.9… to 1000 in engineering notation.
        if (wholeDigits(mantissa) > step) {
            exponent += step
            mantissa = rounded(value.movePointLeft(exponent), decimals, digits)
        }
        return "${text(value, mantissa, decimals)}E$exponent"
    }

    /** Whole digits use up the digit budget first; a carry such as 99.99 to 100 takes one more. */
    private fun rounded(value: BigDecimal, decimals: Int?, digits: Int): BigDecimal {
        fun at(whole: Int): BigDecimal {
            val room = (digits - whole).coerceAtLeast(0)
            return value.setScale(minOf(decimals ?: room, room), RoundingMode.HALF_UP)
        }
        val first = at(wholeDigits(value))
        return if (wholeDigits(first) > wholeDigits(value)) at(wholeDigits(first)) else first
    }

    private fun wholeDigits(value: BigDecimal): Int =
        if (value.signum() == 0) 0 else (value.precision() - value.scale()).coerceAtLeast(0)

    private fun text(value: BigDecimal, rounded: BigDecimal, decimals: Int?): String {
        val digits = (if (decimals == null) rounded.stripTrailingZeros() else rounded).toPlainString()
        // A negative value that rounds to nothing still shows its sign.
        return if (value.signum() < 0 && rounded.signum() == 0) "-$digits" else digits
    }

    private const val TRACE_CHARACTERS = 10
    private const val TRACE_DECIMALS = 6
    private val SMALLEST_PLAIN = BigDecimal("0.001")

    /** Below the digits of a Double, so only rounding residue such as sin(π) is left out. */
    private val NEGLIGIBLE_RATIO = BigDecimal("1E-15")
}
