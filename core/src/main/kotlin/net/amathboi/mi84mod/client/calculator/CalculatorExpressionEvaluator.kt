package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/** Everything an evaluation may observe or change. Stores own the data; evaluation owns none. */
interface CalculatorEvaluationEnvironment {
    val usesDegrees: Boolean
    val complexFormat: ComplexFormat
    val fractionForm: FractionForm

    /** Whether an entry with a fraction is answered with one, without a conversion. */
    val automaticFractions: Boolean

    /** The value of Ans, a scalar, list or matrix, or null when there is none. */
    val previousAnswer: CalculatorValue?

    /** The form Ans was shown in, or null when it was not shown as a fraction. */
    val previousAnswerForm: FractionForm?
    val lists: CalculatorListStore

    /** Where the random sequence stands. Evaluation draws from a copy and never moves it. */
    val randomState: Long

    /** Whose curves `FnOn` and `FnOff` count. */
    val graphType: GraphType

    fun scalar(variable: CalculatorVariable): CalculatorScalarValue

    /** Null while the matrix is undefined. */
    fun matrix(name: CalculatorMatrixName): CalculatorMatrixValue?

    /** Null while the last statistics command did not define it. */
    fun statistic(variable: CalculatorStatisticsVariable): BigDecimal?

    /** The expression behind a graph name, or null when it is currently undefined. */
    fun expressionFor(variable: CalculatorNamedVariable): String?
    fun formatNumber(value: BigDecimal): String
}

/**
 * A [result], what a command would store or draw, and the [randomState] after its draws, or null when it drew nothing. A failure changes none of them.
 */
internal data class CalculatedExpression(
    val result: CalculatorEvaluation,
    val listChanges: Map<String, CalculatorListValue> = emptyMap(),
    val matrixChanges: Map<CalculatorMatrixName, CalculatorMatrixValue> = emptyMap(),
    val statisticsChanges: StatisticsChanges? = null,
    val randomState: Long? = null,
    val drawing: DrawingChange? = null,
    val functions: FunctionSwitch? = null,
    val mode: ModeChoice? = null,
    val polarCoordinates: Boolean? = null
)

/**
 * An equation that is called with an argument, as in `Y₁(6)`. Its text ends before the `)` at [closing] and is
 * read with [variable] bound to the argument, which follows that `)` in parentheses of its own.
 */
internal data class EquationCall(val variable: CalculatorVariable, val closing: Int)

/**
 * An expression with its graph names expanded. [sources] maps every insertion position, including
 * the end, back to the text it came from, so an error can be placed where the user can edit it.
 * [names] are the positions of the `(` that opens each replaced name, with its call if it has an argument.
 */
internal class ExpandedExpression(
    val text: String,
    private val sources: List<CalculatorErrorLocation>,
    val names: Map<Int, EquationCall?>
) {
    /** Positions after an automatically supplied `)` belong to the end of the entry. */
    fun locate(position: Int?): CalculatorErrorLocation =
        position?.let { sources[it.coerceAtMost(sources.lastIndex)] } ?: CalculatorErrorLocation.Unknown
}

/** A graph name without a usable text: [location] is an undefined or circular name itself, or the bracket that is wrong in it. */
private class UnresolvedName(val location: CalculatorErrorLocation, val error: CalculatorError = CalculatorError.SYNTAX) :
    IllegalArgumentException()

/**
 * The shared typed evaluation path for real/complex scalars, lists and whole matrices, which one parser
 * reads. It expands graph names, keeps random draws apart until an evaluation succeeds, and shows results.
 */
internal class CalculatorExpressionEvaluator(private val environment: CalculatorEvaluationEnvironment) {
    /** Calculates without keeping the random draws; see [calculate]. */
    fun evaluate(
        expression: String,
        work: CalculationWork,
        reject: (CalculatorValue) -> CalculatorEvaluation.Failure? = { null }
    ): CalculatorEvaluation = calculate(expression, work, reject = reject).result

    /**
     * [reject] refuses a value the caller cannot use. Entry locations index [expression].
     * Only a [homeEntry] without a store arrow can convert its result, as `►Frac` does, or be a command.
     */
    fun calculate(
        expression: String,
        work: CalculationWork,
        homeEntry: Boolean = false,
        reject: (CalculatorValue) -> CalculatorEvaluation.Failure? = { null }
    ): CalculatedExpression {
        val random = CalculatorRandom(environment.randomState)
        if (homeEntry && CalculatorStoreCommands.positionIn(expression) == 0) return command(expression, random, work)
        val result = evaluate(expression, random, work, allowsConversion = homeEntry)
        if (result !is CalculatorEvaluation.Success) return CalculatedExpression(result)
        reject(result.value)?.let { return CalculatedExpression(it) }
        return CalculatedExpression(result, randomState = random.state.takeIf { it != environment.randomState })
    }

