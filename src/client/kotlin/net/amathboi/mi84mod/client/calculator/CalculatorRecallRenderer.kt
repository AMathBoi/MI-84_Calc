package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.RecallState
import net.minecraft.client.gui.GuiGraphics

/** Draws the RCL prompt on the LCD's bottom line, with its preview or reason above it. */
class CalculatorRecallRenderer {
    fun render(
        guiGraphics: GuiGraphics,
        recall: RecallState,
        left: Int,
        right: Int,
        bottom: Int,
        cursorVisible: Boolean,
        typography: CalculatorTypography
    ) {
        val lines = messageLines(recall, right - left, typography)
        val promptTop = bottom - LcdFace.LARGE.capHeight - 1
        val panelTop = promptTop - 2 - lines.size * MESSAGE_LINE_HEIGHT
        guiGraphics.fill(left - 2, panelTop - 1, right + 2, bottom + 2, CalculatorRenderer.DISPLAY_INVERTED_TEXT_COLOR)
        guiGraphics.fill(left - 2, panelTop - 1, right + 2, panelTop, CalculatorRenderer.DISPLAY_TEXT_COLOR)
        lines.forEachIndexed { index, line ->
            LcdText.draw(
                guiGraphics,
                line,
                left,
                panelTop + 2 + index * MESSAGE_LINE_HEIGHT,
                CalculatorRenderer.DISPLAY_DISABLED_TEXT_COLOR,
                LcdFace.SMALL,
                typography
            )
        }

        val prompt = "Rcl " + recall.source?.label.orEmpty()
        LcdText.draw(
            guiGraphics, prompt, left, promptTop, CalculatorRenderer.DISPLAY_TEXT_COLOR, LcdFace.LARGE, typography
        )
        if (recall.source == null && cursorVisible) {
            val cursorLeft = left + LcdText.width(prompt, LcdFace.LARGE, typography)
            guiGraphics.fill(
                cursorLeft,
                promptTop,
                cursorLeft + LcdText.width("0", LcdFace.LARGE, typography) - 1,
                promptTop + LcdFace.LARGE.capHeight,
                CalculatorRenderer.DISPLAY_TEXT_COLOR
            )
        }
    }

    /** Units the prompt covers, so Home can keep its live entry above it. */
    fun height(recall: RecallState, available: Int, typography: CalculatorTypography): Int =
        LcdFace.LARGE.capHeight + 4 + messageLines(recall, available, typography).size * MESSAGE_LINE_HEIGHT

    /** A reason wraps by word; copied text stays on one line and ends in dots when it is wider. */
    private fun messageLines(recall: RecallState, available: Int, typography: CalculatorTypography): List<String> {
        fun fits(text: String) = LcdText.inkWidth(text, LcdFace.SMALL, typography) <= available
        val message = recall.message ?: return emptyList()
        if (recall.refusal == null) {
            // Longer texts are cut, so what each `-` is has to be told before.
            val copied = NegativeSign.entry(message.take(LONGEST_PREVIEW + 1))
            if (copied.length <= LONGEST_PREVIEW && fits(copied)) return listOf(copied)
            var shown = copied.take(LONGEST_PREVIEW)
            while (shown.isNotEmpty() && !fits("$shown...")) shown = shown.dropLast(1)
            return listOf("$shown...")
        }
        val lines = mutableListOf<String>()
        message.split(' ').forEach { word ->
            val extended = lines.lastOrNull()?.let { "$it $word" }
            if (extended != null && fits(extended)) lines[lines.lastIndex] = extended else lines += word
        }
        return lines
    }

    companion object {
        private const val MESSAGE_LINE_HEIGHT = 7
        private const val LONGEST_PREVIEW = 80
    }
}
