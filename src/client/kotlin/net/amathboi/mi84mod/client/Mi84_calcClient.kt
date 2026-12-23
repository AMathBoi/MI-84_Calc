package net.amathboi.mi84mod.client

import net.amathboi.mi84mod.client.calculator.CalculatorHelpScreen
import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar
import net.amathboi.mi84mod.client.calculator.CalculatorKeyMappings
import net.amathboi.mi84mod.client.calculator.CalculatorScreen
import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen

object Mi84_calcClient : ClientModInitializer {
    override fun onInitializeClient() {
        CalculatorKeyMappings.register()

        // Gameplay only: key mappings receive clicks only while no screen (chat, sign, book,
        // search or any other text entry) is open, so the calculator never opens from text input.
        ClientTickEvents.END_CLIENT_TICK.register { client ->
            while (CalculatorKeyMappings.toggleCalculator.consumeClick()) {
                if (client.screen == null && client.player != null) {
                    client.setScreen(CalculatorHelpScreen.wrapFirstOpen(CalculatorScreen(returnToInventory = false)))
                }
            }
            // Screen-only controls act inside calculator/inventory screens; drain gameplay presses.
            CalculatorKeyMappings.drainScreenOnlyClicks()
            CalculatorSession.existing?.controller?.tick(shown = isCalculatorShown(client.screen))
        }

        ScreenEvents.AFTER_INIT.register { client, screen, _, _ ->
            // In Creative, InventoryScreen.init() replaces itself with the Creative screen before this
            // event reaches the superseded one; only the live screen gets a sidecar.
            if (client.screen !== screen) return@register
            when (screen) {
                is InventoryScreen -> CalculatorInventorySidecar.attach(screen)
                is CreativeModeInventoryScreen -> CalculatorInventorySidecar.attach(screen)
            }
        }
    }

    private fun isCalculatorShown(screen: Screen?): Boolean = when (screen) {
        is CalculatorScreen -> true
        is EffectRenderingInventoryScreen<*> ->
            CalculatorSession.shared.sidecarOpen && CalculatorInventorySidecar.frame(screen) != null
        else -> false
    }
}
