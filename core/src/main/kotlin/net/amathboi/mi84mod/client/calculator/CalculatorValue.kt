package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/**
 * A value the calculator can currently compute. Matrices are in [CalculatorMatrixValue]; strings and
 * programs have no value type until their own feature sets implement them.
 */
sealed interface CalculatorValue

/** What a command such as `Fill(` answers when it only stores something. It is never Ans. */
data object CalculatorDone : CalculatorValue {
    const val TEXT = "Done"
}

/** A real or rectangular-complex scalar. A present imaginary part, even zero, means complex. */
data class CalculatorScalarValue(
    val real: BigDecimal,
    val imaginary: BigDecimal? = null
) : CalculatorValue {
    /** Zero for a real value. */
    val imaginaryPart: BigDecimal get() = imaginary ?: BigDecimal.ZERO

    fun realOrNull(): BigDecimal? = real.takeIf { imaginary == null }
}

/** A list element keeps the same real/rectangular-complex representation as scalar memory. */
data class CalculatorListValue(val values: List<CalculatorScalarValue>) : CalculatorValue {
    init { require(values.size <= MAX_LIST_LENGTH) { "List is too long" } }

    val dimension: Int get() = values.size
    val hasComplexValues: Boolean get() = values.any { it.imaginary != null }

    companion object { const val MAX_LIST_LENGTH = 999 }
}

/**
 * Why an evaluation failed. [tiType] is the TI-84 Plus CE error type, or null when MI-84 itself is
 * the limit: those entries must never be presented as a TI error.
 */
enum class CalculatorError(val tiType: String?, val explanation: String, val miTitle: String? = null) {
    SYNTAX("SYNTAX", "Check all arguments entered."),
    DIVISION_BY_ZERO("DIVIDE BY 0", "The calculation contains division by zero."),
    NONREAL_ANSWERS("NONREAL ANSWERS", "In REAL MODE, all calculations must result in a real number."),
    DOMAIN("DOMAIN", "A value is not allowed in this function or command."),
    ARGUMENT("ARGUMENT", "Check the number of arguments."),
    DATA_TYPE("DATA TYPE", "This value or variable is the wrong type."),
    RESULT_TOO_LARGE("OVERFLOW", "The result is beyond the calculator's range."),
    ILLEGAL_NEST("ILLEGAL NEST", "A command or function cannot be used inside itself this way."),
    INCREMENT("INCREMENT", "The start must not be greater than the end."),
    TOLERANCE("TOLERANCE NOT MET", "The integral does not settle within its tolerance."),
    BOUND("BOUND", "The lower bound must be less than the upper bound."),
    BAD_GUESS("BAD GUESS", "The guess must be between the bounds, where the function is defined."),
    NO_SIGN_CHANGE("NO SIGN CHANGE", "No change of sign was found. Try another guess or bounds."),
    ITERATIONS("ITERATIONS", "No solution within the number of steps allowed. Change the guess or bounds."),
    SINGULARITY("SINGULARITY", "The sign changes at a gap or pole, not at a solution."),
    INVALID_DIMENSION("INVALID DIMENSION", "This size or position does not fit the list or matrix."),
    DIMENSION_MISMATCH("DIMENSION MISMATCH", "These lists or matrices have sizes that do not fit."),
    SINGULAR_MATRIX("SINGULAR MATRIX", "This matrix has no inverse, or these values fit no single curve."),
    UNDEFINED("UNDEFINED", "This variable is not currently defined."),
    STAT("STAT", "These values or frequencies do not suit this calculation."),
    MEMORY("MEMORY", "A matrix can hold at most 400 elements."),
    INVALID("INVALID", "The number must lie between Xmin and Xmax, or within the range of T or θ in WINDOW."),
    WINDOW_RANGE("WINDOW RANGE", "The step must lead from the start to the end, in at most 5000 steps."),
    BREAK("BREAK", "The calculation was stopped."),
    RESULT_OUT_OF_RANGE(null, "The value is too close to zero for MI-84.", "TOO SMALL"),
    UNSUPPORTED_LIST(null, "MI-84 cannot calculate this list form yet.", "LIST FORM"),
    UNSUPPORTED_VALUE(null, "MI-84 cannot use this function with these values yet.", "NOT SUPPORTED"),
    WORK_LIMIT(null, "This needs more steps than MI-84 allows.", "TOO LONG");

    init { require((tiType == null) != (miTitle == null)) { "Exactly one title is required" } }

    /** Whether it means that the expression has no real value there, which other values may have. */
    val isUndefinedPoint: Boolean
        get() = when (this) {
            DIVISION_BY_ZERO, NONREAL_ANSWERS, DOMAIN, SINGULAR_MATRIX, RESULT_TOO_LARGE, RESULT_OUT_OF_RANGE -> true
            else -> false
        }

    val title: String get() = tiType?.let { "ERROR: $it" } ?: "MI-84: $miTitle"
}

/** Where an evaluation failed, as an insertion position in the text the user can edit. */
sealed interface CalculatorErrorLocation {
    data class Entry(val position: Int) : CalculatorErrorLocation
    data class YEquation(val function: CalculatorEquationName, val position: Int) : CalculatorErrorLocation

    /** The value of a WINDOW row. */
    data class WindowField(val field: CalculatorWindowVariable) : CalculatorErrorLocation

    /** The lists of a plot, counted from 0, in STAT PLOT. */
    data class StatPlot(val index: Int) : CalculatorErrorLocation

    /** In the Numeric Solver's equation; [side] 0 is E1 and 1 is E2. */
    data class SolverEquation(val side: Int, val position: Int) : CalculatorErrorLocation

    /** The failing text was not traced to an editable position; it must not be guessed. */
    data object Unknown : CalculatorErrorLocation
}

/** A failure with a specific reported error. [position] indexes the text the throwing parser read. */
internal class CalculatorEvaluationException(
    val error: CalculatorError,
    val position: Int? = null
) : IllegalArgumentException(error.title) {
    fun at(fallback: Int) =
        if (position != null) this else CalculatorEvaluationException(error, fallback)
}

/** A failure that already knows its place in the text the user can edit. */
internal class LocatedFailure(val failure: CalculatorEvaluation.Failure) :
    IllegalArgumentException(failure.error.title)

internal fun fail(error: CalculatorError): Nothing = throw CalculatorEvaluationException(error)

/**
 * Outcome of one evaluation. A success's display text is what the LCD and history show; the typed
 * value keeps full precision and is the only source for Ans, stores and list cells.
 */
sealed interface CalculatorEvaluation {
    data class Success(
        val value: CalculatorValue,
        val display: String
    ) : CalculatorEvaluation

    data class Failure(
        val error: CalculatorError,
        val location: CalculatorErrorLocation = CalculatorErrorLocation.Unknown
    ) : CalculatorEvaluation

    /** The scalar result, or null for failures and every other value. */
    fun scalarOrNull(): CalculatorScalarValue? =
        (this as? Success)?.value as? CalculatorScalarValue
}
