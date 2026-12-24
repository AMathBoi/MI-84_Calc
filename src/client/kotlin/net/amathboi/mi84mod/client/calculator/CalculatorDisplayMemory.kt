package net.amathboi.mi84mod.client.calculator

import net.fabricmc.loader.api.FabricLoader
import java.math.BigDecimal
import java.nio.file.Path

/** Persistent calculator input and evaluated history. */
object CalculatorDisplayMemory {
    data class SubmittedEntry(
        val input: String,
        val result: String,
        val rawResult: BigDecimal? = null,
        val rawImaginaryResult: BigDecimal? = null
    )
    data class HistoryLine(val entryIndex: Int, val isResult: Boolean, val text: String)

    private const val MAX_CHARACTERS = EntryCapacity.EXPRESSION
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_display_memory.txt")

    private val evaluator = CalculatorExpressionEvaluator(StoredEnvironment)
    internal val samples = CalculatorSamples(ModeSettingsMemory::graphsTogether, ::snapshot)
    private val submittedEntries = mutableListOf<SubmittedEntry>()
    private var currentEntry = ""
    // Index between expression tokens. Multi-character entry tokens are traversed as one token.
    private var cursor = 0
    // X mirrors the calculator's default graphing variable and is retained in the memory file.
    private var xValue = BigDecimal.ZERO
    // Earlier entries remain in the memory file but are no longer shown on the LCD.
    private var firstVisibleSubmittedIndex = 0

    /** Ans while it is a matrix or a list, of which history keeps only the text, or a number found on the graph. */
    private var typedAnswer: CalculatorValue? = null

    init {
        load()
        CalculatorVariableMemory.initializeLegacyX(xValue)
        cursor = currentEntry.length
    }

    fun current(): String = currentEntry

    fun cursorPosition(): Int = cursor

    /** Width of the token under the cursor, used to draw the block cursor over it. */
    fun cursorTokenLength(): Int =
        LineEditor.HOME.replacedLength(line, "")

    fun submitted(): List<SubmittedEntry> = submittedEntries.drop(firstVisibleSubmittedIndex)

    /** All saved entries, including rows currently hidden because the LCD is full. */
    fun allSubmitted(): List<SubmittedEntry> = submittedEntries.toList()

    fun submittedInputFromNewest(position: Int): String? =
        submittedEntries.getOrNull(submittedEntries.size - position)?.input

    /** ENTRY replaces the active edit line with one previously submitted input. One that is too long stays where it is. */
    fun replaceCurrentWithSubmittedInput(text: String) {
        if (!EntryCapacity.takes(text, MAX_CHARACTERS)) return
        currentEntry = text
        cursor = currentEntry.length
        save()
    }

    /** Enter on an empty line runs the last entry again, with what it reads as it is now. */
    fun repeatLastEntry() {
        if (currentEntry.isEmpty()) submittedInputFromNewest(1)?.let(::replaceCurrentWithSubmittedInput)
    }

    /** Whether an entry a form made could also be typed here. */
    fun holds(entry: String): Boolean = EntryCapacity.fits(entry, MAX_CHARACTERS)

    /** Returns history rows in newest-first navigation order: result, input, then the prior entry. */
    fun historyLineFromNewest(position: Int): HistoryLine? {
        if (position <= 0) return null
        val entryOffset = (position - 1) / 2
        val entryIndex = submittedEntries.lastIndex - entryOffset
        if (entryIndex < 0) return null

        val entry = submittedEntries[entryIndex]
        val isResult = position % 2 == 1
        return HistoryLine(entryIndex, isResult, if (isResult) entry.result else entry.input)
    }

    /** A result as entry text: a fraction becomes its editor token and an exponent `E` becomes EE. */
    fun editableTextForHistoryLine(line: HistoryLine): String {
        val entry = submittedEntries.getOrNull(line.entryIndex) ?: return line.text
        if (!line.isResult) return entry.input
        return CalculatorFractionDisplay.entryText(rectangularText(entry) ?: entry.result)
            .replace(RESULT_EXPONENT_PATTERN, SCIENTIFIC_EXPONENT_TOKEN)
    }

