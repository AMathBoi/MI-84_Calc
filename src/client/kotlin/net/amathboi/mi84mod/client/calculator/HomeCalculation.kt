package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/** What a finished Home entry asks its owner to do. Nothing has been stored yet. */
sealed interface HomeOutcome {
    data class Failed(val failure: CalculatorEvaluation.Failure) : HomeOutcome

    /**
     * [scalar], [lists] and [matrices] are the stores that `->` or a command replaces. A list may be a new one.
     * [statistics] is what only a statistics command changes. [randomState] is where the random sequence goes on,
     * or null when the entry neither drew from it nor set its seed. [drawing] is for the graph, [functions] for Y=, [mode] for MODE and [polarCoordinates] for FORMAT.
     */
    data class Succeeded(
        val result: CalculatorEvaluation.Success,
        val scalar: Pair<CalculatorVariable, CalculatorScalarValue>?,
        val lists: Map<String, CalculatorListValue>,
        val matrices: Map<CalculatorMatrixName, CalculatorMatrixValue>,
        val statistics: StatisticsChanges?,
        val randomState: Long?,
        val drawing: DrawingChange? = null,
        val functions: FunctionSwitch? = null,
        val mode: ModeChoice? = null,
        val polarCoordinates: Boolean? = null
    ) : HomeOutcome
}

/**
 * One submitted Home entry with everything it reads. Calculating it changes no store, so its owner
 * can still drop the outcome.
 */
class HomeCalculation(val entry: String, private val environment: CalculationSnapshot) {
    private val evaluator = CalculatorExpressionEvaluator(environment)

    /** Whether the owner should let another thread [run] this. */
    val mayTakeLong: Boolean get() = evaluator.mayTakeLong(entry)

    fun run(work: CalculationWork = CalculationWork(CalculationWork.HOME_STEPS)): HomeOutcome {
        if (STORE_OPERATOR in entry) return assignment(work)
        val completed = BracketCompletion.completedEntry(entry)
        val outcome = if (isIncomplete(completed)) HomeOutcome.Failed(incompleteEntryFailure(completed, work))
        else outcome(evaluator.calculate(completed, work, homeEntry = true))
        val location = (outcome as? HomeOutcome.Failed)?.failure?.location as? CalculatorErrorLocation.Entry ?: return outcome
        return HomeOutcome.Failed(outcome.failure.copy(location = CalculatorErrorLocation.Entry(BracketCompletion.placeIn(entry, location.position))))
    }

    private fun failed(failure: CalculatorEvaluation.Failure) = HomeOutcome.Failed(failure.within(entry.length))

    private fun outcome(
        calculated: CalculatedExpression,
        scalar: Pair<CalculatorVariable, CalculatorScalarValue>? = null,
        matrices: Map<CalculatorMatrixName, CalculatorMatrixValue> = emptyMap()
    ): HomeOutcome = when (val result = calculated.result) {
        is CalculatorEvaluation.Failure -> failed(result)
        is CalculatorEvaluation.Success ->
            HomeOutcome.Succeeded(
                result, scalar, calculated.listChanges, calculated.matrixChanges + matrices, calculated.statisticsChanges, calculated.randomState,
                calculated.drawing, calculated.functions, calculated.mode, calculated.polarCoordinates
            )
    }

    /** Finds the text that makes an entry incomplete; nothing is calculated or stored from it. */
    private fun incompleteEntryFailure(completed: String, work: CalculationWork): CalculatorEvaluation.Failure {
        val syntax = CalculatorEvaluation.Failure(
            CalculatorError.SYNTAX,
            CalculatorErrorLocation.Entry(
                ExpressionEditingTokens.unopenedParenthesis(completed) ?: completed.length
            )
        )
        // A command says nothing about where its own arguments end.
        if (CalculatorStoreCommands.positionIn(completed) == 0) return syntax
        val parsed = evaluator.calculate(completed, work) { syntax }.result
        return (parsed as? CalculatorEvaluation.Failure)?.takeIf {
            it.error == CalculatorError.SYNTAX && it.location != CalculatorErrorLocation.Unknown
        } ?: syntax
    }

