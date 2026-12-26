package net.amathboi.mi84mod.client.platform.fabric

import java.nio.file.Path
import net.amathboi.mi84mod.client.Mi84Client
import net.amathboi.mi84mod.client.platform.ClientHooks
import net.amathboi.mi84mod.client.platform.ScreenListener
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
//? if >=26.4 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
*///?} else {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper
//?}
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents
import net.fabricmc.fabric.api.client.screen.v1.Screens
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.screens.Screen

/** Fabric's entrypoint, named in `fabric.mod.json`. */
object FabricClient : ClientModInitializer {
    override fun onInitializeClient() = Mi84Client.start(FabricHooks)
}

private object FabricHooks : ClientHooks {
    private val loader = FabricLoader.getInstance()

    override val configDir: Path get() = loader.configDir
    override val modVersion: String? =
        loader.getModContainer("mi84_calc").map { it.metadata.version.friendlyString }.orElse(null)

    override fun isModLoaded(id: String): Boolean = loader.isModLoaded(id)

    override fun registerKey(mapping: KeyMapping): KeyMapping =
        //? if >=26.4 {
        /*KeyMappingHelper.registerKeyMapping(mapping)
        *///?} else {
        KeyBindingHelper.registerKeyBinding(mapping)
        //?}

    override fun onClientStarted(action: () -> Unit) = ClientLifecycleEvents.CLIENT_STARTED.register { action() }

    override fun onClientTick(action: (Minecraft) -> Unit) = ClientTickEvents.END_CLIENT_TICK.register { action(it) }

    override fun onScreenReady(action: (Minecraft, Screen) -> Unit) =
        ScreenEvents.AFTER_INIT.register { client, screen, _, _ -> action(client, screen) }

    override fun listen(screen: Screen, listener: ScreenListener) {
        ScreenEvents.remove(screen).register { listener.removed() }
        //? if >=26.4 {
        /*ScreenEvents.beforeExtract(screen).register { _, _ -> listener.beforeRender() }
        ScreenKeyboardEvents.allowKeyPress(screen).register { _, event -> listener.allowKeyPress(event.key(), event.keycode(), event.modifiers()) }
        ScreenKeyboardEvents.afterKeyRelease(screen).register { _, event -> listener.afterKeyRelease(event.key(), event.keycode(), event.modifiers()) }
        ScreenMouseEvents.allowMouseClick(screen).register { _, event -> listener.allowMouseClick(event.x(), event.y(), event.button()) }
        ScreenMouseEvents.beforeMouseClick(screen).register { _, event -> listener.beforeMouseClick(event.x(), event.y(), event.button()) }
        ScreenMouseEvents.allowMouseRelease(screen).register { _, event -> listener.allowMouseRelease(event.button()) }
        *///?} elif >=1.21.11 {
        /*ScreenEvents.beforeRender(screen).register { _, _, _, _, _ -> listener.beforeRender() }
        ScreenKeyboardEvents.allowKeyPress(screen).register { _, key -> listener.allowKeyPress(key.key(), key.scancode(), key.modifiers()) }
        ScreenKeyboardEvents.afterKeyRelease(screen).register { _, key -> listener.afterKeyRelease(key.key(), key.scancode(), key.modifiers()) }
        ScreenMouseEvents.allowMouseClick(screen).register { _, click -> listener.allowMouseClick(click.x(), click.y(), click.button()) }
        ScreenMouseEvents.beforeMouseClick(screen).register { _, click -> listener.beforeMouseClick(click.x(), click.y(), click.button()) }
        ScreenMouseEvents.allowMouseRelease(screen).register { _, click -> listener.allowMouseRelease(click.button()) }
        *///?} else {
        ScreenEvents.beforeRender(screen).register { _, _, _, _, _ -> listener.beforeRender() }
        ScreenKeyboardEvents.allowKeyPress(screen).register { _, key, scancode, modifiers -> listener.allowKeyPress(key, scancode, modifiers) }
        ScreenKeyboardEvents.afterKeyRelease(screen).register { _, key, scancode, modifiers -> listener.afterKeyRelease(key, scancode, modifiers) }
        ScreenMouseEvents.allowMouseClick(screen).register { _, mouseX, mouseY, button -> listener.allowMouseClick(mouseX, mouseY, button) }
        ScreenMouseEvents.beforeMouseClick(screen).register { _, mouseX, mouseY, button -> listener.beforeMouseClick(mouseX, mouseY, button) }
        ScreenMouseEvents.allowMouseRelease(screen).register { _, _, _, button -> listener.allowMouseRelease(button) }
        //?}
    }

    override fun widgets(screen: Screen): MutableList<AbstractWidget> =
        //? if >=26.4 {
        /*Screens.getWidgets(screen)
        *///?} else {
        Screens.getButtons(screen)
        //?}

    override fun addWidget(screen: Screen, widget: AbstractWidget) {
        widgets(screen).add(widget)
    }
}
