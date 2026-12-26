package net.amathboi.mi84mod.client

import net.amathboi.mi84mod.client.calculator.CalculatorHelpScreen
import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar
import net.amathboi.mi84mod.client.calculator.CalculatorKeyMappings
import net.amathboi.mi84mod.client.calculator.CalculatorScreen
import net.amathboi.mi84mod.client.calculator.CalculatorScreenAreas
import net.amathboi.mi84mod.client.calculator.LcdText
import net.amathboi.mi84mod.client.calculator.MinecraftFonts
//? if >=26.4 {
/*import net.amathboi.mi84mod.client.calculator.screen
import net.amathboi.mi84mod.client.calculator.setScreen
*///?}
import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.compat.InvMoveSupport
import net.amathboi.mi84mod.client.compat.ReplacementInventories
import net.amathboi.mi84mod.client.platform.ClientHooks
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import org.slf4j.LoggerFactory

/** The mod on every loader: the loader's entrypoint calls [start] with its own [ClientHooks]. */
object Mi84Client {
    private val logger = LoggerFactory.getLogger("mi84_calc")

    fun start(hooks: ClientHooks) {
        logger.info("Loading MI-84 Calculator")
        ClientHooks.install(hooks)
        LcdText.metrics = MinecraftFonts
        CalculatorKeyMappings.register()
        // Once every mod is set up, so that none of its classes loads earlier than it would by itself.
        hooks.onClientStarted { InvMoveSupport.connect() }

        // Gameplay only: key mappings receive clicks only while no screen (chat, sign, book,
        // search or any other text entry) is open, so the calculator never opens from text input.
        hooks.onClientTick { client ->
            while (CalculatorKeyMappings.toggleCalculator.consumeClick()) {
                if (client.screen == null && client.player != null) {
                    client.setScreen(CalculatorHelpScreen.wrapFirstOpen(CalculatorScreen()))
                }
            }
            // Screen-only controls act inside calculator/inventory screens; drain gameplay presses.
            CalculatorKeyMappings.drainScreenOnlyClicks()
            CalculatorSession.existing?.controller?.tick(shown = isCalculatorShown(client.screen))
        }

        hooks.onScreenReady { client, screen ->
            // In Creative, InventoryScreen.init() replaces itself with the Creative screen before this
            // event reaches the superseded one; only the live screen gets a sidecar.
            if (client.screen === screen) attachCalculator(screen)
        }
    }

    private fun attachCalculator(screen: Screen) = when (screen) {
        is InventoryScreen -> CalculatorInventorySidecar.attach(screen)
        is CreativeModeInventoryScreen -> CalculatorInventorySidecar.attach(screen)
        is AbstractContainerScreen<*> -> if (ReplacementInventories.isSupported(screen)) CalculatorInventorySidecar.attach(screen) else Unit
        else -> Unit
    }

    private fun isCalculatorShown(screen: Screen?): Boolean =
        screen is CalculatorScreen || (screen != null && CalculatorScreenAreas.isCalculatorShown(screen))
}