    /**
     * Evaluates `expression->target`. A scalar stores to A-Z/θ, a real list to a list, a
     * matrix to any matrix name, sizes to the `dim(` of a list or matrix, and a real number to an element of a defined matrix,
     * to an element of a list or the place after its last one, or to rand as its seed.
     * A list name that is new gets a list, unless it is one bare letter, which is always a scalar.
     * Every failure leaves all of them unchanged.
     */
    private fun assignment(work: CalculationWork): HomeOutcome {
        val storeIndex = entry.indexOf(STORE_OPERATOR)
        val target = entry.substring(storeIndex + STORE_OPERATOR.length)
        val targetStart = CalculatorErrorLocation.Entry(storeIndex + STORE_OPERATOR.length)
        if (storeIndex <= 0 || STORE_OPERATOR in target) {
            val misplaced = CalculatorErrorLocation.Entry(entry.lastIndexOf(STORE_OPERATOR))
            return failed(CalculatorEvaluation.Failure(CalculatorError.SYNTAX, misplaced))
        }
        val source = BracketCompletion.completed(entry.substring(0, storeIndex))
        val listName = CalculatorListMemory.nameOf(target)
        val matrixName = CalculatorMatrixName.fromSymbol(target.firstOrNull())
        if (matrixName != null && target.getOrNull(1) == '(') {
            return storeElement(source, matrixName, target.drop(1), storeIndex, targetStart, work)
        }
        listElementIn(target)?.let { (name, reference) ->
            return storeListElement(source, name, reference, target, storeIndex, targetStart, work)
        }
        val outcome = when {
            listName != null -> storeList(source, listName, targetStart, work)
            resizedList(target) != null -> storeDimension(source, checkNotNull(resizedList(target)), targetStart, work)
            resizedMatrix(target) != null ->
                storeSize(source, checkNotNull(resizedMatrix(target)), targetStart, work)
            matrixName != null && target.length == 1 -> storeMatrix(source, matrixName, targetStart, work)
            target == CalculatorSymbol.RANDOM.storage -> storeSeed(source, targetStart, work)
            target.startsWith(CalculatorSymbol.RANDOM.storage) ->
                failed(CalculatorEvaluation.Failure(CalculatorError.SYNTAX, targetStart))
            CalculatorListMemory.isValidNamedList(target) || target == CalculatorVariable.THETA.storage ->
                storeToLetters(source, target, targetStart, work)
            else -> failed(CalculatorEvaluation.Failure(CalculatorError.SYNTAX, targetStart))
        }
        // A `)` supplied for the source ends at the store arrow, not beyond it.
        return if (outcome is HomeOutcome.Failed && outcome.failure.location != targetStart) {
            HomeOutcome.Failed(outcome.failure.within(storeIndex))
        } else {
            outcome
        }
    }

    /** The list and its reference where [target] is `L1(n)` or `@NAME(n)`, or null. */
    private fun listElementIn(target: String): Pair<String, String>? {
        val reference = target.substringBefore('(').takeIf { it.length < target.length } ?: return null
        return CalculatorListMemory.nameOf(reference)?.let { it to reference }
    }

    /** What `dim(...)` holds, whose last parenthesis may be left out, or null for another [target]. */
    private fun resized(target: String): String? = target
        .takeIf { it.startsWith(CalculatorFunction.DIMENSION.entryText) }
        ?.removePrefix(CalculatorFunction.DIMENSION.entryText)?.removeSuffix(")")

    private fun resizedMatrix(target: String): CalculatorMatrixName? =
        resized(target)?.let { CalculatorMatrixName.fromSymbol(it.singleOrNull()) }

    private fun resizedList(target: String): String? = resized(target)?.let(CalculatorListMemory::nameOf)

    /** Elements up to the new size keep their values and the others are zero, also those of a new list. */
    private fun storeDimension(
        source: String,
        name: String,
        target: CalculatorErrorLocation,
        work: CalculationWork
    ): HomeOutcome {
        val limit = CalculatorListValue.MAX_LIST_LENGTH.toBigDecimal()
        val calculated = evaluator.calculate(source, work) { value ->
            val size = (value as? CalculatorScalarValue)?.realOrNull()
            when {
                size == null -> CalculatorError.DATA_TYPE
                size.signum() < 0 || size > limit || !RealScalarFunctions.isInteger(size) -> CalculatorError.INVALID_DIMENSION
                else -> null
            }?.let { CalculatorEvaluation.Failure(it, target) }
        }
        val size = calculated.result.scalarOrNull()?.real?.toInt() ?: return outcome(calculated)
        val kept = environment.lists.value(name)?.values.orEmpty().take(size)
        val zeros = List(size - kept.size) { CalculatorScalarValue(BigDecimal.ZERO) }
        return outcome(calculated.copy(listChanges = mapOf(name to CalculatorListValue(kept + zeros))))
    }

