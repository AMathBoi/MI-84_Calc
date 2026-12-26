package net.amathboi.mi84mod.client.compat.jei

import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.gui.handlers.IGlobalGuiHandler
import mezz.jei.api.registration.IGuiHandlerRegistration
import mezz.jei.api.runtime.IJeiRuntime
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.compat.RecipeViewer
import net.amathboi.mi84mod.client.compat.RecipeViewerMod
import net.amathboi.mi84mod.client.compat.RecipeViewers
import net.minecraft.client.renderer.Rect2i
import net.minecraft.resources.ResourceLocation

/** Loaded only by JEI (entrypoint `jei_mod_plugin`, or its annotation on Forge and NeoForge): its lists leave out the calculator's areas. */
@JeiPlugin
class JeiCalculatorPlugin : IModPlugin {
    //? if >1.20.1 {
    override fun getPluginUid(): ResourceLocation = ResourceLocation.fromNamespaceAndPath("mi84_calc", "jei")
    //?} else
    //override fun getPluginUid(): ResourceLocation = ResourceLocation("mi84_calc", "jei")

    override fun registerGuiHandlers(registration: IGuiHandlerRegistration) {
        registration.addGlobalGuiHandler(object : IGlobalGuiHandler {
            override fun getGuiExtraAreas(): Collection<Rect2i> =
                RecipeViewers.areasToAvoid(RecipeViewerMod.JEI).map { Rect2i(it.left, it.top, it.right - it.left, it.bottom - it.top) }
        })
    }

    override fun onRuntimeAvailable(jeiRuntime: IJeiRuntime) {
        RecipeViewers.bridge.connect(RecipeViewerMod.JEI, JeiViewer(jeiRuntime))
    }

    override fun onRuntimeUnavailable() = RecipeViewers.bridge.disconnect(RecipeViewerMod.JEI)
}

private class JeiViewer(private val runtime: IJeiRuntime) : RecipeViewer {
    override val searchFocused: Boolean get() = runtime.ingredientListOverlay.hasKeyboardFocus()

    /** JEI's item list is always on the right, its bookmarks on the left. */
    override val listSide = CalculatorDock.RIGHT

    /** The bookmark and history buttons at the bottom left, and the search row with the settings button. */
    override fun fixedControls(screenWidth: Int, screenHeight: Int, container: GuiRect): List<GuiRect> {
        val top = screenHeight - EDGE - BUTTON
        val bottom = screenHeight - EDGE
        val searchRow = GuiRect(container.right + EDGE, top, screenWidth - EDGE, bottom)
        return listOfNotNull(
            GuiRect(EDGE, top, EDGE + TWO_BUTTONS, bottom).takeIf { it.right <= container.left - EDGE },
            searchRow.takeIf { it.right - it.left >= BUTTON }
        )
    }

    private companion object {
        const val EDGE = 6
        const val BUTTON = 20
        const val TWO_BUTTONS = 2 * BUTTON + 2
    }
}
