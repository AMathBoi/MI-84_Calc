package net.amathboi.mi84mod.client.calculator.controller

import java.math.BigDecimal
import net.amathboi.mi84mod.client.calculator.CalculationSnapshot
import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorError
import net.amathboi.mi84mod.client.calculator.CalculatorErrorLocation
import net.amathboi.mi84mod.client.calculator.CalculatorEvaluation
import net.amathboi.mi84mod.client.calculator.CalculatorNumberFormat
import net.amathboi.mi84mod.client.calculator.CalculatorPersistence
import net.amathboi.mi84mod.client.calculator.CalculatorScalarValue
import net.amathboi.mi84mod.client.calculator.CalculatorTokens
import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.FormatSettingsMemory
import net.amathboi.mi84mod.client.calculator.GraphCalculation
import net.amathboi.mi84mod.client.calculator.GraphCalculationKind
import net.amathboi.mi84mod.client.calculator.GraphOutcome
import net.amathboi.mi84mod.client.calculator.GraphType
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.LocatedFailure
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.RunningCalculation
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarrationSnapshot
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.GraphCalcState
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.TraceState

/** The rows under the graph. An ink of null is that of ordinary text. */
class GraphCalcRows(val label: String, val labelInk: Int?, val first: String, val second: String, val ink: Int?)

/**
 * The CALC menu on the graph: `value`, `zero` and the others ask for places with TRACE's cursor or a typed X, find
 * their point away from the game thread and store it. [CalculatorController] owns view changes.
 */
object GraphCalcController {
    /** What the question or result on the screen was made from. */
    private data class Basis(val snapshot: CalculationSnapshot, val window: GraphWindow?, val used: List<Int>)

    /** What the cursor moves along and a number is typed for. */
    private val variable get() = GraphTypeMemory.type.variable

    /** Opens the graph and asks the first question. Without a window or a function in use it only shows the graph. */
    fun begin(state: CalculatorUiState, kind: GraphCalculationKind) {
        DrawingController.openGraph(state)
        state.trace = DrawingController.window()?.takeIf { YEqualsMemory.used().isNotEmpty() && state.homeError == null }
            ?.let(TraceController::begin) ?: return
        state.graphCalc = GraphCalcState(kind).also(::settle)
    }

    fun handle(command: CalculatorCommand, state: CalculatorUiState) {
        leaveWhenStale(state)
        val calc = state.graphCalc ?: return
        when {
            calc.result != null -> afterResult(command, state, calc)
            calc.entry != null -> edit(command, state, calc)
            else -> ask(command, state, calc)
        }
    }

    /** Ends an item whose functions, window or modes are no longer those it was asked with, or whose graph is gone. */
    fun leaveWhenStale(state: CalculatorUiState) {
        val calc = state.graphCalc ?: return
        if (state.view != CalculatorView.GRAPH) return leave(state)
        if (calc.revision == CalculatorPersistence.revision) return
        if (calc.basis != read()) leave(state) else calc.revision = CalculatorPersistence.revision
    }

    private fun read() = Basis(CalculatorDisplayMemory.snapshot(), DrawingController.window(), YEqualsMemory.used())

    /** What is stored now belongs to the item itself. */
    private fun settle(calc: GraphCalcState) {
        calc.basis = read()
        calc.revision = CalculatorPersistence.revision
    }

    fun leave(state: CalculatorUiState) {
        state.trace = null
    }

    private fun ask(command: CalculatorCommand, state: CalculatorUiState, calc: GraphCalcState) {
        val trace = state.trace ?: return
        when (command) {
            CalculatorCommand.Clear -> leave(state)
            CalculatorCommand.Up, CalculatorCommand.Down -> if (calc.choosesCurve) move(command, trace)
            CalculatorCommand.Left, CalculatorCommand.Right -> move(command, trace)
            CalculatorCommand.Enter -> accept(state, calc, trace, BigDecimal.valueOf(trace.x))
            else -> if (calc.question?.asksCurve != true && writes(command)) {
                calc.entry = ExpressionField()
                edit(command, state, calc)
            }
        }
    }