    /**
     * The rectangular form of a polar row, because `re^(θi)` text would be read in radians and lose
     * the digits it does not show. Null for every other row.
     */
    private fun rectangularText(entry: SubmittedEntry): String? {
        if (entry.rawResult == null || entry.rawImaginaryResult == null) return null
        if (CalculatorSymbol.EULER_POWER.storage !in entry.result) return null
        return CalculatorNumberFormat.complex(
            CalculatorScalarValue(entry.rawResult, entry.rawImaginaryResult),
            ComplexFormat.RECTANGULAR,
            degrees = false,
            number = CalculatorNumberFormat::format
        )
    }

    /** Adds recalled history without overwriting the token currently under the edit cursor. The sign of an answer stays a sign. */
    fun appendRecalledHistory(text: String) = take(LineEditor.HOME.pasted(line, text))

    fun appendDigit(digit: Char, insertMode: Boolean = false) {
        require(digit.isDigit()) { "Only digits can be added to calculator display memory." }
        appendText(
            ExpressionEditingTokens.digitEntryText(currentEntry, cursor, digit),
            insertMode
        )
    }

    /** Adds or replaces the pending arithmetic operation. */
    fun appendOperator(operator: Char, insertMode: Boolean = false) {
        require(operator in BINARY_OPERATORS) { "Unsupported calculator operator: $operator" }
        if (currentEntry.isEmpty()) {
            startWithPreviousAnswer(operator.toString())
            return
        }
        if (!endsOperandBeforeCursor()) return
        appendText(operator.toString(), insertMode)
    }

    /**
     * Adds a decimal point, supplying a leading zero when needed. A second decimal remains visible
     * and is reported as a syntax error on submission instead of being silently ignored.
     */
    fun appendDecimalPoint(insertMode: Boolean = false) {
        val leadingZeroNeeded = canStartOperandAtCursor()
        appendText(if (leadingZeroNeeded) "0." else ".", insertMode)
    }

    /** The sign of what is typed next. Behind a value it multiplies, so it never subtracts. */
    fun appendSign(insertMode: Boolean = false) = take(LineEditor.HOME.signed(line, insertMode))

    /** Appends a square operation to the current operand, or applies it to Ans when blank. */
    fun squareCurrentOperand(insertMode: Boolean = false) {
        appendPower(CalculatorSymbol.SQUARED, insertMode)
    }

    /** Appends a reciprocal operation to the current operand, or applies it to Ans when blank. */
    fun reciprocalCurrentOperand(insertMode: Boolean = false) {
        appendPower(CalculatorSymbol.RECIPROCAL, insertMode)
    }

    fun appendOpenParenthesis(insertMode: Boolean = false) {
        if (canInsertPrimaryAtCursor()) {
            appendText("(", insertMode)
        }
    }

    fun appendCloseParenthesis(insertMode: Boolean = false) {
        val opened = currentEntry.count { it == '(' } > currentEntry.count { it == ')' }
        if (endsOperandBeforeCursor() && (opened || LineEditor.HOME.isInBox(line))) {
            appendText(")", insertMode)
        }
    }

    /** Adds the calculator's X variable wherever a new operand may begin. */
    fun appendXVariable(insertMode: Boolean = false) {
        appendVariable(CalculatorVariable.X, insertMode)
    }

    fun appendVariable(variable: CalculatorVariable, insertMode: Boolean = false) {
        if (!canInsertPrimaryAtCursor()) return
        val following = cursor + if (insertMode) 0 else replacedLength(variable.storage)
        appendText(
            ExpressionEditingTokens.entryTextBefore(variable.storage, currentEntry.getOrNull(following)),
            insertMode
        )
    }

    /** Adds a store operator after an expression, or after Ans on a blank line; a scalar variable or list name follows it. */
    fun appendStoreOperator(insertMode: Boolean = false) {
        if (currentEntry.isEmpty()) startWithPreviousAnswer(STORE_OPERATOR)
        else if (endsOperandBeforeCursor()) appendText(STORE_OPERATOR, insertMode)
    }

    /** Adds a scientific function and its opening parenthesis when an operand may begin. */
    fun appendFunction(function: String, insertMode: Boolean = false) {
        val token = requireNotNull(CalculatorFunction.fromStorage(function)) {
            "Unsupported calculator function: $function"
        }
        appendFunction(token, insertMode)
    }