    private fun command(entry: String, random: CalculatorRandom, work: CalculationWork): CalculatedExpression = try {
        val changes = CalculatorStoreCommands(environment.lists, environment::matrix, environment.graphType, work) { argument ->
            when (val result = evaluate(entry.substring(argument), random, work)) {
                is CalculatorEvaluation.Success -> result.value
                is CalculatorEvaluation.Failure -> throw LocatedFailure(
                    (result.location as? CalculatorErrorLocation.Entry)
                        ?.let { result.copy(location = CalculatorErrorLocation.Entry(argument.first + it.position)) } ?: result
                )
            }
        }.run(entry)
        CalculatedExpression(
            CalculatorEvaluation.Success(CalculatorDone, CalculatorDone.TEXT),
            changes.lists,
            changes.matrices,
            changes.statistics,
            random.state.takeIf { it != environment.randomState },
            changes.drawing,
            changes.functions,
            changes.mode,
            changes.polarCoordinates
        )
    } catch (failure: LocatedFailure) {
        CalculatedExpression(failure.failure)
    } catch (failure: CalculatorEvaluationException) {
        CalculatedExpression(CalculatorEvaluation.Failure(failure.error))
    }

    private fun evaluate(
        expression: String,
        random: CalculatorRandom,
        work: CalculationWork,
        allowsConversion: Boolean = false
    ): CalculatorEvaluation {
        CalculatorStoreCommands.positionIn(expression)?.let { position ->
            return CalculatorEvaluation.Failure(CalculatorError.SYNTAX, CalculatorErrorLocation.Entry(position))
        }
        val expanded = try {
            expandNames(expression, work)
        } catch (failure: LocatedFailure) {
            return failure.failure
        }
        return try {
            val (value, conversion) = parser(expanded, random, work).parseEntry(allowsConversion)
            CalculatorEvaluation.Success(value, show(value, expanded, conversion))
        } catch (failure: CalculatorEvaluationException) {
            CalculatorEvaluation.Failure(failure.error, expanded.locate(failure.position))
        }
    }

    /** [expression] with its graph names replaced. */
    private fun expandNames(expression: String, work: CalculationWork): ExpandedExpression {
        val expanded = try {
            NameExpansion(work).expand(expression)
        } catch (failure: UnresolvedName) {
            throw LocatedFailure(CalculatorEvaluation.Failure(failure.error, failure.location))
        } catch (failure: CalculatorEvaluationException) {
            val location = failure.position?.let(CalculatorErrorLocation::Entry) ?: CalculatorErrorLocation.Unknown
            throw LocatedFailure(CalculatorEvaluation.Failure(failure.error, location))
        }
        CalculatorStoreCommands.positionIn(expanded.text)?.let { position ->
            throw LocatedFailure(CalculatorEvaluation.Failure(CalculatorError.SYNTAX, expanded.locate(position)))
        }
        return expanded
    }

    /**
     * The numbers from 1 to each of [limits] that [position], `(row,column)` or `(n)`, stands for, and the random
     * state after its draws from [randomState] on. Every failure is a [LocatedFailure].
     */
    fun position(position: String, limits: List<Int>, randomState: Long, work: CalculationWork): Pair<List<Int>, Long> {
        val expanded = expandNames(position, work)
        val random = CalculatorRandom(randomState)
        return try {
            parser(expanded, random, work).parsePosition(limits) to random.state
        } catch (failure: CalculatorEvaluationException) {
            throw LocatedFailure(CalculatorEvaluation.Failure(failure.error, expanded.locate(failure.position)))
        }
    }

    /** A scalar expression to evaluate repeatedly within [work]; every failure is a [LocatedFailure]. */
    fun prepare(expression: String, work: CalculationWork): PreparedExpression =
        PreparedExpression(expandNames(expression, work), work)

    /** The variables [expression] reads from memory, also in the equations it names. None when those cannot be found. */
    fun variablesIn(expression: String, work: CalculationWork): List<CalculatorVariable> = try {
        prepare(expression, work).variables
    } catch (_: LocatedFailure) {
        emptyList()
    }

