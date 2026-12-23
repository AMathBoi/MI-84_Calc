package net.amathboi.mi84mod.client.calculator

import net.fabricmc.loader.api.FabricLoader
import kotlin.math.abs
import java.nio.file.Path

/**
 * Persistent graph-window settings. The nine that every graph type shares have a file of their own, which every version
 * reads. The range of another type's variable is kept in [GraphTypeMemory].
 */
object WindowSettingsMemory {
    internal const val MAX_VALUE_LENGTH = 16
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_window_settings.txt")
    private val labels = CalculatorWindowVariable.entries.map(CalculatorWindowVariable::storage)
    private val defaults = listOf("-10", "10", "1", "-10", "10", "1", "1", DEFAULT_STEP, DEFAULT_STEP, "0", "6.283185307", "0.13089969389957", "0", "6.283185307", "0.13089969389957")
    private val values = defaults.toMutableList()
    private val cursors = MutableList(labels.size) { 0 }

    /** The settings on the screen, in their order. */
    val rows: List<Int>
        get() {
            val range = GraphTypeMemory.type.range.map(CalculatorWindowVariable::ordinal)
            return if (range.isEmpty()) (0..<SHARED).toList() else range + (0..CalculatorWindowVariable.Y_SCALE.ordinal)
        }

    /** The graph type that [selectedIndex] was chosen in. */
    private var selectedIn = GraphType.FUNCTION

    /** The selected one of [rows], which is the first after a change of the graph type. */
    var selectedIndex = 0
        get() = if (selectedIn == GraphTypeMemory.type) field else rows.first()
        private set(value) {
            field = value
            selectedIn = GraphTypeMemory.type
        }

    /** Whether the selected row still shows its value as it was found, which the first text typed replaces. */
    var untouched = false
        private set

    /** Whether ΔX was typed and [fitSteps] still has to move Xmax for it. */
    private var deltaTyped = false

    init {
        load()
        // Bounds with names in them wait for the first graph, because the other stores may not be loaded yet.
        if (values.take(2).all { it.toDoubleOrNull() != null }) fitSteps()
        values.indices.forEach { cursors[it] = values[it].length }
    }

    /** How many settings every graph type shares. */
    fun size(): Int = SHARED

    fun label(index: Int): String = labels[index]

    fun value(index: Int): String = values[index]

    fun cursor(index: Int): Int = cursors[index]

    /** Returns an immutable copy of the shared fields, suitable for Zoom Previous and Zoom Memory. */
    fun snapshot(): List<String> = values.take(SHARED)

    /** Replaces every shared field as one saved operation. */
    fun restore(snapshot: List<String>) {
        if (snapshot.size < SHARED) return
        repeat(SHARED) { set(it, snapshot[it]) }
        save(0)
        deltaTyped = false
    }

    /** How far TRACE goes along X at a time, or null while the field is no number. */
    fun traceStep(): Double? {
        fitSteps()
        return number(CalculatorWindowVariable.TRACE_STEP)
    }

    /**
     * Keeps ΔX the width of a pixel of the graph. After a change of X or of the graph's place, ΔX follows and TraceStep
     * with it. A ΔX that was typed moves Xmax instead. A TraceStep that was typed stays as long as the pixels do.
     */
    fun fitSteps() {
        val columns = ScreenSettingsMemory.graph.columns
        val xMin = number(CalculatorWindowVariable.X_MIN) ?: return
        val delta = number(CalculatorWindowVariable.DELTA_X)
        if (deltaTyped && delta != null && delta > 0.0) {
            val xMax = xMin + delta * columns
            if (!xMax.isFinite() || abs(xMax) > MAX_ABSOLUTE_BOUND || xMax - xMin < MINIMUM_BOUND_SPAN) return
            deltaTyped = false
            set(CalculatorWindowVariable.X_MAX.ordinal, text(xMax))
            set(CalculatorWindowVariable.TRACE_STEP.ordinal, value(CalculatorWindowVariable.DELTA_X.ordinal))
            save(0)
            return
        }
        val span = (number(CalculatorWindowVariable.X_MAX) ?: return) - xMin
        if (!span.isFinite() || span < MINIMUM_BOUND_SPAN) return
        deltaTyped = false
        if (delta != null && abs(delta * columns - span) <= span * STEP_TOLERANCE) return
        // Up to 0.4 ΔX was never calculated, so a TraceStep that differs from its first value there is the user's own.
        val ownTraceStep = value(CalculatorWindowVariable.DELTA_X.ordinal) == OLD_DELTA_X &&
            value(CalculatorWindowVariable.TRACE_STEP.ordinal) != OLD_TRACE_STEP
        val step = text(span / columns)
        set(CalculatorWindowVariable.DELTA_X.ordinal, step)
        if (!ownTraceStep) set(CalculatorWindowVariable.TRACE_STEP.ordinal, step)
        save(0)
    }