    private fun appendFunction(function: CalculatorFunction, insertMode: Boolean) =
        appendPrimaryToken(function.entryText, insertMode)

    fun appendAns(insertMode: Boolean = false) = appendPrimaryToken(ANSWER_TOKEN, insertMode)

    fun appendImaginaryUnit(insertMode: Boolean = false) =
        appendPrimaryToken(COMPLEX_UNIT.toString(), insertMode)

    fun appendPi(insertMode: Boolean = false) = appendPrimaryToken(PI_TOKEN.toString(), insertMode)

    fun appendEuler(insertMode: Boolean = false) =
        appendPrimaryToken(EULER_TOKEN.toString(), insertMode)

    fun appendInverseSine(insertMode: Boolean = false) =
        appendFunction(CalculatorFunction.INVERSE_SINE, insertMode)

    fun appendInverseCosine(insertMode: Boolean = false) =
        appendFunction(CalculatorFunction.INVERSE_COSINE, insertMode)

    fun appendInverseTangent(insertMode: Boolean = false) =
        appendFunction(CalculatorFunction.INVERSE_TANGENT, insertMode)

    fun appendSquareRoot(insertMode: Boolean = false) =
        appendFunction(CalculatorFunction.SQUARE_ROOT, insertMode)

    fun appendTenPower(insertMode: Boolean = false) =
        appendPrimaryToken(CalculatorSymbol.TEN_POWER.entryText, insertMode)

    fun appendEulerPower(insertMode: Boolean = false) =
        appendPrimaryToken(CalculatorSymbol.EULER_POWER.entryText, insertMode)

    /**
     * Adds the calculator EE marker only after a complete decimal mantissa. The exponent itself is
     * entered with digits and may be negated with the (−) key.
     */
    fun appendScientificExponent(insertMode: Boolean = false) {
        val operand = currentEntry.substring(currentOperandStart(), cursor).removePrefix("-")
        if (operand.isNotEmpty() &&
            (operand.last().isDigit() || operand.last() == '.') &&
            SCIENTIFIC_EXPONENT_TOKEN !in operand &&
            operand.toBigDecimalOrNull() != null
        ) {
            appendText(SCIENTIFIC_EXPONENT_TOKEN, insertMode)
        }
    }

    /** Adds an argument separator for supported multi-argument functions. */
    fun appendComma(insertMode: Boolean = false) {
        appendText(",", insertMode)
    }

    /** Pastes an approved compact-menu token through the active Home editor mode. */
    fun appendMenuToken(token: String, insertMode: Boolean = false) {
        if (token in ANSWER_SUFFIXES && currentEntry.isEmpty() && hasLatestAnswer()) {
            startWithPreviousAnswer(token)
        } else {
            appendText(token, insertMode)
        }
    }

    /** Inserts the Phase 5 list-literal opener through the shared expression editor. */
    fun appendListLiteralOpen(insertMode: Boolean = false) = appendPrimaryToken("{", insertMode)

    fun appendListLiteralClose(insertMode: Boolean = false) {
        if (endsOperandBeforeCursor()) appendText("}", insertMode)
    }

    fun appendListName(name: CalculatorListName, insertMode: Boolean = false) =
        appendPrimaryToken(name.token, insertMode)

    fun replaceTemplate(start: Int, original: String, replacement: String): Boolean {
        if (start !in 0..currentEntry.length ||
            !currentEntry.regionMatches(start, original, 0, original.length)
        ) {
            return false
        }
        val changed = currentEntry.replaceRange(start, start + original.length, replacement)
        if (!EntryCapacity.takes(changed, MAX_CHARACTERS)) return false
        currentEntry = changed
        cursor = start + replacement.length
        save()
        return true
    }

    /**
     * Clears the active expression. When it is already empty, hides all LCD history without
     * deleting it from the persistent memory file.
     */
    fun clearCurrent() {
        if (currentEntry.isNotEmpty()) {
            show(LineEditor.HOME.cleared(line))
        } else {
            firstVisibleSubmittedIndex = submittedEntries.size
        }
    }

