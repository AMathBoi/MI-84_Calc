package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorFunction
import net.amathboi.mi84mod.client.calculator.HomeCalculation
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.DistributionFormState
import net.amathboi.mi84mod.client.calculator.ui.FormPlace
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState

/**
 * The form of a DISTR function. It lies over the entry line it was opened from, whose open template and fraction wait
 * in its [FormPlace]. Its result is text for that line, pasted by [CalculatorController]. Only a shade is run at once, as
 * the Home entry that a user could have typed, and leaves the line alone.
 */
internal object DistributionController {
    fun open(state: CalculatorUiState, function: CalculatorFunction, returnView: CalculatorView) {
        val form = state.distributionForm ?: DistributionFormState().also { state.distributionForm = it }
        form.open(function, FormPlace(state.view, returnView, state.template, state.fractionTemplate))
        cover(state)
    }

    private fun cover(state: CalculatorUiState) {
        state.template = null
        state.fractionTemplate = null
        state.view = CalculatorView.DISTRIBUTION_FORM
    }

    /** Uncovers the entry line exactly as it was. Does nothing while no form is open. */
    fun leave(state: CalculatorUiState, forPaste: Boolean = false) {
        val form = state.distributionForm ?: return
        val place = form.place ?: return
        form.place = null
        state.view = if (forPaste) place.view else place.returnView
        state.template = place.template
        state.fractionTemplate = place.fraction
    }

    /** Pastes the finished call with [paste], or stays open with a reason when the line did not take it. */
    private fun finish(state: CalculatorUiState, form: DistributionFormState, paste: (String) -> Unit) {
        val call = form.call() ?: return
        val place = form.place
        leave(state, forPaste = true)
        val before = CatalogController.entryLine(state)
        paste(call)
        if (CatalogController.entryLine(state) != before) return
        form.place = place
        cover(state)
        form.refuse(TOO_LONG)
    }

    /** Shows the drawing after [openGraph], or an error over the form. A stopped or failed command draws nothing. */
    private fun draw(state: CalculatorUiState, form: DistributionFormState, openGraph: () -> Unit) {
        val entry = form.call() ?: return
        if (!CalculatorDisplayMemory.holds(entry)) return form.refuse(TOO_LONG_TO_DRAW)
        CalculationController.start(state, HomeCalculation(entry, CalculatorDisplayMemory.snapshot())) { outcome ->
            if (state.view == CalculatorView.DISTRIBUTION_FORM) {
                val failure = CalculatorDisplayMemory.finish(outcome, entry)
                state.homeError = failure?.let { HomeErrorState(it, CalculatorView.DISTRIBUTION_FORM) }
                if (failure == null) {
                    openGraph()
                    DrawingController.apply(state, outcome)
                }
            }
        }
    }

    fun handle(command: CalculatorCommand, state: CalculatorUiState, openGraph: () -> Unit, paste: (String) -> Unit) {
        val form = state.distributionForm ?: return
        val line = form.selectedLine
        val box = line?.box
        when (command) {
            CalculatorCommand.Up -> form.select(form.selectedRow - 1)
            CalculatorCommand.Down -> form.select(form.selectedRow + 1)
            CalculatorCommand.Enter -> when {
                line != null -> form.select(form.selectedRow + 1)
                form.draws -> draw(state, form, openGraph)
                else -> finish(state, form, paste)
            }
            CalculatorCommand.Clear -> if (box == null || box.text.isEmpty()) leave(state) else form.edit { it.clearBox() }
            CalculatorCommand.Left -> if (box != null) form.edit { it.moveLeft() } else if (line != null) form.choose(-1)
            CalculatorCommand.Right -> if (box != null) form.edit { it.moveRight() } else if (line != null) form.choose(1)
            CalculatorCommand.Delete -> form.edit { it.delete() }
            CalculatorCommand.Backspace -> form.backspace()
            CalculatorCommand.Negative -> form.edit(typing = true) { it.appendSign(state.insertMode) }
            is CalculatorCommand.Digit -> form.edit(typing = true) { it.appendDigit(command.value, state.insertMode) }
            else -> SolverController.entryText(command)?.let { append(state, it, state.insertMode) }
        }
    }

    /** Types [text] in the selected box, also from a menu, CATALOG or RCL. */
    fun append(state: CalculatorUiState, text: String, insertMode: Boolean) {
        state.distributionForm?.edit(typing = true) { it.append(text, insertMode) }
    }

    /** Text and cursor of the selected box; the other rows have none. */
    fun entryLine(form: DistributionFormState): CatalogController.EntryLine? =
        form.selectedLine?.box?.let { CatalogController.EntryLine(it.text, it.cursor) }

    private const val TOO_LONG = "Too long to paste."
    private const val TOO_LONG_TO_DRAW = "Too long for Home."
}
