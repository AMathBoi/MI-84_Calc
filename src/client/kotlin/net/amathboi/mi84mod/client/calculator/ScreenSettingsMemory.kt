package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.GraphLayout
import net.amathboi.mi84mod.client.calculator.ui.ScreenMode

/** How expressions are typed and shown. What is stored is the same in both, so that a change loses nothing. */
enum class MathDisplay(val label: String) {
    /** Fractions, roots and the templates of calculus as in print. */
    MATHPRINT("MathPrint"),

    /** One line of text. */
    CLASSIC("Classic")
}

/** How the LCD is divided and shows expressions. Older versions never see these choices; see [GraphTypeMemory]. */
object ScreenSettingsMemory {
    private const val MODE = "Screen"
    private const val MATH_DISPLAY = "Math Display"

    var mode = ScreenMode.FULL
        private set

    var mathDisplay = MathDisplay.MATHPRINT
        private set

    val classic: Boolean get() = mathDisplay == MathDisplay.CLASSIC

    /** The place of the graph, whose pixels ΔX, the zooms and the cursors count. */
    val graph: GraphLayout get() = mode.graph

    init {
        load()
    }

    /** Keeps the window, whose ΔX then follows the pixels of the new place. */
    fun select(chosen: ScreenMode) {
        if (chosen == mode) return
        mode = chosen
        GraphTypeMemory.store(mapOf(MODE to chosen.name))
        WindowSettingsMemory.fitSteps()
    }

    fun select(chosen: MathDisplay) {
        if (chosen == mathDisplay) return
        mathDisplay = chosen
        GraphTypeMemory.store(mapOf(MATH_DISPLAY to chosen.name))
    }

    private fun load() {
        mode = ScreenMode.entries.firstOrNull { it.name == GraphTypeMemory.stored(MODE) } ?: ScreenMode.FULL
        mathDisplay = MathDisplay.entries.firstOrNull { it.name == GraphTypeMemory.stored(MATH_DISPLAY) } ?: MathDisplay.MATHPRINT
    }
}
