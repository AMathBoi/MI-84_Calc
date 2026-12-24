package net.amathboi.mi84mod.client.calculator

import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Path

/**
 * Persistent graph equations of every graph type and their calculator-style forward edit cursors. A row is known by its
 * [slot][CalculatorEquationName.slot], and a curve by that of its first row, which also has its switch and look. Every
 * screen that shows curves asks here for those of the type in use.
 */
object YEqualsMemory {
    /** Room for the longest regression equation; a line pans with its cursor. */
    const val MAXIMUM_LENGTH = EntryCapacity.EXPRESSION
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_y_equals_memory.txt")

    /** [FunctionSettings.encode]: what the nine lines of [memoryFile] have no place for. */
    private val settingsFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_function_settings.txt")

    private val equations = MutableList(GraphType.equations.size) { "" }
    private val cursors = MutableList(equations.size) { 0 }
    private val settings = MutableList(equations.size, FunctionSettings::default)

    /** The rows of the Y= screen. */
    val rows: IntRange get() = GraphTypeMemory.type.slots

    /** The selected one of [rows], which is the first after a change of the graph type. */
    var selectedIndex = 0
        get() = if (field in rows) field else rows.first
        private set

    init {
        load()
        equations.indices.forEach { cursors[it] = equations[it].length }
    }

    fun equation(index: Int): String = equations[index]

    fun cursor(index: Int): Int = cursors[index]

    /** The name of a row as it is shown and typed. */
    fun name(index: Int): String = GraphType.equations[index].storage

    /** The first row of the curve that [index] belongs to. */
    fun curve(index: Int): Int = GraphType.of(index).let { index - (index - it.slots.first) % it.rowsPerCurve }

    /** All rows of the curve that starts at [curve]. */
    fun rowsOf(curve: Int): IntRange = curve..<curve + GraphType.of(curve).rowsPerCurve

    fun settings(index: Int): FunctionSettings = settings[curve(index)]

    /**
     * The curves that GRAPH, TRACE, ZoomFit and TABLE use, in their order: those that are switched on and have all
     * their equations. An expression can name the others too.
     */
    fun used(): List<Int> = curves().filter(::isUsed)

    /** Every equation with its switch, which together decide what the graph draws and what a name stands for. */
    fun functions(): List<Pair<String, Boolean>> = equations.indices.map { equations[it] to settings(it).on }

    fun isUsed(index: Int): Boolean = settings(index).on && rowsOf(curve(index)).all { equations[it].isNotEmpty() }

    private fun curves(): List<Int> = rows.filter { curve(it) == it }

    fun switch(change: FunctionSwitch) {
        val curves = change.functions?.map { curve(it.slot) } ?: curves()
        curves.groupBy(GraphType::of).forEach { (type, changed) ->
            if (changed.any { settings[it].on != change.on }) {
                changed.forEach { settings[it] = settings[it].copy(on = change.on) }
                saveSettings(type)
            }
        }
    }

    /** Changes the switch or the look of one curve and no equation. */
    fun setSettings(index: Int, changed: FunctionSettings) {
        val curve = curve(index)
        if (settings[curve] == changed) return
        settings[curve] = changed
        saveSettings(GraphType.of(curve))
    }

    /** The cursor goes to another equation or screen. */
    fun leave() {
        cursors[selectedIndex] = LineEditor.EQUATION.away(line).cursor
    }

    fun select(index: Int) {
        if (index != selectedIndex) leave()
        selectedIndex = index.coerceIn(rows)
    }

    /** Selects one equation at [position], or at the start of the token containing it. */
    fun placeCursor(index: Int, position: Int) {
        select(index)
        cursors[selectedIndex] = LineEditor.EQUATION.placed(equations[selectedIndex], position)
    }

    fun selectPrevious() = select(selectedIndex - 1)

    fun selectNext() = select(selectedIndex + 1)

    fun moveCursorLeft() = show(LineEditor.EQUATION.left(line))

    fun moveCursorRight() = show(LineEditor.EQUATION.right(line))

    /** Up (-1) or Down (1) inside a grid. False where that leaves it. */
    fun moveCursorVertically(direction: Int): Boolean = LineEditor.EQUATION.beside(line, direction)?.let(::show) != null

    /** Calculator-style entry inserts or overwrites at the forward cursor. */
    fun append(entry: String, insertMode: Boolean = false) = take(LineEditor.EQUATION.typed(line, entry, insertMode))

    fun appendDigit(digit: Char, insertMode: Boolean = false) {
        require(digit.isDigit())
        append(ExpressionEditingTokens.digitEntryText(line.text, line.cursor, digit), insertMode)
    }

