package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.StatisticsResultsState
import net.amathboi.mi84mod.client.calculator.ui.WizardForm
import net.amathboi.mi84mod.client.calculator.ui.WizardLine
import net.minecraft.client.gui.GuiGraphics

/** Draws the forms of STAT CALC and DISTR, and the rows a STAT CALC command found. */
class CalculatorStatisticsRenderer {
    private var face = LcdFace.LARGE
    private var typography = CalculatorTypography.PIXEL
    private val lineHeight get() = face.capHeight + 2

    /**
     * [drawBox] draws the text of a box from the position it is given, and its cursor if it is selected. [cursorVisible] is the phase
     * in which the chosen word of a selected row, which has no cursor, is marked. [rise] is how far the text of a box reaches over
     * its line.
     */
    fun renderForm(
        guiGraphics: GuiGraphics, form: WizardForm, left: Int, right: Int, top: Int, bottom: Int,
        typography: CalculatorTypography, cursorVisible: Boolean, rise: (box: ExpressionField, selected: Boolean, face: LcdFace) -> Int,
        drawBox: (box: ExpressionField, selected: Boolean, face: LcdFace, entryLeft: Int, lineY: Int) -> Unit
    ) {
        // The title and the action, and at least as many lines as the forms of other commands, so that all look alike.
        val rows = form.lines
        val lines = maxOf(rows.size + (if (form.message == null) 1 else 2), USUAL_LINES)
        var lineY = start(guiGraphics, form.title, left, right, top, bottom, lines, typography)
        rows.forEachIndexed { row, line ->
            if (line.box != null) lineY += (rise(line.box, row == form.selectedRow, face) - 1).coerceAtLeast(0)
            draw(guiGraphics, line.label, left, lineY)
            val entryLeft = left + LcdText.width(line.label, face, typography) + LABEL_GAP
            if (line.box == null) drawChoices(guiGraphics, line, entryLeft, lineY, row != form.selectedRow || cursorVisible)
            else drawBox(line.box, row == form.selectedRow, face, entryLeft, lineY)
            lineY += lineHeight
        }
        if (form.selectedLine == null) drawInverted(guiGraphics, form.action, left, lineY) else draw(guiGraphics, form.action, left, lineY)
        form.message?.let { draw(guiGraphics, it, left, lineY + lineHeight) }
    }

    private fun drawChoices(guiGraphics: GuiGraphics, line: WizardLine, left: Int, lineY: Int, marksChosen: Boolean) {
        var wordLeft = left + 1
        line.choices.forEachIndexed { index, word ->
            if (index == line.chosen && marksChosen) drawInverted(guiGraphics, word, wordLeft, lineY, line.swatch) else draw(guiGraphics, word, wordLeft, lineY)
            wordLeft += LcdText.width(word, face, typography) + CHOICE_GAP
        }
    }

    /** Arrows on the first and the last row show that there are more. */
    fun renderResults(
        guiGraphics: GuiGraphics, results: StatisticsResultsState, left: Int, right: Int, top: Int, bottom: Int,
        typography: CalculatorTypography
    ) {
        val rowsTop = start(guiGraphics, results.title, left, right, top, bottom, StatisticsResultsState.VISIBLE_ROWS + 1, typography)
        val arrowLeft = right - LcdText.inkWidth("↓", face, typography)
        results.rows.drop(results.firstRow).take(StatisticsResultsState.VISIBLE_ROWS).forEachIndexed { row, text ->
            draw(guiGraphics, NegativeSign.answer(text), left, rowsTop + row * lineHeight)
        }
        if (results.moreAbove) draw(guiGraphics, "↑", arrowLeft, rowsTop)
        if (results.moreBelow) draw(guiGraphics, "↓", arrowLeft, rowsTop + (StatisticsResultsState.VISIBLE_ROWS - 1) * lineHeight)
    }

    /** Draws the title in the largest face that leaves room for [lines]. Returns where the next line goes. */
    private fun start(
        guiGraphics: GuiGraphics, title: String, left: Int, right: Int, top: Int, bottom: Int, lines: Int,
        typography: CalculatorTypography
    ): Int {
        this.typography = typography
        face = LcdFace.LARGE
        if (lines * lineHeight > bottom - top) face = LcdFace.SMALL
        drawInverted(guiGraphics, title, left + (right - left - LcdText.inkWidth(title, face, typography)) / 2, top)
        return top + lineHeight + 1
    }

    private fun draw(guiGraphics: GuiGraphics, text: String, left: Int, lineY: Int, color: Int = CalculatorRenderer.DISPLAY_TEXT_COLOR) =
        LcdText.draw(guiGraphics, text, left, lineY, color, face, typography)

    private fun drawInverted(guiGraphics: GuiGraphics, text: String, left: Int, lineY: Int, swatch: DrawingColor? = null) {
        guiGraphics.fill(
            left - 1, lineY - 1, left + LcdText.inkWidth(text, face, typography) + 1, lineY + face.capHeight + 1,
            swatch?.ink ?: CalculatorRenderer.DISPLAY_TEXT_COLOR
        )
        // A pale color has dark text on it, as it has beside it.
        val textColor = swatch?.textInk?.takeIf { it != swatch.ink } ?: CalculatorRenderer.DISPLAY_INVERTED_TEXT_COLOR
        draw(guiGraphics, text, left, lineY, textColor)
    }

    private companion object {
        const val LABEL_GAP = 2
        const val CHOICE_GAP = 4
        const val USUAL_LINES = 5
    }
}
