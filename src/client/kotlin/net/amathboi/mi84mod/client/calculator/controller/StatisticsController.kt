package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorStatisticsCommand
import net.amathboi.mi84mod.client.calculator.CalculatorStatisticsVariable
import net.amathboi.mi84mod.client.calculator.CalculatorYFunction
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.HomeCalculation
import net.amathboi.mi84mod.client.calculator.HomeOutcome
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.StatisticsChanges
import net.amathboi.mi84mod.client.calculator.ModeRow
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.EntryNotice
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.StatisticsFormField
import net.amathboi.mi84mod.client.calculator.ui.StatisticsFormState
import net.amathboi.mi84mod.client.calculator.ui.StatisticsResultsState

/**
 * The form of a STAT CALC command and the screen with its results. The form only writes the Home entry that a user
 * could have typed, so both ways calculate, fail and store alike. [CalculatorController] owns view changes: the
 * handlers return the view to go to, or null to stay.
 */
internal object StatisticsController {
    fun openForm(state: CalculatorUiState, command: CalculatorStatisticsCommand, origin: CalculatorView) {
        val form = state.statisticsForm ?: StatisticsFormState().also { state.statisticsForm = it }
        // The menu can be opened over the form itself, whose own origin then stays.
        form.open(command, if (origin == CalculatorView.STATISTICS_FORM) form.originView else origin)
    }

    fun handleForm(command: CalculatorCommand, state: CalculatorUiState): CalculatorView? {
        val form = state.statisticsForm ?: return CalculatorView.HOME
        val box = form.selectedField?.let(form::box)
        when (command) {
            CalculatorCommand.Up -> form.select(form.selectedRow - 1)
            CalculatorCommand.Down -> form.select(form.selectedRow + 1)
            CalculatorCommand.Enter -> if (box == null) calculate(state, form) else form.select(form.selectedRow + 1)
            CalculatorCommand.Clear -> if (box == null || box.text.isEmpty()) return form.originView else box.clearBox()
            CalculatorCommand.Left -> box?.moveLeft()
            CalculatorCommand.Right -> box?.moveRight()
            CalculatorCommand.Delete -> change(state, form) { it.delete() }
            CalculatorCommand.Backspace -> change(state, form) { it.backspace() }
            CalculatorCommand.Negative ->
                if (form.selectedField == StatisticsFormField.PERIOD) box?.appendSign(state.insertMode)
            is CalculatorCommand.Digit -> append(state, command.value.toString())
            else -> SolverController.entryText(command)?.let { append(state, it) }
        }
        return null
    }

    /** Types [text] in the selected box, which ignores everything that no name for it contains. */
    fun append(state: CalculatorUiState, text: String) {
        val form = state.statisticsForm ?: return
        if (form.selectedField == StatisticsFormField.PERIOD) form.box(StatisticsFormField.PERIOD).append(text, state.insertMode)
        else if (form.selectedField?.isName(text) == true) change(state, form) { it.replace(text) }
        else change(state, form) { it.append(text, insertMode = true) }
    }

    private fun change(state: CalculatorUiState, form: StatisticsFormState, edit: (ExpressionField) -> Unit) {
        val field = form.selectedField ?: return
        val box = form.box(field)
        val (text, cursor) = box.text to box.cursor
        edit(box)
        if (!field.accepts(box.text)) {
            box.replace(text, cursor)
            state.notice = EntryNotice.NOT_HERE
        }
        // In an entry this spelling would be Y times 0.
        if (field == StatisticsFormField.EQUATION && box.text == CalculatorYFunction.Y0.name) box.replace(CalculatorYFunction.Y0.storage)
    }

    private fun calculate(state: CalculatorUiState, form: StatisticsFormState) {
        val entry = form.entry() ?: return
        CalculationController.start(state, HomeCalculation(entry, CalculatorDisplayMemory.snapshot())) { outcome ->
            if (state.view == CalculatorView.STATISTICS_FORM) {
                val failure = CalculatorDisplayMemory.finish(outcome, entry)
                state.homeError = failure?.let { HomeErrorState(it, CalculatorView.STATISTICS_FORM) }
                showResults(state, outcome)
            }
        }
    }

    /** Opens the results of a finished entry, when it was a statistics command. */
    fun showResults(state: CalculatorUiState, outcome: HomeOutcome) {
        val changes = (outcome as? HomeOutcome.Succeeded)?.statistics ?: return
        val command = changes.command ?: return
        state.statisticsResults = StatisticsResultsState(command.title, rows(command, changes))
        state.view = CalculatorView.STATISTICS_RESULTS
    }

    private fun rows(command: CalculatorStatisticsCommand, changes: StatisticsChanges): List<String> {
        // A value the lists do not define keeps an empty row, as on the reference calculator.
        fun row(variable: CalculatorStatisticsVariable) =
            "${variable.display}=" + changes.statistics?.values?.get(variable)?.let(ModeSettingsMemory::formatNumber).orEmpty()
        val shown = command.variables +
            command.diagnostics.takeIf { ModeSettingsMemory.isOn(ModeRow.STAT_DIAGNOSTICS) }.orEmpty()
        return listOfNotNull(command.model) + shown.map(::row)
    }

    fun handleResults(command: CalculatorCommand, state: CalculatorUiState): CalculatorView? {
        val results = state.statisticsResults ?: return CalculatorView.HOME
        when (command) {
            CalculatorCommand.Up -> results.scroll(-1)
            CalculatorCommand.Down -> results.scroll(1)
            CalculatorCommand.Enter, CalculatorCommand.Clear -> return CalculatorView.HOME
            else -> Unit
        }
        return null
    }

    /** Text and cursor of the selected box; Calculate has none. */
    fun entryLine(form: StatisticsFormState): CatalogController.EntryLine? =
        form.selectedField?.let(form::box)?.let { CatalogController.EntryLine(it.text, it.cursor) }
}