    private fun move(command: CalculatorCommand, trace: TraceState) {
        DrawingController.window()?.let { TraceController.handle(command, trace, it) }
    }

    private fun writes(command: CalculatorCommand): Boolean =
        command is CalculatorCommand.Digit || command == CalculatorCommand.Negative || SolverController.entryText(command) != null

    private fun edit(command: CalculatorCommand, state: CalculatorUiState, calc: GraphCalcState) {
        val field = calc.entry ?: return
        when (command) {
            CalculatorCommand.Left -> field.moveLeft()
            CalculatorCommand.Right -> field.moveRight()
            CalculatorCommand.Delete -> field.delete()
            CalculatorCommand.Backspace -> field.backspace()
            CalculatorCommand.Negative -> field.appendSign(state.insertMode)
            is CalculatorCommand.Digit -> field.appendDigit(command.value, state.insertMode)
            CalculatorCommand.Clear -> when {
                field.text.isNotEmpty() -> field.clearBox()
                calc.kind == GraphCalculationKind.VALUE -> leave(state)
                else -> calc.entry = null
            }
            CalculatorCommand.Enter -> if (field.text.isNotEmpty()) acceptEntry(state, calc, field.text)
            else -> SolverController.entryText(command)?.let { append(calc, it, state.insertMode) }
        }
    }

    /** What stands before the number that is typed. */
    val entryPrefix: String get() = "${variable.storage}="

    fun append(calc: GraphCalcState, text: String, insertMode: Boolean) {
        calc.entry?.append(text, insertMode)
    }

    private fun acceptEntry(state: CalculatorUiState, calc: GraphCalcState, text: String) {
        val trace = state.trace ?: return
        val window = DrawingController.window() ?: return
        val range = DrawingController.range()
        val x = try {
            CalculatorDisplayMemory.storeEntry(text) { value ->
                val number = (value as? CalculatorScalarValue)?.realOrNull() ?: refuse(CalculatorError.DATA_TYPE)
                val inside = if (range != null) number.toDouble() in range
                else number >= BigDecimal.valueOf(window.xMin) && number <= BigDecimal.valueOf(window.xMax)
                if (!inside) refuse(CalculatorError.INVALID)
                number
            }
        } catch (failure: LocatedFailure) {
            state.homeError = HomeErrorState(failure.failure, CalculatorView.GRAPH)
            return
        }
        // Random numbers in the entry count as used.
        settle(calc)
        if (calc.kind != GraphCalculationKind.VALUE) calc.entry = null
        trace.x = x.toDouble()
        accept(state, calc, trace, x)
    }

    private fun refuse(error: CalculatorError): Nothing =
        throw LocatedFailure(CalculatorEvaluation.Failure(error, CalculatorErrorLocation.Entry(0)))

    /** Takes [x], or the curve under the cursor, and asks the next question or starts the calculation. */
    private fun accept(state: CalculatorUiState, calc: GraphCalcState, trace: TraceState, x: BigDecimal) {
        val function = trace.functionIndex ?: return
        when {
            calc.question?.asksCurve == true -> {
                // An intersection takes two curves, so the first one again is no answer.
                if (function in calc.curves) return
                calc.chooseCurve(function)
                if (calc.curves.size == 1) move(CalculatorCommand.Down, trace)
            }
            calc.lastQuestion -> {
                calc.settleCurve(function)
                calculate(state, calc, calc.points + x)
            }
            else -> calc.answer(function, x)
        }
    }

    private fun calculate(state: CalculatorUiState, calc: GraphCalcState, points: List<BigDecimal>) {
        val window = DrawingController.window() ?: return
        val calculation = GraphCalculation(
            calc.kind, calc.curves.flatMap(YEqualsMemory::rowsOf).map(YEqualsMemory::name), points, window,
            YEqualsMemory.settings(calc.curves.first()).ink, CalculatorDisplayMemory.snapshot(), GraphTypeMemory.type
        )
        fun finish(outcome: GraphOutcome) {
            leaveWhenStale(state)
            if (state.graphCalc === calc) show(state, calc, outcome)
        }
        if (calculation.mayTakeLong) state.calculation = RunningCalculation.start(calculation::run, ::finish)
        else finish(calculation.run())
    }

