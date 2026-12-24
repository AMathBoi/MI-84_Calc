package net.amathboi.mi84mod.client.calculator.controller

import java.math.BigDecimal
import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorError
import net.amathboi.mi84mod.client.calculator.CalculatorErrorLocation
import net.amathboi.mi84mod.client.calculator.CalculatorEvaluation
import net.amathboi.mi84mod.client.calculator.CalculatorListValue
import net.amathboi.mi84mod.client.calculator.CalculatorRecall
import net.amathboi.mi84mod.client.calculator.CalculatorScalarValue
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.CalculatorVariableMemory
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.LocatedFailure
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.RunningCalculation
import net.amathboi.mi84mod.client.calculator.SolverCalculation
import net.amathboi.mi84mod.client.calculator.SolverEquation
import net.amathboi.mi84mod.client.calculator.SolverMemory
import net.amathboi.mi84mod.client.calculator.SolverOutcome
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.entryToken
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.SolverScreen
import net.amathboi.mi84mod.client.calculator.ui.SolverState

/** The Numeric Solver's equation and value screens, and SOLVE. [CalculatorController] owns view changes. */
internal object SolverController {
    /** Continues with the remembered equation, or asks for one. */
    fun open(state: CalculatorUiState) {
        val solver = state.solver ?: SolverState().also { state.solver = it }
        val variables = if (SolverMemory.isEmpty) null else runCatching(::readVariables).getOrNull()
        when {
            variables == null -> solver.screen = SolverScreen.EQUATION
            solver.screen == SolverScreen.VALUES && solver.variables == variables -> if (!solver.edited) showRow(solver)
            else -> showValues(solver, variables)
        }
    }

    /** Stores a valid entry when its screen is left; any other stays as it was typed. */
    fun leave(state: CalculatorUiState) {
        state.solver?.let { runCatching { store(it) } }
    }

    fun handle(command: CalculatorCommand, state: CalculatorUiState) {
        val solver = state.solver ?: return
        when (command) {
            CalculatorCommand.Solve -> solve(state, solver)
            CalculatorCommand.Up -> if (solver.activeField?.moveVertically(-1) != true) up(state, solver)
            CalculatorCommand.Down -> if (solver.activeField?.moveVertically(1) != true) down(state, solver)
            CalculatorCommand.Enter ->
                if (solver.screen == SolverScreen.EQUATION && solver.side == 1) acceptEquation(state, solver)
                else down(state, solver)
            CalculatorCommand.Left -> edit(solver, keepsText = true, ExpressionField::moveLeft)
            CalculatorCommand.Right -> edit(solver, keepsText = true, ExpressionField::moveRight)
            CalculatorCommand.Delete -> edit(solver, keepsText = true, ExpressionField::delete)
            CalculatorCommand.Backspace -> edit(solver, keepsText = true, ExpressionField::backspace)
            CalculatorCommand.Clear -> edit(solver, change = ExpressionField::clearBox)
            CalculatorCommand.Negative -> edit(solver) { it.appendSign(state.insertMode) }
            is CalculatorCommand.Digit -> edit(solver) { it.appendDigit(command.value, state.insertMode) }
            else -> entryText(command)?.let { append(solver, it, state.insertMode) }
        }
    }

    /** Presses the label above GRAPH, or returns false when there is none. */
    fun pressSoftKey(state: CalculatorUiState): Boolean {
        val solver = state.solver ?: return false
        when {
            solver.softKey == null -> return false
            solver.screen == SolverScreen.EQUATION -> acceptEquation(state, solver)
            else -> solve(state, solver)
        }
        return true
    }

    /**
     * Changes the active line. A row still showing its stored value is replaced by what is typed,
     * unless the change [keepsText] to correct it in place.
     */
    fun edit(solver: SolverState, keepsText: Boolean = false, change: (ExpressionField) -> Unit) {
        if (solver.screen == SolverScreen.EQUATION) return SolverMemory.edit(solver.side, change)
        val before = solver.entry.text
        if (solver.edited || keepsText) change(solver.entry)
        else if (!solver.entry.typeOver(change)) return
        solver.edited = true
        if (solver.entry.text != before) solver.solved = null
    }

