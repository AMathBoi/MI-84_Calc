package net.amathboi.mi84mod.client.calculator

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.Minecraft
//? if >=26.4 {
/*import org.lwjgl.sdl.SDLKeyboard
import org.lwjgl.sdl.SDLMouse
import org.lwjgl.sdl.SDLScancode
*///?} else {
import org.lwjgl.glfw.GLFW
//?}

/**
 * The key, modifier and mouse button numbers of the running game. Up to 1.21 they are GLFW's, and every key event
 * has a key and a scancode. From 26.4 on they are SDL's: there the key is the physical one, and the second number
 * that goes with it everywhere is the key code the keyboard layout gives it.
 */
object GameKeys {
    //? if >=26.4 {
    /*const val TAB = InputConstants.KEY_TAB
    const val ESCAPE = InputConstants.KEY_ESCAPE
    const val ENTER = InputConstants.KEY_RETURN
    const val SPACE = InputConstants.KEY_SPACE
    const val BACKSPACE = InputConstants.KEY_BACKSPACE
    const val DELETE = InputConstants.KEY_DELETE
    const val HOME = InputConstants.KEY_HOME
    const val LEFT = InputConstants.KEY_LEFT
    const val RIGHT = InputConstants.KEY_RIGHT
    const val UP = InputConstants.KEY_UP
    const val DOWN = InputConstants.KEY_DOWN
    const val A = InputConstants.KEY_A
    const val H = InputConstants.KEY_H
    const val K = InputConstants.KEY_K
    const val N = InputConstants.KEY_N
    const val Z = InputConstants.KEY_Z
    const val F6 = InputConstants.KEY_F6
    const val F7 = InputConstants.KEY_F7
    const val PRINT_SCREEN = InputConstants.KEY_PRINTSCREEN
    const val PAUSE = InputConstants.KEY_PAUSE
    const val MENU = SDLScancode.SDL_SCANCODE_APPLICATION

    const val KP_0 = InputConstants.KEY_NUMPAD0
    const val KP_1 = InputConstants.KEY_NUMPAD1
    const val KP_2 = InputConstants.KEY_NUMPAD2
    const val KP_3 = InputConstants.KEY_NUMPAD3
    const val KP_4 = InputConstants.KEY_NUMPAD4
    const val KP_5 = InputConstants.KEY_NUMPAD5
    const val KP_6 = InputConstants.KEY_NUMPAD6
    const val KP_7 = InputConstants.KEY_NUMPAD7
    const val KP_8 = InputConstants.KEY_NUMPAD8
    const val KP_9 = InputConstants.KEY_NUMPAD9
    const val KP_ENTER = InputConstants.KEY_NUMPADENTER
    const val KP_DECIMAL = SDLScancode.SDL_SCANCODE_KP_PERIOD
    const val KP_ADD = SDLScancode.SDL_SCANCODE_KP_PLUS
    const val KP_SUBTRACT = SDLScancode.SDL_SCANCODE_KP_MINUS
    const val KP_MULTIPLY = SDLScancode.SDL_SCANCODE_KP_MULTIPLY
    const val KP_DIVIDE = SDLScancode.SDL_SCANCODE_KP_DIVIDE

    const val LEFT_SHIFT = InputConstants.KEY_LSHIFT
    const val RIGHT_SHIFT = InputConstants.KEY_RSHIFT
    const val LEFT_CONTROL = InputConstants.KEY_LCONTROL
    const val RIGHT_CONTROL = InputConstants.KEY_RCONTROL
    const val LEFT_ALT = InputConstants.KEY_LALT
    const val RIGHT_ALT = InputConstants.KEY_RALT
    const val LEFT_SUPER = InputConstants.KEY_LGUI
    const val RIGHT_SUPER = InputConstants.KEY_RGUI
    const val CAPS_LOCK = InputConstants.KEY_CAPSLOCK
    const val NUM_LOCK = InputConstants.KEY_NUMLOCK
    const val SCROLL_LOCK = InputConstants.KEY_SCROLLLOCK

    const val MOD_SHIFT = InputConstants.MOD_SHIFT
    const val MOD_CONTROL = InputConstants.MOD_CONTROL
    const val MOD_ALT = InputConstants.MOD_ALT
    const val MOD_SUPER = InputConstants.MOD_SUPER

    const val MOUSE_LEFT = InputConstants.MOUSE_BUTTON_LEFT
    const val MOUSE_RIGHT = InputConstants.MOUSE_BUTTON_RIGHT

    fun isFunctionKey(key: Int): Boolean =
        key in InputConstants.KEY_F1..InputConstants.KEY_F12 || key in InputConstants.KEY_F13..InputConstants.KEY_F24

    // Asked for the physical key, because the key code of an event stands for a Latin letter on every layout.
    fun printedCharacter(key: Int, scancode: Int): Char? =
        SDLKeyboard.SDL_GetKeyFromScancode(key, 0.toShort(), false)
            .takeIf { it > ' '.code && it <= Char.MAX_VALUE.code }?.toChar()

    fun isNarratorShortcut(key: Int, scancode: Int, modifiers: Int): Boolean =
        scancode == 'b'.code && (modifiers and MOD_CONTROL) != 0

    fun isLeftMouseHeld(): Boolean = (SDLMouse.SDL_GetMouseState(null, null) and SDLMouse.SDL_BUTTON_LMASK) != 0
    *///?} else {
    const val TAB = GLFW.GLFW_KEY_TAB
    const val ESCAPE = GLFW.GLFW_KEY_ESCAPE
    const val ENTER = GLFW.GLFW_KEY_ENTER
    const val SPACE = GLFW.GLFW_KEY_SPACE
    const val BACKSPACE = GLFW.GLFW_KEY_BACKSPACE
    const val DELETE = GLFW.GLFW_KEY_DELETE
    const val HOME = GLFW.GLFW_KEY_HOME
    const val LEFT = GLFW.GLFW_KEY_LEFT
    const val RIGHT = GLFW.GLFW_KEY_RIGHT
    const val UP = GLFW.GLFW_KEY_UP
    const val DOWN = GLFW.GLFW_KEY_DOWN
    const val A = GLFW.GLFW_KEY_A
    const val H = GLFW.GLFW_KEY_H
    const val K = GLFW.GLFW_KEY_K
    const val N = GLFW.GLFW_KEY_N
    const val Z = GLFW.GLFW_KEY_Z
    const val F6 = GLFW.GLFW_KEY_F6
    const val F7 = GLFW.GLFW_KEY_F7
    const val PRINT_SCREEN = GLFW.GLFW_KEY_PRINT_SCREEN
    const val PAUSE = GLFW.GLFW_KEY_PAUSE
    const val MENU = GLFW.GLFW_KEY_MENU

