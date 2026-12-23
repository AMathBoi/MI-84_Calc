package net.amathboi.mi84mod.client.calculator.controller

import java.math.BigDecimal
import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorNumberFormat
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.EntryCapacity
import net.amathboi.mi84mod.client.calculator.ExpressionEditingTokens
import net.amathboi.mi84mod.client.calculator.LineEditor
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.GraphCurves
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.NumberNotation
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.TableEntryMode
import net.amathboi.mi84mod.client.calculator.TableSettingsMemory
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.ui.TableViewState

/** Input and graph-backed cell values for the approved TABLE view. */
object TableViewController {
    private const val MAX_AUTO_ROW_INDEX = 9_999

    private val layout get() = ScreenSettingsMemory.mode.table

    /** Shows a table again, whose place on the LCD may be another by now. */
    fun show(state: TableViewState) = normalizeSelection(state)

    fun open(state: TableViewState) {
        // Asked dependent cells describe a specific visit and may depend on settings, variables,
        // Ans, or Y= expressions changed in another view.
        state.requestedDependentCells.clear()
        // Its column may belong to another function by now.
        if (state.headerSelected) leaveHeader(state)
        normalizeSelection(state)
    }

    fun handle(command: CalculatorCommand, state: TableViewState, insertMode: Boolean = false) {
        normalizeSelection(state)
        if (editingHeader(state) && !state.headerEntryLocked &&
            command !in setOf(
                CalculatorCommand.Left,
                CalculatorCommand.Right,
                CalculatorCommand.Up,
                CalculatorCommand.Down,
                CalculatorCommand.Enter,
                CalculatorCommand.Clear
            )
        ) return
        if (editingHeader(state) && state.headerEntryLocked) {
            handleLockedHeaderEntry(command, state, insertMode)
            return
        }

        when (command) {
            CalculatorCommand.Left -> moveColumn(state, -1)
            CalculatorCommand.Right -> moveColumn(state, 1)
            CalculatorCommand.Up -> moveRow(state, -1)
            CalculatorCommand.Down -> moveRow(state, 1)
            CalculatorCommand.Enter -> activateSelectedCell(state)
            CalculatorCommand.Clear -> {
                if (editingHeader(state)) state.headerEntryLocked = true
                setEntry(state, "")
            }
            is CalculatorCommand.Digit -> appendAskedX(
                state,
                ExpressionEditingTokens.digitEntryText(state.entry, state.entry.length, command.value)
            )
            is CalculatorCommand.Operator -> appendAskedX(state, command.value.toString())
            is CalculatorCommand.Function -> appendAskedX(state, "${command.name}(")
            is CalculatorCommand.InsertVariable ->
                appendAskedX(state, command.variable.symbol.toString())
            CalculatorCommand.Decimal -> appendAskedX(state, ".")
            CalculatorCommand.OpenParenthesis -> appendAskedX(state, "(")
            CalculatorCommand.CloseParenthesis -> appendAskedX(state, ")")
            CalculatorCommand.Comma -> appendAskedX(state, ",")
            CalculatorCommand.Variable -> appendAskedX(state, "X")
            CalculatorCommand.Square -> appendAskedX(state, CalculatorSymbol.SQUARED.storage)
            CalculatorCommand.Reciprocal -> appendAskedX(state, CalculatorSymbol.RECIPROCAL.storage)
            CalculatorCommand.Negative -> appendAskedX(state, LineEditor.PLAIN.signAfter(state.entry))
            CalculatorCommand.Delete -> if (editingAskedX(state)) {
                if (state.entry.isEmpty()) removeAskedRow(state) else setEntry(state, state.entry.dropLast(1))
            }
            CalculatorCommand.Backspace -> if (editingAskedX(state) && state.entry.isNotEmpty()) {
                val edit = ExpressionEditingTokens.backwardDelete(state.entry, state.entry.length, calculus = false)
                setEntry(state, edit.text)
            }
            else -> realEntryText(command)?.let { appendAskedX(state, it) }
        }
    }

    /** Packed columns: null is X or T, non-null values are the rows of the curves in use. */
    fun columns(): List<Int?> = listOf(null) + YEqualsMemory.used().flatMap(YEqualsMemory::rowsOf)

    /** X is fixed in slot zero; the remaining visible slots scroll through packed Y columns. */
    fun columnIndexAtVisiblePosition(state: TableViewState, visiblePosition: Int): Int? {
        if (visiblePosition !in 0 until layout.columns) return null
        val columnIndex = if (visiblePosition == 0) {
            0
        } else {
            state.firstVisibleColumnIndex + visiblePosition - 1
        }
        return columnIndex.takeIf { it in columns().indices }
    }

