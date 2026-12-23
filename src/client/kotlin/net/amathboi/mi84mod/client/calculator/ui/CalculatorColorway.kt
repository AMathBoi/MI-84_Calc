package net.amathboi.mi84mod.client.calculator.ui

/**
 * Shell colorway. Only the static shell art and presentation chrome change: geometry, hitboxes,
 * key legends, the LCD and plot colors are identical in every colorway. [id] is the stable value
 * stored in the UI preference file; an unknown or missing id loads [DEFAULT].
 */
enum class CalculatorColorway(val id: String) {
    TRADITIONAL_WHITE("white"),
    BLACK("black"),
    GRAPHITE("graphite");

    companion object {
        val DEFAULT = TRADITIONAL_WHITE

        fun fromId(id: String?): CalculatorColorway =
            entries.firstOrNull { it.id == id?.trim()?.lowercase() } ?: DEFAULT
    }
}

/**
 * LCD ink for a function or stat-plot color identity. The identities (Y1 blue, Y2 red, ...) are
 * unchanged; pale identities are drawn as a darker shade of the same hue so that thin plot lines,
 * trace cursors and Y= swatches stay readable on the light LCD. Unknown colors pass through.
 */
object LcdPlotInk {
    private val inks = mapOf(
        0xFF55AAFF.toInt() to 0xFF1F5FD0.toInt(), // blue
        0xFFFF5555.toInt() to 0xFFC81E1E.toInt(), // red
        0xFF55FF55.toInt() to 0xFF167A22.toInt(), // green
        0xFFFFAA00.toInt() to 0xFFB25A00.toInt(), // orange
        0xFFAA55FF.toInt() to 0xFF7A2FD0.toInt(), // purple
        0xFF55FFFF.toInt() to 0xFF00808C.toInt(), // cyan
        0xFFFF55AA.toInt() to 0xFFC8287A.toInt(), // pink
        0xFFFFFF55.toInt() to 0xFF7F6E00.toInt(), // yellow
        0xFFAAAAAA.toInt() to 0xFF5A5F63.toInt() // gray
    )

    fun forIdentity(color: Int): Int = inks[color] ?: color
}
