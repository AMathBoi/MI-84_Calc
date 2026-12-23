package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.FunctionLookState
import net.minecraft.client.gui.GuiGraphics

/** The parts of a Y= row before its equation, and the dialog for the color and line. */
class CalculatorFunctionRenderer {
    private val face = LcdFace.SMALL

    /** How far the equation starts after the left edge of its row. */
    fun labelWidth(typography: CalculatorTypography): Int =
        LABEL_LEFT + LcdText.width(YEqualsMemory.name(YEqualsMemory.rows.first), face, typography) + EQUALS_WIDTH + 2 * EQUALS_GAP

    /** The box with the color and line, then the name. The second row of a pair has no [look] of its own. */
    fun renderLook(
        guiGraphics: GuiGraphics, name: String, look: FunctionSettings?, selected: Boolean, left: Int, lineY: Int, typography: CalculatorTypography
    ) {
        LcdText.draw(guiGraphics, name, left + LABEL_LEFT, lineY, TEXT, face, typography)
        if (look == null) return
        guiGraphics.fill(left, lineY, left + BOX_WIDTH, lineY + BOX_HEIGHT, look.ink)
        val mark = if (look.textInk == look.ink) BACKGROUND else look.textInk
        val top = lineY + if (look.style.thick) 1 else 2
        val bottom = lineY + if (look.style.thick) 4 else 3
        val pieces = when {
            !look.style.dotted -> listOf(1 to 6)
            look.style.thick -> listOf(1 to 3, 4 to 6)
            else -> listOf(1 to 2, 3 to 4, 5 to 6)
        }
        pieces.forEach { (from, until) -> guiGraphics.fill(left + from, top, left + until, bottom, mark) }
        if (selected) ring(guiGraphics, left, lineY, BOX_WIDTH)
    }

    /** The `=` of a function in use is light on dark, any other one is plain. A ring shows that it is selected. */
    fun renderEquals(guiGraphics: GuiGraphics, used: Boolean, selected: Boolean, rowLeft: Int, lineY: Int, typography: CalculatorTypography) {
        val left = rowLeft + labelWidth(typography) - EQUALS_GAP - EQUALS_WIDTH
        if (used) guiGraphics.fill(left, lineY, left + EQUALS_WIDTH, lineY + BOX_HEIGHT, TEXT)
        // Two bars instead of the character, which Clean draws too thin for a dark box.
        listOf(1, 3).forEach { row ->
            guiGraphics.fill(left + 2, lineY + row, left + EQUALS_WIDTH - 2, lineY + row + 1, if (used) BACKGROUND else TEXT)
        }
        if (selected) ring(guiGraphics, left, lineY, EQUALS_WIDTH)
    }

    private fun ring(guiGraphics: GuiGraphics, left: Int, lineY: Int, width: Int) {
        val outerLeft = left - RING
        val outerTop = lineY - RING
        val outerRight = left + width + RING
        val outerBottom = lineY + BOX_HEIGHT + RING
        guiGraphics.fill(outerLeft, outerTop, outerRight, outerTop + 1, TEXT)
        guiGraphics.fill(outerLeft, outerBottom - 1, outerRight, outerBottom, TEXT)
        guiGraphics.fill(outerLeft, outerTop, outerLeft + 1, outerBottom, TEXT)
        guiGraphics.fill(outerRight - 1, outerTop, outerRight, outerBottom, TEXT)
    }

