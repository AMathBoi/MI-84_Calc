package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader

enum class TableEntryMode(val displayName: String) {
    AUTO("Auto"),
    ASK("Ask")
}

/** Persistent settings used by TABLE to choose and evaluate its X and Y values. */
object TableSettingsMemory {
    private const val MAX_VALUE_LENGTH = 16
    private const val TBL_START_INDEX = 0
    private const val DELTA_TBL_INDEX = 1
    private const val INDEPENDENT_INDEX = 2
    private const val DEPENDENT_INDEX = 3

    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_table_settings.txt")
    private val labels = listOf("TblStart", "ΔTbl", "Indpnt", "Depend")
    private val values = mutableListOf("0", "1")
    private val cursors = MutableList(values.size) { index -> values[index].length }

    /** The last texts that were numbers, which an emptied row goes back to. */
    private val accepted = values.toMutableList()
    private var independentMode = TableEntryMode.AUTO
    private var dependentMode = TableEntryMode.AUTO

    var selectedIndex = 0
        private set

    /** Whether the selected row still shows its value as it was found, which the first text typed replaces. */
    private var untouched = false

    init {
        load()
        values.indices.forEach(::accept)
    }

    fun size(): Int = labels.size

    fun label(index: Int): String = labels[index]

    fun isValueSelected(): Boolean = selectedIndex <= DELTA_TBL_INDEX

    fun value(index: Int): String = values[index]

    fun cursor(index: Int): Int = cursors[index]

    fun tblStart(): String = values[TBL_START_INDEX]

    fun deltaTbl(): String = values[DELTA_TBL_INDEX]

    fun independentMode(): TableEntryMode = independentMode

    fun dependentMode(): TableEntryMode = dependentMode

    fun mode(index: Int): TableEntryMode = when (index) {
        INDEPENDENT_INDEX -> independentMode
        DEPENDENT_INDEX -> dependentMode
        else -> error("Table row $index does not contain an Auto/Ask choice")
    }

    fun selectPrevious() = select(selectedIndex - 1)

    fun selectNext() = select(selectedIndex + 1)

    /**
     * Turns what was typed in the selected row into its number, as leaving the row does, or returns why it is none.
     * An emptied row gets its last value back. Text of an older version stays as it is until it is edited.
     */
    fun finishRow(): CalculatorEvaluation.Failure? = if (isValueSelected()) finish(selectedIndex) else null

    private fun finish(index: Int): CalculatorEvaluation.Failure? {
        val text = values[index]
        if (text == accepted[index]) return null
        values[index] = if (text.isBlank()) accepted[index] else try {
            CalculatorNumberFormat.entryText(number(text), MAX_VALUE_LENGTH)
        } catch (located: LocatedFailure) {
            return located.failure
        }
        accept(index)
        save()
        return null
    }