    fun selectedFunctionIndex(state: TableViewState): Int? =
        columns().getOrNull(state.selectedColumnIndex)

    fun editingHeader(state: TableViewState): Boolean = state.headerSelected

    fun editingAskedX(state: TableViewState): Boolean =
        !editingHeader(state) &&
            state.selectedColumnIndex == 0 &&
            TableSettingsMemory.independentMode() == TableEntryMode.ASK

    fun xValueAt(state: TableViewState, row: Int): BigDecimal? {
        return if (TableSettingsMemory.independentMode() == TableEntryMode.ASK) {
            if (row < 0) return null
            state.askedXValues.getOrNull(row)
        } else {
            val start = CalculatorDisplayMemory.evaluateRealForListEntry(TableSettingsMemory.tblStart())
                ?: return null
            val delta = CalculatorDisplayMemory.evaluateRealForListEntry(TableSettingsMemory.deltaTbl())
                ?: return null
            start.add(delta.multiply(BigDecimal.valueOf(row.toLong())))
        }
    }

    /** Cell text with as many digits as [fits]; the whole value is on the bottom line. */
    fun xCellText(state: TableViewState, row: Int, fits: (String) -> Boolean = { true }): String {
        val value = xValueAt(state, row)
        if (value != null) return cellText(value, fits)
        return if (TableSettingsMemory.independentMode() == TableEntryMode.ASK &&
            row == state.askedXValues.size
        ) "_" else ""
    }

    fun yCellText(
        state: TableViewState,
        functionIndex: Int,
        row: Int,
        fits: (String) -> Boolean = { true }
    ): String = yText(state, functionIndex, row) { cellText(it, fits) }

    /** In the notation of MODE or, in a column too narrow for it, in another one. No part of an exponent goes missing unseen. */
    fun cellText(value: BigDecimal, fits: (String) -> Boolean): String {
        val notations = listOf(ModeSettingsMemory.numberNotation(), NumberNotation.NORMAL, NumberNotation.SCIENTIFIC)
        val texts = notations.map { notation ->
            CalculatorNumberFormat.fitting(fits) { digits ->
                CalculatorNumberFormat.format(value, notation, ModeSettingsMemory.fixedDecimals(), digits)
            }
        }
        return texts.firstOrNull(fits) ?: "${texts.last().substringBefore('E')}E..."
    }

    /** The bottom line shows the value itself, so the display modes do not apply. */
    private fun fullText(value: BigDecimal): String =
        CalculatorNumberFormat.format(value, digits = CalculatorNumberFormat.FULL_DIGITS)

    private fun yText(state: TableViewState, functionIndex: Int, row: Int, text: (BigDecimal) -> String): String {
        val x = xValueAt(state, row)?.toDouble() ?: return ""
        if (TableSettingsMemory.dependentMode() == TableEntryMode.ASK &&
            functionIndex to row !in state.requestedDependentCells
        ) return ""
        if (!x.isFinite()) return "ERR"
        // One read, so that a value finished meanwhile is not taken for an undefined one.
        val reading = GraphCurves.read(functionIndex, x)
        val value = reading.value?.takeIf(Double::isFinite)
        return when {
            value != null -> text(BigDecimal.valueOf(value))
            reading.pending -> ""
            else -> "ERR"
        }
    }

    fun bottomPrefix(state: TableViewState): String =
        (selectedFunctionIndex(state)?.let(YEqualsMemory::name) ?: GraphTypeMemory.type.variable.storage) + "="

    fun bottomValue(state: TableViewState): String {
        if (editingHeader(state) || editingAskedX(state)) return state.entry
        val functionIndex = selectedFunctionIndex(state)
        return if (functionIndex == null) {
            xValueAt(state, state.selectedRowIndex)?.let(::fullText).orEmpty()
        } else {
            yText(state, functionIndex, state.selectedRowIndex, ::fullText)
        }
    }

    private fun moveColumn(state: TableViewState, delta: Int) {
        val availableColumns = columns()
        val minimum = if (editingHeader(state)) 1 else 0
        if (availableColumns.lastIndex < minimum) return
        state.selectedColumnIndex =
            (state.selectedColumnIndex + delta).coerceIn(minimum, availableColumns.lastIndex)
        val visibleYColumns = layout.columns - 1
        val maximumFirstVisible = (availableColumns.size - visibleYColumns).coerceAtLeast(1)
        state.firstVisibleColumnIndex = when {
            state.selectedColumnIndex == 0 -> state.firstVisibleColumnIndex
            state.selectedColumnIndex < state.firstVisibleColumnIndex -> state.selectedColumnIndex
            state.selectedColumnIndex >= state.firstVisibleColumnIndex + visibleYColumns ->
                state.selectedColumnIndex - visibleYColumns + 1
            else -> state.firstVisibleColumnIndex
        }.coerceIn(1, maximumFirstVisible)
        if (editingHeader(state)) loadHeaderExpression(state)
        clampAskedRowForSelectedColumn(state)
    }