    inner class PreparedExpression(private val expanded: ExpandedExpression, private val work: CalculationWork) {
        /** Each evaluation goes on where the last one stopped, so one search can be repeated exactly. */
        private val random = CalculatorRandom(environment.randomState)

        /** Those it reads from memory, in the order they appear. */
        val variables: List<CalculatorVariable> by lazy { FreeVariables(environment.lists).of(expanded) }

        /** [bindings] hide the stored values of their variables. */
        fun evaluate(bindings: Map<CalculatorVariable, CalculatorScalarValue>): CalculatorScalarValue = try {
            parser(expanded, random, work, bindings).parse()
        } catch (failure: CalculatorEvaluationException) {
            throw LocatedFailure(CalculatorEvaluation.Failure(failure.error, expanded.locate(failure.position)))
        }
    }

    /**
     * Graph/table evaluation where [variable] is [at]; a failure, list or complex result is an undefined point.
     * Random numbers belong to the point, so a screen that is drawn again does not change.
     */
    fun evaluateAt(expression: String, at: Double, work: CalculationWork, variable: CalculatorVariable = CalculatorVariable.X): Double? {
        return runCatching {
            val expanded = NameExpansion(work).expand(expression)
            val bindings = mapOf(variable to CalculatorScalarValue(BigDecimal.valueOf(at)))
            val random = CalculatorRandom.forSample(environment.randomState, expression, at)
            parser(expanded, random, work, bindings).parse().realOrNull()
                ?.let(::requireSupportedDouble)
        }.getOrNull()
    }

    /**
     * Whether [expression] may take noticeable time: it, or a graph name in it, repeats an
     * expression or random trials, adds up a probability, calculates with a large matrix or a long list, or its names stand for a long text. Nothing is
     * expanded to find out, and each name is looked at once however often it occurs.
     */
    fun mayTakeLong(expression: String): Boolean {
        val lengths = mutableMapOf<CalculatorNamedVariable, Int>()
        var repeats = false
        fun lengthOf(text: String): Int {
            if (slowFunctions.any { it.entryText in text } || readsLargeOperand(text)) repeats = true
            var length = text.length
            namesIn(text).forEach { (_, match) ->
                val inner = lengths[match.token] ?: run {
                    // Counts as empty while it is open; a circular name is an error and not long.
                    lengths[match.token] = 0
                    environment.expressionFor(match.token)?.let(::lengthOf).also { lengths[match.token] = it ?: 0 } ?: 0
                }
                length = minOf(length + inner, CalculationWork.EXPANSION_LENGTH)
            }
            return length
        }
        return lengthOf(expression) > CalculationWork.QUICK_LENGTH || repeats
    }

    private fun readsLargeOperand(text: String): Boolean {
        fun isLarge(value: CalculatorValue?) = value is CalculatorMatrixValue && value.cells.size > QUICK_CELLS ||
            value is CalculatorListValue && value.dimension > QUICK_ELEMENTS
        return CalculatorSymbol.ANSWER.storage in text && isLarge(environment.previousAnswer) ||
            CalculatorMatrixName.entries.any { it.symbol in text && isLarge(environment.matrix(it)) } ||
            (listNamesIn(text) + CalculatorStoreCommands.unnamedLists(text)).any { isLarge(environment.lists.value(it)) }
    }

    private fun listNamesIn(text: String): List<String> =
        CalculatorListName.entries.map(CalculatorListName::token).filter { it in text } +
            text.indices.filter { text[it] == '@' }.flatMap { at ->
                val letters = text.drop(at + 1).takeWhile { it in 'A'..'Z' }
                letters.indices.map { letters.take(it + 1) }
            }

    /** The graph names in [expression] with their positions. */
    private fun namesIn(expression: String): Sequence<Pair<Int, CalculatorTokenMatch<CalculatorNamedVariable>>> = sequence {
        var index = 0
        while (index < expression.length) {
            val match = CalculatorTokens.namedVariableNames.startingAt(expression, index)
            if (match != null) yield(index to match)
            index += match?.text?.length ?: 1
        }
    }

    private fun parser(
        expression: ExpandedExpression,
        random: CalculatorRandom,
        work: CalculationWork,
        bindings: Map<CalculatorVariable, CalculatorScalarValue> = emptyMap()
    ) =
        ScalarExpressionParser(
            BracketCompletion.completed(expression.text),
            expression.names,
            environment.usesDegrees,
            complexResults = environment.complexFormat != ComplexFormat.REAL,
            previousAnswer = { environment.previousAnswer },
            variables = ScalarScope(bindings, environment::scalar),
            lists = environment.lists,
            matrices = environment::matrix,
            statistics = environment::statistic,
            random = RandomFunctions(random, work),
            work = work
        )

    private fun realAnswer(): BigDecimal? = (environment.previousAnswer as? CalculatorScalarValue)?.realOrNull()

