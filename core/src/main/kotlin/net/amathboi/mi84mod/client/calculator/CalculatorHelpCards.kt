package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.ui.BadgePlacement
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.HelpCard
import net.amathboi.mi84mod.client.calculator.ui.HelpCardKind
import net.amathboi.mi84mod.client.calculator.ui.HelpKeyStyle
import net.amathboi.mi84mod.client.calculator.ui.HelpPart

/**
 * Draws the Quick Start groups: icon, heading, two keycap lines and a small sample of the real thing
 * (inventory badge, focused calculator header, LCD) in the user's own colorway and typography.
 */
object CalculatorHelpCards {
    const val NATURAL_HEIGHT = 54
    private const val ICON_AREA = 40
    private const val SAMPLE_INSET = 10
    private const val KEY_HEIGHT = 12
    private const val KEY_PAD = 4
    private const val PART_GAP = 4
    private const val MAX_KEY_TEXT = 72
    private const val HEADER_SAMPLE_HEIGHT = 16
    private const val LCD_WIDTH = 66
    private const val LCD_HEIGHT = 30

    private const val CARD = 0xFF2A3036.toInt()
    private const val TEXT = 0xFFE6ECE8.toInt()
    private const val LCD_FACE = 0xFFC8D2BC.toInt()
    private const val LCD_INK = 0xFF1D2A24.toInt()
    private const val SAMPLE_EDGE = 0xFF0F1214.toInt()

    private data class KeyColors(val face: Int, val lip: Int, val ink: Int)

    private val keyColors = mapOf(
        HelpKeyStyle.PLAIN to KeyColors(0xFFF4F5F0.toInt(), 0xFFA9ADA8.toInt(), 0xFF1D2226.toInt()),
        HelpKeyStyle.UNBOUND to KeyColors(0xFF4A5157.toInt(), 0xFF33393E.toInt(), 0xFFD0D6DA.toInt()),
        HelpKeyStyle.SECOND to KeyColors(0xFF1C76B5.toInt(), 0xFF12507C.toInt(), 0xFFFFFFFF.toInt()),
        HelpKeyStyle.ALPHA to KeyColors(0xFF2C8036.toInt(), 0xFF1D5725.toInt(), 0xFFFFFFFF.toInt())
    )

    private val accents = mapOf(
        HelpCardKind.OPEN to 0xFFFFCC66.toInt(),
        HelpCardKind.FOCUS to 0xFF8FD6FF.toInt(),
        HelpCardKind.CALCULATE to 0xFF93DF86.toInt()
    )

    private val pointerIcon = listOf(
        "#.......", "##......", "###.....", "####....", "#####...", "###.....", "#.##....", "..##...."
    )
    private val mathIcon = listOf(
        "..#.....", "..#.....", "#####...", "..#.....", "..#.....", "...#####", "........", "...#####"
    )

    fun render(
        canvas: GuiCanvas,
        card: HelpCard,
        left: Int,
        top: Int,
        width: Int,
        height: Int,
        preferences: CalculatorUiPreferences
    ) {
        val accent = accents.getValue(card.kind)
        canvas.fill(left, top, left + width, top + height, CARD)
        canvas.fill(left, top, left + 2, top + height, accent)
        renderIcon(canvas, card.kind, left + 2 + ICON_AREA / 2, top + height / 2, accent, preferences)

        val lineStep = if (height >= NATURAL_HEIGHT) KEY_HEIGHT + 3 else KEY_HEIGHT + 1
        val contentHeight = canvas.labelHeight + 3 + (card.lines.size - 1) * lineStep + KEY_HEIGHT
        val textLeft = left + 2 + ICON_AREA
        var y = top + (height - contentHeight) / 2
        canvas.label(card.heading, textLeft, y, accent)
        y += canvas.labelHeight + 3
        card.lines.forEach { line ->
            renderLine(canvas, line, textLeft, y)
            y += lineStep
        }
        renderSample(canvas, card.kind, left + width - SAMPLE_INSET, top, height, preferences)
    }

