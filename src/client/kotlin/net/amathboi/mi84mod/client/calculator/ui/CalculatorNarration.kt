package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorTokens
import net.amathboi.mi84mod.client.calculator.CalculusBox
import net.amathboi.mi84mod.client.calculator.CalculusKind
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.SolverMemory
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer

/**
 * Pure narration text for the calculator widget, badge, and toolbar controls. Kept free of
 * time-varying values (like cursor blink phase) so screen readers do not receive incessant repeats.
 */
data class CalculatorNarrationSnapshot(
    val title: String,
    val usage: String,
    val hint: String? = null
)

object CalculatorNarration {
    private const val LONGEST_RECALL_TEXT = 80

    fun describeWidget(
        focusTarget: CalculatorFocusTarget?,
        view: CalculatorView,
        activeLayer: ModifierLayer,
        alphaLocked: Boolean,
        frame: CalculatorFrame?,
        bindings: CalculatorBindingLabels,
        homeError: HomeErrorState? = null,
        catalog: CatalogState? = null,
        recall: RecallState? = null,
        calculating: Boolean = false,
        solver: SolverState? = null,
        pieceCount: PieceCountState? = null,
        template: BoxTemplateState? = null,
        matrixEditor: MatrixEditorState? = null,
        statisticsForm: StatisticsFormState? = null,
        statisticsResults: StatisticsResultsState? = null,
        distributionForm: DistributionFormState? = null,
        yEquals: YEqualsViewState? = null,
        /** The question or result of the CALC menu on the graph. */
        graphCalc: CalculatorNarrationSnapshot? = null,
        notice: EntryNotice? = null,
        functionMenu: FunctionMenuState? = null
    ): CalculatorNarrationSnapshot {
        if (notice != null) {
            val rest = describeWidget(
                focusTarget, view, activeLayer, alphaLocked, frame, bindings, homeError, catalog, recall, calculating, solver, pieceCount,
                template, matrixEditor, statisticsForm, statisticsResults, distributionForm, yEquals, graphCalc, functionMenu = functionMenu
            )
            return rest.copy(title = "${notice.spoken} ${rest.title}")
        }
        val viewLabel = if (calculating) "calculating" else homeError?.let(::describeError) ?: catalog?.let(::describeCatalog)
            ?: recall?.takeIf { view != CalculatorView.COMPACT_MENU }?.let(::describeRecall)
            ?: pieceCount?.let(::describePieceCount)
            ?: functionMenu?.takeIf { it.selectedTab == FunctionMenuTab.MTRX }?.let(::describeMatrixSize)
            ?: yEquals?.dialog?.let(::describeLook)
            ?: yEquals?.takeIf { view == CalculatorView.Y_EQUALS && it.column != YEqualsColumn.EXPRESSION }?.let(::describeColumn)
            ?: template?.takeIf { view != CalculatorView.COMPACT_MENU }?.let(::describeTemplate)
            ?: solver?.takeIf { view == CalculatorView.SOLVER }?.let(::describeSolver)
            ?: matrixEditor?.takeIf { view == CalculatorView.MATRIX_EDITOR }?.let(::describeMatrixEditor)
            ?: statisticsForm?.takeIf { view == CalculatorView.STATISTICS_FORM }?.let { describeForm(it, it.command.display) }
            ?: distributionForm?.takeIf { view == CalculatorView.DISTRIBUTION_FORM }?.let { describeForm(it, it.title) }
            ?: statisticsResults?.takeIf { view == CalculatorView.STATISTICS_RESULTS }?.let(::describeStatisticsResults)
            ?: ((graphCalc?.title ?: viewName(view)) + ScreenSettingsMemory.mode.placeOf(view))
        val modifierSuffix = modifierLabel(activeLayer, alphaLocked)?.let { ", $it" }.orEmpty()
        return when (focusTarget) {
            CalculatorFocusTarget.Entry -> CalculatorNarrationSnapshot(
                title = "MI-84 Calculator, $viewLabel$modifierSuffix",
                usage = when {
                    calculating -> "On or Clear stops the calculation, Escape returns to the entry."
                    homeError != null ->
                        "Press 1 to quit or 2 to go to the error; Up or Down and Enter also choose."
                    catalog?.helpOpen == true && catalog.refusal != null -> "Clear returns to the list."
                    catalog?.helpOpen == true -> "Enter pastes, Clear returns to the list."
                    catalog != null ->
                        "Up and Down choose, a letter jumps, Enter pastes, Plus opens help, Clear cancels."
                    recall != null && view == CalculatorView.COMPACT_MENU ->
                        "Choose the variable to copy, Clear goes back."
                    recall?.source == null && recall != null ->
                        "Press Alpha and a letter, or open List, Vars or F4 to choose a variable. Clear cancels."
                    recall?.refusal != null -> "Clear removes the name."
                    recall != null -> "Enter copies the contents, Clear removes the name."
                    functionMenu?.selectedTab == FunctionMenuTab.MTRX && functionMenu.matrixRefusal == null ->
                        "Arrows go to the numbers of rows and columns, Enter chooses one, and on OK it puts the grid in. Clear cancels."
                    pieceCount != null -> "Choose 1 to 5 pieces, then OK. Clear cancels."
                    yEquals?.dialog != null -> "Left and Right change the choice, Up and Down change rows, Enter goes on, Clear cancels."
                    view == CalculatorView.Y_EQUALS && yEquals?.column == YEqualsColumn.EQUALS ->
                        "Enter switches the curve on or off, Left goes to its color and line, Right to the equation."
                    view == CalculatorView.Y_EQUALS && yEquals?.column == YEqualsColumn.LOOK ->
                        "Enter chooses the color and line, Right goes to the equals sign."
                    template is PiecewiseTemplateState && view != CalculatorView.COMPACT_MENU ->
                        "Left and Right go through the boxes, Up and Down change pieces, Enter finishes."
                    template != null && view != CalculatorView.COMPACT_MENU ->
                        "Left, Right, Up and Down go through the boxes, Enter finishes."
                    view == CalculatorView.SOLVER && solver?.screen == SolverScreen.EQUATION ->
                        "Type both sides of the equation; Enter goes on, Up and Down change sides."
                    view == CalculatorView.SOLVER && solver?.selectedVariable != null ->
                        "Type a guess, then press Alpha and Enter to solve. Up and Down change rows."
                    view == CalculatorView.SOLVER -> "Type both bounds in braces. Up returns to the variables."
                    view == CalculatorView.MATRIX_EDITOR && matrixEditor?.part == MatrixEditorPart.CELL ->
                        "Type a value and press Enter to store it; arrows change cells, Clear cancels typing."
                    view == CalculatorView.MATRIX_EDITOR -> "Type the number of rows or columns, Enter goes on."
                    view == CalculatorView.STATISTICS_FORM && statisticsForm?.selectedField == null ->
                        "Enter calculates. Up returns to the boxes, Clear leaves the form."
                    view == CalculatorView.STATISTICS_FORM ->
                        "Choose a name from its key or menu, Enter goes on, Clear empties the box or leaves the form."
                    view == CalculatorView.DISTRIBUTION_FORM && distributionForm?.selectedLine == null ->
                        "Enter ${if (distributionForm?.draws == true) "draws the graph" else "pastes the call"}. " +
                            "Up returns to the boxes, Clear leaves the form."
                    view == CalculatorView.DISTRIBUTION_FORM && distributionForm?.selectedLine?.box == null ->
                        "Left and Right choose ${if (distributionForm?.draws == true) "the color" else "where the area lies"}, Enter goes on."
                    view == CalculatorView.DISTRIBUTION_FORM ->
                        "Type a value, Enter goes on, Clear empties the box or leaves the form."
                    graphCalc != null -> graphCalc.usage
                    view == CalculatorView.STATISTICS_RESULTS -> "Up and Down scroll, Enter returns to Home."
                    else -> "Type numbers and operators, arrows navigate, Tab switches to keypad and toolbar."
                }
            )
            is CalculatorFocusTarget.KeypadKey -> {
                val hint = CalculatorKeyHints.buildHint(
                    key = focusTarget.key,
                    activeLayer = activeLayer,
                    alphaLocked = alphaLocked,
                    bindings = bindings
                )
                CalculatorNarrationSnapshot(
                    title = "Keypad ${focusTarget.key.primaryLegend}: ${hint.activeActionSummary}$modifierSuffix",
                    usage = "Arrow keys move across keypad, Enter or Space presses key, Tab moves to toolbar, Escape returns to typing.",
                    hint = hint.lines.drop(1).firstOrNull()
                )
            }
            is CalculatorFocusTarget.Toolbar -> {
                val control = focusTarget.control
                val available = frame?.isControlAvailable(control) ?: true
                val label = describeControl(control, frame, bindings)
                CalculatorNarrationSnapshot(
                    title = "Calculator toolbar: $label",
                    usage = if (available) {
                        "Enter or Space activates control, Up or Down moves toolbar, Tab continues, Escape returns to typing."
                    } else {
                        "Control unavailable here. Tab moves to next control, Escape returns to typing."
                    }
                )
            }
            null -> CalculatorNarrationSnapshot(
                title = "MI-84 Calculator, $viewLabel$modifierSuffix",
                usage = "Click or press Tab to focus calculator."
            )
        }
    }