    private fun realValue(variable: CalculatorVariable): BigDecimal =
        environment.scalar(variable).realOrNull() ?: fail(CalculatorError.DATA_TYPE)

    /** Whether [expression] holds a fraction, typed or in Ans, and nothing entered or shown as a decimal. */
    private fun entersFraction(expression: String): Boolean {
        if ('.' in expression || CalculatorSymbol.SCIENTIFIC_EXPONENT.storage in expression) return false
        val answer = (environment.previousAnswer as? CalculatorScalarValue)
            ?.takeIf { CalculatorSymbol.ANSWER.storage in expression }
        val answerForm = environment.previousAnswerForm
        if (answer != null && answerForm == null) {
            if (listOf(answer.real, answer.imaginaryPart).any { it.stripTrailingZeros().scale() > 0 }) return false
        }
        return (answer != null && answerForm != null) ||
            fractionTemplates.any { it.entryText in expression }
    }

    /** The form to show the value of [expression] in, or null for decimals. */
    private fun fractionForm(expression: String, conversion: CalculatorSymbol?): FractionForm? {
        val mode = environment.fractionForm
        return when (conversion) {
            CalculatorSymbol.TO_FRACTION -> mode
            CalculatorSymbol.TO_DECIMAL, CalculatorSymbol.TO_DMS -> null
            CalculatorSymbol.FRACTION_OR_DECIMAL -> mode.takeUnless { entersFraction(expression) }
            // Only Ans has a form of its own; any other value counts as being in the MODE form.
            CalculatorSymbol.IMPROPER_OR_MIXED -> {
                val form = environment.previousAnswerForm.takeIf { expression == CalculatorSymbol.ANSWER.storage } ?: mode
                if (form == FractionForm.MIXED) FractionForm.IMPROPER else FractionForm.MIXED
            }
            else -> mode.takeIf { environment.automaticFractions && entersFraction(expression) }
        }
    }

    private fun exactFraction(expression: String): ExactFraction? = runCatching {
        ExactFractionParser(expression, ::realAnswer, ::realValue).parse()
    }.getOrNull()

    /**
     * VARS tokens remain readable in editors, then expand to the expressions owned by their
     * backing memories just before evaluation. Recursive expansion permits Y2 to reference Y1
     * while rejecting direct or indirect cycles, including through a legacy spelling. A few names
     * that repeat each other can stand for more text than fits in memory, so every name is a step
     * of [work] and the length is checked before any of it is copied.
     */
    private inner class NameExpansion(private val work: CalculationWork) {
        private var remaining = CalculationWork.EXPANSION_LENGTH

        fun expand(expression: String): ExpandedExpression =
            expand(expression, CalculatorErrorLocation::Entry, emptySet())

        private fun expand(
            expression: String,
            locate: (Int) -> CalculatorErrorLocation,
            expanding: Set<CalculatorNamedVariable>
        ): ExpandedExpression {
            val expanded = StringBuilder()
            val sources = mutableListOf<CalculatorErrorLocation>()
            val names = mutableMapOf<Int, EquationCall?>()
            fun append(text: String, source: CalculatorErrorLocation) {
                expanded.append(text)
                repeat(text.length) { sources += source }
            }
            fun copy(from: Int, until: Int) = (from..<until).forEach { append(expression[it].toString(), locate(it)) }
            var copied = 0
            namesIn(expression).forEach { (index, match) ->
                copy(copied, index)
                val nested = try {
                    contents(match.token, locate(index), expanding)
                } catch (failure: CalculatorEvaluationException) {
                    // A limit or stop belongs to the whole name in the entry, not to a text inside it.
                    throw CalculatorEvaluationException(failure.error, index)
                }
                val opening = expanded.length
                append("(", locate(index))
                nested.names.forEach { (position, call) ->
                    names[opening + 1 + position] = call?.copy(closing = opening + 1 + call.closing)
                }
                nested.text.indices.forEach { append(nested.text[it].toString(), nested.locate(it)) }
                copied = index + match.text.length
                // Only an equation has an argument; WINDOW and ZOOM values are multiplied like any number.
                names[opening] = (match.token as? CalculatorEquationName)?.takeIf { expression.getOrNull(copied) == '(' }
                    ?.let { EquationCall(GraphType.of(it.slot).variable, closing = expanded.length) }
                append(")", nested.locate(nested.text.length))
            }
            copy(copied, expression.length)
            return ExpandedExpression(expanded.toString(), sources + locate(expression.length), names)
        }

        private fun contents(
            variable: CalculatorNamedVariable,
            location: CalculatorErrorLocation,
            expanding: Set<CalculatorNamedVariable>
        ): ExpandedExpression {
            work.step()
            if (variable in expanding) throw UnresolvedName(location, CalculatorError.ILLEGAL_NEST)
            val expression = environment.expressionFor(variable) ?: throw UnresolvedName(location)
            remaining -= expression.length + 2
            if (remaining < 0) fail(CalculatorError.WORK_LIMIT)
            // Only Y= text can be reopened at a position; WINDOW and ZOOM values cannot.
            fun locate(position: Int) =
                if (variable is CalculatorEquationName) CalculatorErrorLocation.YEquation(variable, position.coerceAtMost(expression.length))
                else CalculatorErrorLocation.Unknown
            // The text is an expression of its own: what it leaves open ends with it, and it closes nothing around it.
            BracketCompletion.misplaced(expression)?.let { throw UnresolvedName(locate(it)) }
            return expand(BracketCompletion.completed(expression), ::locate, expanding + variable)
        }
    }