    /** Shows and stores a finished item. A place without a value is shown and stores nothing. */
    private fun show(state: CalculatorUiState, calc: GraphCalcState, outcome: GraphOutcome) {
        when (outcome) {
            is GraphOutcome.Failed -> state.homeError = HomeErrorState(outcome.failure, CalculatorView.GRAPH)
            is GraphOutcome.Found -> {
                val (x, y) = outcome.x to outcome.y
                if (x != null && y != null) CalculatorDisplayMemory.storeGraphPoint(x, y, outcome.answer, others(x, y, outcome))
                outcome.region?.let { DrawingController.add(state, it) }
                calc.show(outcome)
                (outcome.t ?: x)?.let { state.trace?.x = it.toDouble() }
                settle(calc)
            }
        }
    }

    /** What is stored beside X and Y: T, or R and θ in POLAR and, those of the point, with PolarGC. */
    private fun others(x: BigDecimal, y: BigDecimal, found: GraphOutcome.Found): Map<CalculatorVariable, BigDecimal> = buildMap {
        if (FormatSettingsMemory.usesPolarCoordinates()) TraceController.polar(x.toDouble(), y.toDouble()).let { (distance, angle) ->
            put(CalculatorVariable.R, BigDecimal.valueOf(distance))
            put(CalculatorVariable.THETA, BigDecimal.valueOf(angle))
        }
        found.t?.let { put(variable, it) }
        found.r?.let { put(CalculatorVariable.R, it) }
    }

    /** Goto after an error: to the place in what was typed, or to the question that has to be answered better. */
    fun goTo(state: CalculatorUiState, location: CalculatorErrorLocation, error: CalculatorError) {
        val calc = state.graphCalc ?: return
        val field = calc.entry
        when {
            field != null -> field.placeCursor((location as? CalculatorErrorLocation.Entry)?.position ?: field.text.length)
            error == CalculatorError.BOUND && calc.points.let { it.size == 2 && it[0] >= it[1] } -> calc.askAgain()
        }
    }

    /** The cursor goes on as TRACE or, from a function, freely, a number asks for its value, and Enter puts the item's name away. */
    private fun afterResult(command: CalculatorCommand, state: CalculatorUiState, calc: GraphCalcState) {
        val trace = state.trace ?: return
        val window = DrawingController.window() ?: return
        when (command) {
            CalculatorCommand.Clear -> leave(state)
            CalculatorCommand.Enter -> calc.named = false
            CalculatorCommand.Up, CalculatorCommand.Down, CalculatorCommand.Left, CalculatorCommand.Right -> {
                if (command == CalculatorCommand.Up || command == CalculatorCommand.Down || calc.result?.t != null) {
                    state.trace = TraceState(trace.functionIndex, trace.x).also { TraceController.handle(command, it, window) }
                    return
                }
                val height = calc.result?.y?.toDouble() ?: ((window.yMin + window.yMax) / 2.0)
                state.trace = TraceState(null, trace.x, height).also { TraceController.handle(command, it, window) }
            }
            else -> if (writes(command)) {
                val next = GraphCalcState(GraphCalculationKind.VALUE).also(::settle)
                state.graphCalc = next
                edit(command, state, next)
            }
        }
    }