    private fun renderLine(canvas: GuiCanvas, line: List<HelpPart>, left: Int, top: Int) {
        var x = left
        line.forEach { part ->
            x += PART_GAP + when (part) {
                is HelpPart.Text -> {
                    canvas.label(part.text, x, top + 2, TEXT)
                    canvas.labelWidth(part.text)
                }
                is HelpPart.Key -> renderKey(canvas, part, x, top)
            }
        }
    }

    private fun renderKey(canvas: GuiCanvas, key: HelpPart.Key, x: Int, top: Int): Int {
        val colors = keyColors.getValue(key.style)
        val label = canvas.ellipsize(key.label, MAX_KEY_TEXT)
        val width = canvas.labelWidth(label) - 1 + 2 * KEY_PAD
        canvas.fill(x + 1, top, x + width - 1, top + KEY_HEIGHT, colors.lip)
        canvas.fill(x, top + 1, x + width, top + KEY_HEIGHT - 1, colors.lip)
        canvas.fill(x + 1, top, x + width - 1, top + KEY_HEIGHT - 2, colors.face)
        canvas.fill(x, top + 1, x + width, top + KEY_HEIGHT - 3, colors.face)
        canvas.label(label, x + KEY_PAD, top + 1, colors.ink)
        return width
    }

    private fun renderIcon(
        canvas: GuiCanvas,
        kind: HelpCardKind,
        centerX: Int,
        centerY: Int,
        accent: Int,
        preferences: CalculatorUiPreferences
    ) {
        canvas.transformed(centerX.toFloat(), centerY.toFloat(), 2f) {
            when (kind) {
                HelpCardKind.OPEN -> CalculatorChrome.drawCalculatorIcon(canvas, -5, -7, preferences.colorway)
                HelpCardKind.FOCUS -> CalculatorChrome.drawPattern(canvas, pointerIcon, -3, -4, accent)
                HelpCardKind.CALCULATE -> CalculatorChrome.drawPattern(canvas, mathIcon, -4, -4, accent)
            }
        }
    }

    private fun renderSample(
        canvas: GuiCanvas,
        kind: HelpCardKind,
        right: Int,
        top: Int,
        height: Int,
        preferences: CalculatorUiPreferences
    ) {
        when (kind) {
            HelpCardKind.OPEN -> {
                val x = right - BadgePlacement.SIZE
                val y = top + (height - BadgePlacement.SIZE) / 2
                canvas.buttonFace(x, y, BadgePlacement.SIZE, BadgePlacement.SIZE)
                CalculatorChrome.drawCalculatorIcon(canvas, x + 5, y + 3, preferences.colorway)
            }
            HelpCardKind.FOCUS -> {
                val x = right - CalculatorKeyLayout.SOURCE_WIDTH
                val y = top + (height - HEADER_SAMPLE_HEIGHT) / 2
                canvas.pushClip(x, y, right, y + HEADER_SAMPLE_HEIGHT)
                CalculatorShellRenderer.render(
                    canvas, x, y, preferences.colorway, null, null, null, preferences.typography, inputFocused = true
                )
                canvas.popClip()
            }
            HelpCardKind.CALCULATE -> {
                val x = right - LCD_WIDTH
                val y = top + (height - LCD_HEIGHT) / 2
                val typography = preferences.typography
                canvas.fill(x, y, right, y + LCD_HEIGHT, SAMPLE_EDGE)
                canvas.fill(x + 1, y + 1, right - 1, y + LCD_HEIGHT - 1, LCD_FACE)
                LcdText.draw(canvas, "7*6", x + 5, y + 5, LCD_INK, LcdFace.LARGE, typography)
                val resultWidth = LcdText.inkWidth("42", LcdFace.LARGE, typography)
                LcdText.draw(canvas, "42", right - 5 - resultWidth, y + 17, LCD_INK, LcdFace.LARGE, typography)
            }
        }
    }
}
