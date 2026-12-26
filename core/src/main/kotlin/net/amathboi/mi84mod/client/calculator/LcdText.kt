package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography

/**
 * Calculator LCD faces: [CalculatorTypography.PIXEL] uses the original 7/5/4-unit pixel bitmap
 * faces; [CalculatorTypography.CLEAN] uses the matching bundled FreeType TrueType faces calibrated
 * to the same cap heights and line heights.
 */
enum class LcdFace(private val pixelFont: String, private val cleanFont: String, val capHeight: Int) {
    LARGE("lcd_large", "clean_lcd_large", 7),
    SMALL("lcd_small", "clean_lcd_small", 5),
    MINI("lcd_mini", "clean_lcd_mini", 4);

    internal fun font(typography: CalculatorTypography): String =
        if (typography == CalculatorTypography.CLEAN) cleanFont else pixelFont
}

/** Bundled Clean TrueType faces for shell brand and normal/2nd/Alpha key legends. */
enum class CleanShellFace(internal val font: String, val capHeight: Float) {
    BRAND("clean_brand", 7.3f),
    KEY_BIG("clean_key_big", 5.4f),
    KEY_WORD("clean_key_word", 3.65f),
    KEY_TIGHT("clean_key_tight", 3.35f),
    KEY_LEGEND("clean_key_legend", 3.3f),
    KEY_ALPHA("clean_key_alpha", 3.0f)
}

/** Measures and draws calculator text without shadows using the active typography's font faces. */
object LcdText {
    /** Installed by the Minecraft adapter at startup. */
    lateinit var metrics: LcdFontMetrics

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
    ): Int = if (text.isEmpty()) 0 else metrics.width(glyphs(text), face.font(typography))

    /** Visible ink width in GUI units, stripping the pixel bitmap trailing gap only in Pixel mode. */
    fun inkWidth(
        text: String,
        face: LcdFace = LcdFace.SMALL,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ): Int = (width(text, face, typography) - trailingGap(typography)).coerceAtLeast(0)

    /** Sub-GUI-unit advance for exact centering of Clean shell/version text. */
    fun widthFloat(text: String, face: LcdFace, typography: CalculatorTypography): Float =
        if (text.isEmpty()) 0f else metrics.widthFloat(glyphs(text), face.font(typography))

    fun widthFloat(text: String, face: CleanShellFace): Float =
        if (text.isEmpty()) 0f else metrics.widthFloat(text, face.font)

    fun draw(
        canvas: LcdCanvas,
        text: String,
        x: Int,
        y: Int,
        color: Int,
        face: LcdFace = LcdFace.SMALL,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ) {
        if (text.isNotEmpty()) canvas.text(glyphs(text), face.font(typography), x, y, color)
    }

    fun drawFloat(
        canvas: LcdCanvas,
        text: String,
        x: Float,
        y: Float,
        color: Int,
        face: LcdFace,
        typography: CalculatorTypography
    ) {
        if (text.isNotEmpty()) canvas.text(glyphs(text), face.font(typography), x, y, color)
    }

    fun drawShell(
        canvas: LcdCanvas,
        text: String,
        x: Float,
        y: Float,
        color: Int,
        face: CleanShellFace
    ) {
        if (text.isNotEmpty()) canvas.text(text, face.font, x, y, color)
    }

    /** Unicode has no single character for x̄, so the fonts keep it in their private area. */
    private const val X_BAR = "\uE000"

    private fun glyphs(text: String): String = CalculatorTokens.readable(text).replace("x̄", X_BAR)
}