    /** The question or result with the coordinates that belong to it. A number takes as many digits as [fits] allows in a whole or half row. */
    fun rows(calc: GraphCalcState, trace: TraceState, fits: (text: String, wholeRow: Boolean) -> Boolean): GraphCalcRows {
        val ink = trace.functionIndex?.let { YEqualsMemory.settings(it).textInk }
        val found = calc.result
        if (found == null) {
            val shown = calc.entry == null && FormatSettingsMemory.showsCoordinates()
            val (first, second) = if (shown) TraceController.labels(trace, undefined = "") { fits(it, false) } else "" to ""
            val parameter = if (shown) TraceController.parameterLabel(trace) { fits(it, false) } else null
            return GraphCalcRows(parameter ?: calc.question?.text.orEmpty(), ink.takeIf { parameter != null }, first, second, ink)
        }
        fun number(name: String, value: BigDecimal?, wholeRow: Boolean = false) = if (value == null) name else
            CalculatorNumberFormat.fitting({ fits(it, wholeRow) }) { digits -> name + ModeSettingsMemory.formatNumber(value, digits) }
        // A derivative on a curve over a range is shown by itself, as on the reference.
        if (found.t != null && found.answer != null) {
            return GraphCalcRows(number(calc.kind.result, found.answer, wholeRow = true), ink, "", "", ink)
        }
        val showsOwnAngle = GraphTypeMemory.type == GraphType.POLAR && FormatSettingsMemory.usesPolarCoordinates()
        val label = when {
            showsOwnAngle -> ""
            found.t != null -> number("${variable.storage}=", found.t, wholeRow = true)
            calc.kind == GraphCalculationKind.INTEGRAL -> number(calc.kind.result, found.answer, wholeRow = true)
            calc.kind == GraphCalculationKind.DERIVATIVE -> found.answer?.let { number(calc.kind.result, it, wholeRow = true) }.orEmpty()
            else -> calc.kind.result
        }
        val (first, second) = when {
            found.region != null -> "[${number("", found.region.lower)},${number("", found.region.upper)}]" to ""
            showsOwnAngle -> number("R=", found.r) to number("θ=", found.t)
            !FormatSettingsMemory.usesPolarCoordinates() -> number("X=", found.x) to number("Y=", found.y)
            else -> {
                val x = found.x?.toDouble()
                val y = found.y?.toDouble()
                val polar = if (x == null || y == null) null else TraceController.polar(x, y)
                number("R=", polar?.first?.let(BigDecimal::valueOf)) to number("θ=", polar?.second?.let(BigDecimal::valueOf))
            }
        }
        return GraphCalcRows(label, ink.takeUnless { calc.kind == GraphCalculationKind.INTERSECT }, first, second, ink)
    }

    /** The name of the item for the status line, or null without one. */
    fun title(state: CalculatorUiState): String? =
        state.graphCalc?.takeIf { state.view == CalculatorView.GRAPH && state.homeError == null && it.named }?.kind?.title

    fun narration(state: CalculatorUiState): CalculatorNarrationSnapshot? {
        val calc = state.graphCalc?.takeIf { state.view == CalculatorView.GRAPH } ?: return null
        val trace = state.trace ?: return null
        val rows = rows(calc, trace) { _, _ -> true }
        val function = trace.functionIndex?.let(YEqualsMemory::name)
        val entry = calc.entry?.let { entryPrefix + it.text.ifEmpty { "empty" } }
        return CalculatorNarrationSnapshot(
            listOfNotNull("Graph", calc.kind.title ?: "CALC ${calc.kind.label}", function, rows.label, rows.first, rows.second, entry)
                .filter(String::isNotEmpty).joinToString(", ").let(CalculatorTokens::readable),
            when {
                calc.result != null -> if (calc.result?.t != null) "Left and Right go along the curve, Up and Down change it, a number asks for its value, Clear leaves."
                else "Left and Right move freely, Up and Down change the function, a number asks for its value, Clear leaves."
                calc.entry != null -> "Type ${variable.storage} and press Enter. Clear empties the line or goes back."
                calc.question?.asksCurve == true -> "Up and Down choose the curve, Enter takes it, Clear leaves."
                calc.choosesCurve -> "Left and Right move, Up and Down choose the function, or type ${variable.storage}. Enter goes on, Clear leaves."
                else -> "Left and Right move, or type X. Enter goes on, Clear leaves."
            }
        )
    }
}