    fun renderDialog(
        guiGraphics: GuiGraphics, dialog: FunctionLookState, centerX: Int, centerY: Int, typography: CalculatorTypography
    ) {
        fun width(text: String) = LcdText.width(text, face, typography)
        val valueLeft = maxOf(width("Color:"), width("Line:")) + 10
        val boxWidth = valueLeft + SAMPLE_WIDTH + 3 + FunctionLineStyle.entries.maxOf { width("${it.label} >") } + 5
        val boxHeight = 5 * LINE_HEIGHT + 9
        val left = centerX - boxWidth / 2
        val top = centerY - boxHeight / 2
        guiGraphics.fill(left, top, left + boxWidth, top + boxHeight, TEXT)
        guiGraphics.fill(left + 1, top + LINE_HEIGHT + 2, left + boxWidth - 1, top + boxHeight - 1, BACKGROUND)
        fun draw(text: String, x: Int, y: Int, color: Int = TEXT) = LcdText.draw(guiGraphics, text, x, y, color, face, typography)
        fun word(text: String, x: Int, y: Int, selected: Boolean, color: Int = TEXT) {
            if (selected) guiGraphics.fill(x - 1, y - 1, x + LcdText.inkWidth(text, face, typography) + 1, y + face.capHeight + 1, color)
            draw(text, x, y, if (selected) BACKGROUND else color)
        }
        draw(dialog.title, left + (boxWidth - width(dialog.title)) / 2, top + 2, BACKGROUND)

        val look = dialog.chosen
        val sampleLeft = left + valueLeft
        val wordLeft = sampleLeft + SAMPLE_WIDTH + 3
        val colorY = top + LINE_HEIGHT + 5
        draw("Color:", left + 4, colorY)
        guiGraphics.fill(sampleLeft, colorY, sampleLeft + SAMPLE_WIDTH, colorY + BOX_HEIGHT, look.ink)
        choice(look.colorName, wordLeft, colorY, dialog.row == FunctionLookState.Row.COLOR, TEXT, ::word, ::draw, ::width)

        val lineY = colorY + LINE_HEIGHT + 1
        draw("Line:", left + 4, lineY)
        val pen = GraphPen(look.style, sampleLeft, sampleLeft + SAMPLE_WIDTH - 1, lineY, lineY + BOX_HEIGHT) { fillLeft, fillTop, fillRight, fillBottom ->
            guiGraphics.fill(fillLeft, fillTop, fillRight, fillBottom, look.ink)
        }
        if (look.style.available) repeat(SAMPLE_WIDTH) { pen.moveTo(sampleLeft + it, lineY + 2) }
        val lineColor = if (look.style.available) TEXT else DISABLED
        choice(look.style.label, wordLeft, lineY, dialog.row == FunctionLookState.Row.LINE, lineColor, ::word, ::draw, ::width)

        draw(dialog.hint, left + 4, lineY + LINE_HEIGHT + 1, DISABLED)
        val buttonY = lineY + 2 * LINE_HEIGHT + 3
        val buttons = dialog.row == FunctionLookState.Row.BUTTONS
        word("OK", left + 12, buttonY, buttons && dialog.okSelected, lineColor)
        word("CLEAR", left + boxWidth - 12 - width("CLEAR"), buttonY, buttons && !dialog.okSelected)
    }

    /** The value of a row, between two arrows while Left and Right change it. */
    private fun choice(
        text: String, left: Int, lineY: Int, selected: Boolean, color: Int,
        word: (String, Int, Int, Boolean, Int) -> Unit, draw: (String, Int, Int, Int) -> Unit, width: (String) -> Int
    ) {
        word(text, left, lineY, selected, color)
        if (!selected) return
        draw(">", left + width(text) + 2, lineY, TEXT)
        draw("<", left - SAMPLE_WIDTH - 3 - width("<") - 1, lineY, TEXT)
    }

    private companion object {
        const val TEXT = 0xFF1D2A21.toInt()
        const val BACKGROUND = 0xFFC8D2BC.toInt()
        const val DISABLED = 0xFF5A6858.toInt()
        const val BOX_WIDTH = 7
        const val BOX_HEIGHT = 5
        const val LABEL_LEFT = BOX_WIDTH + 2
        const val EQUALS_WIDTH = 7
        /** Room for the ring on both sides of the box. */
        const val EQUALS_GAP = 3
        const val RING = 2
        const val LINE_HEIGHT = 7
        const val SAMPLE_WIDTH = 14
    }
}
