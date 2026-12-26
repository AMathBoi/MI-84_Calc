package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.TableSettingsMemory
import net.amathboi.mi84mod.client.calculator.WindowSettingsMemory
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyBindings
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.CalculusTemplateState
import net.amathboi.mi84mod.client.calculator.ui.CatalogOrigin
import net.amathboi.mi84mod.client.calculator.ui.CatalogState
import net.amathboi.mi84mod.client.calculator.ui.MatrixEditorPart
import net.amathboi.mi84mod.client.calculator.ui.StatisticsFormField

/** Opening, closing and key meaning of CATALOG. [CalculatorController] owns pasting and view changes. */
internal object CatalogController {
    /** Keys that keep their unshifted meaning although CATALOG turns A-LOCK on. */
    private val navigationKeys = setOf(
        CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.LEFT, CalculatorKey.RIGHT,
        CalculatorKey.ENTER, CalculatorKey.CLEAR, CalculatorKey.ADD, CalculatorKey.MODE,
        CalculatorKey.Y_EQUALS, CalculatorKey.WINDOW, CalculatorKey.ZOOM, CalculatorKey.TRACE,
        CalculatorKey.GRAPH
    )

    /** Letters jump right away, so A-LOCK is on until CATALOG closes and then returns as it was. */
    fun open(state: CalculatorUiState) {
        returnToEditor(state)
        state.catalog = CatalogState(origin(state), previousAlphaLock = state.alphaLocked)
        state.alphaLocked = true
    }

    /** Leaves menus and history browsing, so the editor under them is the place to paste into. */
    fun returnToEditor(state: CalculatorUiState) {
        leaveCompactMenu(state)
        state.functionMenu = null
        state.historyNavigationPosition = 0
        state.entryRecallPosition = 0
        state.modifier = ModifierLayer.NORMAL
    }

    /** Closes a compact menu, back on the screen and open fraction it came from. */
    fun leaveCompactMenu(state: CalculatorUiState) {
        val menu = state.compactMenu ?: return
        state.view = menu.originView
        state.fractionTemplate = menu.originFraction
        state.compactMenu = null
        state.modifier = ModifierLayer.NORMAL
    }

    fun close(state: CalculatorUiState) {
        val catalog = state.catalog ?: return
        state.catalog = null
        state.alphaLocked = catalog.previousAlphaLock
        state.modifier = ModifierLayer.NORMAL
    }

    /** Help has no letters to jump to, so it shows no A-LOCK. */
    fun openHelp(state: CalculatorUiState, catalog: CatalogState, pasteRejected: Boolean = false) {
        state.catalog = catalog
        state.alphaLocked = false
        catalog.openHelp(pasteRejected)
    }

    fun closeHelp(state: CalculatorUiState, catalog: CatalogState) {
        state.alphaLocked = true
        catalog.closeHelp()
    }

    /** Escape steps back from help to the list, then from the list to the editor. */
    fun stepBack(state: CalculatorUiState, catalog: CatalogState) {
        if (catalog.helpOpen) closeHelp(state, catalog) else close(state)
    }

    fun command(key: CalculatorKey, layer: ModifierLayer): CalculatorCommand =
        CalculatorKeyBindings.resolve(
            key,
            if (layer == ModifierLayer.ALPHA && key in navigationKeys) ModifierLayer.NORMAL else layer
        )

    /** The text a paste goes into; [template] tells the box of an open template from the line around it. */
    data class EntryLine(val text: String, val cursor: Int, val template: Any? = null)

    /** Active entry line, compared around a paste to notice that the editor refused it. */
    fun entryLine(state: CalculatorUiState): EntryLine? {
        state.fractionTemplate?.let {
            return EntryLine(it.field(it.selectedFieldIndex), it.cursor(it.selectedFieldIndex), it)
        }
        return lineUnderFraction(state, state.view)
    }

