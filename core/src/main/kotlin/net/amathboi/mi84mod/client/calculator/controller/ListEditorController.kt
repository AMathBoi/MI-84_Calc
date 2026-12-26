package net.amathboi.mi84mod.client.calculator.controller

import java.math.BigDecimal
import net.amathboi.mi84mod.client.calculator.CalculatorListMemory
import net.amathboi.mi84mod.client.calculator.CalculatorListLiteral
import net.amathboi.mi84mod.client.calculator.CalculatorListValue
import net.amathboi.mi84mod.client.calculator.CalculatorScalarValue
import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.EntryCapacity
import net.amathboi.mi84mod.client.calculator.ExpressionEditingTokens
import net.amathboi.mi84mod.client.calculator.LineEditor
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.ui.ListEditorState

/** Input for the approved list table; it deliberately accepts only real numeric cell entries. */
object ListEditorController {
    private const val VISIBLE_COLUMNS = 3
    private const val MAX_NAME_LENGTH = 5

    /**
     * Refreshes a reopened editor, because Home stores, Fill and sorts can change its lists. A stale
     * header literal would otherwise overwrite the new list, and a stale row could pad it with zeros.
     */
    fun open(state: ListEditorState) {
        if (state.creatingNamedList) return
        if (editingHeader(state)) {
            loadHeaderLiteral(state)
            return
        }
        val dimension = CalculatorListMemory.value(selectedName(state))?.dimension ?: 0
        state.selectedRowIndex = state.selectedRowIndex.coerceAtMost(dimension)
        scrollToSelectedRow(state)
    }