    private fun describeError(error: HomeErrorState): String {
        val options = HomeErrorOption.entries.joinToString(", ") { option ->
            "${option.hotkey} ${error.label(option)}" + if (option == error.selected) " selected" else ""
        }
        return "${error.title}. ${error.explanation.joinToString(" ")} $options"
    }

    private fun describeCatalog(catalog: CatalogState): String {
        val entry = catalog.selected
        if (!catalog.helpOpen) {
            return "CATALOG, ${entry.name}, ${catalog.selectedIndex + 1} of ${catalog.entries.size}"
        }
        val text = entry.syntax + listOfNotNull(catalog.refusal, entry.note, entry.accepts)
        return "CATALOG help, ${text.joinToString(" ")}"
    }

    private fun describeRecall(recall: RecallState): String =
        listOfNotNull("RCL", recall.source?.label, recall.message?.take(LONGEST_RECALL_TEXT))
            .joinToString(", ").let(CalculatorTokens::readable)

    private fun describeMatrixSize(menu: FunctionMenuState): String {
        val size = menu.matrixSize
        val cursor = if (size.onOk) "OK" else "${size.number} ${if (size.inColumns) "columns" else "rows"}"
        return "Matrix, " + (menu.matrixRefusal?.let { "no grid here. $it" } ?: "${size.rows} rows by ${size.columns} columns, at $cursor")
    }

