package net.amathboi.mi84mod.client.calculator.controller

import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorErrorLocation
import net.amathboi.mi84mod.client.calculator.CalculatorEvaluation
import net.amathboi.mi84mod.client.calculator.CalculatorFunction
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.CalculusKind
import net.amathboi.mi84mod.client.calculator.CalculusNotation
import net.amathboi.mi84mod.client.calculator.EntryCapacity
import net.amathboi.mi84mod.client.calculator.ExpressionEditingTokens
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.GraphCurves
import net.amathboi.mi84mod.client.calculator.GraphNavigationMath
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.MathDisplayToken
import net.amathboi.mi84mod.client.calculator.MathDisplayTokens
import net.amathboi.mi84mod.client.calculator.MatrixNotation
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.PiecewiseNotation
import net.amathboi.mi84mod.client.calculator.PowerNotation
import net.amathboi.mi84mod.client.calculator.RootFieldOrder
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.StatPlotGraphData
import net.amathboi.mi84mod.client.calculator.TableSettingsMemory
import net.amathboi.mi84mod.client.calculator.TemplateNotation
import net.amathboi.mi84mod.client.calculator.WindowSettingsMemory
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.ZoomMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorInputEvent
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyBindings
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.input.entryToken
import net.amathboi.mi84mod.client.calculator.ui.BoxTemplateState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.CalculusTemplateState
import net.amathboi.mi84mod.client.calculator.ui.CatalogAction
import net.amathboi.mi84mod.client.calculator.ui.CatalogNeed
import net.amathboi.mi84mod.client.calculator.ui.CatalogOrigin
import net.amathboi.mi84mod.client.calculator.ui.CatalogState
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuAction
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuDefinitions
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuId
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuState
import net.amathboi.mi84mod.client.calculator.ui.EntryNotice
import net.amathboi.mi84mod.client.calculator.ui.FractionTemplateState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuAction
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuTab
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorOption
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.ListEditorState
import net.amathboi.mi84mod.client.calculator.ui.PieceCountState
import net.amathboi.mi84mod.client.calculator.ui.PiecewiseTemplateState
import net.amathboi.mi84mod.client.calculator.ui.RecallState
import net.amathboi.mi84mod.client.calculator.ui.ScreenMode
import net.amathboi.mi84mod.client.calculator.ui.SolverScreen
import net.amathboi.mi84mod.client.calculator.ui.StatPlotViewState
import net.amathboi.mi84mod.client.calculator.ui.TableViewState
import net.amathboi.mi84mod.client.calculator.ui.TemplatePlace
import net.amathboi.mi84mod.client.calculator.ui.YEqualsColumn
import net.amathboi.mi84mod.client.calculator.ui.ZoomGraphOperation
import net.amathboi.mi84mod.client.calculator.ui.ZoomGraphState
import net.amathboi.mi84mod.client.calculator.ui.ZoomMenuOption
import net.amathboi.mi84mod.client.calculator.ui.ZoomTab

/**
 * Owns calculator input routing and transient UI state without depending on Minecraft classes.
 * Rendering reads [state], while calculator mouse clicks enter through [dispatch].
 */
