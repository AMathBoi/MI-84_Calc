package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.controller.CalculatorController
import net.amathboi.mi84mod.client.calculator.input.CalculatorInputEvent
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyboardAction
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyboardAdapter
import net.amathboi.mi84mod.client.calculator.input.KeyboardModifiers
import net.amathboi.mi84mod.client.calculator.input.KeyboardSpecialKey
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFocusState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFocusTarget
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationControl
import net.amathboi.mi84mod.client.calculator.ui.KeypadDirection
import org.lwjgl.glfw.GLFW

/**
 * Thin GLFW / Minecraft KeyMapping bridge into the pure [CalculatorKeyboardAdapter] and
 * [CalculatorFocusState]. Contains no calculator domain rules or view logic.
 */
class CalculatorKeyboardBridge(
    private val adapter: CalculatorKeyboardAdapter = CalculatorKeyboardAdapter()
) {
    private val heldForSound = mutableSetOf<Int>()
    private val heldActivationKeys = mutableSetOf<Int>()

    fun reset() {
        adapter.reset()
        heldForSound.clear()
        heldActivationKeys.clear()
    }

    fun handleFocusedKeyPress(
        controller: CalculatorController,
        focusState: CalculatorFocusState,
        frame: CalculatorFrame,
        keyboardInputEnabled: Boolean,
        wrapFocus: Boolean,
        keyCode: Int,
        scanCode: Int,
        glfwModifiers: Int,
        onActivateControl: (CalculatorPresentationControl) -> Unit,
        onFreshAction: () -> Unit,
        onFocusChanged: () -> Unit
    ): Boolean {
        focusState.reconcile(frame, keyboardInputEnabled)
        if (!focusState.isFocused || hasSystemModifier(glfwModifiers)) return false
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            val forward = (glfwModifiers and GLFW.GLFW_MOD_SHIFT) == 0
            val stayed = focusState.stepTab(frame, keyboardInputEnabled, forward, wrapFocus)
            reset()
            if (stayed) onFocusChanged()
            return stayed
        }
        return when (val target = focusState.target) {
            CalculatorFocusTarget.Entry -> if (!keyboardInputEnabled) {
                false
            } else {
                keyPressed(controller, keyCode, scanCode, glfwModifiers, onFreshAction)
            }
            is CalculatorFocusTarget.KeypadKey -> handleKeypadKey(
                controller, focusState, target.key, keyCode, onFreshAction, onFocusChanged
            )
            is CalculatorFocusTarget.Toolbar -> handleToolbarKey(
                focusState, frame, target.control, keyCode, onActivateControl, onFocusChanged
            )
            null -> false
        }
    }

    private fun handleKeypadKey(
        controller: CalculatorController,
        focusState: CalculatorFocusState,
        key: CalculatorKey,
        keyCode: Int,
        onFreshAction: () -> Unit,
        onFocusChanged: () -> Unit
    ): Boolean = when (keyCode) {
        GLFW.GLFW_KEY_UP -> { focusState.moveKeypad(KeypadDirection.UP); onFocusChanged(); true }
        GLFW.GLFW_KEY_DOWN -> { focusState.moveKeypad(KeypadDirection.DOWN); onFocusChanged(); true }
        GLFW.GLFW_KEY_LEFT -> { focusState.moveKeypad(KeypadDirection.LEFT); onFocusChanged(); true }
        GLFW.GLFW_KEY_RIGHT -> { focusState.moveKeypad(KeypadDirection.RIGHT); onFocusChanged(); true }
        GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
            if (heldActivationKeys.add(keyCode)) {
                controller.dispatch(CalculatorInputEvent(key))
                onFreshAction()
            }
            true
        }
        else -> !isModifierOnlyKey(keyCode) && !isSystemPassThroughKey(keyCode)
    }

    private fun handleToolbarKey(
        focusState: CalculatorFocusState,
        frame: CalculatorFrame,
        control: CalculatorPresentationControl,
        keyCode: Int,
        onActivateControl: (CalculatorPresentationControl) -> Unit,
        onFocusChanged: () -> Unit
    ): Boolean = when (keyCode) {
        GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_LEFT -> { focusState.moveToolbar(frame, -1); onFocusChanged(); true }
        GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_RIGHT -> { focusState.moveToolbar(frame, 1); onFocusChanged(); true }
        GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
            if (heldActivationKeys.add(keyCode) && frame.isControlAvailable(control)) {
                onActivateControl(control)
                onFocusChanged()
            }
            true
        }
        else -> !isModifierOnlyKey(keyCode) && !isSystemPassThroughKey(keyCode)
    }

    fun suppressNextChar() = adapter.suppressNextChar()

    fun shouldYieldPresentationKey(
        controller: CalculatorController,
        keyboardEntryActive: Boolean,
        keyCode: Int,
        scanCode: Int,
        glfwModifiers: Int
    ): Boolean = adapter.shouldYieldPresentationKey(
        keyId = keyCode,
        keyboardEntryActive = keyboardEntryActive,
        activeLayer = controller.effectiveModifierLayer(),
        modifiers = toModifiers(glfwModifiers),
        isAlphabeticKey = isAlphabeticKey(keyCode, scanCode)
    )

    fun keyPressed(
        controller: CalculatorController,
        keyCode: Int,
        scanCode: Int,
        glfwModifiers: Int,
        onFreshAction: () -> Unit = {}
    ): Boolean {
        val freshPress = heldForSound.add(keyCode)
        val result = adapter.onKeyPress(
            keyId = keyCode,
            isModifierOnlyKey = isModifierOnlyKey(keyCode),
            modifiers = toModifiers(glfwModifiers),
            shortcut = CalculatorKeyMappings.matchCalculatorShortcut(keyCode, scanCode),
            specialKey = toSpecialKey(keyCode),
            activeLayer = controller.effectiveModifierLayer(),
            isSystemPassThroughKey = isSystemPassThroughKey(keyCode),
            isAlphabeticKey = isAlphabeticKey(keyCode, scanCode)
        )
        result.action?.let {
            dispatchAction(controller, it)
            if (freshPress) onFreshAction()
        }
        return result.consumed
    }

    fun keyReleased(keyCode: Int) {
        heldForSound.remove(keyCode)
        heldActivationKeys.remove(keyCode)
        adapter.onKeyRelease(keyCode)
    }

    fun charTyped(
        controller: CalculatorController,
        codePoint: Char,
        glfwModifiers: Int,
        onFreshAction: () -> Unit = {}
    ): Boolean {
        val result = adapter.onCharTyped(
            character = codePoint,
            modifiers = toModifiers(glfwModifiers),
            activeLayer = controller.effectiveModifierLayer()
        )
        result.action?.let {
            dispatchAction(controller, it)
            onFreshAction()
        }
        return result.consumed
    }

    companion object {
        fun dispatchAction(
            controller: CalculatorController,
            action: CalculatorKeyboardAction,
        ) {
            when (action) {
                is CalculatorKeyboardAction.PressKey ->
                    controller.dispatch(CalculatorInputEvent(action.key))
                is CalculatorKeyboardAction.ExecuteCommand ->
                    controller.dispatchCommand(action.command)
            }
        }

        fun hasSystemModifier(glfwModifiers: Int): Boolean =
            (glfwModifiers and (GLFW.GLFW_MOD_CONTROL or GLFW.GLFW_MOD_ALT or GLFW.GLFW_MOD_SUPER)) != 0

        /** True when the key resolves to an ASCII letter A-Z on the current layout (or US fallback). */
        fun isAlphabeticKey(keyCode: Int, scanCode: Int): Boolean {
            val name = GLFW.glfwGetKeyName(keyCode, scanCode)
            if (name != null && name.length == 1) {
                val ch = name[0]
                return ch in 'a'..'z' || ch in 'A'..'Z'
            }
            return keyCode in GLFW.GLFW_KEY_A..GLFW.GLFW_KEY_Z
        }

        private fun toModifiers(glfwModifiers: Int): KeyboardModifiers = KeyboardModifiers(
            shift = (glfwModifiers and GLFW.GLFW_MOD_SHIFT) != 0,
            control = (glfwModifiers and GLFW.GLFW_MOD_CONTROL) != 0,
            alt = (glfwModifiers and GLFW.GLFW_MOD_ALT) != 0,
            superKey = (glfwModifiers and GLFW.GLFW_MOD_SUPER) != 0
        )

        fun isModifierOnlyKey(keyCode: Int): Boolean = when (keyCode) {
            GLFW.GLFW_KEY_LEFT_SHIFT,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            GLFW.GLFW_KEY_LEFT_CONTROL,
            GLFW.GLFW_KEY_RIGHT_CONTROL,
            GLFW.GLFW_KEY_LEFT_ALT,
            GLFW.GLFW_KEY_RIGHT_ALT,
            GLFW.GLFW_KEY_LEFT_SUPER,
            GLFW.GLFW_KEY_RIGHT_SUPER,
            GLFW.GLFW_KEY_CAPS_LOCK,
            GLFW.GLFW_KEY_NUM_LOCK,
            GLFW.GLFW_KEY_SCROLL_LOCK -> true
            else -> false
        }

        /**
         * Vanilla/OS function and accessibility keys pass through unless explicitly bound to a
         * calculator shortcut (shortcuts are matched before this check). Keeps F2 screenshot,
         * F3 debug, F11 fullscreen and Tab intact.
         */
        fun isSystemPassThroughKey(keyCode: Int): Boolean =
            keyCode in GLFW.GLFW_KEY_F1..GLFW.GLFW_KEY_F25 ||
                keyCode == GLFW.GLFW_KEY_PRINT_SCREEN ||
                keyCode == GLFW.GLFW_KEY_PAUSE ||
                keyCode == GLFW.GLFW_KEY_MENU ||
                keyCode == GLFW.GLFW_KEY_TAB ||
                keyCode == GLFW.GLFW_KEY_ESCAPE

        private fun toSpecialKey(keyCode: Int): KeyboardSpecialKey? = when (keyCode) {
            GLFW.GLFW_KEY_ENTER -> KeyboardSpecialKey.ENTER
            GLFW.GLFW_KEY_KP_ENTER -> KeyboardSpecialKey.KP_ENTER
            GLFW.GLFW_KEY_BACKSPACE -> KeyboardSpecialKey.BACKSPACE
            GLFW.GLFW_KEY_DELETE -> KeyboardSpecialKey.DELETE
            GLFW.GLFW_KEY_LEFT -> KeyboardSpecialKey.LEFT
            GLFW.GLFW_KEY_RIGHT -> KeyboardSpecialKey.RIGHT
            GLFW.GLFW_KEY_UP -> KeyboardSpecialKey.UP
            GLFW.GLFW_KEY_DOWN -> KeyboardSpecialKey.DOWN
            GLFW.GLFW_KEY_KP_0 -> KeyboardSpecialKey.KP_0
            GLFW.GLFW_KEY_KP_1 -> KeyboardSpecialKey.KP_1
            GLFW.GLFW_KEY_KP_2 -> KeyboardSpecialKey.KP_2
            GLFW.GLFW_KEY_KP_3 -> KeyboardSpecialKey.KP_3
            GLFW.GLFW_KEY_KP_4 -> KeyboardSpecialKey.KP_4
            GLFW.GLFW_KEY_KP_5 -> KeyboardSpecialKey.KP_5
            GLFW.GLFW_KEY_KP_6 -> KeyboardSpecialKey.KP_6
            GLFW.GLFW_KEY_KP_7 -> KeyboardSpecialKey.KP_7
            GLFW.GLFW_KEY_KP_8 -> KeyboardSpecialKey.KP_8
            GLFW.GLFW_KEY_KP_9 -> KeyboardSpecialKey.KP_9
            GLFW.GLFW_KEY_KP_DECIMAL -> KeyboardSpecialKey.KP_DECIMAL
            GLFW.GLFW_KEY_KP_ADD -> KeyboardSpecialKey.KP_ADD
            GLFW.GLFW_KEY_KP_SUBTRACT -> KeyboardSpecialKey.KP_SUBTRACT
            GLFW.GLFW_KEY_KP_MULTIPLY -> KeyboardSpecialKey.KP_MULTIPLY
            GLFW.GLFW_KEY_KP_DIVIDE -> KeyboardSpecialKey.KP_DIVIDE
            else -> null
        }
    }
}
