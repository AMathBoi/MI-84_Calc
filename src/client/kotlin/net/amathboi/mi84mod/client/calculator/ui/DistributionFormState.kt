package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorFunction
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.DrawingColor
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.FieldRole

/**
 * Where the call of a form is pasted: [view], with the template and fraction that were open there and wait until the
 * form is left. [returnView] is the screen itself, which has no entry line when the call goes to Home instead.
 */
class FormPlace(
    val view: CalculatorView,
    val returnView: CalculatorView,
    val template: BoxTemplateState?,
    val fraction: FractionTemplateState?
)

/**
 * The STAT WIZARDS form of a DISTR function, which pastes the finished call, or of a shade, which runs it. Every
 * function keeps its own boxes.
 */
class DistributionFormState : WizardForm {
    private class Argument(val label: String, start: String, val required: Boolean = true) {
        val box = ExpressionField(start, FieldRole.FORM_BOX)
    }

    var function = CalculatorFunction.NORMAL_DENSITY
        private set

    /** Null while the form is closed. */
    var place: FormPlace? = null
    private val arguments = (CalculatorFunction.distributions + CalculatorFunction.shades.keys).associateWith(::argumentsOf)
    private var tail = 0
    private var color = DrawingColor.BLUE
    override var selectedRow = 0
        private set
    override var message: String? = null
        private set

    override val title: String get() = function.display.removeSuffix("(")

    /** Whether the call is a command that draws, and not text for an entry line. */
    val draws: Boolean get() = function in CalculatorFunction.shades
    override val action: String get() = if (draws) "Draw" else "Paste"
    override val lines: List<WizardLine>
        get() = arguments.getValue(function).map { WizardLine(it.label, it.box) } +
            listOfNotNull(
                WizardLine(TAIL, null, CalculatorSymbol.tails.map(CalculatorSymbol::display), tail)
                    .takeIf { function == CalculatorFunction.INVERSE_NORMAL },
                WizardLine(COLOR, null, listOf(color.name), swatch = color).takeIf { draws }
            )

    /** Whether the selected box still shows its value as it was found, which the first text typed replaces. */
    private var untouched = true

    fun open(function: CalculatorFunction, place: FormPlace) {
        this.function = function
        this.place = place
        select(0)
    }

    fun select(row: Int) {
        selectedRow = row.coerceIn(0, lines.size)
        message = null
        untouched = true
        selectedLine?.box?.placeCursor(0)
    }

    /** Another word of a row without a box. The colors go round, because only one of them is visible. */
    fun choose(delta: Int) {
        if (draws) color = DrawingColor.entries[Math.floorMod(color.ordinal + delta, DrawingColor.entries.size)]
        else tail = (tail + delta).coerceIn(CalculatorSymbol.tails.indices)
        message = null
    }

    /** Changes the selected box; [typing] begins another value in one that was not touched yet. */
    fun edit(typing: Boolean = false, change: (ExpressionField) -> Unit) {
        selectedLine?.box?.let {
            if (!untouched || !typing) change(it) else if (!it.typeOver(change)) return
            untouched = false
        }
        message = null
    }

    /** From the end of a value that was not touched yet. */
    fun backspace() {
        if (untouched) selectedLine?.box?.let { it.placeCursor(it.text.length) }
        edit { it.backspace() }
    }

    fun refuse(reason: String) {
        message = reason
    }

    /** The finished call, or null after selecting the box that is still empty. */
    fun call(): String? {
        val boxes = arguments.getValue(function)
        val missing = boxes.indexOfFirst { it.required && it.box.text.isEmpty() }
        if (missing >= 0) {
            select(missing)
            return null
        }
        val values = boxes.map { it.box.text }.filter(String::isNotEmpty) +
            listOfNotNull(
                CalculatorSymbol.tails[tail].storage.takeIf { function == CalculatorFunction.INVERSE_NORMAL },
                color.number.toString().takeIf { draws }
            )
        return values.joinToString(",", function.entryText, ")")
    }

    private companion object {
        const val TAIL = "Tail:"
        const val COLOR = "Color:"
        const val X_VALUE = "x value:"
        const val LOWEST = "-1EE99"

        /** Labels and defaults of the reference. Only the count of a binomial function may stay empty, for a list of all. */
        fun argumentsOf(function: CalculatorFunction): List<Argument> {
            fun empty(vararg labels: String) = labels.map { Argument(it, "") }
            fun limits(lower: String) = listOf(Argument("lower:", lower), Argument("upper:", ""))
            val shape = listOf(Argument("μ:", "0"), Argument("σ:", "1"))
            return when (CalculatorFunction.shades[function]?.area ?: function) {
                CalculatorFunction.NORMAL_DENSITY -> empty(X_VALUE) + shape
                CalculatorFunction.NORMAL_PROBABILITY -> limits(LOWEST) + shape
                CalculatorFunction.INVERSE_NORMAL -> empty("area:") + shape
                CalculatorFunction.INVERSE_T -> empty("area:", "df:")
                CalculatorFunction.T_DENSITY, CalculatorFunction.CHI_SQUARE_DENSITY -> empty(X_VALUE, "df:")
                CalculatorFunction.T_PROBABILITY -> limits(LOWEST) + empty("df:")
                CalculatorFunction.CHI_SQUARE_PROBABILITY -> limits("0") + empty("df:")
                CalculatorFunction.F_DENSITY -> empty(X_VALUE, "dfNumer:", "dfDenom:")
                CalculatorFunction.F_PROBABILITY -> limits("0") + empty("dfNumer:", "dfDenom:")
                CalculatorFunction.BINOMIAL_DENSITY, CalculatorFunction.BINOMIAL_PROBABILITY ->
                    empty("trials:", "p:") + Argument(X_VALUE, "", required = false)
                CalculatorFunction.INVERSE_BINOMIAL -> empty("area:", "trials:", "p:")
                CalculatorFunction.POISSON_DENSITY, CalculatorFunction.POISSON_PROBABILITY -> empty("μ:", X_VALUE)
                CalculatorFunction.GEOMETRIC_DENSITY, CalculatorFunction.GEOMETRIC_PROBABILITY -> empty("p:", X_VALUE)
                else -> error("Not a distribution: ${function.storage}")
            }
        }
    }
}
