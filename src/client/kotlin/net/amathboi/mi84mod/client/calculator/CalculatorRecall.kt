package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext

/** The identity of one stored variable whose contents RCL can copy. */
sealed interface RecallSource {
    val label: String

    data class Scalar(val variable: CalculatorVariable) : RecallSource {
        override val label: String get() = variable.display
    }

    /** A built-in or existing user-named list, by its name in [CalculatorListMemory]. */
    data class NamedList(val name: String) : RecallSource {
        override val label: String get() = name
    }

    data class Matrix(val name: CalculatorMatrixName) : RecallSource {
        override val label: String get() = name.display
    }

    /** A Y function or a Window/Zoom setting, whose contents are expression text. */
    data class Expression(val variable: CalculatorNamedVariable) : RecallSource {
        override val label: String get() = variable.display
    }

    data class Statistic(val variable: CalculatorStatisticsVariable) : RecallSource {
        override val label: String get() = variable.display
    }

    /** The equation of the last regression, which is text like that of a Y function. */
    data object RegressionEquation : RecallSource {
        override val label = "RegEQ"
    }

    companion object {
        /** The variable [token] names, or null for functions, operators and constants. */
        fun of(token: CalculatorToken): RecallSource? = when (token) {
            is CalculatorVariable -> Scalar(token)
            is CalculatorListName -> NamedList(token.token)
            is CalculatorMatrixName -> Matrix(token)
            is CalculatorNamedVariable -> Expression(token)
            is CalculatorStatisticsVariable -> Statistic(token)
            is CalculatorFunction, is CalculatorSymbol, is CalculatorStatisticsCommand -> null
        }
    }
}

enum class RecallKind { REAL, COMPLEX, LIST, MATRIX, EXPRESSION }

/** Contents as editable expression text. Numbers are exact, never the rounded LCD text. */
data class RecallContent(val text: String, val kind: RecallKind)

/** Reads the stores for RCL and never writes them. */
object CalculatorRecall {
    /** Null when the source does not exist. An empty Y function has empty text. */
    fun contents(source: RecallSource): RecallContent? = when (source) {
        is RecallSource.Scalar -> CalculatorVariableMemory.value(source.variable).let {
            RecallContent(scalarText(it), if (it.imaginary == null) RecallKind.REAL else RecallKind.COMPLEX)
        }
        is RecallSource.NamedList -> CalculatorListMemory.value(source.name)?.let { list ->
            RecallContent(list.values.joinToString(",", "{", "}", transform = ::scalarText), RecallKind.LIST)
        }
        is RecallSource.Matrix -> CalculatorMatrixMemory.value(source.name)?.let { RecallContent(matrixText(it), RecallKind.MATRIX) }
        is RecallSource.Statistic -> CalculatorStatisticsMemory.current.values[source.variable]
            ?.let { RecallContent(numberText(it), RecallKind.REAL) }
        RecallSource.RegressionEquation -> CalculatorStatisticsMemory.current.equation?.let { RecallContent(it, RecallKind.EXPRESSION) }
        is RecallSource.Expression ->
            RecallContent(CalculatorDisplayMemory.storedExpression(source.variable).orEmpty(), RecallKind.EXPRESSION)
    }

    private fun matrixText(matrix: CalculatorMatrixValue): String = matrix.cells.chunked(matrix.columns)
        .joinToString("", "[", "]") { row -> row.joinToString(",", "[", "]", transform = ::numberText) }

    /** [value] as an editor shows it before it is changed: up to 14 digits. */
    fun shownText(value: CalculatorScalarValue): String =
        scalarText(CalculatorScalarValue(value.real.round(SHOWN_DIGITS), value.imaginary?.round(SHOWN_DIGITS)))

    /** [value] as it can be typed, with all its digits. */
    fun scalarText(value: CalculatorScalarValue): String {
        val imaginary = value.imaginary ?: return numberText(value.real)
        val magnitude = imaginary.abs()
        val coefficient = if (magnitude.compareTo(BigDecimal.ONE) == 0) "" else numberText(magnitude)
        val sign = if (imaginary.signum() < 0) "-" else if (value.real.signum() == 0) "" else "+"
        val real = if (value.real.signum() == 0) "" else numberText(value.real)
        return real + sign + coefficient + CalculatorSymbol.IMAGINARY_UNIT.storage
    }

    /** All digits of [value], with EE below 0.001 and from 10^10 up as the reference pastes them. */
    private fun numberText(value: BigDecimal): String {
        if (value.signum() == 0) return "0"
        val digits = value.stripTrailingZeros()
        val exponent = digits.precision() - digits.scale() - 1
        if (exponent in PLAIN_EXPONENTS) return digits.toPlainString()
        return digits.movePointLeft(exponent).toPlainString() +
            CalculatorSymbol.SCIENTIFIC_EXPONENT.storage + exponent
    }

    private val PLAIN_EXPONENTS = -3..9
    private val SHOWN_DIGITS = MathContext(14)
}
