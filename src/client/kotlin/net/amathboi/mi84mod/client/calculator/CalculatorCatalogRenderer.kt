package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.CatalogState
import net.minecraft.client.gui.GuiGraphics

/** Draws the CATALOG list and its help screen from [CatalogState] inside the given LCD bounds. */
class CalculatorCatalogRenderer {
    private var typography = CalculatorTypography.PIXEL

    fun render(
        guiGraphics: GuiGraphics,
        catalog: CatalogState,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        typography: CalculatorTypography
    ) {
        this.typography = typography
        if (catalog.helpOpen) renderHelp(guiGraphics, catalog, left, top, right, bottom)
        else renderList(guiGraphics, catalog, left, top, right)
    }

    private fun renderList(guiGraphics: GuiGraphics, catalog: CatalogState, left: Int, top: Int, right: Int) {
        draw(guiGraphics, "CATALOG", left, top)
        draw(guiGraphics, HELP_HINT, right - width(HELP_HINT), top, CalculatorRenderer.DISPLAY_DISABLED_TEXT_COLOR)
        catalog.entries.drop(catalog.firstVisibleIndex).take(CatalogState.VISIBLE_ROWS)
            .forEachIndexed { row, entry ->
                val lineY = top + (row + 1) * LINE_HEIGHT
                if (catalog.firstVisibleIndex + row == catalog.selectedIndex) draw(guiGraphics, "►", left, lineY)
                val color = if (catalog.origin.refusal(entry) == null) {
                    CalculatorRenderer.DISPLAY_TEXT_COLOR
                } else {
                    CalculatorRenderer.DISPLAY_DISABLED_TEXT_COLOR
                }
                draw(guiGraphics, entry.name, left + NAME_INDENT, lineY, color)
            }
    }

    private fun renderHelp(
        guiGraphics: GuiGraphics,
        catalog: CatalogState,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int
    ) {
        val entry = catalog.selected
        drawInverted(guiGraphics, HELP_TITLE, left + (right - left - width(HELP_TITLE)) / 2, top)
        var lineY = top + LINE_HEIGHT + 1
        draw(guiGraphics, entry.name, left, lineY)
        lineY += LINE_HEIGHT
        guiGraphics.fill(left, lineY, right, lineY + 1, CalculatorRenderer.DISPLAY_TEXT_COLOR)
        lineY += 3

        val refusal = catalog.refusal
        entry.syntax.forEach { syntax ->
            wrap(syntax.split(','), ",", " ,", right - left).forEach { line ->
                draw(guiGraphics, line, left, lineY)
                lineY += LINE_HEIGHT
            }
        }
        lineY += 2
        listOfNotNull(refusal, entry.note, entry.accepts.takeIf { refusal == null }).forEach { sentence ->
            wrap(sentence.split(' '), " ", "", right - left).forEach { line ->
                draw(guiGraphics, line, left, lineY)
                lineY += LINE_HEIGHT
            }
            lineY += 2
        }

        // Above the TRACE and GRAPH keys, which also choose them.
        val lastRow = bottom - LINE_HEIGHT
        val escapeLeft = right - width(ESCAPE) - 1
        drawInverted(guiGraphics, ESCAPE, escapeLeft, lastRow)
        if (refusal == null) drawInverted(guiGraphics, PASTE, escapeLeft - width(PASTE) - 5, lastRow)
    }

    /** Joins [parts] with [joiner] while they fit; a new line starts with [continuation] instead. */
    private fun wrap(parts: List<String>, joiner: String, continuation: String, available: Int): List<String> {
        val lines = mutableListOf<String>()
        parts.forEach { part ->
            val extended = lines.lastOrNull()?.let { it + joiner + part }
            when {
                extended == null -> lines += part
                width(extended) <= available -> lines[lines.lastIndex] = extended
                else -> lines += continuation + part
            }
        }
        return lines
    }

    private fun drawInverted(guiGraphics: GuiGraphics, text: String, left: Int, lineY: Int) {
        guiGraphics.fill(
            left - 1,
            lineY - 1,
            left + width(text) + 1 - LcdText.trailingGap(typography),
            lineY + LcdFace.SMALL.capHeight + 1,
            CalculatorRenderer.DISPLAY_TEXT_COLOR
        )
        draw(guiGraphics, text, left, lineY, CalculatorRenderer.DISPLAY_INVERTED_TEXT_COLOR)
    }

    private fun draw(
        guiGraphics: GuiGraphics,
        text: String,
        left: Int,
        lineY: Int,
        color: Int = CalculatorRenderer.DISPLAY_TEXT_COLOR
    ) = LcdText.draw(guiGraphics, text, left, lineY, color, LcdFace.SMALL, typography)

    private fun width(text: String): Int = LcdText.width(text, LcdFace.SMALL, typography)

    companion object {
        private const val LINE_HEIGHT = 7
        private const val NAME_INDENT = 7
        private const val HELP_HINT = "+ Help"
        private const val HELP_TITLE = "CATALOG HELP"
        private const val PASTE = "PASTE"
        private const val ESCAPE = "ESC"
    }
}
