package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.nio.file.Path
import net.amathboi.mi84mod.client.calculator.ui.ScreenMode
import net.fabricmc.loader.api.FabricLoader

/** The rows of MODE, in the order of the LCD. The [category] is also the name in the file. */
enum class ModeRow(val category: String, val options: List<String>, internal val defaultOption: String) {
    MATH_DISPLAY("Math Display", MathDisplay.entries.map(MathDisplay::label), MathDisplay.MATHPRINT.label),
    NUMBER_DISPLAY("Number Display", listOf("Normal", "Sci", "Eng"), "Normal"),
    DECIMAL_DISPLAY("Decimal Display", listOf("Float") + (0..9).map(Int::toString), "Float"),
    // Keep the mod's existing radian behavior until the player deliberately chooses Degree.
    ANGLE_UNIT("Angle Unit", listOf("Degree", "Radian"), "Radian"),
    GRAPH_TYPE("Graph Type", GraphType.entries.map(GraphType::label), GraphType.FUNCTION.label),
    GRAPHING_ORDER("Graphing Order", listOf("Sequential", "Simul"), "Sequential"),
    COMPLEX_FORMAT("Complex Number Format", listOf("Real", "a+bi", "re^(θi)"), "Real"),
    SCREEN("Screen", ScreenMode.entries.map(ScreenMode::label), ScreenMode.FULL.label),
    FRACTION_TYPE("Fraction Type", listOf("n/d", "Un/d"), "n/d"),
    ANSWERS("Answers", listOf("Auto", "Dec"), "Auto"),

    /** r and r² with a regression. */
    STAT_DIAGNOSTICS("Stat Diagnostics", listOf("Off", "On"), "Off"),

    /** A form for a STAT CALC command. */
    STAT_WIZARDS("Stat Wizards", listOf("On", "Off"), "On");

    /** Rows that older versions do not have, which would drop them from their file, are kept by the store of what they choose. */
    internal val keptElsewhere: Boolean get() = this == MATH_DISPLAY || this == GRAPH_TYPE || this == SCREEN
}

/** What a command does to MODE. */
data class ModeChoice(val row: ModeRow, val option: String)

/** Persistent calculator mode choices and the selection used by the Mode LCD view. */
object ModeSettingsMemory {
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_mode_settings.txt")

    private val rows = ModeRow.entries
    private val selectedOptions = rows.map { it.options.indexOf(it.defaultOption) }.toMutableList()

    var selectedCategoryIndex = 0
        private set

    init {
        load()
    }

    fun size(): Int = rows.size

    fun category(index: Int): String = rows[index].category

    fun options(index: Int): List<String> = rows[index].options

    fun selectedOptionIndex(index: Int): Int = when (rows[index]) {
        ModeRow.MATH_DISPLAY -> ScreenSettingsMemory.mathDisplay.ordinal
        ModeRow.GRAPH_TYPE -> GraphTypeMemory.type.ordinal
        ModeRow.SCREEN -> ScreenSettingsMemory.mode.ordinal
        else -> selectedOptions[index]
    }

    fun selectedOption(row: ModeRow): String = row.options[selectedOptionIndex(row.ordinal)]

    /** Left and Right pass over an option that is not available, which is shown all the same. */
    fun isAvailable(index: Int, option: Int): Boolean = rows[index] != ModeRow.GRAPH_TYPE || GraphType.entries[option].available

    /** Chooses one of the [ModeRow.options] of [row], also for a command. */
    fun select(row: ModeRow, option: String) {
        val chosen = row.options.indexOf(option)
        require(chosen >= 0)
        when (row) {
            ModeRow.MATH_DISPLAY -> ScreenSettingsMemory.select(MathDisplay.entries[chosen])
            ModeRow.GRAPH_TYPE -> GraphTypeMemory.select(GraphType.entries[chosen])
            ModeRow.SCREEN -> ScreenSettingsMemory.select(ScreenMode.entries[chosen])
            else -> {
                selectedOptions[row.ordinal] = chosen
                save()
            }
        }
    }

