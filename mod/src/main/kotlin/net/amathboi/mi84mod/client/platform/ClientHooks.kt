package net.amathboi.mi84mod.client.platform

import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.screens.Screen

/**
 * Everything the client takes from its mod loader. Each loader implements this in its own package below this
 * one (`fabric`, ...), which the other loaders' builds leave out; the rest of the mod does not name a loader.
 */
interface ClientHooks : Platform {
    fun registerKey(mapping: KeyMapping): KeyMapping

    /** Runs [action] once every mod is set up. */
    fun onClientStarted(action: () -> Unit)

    /** Runs [action] at the end of every client tick. */
    fun onClientTick(action: (Minecraft) -> Unit)

    /** Runs [action] after a screen was set up, also when it is set up again after a resize. */
    fun onScreenReady(action: (Minecraft, Screen) -> Unit)

    /** Reports what happens on [screen] until it is closed or set up again. */
    fun listen(screen: Screen, listener: ScreenListener)

    /** Widgets on [screen], including those that are drawn but take no input. */
    fun widgets(screen: Screen): List<AbstractWidget>

    /** Draws [widget] on [screen] above the earlier ones and gives it input and narration. */
    fun addWidget(screen: Screen, widget: AbstractWidget)

    companion object {
        lateinit var current: ClientHooks
            private set

        fun install(hooks: ClientHooks) {
            current = hooks
            Platform.install(hooks)
        }
    }
}

/** Input and drawing of one screen. A function that starts with `allow` returns false to keep the event from the screen. */
interface ScreenListener {
    fun beforeRender()
    fun allowKeyPress(key: Int, scancode: Int, modifiers: Int): Boolean
    fun afterKeyRelease(key: Int, scancode: Int, modifiers: Int)
    fun allowMouseClick(mouseX: Double, mouseY: Double, button: Int): Boolean

    /** A click that every listener allowed, just before the screen gets it. */
    fun beforeMouseClick(mouseX: Double, mouseY: Double, button: Int)
    fun allowMouseRelease(button: Int): Boolean
    fun removed()
}
