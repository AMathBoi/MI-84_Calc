package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.DrawingColor
import net.amathboi.mi84mod.client.calculator.ExpressionField

/**
 * One row of a form: a [label] with a [box] to type in, or with words of which one is [chosen]. Of colors there are too
 * many for a row, so only the chosen one is given, with its [swatch].
 */
class WizardLine(
    val label: String,
    val box: ExpressionField?,
    val choices: List<String> = emptyList(),
    val chosen: Int = 0,
    val swatch: DrawingColor? = null
) {
    /** What the row says, as it is stored. */
    val text: String get() = box?.text ?: choices[chosen]
}

/** A form of the STAT WIZARDS setting: a row for each argument, and the [action] under them. */
interface WizardForm {
    val title: String
    val lines: List<WizardLine>
    val action: String

    /** One of [lines], or the row after them for the [action]. */
    val selectedRow: Int

    /** Why the action could not be done, until something is changed. */
    val message: String? get() = null
    val selectedLine: WizardLine? get() = lines.getOrNull(selectedRow)
}
