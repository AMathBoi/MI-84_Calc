package net.amathboi.mi84mod.client.compat

import net.amathboi.mi84mod.client.calculator.CalculatorScreenAreas
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import org.slf4j.LoggerFactory

/** The running game's recipe viewers, and what their plugins ask the calculator for. */
object RecipeViewers {
    private val logger = LoggerFactory.getLogger("mi84_calc/compat")

    val bridge = RecipeViewerBridge { mod, cause ->
        logger.warn("Turned off the calculator's {} support, which does not work with the installed version", mod, cause)
    }

    /** Takes the focus from the search box of a viewer that would keep a press on the calculator it is shown. */
    var releaseSearch: () -> Unit = {}

    /** The areas [mod] must keep clear of on the open screen at this moment. */
    fun areasToAvoid(mod: RecipeViewerMod, asOneBlock: Boolean = false): List<GuiRect> =
        if (bridge.isActive(mod)) bridge.guarded(mod) { CalculatorScreenAreas.current(asOneBlock) }.orEmpty() else emptyList()
}
