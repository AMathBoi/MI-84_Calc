package net.amathboi.mi84mod.client.compat.emi

import dev.emi.emi.api.EmiApi
import dev.emi.emi.api.EmiPlugin
import dev.emi.emi.api.EmiRegistry
import dev.emi.emi.api.widget.Bounds
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.compat.RecipeViewer
import net.amathboi.mi84mod.client.compat.RecipeViewerMod
import net.amathboi.mi84mod.client.compat.RecipeViewers

/** Loaded only by EMI (entrypoint `emi`, or its annotation on Forge and NeoForge): its panels leave out the calculator's areas. */
//? if forge || neoforge
//@dev.emi.emi.api.EmiEntrypoint
class EmiCalculatorPlugin : EmiPlugin {
    override fun register(registry: EmiRegistry) {
        registry.addGenericExclusionArea { _, consumer ->
            RecipeViewers.areasToAvoid(RecipeViewerMod.EMI).forEach {
                consumer.accept(Bounds(it.left, it.top, it.right - it.left, it.bottom - it.top))
            }
        }
        RecipeViewers.bridge.connect(RecipeViewerMod.EMI, EmiViewer)
    }
}

private object EmiViewer : RecipeViewer {
    override val searchFocused: Boolean get() = EmiApi.isSearchFocused()

    /** EMI's API does not say where its item index is; by default it is on the right. */
    override val listSide: CalculatorDock? = null

    /** The settings and recipe tree buttons at the bottom left. */
    override fun fixedControls(screenWidth: Int, screenHeight: Int, container: GuiRect): List<GuiRect> =
        listOf(GuiRect(2, screenHeight - 22, 44, screenHeight - 2))
}
