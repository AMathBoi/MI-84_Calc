package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.LcdArea
import net.amathboi.mi84mod.client.calculator.ui.TableLayout
import net.minecraft.client.gui.GuiGraphics

/** The headers, lines and cells of TABLE, the list editor and the table beside TRACE, in the rows that [layout] gives them. */
class CalculatorTableGrid(
    private val guiGraphics: GuiGraphics,
    private val layout: TableLayout,
    private val typography: CalculatorTypography,
    /** The LCD pixel at the start of the first row. */
    private val lcdLeft: Int,
    private val lcdTop: Int
) {
    private val left = lcdLeft + layout.left + PADDING
    private val right = lcdLeft + layout.left + layout.width - PADDING
    private val columnWidth = (right - left) / layout.columns
    val entryY = lcdTop + layout.entry

    private fun columnLeft(column: Int) = left + column * columnWidth

    fun header(column: Int, text: String, selected: Boolean, ink: Int = CalculatorRenderer.DISPLAY_TEXT_COLOR) {
        val lineY = lcdTop + layout.header
        val start = columnLeft(column)
        if (selected) {
            val bottom = minOf(lineY + layout.rowHeight, lcdTop + layout.headerLine)
            guiGraphics.fill(start, lineY - 1, start + columnWidth - 2, bottom, CalculatorRenderer.DISPLAY_TEXT_COLOR)
        }
        LcdText.draw(
            guiGraphics, text, start + 2, lineY, if (selected) CalculatorRenderer.DISPLAY_INVERTED_TEXT_COLOR else ink, LcdFace.SMALL, typography
        )
    }

    /** The lines under the headers and between the columns. */
    fun lines() {
        val top = lcdTop + layout.headerLine
        guiGraphics.fill(left, top, right, top + 1, CalculatorRenderer.DISPLAY_DIVIDER_COLOR)
        for (column in 1 until layout.columns) {
            val at = columnLeft(column) - 1
            guiGraphics.fill(at, top + 1, at + 1, lcdTop + layout.entryLine, CalculatorRenderer.DISPLAY_DIVIDER_COLOR)
        }
    }

    /**
     * The line over the full value of the selected cell, which goes over the whole LCD. A value that reaches [rise] over its
     * row and ends [depth] under the start of that takes what it needs from the table. Returns the line of the text.
     */
    fun entryLine(entryLeft: Int, entryRight: Int, rise: Int = 0, depth: Int = LcdFace.SMALL.capHeight): Int {
        val footer = layout.footer(rise, depth)
        val lineY = lcdTop + footer.line
        if (footer.line < layout.entryLine) {
            val blank = CalculatorRenderer.DISPLAY_INVERTED_TEXT_COLOR
            guiGraphics.fill(lcdLeft, lineY - 1, lcdLeft + LcdArea.FULL.right, entryY, blank)
            guiGraphics.fill(lcdLeft + layout.left, lcdTop + footer.clearFrom, lcdLeft + layout.left + layout.width, lineY, blank)
        }
        guiGraphics.fill(entryLeft, lineY, entryRight, lineY + 1, CalculatorRenderer.DISPLAY_DIVIDER_COLOR)
        return lcdTop + footer.text
    }

    /** Text that is too wide is cut at the end of its column. */
    fun cell(column: Int, row: Int, text: String, selected: Boolean, ink: Int = CalculatorRenderer.DISPLAY_TEXT_COLOR) {
        val lineY = lcdTop + layout.firstRow + row * layout.rowHeight
        val start = columnLeft(column)
        val end = start + columnWidth - 2
        if (selected) guiGraphics.fill(start, lineY - 1, end, lineY + layout.rowHeight, CalculatorRenderer.DISPLAY_HIGHLIGHT_COLOR)
        CalculatorClip.push(guiGraphics, start, lineY - 1, end, lineY + layout.rowHeight)
        LcdText.draw(guiGraphics, NegativeSign.answer(text), start + 2, lineY, ink, LcdFace.SMALL, typography)
        CalculatorClip.pop(guiGraphics)
    }

    /** Whether [cell] shows all of [text]. */
    fun fits(text: String): Boolean = LcdText.inkWidth(text, LcdFace.SMALL, typography) <= columnWidth - 4

    private companion object {
        const val PADDING = 2
    }
}