    /** The line of [view], or the box over it, that gets an open fraction. */
    fun lineUnderFraction(state: CalculatorUiState, view: CalculatorView): EntryLine? {
        state.template?.let { return EntryLine(it.active.text, it.active.cursor, it) }
        return when (view) {
            CalculatorView.HOME ->
                EntryLine(CalculatorDisplayMemory.current(), CalculatorDisplayMemory.cursorPosition())
            CalculatorView.Y_EQUALS -> YEqualsMemory.selectedIndex.let {
                EntryLine(YEqualsMemory.equation(it), YEqualsMemory.cursor(it))
            }
            CalculatorView.WINDOW -> WindowSettingsMemory.selectedIndex.let {
                EntryLine(WindowSettingsMemory.value(it), WindowSettingsMemory.cursor(it))
            }
            CalculatorView.TABLE_SETUP -> TableSettingsMemory.selectedIndex.takeIf { TableSettingsMemory.isValueSelected() }?.let {
                EntryLine(TableSettingsMemory.value(it), TableSettingsMemory.cursor(it))
            }
            // List and Ask X cells always add at the end of their entry.
            CalculatorView.LIST_EDITOR -> state.listEditor?.entry?.let { EntryLine(it, it.length) }
            CalculatorView.TABLE -> state.table?.entry?.let { EntryLine(it, it.length) }
            // What is entered replaces a stored value, so that row counts as empty.
            CalculatorView.SOLVER ->
                state.solver?.activeField?.let { EntryLine(it.text, it.cursor) } ?: EntryLine("", 0)
            CalculatorView.MATRIX_EDITOR ->
                state.matrixEditor?.activeField?.let { EntryLine(it.text, it.cursor) } ?: EntryLine("", 0)
            CalculatorView.STATISTICS_FORM -> state.statisticsForm?.let(StatisticsController::entryLine)
            CalculatorView.DISTRIBUTION_FORM -> state.distributionForm?.let(DistributionController::entryLine)
            else -> null
        }
    }

    fun origin(state: CalculatorUiState): CatalogOrigin = when {
        state.fractionTemplate != null -> CatalogOrigin.FRACTION_FIELD
        (state.template as? CalculusTemplateState)?.variableSelected == true -> CatalogOrigin.VARIABLE_FIELD
        state.template?.insidePiecewise == true -> CatalogOrigin.PIECEWISE_FIELD
        state.template != null -> CatalogOrigin.CALCULUS_FIELD
        else -> when (state.view) {
            CalculatorView.HOME -> CatalogOrigin.HOME
            CalculatorView.Y_EQUALS, CalculatorView.WINDOW -> CatalogOrigin.GRAPH_EXPRESSION
            CalculatorView.SOLVER -> CatalogOrigin.SOLVER
            CalculatorView.MATRIX_EDITOR ->
                if (state.matrixEditor?.part == MatrixEditorPart.CELL) CatalogOrigin.MATRIX_CELL
                else CatalogOrigin.MATRIX_DIMENSION
            CalculatorView.STATISTICS_FORM -> when (state.statisticsForm?.selectedField) {
                null -> CatalogOrigin.STATISTICS_CALCULATE
                StatisticsFormField.EQUATION -> CatalogOrigin.STATISTICS_EQUATION
                StatisticsFormField.ITERATIONS -> CatalogOrigin.STATISTICS_ITERATIONS
                StatisticsFormField.PERIOD -> CatalogOrigin.STATISTICS_PERIOD
                else -> CatalogOrigin.STATISTICS_LIST
            }
            CalculatorView.DISTRIBUTION_FORM ->
                if (state.distributionForm?.selectedLine?.box != null) CatalogOrigin.DISTRIBUTION_FIELD
                else CatalogOrigin.STATISTICS_CALCULATE
            CalculatorView.TABLE_SETUP ->
                if (TableSettingsMemory.isValueSelected()) CatalogOrigin.REAL_FIELD
                else CatalogOrigin.TABLE_SETUP_CHOICE
            CalculatorView.LIST_EDITOR -> {
                val editor = state.listEditor
                if (editor == null || editor.creatingNamedList || ListEditorController.editingHeader(editor)) {
                    CatalogOrigin.LIST_HEADER
                } else {
                    CatalogOrigin.LIST_CELL
                }
            }
            CalculatorView.TABLE ->
                if (state.table?.let(TableViewController::editingAskedX) == true) CatalogOrigin.REAL_FIELD
                else CatalogOrigin.TABLE_VALUE
            else -> CatalogOrigin.NO_ENTRY_LINE
        }
    }
}