    /**
     * Evaluates the entered expression and adds both the input and answer to display history. A
     * failure is returned instead and changes nothing: the entry stays until [quitFailedEntry]
     * records it or [placeCursor] reopens it for correction.
     */
    fun submit(): CalculatorEvaluation.Failure? {
        return finish((calculation() ?: return null).run())
    }

    /** The current entry with a copy of everything it reads, or null when there is no entry. */
    fun calculation(): HomeCalculation? =
        currentEntry.takeIf(String::isNotEmpty)?.let { HomeCalculation(it, snapshot()) }

    /**
     * Applies the [outcome] of the current entry, or of an [entry] that a form made while the line keeps what is
     * typed there. Returns why it failed.
     */
    fun finish(outcome: HomeOutcome, entry: String? = null): CalculatorEvaluation.Failure? {
        when (outcome) {
            is HomeOutcome.Failed -> return outcome.failure
            is HomeOutcome.Succeeded -> {
                outcome.randomState?.let(CalculatorRandomMemory::commit)
                CalculatorListMemory.store(outcome.lists)
                outcome.scalar?.let { (variable, value) ->
                    CalculatorVariableMemory.set(variable, value.real, value.imaginary)
                    if (variable == CalculatorVariable.X) xValue = value.real
                }
                outcome.matrices.forEach(CalculatorMatrixMemory::set)
                outcome.statistics?.let(::storeStatistics)
                outcome.functions?.let(YEqualsMemory::switch)
                outcome.mode?.let { ModeSettingsMemory.select(it.row, it.option) }
                outcome.polarCoordinates?.let(FormatSettingsMemory::setPolarCoordinates)
                when (val value = outcome.result.value) {
                    is CalculatorMatrixValue, is CalculatorListValue -> typedAnswer = value
                    is CalculatorScalarValue -> typedAnswer = null
                    CalculatorDone -> Unit
                }
                finishEntry(submittedEntry(entry ?: currentEntry, outcome.result), keepsLine = entry != null)
            }
        }
        return null
    }

    /** Stores what the CALC menu found on the graph, all of it at once and with the [others] that belong to the point. Without an [answer] Ans stays as it is. */
    fun storeGraphPoint(x: BigDecimal, y: BigDecimal, answer: BigDecimal?, others: Map<CalculatorVariable, BigDecimal> = emptyMap()) {
        CalculatorVariableMemory.setAll(mapOf(CalculatorVariable.X to x, CalculatorVariable.Y to y) + others)
        xValue = x
        answer?.let { typedAnswer = CalculatorScalarValue(it) }
        save()
    }

    fun snapshot(): CalculationSnapshot =
        CalculationSnapshot.take(StoredEnvironment.previousAnswer, StoredEnvironment.previousAnswerForm)

    /**
     * What decides the curves of the graph: every equation with its switch, and the variables that those in use read.
     * Lists, matrices and Ans are not among them, nor X and Y, which the graph itself stores.
     */
    fun graphSources(): GraphSources = GraphSources(
        YEqualsMemory.functions(),
        YEqualsMemory.used().flatMap(YEqualsMemory::rowsOf)
            .flatMap { evaluator.variablesIn(YEqualsMemory.equation(it), CalculationWork(CalculationWork.SAMPLE_STEPS)) }
            .filter { it != CalculatorVariable.X && it != CalculatorVariable.Y }.associateWith(CalculatorVariableMemory::value)
    )

    /** After the lists, because a change to the lists of the last results makes those undefined. */
    private fun storeStatistics(changes: StatisticsChanges) {
        changes.statistics?.let { statistics ->
            CalculatorStatisticsMemory.store(statistics)
            changes.target?.let { YEqualsMemory.setEquation(it.slot, statistics.equation.orEmpty()) }
        }
    }

    /** Records the failed entry, or that of a form, without a value, so ENTRY can recall it and Ans is unchanged. */
    fun quitFailedEntry(entry: String? = null) {
        val failed = entry ?: currentEntry
        if (failed.isNotEmpty()) finishEntry(SubmittedEntry(failed, ERROR_RESULT), keepsLine = entry != null)
    }

    /** Moves to [position], or to the start of the token containing it. */
    fun placeCursor(position: Int) {
        cursor = LineEditor.HOME.placed(currentEntry, position)
    }

