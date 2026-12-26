package net.amathboi.mi84mod.client.calculator

/**
 * Everything the calculator draws with. Coordinates are local to the current [transformed] block, colors are
 * ARGB, and font and texture names are paths of the mod's own assets. Only the Minecraft adapter behind this
 * depends on the game version.
 */
interface LcdCanvas {
    fun fill(left: Int, top: Int, right: Int, bottom: Int, color: Int)

    /** Draws [text] in one of the mod's fonts, without a shadow. */
    fun text(text: String, font: String, x: Int, y: Int, color: Int)

    /** Like the whole-unit version, but may start between two units. */
    fun text(text: String, font: String, x: Float, y: Float, color: Int)

    /** Draws a region of a texture at its own size. */
    fun image(
        texture: String,
        x: Int,
        y: Int,
        u: Int,
        v: Int,
        width: Int,
        height: Int,
        textureWidth: Int,
        textureHeight: Int
    )

    /** Limits drawing to a rectangle inside the current one, until [popClip]. */
    fun pushClip(left: Int, top: Int, right: Int, bottom: Int)

    fun popClip()

    /** Runs [draw] with its origin moved to [x], [y] and its units scaled. */
    fun transformed(x: Float, y: Float, scale: Float, draw: () -> Unit)
}

/** A canvas that can also draw the game's own font and buttons, for screens around the calculator. */
interface GuiCanvas : LcdCanvas {
    val labelHeight: Int

    fun labelWidth(text: String): Int

    /** The start of [text] that fits in [maxWidth]. */
    fun labelStart(text: String, maxWidth: Int): String

    fun label(text: String, x: Int, y: Int, color: Int)

    /** An empty button in the game's current look. */
    fun buttonFace(x: Int, y: Int, width: Int, height: Int)
}

/** [text] shortened with an ellipsis where it is wider than [maxWidth]. */
fun GuiCanvas.ellipsize(text: String, maxWidth: Int): String =
    if (labelWidth(text) <= maxWidth) {
        text
    } else {
        labelStart(text, (maxWidth - labelWidth("...")).coerceAtLeast(0)) + "..."
    }

/** Measures text in the mod's fonts, also outside drawing. */
interface LcdFontMetrics {
    /** The advance in whole GUI units, as the game rounds it. */
    fun width(text: String, font: String): Int

    fun widthFloat(text: String, font: String): Float
}
