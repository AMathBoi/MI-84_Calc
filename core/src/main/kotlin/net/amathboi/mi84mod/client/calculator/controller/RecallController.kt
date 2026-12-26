package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.RecallSource
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyBindings
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuDefinitions
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuId
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuTab
import net.amathboi.mi84mod.client.calculator.ui.RecallState

/** The RCL prompt, its name keys and its menus. [CalculatorController] owns the copy itself. */
internal object RecallController {
    fun open(state: CalculatorUiState) {
        CatalogController.returnToEditor(state)
        state.recall = RecallState(CatalogController.origin(state))
    }

    /** Leaves the prompt and any menu opened from it, back on the untouched editor. */
    fun close(state: CalculatorUiState) {
        closeMenus(state)
        state.recall = null
    }

    /** Clear and Escape remove the chosen name first, then leave the prompt. */
    fun stepBack(state: CalculatorUiState, recall: RecallState) {
        if (!recall.clear()) close(state)
    }

    /** With A-LOCK on, keys without an Alpha meaning still work, so Enter can finish the copy. */
    fun command(key: CalculatorKey, state: CalculatorUiState): CalculatorCommand {
        if (state.modifier != ModifierLayer.NORMAL) return CalculatorKeyBindings.resolve(key, state.modifier)
        return CalculatorKeyBindings.resolve(key, ModifierLayer.ALPHA)
            .takeIf { state.alphaLocked && it !is CalculatorCommand.Placeholder }
            ?: CalculatorKeyBindings.resolve(key, ModifierLayer.NORMAL)
    }

    /** The variable a key names directly, or null for every other command. */
    fun namedBy(command: CalculatorCommand): RecallSource? = when (command) {
        is CalculatorCommand.InsertVariable -> RecallSource.of(command.variable)
        is CalculatorCommand.InsertListName -> RecallSource.of(command.name)
        CalculatorCommand.Variable -> RecallSource.of(CalculatorVariable.X)
        else -> null
    }

    /** VARS, LIST and MATRIX are the menus that hold variable names; others are ignored in the prompt. */
    fun openMenu(state: CalculatorUiState, id: CompactMenuId) {
        if (id != CompactMenuId.VARS && id != CompactMenuId.LIST && id != CompactMenuId.MATRIX) return
        closeMenus(state)
        state.compactMenu = CompactMenuState(
            CompactMenuDefinitions.get(id), CatalogController.origin(state), state.view, state.fractionTemplate
        )
        state.view = CalculatorView.COMPACT_MENU
    }

    fun openFunctionMenu(state: CalculatorUiState, tab: FunctionMenuTab) {
        if (tab != FunctionMenuTab.YVAR) return
        closeMenus(state)
        state.functionMenu = FunctionMenuState(tab, CatalogController.origin(state), matrixRefusal = "RCL copies a stored variable.")
    }

    private fun closeMenus(state: CalculatorUiState) {
        CatalogController.leaveCompactMenu(state)
        state.functionMenu = null
    }
}