    private fun describePieceCount(question: PieceCountState): String =
        "Piecewise, ${question.count} pieces" + when (question.choice) {
            PieceCountState.Choice.COUNT -> ""
            PieceCountState.Choice.OK -> ", OK selected"
            PieceCountState.Choice.CLEAR -> ", CLEAR selected"
        }

    private fun describeLook(dialog: FunctionLookState): String = "${CalculatorTokens.readable(dialog.title)}, " + when (dialog.row) {
        FunctionLookState.Row.COLOR -> "color ${dialog.chosen.colorName}"
        FunctionLookState.Row.LINE -> "line ${dialog.chosen.style.label}" + if (dialog.chosen.style.available) "" else ", not available yet"
        FunctionLookState.Row.BUTTONS -> if (dialog.okSelected) "OK selected" else "CLEAR selected"
    }

    private fun describeColumn(view: YEqualsViewState): String {
        val index = YEqualsMemory.selectedIndex
        val settings = YEqualsMemory.settings(index)
        return "Y= Equations, ${CalculatorTokens.readable(YEqualsMemory.name(index))} " +
            if (view.column == YEqualsColumn.LOOK) "color ${settings.colorName}, line ${settings.style.label}"
            else if (YEqualsMemory.equation(index).isEmpty()) "empty" else if (settings.on) "on" else "off"
    }

    private fun describeTemplate(template: BoxTemplateState): String = when (template) {
        is PiecewiseTemplateState ->
            "Piecewise, piece ${template.selectedPiece + 1} of ${template.pieces}, " +
                if (template.conditionSelected) "condition " else "value "
        is CalculusTemplateState -> "${template.kind.title.lowercase().replaceFirstChar(Char::uppercase)}, " + when (template.selectedBox) {
            CalculusBox.EXPRESSION -> "expression "
            CalculusBox.VARIABLE -> "variable "
            CalculusBox.VALUE -> "at ${template.text(CalculusBox.VARIABLE).ifEmpty { "variable" }}="
            CalculusBox.LOWER -> "from "
            CalculusBox.UPPER -> "to "
            CalculusBox.PRECISION -> if (template.kind == CalculusKind.DERIVATIVE) "step " else "tolerance "
        }
    } + CalculatorTokens.readable(template.active.text).ifEmpty { "empty" }

    private fun describeSolver(solver: SolverState): String {
        if (solver.screen == SolverScreen.EQUATION) {
            return "Numeric Solver, E${solver.side + 1} ${CalculatorTokens.readable(SolverMemory.sides[solver.side].text).ifEmpty { "empty" }}"
        }
        val variable = solver.selectedVariable
        return listOfNotNull(
            "Numeric Solver", "${variable?.symbol ?: "bound"}=${CalculatorTokens.readable(solver.entry.text)}",
            "solution".takeIf { variable != null && variable == solver.solved },
            solver.difference?.let { "E1-E2=$it" }
        ).joinToString(", ")
    }

    private fun describeMatrixEditor(editor: MatrixEditorState): String {
        val matrix = editor.matrix
        val place = when (editor.part) {
            MatrixEditorPart.ROWS -> "rows "
            MatrixEditorPart.COLUMNS -> "columns "
            MatrixEditorPart.CELL -> "row ${editor.row}, column ${editor.column}, "
        }
        return "Matrix ${editor.name.name}, ${matrix.rows} by ${matrix.columns}, $place" +
            CalculatorTokens.readable(editor.entry.text).ifEmpty { "empty" }
    }