    fun handle(command: CalculatorCommand, state: ListEditorState, insertMode: Boolean = false) {
        if (state.creatingNamedList) {
            handleNamedListCreation(command, state)
            return
        }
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
            is CalculatorCommand.Digit -> append(
                state,
                ExpressionEditingTokens.digitEntryText(state.entry, state.entry.length, command.value)
            )
            is CalculatorCommand.Operator -> append(state, command.value.toString())
            is CalculatorCommand.Function -> append(state, "${command.name}(")
            is CalculatorCommand.InsertVariable -> append(state, command.variable.symbol.toString())
            CalculatorCommand.Decimal -> append(state, ".")
            CalculatorCommand.OpenParenthesis -> append(state, "(")
            CalculatorCommand.CloseParenthesis -> append(state, ")")
            CalculatorCommand.OpenListLiteral -> append(state, "{")
            CalculatorCommand.CloseListLiteral -> append(state, "}")
            CalculatorCommand.Comma -> append(state, ",")
            CalculatorCommand.Variable -> append(state, "X")
            CalculatorCommand.Square -> append(state, CalculatorSymbol.SQUARED.storage)
            CalculatorCommand.Reciprocal -> append(state, CalculatorSymbol.RECIPROCAL.storage)
            CalculatorCommand.Negative -> append(state, LineEditor.PLAIN.signAfter(state.entry))
            CalculatorCommand.Delete -> if (state.entry.isNotEmpty()) setEntry(state, state.entry.dropLast(1))
            CalculatorCommand.Backspace -> if (state.entry.isNotEmpty()) {
                val edit = ExpressionEditingTokens.backwardDelete(state.entry, state.entry.length, calculus = false)
                setEntry(state, edit.text)
            }
            CalculatorCommand.Clear -> {
                if (editingHeader(state)) state.headerEntryLocked = true
                setEntry(state, "")
            }
            CalculatorCommand.Enter -> commit(state)
            else -> realEntryText(command)?.let { append(state, it) }
        }
    }

    fun selectedName(state: ListEditorState): String = names(state)[state.selectedListIndex]

    fun valueAt(name: String, row: Int): CalculatorScalarValue? =
        CalculatorListMemory.value(name)?.values?.getOrNull(row)

    fun listLiteral(name: String): String =
        CalculatorListMemory.value(name)?.values.orEmpty().joinToString(separator = ",", prefix = "{", postfix = "}") { value ->
            value.real.toPlainString()
        }

    fun names(state: ListEditorState): List<String> =
        CalculatorListMemory.names().toMutableList().also { names ->
            if (state.creatingNamedList) names.add(state.selectedListIndex, "_")
        }

    fun editingHeader(state: ListEditorState): Boolean = state.selectedRowIndex < 0

    /** Adds [text] at the end of the selected cell's entry. */
    internal fun append(state: ListEditorState, text: String) {
        if (EntryCapacity.takes(state.entry + text, EntryCapacity.LINE)) setEntry(state, state.entry + text)
    }

    private fun moveColumn(state: ListEditorState, delta: Int) {
        state.selectedListIndex = (state.selectedListIndex + delta).coerceIn(0, names(state).lastIndex)
        val selected = state.selectedListIndex
        val maximumFirstVisible = (names(state).size - VISIBLE_COLUMNS).coerceAtLeast(0)
        state.firstVisibleListIndex = when {
            selected < state.firstVisibleListIndex -> selected
            selected >= state.firstVisibleListIndex + VISIBLE_COLUMNS -> selected - VISIBLE_COLUMNS + 1
            else -> state.firstVisibleListIndex
        }.coerceIn(0, maximumFirstVisible)
        if (editingHeader(state)) loadHeaderLiteral(state)
    }

    private fun moveRow(state: ListEditorState, delta: Int) {
        if (editingHeader(state)) {
            if (delta > 0) {
                state.selectedRowIndex = 0
                state.headerEntryLocked = false
                setEntry(state, "")
            }
            return
        }
        if (state.selectedRowIndex == 0 && delta < 0) {
            state.selectedRowIndex = -1
            loadHeaderLiteral(state)
            return
        }
        val dimension = CalculatorListMemory.value(selectedName(state))?.dimension ?: 0
        val lastRow = if (dimension < CalculatorListValue.MAX_LIST_LENGTH) {
            dimension
        } else {
            (dimension - 1).coerceAtLeast(0)
        }
        state.selectedRowIndex = state.selectedRowIndex.coerceIn(0, lastRow)
        state.selectedRowIndex = (state.selectedRowIndex + delta).coerceIn(0, lastRow)
        scrollToSelectedRow(state)
    }

    private fun scrollToSelectedRow(state: ListEditorState) {
        val rows = ScreenSettingsMemory.mode.table.rows
        val selected = state.selectedRowIndex.coerceAtLeast(0)
        state.firstVisibleRowIndex = when {
            selected < state.firstVisibleRowIndex -> selected
            selected >= state.firstVisibleRowIndex + rows -> selected - rows + 1
            else -> state.firstVisibleRowIndex
        }
    }

    private fun commit(state: ListEditorState) {
        if (editingHeader(state)) {
            state.headerEntryLocked = true
            state.entryCursor = state.entry.length
            return
        }
        val name = selectedName(state)
        val current = CalculatorListMemory.value(name)?.values?.toMutableList() ?: return
        if (state.selectedRowIndex !in 0 until CalculatorListValue.MAX_LIST_LENGTH ||
            (state.selectedRowIndex >= current.size &&
                current.size >= CalculatorListValue.MAX_LIST_LENGTH)
        ) return
        val value = CalculatorDisplayMemory.storingReals { evaluate -> evaluate(state.entry) } ?: return
        while (current.size <= state.selectedRowIndex) current += CalculatorScalarValue(BigDecimal.ZERO)
        current[state.selectedRowIndex] = CalculatorScalarValue(value)
        CalculatorListMemory.set(name, CalculatorListValue(current))
        setEntry(state, "")
        moveRow(state, 1)
    }

    private fun commitListLiteral(state: ListEditorState): Boolean {
        val name = selectedName(state)
        if (state.entry.isEmpty()) {
            CalculatorListMemory.clear(name)
            setEntry(state, "")
            return true
        }
        val list = CalculatorDisplayMemory.storingReals { evaluate ->
            runCatching {
                CalculatorListLiteral.parse(state.entry) { element ->
                    CalculatorScalarValue(evaluate(element) ?: error("A real scalar list element is required"))
                }
            }.getOrNull()
        }
        if (list == null) {
            // Keep the stored list intact and return the editor to its previous valid literal.
            setEntry(state, listLiteral(name))
            return false
        }
        CalculatorListMemory.set(name, list)
        setEntry(state, listLiteral(name))
        return true
    }

    private fun handleLockedHeaderEntry(
        command: CalculatorCommand,
        state: ListEditorState,
        insertMode: Boolean
    ) {
        when (command) {
            CalculatorCommand.Left -> state.entryCursor = (state.entryCursor - 1).coerceAtLeast(0)
            CalculatorCommand.Right -> state.entryCursor = (state.entryCursor + 1).coerceAtMost(state.entry.length)
            CalculatorCommand.Delete -> edit(state) { it.delete(entryLine(state)) }
            CalculatorCommand.Backspace -> edit(state) { it.backspace(entryLine(state)) }
            CalculatorCommand.Clear -> setEntry(state, "")
            CalculatorCommand.Enter -> if (commitListLiteral(state)) state.headerEntryLocked = false
            is CalculatorCommand.Digit -> editAtCursor(state, command.value.toString(), insertMode)
            CalculatorCommand.Decimal -> editAtCursor(state, ".", insertMode)
            CalculatorCommand.OpenListLiteral -> editAtCursor(state, "{", insertMode)
            CalculatorCommand.CloseListLiteral -> editAtCursor(state, "}", insertMode)
            CalculatorCommand.Comma -> editAtCursor(state, ",", insertMode)
            is CalculatorCommand.Operator -> if (command.value == '-') editAtCursor(state, "-", insertMode)
            CalculatorCommand.Negative -> edit(state) { it.signed(entryLine(state), insertMode) }
            else -> Unit
        }
    }

    private fun editAtCursor(state: ListEditorState, text: String, insertMode: Boolean) =
        edit(state) { it.typed(entryLine(state), text, insertMode) }

    private fun entryLine(state: ListEditorState) = ExpressionEditingTokens.TextEdit(state.entry, state.entryCursor)

    private fun edit(state: ListEditorState, change: (LineEditor) -> ExpressionEditingTokens.TextEdit) {
        val changed = change(LineEditor.PLAIN)
        // A stored list that is longer can still be corrected.
        if (changed.text.length > state.entry.length && !EntryCapacity.takes(changed.text, EntryCapacity.EXPRESSION)) return
        state.entry = changed.text
        state.entryCursor = changed.cursor
    }

    private fun loadHeaderLiteral(state: ListEditorState) {
        state.headerEntryLocked = false
        setEntry(state, listLiteral(selectedName(state)))
    }

    private fun setEntry(state: ListEditorState, text: String) {
        state.entry = text
        state.entryCursor = text.length
    }

    fun beginNamedListCreation(state: ListEditorState) {
        if (!editingHeader(state) || state.creatingNamedList) return
        state.creatingNamedList = true
        state.pendingListName = ""
        state.headerEntryLocked = false
        setEntry(state, "")
    }

    private fun handleNamedListCreation(command: CalculatorCommand, state: ListEditorState) {
        when (command) {
            is CalculatorCommand.InsertVariable ->
                if (state.pendingListName.length < MAX_NAME_LENGTH) state.pendingListName += command.variable.symbol
                else EntryCapacity.refuse()
            CalculatorCommand.Delete, CalculatorCommand.Backspace -> if (state.pendingListName.isNotEmpty()) {
                state.pendingListName = state.pendingListName.dropLast(1)
            }
            CalculatorCommand.Clear -> {
                state.creatingNamedList = false
                state.pendingListName = ""
            }
            CalculatorCommand.Enter -> {
                val before = CalculatorListMemory.names().getOrNull(state.selectedListIndex)
                if (CalculatorListMemory.createNamed(state.pendingListName, before)) {
                    state.creatingNamedList = false
                    state.pendingListName = ""
                    state.selectedRowIndex = -1
                    loadHeaderLiteral(state)
                }
            }
            else -> Unit
        }
    }
}
