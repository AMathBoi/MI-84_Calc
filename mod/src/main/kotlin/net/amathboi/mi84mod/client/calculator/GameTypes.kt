package net.amathboi.mi84mod.client.calculator

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
//? if >=1.21.11 {
/*import com.mojang.blaze3d.platform.Window
import net.minecraft.CrashReport
import net.minecraft.ReportedException
import net.minecraft.client.KeyMapping
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.InputQuirks
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.MouseButtonInfo
import net.minecraft.network.chat.Component
*///?}

/*
 * What the calculator's screens and widgets are made of up to 1.21.11. Minecraft 1.21.11 wraps input in event
 * objects, so here GameScreen and GameWidget unwrap them to plain values; from 26.4 on Minecraft26.kt replaces
 * this file with the same names and extensions.
 */
typealias GuiGraphics = net.minecraft.client.gui.GuiGraphics

//? if >=1.21.11 {
/*/** A widget that gets its input as plain values on 1.21.11. */
abstract class GameWidget(x: Int, y: Int, width: Int, height: Int, message: Component) : AbstractWidget(x, y, width, height, message) {
    open fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean = false
    open fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean = false
    open fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean = false
    open fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean = false
    open fun charTyped(codePoint: Char, modifiers: Int): Boolean = false

    final override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean =
        mouseClicked(event.x(), event.y(), event.button())

    final override fun mouseReleased(event: MouseButtonEvent): Boolean = mouseReleased(event.x(), event.y(), event.button())

    final override fun keyPressed(event: KeyEvent): Boolean = keyPressed(event.key(), event.scancode(), event.modifiers())

    final override fun keyReleased(event: KeyEvent): Boolean = keyReleased(event.key(), event.scancode(), event.modifiers())

    final override fun charTyped(event: CharacterEvent): Boolean = event.anyChar(::charTyped)
}

/** A screen that gets its keys as plain values on 1.21.11. */
abstract class GameScreen(title: Component) : Screen(title) {
    open fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean = super.keyPressed(KeyEvent(keyCode, scanCode, modifiers))

    open fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean = super.keyReleased(KeyEvent(keyCode, scanCode, modifiers))

    open fun charTyped(codePoint: Char, modifiers: Int): Boolean = super.charTyped(CharacterEvent(codePoint.code, modifiers))

    final override fun keyPressed(event: KeyEvent): Boolean = keyPressed(event.key(), event.scancode(), event.modifiers())

    final override fun keyReleased(event: KeyEvent): Boolean = keyReleased(event.key(), event.scancode(), event.modifiers())

    final override fun charTyped(event: CharacterEvent): Boolean = event.anyChar(::charTyped)
}
*///?} else {
typealias GameScreen = net.minecraft.client.gui.screens.Screen
typealias GameWidget = net.minecraft.client.gui.components.AbstractWidget
//?}

/** What the game does by itself with mouse clicks before 26.4, and the calculator has to follow. */
internal object GameInput {
    /** On a Mac the game takes Control and the left button for the right one. */
    val controlClicksRight: Boolean
        //? if >=1.21.11 {
        /*get() = InputQuirks.SIMULATE_RIGHT_CLICK_WITH_LONG_LEFT_CLICK
        *///?} else {
        get() = Minecraft.ON_OSX
        //?}

    /** Runs a mouse click on [screen] and reports a failure the way the game does. */
    fun clickOn(screen: Screen, click: () -> Unit) {
        //? if >=1.21.11 {
        /*try {
            click()
        } catch (failure: Throwable) {
            val report = CrashReport.forThrowable(failure, "mouseClicked event handler")
            screen.fillCrashDetails(report)
            throw ReportedException(report)
        }
        *///?} else {
        Screen.wrapScreenError({ click() }, "mouseClicked event handler", screen.javaClass.canonicalName)
        //?}
    }
}

//? if >=1.21.11 {
/*// Characters beyond the 16-bit ones arrive as one event; 1.21.1 sent their two halves.
private fun CharacterEvent.anyChar(typed: (Char, Int) -> Boolean): Boolean =
    Character.toChars(codepoint()).map { typed(it, modifiers()) }.any { it }

internal val Window.window: Long get() = handle()

internal fun KeyMapping.matches(keyCode: Int, scanCode: Int): Boolean = matches(KeyEvent(keyCode, scanCode, 0))

internal fun GuiEventListener.keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
    keyPressed(KeyEvent(keyCode, scanCode, modifiers))

internal fun GuiEventListener.mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean =
    mouseClicked(MouseButtonEvent(mouseX, mouseY, MouseButtonInfo(button, 0)), false)
*///?}