    private fun moveRow(state: TableViewState, delta: Int) {
        if (editingHeader(state)) {
            if (delta > 0) leaveHeader(state)
            return
        }
        if (state.selectedRowIndex == 0 && delta < 0) {
            if (state.selectedColumnIndex > 0) {
                state.headerSelected = true
                loadHeaderExpression(state)
                return
            }
        }
        val maximumRow = if (TableSettingsMemory.independentMode() == TableEntryMode.ASK) {
            if (state.selectedColumnIndex == 0) state.askedXValues.size
            else (state.askedXValues.lastIndex).coerceAtLeast(0)
        } else {
            MAX_AUTO_ROW_INDEX
        }
        val minimumRow = if (TableSettingsMemory.independentMode() == TableEntryMode.AUTO) {
            -MAX_AUTO_ROW_INDEX
        } else {
            0
        }
        state.selectedRowIndex =
            (state.selectedRowIndex + delta).coerceIn(minimumRow, maximumRow)
        scrollToSelectedRow(state)
    }

    private fun scrollToSelectedRow(state: TableViewState) {
        state.firstVisibleRowIndex = when {
            state.selectedRowIndex < state.firstVisibleRowIndex -> state.selectedRowIndex
            state.selectedRowIndex >= state.firstVisibleRowIndex + layout.rows -> state.selectedRowIndex - layout.rows + 1
            else -> state.firstVisibleRowIndex
        }
    }

    private fun activateSelectedCell(state: TableViewState) {
        when {
            editingHeader(state) -> {
                state.headerEntryLocked = true
                state.entryCursor = state.entry.length
            }
            editingAskedX(state) -> commitAskedX(state)
            selectedFunctionIndex(state) != null &&
                TableSettingsMemory.dependentMode() == TableEntryMode.ASK -> {
                val functionIndex = selectedFunctionIndex(state) ?: return
                if (xValueAt(state, state.selectedRowIndex) != null) {
                    state.requestedDependentCells += functionIndex to state.selectedRowIndex
                }
            }
        }
    }

    private fun commitAskedX(state: TableViewState) {
        val value = CalculatorDisplayMemory.storingReals { evaluate -> evaluate(state.entry) } ?: return
        if (state.selectedRowIndex < state.askedXValues.size) state.askedXValues[state.selectedRowIndex] = value
        else state.askedXValues += value
        state.requestedDependentCells.removeAll { (_, row) -> row == state.selectedRowIndex }
        setEntry(state, "")
        moveRow(state, 1)
    }

    /** The rows under it move up, with the values that were asked for in them. */
    private fun removeAskedRow(state: TableViewState) {
        val removed = state.selectedRowIndex
        if (removed !in state.askedXValues.indices) return
        state.askedXValues.removeAt(removed)
        val kept = state.requestedDependentCells.filter { (_, row) -> row != removed }
            .map { (function, row) -> function to if (row > removed) row - 1 else row }
        state.requestedDependentCells.clear()
        state.requestedDependentCells += kept
    }

    internal fun appendAskedX(state: TableViewState, text: String) {
        if (!editingAskedX(state) || !EntryCapacity.takes(state.entry + text, EntryCapacity.LINE)) return
        setEntry(state, state.entry + text)
    }

    private fun handleLockedHeaderEntry(
        command: CalculatorCommand,
        state: TableViewState,
        insertMode: Boolean
    ) {
        when (command) {
            CalculatorCommand.Left -> show(state, header(state).left(headerLine(state)))
            CalculatorCommand.Right -> show(state, header(state).right(headerLine(state)))
            CalculatorCommand.Delete -> show(state, header(state).delete(headerLine(state)))
            CalculatorCommand.Backspace -> show(state, header(state).backspace(headerLine(state)))
            CalculatorCommand.Clear -> show(state, header(state).cleared(headerLine(state)))
            CalculatorCommand.Enter -> commitHeaderExpression(state)
            is CalculatorCommand.Digit -> editHeaderAtCursor(
                state,
                ExpressionEditingTokens.digitEntryText(state.entry, state.entryCursor, command.value),
                insertMode
            )
            is CalculatorCommand.Operator -> editHeaderAtCursor(state, command.value.toString(), insertMode)
            is CalculatorCommand.Function -> editHeaderAtCursor(state, "${command.name}(", insertMode)
            is CalculatorCommand.InsertVariable ->
                editHeaderAtCursor(state, command.variable.symbol.toString(), insertMode)
            CalculatorCommand.Decimal -> editHeaderAtCursor(state, ".", insertMode)
            CalculatorCommand.OpenParenthesis -> editHeaderAtCursor(state, "(", insertMode)
            CalculatorCommand.CloseParenthesis -> editHeaderAtCursor(state, ")", insertMode)
            CalculatorCommand.Comma -> editHeaderAtCursor(state, ",", insertMode)
            CalculatorCommand.Variable -> editHeaderAtCursor(state, "X", insertMode)
            CalculatorCommand.Square -> editHeaderAtCursor(state, CalculatorSymbol.SQUARED.storage, insertMode)
            CalculatorCommand.Reciprocal -> editHeaderAtCursor(state, CalculatorSymbol.RECIPROCAL.storage, insertMode)
            CalculatorCommand.Negative -> take(state, header(state).signed(headerLine(state), insertMode))
            else -> realEntryText(command)?.let { editHeaderAtCursor(state, it, insertMode) }
        }
    }