    fun selectPreviousCategory() {
        selectedCategoryIndex = (selectedCategoryIndex - 1).coerceAtLeast(0)
    }

    fun selectNextCategory() {
        selectedCategoryIndex = (selectedCategoryIndex + 1).coerceAtMost(rows.lastIndex)
    }

    fun selectPreviousOption() = moveOption(-1)

    fun selectNextOption() = moveOption(1)

    fun usesDegrees(): Boolean = selectedOption(ModeRow.ANGLE_UNIT) == "Degree"

    fun complexFormat(): ComplexFormat = when (selectedOption(ModeRow.COMPLEX_FORMAT)) {
        "a+bi" -> ComplexFormat.RECTANGULAR
        "re^(θi)" -> ComplexFormat.POLAR
        else -> ComplexFormat.REAL
    }

    fun fractionForm(): FractionForm =
        if (selectedOption(ModeRow.FRACTION_TYPE) == "Un/d") FractionForm.MIXED else FractionForm.IMPROPER

    /** Answers Auto shows a fraction when one was entered; Dec never does. */
    fun automaticFractions(): Boolean = selectedOption(ModeRow.ANSWERS) == "Auto"

    /** Whether every curve of the graph appears at the same time, and not one after the other. */
    fun graphsTogether(): Boolean = selectedOption(ModeRow.GRAPHING_ORDER) == "Simul"

    /** For the two STAT rows. */
    fun isOn(row: ModeRow): Boolean = selectedOption(row) == "On"

    /** Values shown in the always-visible LCD mode indicator, in display order. */
    fun indicatorValues(): List<String> = listOf(
        selectedOption(ModeRow.NUMBER_DISPLAY),
        fixedDecimals()?.let { "FIX$it" } ?: selectedOption(ModeRow.DECIMAL_DISPLAY),
        selectedOption(ModeRow.ANSWERS),
        selectedOption(ModeRow.COMPLEX_FORMAT),
        selectedOption(ModeRow.ANGLE_UNIT)
    )

    /**
     * Text for [value] under Number Display and Decimal Display. The value itself is never changed;
     * [digits] is smaller only for narrow table cells.
     */
    fun formatNumber(value: BigDecimal, digits: Int = CalculatorNumberFormat.RESULT_DIGITS): String =
        CalculatorNumberFormat.format(
            value,
            numberNotation(),
            fixedDecimals(),
            digits
        )

    fun numberNotation(): NumberNotation = when (selectedOption(ModeRow.NUMBER_DISPLAY)) {
        "Sci" -> NumberNotation.SCIENTIFIC
        "Eng" -> NumberNotation.ENGINEERING
        else -> NumberNotation.NORMAL
    }

    private fun moveOption(direction: Int) {
        val row = rows[selectedCategoryIndex]
        generateSequence(selectedOptionIndex(row.ordinal) + direction) { it + direction }.takeWhile { it in row.options.indices }
            .firstOrNull { isAvailable(row.ordinal, it) }?.let { select(row, row.options[it]) }
    }

    /** Decimal places chosen by 0-9, or null for Float. */
    fun fixedDecimals(): Int? = selectedOption(ModeRow.DECIMAL_DISPLAY).toIntOrNull()

    private fun load() {
        CalculatorPersistence.load(memoryFile) { savedLines ->
            savedLines.forEach { line ->
                val parts = line.split('\t', limit = 2)
                if (parts.size != 2) return@forEach
                val row = rows.firstOrNull { it.category == parts[0] && !it.keptElsewhere } ?: return@forEach
                val option = row.options.indexOf(parts[1])
                if (option >= 0) selectedOptions[row.ordinal] = option
            }
        }
    }

    private fun save() {
        CalculatorPersistence.save(memoryFile) {
            rows.filterNot(ModeRow::keptElsewhere).map { row -> "${row.category}\t${selectedOption(row)}" }
        }
    }
}