    private fun describeForm(form: WizardForm, name: String): String {
        val line = form.selectedLine ?: return "$name, ${form.action}" + form.message?.let { ". $it" }.orEmpty()
        return "$name, ${line.label} ${CalculatorTokens.readable(line.text).ifEmpty { "empty" }}"
    }

    private fun describeStatisticsResults(results: StatisticsResultsState): String =
        "${results.title}, " + results.rows.drop(results.firstRow).take(StatisticsResultsState.VISIBLE_ROWS)
            .joinToString(", ") { if (it.endsWith("=")) "$it undefined" else it }

    fun describeBadge(bindings: CalculatorBindingLabels): CalculatorNarrationSnapshot =
        CalculatorNarrationSnapshot(
            title = "MI-84 Calculator (${bindings.displayOrUnbound(bindings.toggleCalculator)})",
            usage = "Press Enter or Space to open or close the calculator."
        )

    /** Honest, concise label/tooltip for a toolbar control, including availability and dock fallback. */
    fun describeControl(
        control: CalculatorPresentationControl,
        frame: CalculatorFrame?,
        bindings: CalculatorBindingLabels
    ): String = when (control) {
        CalculatorPresentationControl.TOGGLE_TOOLBAR ->
            if (frame?.toolbarCollapsed == true) "Show toolbar" else "Hide toolbar"
        CalculatorPresentationControl.CLOSE ->
            "Close (${bindings.displayOrUnbound(bindings.toggleCalculator)})"
        CalculatorPresentationControl.HELP -> "Help"
        CalculatorPresentationControl.SETTINGS ->
            "Settings"
        CalculatorPresentationControl.SWAP_SIDE -> when {
            frame == null -> "Dock on other side"
            frame.dockFallbackActive && !frame.canSwapSide -> {
                val req = frame.requestedDock.name.lowercase()
                val actual = frame.side?.name?.lowercase() ?: "other side"
                "Requested $req dock cannot fit; docked $actual (unavailable)"
            }
            frame.dockFallbackActive -> {
                val req = frame.requestedDock.name.lowercase()
                val actual = frame.side?.name?.lowercase() ?: "other side"
                "Requested $req dock cannot fit; docked $actual"
            }
            !frame.canSwapSide -> "Dock on other side (unavailable: not enough space)"
            frame.side == CalculatorDock.LEFT -> "Dock on right side"
            else -> "Dock on left side"
        }
        CalculatorPresentationControl.SMALLER ->
            if (frame?.canShrink == false) "Smaller (at minimum size)" else "Smaller"
        CalculatorPresentationControl.LARGER ->
            if (frame?.canGrow == false) "Larger (at maximum fit)" else "Larger"
        CalculatorPresentationControl.RESET ->
            "Reset layout (${bindings.displayOrUnbound(bindings.resetLayout)})"
    }

    fun viewName(view: CalculatorView): String = when (view) {
        CalculatorView.HOME -> "Home"
        CalculatorView.Y_EQUALS -> "Y= Equations"
        CalculatorView.WINDOW -> "Window"
        CalculatorView.TABLE_SETUP -> "Table Setup"
        CalculatorView.STAT_PLOT -> "Stat Plot"
        CalculatorView.FORMAT -> "Graph Format"
        CalculatorView.MODE -> "Mode"
        CalculatorView.ZOOM -> "Zoom"
        CalculatorView.ZOOM_FACTORS -> "Zoom Factors"
        CalculatorView.COMPACT_MENU -> "Menu"
        CalculatorView.LIST_EDITOR -> "Stat List Editor"
        CalculatorView.TABLE -> "Table"
        CalculatorView.GRAPH -> "Graph"
        CalculatorView.SOLVER -> "Numeric Solver"
        CalculatorView.MATRIX_EDITOR -> "Matrix Editor"
        CalculatorView.STATISTICS_FORM -> "Statistics Form"
        CalculatorView.STATISTICS_RESULTS -> "Statistics Results"
        CalculatorView.DISTRIBUTION_FORM -> "Distribution Form"
    }

    fun modifierLabel(activeLayer: ModifierLayer, alphaLocked: Boolean): String? = when {
        activeLayer == ModifierLayer.SECOND -> "2nd active"
        activeLayer == ModifierLayer.ALPHA && alphaLocked -> "A-LOCK active"
        activeLayer == ModifierLayer.ALPHA -> "Alpha active"
        else -> null
    }
}
