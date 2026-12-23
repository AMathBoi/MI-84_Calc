package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/** What a finished solve asks its owner to show or store. Nothing has been stored yet. */
sealed interface SolverOutcome {
    /** [residual] is what E1-E2 still is at [root]. */
    data class Solved(val root: BigDecimal, val residual: BigDecimal) : SolverOutcome

    /** [residual] is E1-E2 at the guess, where it has a real value. */
    data class Failed(val failure: CalculatorEvaluation.Failure, val residual: BigDecimal? = null) : SolverOutcome
}

/** One press of SOLVE with everything it reads. An empty side counts as zero. */
class SolverCalculation(
    private val equation: List<String>,
    private val variable: CalculatorVariable,
    private val guess: BigDecimal,
    private val lower: BigDecimal,
    private val upper: BigDecimal,
    private val environment: CalculationSnapshot
) {
    fun run(work: CalculationWork): SolverOutcome {
        if (guess < lower || guess > upper) return failed(CalculatorError.BAD_GUESS)
        var residual: BigDecimal? = null
        return try {
            val sides = SolverEquation.read(equation, environment, work)
            fun difference(at: BigDecimal): BigDecimal? {
                val bindings = mapOf(variable to CalculatorScalarValue(at))
                val (left, right) = sides.map { it.valueOrNull(bindings) ?: return null }
                return left.subtract(right, CALCULATION_CONTEXT)
            }
            residual = difference(guess)
            val root = ExtremumAndRootMethods.root(guess, lower, upper, ::difference)
            SolverOutcome.Solved(root.at, root.residual)
        } catch (failure: LocatedFailure) {
            when (val error = failure.failure.error) {
                // Where the equation was being read when it was stopped says nothing about it.
                CalculatorError.BREAK, CalculatorError.WORK_LIMIT -> failed(error, residual)
                else -> SolverOutcome.Failed(failure.failure, residual)
            }
        } catch (failure: CalculatorEvaluationException) {
            failed(failure.error, residual)
        }
    }

    /** A failure of the search belongs to the variable's row, not to a place in the equation. */
    private fun failed(error: CalculatorError, residual: BigDecimal? = null) =
        SolverOutcome.Failed(CalculatorEvaluation.Failure(error, CalculatorErrorLocation.Entry(0)), residual)
}

/** Reading the two sides of the solver's equation. */
internal object SolverEquation {
    /** Both sides ready to be evaluated. Their failures point at E1 or E2. */
    fun read(equation: List<String>, environment: CalculatorEvaluationEnvironment, work: CalculationWork): List<Side> {
        val evaluator = CalculatorExpressionEvaluator(environment)
        return equation.mapIndexed { index, text ->
            located(index) { Side(index, evaluator.prepare(text.ifEmpty { "0" }, work)) }
        }
    }

    /**
     * The variables SOLVE can look for, in the order they appear, with Y functions replaced by
     * their text. Mistakes that no value of a variable can mend are reported right away.
     */
    fun variables(equation: List<String>, environment: CalculatorEvaluationEnvironment): List<CalculatorVariable> {
        val sides = read(equation, environment, CalculationWork(CalculationWork.FIELD_STEPS))
        sides.forEach { side ->
            try {
                side.valueOrNull(emptyMap())
            } catch (failure: LocatedFailure) {
                if (failure.failure.error in LASTING_ERRORS) throw failure
            }
        }
        return sides.flatMap { it.variables }.distinct()
    }

    class Side(private val index: Int, private val expression: CalculatorExpressionEvaluator.PreparedExpression) {
        val variables get() = expression.variables

        /** The real value, or null where there is none. */
        fun valueOrNull(bindings: Map<CalculatorVariable, CalculatorScalarValue>): BigDecimal? = located(index) {
            try {
                expression.evaluate(bindings).realOrNull()
            } catch (failure: LocatedFailure) {
                if (failure.failure.error.isUndefinedPoint) null else throw failure
            }
        }
    }

    private inline fun <T> located(side: Int, action: () -> T): T = try {
        action()
    } catch (failure: LocatedFailure) {
        val location = failure.failure.location
        if (location !is CalculatorErrorLocation.Entry) throw failure
        throw LocatedFailure(failure.failure.copy(location = CalculatorErrorLocation.SolverEquation(side, location.position)))
    }

    private val LASTING_ERRORS = setOf(
        CalculatorError.SYNTAX, CalculatorError.ARGUMENT, CalculatorError.ILLEGAL_NEST,
        CalculatorError.INVALID_DIMENSION, CalculatorError.UNSUPPORTED_LIST
    )
}

/** The variables an expression reads from memory; those bound by nDeriv(, fnInt(, seq( and so on are not. */
internal class FreeVariables(private val lists: CalculatorListStore) {
    fun of(expression: ExpandedExpression): List<CalculatorVariable> =
        linkedSetOf<CalculatorVariable>().also { scan(expression, 0, expression.text.length, emptySet(), it) }.toList()

    private fun scan(
        expression: ExpandedExpression,
        from: Int,
        until: Int,
        bound: Set<CalculatorVariable>,
        found: MutableSet<CalculatorVariable>
    ) {
        val text = expression.text
        var index = from
        while (index < until) {
            val call = expression.names[index]
            val function = CalculatorTokens.functionIdentifiers.startingAt(text, index)
            val name = names.startingAt(text, index)
            val exponent = CalculatorSymbol.SCIENTIFIC_EXPONENT.storage.takeIf {
                text.startsWith(it, index) && text.getOrNull(index - 1)?.let { digit -> digit.isDigit() || digit == '.' } == true
            }
            when {
                // The argument, which follows, takes the place of the variable.
                call != null -> {
                    scan(expression, index + 1, call.closing, bound + call.variable, found)
                    index = call.closing + 1
                }
                function != null && function.token in binding -> {
                    val arguments = arguments(text, index + function.text.length + 1, until)
                    // seq( with fewer arguments has only numbers.
                    val binds = function.token != CalculatorFunction.SEQUENCE || arguments.size >= 4
                    val variable = arguments.getOrNull(1)?.takeIf { binds }?.let { text.substring(it).singleOrNull() }
                        ?.let(CalculatorVariable::fromSymbol)
                    arguments.forEachIndexed { position, range ->
                        if (position != 1 || !binds) scan(
                            expression, range.first, range.last + 1,
                            if (position == 0 && variable != null) bound + variable else bound, found
                        )
                    }
                    index = (arguments.lastOrNull()?.last ?: index) + 1
                }
                function != null -> index += function.text.length
                name != null -> index += name.text.length
                exponent != null -> index += exponent.length
                text[index] == '@' -> index += 1 + (CalculatorListMemory.namedPrefix(text, index + 1, lists)?.length ?: 0)
                else -> {
                    CalculatorVariable.fromSymbol(text[index])?.takeIf { it !in bound }?.let(found::add)
                    index++
                }
            }
        }
    }

    private fun arguments(text: String, from: Int, until: Int): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var depth = 0
        var start = from
        for (position in from until until) {
            when (text[position]) {
                '(', '{', '[' -> depth++
                ')', '}', ']' -> if (--depth < 0) return ranges + listOf(start until position)
                ',' -> if (depth == 0) {
                    ranges += start until position
                    start = position + 1
                }
            }
        }
        return ranges + listOf(start until until)
    }

    private companion object {
        val binding = CalculatorFunction.boundNesting.keys + CalculatorFunction.SEQUENCE

        /** Names whose letters are not variables. */
        val names = CalculatorTokenTable(CalculatorSymbol.conversions + CalculatorSymbol.ANSWER + CalculatorListName.entries)
    }
}
