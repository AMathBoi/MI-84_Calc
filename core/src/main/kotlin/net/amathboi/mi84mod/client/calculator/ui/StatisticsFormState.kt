package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorListMemory
import net.amathboi.mi84mod.client.calculator.CalculatorListName
import net.amathboi.mi84mod.client.calculator.CalculatorStatisticsCommand
import net.amathboi.mi84mod.client.calculator.CalculatorTokens
import net.amathboi.mi84mod.client.calculator.CalculatorYFunction
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.SineOptions

/** A box of the form. All commands share the boxes, so what is typed for one is there for the next. */
enum class StatisticsFormField(val label: String, val required: Boolean = false) {
    ITERATIONS("Iterations:"),
    X_LIST("Xlist:", required = true),
    Y_LIST("Ylist:", required = true),
    FREQUENCIES("FreqList:"),
    PERIOD("Period:"),
    EQUATION("Store RegEQ:");

    /** Whether [text] is a name for this box, or the start of one. Period takes any expression, which is read when it is used. */
    fun accepts(text: String): Boolean = when (this) {
        ITERATIONS -> ITERATIONS_TEXT.matches(text)
        PERIOD -> true
        EQUATION -> text.isEmpty() || text == "Y" || isYFunction(text)
        else -> LIST_TEXT.matches(text)
    }

    /** Whether [text] is a whole name, which replaces the one in the box instead of joining it. */
    fun isName(text: String): Boolean = when (this) {
        ITERATIONS, PERIOD -> false
        EQUATION -> isYFunction(text)
        else -> CalculatorListMemory.nameOf(text) != null
    }

    val isList: Boolean get() = this == X_LIST || this == Y_LIST || this == FREQUENCIES

    private fun isYFunction(text: String): Boolean =
        text == CalculatorYFunction.Y0.name ||
            CalculatorTokens.namedVariableNames.startingAt(text, 0)?.let { it.token is CalculatorYFunction && it.text == text } == true

    private companion object {
        val ITERATIONS_TEXT = Regex("[0-9]{0,2}")

        /** A built-in list, or up to five letters with or without the mark of a list name. */
        val LIST_TEXT = Regex("L[1-6]|${CalculatorListMemory.NAME_MARK}?[A-Z]{0,5}")
    }
}

/** The STAT WIZARDS form of a STAT CALC command: one box for each argument, and Calculate under them. */
class StatisticsFormState : WizardForm {
    var command = CalculatorStatisticsCommand.ONE_VARIABLE
        private set

    /** The screen the STAT menu was opened from, where leaving the form returns to. */
    var originView = CalculatorView.HOME
        private set
    private val boxes = mapOf(
        StatisticsFormField.ITERATIONS to ExpressionField(SineOptions.DEFAULT_ITERATIONS.toString()),
        StatisticsFormField.X_LIST to ExpressionField(CalculatorListName.L1.token),
        StatisticsFormField.Y_LIST to ExpressionField(CalculatorListName.L2.token),
        StatisticsFormField.FREQUENCIES to ExpressionField(),
        StatisticsFormField.PERIOD to ExpressionField(),
        StatisticsFormField.EQUATION to ExpressionField()
    )

    val fields: List<StatisticsFormField>
        get() = StatisticsFormField.entries.filter {
            when (it) {
                StatisticsFormField.Y_LIST -> command.lists == 2
                StatisticsFormField.EQUATION -> command.isRegression
                StatisticsFormField.ITERATIONS, StatisticsFormField.PERIOD -> command.takesPeriod
                StatisticsFormField.FREQUENCIES -> !command.takesPeriod
                StatisticsFormField.X_LIST -> true
            }
        }

    /** A row of [fields], or the one after them for Calculate. */
    override var selectedRow = 0
        private set
    override val title: String get() = command.title
    override val action: String get() = "Calculate"
    override val lines: List<WizardLine> get() = fields.map { WizardLine(label(it), box(it)) }
    val selectedField: StatisticsFormField? get() = fields.getOrNull(selectedRow)

    fun open(command: CalculatorStatisticsCommand, originView: CalculatorView) {
        this.command = command
        this.originView = originView
        selectedRow = 0
    }

    fun box(field: StatisticsFormField): ExpressionField = boxes.getValue(field)

    fun label(field: StatisticsFormField): String =
        if (field == StatisticsFormField.X_LIST && command.lists == 1) "List:" else field.label

    fun select(row: Int) {
        selectedLine?.box?.leave()
        selectedRow = row.coerceIn(0, fields.size)
    }

    /** The Home entry that does what the form says, or null after selecting the box that is still missing. */
    fun entry(): String? {
        val missing = fields.indexOfFirst { it.required && box(it).text.isEmpty() }
        if (missing >= 0) {
            select(missing)
            return null
        }
        return command.storage + fields.mapNotNull { field ->
            val text = box(field).text
            // TI takes a list name here without the mark it needs in an expression.
            text.takeIf(String::isNotEmpty)
                ?.let { if (!field.isList || field.isName(it) || it[0] !in 'A'..'Z') it else CalculatorListMemory.NAME_MARK + it }
        }.joinToString(",")
    }
}

/** What a statistics command found, one row for each value. [firstRow] is the first one shown. */
class StatisticsResultsState(val title: String, val rows: List<String>) {
    var firstRow = 0
        private set

    val moreAbove: Boolean get() = firstRow > 0
    val moreBelow: Boolean get() = firstRow + VISIBLE_ROWS < rows.size

    fun scroll(delta: Int) {
        firstRow = (firstRow + delta).coerceIn(0, (rows.size - VISIBLE_ROWS).coerceAtLeast(0))
    }

    companion object {
        const val VISIBLE_ROWS = 7
    }
}