    /** Whether [line] is a recorded failure, in the current or any earlier wording. */
    fun isErrorResult(line: HistoryLine): Boolean {
        val entry = submittedEntries.getOrNull(line.entryIndex) ?: return false
        return line.isResult && entry.rawResult == null &&
            (entry.result == ERROR_RESULT || entry.result.startsWith("Error:") ||
                entry.result == LEGACY_RANGE_RESULT)
    }

    /** Whether [line] says that a command has stored something, which is no value to copy. */
    fun isDone(line: HistoryLine): Boolean = line.isResult && line.text == CalculatorDone.TEXT

    /** Whether [line] is a matrix answer, which TI does not copy to the entry line. */
    fun isMatrixResult(line: HistoryLine): Boolean = line.isResult && MatrixResultText.isMatrix(line.text)

    private fun finishEntry(entry: SubmittedEntry, keepsLine: Boolean) {
        recordSubmission(entry)
        if (!keepsLine) {
            currentEntry = ""
            cursor = 0
        }
        save()
    }

    /** Moves over a whole multi-character entry token instead of its individual characters. */
    fun moveCursorLeft() = show(LineEditor.HOME.left(line))

    /** Moves over a whole multi-character entry token instead of its individual characters. */
    fun moveCursorRight() = show(LineEditor.HOME.right(line))

    /** Up (-1) or Down (1) inside a grid. False where that leaves it. */
    fun moveCursorVertically(direction: Int): Boolean = LineEditor.HOME.beside(line, direction)?.let(::show) != null

    /** Deletes the token beneath the cursor; this is a forward-delete key, not backspace. */
    fun deleteAtCursor() = show(LineEditor.HOME.delete(line))

    /** Deletes the atomic token immediately before the cursor; distinct from forward [deleteAtCursor]. */
    fun backspaceAtCursor() = show(LineEditor.HOME.backspace(line))

    /** Hides the oldest submitted expression when the display needs another row. */
    fun discardOldestSubmitted() {
        if (firstVisibleSubmittedIndex < submittedEntries.size) {
            firstVisibleSubmittedIndex++
        }
    }

    /** Text a Y function or a Window/Zoom setting holds now, or null when it has none. */
    fun storedExpression(variable: CalculatorNamedVariable): String? =
        CalculationSnapshot.storedExpression(variable)

    /**
     * Evaluates a saved Y= expression at the supplied X value for graph rendering. Null is an
     * undefined point or one that is still being calculated; [readForGraph] tells them apart.
     */
    fun evaluateForGraph(expression: String, graphX: Double): Double? = readForGraph(expression, graphX).value

    /** The value where [variable] is [at], together with whether it is still being calculated, from one read. */
    fun readForGraph(expression: String, at: Double, variable: CalculatorVariable = CalculatorVariable.X): GraphReading =
        if (samples.handles(expression)) samples.read(expression, at, variable)
        else GraphReading(
            evaluator.evaluateAt(expression, at, CalculationWork(CalculationWork.SAMPLE_STEPS), variable), pending = false
        )

    /** The same, but always left to the other thread, for curves of which any number can be on the graph. */
    fun readInBackground(expression: String, graphX: Double): GraphReading = samples.read(expression, graphX)

    /** Evaluates a WINDOW field, where X counts as zero. */
    fun evaluateForWindow(expression: String): Double? =
        if (samples.handles(expression)) samples.field(expression, x = 0.0)?.toDouble()
        else evaluateForGraph(expression, 0.0)

    /**
     * Evaluates a real scalar field, as often as it is read, without rounding the value. Its random
     * numbers stay the same until the random sequence moves on; see [storingReals].
     */
    fun evaluateRealForListEntry(expression: String): BigDecimal? {
        val completed = completeRealEntry(expression) ?: return null
        if (samples.handles(completed)) return samples.field(completed)
        val work = CalculationWork(CalculationWork.HOME_STEPS)
        return evaluator.evaluate(completed, work, ::rejectUnlessRealScalar).scalarOrNull()?.realOrNull()
    }

