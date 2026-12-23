package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Degrees, minutes and seconds as one number of degrees, such as `30°15'30"`. [ScalarExpressionParser]
 * reads the entry and [text] writes the answer of `►DMS`. Rules and evidence:
 * docs/reference/test-and-angle.md.
 */
internal object DmsNotation {
    private val SECONDS_PER_DEGREE = BigDecimal(3600)
    private val SECONDS_PER_MINUTE = BigDecimal(60)

    /** From this size on the answer stays an ordinary number. */
    private val LARGEST = BigDecimal(1_000_000)
    private val SIX_DIGIT_DEGREES = BigDecimal(100_000)

    private val literal = run {
        val number = "(?:\\d+\\.?\\d*|\\.\\d+)(?:${CalculatorSymbol.SCIENTIFIC_EXPONENT.storage}-?\\d+)?"
        Regex("$number°$number'(?:$number\")?")
    }

    fun degrees(degrees: BigDecimal, minutes: BigDecimal, seconds: BigDecimal): BigDecimal =
        (degrees * SECONDS_PER_DEGREE + minutes * SECONDS_PER_MINUTE + seconds)
            .divide(SECONDS_PER_DEGREE, CALCULATION_CONTEXT)

    /** End of the complete entry that starts at [start], or null when none does. */
    fun literalEnd(expression: String, start: Int): Int? =
        literal.matchAt(expression, start)?.range?.last?.plus(1)

    /** [value] in all three parts, or null when it is too large for them. Only reads the value. */
    fun text(value: BigDecimal): String? {
        val size = value.abs()
        if (size >= LARGEST) return null
        val exact = size * SECONDS_PER_DEGREE
        // Rounding the whole amount first carries 59.9996 seconds into the minutes and degrees.
        val total = exact.setScale(
            if (exact < BigDecimal.ONE || size >= SIX_DIGIT_DEGREES) 2 else 3, RoundingMode.HALF_UP
        )
        val (degrees, rest) = total.divideAndRemainder(SECONDS_PER_DEGREE)
        val (minutes, seconds) = rest.divideAndRemainder(SECONDS_PER_MINUTE)
        val sign = if (value.signum() < 0) "-" else ""
        return "$sign${plain(degrees)}°${plain(minutes)}'${plain(seconds)}\""
    }

    private fun plain(part: BigDecimal): String = part.stripTrailingZeros().toPlainString()
}
