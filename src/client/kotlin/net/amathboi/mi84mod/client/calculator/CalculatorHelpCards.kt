package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.HelpCard
import net.amathboi.mi84mod.client.calculator.ui.HelpCardKind
import net.amathboi.mi84mod.client.calculator.ui.HelpKeyStyle
import net.amathboi.mi84mod.client.calculator.ui.HelpPart
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.resources.ResourceLocation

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
    private val buttonSprite = ResourceLocation.withDefaultNamespace("widget/button")

    fun render(
        guiGraphics: GuiGraphics,
        font: Font,
        card: HelpCard,
        left: Int,
        top: Int,
        width: Int,
        height: Int,
        preferences: CalculatorUiPreferences
    ) {
        val accent = accents.getValue(card.kind)
        guiGraphics.fill(left, top, left + width, top + height, CARD)
        guiGraphics.fill(left, top, left + 2, top + height, accent)
        renderIcon(guiGraphics, card.kind, left + 2 + ICON_AREA / 2, top + height / 2, accent, preferences)

        val lineStep = if (height >= NATURAL_HEIGHT) KEY_HEIGHT + 3 else KEY_HEIGHT + 1
        val contentHeight = font.lineHeight + 3 + (card.lines.size - 1) * lineStep + KEY_HEIGHT
        val textLeft = left + 2 + ICON_AREA
        var y = top + (height - contentHeight) / 2
        guiGraphics.drawString(font, card.heading, textLeft, y, accent, false)
        y += font.lineHeight + 3
        card.lines.forEach { line ->
            renderLine(guiGraphics, font, line, textLeft, y)
            y += lineStep
        }
        renderSample(guiGraphics, card.kind, left + width - SAMPLE_INSET, top, height, preferences)
    }

    private fun renderLine(guiGraphics: GuiGraphics, font: Font, line: List<HelpPart>, left: Int, top: Int) {
        var x = left
        line.forEach { part ->
            x += PART_GAP + when (part) {
                is HelpPart.Text -> {
                    guiGraphics.drawString(font, part.text, x, top + 2, TEXT, false)
                    font.width(part.text)
                }
                is HelpPart.Key -> renderKey(guiGraphics, font, part, x, top)
            }
        }
    }

    private fun renderKey(guiGraphics: GuiGraphics, font: Font, key: HelpPart.Key, x: Int, top: Int): Int {
        val colors = keyColors.getValue(key.style)
        val label = CalculatorHelpScreen.ellipsize(font, key.label, MAX_KEY_TEXT)
        val width = font.width(label) - 1 + 2 * KEY_PAD
        guiGraphics.fill(x + 1, top, x + width - 1, top + KEY_HEIGHT, colors.lip)
        guiGraphics.fill(x, top + 1, x + width, top + KEY_HEIGHT - 1, colors.lip)
        guiGraphics.fill(x + 1, top, x + width - 1, top + KEY_HEIGHT - 2, colors.face)
        guiGraphics.fill(x, top + 1, x + width, top + KEY_HEIGHT - 3, colors.face)
        guiGraphics.drawString(font, label, x + KEY_PAD, top + 1, colors.ink, false)
        return width
    }

    private fun renderIcon(
        guiGraphics: GuiGraphics,
        kind: HelpCardKind,
        centerX: Int,
        centerY: Int,
        accent: Int,
        preferences: CalculatorUiPreferences
    ) {
        val pose = guiGraphics.pose()
        pose.pushPose()
        pose.translate(centerX.toFloat(), centerY.toFloat(), 0f)
        pose.scale(2f, 2f, 1f)
        when (kind) {
            HelpCardKind.OPEN -> CalculatorChrome.drawCalculatorIcon(guiGraphics, -5, -7, preferences.colorway)
            HelpCardKind.FOCUS -> CalculatorChrome.drawPattern(guiGraphics, pointerIcon, -3, -4, accent)
            HelpCardKind.CALCULATE -> CalculatorChrome.drawPattern(guiGraphics, mathIcon, -4, -4, accent)
        }
        pose.popPose()
    }

    private fun renderSample(
        guiGraphics: GuiGraphics,
        kind: HelpCardKind,
        right: Int,
        top: Int,
        height: Int,
        preferences: CalculatorUiPreferences
    ) {
        when (kind) {
            HelpCardKind.OPEN -> {
                val x = right - CalculatorBadge.SIZE
                val y = top + (height - CalculatorBadge.SIZE) / 2
                guiGraphics.blitSprite(buttonSprite, x, y, CalculatorBadge.SIZE, CalculatorBadge.SIZE)
                CalculatorChrome.drawCalculatorIcon(guiGraphics, x + 5, y + 3, preferences.colorway)
            }
            HelpCardKind.FOCUS -> {
                val x = right - CalculatorKeyLayout.SOURCE_WIDTH
                val y = top + (height - HEADER_SAMPLE_HEIGHT) / 2
                CalculatorClip.push(guiGraphics, x, y, right, y + HEADER_SAMPLE_HEIGHT)
                CalculatorShellRenderer.render(
                    guiGraphics, x, y, preferences.colorway, null, null, null, preferences.typography, inputFocused = true
                )
                CalculatorClip.pop(guiGraphics)
            }
            HelpCardKind.CALCULATE -> {
                val x = right - LCD_WIDTH
                val y = top + (height - LCD_HEIGHT) / 2
                val typography = preferences.typography
                guiGraphics.fill(x, y, right, y + LCD_HEIGHT, SAMPLE_EDGE)
                guiGraphics.fill(x + 1, y + 1, right - 1, y + LCD_HEIGHT - 1, LCD_FACE)
                LcdText.draw(guiGraphics, "7*6", x + 5, y + 5, LCD_INK, LcdFace.LARGE, typography)
                val resultWidth = LcdText.inkWidth("42", LcdFace.LARGE, typography)
                LcdText.draw(guiGraphics, "42", right - 5 - resultWidth, y + 17, LCD_INK, LcdFace.LARGE, typography)
            }
        }
    }
}
