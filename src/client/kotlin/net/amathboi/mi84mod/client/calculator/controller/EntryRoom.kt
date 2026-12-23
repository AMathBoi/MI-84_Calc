package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.EntryCapacity
import net.amathboi.mi84mod.client.calculator.WindowSettingsMemory
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.FractionTemplateState

/** Whether the line under an open box takes what the box will leave there, so that nothing finished is lost. */
internal object EntryRoom {
    private fun maximum(view: CalculatorView): Int = when (view) {
        CalculatorView.HOME, CalculatorView.Y_EQUALS -> EntryCapacity.EXPRESSION
        CalculatorView.WINDOW -> WindowSettingsMemory.MAX_VALUE_LENGTH
        else -> EntryCapacity.LINE
    }

    /** With [text] in place of the [replaced] characters at [start], in the box of the open template or the line of [view]. */
    fun takes(state: CalculatorUiState, view: CalculatorView, text: String, start: Int, replaced: Int): Boolean {
        val line = CatalogController.lineUnderFraction(state, view)?.text ?: return false
        val changed = line.replaceRange(start, start + replaced, text)
        return state.template?.holds(changed) ?: EntryCapacity.fits(changed, maximum(view))
    }

    /** A finished [fraction] enters at the cursor or replaces the one it was opened from. */
    fun takes(state: CalculatorUiState, fraction: FractionTemplateState, text: String): Boolean {
        val view = fraction.targetView
        val original = fraction.originalToken
        val start = fraction.replacementStart
        if (original != null && start != null) return takes(state, view, text, start, original.length)
        // Typing in this row replaces the value that it shows.
        if (state.template == null && view == CalculatorView.WINDOW && WindowSettingsMemory.untouched) {
            return EntryCapacity.fits(text, WindowSettingsMemory.MAX_VALUE_LENGTH)
        }
        val cursor = CatalogController.lineUnderFraction(state, view)?.cursor ?: return false
        return takes(state, view, text, cursor, 0)
    }
}
