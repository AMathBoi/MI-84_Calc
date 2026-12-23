package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/** What a command stores once all of it has succeeded. */
internal data class CommandChanges(
    val lists: Map<String, CalculatorListValue> = emptyMap(),
    val matrices: Map<CalculatorMatrixName, CalculatorMatrixValue> = emptyMap(),
    val statistics: StatisticsChanges? = null,
    val drawing: DrawingChange? = null,
    val functions: FunctionSwitch? = null,
    val mode: ModeChoice? = null,
    val polarCoordinates: Boolean? = null
)

/**
 * `Fill(`, `SortA(`, `SortD(`, `ClrList`, `Matr►list(` and `List►matr(`, which store into the names among their
 * arguments and answer Done, the statistics commands, those that choose a setting or switch functions and those that draw. Each has to be a Home entry of
 * its own, and it changes every target or none.
 * [evaluate] reads one argument at its place in the entry, and every failure is a [LocatedFailure].
 */
internal class CalculatorStoreCommands(
    private val lists: CalculatorListStore,
    private val matrix: (CalculatorMatrixName) -> CalculatorMatrixValue?,
    private val graphType: GraphType,
    private val work: CalculationWork,
    private val evaluate: (IntRange) -> CalculatorValue
) {
    /** The changes of the command that starts [entry], whose parentheses are all closed. */
    fun run(entry: String): CommandChanges {
        if (entry.startsWith(CLEAR_LISTS)) return clearLists(entry)
        CalculatorStatisticsCommand.fromSymbol(entry[0])?.let { return statistics(entry, it) }
        if (entry.startsWith(CLEAR_DRAWINGS)) {
            if (entry != CLEAR_DRAWINGS) fail(CalculatorError.SYNTAX, CLEAR_DRAWINGS.length)
            return CommandChanges(drawing = DrawingChange.Clear)
        }
        switches.entries.firstOrNull { (word) -> entry.startsWith(word) }?.let { (word, on) -> return switchFunctions(entry, word, on) }
        if (entry.startsWith(FIX)) return fix(entry)
        (modes.keys + coordinates.keys).filter(entry::startsWith).maxByOrNull(String::length)?.let { word ->
            if (entry.length != word.length) fail(CalculatorError.SYNTAX, word.length)
            return CommandChanges(mode = modes[word], polarCoordinates = coordinates[word])
        }
        val (function, name) = checkNotNull(CalculatorTokens.functionIdentifiers.startingAt(entry, 0))
        val call = argumentsFrom(entry, name.length + 1)
        if (call.end == entry.length) fail(CalculatorError.SYNTAX, entry.length)
        requireAll(call)
        if (call.end != entry.lastIndex) fail(CalculatorError.SYNTAX, call.end + 1)
        if (call.arguments.size !in checkNotNull(function.matrixArguments ?: function.listArguments ?: function.realArguments)) {
            fail(CalculatorError.ARGUMENT, call.end)
        }
        return when (function) {
            CalculatorFunction.FILL -> fill(entry, call.arguments)
            CalculatorFunction.SORT_ASCENDING, CalculatorFunction.SORT_DESCENDING ->
                sort(entry, call, ascending = function == CalculatorFunction.SORT_ASCENDING)
            CalculatorFunction.MATRIX_TO_LISTS -> matrixToLists(entry, call)
            in CalculatorFunction.shades -> shade(function, call)
            else -> listsToMatrix(entry, call.arguments)
        }
    }

    /** One value in every element of a list or matrix, which keeps its size. */
    private fun fill(entry: String, arguments: List<IntRange>): CommandChanges {
        val (source, target) = arguments
        val matrixName = matrixName(entry, target)
        if (matrixName != null) {
            val value = real(source)
            val old = matrix(matrixName) ?: fail(CalculatorError.UNDEFINED, target.first)
            work.step(old.rows)
            val filled = CalculatorMatrixValue(old.rows, old.columns, List(old.cells.size) { value })
            return CommandChanges(matrices = mapOf(matrixName to filled))
        }
        val value = evaluate(source) as? CalculatorScalarValue ?: fail(CalculatorError.DATA_TYPE, source.last + 1)
        val name = listName(entry, target)
        val old = storedList(name, target)
        if (value.realOrNull() == null) fail(CalculatorError.UNSUPPORTED_LIST, source.last + 1)
        return CommandChanges(lists = mapOf(name to CalculatorListValue(List(old.dimension) { value })))
    }

    /** The first list is put in order, and the others take the same moves. */
    private fun sort(entry: String, call: Call, ascending: Boolean): CommandChanges {
        val names = call.arguments.map { listName(entry, it) }
        val sources = names.zip(call.arguments, ::storedList)
        if (sources.any { it.dimension != sources[0].dimension }) fail(CalculatorError.DIMENSION_MISMATCH, call.end)
        return CommandChanges(lists = names.zip(CalculatorListOperations.sortTogether(sources, ascending)).toMap())
    }

    /** Empties lists. One that does not exist is left out, not created. */
    private fun clearLists(entry: String): CommandChanges {
        val call = argumentsFrom(entry, CLEAR_LISTS.length)
        requireAll(call)
        if (call.end != entry.length) fail(CalculatorError.SYNTAX, call.end)
        val names = call.arguments.map { listName(entry, it) }.filter { lists.value(it) != null }
        return CommandChanges(lists = names.associateWith { CalculatorListValue(emptyList()) })
    }

    /** Shows as many decimals as the number after the word. */
    private fun fix(entry: String): CommandChanges {
        val call = argumentsFrom(entry, FIX.length)
        requireAll(call)
        if (call.end != entry.length) fail(CalculatorError.SYNTAX, call.end)
        if (call.arguments.size > 1) fail(CalculatorError.ARGUMENT, call.end)
        return CommandChanges(mode = ModeChoice(ModeRow.DECIMAL_DISPLAY, numberIn(DECIMALS, call.arguments.single()).toInt().toString()))
    }

    /** Switches the curves of the graph type with the numbers after [word], or all of them when there are none. */
    private fun switchFunctions(entry: String, word: String, on: Boolean): CommandChanges {
        if (entry == word) return CommandChanges(functions = FunctionSwitch(null, on))
        val call = argumentsFrom(entry, word.length)
        requireAll(call)
        if (call.end != entry.length) fail(CalculatorError.SYNTAX, call.end)
        val curves = graphType.numbered
        val numbers = BigDecimal(curves.keys.min())..BigDecimal(curves.keys.max())
        val functions = call.arguments.map { curves.getValue(numberIn(numbers, it).toInt()) }
        return CommandChanges(functions = FunctionSwitch(functions.toSet(), on))
    }

    /** Columns go to the lists in order, as many as there are of both, or one numbered column to one list. */
    private fun matrixToLists(entry: String, call: Call): CommandChanges {
        val arguments = call.arguments
        val source = evaluate(arguments[0]) as? CalculatorMatrixValue ?: fail(CalculatorError.DATA_TYPE, arguments[0].last + 1)
        val hasColumn = CalculatorListMemory.nameOf(entry.substring(arguments[1])) == null
        val targets = arguments.drop(if (hasColumn) 2 else 1)
        val first = if (!hasColumn) 1 else {
            val column = real(arguments[1])
            if (targets.size != 1) fail(CalculatorError.ARGUMENT, call.end)
            if (column.signum() <= 0 || column > BigDecimal(source.columns) || !RealScalarFunctions.isInteger(column)) {
                fail(CalculatorError.INVALID_DIMENSION, arguments[1].last + 1)
            }
            column.toInt()
        }
        val names = targets.map { listName(entry, it) }
        return CommandChanges(
            lists = names.zip(first..source.columns).associate { (name, column) ->
                work.step(source.rows)
                name to CalculatorListValue((1..source.rows).map { CalculatorScalarValue(source[it, column]) })
            }
        )
    }

    /** Each list is a column. Shorter ones are filled up with zeros. */
    private fun listsToMatrix(entry: String, arguments: List<IntRange>): CommandChanges {
        val target = arguments.last()
        val name = matrixName(entry, target) ?: fail(CalculatorError.ARGUMENT, target.first)
        val sources = arguments.dropLast(1)
        sources.firstOrNull { matrixName(entry, it) != null }?.let { fail(CalculatorError.SYNTAX, it.first) }
        CalculatorMatrixValue.sizeError(1, sources.size)?.let { fail(it, target.first) }
        val columns = sources.map { source ->
            val list = evaluate(source) as? CalculatorListValue
            if (list == null || list.hasComplexValues) fail(CalculatorError.DATA_TYPE, source.last + 1)
            if (list.dimension == 0) fail(CalculatorError.INVALID_DIMENSION, source.last + 1)
            list.values
        }
        val rows = columns.maxOf { it.size }
        CalculatorMatrixValue.sizeError(rows, columns.size)?.let { fail(it, target.first) }
        work.step(rows)
        val cells = (0 until rows).flatMap { row -> columns.map { it.getOrNull(row)?.real ?: BigDecimal.ZERO } }
        return CommandChanges(matrices = mapOf(name to CalculatorMatrixValue(rows, columns.size, cells)))
    }

    /**
     * `command [lists[,frequencies]][,Yn]`, with L1 and L2 when no list is named; `SinReg` has
     * `[iterations,]lists[,period]` instead. The results, the residuals and the equation all come from the lists as
     * they were before.
     */
    private fun statistics(entry: String, command: CalculatorStatisticsCommand): CommandChanges {
        val call = argumentsFrom(entry, 1)
        if (call.end != entry.length) fail(CalculatorError.SYNTAX, call.end)
        val arguments = if (entry.length == 1) emptyList() else call.arguments.also { requireAll(call) }
        val target = arguments.lastOrNull()?.takeIf { command.isRegression }?.let { functionName(entry, it) }
        val values = if (target == null) arguments else arguments.dropLast(1)
        fun number(argument: IntRange?): IntRange? =
            argument?.takeIf { command.takesPeriod && CalculatorListMemory.nameOf(entry.substring(it)) == null }
        val iterations = number(values.firstOrNull())
        val period = number(values.drop(if (iterations == null) 0 else 1).lastOrNull())
        val lists = values.filter { it != iterations && it != period }
        val sine = SineOptions(
            iterations?.let { numberIn(SineOptions.ITERATIONS, it).toInt() } ?: SineOptions.DEFAULT_ITERATIONS,
            period?.let { real(it).also { value -> if (value.signum() <= 0) fail(CalculatorError.DOMAIN, it.first) } }
        )
        val names = lists.map { argument ->
            CalculatorListMemory.nameOf(entry.substring(argument))
                ?: fail(if (evaluate(argument) is CalculatorScalarValue) CalculatorError.DATA_TYPE else CalculatorError.SYNTAX, argument.first)
        }
        val most = if (command.takesPeriod) command.lists else command.lists + 1
        if ((names.isNotEmpty() || values.isNotEmpty()) && names.size !in command.lists..most) fail(CalculatorError.ARGUMENT, call.end)
        val end = entry.length..entry.length
        val places = lists.ifEmpty { List(command.lists) { end } }
        val sources = names.ifEmpty { defaultLists(command) }
        val stored = sources.zip(places, ::storedList)
        stored.indexOfFirst { it.dimension != stored[0].dimension }.takeIf { it > 0 }
            ?.let { fail(CalculatorError.DIMENSION_MISMATCH, places[it].first) }
        val frequencies = stored.getOrNull(command.lists)
        return try {
            val calculation = StatisticsCalculation(stored[0], stored.getOrNull(1).takeIf { command.lists == 2 }, frequencies, work)
            val (readsX, readsY) = calculation.canRead(command)
            if (!readsX || !readsY) fail(CalculatorError.DOMAIN, places[if (readsX) 1 else 0].first)
            val (results, fit) = calculation.run(command, sine)
            CommandChanges(
                lists = fit?.let { mapOf(RESIDUALS to calculation.residuals(it)) }.orEmpty(),
                statistics = StatisticsChanges(command, CalculatorStatistics(results, fit?.text, sources.toSet()), target)
            )
        } catch (failure: CalculatorEvaluationException) {
            if (failure.error == CalculatorError.BREAK || failure.error == CalculatorError.WORK_LIMIT) throw failure
            // Only these come from the frequencies when there are any; everything else is a matter of the values.
            val place = places.getOrNull(command.lists).takeIf { failure.error in FREQUENCY_ERRORS } ?: places[0]
            fail(failure.error, place.first)
        }
    }

    /** The arguments of a cumulative function and a color. Whatever that function refuses is refused here. */
    private fun shade(function: CalculatorFunction, call: Call): CommandChanges {
        val hasColor = call.arguments.size == checkNotNull(function.realArguments).last
        val numbers = (if (hasColor) call.arguments.dropLast(1) else call.arguments).map(::real)
        val color = if (hasColor) DrawingColor.numbered(numberIn(DrawingColor.numbers, call.arguments.last()).toInt()) else DrawingColor.BLUE
        val area = try {
            ProbabilityDistributions(work).value(CalculatorFunction.shades.getValue(function).area, numbers)
        } catch (failure: CalculatorEvaluationException) {
            if (failure.error == CalculatorError.BREAK || failure.error == CalculatorError.WORK_LIMIT) throw failure
            fail(failure.error, call.end)
        }
        return CommandChanges(
            drawing = DrawingChange.Add(DistributionShade(function, numbers[0], numbers[1], numbers.drop(2), color, area))
        )
    }

    private fun real(argument: IntRange): BigDecimal =
        (evaluate(argument) as? CalculatorScalarValue)?.realOrNull() ?: fail(CalculatorError.DATA_TYPE, argument.last + 1)

    private fun numberIn(range: ClosedRange<BigDecimal>, argument: IntRange): BigDecimal =
        real(argument).also { if (it !in range || !RealScalarFunctions.isInteger(it)) fail(CalculatorError.DOMAIN, argument.first) }

    private fun listName(entry: String, target: IntRange): String =
        CalculatorListMemory.nameOf(entry.substring(target)) ?: fail(CalculatorError.SYNTAX, target.first)

    /** The elements of an existing list that a command can work on, each a step of [work]. */
    private fun storedList(name: String, target: IntRange): CalculatorListValue {
        val list = lists.value(name) ?: fail(CalculatorError.UNDEFINED, target.first)
        if (list.dimension == 0) fail(CalculatorError.INVALID_DIMENSION, target.first)
        if (list.hasComplexValues) fail(CalculatorError.UNSUPPORTED_LIST, target.first)
        work.step(list.dimension)
        return list
    }

    private fun requireAll(call: Call) {
        call.arguments.firstOrNull { it.isEmpty() }?.let { fail(CalculatorError.SYNTAX, it.first) }
    }

    /** The arguments of one command, and where the `)` after them is or the length of the entry without one. */
    private class Call(val arguments: List<IntRange>, val end: Int)

    companion object {
        private val CLEAR_LISTS = CalculatorSymbol.CLEAR_LISTS.storage
        private val CLEAR_DRAWINGS = CalculatorSymbol.CLEAR_DRAWINGS.storage
        private val FIX = CalculatorSymbol.FIXED_DECIMALS.storage
        private val DECIMALS = BigDecimal.ZERO..BigDecimal(9)
        private val modes = CalculatorSymbol.modeCommands.mapKeys { (command) -> command.storage }
        private val coordinates = CalculatorSymbol.coordinateCommands.mapKeys { (command) -> command.storage }
        private val switches =
            CalculatorSymbol.functionSwitches.associate { it.storage to (it == CalculatorSymbol.FUNCTIONS_ON) }
        private val openers = CalculatorFunction.commands.map(CalculatorFunction::entryText) + CLEAR_LISTS + CLEAR_DRAWINGS +
            CalculatorStatisticsCommand.entries.map(CalculatorStatisticsCommand::storage) + modes.keys + FIX + coordinates.keys + switches.keys

        private val FREQUENCY_ERRORS = setOf(CalculatorError.STAT, CalculatorError.DIVISION_BY_ZERO)

        /** The list a regression leaves its residuals in, as on the reference calculator. */
        const val RESIDUALS = "RESID"

        private fun defaultLists(command: CalculatorStatisticsCommand): List<String> =
            CalculatorListName.entries.take(command.lists).map(CalculatorListName::token)

        /** The lists that a statistics command in [expression] uses without naming them. */
        fun unnamedLists(expression: String): List<String> = CalculatorStatisticsCommand.fromSymbol(expression.firstOrNull())
            ?.takeIf { expression.length == 1 || functionName(expression, 1..expression.lastIndex) != null }
            ?.let(::defaultLists).orEmpty()

        /** Whether [entry] is only the word of a command that needs nothing after it. */
        fun standsAlone(entry: String): Boolean =
            entry in modes || entry in coordinates || entry in switches || entry == CLEAR_DRAWINGS || CalculatorStatisticsCommand.fromSymbol(entry.singleOrNull()) != null

        /** The Y function that is the whole [argument], or null. */
        private fun functionName(entry: String, argument: IntRange): CalculatorYFunction? =
            CalculatorTokens.namedVariableNames.startingAt(entry, argument.first)
                ?.takeIf { it.text.length == argument.count() }?.token as? CalculatorYFunction

        /** Where the first of these commands is in [expression], or null. The end of `►Polar` is no command. */
        fun positionIn(expression: String): Int? = expression.indices.firstOrNull { index ->
            expression.getOrNull(index - 1) != '►' && openers.any { expression.startsWith(it, index) }
        }

        private fun matrixName(entry: String, argument: IntRange): CalculatorMatrixName? =
            CalculatorMatrixName.fromSymbol(entry.substring(argument).singleOrNull())

        private fun argumentsFrom(entry: String, first: Int): Call {
            val arguments = mutableListOf<IntRange>()
            var depth = 0
            var start = first
            for (position in first until entry.length) {
                val character = entry[position]
                if (depth == 0 && character == ')') return Call(arguments + listOf(start until position), position)
                if (depth == 0 && character == ',') {
                    arguments += start until position
                    start = position + 1
                }
                if (character in "({[") depth++
                if (character in ")}]") depth--
            }
            return Call(arguments + listOf(start until entry.length), entry.length)
        }

        private fun fail(error: CalculatorError, position: Int): Nothing =
            throw LocatedFailure(CalculatorEvaluation.Failure(error, CalculatorErrorLocation.Entry(position)))
    }
}