    private fun number(field: CalculatorWindowVariable): Double? =
        value(field.ordinal).let { it.toDoubleOrNull() ?: CalculatorDisplayMemory.evaluateForWindow(it) }

    /** [value] as a field shows it. */
    fun text(value: Double): String = CalculatorNumberFormat.entryText(value.toBigDecimal(), MAX_VALUE_LENGTH, WINDOW_DIGITS)

    /** The range of the variable of the graph type in use, which is empty in FUNCTION. */
    fun range(): List<String> = GraphTypeMemory.type.range.map { values[it.ordinal] }

    fun setRange(range: List<String>) {
        val fields = GraphTypeMemory.type.range
        if (fields.isEmpty() || range.size != fields.size) return
        fields.zip(range).forEach { (field, value) -> set(field.ordinal, value) }
        save(fields.first().ordinal)
    }

    /** Once around in the MODE angle unit, as ZStandard sets it. */
    fun setStandardRange() =
        setRange(if (ModeSettingsMemory.usesDegrees()) listOf("0", "360", "7.5") else GraphTypeMemory.type.range.map { defaults[it.ordinal] })

    private fun set(index: Int, value: String) {
        values[index] = EntryCapacity.clip(value, MAX_VALUE_LENGTH)
        cursors[index] = values[index].length
    }

    /**
     * Replaces the seven plotted-graph fields, which ΔX and TraceStep follow. Invalid,
     * unrepresentable, or excessively large bounds leave the previous window untouched.
     */
    fun setGraphWindow(
        xMin: String,
        xMax: String,
        xScale: String,
        yMin: String,
        yMax: String,
        yScale: String,
        xResolution: String = "1"
    ): Boolean {
        val graphValues = listOf(xMin, xMax, xScale, yMin, yMax, yScale, xResolution)
        if (graphValues.any { !EntryCapacity.fits(it, MAX_VALUE_LENGTH) }) return false

        val numericBounds = listOf(xMin, xMax, yMin, yMax).map { bound ->
            bound.toDoubleOrNull() ?: CalculatorDisplayMemory.evaluateForWindow(bound) ?: return false
        }
        if (!supportsGraphBounds(numericBounds[0], numericBounds[1], numericBounds[2], numericBounds[3])) return false
        val numericXResolution = xResolution.toDoubleOrNull()
            ?: CalculatorDisplayMemory.evaluateForWindow(xResolution)
            ?: return false
        if (!supportsXResolution(numericXResolution)) return false

        graphValues.forEachIndexed { index, value ->
            values[index] = value
            cursors[index] = values[index].length
        }
        save(0)
        deltaTyped = false
        fitSteps()
        return true
    }

    fun supportsGraphBounds(xMin: Double, xMax: Double, yMin: Double, yMax: Double): Boolean {
        val bounds = listOf(xMin, xMax, yMin, yMax)
        return bounds.all { it.isFinite() && abs(it) <= MAX_ABSOLUTE_BOUND } &&
            xMax - xMin >= MINIMUM_BOUND_SPAN &&
            yMax - yMin >= MINIMUM_BOUND_SPAN
    }

    /** TI-84 Xres accepts only exact integers from 1 through 8. */
    fun supportsXResolution(value: Double): Boolean =
        value.isFinite() && value in 1.0..8.0 && value == value.toInt().toDouble()

    fun selectPrevious() = moveSelection(-1)