    const val KP_0 = GLFW.GLFW_KEY_KP_0
    const val KP_1 = GLFW.GLFW_KEY_KP_1
    const val KP_2 = GLFW.GLFW_KEY_KP_2
    const val KP_3 = GLFW.GLFW_KEY_KP_3
    const val KP_4 = GLFW.GLFW_KEY_KP_4
    const val KP_5 = GLFW.GLFW_KEY_KP_5
    const val KP_6 = GLFW.GLFW_KEY_KP_6
    const val KP_7 = GLFW.GLFW_KEY_KP_7
    const val KP_8 = GLFW.GLFW_KEY_KP_8
    const val KP_9 = GLFW.GLFW_KEY_KP_9
    const val KP_ENTER = GLFW.GLFW_KEY_KP_ENTER
    const val KP_DECIMAL = GLFW.GLFW_KEY_KP_DECIMAL
    const val KP_ADD = GLFW.GLFW_KEY_KP_ADD
    const val KP_SUBTRACT = GLFW.GLFW_KEY_KP_SUBTRACT
    const val KP_MULTIPLY = GLFW.GLFW_KEY_KP_MULTIPLY
    const val KP_DIVIDE = GLFW.GLFW_KEY_KP_DIVIDE

    const val LEFT_SHIFT = GLFW.GLFW_KEY_LEFT_SHIFT
    const val RIGHT_SHIFT = GLFW.GLFW_KEY_RIGHT_SHIFT
    const val LEFT_CONTROL = GLFW.GLFW_KEY_LEFT_CONTROL
    const val RIGHT_CONTROL = GLFW.GLFW_KEY_RIGHT_CONTROL
    const val LEFT_ALT = GLFW.GLFW_KEY_LEFT_ALT
    const val RIGHT_ALT = GLFW.GLFW_KEY_RIGHT_ALT
    const val LEFT_SUPER = GLFW.GLFW_KEY_LEFT_SUPER
    const val RIGHT_SUPER = GLFW.GLFW_KEY_RIGHT_SUPER
    const val CAPS_LOCK = GLFW.GLFW_KEY_CAPS_LOCK
    const val NUM_LOCK = GLFW.GLFW_KEY_NUM_LOCK
    const val SCROLL_LOCK = GLFW.GLFW_KEY_SCROLL_LOCK

    const val MOD_SHIFT = GLFW.GLFW_MOD_SHIFT
    const val MOD_CONTROL = GLFW.GLFW_MOD_CONTROL
    const val MOD_ALT = GLFW.GLFW_MOD_ALT
    const val MOD_SUPER = GLFW.GLFW_MOD_SUPER

    const val MOUSE_LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT
    const val MOUSE_RIGHT = GLFW.GLFW_MOUSE_BUTTON_RIGHT

    fun isFunctionKey(key: Int): Boolean = key in GLFW.GLFW_KEY_F1..GLFW.GLFW_KEY_F25

    fun printedCharacter(key: Int, scancode: Int): Char? = GLFW.glfwGetKeyName(key, scancode)?.singleOrNull()

    fun isNarratorShortcut(key: Int, scancode: Int, modifiers: Int): Boolean =
        key == GLFW.GLFW_KEY_B && (modifiers and MOD_CONTROL) != 0

    fun isLeftMouseHeld(): Boolean =
        GLFW.glfwGetMouseButton(Minecraft.getInstance().window.window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS
    //?}

    fun isDebugKeyHeld(): Boolean {
        val minecraft = Minecraft.getInstance()
        //? if >=26.4 {
        /*return minecraft.options.keyDebugModifier.isDown
        *///?} elif >=1.21.11 {
        /*val key = InputConstants.getKey(minecraft.options.keyDebugModifier.saveString())
        return key.type == InputConstants.Type.KEYSYM && key != InputConstants.UNKNOWN &&
            InputConstants.isKeyDown(minecraft.window, key.value)
        *///?} else {
        return InputConstants.isKeyDown(minecraft.window.window, GLFW.GLFW_KEY_F3)
        //?}
    }

    /** True when the key types an ASCII letter A-Z on the current layout, or is one where the layout names none. */
    fun isLetter(key: Int, scancode: Int): Boolean =
        printedCharacter(key, scancode)?.let { it in 'a'..'z' || it in 'A'..'Z' } ?: (key in A..Z)
}