    fun append(solver: SolverState, text: String, insertMode: Boolean) = edit(solver) { it.append(text, insertMode) }

    fun goTo(state: CalculatorUiState, location: CalculatorErrorLocation) {
        val solver = state.solver ?: return
        when (location) {
            is CalculatorErrorLocation.SolverEquation -> {
                solver.screen = SolverScreen.EQUATION
                solver.side = location.side
                SolverMemory.sides[location.side].placeCursor(location.position)
            }
            is CalculatorErrorLocation.Entry -> solver.entry.placeCursor(location.position)
            // Only an entry can fail without a place; the search itself always names its row.
            else -> solver.entry.placeCursor(solver.entry.text.length)
        }
    }

    private fun up(state: CalculatorUiState, solver: SolverState) {
        SolverMemory.sides.forEach(ExpressionField::leave)
        when {
            solver.screen == SolverScreen.EQUATION -> solver.side = 0
            !storeOrReport(state, solver) -> Unit
            solver.selectedRow > 0 -> selectRow(solver, solver.selectedRow - 1)
            else -> {
                solver.screen = SolverScreen.EQUATION
                solver.side = 1
            }
        }
    }

    private fun down(state: CalculatorUiState, solver: SolverState) {
        SolverMemory.sides.forEach(ExpressionField::leave)
        when {
            solver.screen == SolverScreen.EQUATION -> solver.side = 1
            storeOrReport(state, solver) -> selectRow(solver, solver.selectedRow + 1)
        }
    }

    private fun acceptEquation(state: CalculatorUiState, solver: SolverState) {
        if (SolverMemory.isEmpty) return
        try {
            showValues(solver, readVariables())
        } catch (failure: LocatedFailure) {
            report(state, failure.failure)
        }
    }

    private fun readVariables(): List<CalculatorVariable> =
        SolverEquation.variables(SolverMemory.equation, CalculatorDisplayMemory.snapshot())

    private fun showValues(solver: SolverState, variables: List<CalculatorVariable>) {
        solver.screen = SolverScreen.VALUES
        solver.variables = variables
        clearResult(solver)
        selectRow(solver, 0)
    }

    private fun selectRow(solver: SolverState, row: Int) {
        solver.selectedRow = row.coerceIn(0, solver.variables.size)
        showRow(solver)
    }

    private fun showRow(solver: SolverState) {
        solver.edited = false
        solver.entry.replace(rowText(solver.selectedVariable), 0)
    }

    /** The stored value behind a row; null is the row of the bounds. */
    fun rowText(variable: CalculatorVariable?): String =
        if (variable != null) CalculatorRecall.shownText(CalculatorVariableMemory.value(variable))
        else "{${CalculatorRecall.shownText(CalculatorScalarValue(SolverMemory.lower))},${CalculatorRecall.shownText(CalculatorScalarValue(SolverMemory.upper))}}"

    private fun clearResult(solver: SolverState) {
        solver.solved = null
        solver.difference = null
    }

    /** What a key writes in a line of its own, or null for one that writes nothing there. */
    fun entryText(command: CalculatorCommand): String? = when (command) {
        is CalculatorCommand.Operator -> command.value.toString()
        is CalculatorCommand.Function -> "${command.name}("
        is CalculatorCommand.InsertVariable -> command.variable.storage
        CalculatorCommand.Decimal -> "."
        CalculatorCommand.Variable -> CalculatorVariable.X.storage
        CalculatorCommand.Square -> CalculatorSymbol.SQUARED.storage
        CalculatorCommand.Reciprocal -> CalculatorSymbol.RECIPROCAL.storage
        CalculatorCommand.OpenParenthesis -> "("
        CalculatorCommand.CloseParenthesis -> ")"
        CalculatorCommand.Comma -> ","
        else -> command.entryToken?.entryText
    }