    fun selectNext() = moveSelection(1)

    /** Goes to [field], which an error or a menu names. */
    fun select(field: CalculatorWindowVariable) {
        if (field.ordinal in rows) selectedIndex = field.ordinal
        showRow()
    }

    /** The screen was opened or a row selected, so the cursor is on the first character of its value. */
    fun showRow() {
        untouched = true
        cursors[selectedIndex] = 0
    }

    /** Keys that edit the value go on from its start; typing begins another one. */
    private fun edit() {
        untouched = false
    }

    fun moveCursorLeft() {
        edit()
        show(LineEditor.LINE.left(line))
    }

    fun moveCursorRight() {
        edit()
        show(LineEditor.LINE.right(line))
    }

    fun moveCursorToEdge(end: Boolean) {
        edit()
        cursors[selectedIndex] = if (end) values[selectedIndex].length else 0
    }

    /** Calculator-style entry inserts or overwrites at the forward cursor. */
    fun append(entry: String, insertMode: Boolean = false) = take(LineEditor.LINE.typed(line, entry, insertMode))

    fun appendDigit(digit: Char, insertMode: Boolean = false) {
        require(digit.isDigit())
        append(ExpressionEditingTokens.digitEntryText(line.text, line.cursor, digit), insertMode)
    }

    /** The sign of what is typed next. */
    fun appendSign(insertMode: Boolean = false) = take(LineEditor.LINE.signed(line, insertMode))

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

    fun replaceTemplate(start: Int, original: String, replacement: String): Boolean {
        val value = values[selectedIndex]
        if (start !in 0..value.length ||
            !value.regionMatches(start, original, 0, original.length)
        ) {
            return false
        }
        val changed = value.replaceRange(start, start + original.length, replacement)
        if (!EntryCapacity.takes(changed, MAX_VALUE_LENGTH)) return false
        values[selectedIndex] = changed
        cursors[selectedIndex] = start + replacement.length
        save()
        return true
    }

    fun deleteAtCursor() {
        edit()
        show(LineEditor.LINE.delete(line))
    }

    fun backspaceAtCursor() {
        if (untouched) cursors[selectedIndex] = values[selectedIndex].length
        edit()
        show(LineEditor.LINE.backspace(line))
    }

    fun clearSelected() {
        val cleared = LineEditor.LINE.cleared(line)
        values[selectedIndex] = cleared.text
        cursors[selectedIndex] = cleared.cursor
        save()
    }

    private fun moveSelection(direction: Int) {
        fitSteps()
        val rows = rows
        selectedIndex = rows[(rows.indexOf(selectedIndex) + direction).coerceIn(rows.indices)]
        showRow()
    }

    private fun load() {
        CalculatorPersistence.load(memoryFile) { savedLines ->
            savedLines
                .take(SHARED)
                .forEachIndexed { index, savedValue -> values[index] = EntryCapacity.clip(savedValue, MAX_VALUE_LENGTH) }
        }
        for (index in SHARED until values.size) {
            GraphTypeMemory.stored(storedName(index))?.let { values[index] = EntryCapacity.clip(it, MAX_VALUE_LENGTH) }
        }
    }

    /** Saves the field in [index] where it belongs, with the others there. */
    private fun save(index: Int = selectedIndex) {
        if (index == CalculatorWindowVariable.DELTA_X.ordinal) deltaTyped = true
        if (index < SHARED) CalculatorPersistence.save(memoryFile) { values.take(SHARED) }
        else GraphTypeMemory.store((SHARED until values.size).associate { storedName(it) to values[it] })
    }

    private fun storedName(index: Int): String = CalculatorWindowVariable.entries[index].display

    private const val SHARED = 9

    /** A pixel of the graph in the first window. */
    private const val DEFAULT_STEP = "0.144927536232"
    private const val OLD_DELTA_X = "5/66"
    private const val OLD_TRACE_STEP = "5/33"
    private const val STEP_TOLERANCE = 1.0e-6
    private const val WINDOW_DIGITS = 12

    private const val MAX_ABSOLUTE_BOUND = 1.0e12
    private const val MINIMUM_BOUND_SPAN = 1.0e-12
}
