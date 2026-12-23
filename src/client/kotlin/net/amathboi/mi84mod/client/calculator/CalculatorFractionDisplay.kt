package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.BigInteger

/** MODE Fraction Type, or the form a fraction was shown in. */
enum class FractionForm { IMPROPER, MIXED }

/**
 * Text of fraction answers. History rows keep `n/d` or `U_n/d`, also inside a complex value or a list;
 * the LCD and the entry line use the matching template token. Like [CalculatorNumberFormat] this only
 * reads values. Rules and evidence: docs/reference/fractions.md.
 */
internal object CalculatorFractionDisplay {
    /** Significant digits that must agree before `►Frac` and the toggles replace a decimal. */
    const val CONVERSION_DIGITS = 11

    /** Auto only recognizes a fraction behind the rounding of the engine's functions. */
    const val AUTO_DIGITS = 14

    private const val LARGEST_WHOLE = 999
    private const val WHOLE_MARK = '_'

    /** A sign belongs to the fraction only where no operand stands before it. */
    private val shownFraction = Regex("((?<![^{ ])-)?(?:(\\d+)$WHOLE_MARK)?(\\d+)/(\\d+)")

    /**
     * [value] as a fraction, or null when it is whole, has no fraction within the limits, or would
     * need too large a whole part. [exact] is preferred where it is known and within the limits.
     */
    fun text(value: BigDecimal, form: FractionForm, digits: Int, exact: ExactFraction? = null): String? {
        val fraction = exact?.takeIf(ExactFraction::isShowable) ?: ExactFraction.near(value, digits) ?: return null
        if (fraction.denominator == BigInteger.ONE) return null
        val (whole, rest) = fraction.numerator.abs().divideAndRemainder(fraction.denominator)
        if (form == FractionForm.IMPROPER || whole.signum() == 0) return fraction.display()
        if (whole > BigInteger.valueOf(LARGEST_WHOLE.toLong())) return null
        val sign = if (fraction.numerator.signum() < 0) "-" else ""
        return "$sign$whole$WHOLE_MARK$rest/${fraction.denominator}"
    }

    /** The form of the fractions in a history [result], or null when it shows none. */
    fun shownForm(result: String): FractionForm? {
        val fractions = shownFraction.findAll(result)
        return when {
            fractions.none() -> null
            fractions.any { it.groups[2] != null } -> FractionForm.MIXED
            else -> FractionForm.IMPROPER
        }
    }

    /** [result] with every fraction as its editor token, which is also what the LCD draws stacked. */
    fun entryText(result: String): String = if ('/' !in result) result else shownFraction.replace(result) {
        val (sign, whole, numerator, denominator) = it.destructured
        if (whole.isEmpty()) "${CalculatorFunction.FRACTION.entryText}$sign$numerator,$denominator)"
        else "${CalculatorFunction.MIXED_FRACTION.entryText}$sign$whole,$numerator,$denominator)"
    }
}