    private fun number(text: String): BigDecimal = CalculatorDisplayMemory.storeEntry(text) { value ->
        (value as? CalculatorScalarValue)?.realOrNull() ?: throw LocatedFailure(
            CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, CalculatorErrorLocation.Entry(text.length))
        )
    }

    private fun accept(index: Int) {
        if (values[index].isNotBlank()) accepted[index] = values[index]
        cursors[index] = values[index].length
    }

    /**
     * Why TABLE cannot count its X values, after selecting the row to correct, or null. With Ask they are typed and
     * neither value is needed.
     */
    fun problem(): CalculatorEvaluation.Failure? {
        values.indices.forEach { index ->
            val failure = finish(index) ?: when (CalculatorDisplayMemory.evaluateRealForListEntry(values[index])?.signum()) {
                null -> try {
                    number(values[index])
                    null
                } catch (located: LocatedFailure) {
                    located.failure
                }
                0 -> CalculatorEvaluation.Failure(CalculatorError.DOMAIN, CalculatorErrorLocation.Entry(0)).takeIf { index == DELTA_TBL_INDEX }
                else -> null
            }
            if (failure != null && independentMode == TableEntryMode.AUTO) return failure.also { select(index) }
        }
        return null
    }

    /** Puts the cursor of the selected row where an error was found. */
    fun goTo(location: CalculatorErrorLocation) {
        untouched = false
        if (isValueSelected()) {
            cursors[selectedIndex] = ((location as? CalculatorErrorLocation.Entry)?.position ?: Int.MAX_VALUE)
                .coerceAtMost(values[selectedIndex].length)
        }
    }

    /** The screen was opened or a row selected, so the cursor is on the first character of its value. */
    fun showRow() {
        untouched = true
        if (isValueSelected()) cursors[selectedIndex] = 0
    }

    /** Keys that edit the value go on from its start; typing begins another one. */
    private fun edit() {
        untouched = false
    }

    fun moveLeft() {
        if (isValueSelected()) moveCursorLeft() else selectMode(TableEntryMode.AUTO)
    }

    fun moveRight() {
        if (isValueSelected()) moveCursorRight() else selectMode(TableEntryMode.ASK)
    }

    fun moveCursorToEdge(end: Boolean) {
        if (!isValueSelected()) return
        edit()
        cursors[selectedIndex] = if (end) values[selectedIndex].length else 0
    }

    fun append(entry: String, insertMode: Boolean = false) {
        if (isValueSelected()) take(LineEditor.PLAIN.typed(line, entry, insertMode))
    }

    fun appendDigit(digit: Char, insertMode: Boolean = false) {
        require(digit.isDigit())
        if (isValueSelected()) append(ExpressionEditingTokens.digitEntryText(line.text, line.cursor, digit), insertMode)
    }

    /** The sign of what is typed next. */
    fun appendSign(insertMode: Boolean = false) {
        if (isValueSelected()) take(LineEditor.PLAIN.signed(line, insertMode))
    }

    /** What the next key edits: nothing yet while the row still shows a value that typing replaces. */
    private val line: ExpressionEditingTokens.TextEdit
        get() = if (untouched) ExpressionEditingTokens.TextEdit("", 0) else ExpressionEditingTokens.TextEdit(values[selectedIndex], cursors[selectedIndex])

    private fun take(changed: ExpressionEditingTokens.TextEdit) {
        if (changed.text != line.text && !EntryCapacity.takes(changed.text, MAX_VALUE_LENGTH)) return
        untouched = false
        show(changed)
    }

    private fun show(changed: ExpressionEditingTokens.TextEdit) {
        val same = changed.text == values[selectedIndex]
        values[selectedIndex] = changed.text
        cursors[selectedIndex] = changed.cursor
        if (!same) save()
    }

    fun deleteAtCursor() {
        if (!isValueSelected()) return
        edit()
        show(LineEditor.PLAIN.delete(line))
    }

    fun backspaceAtCursor() {
        if (!isValueSelected()) return
        if (untouched) cursors[selectedIndex] = values[selectedIndex].length
        edit()
        show(LineEditor.PLAIN.backspace(line))
    }

    fun clearSelected() {
        if (!isValueSelected()) return
        values[selectedIndex] = ""
        cursors[selectedIndex] = 0
        save()
    }

    /** Replaces all settings together; used by tests and future table presets. */
    fun restore(
        tblStart: String,
        deltaTbl: String,
        independent: TableEntryMode,
        dependent: TableEntryMode
    ) {
        values[TBL_START_INDEX] = tblStart.take(MAX_VALUE_LENGTH)
        values[DELTA_TBL_INDEX] = deltaTbl.take(MAX_VALUE_LENGTH)
        values.indices.forEach(::accept)
        independentMode = independent
        dependentMode = dependent
        save()
    }

    private fun moveCursorLeft() {
        edit()
        val cursor = cursors[selectedIndex]
        if (cursor > 0) cursors[selectedIndex] = cursor - 1
    }

    private fun moveCursorRight() {
        edit()
        val cursor = cursors[selectedIndex]
        if (cursor < values[selectedIndex].length) cursors[selectedIndex] = cursor + 1
    }

    private fun selectMode(mode: TableEntryMode) {
        when (selectedIndex) {
            INDEPENDENT_INDEX -> independentMode = mode
            DEPENDENT_INDEX -> dependentMode = mode
            else -> return
        }
        save()
    }

    private fun select(index: Int) {
        selectedIndex = index.coerceIn(labels.indices)
        showRow()
    }

    private fun load() {
        CalculatorPersistence.load(memoryFile) { savedLines ->
            savedLines.forEach { line ->
                val parts = line.split('\t', limit = 2)
                if (parts.size != 2) return@forEach
                when (parts[0]) {
                    "TblStart" -> values[TBL_START_INDEX] = parts[1].take(MAX_VALUE_LENGTH)
                    "ΔTbl" -> values[DELTA_TBL_INDEX] = parts[1].take(MAX_VALUE_LENGTH)
                    "Indpnt" -> parseMode(parts[1])?.let { independentMode = it }
                    "Depend" -> parseMode(parts[1])?.let { dependentMode = it }
                }
            }
        }
    }

    private fun parseMode(value: String): TableEntryMode? =
        TableEntryMode.entries.firstOrNull { it.displayName == value }

    private fun save() {
        CalculatorPersistence.save(memoryFile) {
            listOf(
                "TblStart\t${values[TBL_START_INDEX]}",
                "ΔTbl\t${values[DELTA_TBL_INDEX]}",
                "Indpnt\t${independentMode.displayName}",
                "Depend\t${dependentMode.displayName}"
            )
        }
    }
}