    /**
     * Lets [action] evaluate real scalar entries, with the function it is given, that it will store.
     * The random numbers they draw are used up only when it returns a value, not null.
     */
    fun <T : Any> storingReals(action: (evaluate: (String) -> BigDecimal?) -> T?): T? {
        var environment = snapshot()
        val result = action { expression ->
            completeRealEntry(expression)?.let { completed ->
                val steps =
                    if (samples.handles(completed)) CalculationWork.FIELD_STEPS else CalculationWork.HOME_STEPS
                val calculated = CalculatorExpressionEvaluator(environment)
                    .calculate(completed, CalculationWork(steps), reject = ::rejectUnlessRealScalar)
                calculated.randomState?.let { environment = environment.copy(randomState = it) }
                calculated.result.scalarOrNull()?.realOrNull()
            }
        }
        if (result != null) CalculatorRandomMemory.commit(environment.randomState)
        return result
    }

    /**
     * What [accept] makes of the value of [text] in a field that stores it. Random numbers count as used
     * unless it is refused, and every failure is a [LocatedFailure].
     */
    internal fun <T> storeEntry(text: String, accept: (CalculatorValue) -> T): T {
        val completed = BracketCompletion.completed(text)
        if (HomeCalculation.isIncomplete(completed)) {
            val end = CalculatorErrorLocation.Entry(text.length)
            throw LocatedFailure(CalculatorEvaluation.Failure(CalculatorError.SYNTAX, end))
        }
        val calculated = CalculatorExpressionEvaluator(snapshot()).calculate(completed, CalculationWork(CalculationWork.FIELD_STEPS))
        return when (val result = calculated.result) {
            is CalculatorEvaluation.Success -> accept(result.value).also {
                calculated.randomState?.let(CalculatorRandomMemory::commit)
            }
            is CalculatorEvaluation.Failure -> throw LocatedFailure(result)
        }
    }

    private fun completeRealEntry(expression: String): String? {
        if (expression.isBlank()) return null
        return BracketCompletion.completed(expression)
            .takeUnless(HomeCalculation::isIncomplete)
    }

