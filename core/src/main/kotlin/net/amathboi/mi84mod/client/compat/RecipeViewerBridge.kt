package net.amathboi.mi84mod.client.compat

import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.GuiRect

/** The optional recipe viewers the calculator works beside. */
enum class RecipeViewerMod { JEI, REI, EMI }

/** What the calculator needs to know about one loaded recipe viewer, without any of its types. */
interface RecipeViewer {
    /** True while typed characters go into the viewer's own search box. */
    val searchFocused: Boolean

    /** The side of the viewer's item list, or null when it does not say. */
    val listSide: CalculatorDock?

    /**
     * Buttons and fields that do not make room for the calculator. They may depend on the screen, the
     * [container] and the viewer's settings, never on where the calculator is: that way neither can push the
     * other around in turn.
     */
    fun fixedControls(screenWidth: Int, screenHeight: Int, container: GuiRect): List<GuiRect>
}

/**
 * The loaded recipe viewers. Each one is connected only by its own plugin, which only that viewer loads, so
 * without viewers this stays empty and none of their classes is touched.
 */
class RecipeViewerBridge(onFailure: (RecipeViewerMod, Throwable) -> Unit) :
    OptionalModBridge<RecipeViewerMod, RecipeViewer>(onFailure) {

    /** True when [mod] draws its own lists. EMI takes over for JEI, which then draws nothing. */
    override fun isActive(mod: RecipeViewerMod): Boolean =
        super.isActive(mod) && !(mod == RecipeViewerMod.JEI && super.isActive(RecipeViewerMod.EMI))

    val searchFocused: Boolean get() = active { it.searchFocused }.any { it }

    /** The one side all active viewers name for their item list; null when they name none or disagree. */
    val listSide: CalculatorDock? get() = active { it.listSide }.filterNotNull().distinct().singleOrNull()

    fun fixedControls(screenWidth: Int, screenHeight: Int, container: GuiRect): List<GuiRect> =
        active { it.fixedControls(screenWidth, screenHeight, container) }.flatten()
}