class CalculatorController(
    val state: CalculatorUiState = CalculatorUiState()
) {
    val zoomOptions = listOf(
        ZoomMenuOption("1", "ZBox"),
        ZoomMenuOption("2", "Zoom In"),
        ZoomMenuOption("3", "Zoom Out"),
        ZoomMenuOption("4", "ZDecimal"),
        ZoomMenuOption("5", "ZSquare"),
        ZoomMenuOption("6", "ZStandard"),
        ZoomMenuOption("7", "ZTrig"),
        ZoomMenuOption("8", "ZInteger"),
        ZoomMenuOption("9", "ZoomStat"),
        ZoomMenuOption("0", "ZoomFit"),
        ZoomMenuOption("A", "ZQuadrant1"),
        ZoomMenuOption("B", "ZFrac1/2"),
        ZoomMenuOption("C", "ZFrac1/3"),
        ZoomMenuOption("D", "ZFrac1/4"),
        ZoomMenuOption("E", "ZFrac1/5"),
        ZoomMenuOption("F", "ZFrac1/8"),
        ZoomMenuOption("G", "ZFrac1/10")
    )
    val memoryOptions = listOf(
        ZoomMenuOption("1", "ZPrevious"),
        ZoomMenuOption("2", "ZoomSto"),
        ZoomMenuOption("3", "ZoomRcl"),
        ZoomMenuOption("4", "SetFactors...")
    )

    /** Presses a key. A key that leaves its line as it was says so in the state's notice. */
    fun dispatch(event: CalculatorInputEvent): DispatchResult = noticing { press(event) }

    private var noticing = false

    /** Runs what one key does, however many commands that takes, and then says whether the line refused it. */
    private fun noticing(action: () -> DispatchResult): DispatchResult {
        if (noticing) return action()
        noticing = true
        state.notice = null
        EntryCapacity.forgetRefusal()
        try {
            return action()
        } finally {
            noticing = false
            if (EntryCapacity.refused) state.notice = EntryNotice.FULL
            // These give a reason of their own.
            if (state.catalog != null || state.recall != null || state.distributionForm?.message != null) state.notice = null
        }
    }

    private fun press(event: CalculatorInputEvent): DispatchResult {
        if (event.key == CalculatorKey.SECOND) {
            toggleSecondModifier()
            return DispatchResult.Handled
        }
        if (event.key == CalculatorKey.ALPHA) {
            handleAlphaModifier()
            return DispatchResult.Handled
        }

        state.zoomFitWaiting = false
        if (state.homeError != null || state.calculation != null) {
            handleHomeOnlyPhysicalKey(event.key)
            return DispatchResult.Handled
        }
        if (state.pieceCount != null || state.yEquals.dialog != null) {
            // Digits and arrows answer the question, whether or not A-LOCK is on.
            val command = CalculatorKeyBindings.resolve(event.key, state.modifier)
            consumeTransientModifier()
            return dispatchCommand(command)
        }
        state.catalog?.let {
            val command = CatalogController.command(event.key, effectiveModifierLayer())
            consumeTransientModifier()
            dispatchCommand(command)
            return DispatchResult.Handled
        }

        if (state.view == CalculatorView.COMPACT_MENU &&
            handleCompactMenuPhysicalKey(event.key)
        ) {
            return DispatchResult.Handled
        }
        if (state.functionMenu != null && handleFunctionMenuPhysicalKey(event.key)) {
            return DispatchResult.Handled
        }

        if (state.recall != null) {
            val command = RecallController.command(event.key, state)
            consumeTransientModifier()
            return dispatchCommand(command)
        }

        val activeLayer = modifierLayer()
        // The label above this key is part of the solver's screen; graph shortcuts still open the graph.
        if (state.view == CalculatorView.SOLVER && event.key == CalculatorKey.GRAPH &&
            activeLayer == ModifierLayer.NORMAL && pressSolverSoftKey()
        ) {
            return DispatchResult.Handled
        }
        if (state.view == CalculatorView.ZOOM && activeLayer == ModifierLayer.ALPHA) {
            val alphaHotkey = alphaHotkeyFor(event.key)
            if (alphaHotkey != null) {
                consumeTransientModifier()
                activateZoomHotkey(alphaHotkey)
                return DispatchResult.Handled
            }
        }

        // The box of a variable takes the letter of a key that has one, without ALPHA.
        val letter = if (activeLayer == ModifierLayer.NORMAL && awaitsLetter()) {
            CalculatorKeyBindings.resolve(event.key, ModifierLayer.ALPHA) as? CalculatorCommand.InsertVariable
        } else {
            null
        }
        val command = letter ?: CalculatorKeyBindings.resolve(event.key, activeLayer)
        if (activeLayer != ModifierLayer.NORMAL) consumeTransientModifier()
        return dispatchCommand(command)
    }

    private fun awaitsLetter(): Boolean =
        state.view != CalculatorView.COMPACT_MENU && state.functionMenu == null && state.recall == null &&
            (state.template as? CalculusTemplateState)?.variableSelected == true

    /**
     * Dispatches a direct typed [CalculatorCommand] (such as computer-keyboard [CalculatorCommand.Backspace]
     * or a direct view/Quit shortcut) through the same routing path without invoking physical-key
     * modifier layers or duplicating view logic.
     */
    fun dispatchCommand(command: CalculatorCommand): DispatchResult = noticing { run(command) }

    private fun run(command: CalculatorCommand): DispatchResult {
        state.zoomFitWaiting = false
        state.calculation?.let {
            CalculationController.handle(command, state)
            // On the graph there is no entry to return to.
            if (command == CalculatorCommand.QuitToHome && state.graphCalc != null) switchView(CalculatorView.HOME)
            return DispatchResult.Handled
        }
        state.homeError?.let {
            handleHomeError(command, it)
            return DispatchResult.Handled
        }
        state.catalog?.let {
            if (handleCatalog(command, it)) return DispatchResult.Handled
        }
        state.recall?.let {
            if (handleRecall(ofGraphType(command), it)) return DispatchResult.Handled
        }
        state.pieceCount?.let {
            if (handlePieceCount(command, it)) return DispatchResult.Handled
        }
        state.yEquals.dialog?.let {
            if (YEqualsViewController.handleDialog(command, state.yEquals, it)) return DispatchResult.Handled
        }
        when (command) {
            is CalculatorCommand.Placeholder ->
                return DispatchResult.Placeholder(command.key, command.layer)
            is CalculatorCommand.Unsupported -> return DispatchResult.Unsupported(command.key)
            CalculatorCommand.Solve -> if (state.view != CalculatorView.SOLVER) {
                return DispatchResult.Placeholder(CalculatorKey.ENTER, ModifierLayer.ALPHA)
            }
            else -> Unit
        }
        if (state.view == CalculatorView.Y_EQUALS && state.functionMenu == null && state.fractionTemplate == null &&
            state.template == null && YEqualsViewController.handleColumn(command, state.yEquals)
        ) {
            return DispatchResult.Handled
        }

        when (command) {
            is CalculatorCommand.OpenView -> {
                switchView(command.view)
                return DispatchResult.Handled
            }
            is CalculatorCommand.OpenCompactMenu -> {
                openCompactMenu(command.menu)
                return DispatchResult.Handled
            }
            CalculatorCommand.OpenCatalog -> {
                CatalogController.open(state)
                return DispatchResult.Handled
            }
            CalculatorCommand.OpenRecall -> {
                RecallController.open(state)
                return DispatchResult.Handled
            }
            is CalculatorCommand.OpenFunctionMenu -> {
                openFunctionMenu(command.tab)
                return DispatchResult.Handled
            }
            CalculatorCommand.BeginFractionTemplate -> {
                openDirectFractionTemplate()
                return DispatchResult.Handled
            }
            CalculatorCommand.QuitToHome -> {
                if (state.functionMenu != null) {
                    closeFunctionMenu()
                } else {
                    switchView(CalculatorView.HOME)
                }
                return DispatchResult.Handled
            }
            CalculatorCommand.BeginTrace -> {
                beginTrace()
                return DispatchResult.Handled
            }
            CalculatorCommand.ToggleInsertMode -> {
                val editor = state.listEditor
                if (state.view == CalculatorView.LIST_EDITOR &&
                    editor != null &&
                    ListEditorController.editingHeader(editor)
                ) {
                    ListEditorController.beginNamedListCreation(editor)
                } else {
                    state.insertMode = !state.insertMode
                }
                return DispatchResult.Handled
            }
            CalculatorCommand.OpenListLiteral -> {
                if (state.view != CalculatorView.LIST_EDITOR) {
                    pasteAtEntryLine("{")
                    return DispatchResult.Handled
                }
            }
            CalculatorCommand.CloseListLiteral -> {
                if (state.view != CalculatorView.LIST_EDITOR) {
                    pasteAtEntryLine("}")
                    return DispatchResult.Handled
                }
            }
            is CalculatorCommand.InsertListName -> {
                if (state.listEditor?.takeIf { state.view == CalculatorView.LIST_EDITOR }?.let(ListEditorController::editingHeader) != true) {
                    pasteAtEntryLine(command.name.token)
                }
                return DispatchResult.Handled
            }
            else -> Unit
        }

        state.functionMenu?.let {
            handleFunctionMenu(command)
            return DispatchResult.Handled
        }
        // A menu lies over an open template, so its letter hotkeys must not reach the boxes.
        if (state.view == CalculatorView.COMPACT_MENU) {
            handleCompactMenu(command)
            return DispatchResult.Handled
        }
        return ofGraphType(command).let { if (types(it)) noticingUnchanged { dispatchToView(it) } else dispatchToView(it) }
    }

    /** Whether [command] is a key that writes something in an entry line. */
    private fun types(command: CalculatorCommand): Boolean =
        command == CalculatorCommand.Negative || command == CalculatorCommand.Store || fractionTemplateText(command) != null

    /** Everything that text typed on this screen can change, or null where a key may be repeated or there is no line. */
    private fun typedPlace(): List<Any?>? {
        if (state.fractionTemplate == null && state.template == null && state.view == CalculatorView.STATISTICS_FORM) return null
        val line = CatalogController.entryLine(state) ?: return null
        val editor = state.listEditor
        return listOf(line, editor?.entryCursor, editor?.pendingListName, state.table?.entryCursor, (state.template)?.selectedIndex, state.view)
    }

    private fun <T> noticingUnchanged(typing: () -> T): T {
        val before = typedPlace()
        return typing().also { if (before != null && typedPlace() == before) state.notice = EntryNotice.NOT_HERE }
    }

    /** The X,T,θ,n key as the variable of the graph type. FUNCTION keeps the command that has always typed X. */
    private fun ofGraphType(command: CalculatorCommand): CalculatorCommand {
        val variable = GraphTypeMemory.type.variable
        return if (command == CalculatorCommand.Variable && variable != CalculatorVariable.X) CalculatorCommand.InsertVariable(variable) else command
    }

    private fun dispatchToView(command: CalculatorCommand): DispatchResult {
        if (command == CalculatorCommand.LineStart || command == CalculatorCommand.LineEnd) {
            moveToEdge(end = command == CalculatorCommand.LineEnd)
            return DispatchResult.Handled
        }
        state.fractionTemplate?.let {
            handleFractionTemplate(command, it)
            return DispatchResult.Handled
        }
        if (command == CalculatorCommand.Left && reopenTemplateBeforeCursor()) {
            return DispatchResult.Handled
        }
        if (command == CalculatorCommand.Right && reopenTemplateAtCursor()) {
            return DispatchResult.Handled
        }
        if (command == CalculatorCommand.Right && advanceIncompleteMathNotation()) {
            return DispatchResult.Handled
        }
        state.template?.let {
            handleTemplate(command, it)
            return DispatchResult.Handled
        }

        when (state.view) {
            CalculatorView.HOME -> HomeViewController.handle(command, state)
            CalculatorView.Y_EQUALS -> YEqualsViewController.handle(command, state)
            CalculatorView.WINDOW -> WindowViewController.handle(command, state)
            CalculatorView.TABLE_SETUP -> TableSetupViewController.handle(command, state)?.let(::showTableSetupError)
            CalculatorView.STAT_PLOT -> StatPlotViewController.handle(
                command,
                state.statPlot ?: StatPlotViewState().also { state.statPlot = it }
            )
            CalculatorView.FORMAT -> FormatViewController.handle(command)
            CalculatorView.MODE -> ModeViewController.handle(command)
            CalculatorView.ZOOM -> handleZoom(command)
            CalculatorView.ZOOM_FACTORS -> handleZoomFactors(command)
            CalculatorView.COMPACT_MENU -> error("The menu took this key above")
            CalculatorView.LIST_EDITOR -> ListEditorController.handle(
                command,
                state.listEditor ?: ListEditorState().also { state.listEditor = it },
                state.insertMode
            )
            CalculatorView.TABLE -> TableViewController.handle(
                command,
                state.table ?: TableViewState().also { state.table = it },
                state.insertMode
            )
            CalculatorView.GRAPH -> handleGraph(command)
            CalculatorView.SOLVER -> SolverController.handle(command, state)
            CalculatorView.MATRIX_EDITOR -> MatrixEditorController.handle(command, state)
            CalculatorView.STATISTICS_FORM -> StatisticsController.handleForm(command, state)?.let(::switchView)
            CalculatorView.DISTRIBUTION_FORM -> DistributionController.handle(
                command, state, openGraph = { switchView(CalculatorView.GRAPH) }
            ) { pasteAtEntryLine(it, insertMode = true) }
            CalculatorView.STATISTICS_RESULTS -> StatisticsController.handleResults(command, state)?.let(::switchView)
        }
        return DispatchResult.Handled
    }

    /** To the start or end of the open box or the entry line. Where there is neither the key does nothing. */
    private fun moveToEdge(end: Boolean) {
        fun move(field: ExpressionField) = field.moveToEdge(end)
        state.fractionTemplate?.let { return it.moveToEdge(end) }
        state.template?.let { return move(it.active) }
        when (state.view) {
            CalculatorView.HOME -> when {
                state.historyNavigationPosition == 0 -> CalculatorDisplayMemory.run { placeCursor(if (end) current().length else 0) }
                else -> state.historyScroll = if (end) Int.MAX_VALUE else 0
            }
            CalculatorView.Y_EQUALS -> YEqualsMemory.run { placeCursor(selectedIndex, if (end) equation(selectedIndex).length else 0) }
            CalculatorView.WINDOW -> WindowSettingsMemory.moveCursorToEdge(end)
            CalculatorView.TABLE_SETUP -> TableSettingsMemory.moveCursorToEdge(end)
            CalculatorView.SOLVER -> state.solver?.let { SolverController.edit(it, keepsText = true, ::move) }
            CalculatorView.MATRIX_EDITOR -> state.matrixEditor?.takeIf { it.edited }?.let { move(it.entry) }
            CalculatorView.STATISTICS_FORM -> state.statisticsForm?.run { selectedField?.let { move(box(it)) } }
            CalculatorView.DISTRIBUTION_FORM -> state.distributionForm?.edit(change = ::move)
            CalculatorView.GRAPH -> state.graphCalc?.entry?.let(::move)
            CalculatorView.LIST_EDITOR -> state.listEditor?.takeIf { it.headerEntryLocked }?.let { it.entryCursor = if (end) it.entry.length else 0 }
            CalculatorView.TABLE -> state.table?.takeIf { it.headerEntryLocked }?.let { it.entryCursor = if (end) it.entry.length else 0 }
            else -> Unit
        }
    }

    /** Whether the calculator is working on something that a later [tick] will show. */
    val busy: Boolean
        get() = state.calculation?.noticeable == true || state.zoomFitWaiting ||
            (state.view == CalculatorView.GRAPH || state.view == CalculatorView.TABLE) && CalculatorDisplayMemory.samples.busy

    /**
     * Collects finished background work, once per game tick. Nothing is applied to a calculator
     * that is no longer [shown]: closing it gives up the answer and keeps the entry.
     */
    fun tick(shown: Boolean = true) {
        if (shown) {
            CalculationController.poll(state)
            GraphCalcController.leaveWhenStale(state)
        } else {
            stopWaiting()
            if (state.graphCalc != null) GraphCalcController.leave(state)
        }
        if (state.zoomFitWaiting) {
            state.zoomFitWaiting = false
            applyZoomFit()
        }
        CalculatorDisplayMemory.samples.tick()
    }

    private fun stopWaiting() {
        CalculationController.abandon(state)
        state.zoomFitWaiting = false
        consumeTransientModifier()
    }

    fun currentZoomOptions(): List<ZoomMenuOption> =
        if (state.zoomTab == ZoomTab.ZOOM) zoomOptions else memoryOptions

    fun currentZoomSelectedIndex(): Int =
        if (state.zoomTab == ZoomTab.ZOOM) state.zoomSelectedIndex else state.memorySelectedIndex

    fun readGraphWindow(): GraphWindow? = DrawingController.window()

    private fun handleZoom(command: CalculatorCommand) {
        when (command) {
            CalculatorCommand.Left, CalculatorCommand.Right ->
                state.zoomTab = if (state.zoomTab == ZoomTab.ZOOM) ZoomTab.MEMORY else ZoomTab.ZOOM
            CalculatorCommand.Up -> setCurrentZoomSelectedIndex(currentZoomSelectedIndex() - 1)
            CalculatorCommand.Down -> setCurrentZoomSelectedIndex(currentZoomSelectedIndex() + 1)
            CalculatorCommand.Enter -> activateCurrentZoomOption()
            is CalculatorCommand.Digit -> activateZoomHotkey(command.value.toString())
            else -> Unit
        }
    }

    private fun handleZoomFactors(command: CalculatorCommand) {
        when (command) {
            CalculatorCommand.Up ->
                state.factorSelectedIndex = (state.factorSelectedIndex - 1).coerceAtLeast(0)
            CalculatorCommand.Down ->
                state.factorSelectedIndex =
                    (state.factorSelectedIndex + 1).coerceAtMost(ZoomMemory.denominators().lastIndex)
            CalculatorCommand.Enter -> selectCurrentFactor()
            is CalculatorCommand.Digit -> {
                val index = command.value.digitToInt() - 1
                if (index in ZoomMemory.denominators().indices) {
                    state.factorSelectedIndex = index
                    selectCurrentFactor()
                }
            }
            else -> Unit
        }
    }

    private fun handleCompactMenu(command: CalculatorCommand) {
        val menu = state.compactMenu ?: run {
            switchView(CalculatorView.HOME)
            return
        }
        when (command) {
            CalculatorCommand.Left -> menu.selectPreviousTab()
            CalculatorCommand.Right -> menu.selectNextTab()
            CalculatorCommand.Up -> menu.selectPreviousItem()
            CalculatorCommand.Down -> menu.selectNextItem()
            CalculatorCommand.Enter -> activateCompactMenuItem(menu)
            CalculatorCommand.Clear -> {
                if (!menu.navigateBack()) CatalogController.leaveCompactMenu(state)
            }
            is CalculatorCommand.Digit -> {
                if (menu.selectHotkey(command.value.toString())) {
                    activateCompactMenuItem(menu)
                }
            }
            is CalculatorCommand.InsertVariable -> {
                if (menu.selectHotkey(command.variable.symbol.toString())) {
                    activateCompactMenuItem(menu)
                }
            }
            else -> Unit
        }
    }

    /** Returns false after closing CATALOG for a command the calculator underneath should run. */
    private fun handleCatalog(command: CalculatorCommand, catalog: CatalogState): Boolean {
        when (command) {
            CalculatorCommand.Up -> if (!catalog.helpOpen) catalog.move(-1)
            CalculatorCommand.Down -> if (!catalog.helpOpen) catalog.move(1)
            is CalculatorCommand.InsertVariable ->
                if (!catalog.helpOpen) catalog.jumpTo(command.variable.symbol)
            CalculatorCommand.Operator('+') ->
                if (catalog.helpOpen) CatalogController.closeHelp(state, catalog)
                else CatalogController.openHelp(state, catalog)
            CalculatorCommand.Enter -> pasteCatalogEntry(catalog)
            CalculatorCommand.Clear -> CatalogController.stepBack(state, catalog)
            CalculatorCommand.OpenCatalog -> {
                CatalogController.closeHelp(state, catalog)
                catalog.returnToTop()
            }
            CalculatorCommand.BeginTrace,
            CalculatorCommand.QuitToHome,
            is CalculatorCommand.OpenView,
            is CalculatorCommand.OpenCompactMenu -> when {
                // In help, PASTE and ESC sit above the TRACE and GRAPH keys, and Quit shows the list.
                catalog.helpOpen && command == CalculatorCommand.BeginTrace -> pasteCatalogEntry(catalog)
                catalog.helpOpen && (
                    command == CalculatorCommand.QuitToHome ||
                        command == CalculatorCommand.OpenView(CalculatorView.GRAPH)
                    ) -> CatalogController.closeHelp(state, catalog)
                else -> {
                    CatalogController.close(state)
                    return false
                }
            }
            else -> Unit
        }
        return true
    }

    /** Pastes into the editor under CATALOG, or opens help to say why that is not possible. */
    private fun pasteCatalogEntry(catalog: CatalogState) {
        val entry = catalog.selected
        if (catalog.origin.refusal(entry) != null) {
            CatalogController.openHelp(state, catalog)
            return
        }
        val before = CatalogController.entryLine(state)
        CatalogController.close(state)
        when (val action = entry.action) {
            is CatalogAction.Press -> dispatchCommand(action.command)
            is CatalogAction.Paste -> pasteFromMenu(action.text)
            is CatalogAction.BeginFraction -> openFraction(FractionTemplateState(action.mixedNumber, state.view))
            CatalogAction.BeginPiecewise -> askPieceCount()
        }
        if (CatalogController.entryLine(state) == before && state.pieceCount == null) {
            CatalogController.openHelp(state, catalog, pasteRejected = true)
        }
    }

    /** Returns false after closing RCL for a command the calculator underneath should run. */
    private fun handleRecall(command: CalculatorCommand, recall: RecallState): Boolean {
        when (command) {
            CalculatorCommand.BeginTrace,
            CalculatorCommand.QuitToHome,
            is CalculatorCommand.OpenView -> {
                RecallController.close(state)
                return false
            }
            is CalculatorCommand.OpenCompactMenu -> RecallController.openMenu(state, command.menu)
            is CalculatorCommand.OpenFunctionMenu -> RecallController.openFunctionMenu(state, command.tab)
            else -> when {
                state.compactMenu != null -> handleCompactMenu(command)
                state.functionMenu != null -> handleFunctionMenu(command)
                command == CalculatorCommand.Enter -> copyRecalledContents(recall)
                command == CalculatorCommand.Clear -> RecallController.stepBack(state, recall)
                else -> RecallController.namedBy(command)?.let(recall::choose)
            }
        }
        return true
    }

    /** Inserts the whole copy at the origin cursor, or changes nothing and says why. */
    private fun copyRecalledContents(recall: RecallState) {
        recall.refresh()
        if (recall.source != null && recall.refusal != null) {
            // A menu row that has nothing to copy says why, in the prompt that RCL would show.
            state.recall = recall
            return
        }
        RecallController.close(state)
        val text = recall.content?.text.orEmpty()
        val before = CatalogController.entryLine(state)
        if (text.isEmpty() || before == null) return
        val insertion = ExpressionEditingTokens.insertionText(
            text,
            before.text.take(before.cursor),
            before.text.drop(before.cursor)
        )
        pasteAtEntryLine(insertion, insertMode = true)
        if (CatalogController.entryLine(state) == before) {
            recall.reject(insertion.length)
            state.recall = recall
        }
    }

    /** Pastes a menu row or CATALOG entry; nDeriv(, fnInt( and Σ( open as templates where boxes can be drawn. */
    private fun pasteFromMenu(text: String) {
        val kind = CalculusKind.openedBy(text)
        when {
            kind == null || !takesTemplates() -> pasteAtEntryLine(text)
            hasRoomFor(CalculusNotation.text(kind, emptyMap())) -> state.template = CalculusTemplateState(kind, newPlace())
        }
    }

    private fun takesTemplates(): Boolean =
        !ScreenSettingsMemory.classic && state.fractionTemplate == null && structuredEntryLine() != null &&
            (state.template?.level ?: 0) < BoxTemplateState.MAXIMUM_LEVEL

    private fun newPlace() = TemplatePlace(state.view, state.template, state.insertMode)

    private fun pasteAtEntryLine(text: String, insertMode: Boolean = state.insertMode) = noticingUnchanged { paste(text, insertMode) }

    private fun paste(text: String, insertMode: Boolean) {
        val template = state.fractionTemplate
        when {
            template != null -> template.append(text, insertMode)
            state.view == CalculatorView.TABLE_SETUP -> TableSettingsMemory.append(text, insertMode)
            state.view == CalculatorView.LIST_EDITOR ->
                state.listEditor?.let { ListEditorController.append(it, text) }
            state.view == CalculatorView.TABLE ->
                state.table?.let { TableViewController.appendAskedX(it, text) }
            else -> appendToEditor(state.view, text, insertMode)
        }
    }

    private fun handleFunctionMenu(command: CalculatorCommand) {
        val menu = state.functionMenu ?: return
        when (command) {
            CalculatorCommand.Left -> menu.navigateLeft()
            CalculatorCommand.Right -> menu.navigateRight()
            CalculatorCommand.Up -> menu.selectPreviousItem()
            CalculatorCommand.Down -> menu.selectNextItem()
            CalculatorCommand.Enter -> activateFunctionMenuItem(menu)
            CalculatorCommand.Clear -> closeFunctionMenu()
            is CalculatorCommand.Digit -> {
                if (menu.selectHotkey(command.value.toString())) {
                    activateFunctionMenuItem(menu)
                }
            }
            is CalculatorCommand.InsertVariable -> {
                if (menu.selectHotkey(command.variable.symbol.toString())) {
                    activateFunctionMenuItem(menu)
                }
            }
            else -> Unit
        }
    }

    /**
     * The error screen reads keys physically, so A-LOCK does not hide 1 and 2. A one-shot modifier
     * is always used up here, and only 2nd MODE (Quit) means anything with one.
     */
    private fun handleHomeOnlyPhysicalKey(key: CalculatorKey) {
        val layer = state.modifier
        consumeTransientModifier()
        val command = CalculatorKeyBindings.resolve(key, layer)
        if (layer == ModifierLayer.NORMAL || command == CalculatorCommand.QuitToHome) {
            dispatchCommand(command)
        }
    }

    /** Keys other than the two choices are ignored until the error is answered. */
    private fun handleHomeError(command: CalculatorCommand, error: HomeErrorState) {
        when (command) {
            CalculatorCommand.Up, CalculatorCommand.Down -> error.selectOther()
            CalculatorCommand.Enter -> answerHomeError(error, error.selected)
            CalculatorCommand.Clear, CalculatorCommand.QuitToHome ->
                answerHomeError(error, HomeErrorOption.QUIT)
            is CalculatorCommand.Digit ->
                HomeErrorOption.entries.firstOrNull { it.hotkey == command.value.toString() }
                    ?.let { answerHomeError(error, it) }
            else -> Unit
        }
    }

    private fun answerHomeError(error: HomeErrorState, option: HomeErrorOption) {
        state.homeError = null
        if (error.view != CalculatorView.HOME) return answerFieldError(error, option)
        if (option == HomeErrorOption.QUIT) {
            CalculatorDisplayMemory.quitFailedEntry()
            return
        }
        when (val location = error.failure.location) {
            is CalculatorErrorLocation.Entry -> {
                CalculatorDisplayMemory.placeCursor(location.position)
                reopenTemplateAround(location.position)
            }
            is CalculatorErrorLocation.YEquation -> if (location.function.slot in YEqualsMemory.rows) {
                goToYEquation(location)
            } else {
                // Y= shows another graph type, so the name in the entry is as near as it gets.
                val entry = CalculatorDisplayMemory.current()
                CalculatorDisplayMemory.placeCursor(entry.indexOf(location.function.storage).takeIf { it >= 0 } ?: entry.length)
            }
            is CalculatorErrorLocation.SolverEquation, is CalculatorErrorLocation.WindowField, is CalculatorErrorLocation.StatPlot,
            CalculatorErrorLocation.Unknown ->
                CalculatorDisplayMemory.placeCursor(CalculatorDisplayMemory.current().length)
        }
    }

    /** Quit leaves the solver, with the rejected text still in it, or the matrix editor; Goto stays to correct it. */
    private fun answerFieldError(error: HomeErrorState, option: HomeErrorOption) {
        val view = error.view
        val location = error.failure.location
        when {
            view == CalculatorView.STATISTICS_FORM -> answerFormError(state.statisticsForm?.entry().orEmpty(), location, option)
            view == CalculatorView.DISTRIBUTION_FORM -> answerFormError(state.distributionForm?.call().orEmpty(), location, option)
            option == HomeErrorOption.QUIT -> switchView(CalculatorView.HOME)
            view == CalculatorView.TABLE_SETUP -> TableSettingsMemory.goTo(location)
            location is CalculatorErrorLocation.YEquation -> goToYEquation(location)
            location is CalculatorErrorLocation.WindowField -> {
                switchView(CalculatorView.WINDOW)
                WindowSettingsMemory.select(location.field)
            }
            location is CalculatorErrorLocation.StatPlot -> {
                switchView(CalculatorView.STAT_PLOT)
                state.statPlot?.let { StatPlotViewController.edit(it, location.index) }
            }
            view == CalculatorView.GRAPH -> GraphCalcController.goTo(state, location, error.failure.error)
            else -> {
                if (view == CalculatorView.SOLVER) SolverController.goTo(state, location)
                else MatrixEditorController.goTo(state, location)
                when (location) {
                    is CalculatorErrorLocation.SolverEquation -> reopenTemplateAround(location.position)
                    is CalculatorErrorLocation.Entry -> reopenTemplateAround(location.position)
                    else -> Unit
                }
            }
        }
    }

    private fun showTableSetupError(failure: CalculatorEvaluation.Failure) {
        state.view = CalculatorView.TABLE_SETUP
        state.homeError = HomeErrorState(failure, CalculatorView.TABLE_SETUP)
    }

    /** As on the reference calculator, a form is corrected on Home, where Goto shows the entry it made. */
    private fun answerFormError(entry: String, location: CalculatorErrorLocation, option: HomeErrorOption) {
        switchView(CalculatorView.HOME)
        if (option == HomeErrorOption.QUIT) return CalculatorDisplayMemory.quitFailedEntry(entry)
        CalculatorDisplayMemory.replaceCurrentWithSubmittedInput(entry)
        (location as? CalculatorErrorLocation.Entry)?.let { CalculatorDisplayMemory.placeCursor(it.position) }
    }

    private fun goToYEquation(location: CalculatorErrorLocation.YEquation) {
        switchView(CalculatorView.Y_EQUALS)
        if (location.function.slot !in YEqualsMemory.rows) return
        YEqualsMemory.placeCursor(location.function.slot, location.position)
        reopenTemplateAround(location.position)
    }

    /** Opens the template around [position] of the current line, and those nested there, at the field that holds it. */
    private fun reopenTemplateAround(position: Int) {
        if (!takesTemplates()) return
        val line = structuredEntryLine() ?: return
        val (start, token) = TemplateNotation.around(line.text, position) ?: return
        val template = BoxTemplateState.reopen(placeOf(token, start), atEnd = false) ?: return
        state.template = template
        reopenTemplateAround(template.selectAt(position - start))
    }

    private fun placeOf(token: String, start: Int) =
        TemplatePlace(state.view, state.template, start = start, original = token)

    /** An open fraction is finished first, and an incomplete one keeps the key from doing anything. */
    private fun pressSolverSoftKey(): Boolean {
        if (state.functionMenu != null) return false
        state.fractionTemplate?.let { if (!commitFractionTemplate(it)) return true }
        closeTemplates()
        return SolverController.pressSoftKey(state)
    }

    /**
     * Compact-menu navigation and displayed hotkeys remain physical controls while A-LOCK is
     * active. An explicit one-shot modifier still takes precedence and cannot fall through.
     */
    private fun handleCompactMenuPhysicalKey(key: CalculatorKey): Boolean {
        if (state.modifier != ModifierLayer.NORMAL) return false
        val menu = state.compactMenu ?: return false
        when (key) {
            CalculatorKey.LEFT -> menu.selectPreviousTab()
            CalculatorKey.RIGHT -> menu.selectNextTab()
            CalculatorKey.UP -> menu.selectPreviousItem()
            CalculatorKey.DOWN -> menu.selectNextItem()
            CalculatorKey.ENTER -> activateCompactMenuItem(menu)
            CalculatorKey.CLEAR -> {
                if (!menu.navigateBack()) CatalogController.leaveCompactMenu(state)
            }
            CalculatorKey.Y_EQUALS -> switchView(CalculatorView.Y_EQUALS)
            CalculatorKey.WINDOW -> switchView(CalculatorView.WINDOW)
            CalculatorKey.ZOOM -> switchView(CalculatorView.ZOOM)
            CalculatorKey.TRACE -> beginTrace()
            CalculatorKey.GRAPH -> switchView(CalculatorView.GRAPH)
            CalculatorKey.MODE -> switchView(CalculatorView.MODE)
            else -> {
                val hotkey = digitHotkeyFor(key) ?: return false
                if (menu.selectHotkey(hotkey)) activateCompactMenuItem(menu)
            }
        }
        return true
    }

    /**
     * Function-menu navigation remains physical while A-LOCK is active, matching compact menus.
     * Other keys continue through typed command routing so direct view changes can close the overlay.
     */
    private fun handleFunctionMenuPhysicalKey(key: CalculatorKey): Boolean {
        if (state.modifier != ModifierLayer.NORMAL) return false
        val menu = state.functionMenu ?: return false
        when (key) {
            CalculatorKey.LEFT -> menu.navigateLeft()
            CalculatorKey.RIGHT -> menu.navigateRight()
            CalculatorKey.UP -> menu.selectPreviousItem()
            CalculatorKey.DOWN -> menu.selectNextItem()
            CalculatorKey.ENTER -> activateFunctionMenuItem(menu)
            CalculatorKey.CLEAR -> closeFunctionMenu()
            else -> {
                val hotkey = digitHotkeyFor(key) ?: return false
                if (menu.selectHotkey(hotkey)) activateFunctionMenuItem(menu)
            }
        }
        return true
    }

    private fun handleGraph(command: CalculatorCommand) {
        state.zoomGraph?.let { zoom ->
            when (command) {
                CalculatorCommand.Left -> moveZoomGraphCursor(zoom, -1, 0)
                CalculatorCommand.Right -> moveZoomGraphCursor(zoom, 1, 0)
                CalculatorCommand.Up -> moveZoomGraphCursor(zoom, 0, 1)
                CalculatorCommand.Down -> moveZoomGraphCursor(zoom, 0, -1)
                CalculatorCommand.Enter -> acceptZoomGraphSelection(zoom)
                else -> Unit
            }
            return
        }

        if (state.graphCalc != null) return GraphCalcController.handle(command, state)
        val trace = state.trace ?: return
        TraceController.handle(command, trace, readGraphWindow() ?: return)
    }

    private fun switchView(view: CalculatorView) {
        leaveDistributionForm()
        closeTemplates()
        leaveFields()
        state.view = view
        state.yEquals.column = YEqualsColumn.EXPRESSION
        state.recall = null
        state.compactMenu = null
        state.functionMenu = null
        state.fractionTemplate = null
        state.trace = null
        state.zoomGraph = null
        state.modifier = ModifierLayer.NORMAL
        state.historyNavigationPosition = 0
        state.entryRecallPosition = 0
        if (view == CalculatorView.LIST_EDITOR && state.listEditor == null) {
            state.listEditor = ListEditorState()
        }
        if (view == CalculatorView.TABLE && state.table == null) {
            state.table = TableViewState()
        }
        if (view == CalculatorView.STAT_PLOT && state.statPlot == null) {
            state.statPlot = StatPlotViewState()
        }
        if (view == CalculatorView.TABLE) {
            state.table?.let(TableViewController::open)
            TableSettingsMemory.problem()?.let { showTableSetupError(it) }
        }
        if (view == CalculatorView.LIST_EDITOR) {
            state.listEditor?.let(ListEditorController::open)
        }
        // Like every menu it opens at its first row, so a number never means a row of MEMORY by surprise.
        if (view == CalculatorView.ZOOM) {
            state.zoomTab = ZoomTab.ZOOM
            state.zoomSelectedIndex = 0
            state.memorySelectedIndex = 0
        }
        if (view == CalculatorView.WINDOW) WindowSettingsMemory.showRow()
        if (view == CalculatorView.TABLE_SETUP) TableSettingsMemory.showRow()
        if (view == CalculatorView.SOLVER) SolverController.open(state)
        if (view == CalculatorView.GRAPH) DrawingController.openGraph(state)
    }

    /** Uncovers what the form lay over, so that a key that leaves both keeps what was typed there. */
    private fun leaveDistributionForm() {
        if (state.compactMenu?.originView == CalculatorView.DISTRIBUTION_FORM) CatalogController.leaveCompactMenu(state)
        if (state.view == CalculatorView.DISTRIBUTION_FORM) DistributionController.leave(state)
    }

    /** Also when a menu opened from the solver or the matrix editor leads to another screen. */
    private fun leaveFields() {
        when (state.compactMenu?.originView ?: state.view) {
            CalculatorView.SOLVER -> SolverController.leave(state)
            CalculatorView.MATRIX_EDITOR -> MatrixEditorController.leave(state)
            CalculatorView.Y_EQUALS -> YEqualsMemory.leave()
            else -> Unit
        }
    }

    private fun openCompactMenu(id: CompactMenuId) {
        // A second menu replaces the first one and keeps its origin.
        CatalogController.leaveCompactMenu(state)
        state.compactMenu = CompactMenuState(
            CompactMenuDefinitions.get(id), CatalogController.origin(state), state.view, state.fractionTemplate
        )
        state.functionMenu = null
        state.fractionTemplate = null
        state.view = CalculatorView.COMPACT_MENU
        state.trace = null
        state.zoomGraph = null
        state.historyNavigationPosition = 0
        state.entryRecallPosition = 0
    }

    private fun activateCompactMenuItem(menu: CompactMenuState) {
        state.recall?.let { recall ->
            when (val action = menu.selectedItem.action) {
                is CompactMenuAction.OpenSubmenu -> if (menu.selectedItem.recallable) menu.openSubmenu(action.definition)
                is CompactMenuAction.InsertToken -> action.source?.let {
                    CatalogController.leaveCompactMenu(state)
                    recall.choose(it)
                }
                is CompactMenuAction.CopyContents -> {
                    CatalogController.leaveCompactMenu(state)
                    recall.choose(action.source)
                }
                else -> Unit
            }
            return
        }
        if (menu.refuses(menu.selectedItem)) return
        when (val action = menu.selectedItem.action) {
            is CompactMenuAction.InsertToken -> {
                leaveMenuForEntry(menu, action.need)
                pasteFromMenu(action.token)
            }
            is CompactMenuAction.BeginFractionTemplate -> {
                leaveMenuForEntry(menu)
                beginFractionTemplate(menu.origin, action.mixedNumber)
            }
            CompactMenuAction.BeginPiecewise -> {
                leaveMenuForEntry(menu)
                askPieceCount()
            }
            is CompactMenuAction.CopyContents -> {
                leaveMenuForEntry(menu)
                copyRecalledContents(RecallState(CatalogController.origin(state)).also { it.choose(action.source) })
            }
            is CompactMenuAction.OpenStatisticsForm -> {
                val origin = state.distributionForm?.place?.returnView ?: menu.originView
                switchView(CalculatorView.STATISTICS_FORM)
                StatisticsController.openForm(state, action.command, origin)
            }
            is CompactMenuAction.OpenDistributionForm -> {
                val shades = action.function in CalculatorFunction.shades
                leaveMenuForEntry(menu, if (shades) CatalogNeed.COMMAND else CatalogNeed.REAL)
                val covered = state.distributionForm?.place
                when {
                    menu.originView != CalculatorView.DISTRIBUTION_FORM || covered == null ->
                        DistributionController.open(state, action.function, menu.originView)
                    // One form takes the place of the other over the same line.
                    shades -> {
                        DistributionController.leave(state, forPaste = true)
                        DistributionController.open(state, action.function, covered.returnView)
                    }
                    // In a box of a form the function is an argument, which has no form of its own.
                    else -> pasteFromMenu(action.function.entryText)
                }
            }
            is CompactMenuAction.OpenSubmenu -> menu.openSubmenu(action.definition)
            is CompactMenuAction.BeginGraphCalculation -> {
                switchView(CalculatorView.GRAPH)
                GraphCalcController.begin(state, action.kind)
            }
            CompactMenuAction.OpenListEditor -> switchView(CalculatorView.LIST_EDITOR)
            CompactMenuAction.OpenSolver -> switchView(CalculatorView.SOLVER)
            is CompactMenuAction.OpenMatrixEditor -> {
                switchView(CalculatorView.MATRIX_EDITOR)
                MatrixEditorController.open(state, action.name)
            }
            CompactMenuAction.Unavailable -> Unit
        }
    }

    /** Back to the origin's entry line, or to Home's when the origin has none. */
    private fun leaveMenuForEntry(menu: CompactMenuState, need: CatalogNeed = CatalogNeed.REAL) {
        CatalogController.leaveCompactMenu(state)
        if (menu.origin.continuesOnHome(need)) state.view = CalculatorView.HOME
    }

    private fun openFunctionMenu(tab: FunctionMenuTab) {
        if (tab == FunctionMenuTab.MTRX && ScreenSettingsMemory.classic) {
            state.modifier = ModifierLayer.NORMAL
            return
        }
        state.functionMenu?.let { existing ->
            existing.selectTab(tab)
            state.modifier = ModifierLayer.NORMAL
            return
        }

        // The overlay covers the screen MATH would paste into, with its open fraction.
        CatalogController.leaveCompactMenu(state)
        state.functionMenu = FunctionMenuState(tab, CatalogController.origin(state), state.matrixSize, matrixRefusal())
        leaveGraphAndHistory()
    }

    /** Why the entry line cannot show a grid, or null where it can or Home takes it. */
    private fun matrixRefusal(): String? {
        val origin = CatalogController.origin(state)
        val solving = state.solver?.takeIf { state.view == CalculatorView.SOLVER }?.screen
        return when {
            origin == CatalogOrigin.NO_ENTRY_LINE -> null
            origin == CatalogOrigin.VARIABLE_FIELD -> "This box takes one letter."
            state.template?.insidePiecewise == true -> "A piecewise box has no room."
            state.view == CalculatorView.HOME || state.view == CalculatorView.Y_EQUALS || solving == SolverScreen.EQUATION -> null
            else -> "Only on Home, Y= and E1, E2."
        }
    }

    private fun openDirectFractionTemplate() {
        val origin = state.compactMenu?.origin ?: CatalogController.origin(state)
        state.modifier = ModifierLayer.NORMAL
        if (origin.menuFractionRefusal() != null) return
        CatalogController.leaveCompactMenu(state)
        state.functionMenu = null
        beginFractionTemplate(origin, mixedNumber = false)
        leaveGraphAndHistory()
    }

    /** Opens an empty fraction at the origin's cursor, or at Home's when the origin has none. */
    private fun beginFractionTemplate(origin: CatalogOrigin, mixedNumber: Boolean) {
        if (origin == CatalogOrigin.NO_ENTRY_LINE) state.view = CalculatorView.HOME
        openFraction(FractionTemplateState(mixedNumber, state.view))
    }

    /** Opens [fraction], unless a new one could not be put into the line even with one digit in each box. */
    private fun openFraction(fraction: FractionTemplateState) {
        fraction.fits = { EntryRoom.takes(state, fraction, it) }
        val least = if (fraction.mixedNumber) "mixed(0,0,0)" else "frac(0,0)"
        if (fraction.originalToken == null && !fraction.fits(least)) EntryCapacity.refuse() else state.fractionTemplate = fraction
    }

    private fun leaveGraphAndHistory() {
        state.trace = null
        state.zoomGraph = null
        state.historyNavigationPosition = 0
        state.entryRecallPosition = 0
        state.modifier = ModifierLayer.NORMAL
    }

    private fun chooseMatrixSize(menu: FunctionMenuState) {
        if (menu.matrixRefusal != null || menu.matrixSize.choose()) return
        closeFunctionMenu()
        if (menu.origin == CatalogOrigin.NO_ENTRY_LINE) state.view = CalculatorView.HOME
        pasteAtEntryLine(MatrixNotation.entry(menu.matrixSize.rows, menu.matrixSize.columns))
    }

    private fun activateFunctionMenuItem(menu: FunctionMenuState) {
        if (menu.selectedTab == FunctionMenuTab.MTRX) return chooseMatrixSize(menu)
        state.recall?.let { recall ->
            (menu.selectedItem.action as? FunctionMenuAction.InsertToken)?.source?.let {
                closeFunctionMenu()
                recall.choose(it)
            }
            return
        }
        if (menu.refuses(menu.selectedItem)) return
        when (val action = menu.selectedItem.action) {
            is FunctionMenuAction.InsertToken -> {
                closeFunctionMenu()
                if (menu.origin == CatalogOrigin.NO_ENTRY_LINE) state.view = CalculatorView.HOME
                pasteFromMenu(action.token)
            }
            is FunctionMenuAction.BeginFractionTemplate -> {
                closeFunctionMenu()
                beginFractionTemplate(menu.origin, action.mixedNumber)
            }
        }
    }

    private fun closeFunctionMenu() {
        state.functionMenu = null
        state.modifier = ModifierLayer.NORMAL
    }

    /** Asks how many pieces to open at the cursor, if the line can take the finished template. In Classic they are typed. */
    private fun askPieceCount() {
        if (ScreenSettingsMemory.classic) return pasteAtEntryLine(CalculatorFunction.PIECEWISE.entryText)
        if (takesTemplates() && hasRoomFor(PiecewiseNotation.text(listOf("", "")))) state.pieceCount = PieceCountState()
    }

    /** Whether the entry line takes [template], and so whatever its boxes will hold. */
    private fun hasRoomFor(template: String): Boolean {
        val (text, cursor) = CatalogController.entryLine(state) ?: return false
        val overwritten = when {
            state.insertMode || cursor == text.length || PowerNotation.boxAround(text, cursor)?.end == cursor ||
                MatrixNotation.around(text, cursor).any { (_, cell) -> cell.end == cursor } -> 0
            else -> ExpressionEditingTokens.templateStartingAt(text, cursor)?.length ?: 1
        }
        return EntryRoom.takes(state, state.view, template, cursor, overwritten).also { if (!it) EntryCapacity.refuse() }
    }

    /** Returns false after closing the question for a command the calculator underneath should run. */
    private fun handlePieceCount(command: CalculatorCommand, question: PieceCountState): Boolean {
        when (command) {
            CalculatorCommand.Left -> question.move(-1)
            CalculatorCommand.Right -> question.move(1)
            CalculatorCommand.Up -> question.up()
            CalculatorCommand.Down -> question.down()
            is CalculatorCommand.Digit -> question.choose(command.value.digitToInt())
            CalculatorCommand.Enter -> when (question.choice) {
                PieceCountState.Choice.COUNT -> question.down()
                PieceCountState.Choice.OK -> {
                    state.pieceCount = null
                    state.template = PiecewiseTemplateState(question.count, newPlace())
                }
                PieceCountState.Choice.CLEAR -> state.pieceCount = null
            }
            CalculatorCommand.Clear -> state.pieceCount = null
            CalculatorCommand.BeginTrace,
            CalculatorCommand.QuitToHome,
            CalculatorCommand.OpenCatalog,
            CalculatorCommand.OpenRecall,
            is CalculatorCommand.OpenView,
            is CalculatorCommand.OpenFunctionMenu,
            is CalculatorCommand.OpenCompactMenu -> {
                state.pieceCount = null
                return false
            }
            else -> Unit
        }
        return true
    }

    /** A key that leaves the template puts it back first; only then what is under it gets the key. */
    private fun handleTemplate(command: CalculatorCommand, template: BoxTemplateState) {
        val calculus = template as? CalculusTemplateState
        val letter = calculus?.takeIf { it.variableSelected }?.let { variableOf(command) }
        val stays = when (command) {
            CalculatorCommand.Left -> template.moveLeft()
            CalculatorCommand.Right -> template.moveRight()
            CalculatorCommand.Up -> template.moveVertically(-1)
            CalculatorCommand.Down -> template.moveVertically(1)
            CalculatorCommand.Enter, CalculatorCommand.Solve -> false
            CalculatorCommand.Clear -> {
                if (template.isEmpty) removeTemplate(template) else template.active.clearBox()
                true
            }
            else -> if (letter != null) {
                calculus.nameVariable(letter)
            } else {
                if (command != CalculatorCommand.Comma || calculus?.askPrecision() != true) {
                    template.edit { editBox(it, command) }
                }
                true
            }
        }
        if (stays) return
        closeTemplate()
        when {
            command == CalculatorCommand.Left -> moveEditorCursorLeft(template.place.view)
            command == CalculatorCommand.Right || letter != null -> Unit
            else -> dispatchCommand(command)
        }
    }

    private fun editBox(field: ExpressionField, command: CalculatorCommand) = when (command) {
        CalculatorCommand.Delete -> field.delete()
        CalculatorCommand.Backspace -> field.backspace()
        CalculatorCommand.Negative -> field.appendSign(state.insertMode)
        is CalculatorCommand.Digit -> field.appendDigit(command.value, state.insertMode)
        else -> fractionTemplateText(command)?.let { field.append(it, state.insertMode) } ?: Unit
    }

    private fun variableOf(command: CalculatorCommand): Char? = when (command) {
        is CalculatorCommand.InsertVariable -> command.variable.symbol
        CalculatorCommand.Variable -> 'X'
        else -> null
    }

    /** Puts every open template back, for a key that leaves the view. */
    private fun closeTemplates() {
        state.pieceCount = null
        // A menu that leads to another screen still holds the fraction that was open.
        state.compactMenu?.originFraction?.let { state.fractionTemplate = it }
        while (state.template != null) closeTemplate()
        leaveFraction()
    }

    /** Puts an open fraction into its line. One with an empty box is given up, and that is said. */
    private fun leaveFraction() {
        val fraction = state.fractionTemplate ?: return
        if (!commitFractionTemplate(fraction) && fraction.originalToken == null && !fraction.isEmpty) state.notice = EntryNotice.FRACTION_REMOVED
        state.fractionTemplate = null
    }

    /**
     * Puts the innermost template back, as it is, so that no key that leaves it loses what was typed. A
     * fraction inside it is kept if it is complete. [hasRoomFor] made sure that there is room.
     */
    private fun closeTemplate() {
        val template = state.template ?: return
        leaveFraction()
        val place = template.place
        state.template = place.outer
        when {
            place.original != null && place.start != null ->
                replaceTemplate(place.view, place.start, place.original, template.expression)
            place.outer != null -> place.outer.active.append(template.expression, place.insertMode)
            else -> appendToEditor(place.view, template.expression, place.insertMode)
        }
    }

    /** Clear in an empty template removes it, also from the text it was reopened from. */
    private fun removeTemplate(template: BoxTemplateState) {
        val place = template.place
        state.template = place.outer
        if (place.start != null && place.original != null) replaceTemplate(place.view, place.start, place.original, "")
    }

    private fun handleFractionTemplate(
        command: CalculatorCommand,
        template: FractionTemplateState
    ) {
        when (command) {
            CalculatorCommand.Left -> if (template.moveLeft()) exitFractionTemplateLeft(template)
            CalculatorCommand.Right -> if (template.moveRight()) commitFractionTemplate(template)
            CalculatorCommand.Up -> template.moveUp()
            CalculatorCommand.Down -> if (template.moveDown()) commitFractionTemplate(template)
            CalculatorCommand.Delete -> template.deleteAtCursor()
            CalculatorCommand.Backspace -> template.backspace()
            CalculatorCommand.Clear -> {
                if (!template.clearSelectedField()) state.fractionTemplate = null
            }
            CalculatorCommand.Enter -> if (commitFractionTemplate(template)) dispatchCommand(command) else state.notice = EntryNotice.EMPTY_BOX
            CalculatorCommand.Negative -> template.appendSign(state.insertMode)
            else -> fractionTemplateText(command)?.let { template.append(it, state.insertMode) }
        }
    }

    private fun exitFractionTemplateLeft(template: FractionTemplateState) {
        // The backing editor still contains the original completed fraction, if any.
        val committed = template.completedExpression() != null
        leaveFraction()
        if (committed || template.originalToken != null) {
            moveEditorCursorLeft(template.targetView)
        }
    }

    private fun commitFractionTemplate(template: FractionTemplateState): Boolean {
        val expression = template.completedExpression() ?: return false
        val original = template.originalToken
        val start = template.replacementStart
        if (original == null || start == null) {
            appendToEditor(template.targetView, expression)
            state.fractionTemplate = null
            return true
        } else if (replaceTemplate(template.targetView, start, original, expression)) {
            state.fractionTemplate = null
            return true
        }
        return false
    }

    private fun moveEditorCursorLeft(view: CalculatorView) {
        state.template?.let { return it.active.moveLeft() }
        when (view) {
            CalculatorView.HOME -> CalculatorDisplayMemory.moveCursorLeft()
            CalculatorView.Y_EQUALS -> YEqualsMemory.moveCursorLeft()
            CalculatorView.WINDOW -> WindowSettingsMemory.moveCursorLeft()
            CalculatorView.SOLVER -> SolverController.handle(CalculatorCommand.Left, state)
            CalculatorView.MATRIX_EDITOR -> MatrixEditorController.handle(CalculatorCommand.Left, state)
            else -> Unit
        }
    }

    /** The entry line of a view that shows fractions and roots as such, or null in every other view. */
    private fun structuredEntryLine(): CatalogController.EntryLine? = when (state.view) {
        CalculatorView.HOME, CalculatorView.Y_EQUALS, CalculatorView.WINDOW, CalculatorView.SOLVER,
        CalculatorView.MATRIX_EDITOR -> CatalogController.entryLine(state)
        else -> null
    }

    private fun reopenTemplateBeforeCursor(): Boolean {
        if (state.historyNavigationPosition != 0) return false
        val (expression, cursor) = structuredEntryLine() ?: return false
        val token =
            ExpressionEditingTokens.templateEndingAt(expression, cursor) ?: return false
        return reopenTemplate(token, cursor - token.length, atEnd = true)
    }

    private fun reopenTemplateAtCursor(): Boolean {
        if (state.historyNavigationPosition != 0) return false
        val (expression, cursor) = structuredEntryLine() ?: return false
        val token =
            ExpressionEditingTokens.templateStartingAt(expression, cursor) ?: return false
        return reopenTemplate(token, cursor, atEnd = false)
    }

    /** Opens the completed [token] for editing. */
    private fun reopenTemplate(token: String, start: Int, atEnd: Boolean): Boolean {
        val fraction = FractionTemplateState.reopen(token, start, state.view, fromStart = !atEnd)
        if (fraction != null) {
            openFraction(fraction)
            return true
        }
        if (!takesTemplates()) return false
        state.template = BoxTemplateState.reopen(placeOf(token, start), atEnd) ?: return false
        return true
    }

    private fun advanceIncompleteMathNotation(): Boolean {
        if (ScreenSettingsMemory.classic) return false
        val (expression, cursor) = structuredEntryLine() ?: return false
        if (cursor != expression.length) return false
        return when (val token = MathDisplayTokens.incompleteEndingAt(expression, cursor)) {
            is MathDisplayToken.Combinatoric -> {
                if (!token.rightOperandEntered && token.leftOperand.isNotBlank()) {
                    appendToEditor(state.view, ",")
                    true
                } else if (token.rightOperandEntered && token.rightOperand.isNotBlank()) {
                    appendToEditor(state.view, ")")
                    true
                } else {
                    false
                }
            }
            is MathDisplayToken.Root -> {
                if (token.fieldOrder == RootFieldOrder.RADICAND_ONLY) {
                    val root = expression.substring(token.start)
                    val closed = TemplateNotation.closed(root)
                    if (token.radicand.isBlank() || !closed.startsWith(root)) return false
                    appendToEditor(state.view, closed.drop(root.length))
                    true
                } else if (token.fieldOrder != RootFieldOrder.INDEX_THEN_RADICAND) {
                    false
                } else if (!token.secondFieldEntered && token.index?.isNotBlank() == true) {
                    appendToEditor(state.view, ",")
                    true
                } else if (token.secondFieldEntered && token.radicand.isNotBlank()) {
                    appendToEditor(state.view, ")")
                    true
                } else {
                    false
                }
            }
            else -> false
        }
    }

    private fun replaceTemplate(
        view: CalculatorView,
        start: Int,
        original: String,
        replacement: String
    ): Boolean = state.template?.active?.replaceTemplate(start, original, replacement) ?: when (view) {
        CalculatorView.HOME ->
            CalculatorDisplayMemory.replaceTemplate(start, original, replacement)
        CalculatorView.Y_EQUALS ->
            YEqualsMemory.replaceTemplate(start, original, replacement)
        CalculatorView.WINDOW ->
            WindowSettingsMemory.replaceTemplate(start, original, replacement)
        CalculatorView.SOLVER -> state.solver?.let { solver ->
            var replaced = false
            SolverController.edit(solver, keepsText = true) {
                replaced = it.replaceTemplate(start, original, replacement)
            }
            replaced
        } ?: false
        CalculatorView.MATRIX_EDITOR ->
            state.matrixEditor?.let { MatrixEditorController.replaceTemplate(it, start, original, replacement) } ?: false
        else -> false
    }

    private fun appendToEditor(view: CalculatorView, text: String, insertMode: Boolean = state.insertMode) {
        state.template?.let { template -> return template.edit { it.append(text, insertMode) } }
        when (view) {
            CalculatorView.HOME -> CalculatorDisplayMemory.appendMenuToken(text, insertMode)
            CalculatorView.Y_EQUALS -> YEqualsMemory.append(text, insertMode)
            CalculatorView.WINDOW -> WindowSettingsMemory.append(text, insertMode)
            CalculatorView.SOLVER -> state.solver?.let { SolverController.append(it, text, insertMode) }
            CalculatorView.MATRIX_EDITOR -> state.matrixEditor?.let { MatrixEditorController.append(it, text, insertMode) }
            CalculatorView.STATISTICS_FORM -> StatisticsController.append(state, text)
            CalculatorView.DISTRIBUTION_FORM -> DistributionController.append(state, text, insertMode)
            CalculatorView.GRAPH -> state.graphCalc?.let { GraphCalcController.append(it, text, insertMode) }
            else -> Unit
        }
    }

    private fun fractionTemplateText(command: CalculatorCommand): String? = when (command) {
        is CalculatorCommand.Digit -> command.value.toString()
        is CalculatorCommand.Operator -> command.value.toString()
        is CalculatorCommand.Function -> "${command.name}("
        is CalculatorCommand.InsertVariable -> command.variable.symbol.toString()
        CalculatorCommand.Decimal -> "."
        CalculatorCommand.Square -> CalculatorSymbol.SQUARED.storage
        CalculatorCommand.Reciprocal -> CalculatorSymbol.RECIPROCAL.storage
        CalculatorCommand.OpenParenthesis -> "("
        CalculatorCommand.CloseParenthesis -> ")"
        CalculatorCommand.Comma -> ","
        CalculatorCommand.Variable -> "X"
        CalculatorCommand.OpenListLiteral -> "{"
        CalculatorCommand.CloseListLiteral -> "}"
        is CalculatorCommand.InsertListName -> command.name.token
        else -> command.entryToken?.entryText
    }

    private fun toggleSecondModifier() {
        state.modifier = if (state.modifier == ModifierLayer.SECOND) {
            ModifierLayer.NORMAL
        } else {
            ModifierLayer.SECOND
        }
    }

    private fun handleAlphaModifier() {
        when {
            state.alphaLocked -> {
                state.alphaLocked = false
                state.modifier = ModifierLayer.NORMAL
            }
            state.modifier == ModifierLayer.SECOND -> {
                state.alphaLocked = true
                state.modifier = ModifierLayer.NORMAL
            }
            state.modifier == ModifierLayer.ALPHA ->
                state.modifier = ModifierLayer.NORMAL
            else -> state.modifier = ModifierLayer.ALPHA
        }
    }

    /** The layer a letter key has now, which the box of a variable turns to ALPHA by itself. */
    fun effectiveModifierLayer(): ModifierLayer =
        modifierLayer().let { if (it == ModifierLayer.NORMAL && awaitsLetter()) ModifierLayer.ALPHA else it }

    private fun modifierLayer(): ModifierLayer =
        if (state.modifier != ModifierLayer.NORMAL) {
            state.modifier
        } else if (state.alphaLocked) {
            ModifierLayer.ALPHA
        } else {
            ModifierLayer.NORMAL
        }

    /**
     * Dismisses an active transient overlay (CATALOG, RCL, F1–F4 or compact menu) without discarding or
     * committing any underlying live editor, or quits the error screen. Returns true when an
     * overlay was closed/stepped back.
     */
    fun dismissTransientOverlay(): Boolean {
        if (state.calculation != null || state.zoomFitWaiting) {
            stopWaiting()
            return true
        }
        state.homeError?.let {
            consumeTransientModifier()
            answerHomeError(it, HomeErrorOption.QUIT)
            return true
        }
        state.catalog?.let {
            CatalogController.stepBack(state, it)
            return true
        }
        if (state.pieceCount != null || state.yEquals.dialog != null) {
            state.pieceCount = null
            state.yEquals.dialog = null
            return true
        }
        if (state.functionMenu != null) {
            closeFunctionMenu()
            return true
        }
        val compact = state.compactMenu
        if (state.view == CalculatorView.COMPACT_MENU && compact != null) {
            if (!compact.navigateBack()) CatalogController.leaveCompactMenu(state)
            return true
        }
        state.recall?.let {
            RecallController.stepBack(state, it)
            return true
        }
        return false
    }

    private fun consumeTransientModifier() {
        state.modifier = ModifierLayer.NORMAL
    }

    private fun beginTrace() {
        leaveDistributionForm()
        closeTemplates()
        leaveFields()
        // From the table beside the graph TRACE goes on where it was.
        val last = state.lastTrace.takeIf { ScreenSettingsMemory.mode == ScreenMode.GRAPH_TABLE && state.view == CalculatorView.TABLE }
        state.trace = readGraphWindow()?.let { TraceController.begin(it, last) }
        state.traceTableStart = null
        DrawingController.openGraph(state)
        state.recall = null
        state.compactMenu = null
        state.functionMenu = null
        state.fractionTemplate = null
        state.zoomGraph = null
        state.modifier = ModifierLayer.NORMAL
        state.historyNavigationPosition = 0
        state.entryRecallPosition = 0
    }

    private fun setCurrentZoomSelectedIndex(index: Int) {
        if (state.zoomTab == ZoomTab.ZOOM) {
            state.zoomSelectedIndex = index.mod(zoomOptions.size)
        } else {
            state.memorySelectedIndex = index.mod(memoryOptions.size)
        }
    }

    private fun activateZoomHotkey(hotkey: String) {
        val optionIndex = currentZoomOptions().indexOfFirst { it.hotkey == hotkey }
        if (optionIndex < 0) return
        setCurrentZoomSelectedIndex(optionIndex)
        activateCurrentZoomOption()
    }

    private fun activateCurrentZoomOption() {
        if (state.zoomTab == ZoomTab.ZOOM) {
            activateZoomOption(state.zoomSelectedIndex)
        } else {
            activateMemoryOption(state.memorySelectedIndex)
        }
    }

    private fun activateZoomOption(index: Int) {
        when (index) {
            0 -> beginZoomGraphOperation(ZoomGraphOperation.BOX)
            1 -> beginZoomGraphOperation(ZoomGraphOperation.IN)
            2 -> beginZoomGraphOperation(ZoomGraphOperation.OUT)
            3 -> applyPixelWindow(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal("0.1"), "1", "1")
            4 -> applySquareWindow()
            5 -> applyImmediateZoom {
                WindowSettingsMemory.setStandardRange()
                WindowSettingsMemory.setGraphWindow("-10", "10", "1", "-10", "10", "1")
            }
            6 -> applyImmediateZoom {
                WindowSettingsMemory.setGraphWindow(
                    "-6.28318530718",
                    "6.28318530718",
                    "1.57079632679",
                    "-4",
                    "4",
                    "1"
                )
            }
            7 -> applyIntegerWindow()
            8 -> applyZoomStat()
            9 -> applyZoomFit()
            10 -> applyImmediateZoom {
                WindowSettingsMemory.setGraphWindow("0", "10", "1", "0", "10", "1")
            }
            in 11..16 -> {
                val denominator = listOf(2, 3, 4, 5, 8, 10)[index - 11]
                applyFractionalWindow(denominator)
            }
        }
    }

    private fun activateMemoryOption(index: Int) {
        when (index) {
            0 -> if (ZoomMemory.restorePrevious()) openGraph()
            1 -> {
                ZoomMemory.storeCurrent()
                DrawingController.openGraph(state)
            }
            2 -> if (ZoomMemory.recallStored()) openGraph()
            3 -> {
                state.factorSelectedIndex = ZoomMemory.selectedDenominatorIndex()
                state.view = CalculatorView.ZOOM_FACTORS
            }
        }
    }

    private fun selectCurrentFactor() {
        ZoomMemory.selectDenominator(state.factorSelectedIndex)
        state.view = CalculatorView.ZOOM
        state.zoomTab = ZoomTab.MEMORY
    }

    private fun applyImmediateZoom(change: () -> Boolean) {
        val previousWindow = WindowSettingsMemory.snapshot()
        if (!change()) return
        ZoomMemory.rememberPrevious(previousWindow)
        state.trace = null
        state.zoomGraph = null
        DrawingController.openGraph(state)
    }

    private fun applySquareWindow() {
        val graphWindow = readGraphWindow() ?: return
        val layout = ScreenSettingsMemory.graph
        val xCenter = (graphWindow.xMin + graphWindow.xMax) / 2.0
        val yCenter = (graphWindow.yMin + graphWindow.yMax) / 2.0
        val xSpan = graphWindow.xMax - graphWindow.xMin
        val ySpan = graphWindow.yMax - graphWindow.yMin
        val squareXSpan = max(xSpan, ySpan * layout.columns / layout.rows)
        val squareYSpan = max(ySpan, xSpan * layout.rows / layout.columns)
        applyImmediateZoom {
            WindowSettingsMemory.setGraphWindow(
                formatWindowValue(xCenter - squareXSpan / 2.0),
                formatWindowValue(xCenter + squareXSpan / 2.0),
                WindowSettingsMemory.value(2),
                formatWindowValue(yCenter - squareYSpan / 2.0),
                formatWindowValue(yCenter + squareYSpan / 2.0),
                WindowSettingsMemory.value(5),
                WindowSettingsMemory.value(6)
            )
        }
    }

    /** One unit for each pixel, around the middle of the window. */
    private fun applyIntegerWindow() {
        val graphWindow = readGraphWindow() ?: return
        val xCenter = GraphNavigationMath.nearestInteger((graphWindow.xMin + graphWindow.xMax) / 2.0)
        val yCenter = GraphNavigationMath.nearestInteger((graphWindow.yMin + graphWindow.yMax) / 2.0)
        applyPixelWindow(xCenter, yCenter, BigDecimal.ONE, "10", WindowSettingsMemory.value(6))
    }

    /** A window whose pixels are [spacing] apart, so that TRACE and the free cursor show short numbers. */
    private fun applyPixelWindow(xCenter: BigDecimal, yCenter: BigDecimal, spacing: BigDecimal, scale: String, resolution: String) {
        val layout = ScreenSettingsMemory.graph
        val halfWidth = spacing * BigDecimal(layout.columns / 2)
        val halfHeight = spacing * BigDecimal(layout.rows / 2)
        fun text(value: BigDecimal) = value.stripTrailingZeros().toPlainString()
        applyImmediateZoom {
            WindowSettingsMemory.setGraphWindow(
                text(xCenter - halfWidth), text(xCenter + halfWidth), scale,
                text(yCenter - halfHeight), text(yCenter + halfHeight), scale, resolution
            )
        }
    }

    private fun applyFractionalWindow(denominator: Int) {
        val graphWindow = readGraphWindow() ?: return
        val spacing = formatWindowValue(1.0 / denominator)
        applyImmediateZoom {
            WindowSettingsMemory.setGraphWindow(
                formatWindowValue(graphWindow.xMin),
                formatWindowValue(graphWindow.xMax),
                spacing,
                formatWindowValue(graphWindow.yMin),
                formatWindowValue(graphWindow.yMax),
                spacing,
                WindowSettingsMemory.value(6)
            )
        }
    }

    /** Fits the points of the plots that are shown, with the margins of the reference. */
    private fun applyZoomStat() {
        val points = StatPlotGraphData.shown()
        if (points.isEmpty()) return openGraph()
        fun ends(values: List<Double>, share: Double): Pair<String, String> {
            val (low, high) = values.min() to values.max()
            val margin = if (low == high) 1.0 else (high - low) * share
            return formatWindowValue(low - margin) to formatWindowValue(high + margin)
        }
        val (xMin, xMax) = ends(points.map { it.x }, .1)
        val (yMin, yMax) = ends(points.map { it.y }, .17)
        applyImmediateZoom {
            WindowSettingsMemory.setGraphWindow(
                xMin, xMax, WindowSettingsMemory.value(2), yMin, yMax, WindowSettingsMemory.value(5), WindowSettingsMemory.value(6)
            )
        }
    }

    private fun applyZoomFit() {
        val graphWindow = readGraphWindow() ?: return
        val curves = YEqualsMemory.used()
        // With nothing to fit, the graph is shown as it is.
        if (curves.isEmpty()) return openGraph()
        if (GraphTypeMemory.type.followsRange) return fitPaths(curves)

        val values = GraphNavigationMath.valuesToFit(
            curves.map(YEqualsMemory::equation), graphWindow.xMin, graphWindow.xMax, CalculatorDisplayMemory::readForGraph
        )
        state.zoomFitWaiting = values == null
        if (values.isNullOrEmpty()) return
        var yMin = values.minOrNull() ?: return
        var yMax = values.maxOrNull() ?: return
        val padding = if (yMin == yMax) max(1.0, abs(yMin) * 0.1) else (yMax - yMin) * 0.05
        yMin -= padding
        yMax += padding
        applyImmediateZoom {
            WindowSettingsMemory.setGraphWindow(
                WindowSettingsMemory.value(0),
                WindowSettingsMemory.value(1),
                WindowSettingsMemory.value(2),
                formatWindowValue(yMin),
                formatWindowValue(yMax),
                WindowSettingsMemory.value(5),
                WindowSettingsMemory.value(6)
            )
        }
    }

    /** Fits both axes to the points of the curves, as the reference does: Y exactly, and X together with 0. */
    private fun fitPaths(curves: List<Int>) {
        val range = DrawingController.range() ?: return openGraph()
        val paths = curves.map { GraphCurves.path(it, range) }
        state.zoomFitWaiting = paths.any { !it.done }
        if (state.zoomFitWaiting) return
        val points = paths.flatMap { path -> (0 until path.size).mapNotNull(path::point) }.ifEmpty { return }
        fun ends(values: List<Double>): Pair<String, String> {
            val (low, high) = values.min() to values.max()
            val margin = if (low == high) max(1.0, abs(low) * 0.1) else 0.0
            return formatWindowValue(low - margin) to formatWindowValue(high + margin)
        }
        val (xMin, xMax) = ends(points.map { it.x } + 0.0)
        val (yMin, yMax) = ends(points.map { it.y })
        applyImmediateZoom {
            WindowSettingsMemory.setGraphWindow(
                xMin, xMax, WindowSettingsMemory.value(2), yMin, yMax, WindowSettingsMemory.value(5), WindowSettingsMemory.value(6)
            )
        }
    }

    private fun beginZoomGraphOperation(operation: ZoomGraphOperation) {
        val graphWindow = readGraphWindow() ?: return
        state.zoomGraph = ZoomGraphState(
            operation,
            (graphWindow.xMin + graphWindow.xMax) / 2.0,
            (graphWindow.yMin + graphWindow.yMax) / 2.0
        )
        state.trace = null
        DrawingController.openGraph(state)
    }

    private fun moveZoomGraphCursor(zoom: ZoomGraphState, xDirection: Int, yDirection: Int) {
        val graphWindow = readGraphWindow() ?: return
        val layout = ScreenSettingsMemory.graph
        val xStep = (graphWindow.xMax - graphWindow.xMin) * ZOOM_CURSOR_COLUMNS / layout.columns
        val yStep = (graphWindow.yMax - graphWindow.yMin) * ZOOM_CURSOR_ROWS / layout.rows
        zoom.x = (zoom.x + xDirection * xStep).coerceIn(graphWindow.xMin, graphWindow.xMax)
        zoom.y = (zoom.y + yDirection * yStep).coerceIn(graphWindow.yMin, graphWindow.yMax)
    }

    private fun acceptZoomGraphSelection(zoom: ZoomGraphState) {
        val graphWindow = readGraphWindow() ?: return
        if (zoom.operation == ZoomGraphOperation.BOX && zoom.anchorX == null) {
            zoom.anchorX = zoom.x
            zoom.anchorY = zoom.y
            return
        }
        val newBounds = when (zoom.operation) {
            ZoomGraphOperation.BOX -> {
                val anchorX = zoom.anchorX ?: return
                val anchorY = zoom.anchorY ?: return
                val xMin = min(anchorX, zoom.x)
                val xMax = max(anchorX, zoom.x)
                val yMin = min(anchorY, zoom.y)
                val yMax = max(anchorY, zoom.y)
                if (xMin == xMax || yMin == yMax) return
                listOf(xMin, xMax, yMin, yMax)
            }
            ZoomGraphOperation.IN, ZoomGraphOperation.OUT -> {
                val factor = ZoomMemory.selectedDenominator().toDouble()
                val directionFactor =
                    if (zoom.operation == ZoomGraphOperation.IN) 1.0 / factor else factor
                val halfWidth = (graphWindow.xMax - graphWindow.xMin) * directionFactor / 2.0
                val halfHeight = (graphWindow.yMax - graphWindow.yMin) * directionFactor / 2.0
                listOf(
                    zoom.x - halfWidth,
                    zoom.x + halfWidth,
                    zoom.y - halfHeight,
                    zoom.y + halfHeight
                )
            }
        }
        applyImmediateZoom {
            WindowSettingsMemory.setGraphWindow(
                formatWindowValue(newBounds[0]),
                formatWindowValue(newBounds[1]),
                WindowSettingsMemory.value(2),
                formatWindowValue(newBounds[2]),
                formatWindowValue(newBounds[3]),
                WindowSettingsMemory.value(5),
                WindowSettingsMemory.value(6)
            )
        }
    }

    private fun openGraph() {
        DrawingController.openGraph(state)
        state.zoomGraph = null
    }

    private fun alphaHotkeyFor(key: CalculatorKey): String? = when (key) {
        CalculatorKey.MATH -> "A"
        CalculatorKey.APPS -> "B"
        CalculatorKey.PROGRAM -> "C"
        CalculatorKey.RECIPROCAL -> "D"
        CalculatorKey.SIN -> "E"
        CalculatorKey.COS -> "F"
        CalculatorKey.TAN -> "G"
        else -> null
    }

    private fun digitHotkeyFor(key: CalculatorKey): String? = when (key) {
        CalculatorKey.DIGIT_0 -> "0"
        CalculatorKey.DIGIT_1 -> "1"
        CalculatorKey.DIGIT_2 -> "2"
        CalculatorKey.DIGIT_3 -> "3"
        CalculatorKey.DIGIT_4 -> "4"
        CalculatorKey.DIGIT_5 -> "5"
        CalculatorKey.DIGIT_6 -> "6"
        CalculatorKey.DIGIT_7 -> "7"
        CalculatorKey.DIGIT_8 -> "8"
        CalculatorKey.DIGIT_9 -> "9"
        else -> null
    }

    private fun formatWindowValue(value: Double): String = WindowSettingsMemory.text(value)

    companion object {
        /** The pixels that the cursor of ZBox, Zoom In and Zoom Out moves at a time. */
        private const val ZOOM_CURSOR_COLUMNS = 3
        private const val ZOOM_CURSOR_ROWS = 2
    }
}