    private fun rejectUnlessRealScalar(value: CalculatorValue): CalculatorEvaluation.Failure? =
        CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE)
            .takeIf { (value as? CalculatorScalarValue)?.realOrNull() == null }

    /** History rows keep raw values only for scalars, so other answers are kept in [typedAnswer]. */
    private fun submittedEntry(input: String, result: CalculatorEvaluation.Success): SubmittedEntry {
        val scalar = result.scalarOrNull()
        return SubmittedEntry(input, result.display, scalar?.real, scalar?.imaginary)
    }

    /** Live view of the persistent stores; nothing is cached between evaluations. */
    private object StoredEnvironment : CalculatorEvaluationEnvironment {
        override val usesDegrees get() = ModeSettingsMemory.usesDegrees()
        override val complexFormat get() = ModeSettingsMemory.complexFormat()
        override val fractionForm get() = ModeSettingsMemory.fractionForm()
        override val automaticFractions get() = ModeSettingsMemory.automaticFractions()
        override val previousAnswer get() = typedAnswer ?: latestAnswer()
        override val previousAnswerForm
            get() = if (typedAnswer != null) null else latestValidEntry()?.result?.let(CalculatorFractionDisplay::shownForm)
        override val lists get() = CalculatorListMemory
        override val randomState get() = CalculatorRandomMemory.state
        override val graphType get() = GraphTypeMemory.type

        override fun scalar(variable: CalculatorVariable) = CalculatorVariableMemory.value(variable)

        override fun matrix(name: CalculatorMatrixName) = CalculatorMatrixMemory.value(name)

        override fun statistic(variable: CalculatorStatisticsVariable) = CalculatorStatisticsMemory.current.values[variable]

        override fun expressionFor(variable: CalculatorNamedVariable) = CalculationSnapshot.storedExpression(variable)

        override fun formatNumber(value: BigDecimal) = ModeSettingsMemory.formatNumber(value)
    }

    /** Starts a blank expression with the prior answer and an operation on it. */
    private fun startWithPreviousAnswer(operation: String) {
        if (hasLatestAnswer()) show(LineEditor.HOME.typed(ExpressionEditingTokens.TextEdit(ANSWER_TOKEN, ANSWER_TOKEN.length), operation, insertMode = true))
    }

    /** The newest scalar answer. Number-only legacy entries supply their displayed digits. */
    private fun latestAnswer(): CalculatorScalarValue? {
        val entry = latestValidEntry() ?: return null
        val real = entry.rawResult
            ?: runCatching { BigDecimal(entry.result) }.getOrNull()
            ?: return null
        return CalculatorScalarValue(real, entry.rawImaginaryResult)
    }

    private fun latestValidEntry(): SubmittedEntry? = submittedEntries.asReversed().firstOrNull { entry ->
        entry.rawResult != null || runCatching { BigDecimal(entry.result) }.isSuccess
    }

    private fun hasLatestAnswer(): Boolean = typedAnswer != null || latestValidEntry() != null

    private fun recordSubmission(entry: SubmittedEntry) {
        while (submittedEntries.size >= MAX_HISTORY_ENTRIES) {
            submittedEntries.removeAt(0)
            firstVisibleSubmittedIndex = (firstVisibleSubmittedIndex - 1).coerceAtLeast(0)
        }
        submittedEntries += entry
    }

    private fun appendPower(sign: CalculatorSymbol, insertMode: Boolean) {
        if (currentEntry.isEmpty()) startWithPreviousAnswer(sign.storage)
        else if (endsOperandBeforeCursor()) appendText(sign.storage, insertMode)
    }

    private fun appendPrimaryToken(token: String, insertMode: Boolean) {
        if (canInsertPrimaryAtCursor()) appendText(token, insertMode)
    }

    private fun appendText(text: String, insertMode: Boolean = false) = take(LineEditor.HOME.typed(line, text, insertMode))

    private val line: ExpressionEditingTokens.TextEdit get() = ExpressionEditingTokens.TextEdit(currentEntry, cursor)

    private fun take(changed: ExpressionEditingTokens.TextEdit) {
        if (changed.text == currentEntry || EntryCapacity.takes(changed.text, MAX_CHARACTERS)) show(changed)
    }

    private fun show(changed: ExpressionEditingTokens.TextEdit) {
        val same = changed.text == currentEntry
        currentEntry = changed.text
        cursor = changed.cursor
        if (!same) save()
    }

    private fun replacedLength(text: String): Int = LineEditor.HOME.replacedLength(line, text)

    private fun canStartOperandAtCursor(): Boolean =
        cursor == 0 || currentEntry[cursor - 1] in BINARY_OPERATORS ||
            CalculatorSymbol.countingOperator(currentEntry[cursor - 1]) != null ||
            currentEntry[cursor - 1] in "({[,$NAME_MARK" ||
            CalculatorStatisticsCommand.fromSymbol(currentEntry[cursor - 1]) != null ||
            listOf(STORE_OPERATOR, CalculatorSymbol.CLEAR_LISTS.storage).any { currentEntry.startsWith(it, cursor - it.length) } ||
            ExpressionEditingTokens.followsComparison(currentEntry, cursor)

    /** Primary tokens may also follow an operand directly because the parser supports implicit multiplication. */
    private fun canInsertPrimaryAtCursor(): Boolean =
        canStartOperandAtCursor() || endsOperandBeforeCursor()

    private fun endsOperandBeforeCursor(): Boolean =
        ExpressionEditingTokens.endsOperandAt(currentEntry, cursor)

    private fun currentOperandStart(): Int = ExpressionEditingTokens.operandStart(currentEntry, cursor)

    private fun load() {
        CalculatorPersistence.load(memoryFile) { savedLines ->
            if (savedLines.firstOrNull()?.startsWith(CURRENT_PREFIX) == true) {
                currentEntry = savedLines.first().removePrefix(CURRENT_PREFIX).let { EntryCapacity.clip(it, MAX_CHARACTERS) }
                savedLines.firstOrNull { it.startsWith(X_PREFIX) }?.removePrefix(X_PREFIX)?.let { savedX ->
                    xValue = runCatching { BigDecimal(savedX) }.getOrDefault(BigDecimal.ZERO)
                }
                submittedEntries += savedLines.drop(1).mapNotNull { line ->
                    line.removePrefix(ENTRY_PREFIX).split('\t', limit = 4).takeIf { line.startsWith(ENTRY_PREFIX) }
                        ?.let { parts ->
                            parts.getOrNull(0)?.let { input ->
                                parts.getOrNull(1)?.let { result ->
                                    SubmittedEntry(
                                        input,
                                        result,
                                        parts.getOrNull(2)?.toBigDecimalOrNull(),
                                        parts.getOrNull(3)?.toBigDecimalOrNull()
                                    )
                                }
                            }
                        }
                }.takeLast(MAX_HISTORY_ENTRIES)
                typedAnswer = savedLines.firstNotNullOfOrNull { line ->
                    when {
                        line.startsWith(LIST_PREFIX) -> CalculatorListCodec.decode(line.removePrefix(LIST_PREFIX))
                        line.startsWith(MATRIX_PREFIX) -> CalculatorMatrixCodec.decode(line.removePrefix(MATRIX_PREFIX))
                        line.startsWith(NUMBER_PREFIX) -> line.removePrefix(NUMBER_PREFIX).toBigDecimalOrNull()?.let { CalculatorScalarValue(it) }
                        else -> null
                    }
                }
            } else {
                // Read the number-only format used before arithmetic support was added.
                currentEntry = savedLines.firstOrNull()?.take(MAX_CHARACTERS)?.filter(Char::isDigit).orEmpty()
                submittedEntries += savedLines.drop(1)
                    .map { it.take(MAX_CHARACTERS).filter(Char::isDigit) }
                    .filter(String::isNotEmpty)
                    .map { SubmittedEntry(it, it) }
                    .takeLast(MAX_HISTORY_ENTRIES)
            }
        }
    }

    private fun save() {
        CalculatorPersistence.save(memoryFile) {
            listOf(CURRENT_PREFIX + currentEntry, X_PREFIX + xValue.toPlainString()) + submittedEntries.map {
                ENTRY_PREFIX + it.input + '\t' + it.result + '\t' +
                    (it.rawResult?.toPlainString() ?: "") + '\t' +
                    (it.rawImaginaryResult?.toPlainString() ?: "")
            } + listOfNotNull(
                when (val answer = typedAnswer) {
                    is CalculatorMatrixValue -> MATRIX_PREFIX + CalculatorMatrixCodec.encode(answer)
                    is CalculatorListValue -> LIST_PREFIX + CalculatorListCodec.encode(answer)
                    is CalculatorScalarValue -> NUMBER_PREFIX + answer.real.toPlainString()
                    else -> null
                }
            )
        }
    }

    private const val CURRENT_PREFIX = "current\t"
    private const val X_PREFIX = "x\t"
    private const val ENTRY_PREFIX = "entry\t"

    /** One line of its own, written only while Ans is not in history. Earlier versions skip and drop it. */
    private const val MATRIX_PREFIX = "matrix\t"
    private const val LIST_PREFIX = "list\t"
    private const val NUMBER_PREFIX = "number\t"
    private const val BINARY_OPERATORS = "+-*/^"
    private const val NAME_MARK = CalculatorListMemory.NAME_MARK
    private val STORE_OPERATOR = CalculatorSymbol.STORE.storage
    private val ANSWER_TOKEN = CalculatorSymbol.ANSWER.storage
    private val SCIENTIFIC_EXPONENT_TOKEN = CalculatorSymbol.SCIENTIFIC_EXPONENT.storage
    private val COMPLEX_UNIT = CalculatorSymbol.IMAGINARY_UNIT.storage.single()
    private val PI_TOKEN = CalculatorSymbol.PI.storage.single()
    private val EULER_TOKEN = CalculatorSymbol.EULER.storage.single()
    private const val MAX_HISTORY_ENTRIES = 1_000

    /** Menu tokens that act on Ans when they start an entry. */
    private val ANSWER_SUFFIXES =
        (CalculatorSymbol.conversions + CalculatorSymbol.FACTORIAL + CalculatorSymbol.TRANSPOSE + CalculatorSymbol.CUBED +
            CalculatorSymbol.relations + CalculatorSymbol.booleanOperators).map(CalculatorSymbol::storage)

    /** The row a quit error leaves behind; earlier versions saved a specific message instead. */
    private const val ERROR_RESULT = "Error"
    private const val LEGACY_RANGE_RESULT = "Function result is outside the supported range"
    private val RESULT_EXPONENT_PATTERN = Regex("(?<=\\d)E(?=-?\\d)")
}