    /** Cells inside the new size keep their values and the others are zero, also those of a new matrix. */
    private fun storeSize(
        source: String,
        name: CalculatorMatrixName,
        target: CalculatorErrorLocation,
        work: CalculationWork
    ): HomeOutcome {
        fun rejection(error: CalculatorError) = CalculatorEvaluation.Failure(error, target)
        val calculated = evaluator.calculate(source, work) { value ->
            if (value !is CalculatorListValue || value.hasComplexValues) return@calculate rejection(CalculatorError.DATA_TYPE)
            val sizes = value.values.map { it.real }
            val limit = CalculatorMatrixValue.MAXIMUM_DIMENSION.toBigDecimal()
            if (sizes.size != 2 || sizes.any { it.signum() <= 0 || it > limit || !RealScalarFunctions.isInteger(it) }) {
                rejection(CalculatorError.INVALID_DIMENSION)
            } else {
                CalculatorMatrixValue.sizeError(sizes[0].toInt(), sizes[1].toInt())?.let(::rejection)
            }
        }
        val sizes = ((calculated.result as? CalculatorEvaluation.Success)?.value as? CalculatorListValue)?.values
            ?: return outcome(calculated)
        val old = environment.matrix(name) ?: CalculatorMatrixValue.SMALLEST
        return outcome(calculated, matrices = mapOf(name to old.resized(sizes[0].real.toInt(), sizes[1].real.toInt())))
    }

