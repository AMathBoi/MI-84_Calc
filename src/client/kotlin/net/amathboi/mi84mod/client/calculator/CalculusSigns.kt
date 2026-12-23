package net.amathboi.mi84mod.client.calculator

import net.minecraft.client.gui.GuiGraphics

/** The signs of calculus notation that grow with what stands beside them, drawn alike in both typographies. */
internal object CalculusSigns {
    const val INTEGRAL_WIDTH = 5

    /** A stem with a hook to the right at the top and to the left at the bottom. */
    fun drawIntegral(guiGraphics: GuiGraphics, left: Int, top: Int, height: Int, color: Int) {
        val bottom = top + height
        guiGraphics.fill(left + 2, top + 1, left + 3, bottom - 1, color)
        guiGraphics.fill(left + 3, top, left + 4, top + 1, color)
        guiGraphics.fill(left + 4, top + 1, left + 5, top + 2, color)
        guiGraphics.fill(left + 1, bottom - 1, left + 2, bottom, color)
        guiGraphics.fill(left, bottom - 2, left + 1, bottom - 1, color)
    }

    /** An opening parenthesis at [left] and a closing one at [right], each two units wide. */
    fun drawParentheses(guiGraphics: GuiGraphics, left: Int, right: Int, top: Int, height: Int, color: Int) {
        val bottom = top + height
        guiGraphics.fill(left, top + 1, left + 1, bottom - 1, color)
        guiGraphics.fill(left + 1, top, left + 2, top + 1, color)
        guiGraphics.fill(left + 1, bottom - 1, left + 2, bottom, color)
        guiGraphics.fill(right + 2, top + 1, right + 3, bottom - 1, color)
        guiGraphics.fill(right + 1, top, right + 2, top + 1, color)
        guiGraphics.fill(right + 1, bottom - 1, right + 2, bottom, color)
    }
}
