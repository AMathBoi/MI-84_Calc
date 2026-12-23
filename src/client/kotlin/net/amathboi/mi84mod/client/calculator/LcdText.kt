package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.resources.ResourceLocation

/**
 * Calculator LCD faces: [CalculatorTypography.PIXEL] uses the original 7/5/4-unit pixel bitmap
 * faces; [CalculatorTypography.CLEAN] uses the matching bundled FreeType TrueType faces calibrated
 * to the same cap heights and line heights.
 */
enum class LcdFace(pixelFontName: String, cleanFontName: String, val capHeight: Int) {
    LARGE("lcd_large", "clean_lcd_large", 7),
    SMALL("lcd_small", "clean_lcd_small", 5),
    MINI("lcd_mini", "clean_lcd_mini", 4);

    internal val pixelStyle: Style =
        Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath("mi84_calc", pixelFontName))
    internal val cleanStyle: Style =
        Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath("mi84_calc", cleanFontName))

    internal fun style(typography: CalculatorTypography): Style =
        if (typography == CalculatorTypography.CLEAN) cleanStyle else pixelStyle
}

/** Bundled Clean TrueType faces for shell brand and normal/2nd/Alpha key legends. */
enum class CleanShellFace(fontName: String, val capHeight: Float) {
    BRAND("clean_brand", 7.3f),
    KEY_BIG("clean_key_big", 5.4f),
    KEY_WORD("clean_key_word", 3.65f),
    KEY_TIGHT("clean_key_tight", 3.35f),
    KEY_LEGEND("clean_key_legend", 3.3f),
    KEY_ALPHA("clean_key_alpha", 3.0f);

    internal val style: Style =
        Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath("mi84_calc", fontName))
}

/** Measures and draws calculator text without shadows using the active typography's font faces. */
object LcdText {
    /**
     * Pixel bitmap fonts include a 1-unit blank trailing column in Minecraft's advance; TrueType
     * advances already reflect natural glyph metrics and must not trim 1 unit off the right edge.
     */
    fun trailingGap(typography: CalculatorTypography): Int =
        if (typography == CalculatorTypography.PIXEL) 1 else 0

    /** Measured integer advance of [text] in GUI units for the active [typography]. */
    fun width(
        text: String,
        face: LcdFace = LcdFace.SMALL,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ): Int = if (text.isEmpty()) 0 else Minecraft.getInstance().font.width(component(text, face, typography))

    /** Visible ink width in GUI units, stripping the pixel bitmap trailing gap only in Pixel mode. */
    fun inkWidth(
        text: String,
        face: LcdFace = LcdFace.SMALL,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ): Int = (width(text, face, typography) - trailingGap(typography)).coerceAtLeast(0)

    /** Sub-GUI-unit advance for exact centering of Clean shell/version text. */
    fun widthFloat(text: String, face: LcdFace, typography: CalculatorTypography): Float =
        if (text.isEmpty()) 0f
        else Minecraft.getInstance().font.splitter.stringWidth(component(text, face, typography))

    fun widthFloat(text: String, face: CleanShellFace): Float =
        if (text.isEmpty()) 0f
        else Minecraft.getInstance().font.splitter.stringWidth(Component.literal(text).withStyle(face.style))

    fun draw(
        guiGraphics: GuiGraphics,
        text: String,
        x: Int,
        y: Int,
        color: Int,
        face: LcdFace = LcdFace.SMALL,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ) {
        if (text.isEmpty()) return
        guiGraphics.drawString(Minecraft.getInstance().font, component(text, face, typography), x, y, color, false)
    }

    fun drawFloat(
        guiGraphics: GuiGraphics,
        text: String,
        x: Float,
        y: Float,
        color: Int,
        face: LcdFace,
        typography: CalculatorTypography
    ) {
        if (text.isEmpty()) return
        drawStyledFloat(guiGraphics, component(text, face, typography), x, y, color)
    }

    fun drawShell(
        guiGraphics: GuiGraphics,
        text: String,
        x: Float,
        y: Float,
        color: Int,
        face: CleanShellFace
    ) {
        if (text.isEmpty()) return
        drawStyledFloat(guiGraphics, Component.literal(text).withStyle(face.style), x, y, color)
    }

    private fun drawStyledFloat(
        guiGraphics: GuiGraphics,
        component: Component,
        x: Float,
        y: Float,
        color: Int
    ) {
        val pose = guiGraphics.pose()
        pose.pushPose()
        pose.translate(x, y, 0f)
        guiGraphics.drawString(Minecraft.getInstance().font, component, 0, 0, color, false)
        pose.popPose()
    }

    /** Unicode has no single character for x̄, so the fonts keep it in their private area. */
    private const val X_BAR = "\uE000"

    private fun component(text: String, face: LcdFace, typography: CalculatorTypography): Component =
        Component.literal(CalculatorTokens.readable(text).replace("x̄", X_BAR)).withStyle(face.style(typography))
}
