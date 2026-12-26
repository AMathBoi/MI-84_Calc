/*!stonecutter-disabled
package net.amathboi.mi84mod.client.calculator

import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.MouseButtonInfo
import net.minecraft.network.chat.Component

/*
 * Minecraft 26.4 for code written against the screens of 1.21, left out of the builds for older versions. Input
 * events become the numbers they carry, and the few members that were renamed keep their names as extensions.
 * GameKeys explains the numbers.
 */

typealias GuiGraphics = GuiGraphicsExtractor

/** A [Screen] with the input and drawing functions it had in 1.21. */
abstract class GameScreen(title: Component) : Screen(title) {
    open fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) = super.extractRenderState(guiGraphics)
    open fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean = super.keyPressed(KeyEvent(keyCode, scanCode, modifiers, false))
    open fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean = super.keyReleased(KeyEvent(keyCode, scanCode, modifiers, false))
    open fun charTyped(codePoint: Char, modifiers: Int): Boolean = super.charTyped(CharacterEvent(codePoint.code))

    final override fun extractRenderState(graphics: GuiGraphics) = render(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks())
    final override fun keyPressed(event: KeyEvent): Boolean = keyPressed(event.key(), event.keycode(), event.modifiers())
    final override fun keyReleased(event: KeyEvent): Boolean = keyReleased(event.key(), event.keycode(), event.modifiers())
    final override fun charTyped(event: CharacterEvent): Boolean = event.eachChar { charTyped(it, 0) }
}

/** An [AbstractWidget] with the input and drawing functions it had in 1.21. */
abstract class GameWidget(x: Int, y: Int, width: Int, height: Int, message: Component) : AbstractWidget(x, y, width, height, message) {
    abstract fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float)
    abstract fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean
    abstract fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean
    abstract fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean
    abstract fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean
    abstract fun charTyped(codePoint: Char, modifiers: Int): Boolean

    /** The game hides the pointer while a screen is used with the keyboard; nothing is under it then. */
    final override fun extractWidgetRenderState(graphics: GuiGraphics) {
        val pointerShown = !Minecraft.getInstance().lastInputType.isKeyboard || GameKeys.isLeftMouseHeld()
        renderWidget(
            graphics,
            if (pointerShown) graphics.mouseX() else NOWHERE,
            if (pointerShown) graphics.mouseY() else NOWHERE,
            graphics.partialTicks()
        )
    }

    final override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean = mouseClicked(event.x(), event.y(), event.button())
    final override fun mouseReleased(event: MouseButtonEvent): Boolean = mouseReleased(event.x(), event.y(), event.button())
    final override fun keyPressed(event: KeyEvent): Boolean = keyPressed(event.key(), event.keycode(), event.modifiers())
    final override fun keyReleased(event: KeyEvent): Boolean = keyReleased(event.key(), event.keycode(), event.modifiers())
    final override fun charTyped(event: CharacterEvent): Boolean = event.eachChar { charTyped(it, 0) }

    /** Without this the game reports keys but no characters: it asks the system for text only while something wants it. */
    override fun setFocused(focused: Boolean) {
        super.setFocused(focused)
        Minecraft.getInstance().onTextInputFocusChange(this, focused)
    }

    private companion object {
        const val NOWHERE = -1
    }
}

/** Characters outside the basic plane arrive as their two halves, as they did in 1.21. */
internal fun CharacterEvent.eachChar(type: (Char) -> Boolean): Boolean =
    Character.toChars(codepoint()).map(type).any { it }

val Minecraft.screen: Screen? get() = gui.screen()

fun Minecraft.setScreen(screen: Screen?) = gui.setScreen(screen)

val AbstractWidget.visible: Boolean get() = isVisible

fun KeyMapping.matches(key: Int, scancode: Int): Boolean = matches(KeyEvent(key, scancode, 0, false))

fun GuiEventListener.keyPressed(key: Int, scancode: Int, modifiers: Int): Boolean = keyPressed(KeyEvent(key, scancode, modifiers, false))

fun GuiEventListener.mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean =
    mouseClicked(MouseButtonEvent(mouseX, mouseY, MouseButtonInfo(button, 0)), false)
*/