    /** One letter or θ takes a scalar, and two to five letters are the name of a list. */
    private fun storeToLetters(
        source: String,
        letters: String,
        target: CalculatorErrorLocation,
        work: CalculationWork
    ): HomeOutcome {
        val variable = letters.singleOrNull()?.let(CalculatorVariable::fromSymbol)
        val calculated = evaluator.calculate(source, work) { value ->
            when {
                variable == null && value is CalculatorListValue -> storedListFailure(value, target)
                // TI makes list A of `{1,2}->A`. Here the letter always means the variable.
                value is CalculatorListValue ->
                    CalculatorEvaluation.Failure(CalculatorError.UNSUPPORTED_LIST, target)
                variable == null -> CalculatorEvaluation.Failure(CalculatorError.SYNTAX, target)
                value !is CalculatorScalarValue -> CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, target)
                else -> null
            }
        }
        val value = (calculated.result as? CalculatorEvaluation.Success)?.value
        if (value is CalculatorListValue) return outcome(calculated.copy(listChanges = mapOf(letters to value)))
        return outcome(calculated, if (variable != null && value is CalculatorScalarValue) variable to value else null)
    }

    /** The answer is the number as entered. Any draws of its own are lost to the new seed. */
    private fun storeSeed(source: String, target: CalculatorErrorLocation, work: CalculationWork): HomeOutcome {
        val calculated = evaluator.calculate(source, work) { value ->
            CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, target)
                .takeIf { (value as? CalculatorScalarValue)?.realOrNull() == null }
        }
        val seed = calculated.result.scalarOrNull()?.realOrNull()
        return outcome(if (seed == null) calculated else calculated.copy(randomState = CalculatorRandom.stateFor(seed)))
    }

    private fun storeList(
        source: String,
        name: String,
        target: CalculatorErrorLocation,
        work: CalculationWork
    ): HomeOutcome {
        val calculated = evaluator.calculate(source, work) { value ->
            if (value is CalculatorListValue) storedListFailure(value, target)
            else CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, target)
        }
        val value = (calculated.result as? CalculatorEvaluation.Success)?.value as? CalculatorListValue
        return outcome(if (value == null) calculated else calculated.copy(listChanges = mapOf(name to value)))
    }

    private fun storedListFailure(value: CalculatorListValue, target: CalculatorErrorLocation): CalculatorEvaluation.Failure? = when {
        value.dimension == 0 -> CalculatorEvaluation.Failure(CalculatorError.SYNTAX)
        // The list editor and list operations accept real elements only.
        value.hasComplexValues -> CalculatorEvaluation.Failure(CalculatorError.UNSUPPORTED_LIST, target)
        else -> null
    }

    private fun storeMatrix(
        source: String,
        name: CalculatorMatrixName,
        target: CalculatorErrorLocation,
        work: CalculationWork
    ): HomeOutcome {
        val calculated = evaluator.calculate(source, work) { value ->
            CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, target).takeIf { value !is CalculatorMatrixValue }
        }
        val value = (calculated.result as? CalculatorEvaluation.Success)?.value as? CalculatorMatrixValue
        return outcome(calculated, matrices = value?.let { mapOf(name to it) }.orEmpty())
    }

    /** Writes one element. [position] is the `(row,column)` after the name, which is read after the value. */
    private fun storeElement(
        source: String,
        name: CalculatorMatrixName,
        position: String,
        storeIndex: Int,
        target: CalculatorErrorLocation.Entry,
        work: CalculationWork
    ): HomeOutcome {
        val calculated = elementValue(source, target, work)
        val value = calculated.result.scalarOrNull() ?: return failedElement(calculated, storeIndex, target)
        val matrix = environment.matrix(name)
            ?: return failed(CalculatorEvaluation.Failure(CalculatorError.UNDEFINED, target))
        return try {
            val (element, drawn) = elementPosition(
                calculated, name.storage + position, listOf(matrix.rows, matrix.columns), name.storage.length, target, work
            )
            outcome(drawn, matrices = mapOf(name to matrix.with(element[0], element[1], value.real)))
        } catch (located: LocatedFailure) {
            failed(located.failure)
        }
    }

    /** The same for `L1(n)`, where the place after the last element adds one while the list has room. */
    private fun storeListElement(
        source: String,
        name: String,
        reference: String,
        text: String,
        storeIndex: Int,
        target: CalculatorErrorLocation.Entry,
        work: CalculationWork
    ): HomeOutcome {
        val calculated = elementValue(source, target, work)
        val value = calculated.result.scalarOrNull() ?: return failedElement(calculated, storeIndex, target)
        val old = environment.lists.value(name)?.values.orEmpty()
        val limit = minOf(old.size + 1, CalculatorListValue.MAX_LIST_LENGTH)
        return try {
            val (element, drawn) = elementPosition(calculated, text, listOf(limit), reference.length, target, work)
            val changed = old.take(element[0] - 1) + value + old.drop(element[0])
            outcome(drawn.copy(listChanges = mapOf(name to CalculatorListValue(changed))))
        } catch (located: LocatedFailure) {
            failed(located.failure)
        }
    }

    /** The real number that [source] stores in one element. */
    private fun elementValue(source: String, target: CalculatorErrorLocation, work: CalculationWork): CalculatedExpression =
        evaluator.calculate(source, work) { value ->
            CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, target)
                .takeIf { (value as? CalculatorScalarValue)?.realOrNull() == null }
        }

    private fun failedElement(
        calculated: CalculatedExpression,
        storeIndex: Int,
        target: CalculatorErrorLocation.Entry
    ): HomeOutcome {
        val failure = calculated.result as CalculatorEvaluation.Failure
        return failed(if (failure.location == target) failure else failure.within(storeIndex))
    }

    /**
     * Where [text], an element with [nameLength] characters before its `(`, stands within [limits], and [calculated] with
     * the draws of its position. Every failure is a [LocatedFailure] in the entry.
     */
    private fun elementPosition(
        calculated: CalculatedExpression,
        text: String,
        limits: List<Int>,
        nameLength: Int,
        target: CalculatorErrorLocation.Entry,
        work: CalculationWork
    ): Pair<List<Int>, CalculatedExpression> = try {
        val position = BracketCompletion.completed(text).drop(nameLength)
        val (element, randomState) =
            evaluator.position(position, limits, calculated.randomState ?: environment.randomState, work)
        element to calculated.copy(randomState = randomState.takeIf { it != environment.randomState })
    } catch (located: LocatedFailure) {
        val failure = located.failure
        val place = (failure.location as? CalculatorErrorLocation.Entry)
            ?.let { CalculatorErrorLocation.Entry(target.position + nameLength + it.position) }
        throw if (place == null) located else LocatedFailure(failure.copy(location = place))
    }

    private fun CalculatorEvaluation.Failure.within(length: Int): CalculatorEvaluation.Failure =
        (location as? CalculatorErrorLocation.Entry)
            ?.let { copy(location = CalculatorErrorLocation.Entry(it.position.coerceAtMost(length))) }
            ?: this

    companion object {
        private val STORE_OPERATOR = CalculatorSymbol.STORE.storage

        fun isIncomplete(completed: String): Boolean =
            !CalculatorStoreCommands.standsAlone(completed) && (
                !ExpressionEditingTokens.endsOperandAt(completed, completed.length) ||
                    completed.count { it == '(' } != completed.count { it == ')' }
                )
    }
}