    private fun report(state: CalculatorUiState, failure: CalculatorEvaluation.Failure) {
        state.homeError = HomeErrorState(failure, CalculatorView.SOLVER)
    }

    private fun storeOrReport(state: CalculatorUiState, solver: SolverState): Boolean = try {
        store(solver)
        true
    } catch (failure: LocatedFailure) {
        report(state, failure.failure)
        false
    }

    /** Stores the edited row. A blank or unchanged one keeps its value, with all its digits. */
    private fun store(solver: SolverState) {
        if (solver.screen != SolverScreen.VALUES || !solver.edited) return
        val variable = solver.selectedVariable
        val text = solver.entry.text
        if (text.isNotEmpty() && text != rowText(variable)) {
            if (variable == null) storeBounds(text) else CalculatorVariableMemory.set(variable, realNumber(text))
        }
        showRow(solver)
    }

    private fun realNumber(text: String): BigDecimal = CalculatorDisplayMemory.storeEntry(text) { value ->
        (value as? CalculatorScalarValue)?.realOrNull() ?: refuse(CalculatorError.DATA_TYPE)
    }

    /** `{lower,upper}`, whose closing brace may be left out like a closing parenthesis. */
    private fun storeBounds(text: String) {
        val (lower, upper) = CalculatorDisplayMemory.storeEntry(if (text.startsWith('{') && '}' !in text) "$text}" else text) { value ->
            val bounds = value as? CalculatorListValue ?: refuse(CalculatorError.DATA_TYPE)
            if (bounds.dimension != 2) refuse(CalculatorError.INVALID_DIMENSION)
            val ends = bounds.values.map { it.realOrNull() ?: refuse(CalculatorError.DATA_TYPE) }
            if (ends[0] >= ends[1]) refuse(CalculatorError.BOUND)
            ends
        }
        SolverMemory.setBounds(lower, upper)
    }

    private fun refuse(error: CalculatorError): Nothing =
        throw LocatedFailure(CalculatorEvaluation.Failure(error, CalculatorErrorLocation.Entry(0)))

    /** Looks for the selected variable on another thread, starting from its value. */
    private fun solve(state: CalculatorUiState, solver: SolverState) {
        if (solver.screen != SolverScreen.VALUES) return
        val variable = solver.selectedVariable ?: return
        if (!storeOrReport(state, solver)) return
        clearResult(solver)
        val guess = CalculatorVariableMemory.value(variable).realOrNull()
        if (guess == null || solver.variables.any { CalculatorVariableMemory.value(it).imaginary != null }) {
            report(state, CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, CalculatorErrorLocation.Entry(0)))
            return
        }
        val equation = SolverMemory.equation
        val calculation = SolverCalculation(
            equation, variable, guess, SolverMemory.lower, SolverMemory.upper, CalculatorDisplayMemory.snapshot()
        )
        state.calculation = RunningCalculation.start(calculation::run) { outcome ->
            // Nothing can be edited while it runs; this guards the stored variable all the same.
            if (state.view == CalculatorView.SOLVER && solver.selectedVariable == variable && SolverMemory.equation == equation) {
                finish(state, solver, variable, outcome)
            }
        }
    }

    private fun finish(state: CalculatorUiState, solver: SolverState, variable: CalculatorVariable, outcome: SolverOutcome) {
        val residual = when (outcome) {
            is SolverOutcome.Solved -> {
                CalculatorVariableMemory.set(variable, outcome.root)
                showRow(solver)
                solver.solved = variable
                outcome.residual
            }
            is SolverOutcome.Failed -> {
                report(state, outcome.failure)
                outcome.residual
            }
        }
        solver.difference = residual?.let(ModeSettingsMemory::formatNumber)
    }
}