    /** The sign of what is typed next. */
    fun appendSign(insertMode: Boolean = false) = take(LineEditor.EQUATION.signed(line, insertMode))

    private val line: ExpressionEditingTokens.TextEdit
        get() = ExpressionEditingTokens.TextEdit(equations[selectedIndex], cursors[selectedIndex])

    private fun take(changed: ExpressionEditingTokens.TextEdit) {
        if (changed.text == line.text || EntryCapacity.takes(changed.text, MAXIMUM_LENGTH)) show(changed)
    }

    private fun show(changed: ExpressionEditingTokens.TextEdit) {
        val same = changed.text == equations[selectedIndex]
        equations[selectedIndex] = changed.text
        cursors[selectedIndex] = changed.cursor
        if (!same) save()
    }

    fun replaceTemplate(start: Int, original: String, replacement: String): Boolean {
        val expression = equations[selectedIndex]
        if (start !in 0..expression.length ||
            !expression.regionMatches(start, original, 0, original.length)
        ) {
            return false
        }
        val changed = expression.replaceRange(start, start + original.length, replacement)
        if (!EntryCapacity.takes(changed, MAXIMUM_LENGTH)) return false
        equations[selectedIndex] = changed
        cursors[selectedIndex] = start + replacement.length
        save()
        return true
    }

    fun deleteAtCursor() = show(LineEditor.EQUATION.delete(line))

    fun backspaceAtCursor() = show(LineEditor.EQUATION.backspace(line))

    fun clearSelected() {
        if (equations[selectedIndex].isEmpty()) {
            if (rowsOf(curve(selectedIndex)).any { equations[it].isNotEmpty() }) return
            return setSettings(selectedIndex, FunctionSettings.default(curve(selectedIndex)))
        }
        show(LineEditor.EQUATION.cleared(line))
    }

    /** Replaces one complete expression, for a TABLE header or a regression. */
    fun setEquation(index: Int, expression: String) {
        if (index !in equations.indices) return
        equations[index] = EntryCapacity.clip(expression, MAXIMUM_LENGTH)
        cursors[index] = equations[index].length
        save(index)
    }

    private fun load() {
        CalculatorPersistence.load(memoryFile, lenient = true) { savedLines ->
            savedLines
                .take(OLD_FILE_EQUATIONS)
                .forEachIndexed { index, savedEquation ->
                    equations[index] = EntryCapacity.clip(savedEquation, MAXIMUM_LENGTH)
                }
        }
        CalculatorPersistence.load(settingsFile, lenient = true) { savedLines ->
            val (savedSettings, y0) = FunctionSettings.decode(savedLines)
            savedSettings.forEachIndexed(settings::set)
            equations[Y0] = EntryCapacity.clip(y0, MAXIMUM_LENGTH)
        }
        GraphType.entries.filter { it != GraphType.FUNCTION }.flatMap(GraphType::slots).forEach { slot ->
            equations[slot] = EntryCapacity.clip(GraphTypeMemory.stored(name(slot)).orEmpty(), MAXIMUM_LENGTH)
            if (curve(slot) == slot) settings[slot] = FunctionSettings.decode(slot, GraphTypeMemory.stored(lookName(slot)).orEmpty().split('\t'))
        }
    }

    /**
     * Saves the equation in [index] where it belongs and switches the function on, as every change of its text
     * does. Y1 to Y9 stay the nine lines that every version reads.
     */
    private fun save(index: Int = selectedIndex) {
        settings(index).let { if (!it.on) setSettings(index, it.copy(on = true)) }
        when {
            GraphType.of(index) != GraphType.FUNCTION -> GraphTypeMemory.store(mapOf(name(index) to equations[index]))
            index == Y0 -> saveSettings(GraphType.FUNCTION)
            else -> CalculatorPersistence.save(memoryFile) { equations.take(OLD_FILE_EQUATIONS) }
        }
    }

    private fun saveSettings(type: GraphType) {
        if (type != GraphType.FUNCTION) {
            return GraphTypeMemory.store(type.slots.filter { curve(it) == it }.associate { lookName(it) to settings[it].encode() })
        }
        CalculatorPersistence.save(settingsFile) {
            FunctionSettings.encode(settings.slice(GraphType.FUNCTION.slots), equations[Y0])
        }
    }

    /** Where the look of the curve in [slot] is kept beside its equations. */
    private fun lookName(slot: Int): String = "${name(slot)} look"

    private const val OLD_FILE_EQUATIONS = 9
    private const val Y0 = 9
}