    private fun commitHeaderExpression(state: TableViewState) {
        val functionIndex = selectedFunctionIndex(state) ?: return
        YEqualsMemory.setEquation(functionIndex, state.entry)
        state.requestedDependentCells.removeAll { (index, _) -> index == functionIndex }
        leaveHeader(state)
        normalizeSelection(state)
    }

    /** Back to the first cell under the header, without keeping what was typed there. */
    private fun leaveHeader(state: TableViewState) {
        state.headerSelected = false
        state.headerEntryLocked = false
        setEntry(state, "")
    }

    private fun editHeaderAtCursor(state: TableViewState, entry: String, insertMode: Boolean) =
        take(state, header(state).typed(headerLine(state), entry, insertMode))

    private fun headerLine(state: TableViewState) = ExpressionEditingTokens.TextEdit(state.entry, state.entryCursor)

    private fun take(state: TableViewState, changed: ExpressionEditingTokens.TextEdit) {
        if (changed.text == state.entry || EntryCapacity.takes(changed.text, YEqualsMemory.MAXIMUM_LENGTH)) show(state, changed)
    }

    private fun show(state: TableViewState, changed: ExpressionEditingTokens.TextEdit) {
        state.entry = changed.text
        state.entryCursor = changed.cursor
    }

    /**
     * The header is a row of plain text, so its cursor goes through the arguments of nDeriv(, fnInt( and Σ(.
     * A function that is longer than an entry line keeps them whole, so that one key gets past each of them.
     */
    private fun header(state: TableViewState): LineEditor =
        if (state.entry.length > ExpressionField.MAXIMUM_LENGTH) LineEditor.LINE else LineEditor.TEXT_LINE

    private fun loadHeaderExpression(state: TableViewState) {
        val functionIndex = selectedFunctionIndex(state) ?: return
        state.headerEntryLocked = false
        setEntry(state, YEqualsMemory.equation(functionIndex))
    }

    private fun clampAskedRowForSelectedColumn(state: TableViewState) {
        if (TableSettingsMemory.independentMode() != TableEntryMode.ASK ||
            state.selectedColumnIndex == 0 || editingHeader(state)
        ) return
        state.selectedRowIndex = state.selectedRowIndex.coerceAtMost(
            state.askedXValues.lastIndex.coerceAtLeast(0)
        )
    }

    private fun normalizeSelection(state: TableViewState) {
        val availableColumns = columns()
        state.selectedColumnIndex = state.selectedColumnIndex.coerceIn(0, availableColumns.lastIndex)
        if (editingHeader(state) && state.selectedColumnIndex == 0) state.headerSelected = false
        if (!editingHeader(state) &&
            TableSettingsMemory.independentMode() == TableEntryMode.ASK
        ) {
            val maximumRow = if (state.selectedColumnIndex == 0) {
                state.askedXValues.size
            } else {
                state.askedXValues.lastIndex.coerceAtLeast(0)
            }
            state.selectedRowIndex = state.selectedRowIndex.coerceIn(0, maximumRow)
        }
        scrollToSelectedRow(state)
        val visibleYColumns = layout.columns - 1
        val maximumFirstVisible = (availableColumns.size - visibleYColumns).coerceAtLeast(1)
        state.firstVisibleColumnIndex = when {
            state.selectedColumnIndex == 0 -> state.firstVisibleColumnIndex
            state.selectedColumnIndex < state.firstVisibleColumnIndex -> state.selectedColumnIndex
            state.selectedColumnIndex >= state.firstVisibleColumnIndex + visibleYColumns ->
                state.selectedColumnIndex - visibleYColumns + 1
            else -> state.firstVisibleColumnIndex
        }.coerceIn(1, maximumFirstVisible)
    }

    private fun setEntry(state: TableViewState, text: String) {
        state.entry = text
        state.entryCursor = text.length
    }
}