    /** LCD text for the [value] of [expanded]; [conversion] is the postfix that ended it. */
    private fun show(value: CalculatorValue, expanded: ExpandedExpression, conversion: CalculatorSymbol?): String {
        val expression = expanded.text.removeSuffix(conversion?.storage.orEmpty())
        val form = fractionForm(expression, conversion)
        val converts = conversion in CalculatorSymbol.fractionConversions
        // The exact parser knows no lists and would read `L1` as the variable L times 1, and no call of an equation.
        val exact = if (form != null && !converts && value is CalculatorScalarValue && value.imaginary == null &&
            !CalculatorTokens.refersToList(expression) && expanded.names.values.all { it == null }
        ) {
            exactFraction(expression)
        } else {
            null
        }
        val digits =
            if (converts) CalculatorFractionDisplay.CONVERSION_DIGITS else CalculatorFractionDisplay.AUTO_DIGITS

        fun fraction(part: BigDecimal, form: FractionForm): String? =
            CalculatorFractionDisplay.text(part, form, digits, exact)

        fun real(part: BigDecimal): String {
            if (conversion == CalculatorSymbol.TO_DMS) DmsNotation.text(part)?.let { return it }
            val shown = form?.let { fraction(part, it) }
                // A value without a mixed form keeps its improper one when it is asked to change.
                ?: if (conversion == CalculatorSymbol.IMPROPER_OR_MIXED) fraction(part, FractionForm.IMPROPER) else null
            return shown ?: environment.formatNumber(part)
        }

        fun element(scalar: CalculatorScalarValue): String {
            if (scalar.imaginary == null) return real(scalar.real)
            val complexFormat = when (conversion) {
                CalculatorSymbol.TO_RECTANGULAR -> ComplexFormat.RECTANGULAR
                CalculatorSymbol.TO_POLAR -> ComplexFormat.POLAR
                else -> environment.complexFormat
            }
            // Parts of a complex value are never mixed numbers, and polar form is always decimal.
            val parts = form?.takeIf { complexFormat != ComplexFormat.POLAR }
            return CalculatorNumberFormat.complex(scalar, complexFormat, environment.usesDegrees) { part ->
                parts?.let { fraction(part, FractionForm.IMPROPER) } ?: environment.formatNumber(part)
            }
        }

        return when (value) {
            is CalculatorScalarValue -> element(value)
            // Compact braces with space-separated elements.
            is CalculatorListValue ->
                value.values.joinToString(separator = " ", prefix = "{", postfix = "}", transform = ::element)
            // The same with a pair of brackets around each row.
            is CalculatorMatrixValue -> value.cells.chunked(value.columns)
                .joinToString("", "[", "]") { row -> row.joinToString(" ", "[", "]", transform = ::real) }
            CalculatorDone -> CalculatorDone.TEXT
        }
    }

    companion object {
        /** Those that repeat something, and those that make a matrix or list of any size from an expression. */
        private val slowFunctions = CalculatorFunction.boundNesting.keys + CalculatorFunction.RANDOM_BINOMIAL +
            CalculatorFunction.IDENTITY + CalculatorFunction.RANDOM_MATRIX + CalculatorFunction.SEQUENCE +
            CalculatorFunction.summedDistributions + CalculatorFunction.shades.keys

        /** Up to this size a matrix is calculated at once, like any number. */
        private const val QUICK_CELLS = 36

        /** The same for lists, whose work grows only with their length. */
        private const val QUICK_ELEMENTS = 100
        private val fractionTemplates = listOf(CalculatorFunction.FRACTION, CalculatorFunction.MIXED_FRACTION)
    }
}
