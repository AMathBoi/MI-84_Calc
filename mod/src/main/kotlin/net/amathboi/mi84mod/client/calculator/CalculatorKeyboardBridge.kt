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

/**
 * Thin Minecraft key event and KeyMapping bridge into the pure [CalculatorKeyboardAdapter] and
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
        modifierBits: Int,
        onActivateControl: (CalculatorPresentationControl) -> Unit,
        onFreshAction: () -> Unit,
        onFocusChanged: () -> Unit
    ): Boolean {
        focusState.reconcile(frame, keyboardInputEnabled)
        if (!focusState.isFocused || hasSystemModifier(modifierBits)) return false
        if (keyCode == GameKeys.TAB) {
            val forward = (modifierBits and GameKeys.MOD_SHIFT) == 0
            val stayed = focusState.stepTab(frame, keyboardInputEnabled, forward, wrapFocus)
            reset()
            if (stayed) onFocusChanged()
            return stayed
        }
        return when (val target = focusState.target) {
            CalculatorFocusTarget.Entry -> if (!keyboardInputEnabled) {
                false
            } else {
                keyPressed(controller, keyCode, scanCode, modifierBits, onFreshAction)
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
        GameKeys.UP -> { focusState.moveKeypad(KeypadDirection.UP); onFocusChanged(); true }
        GameKeys.DOWN -> { focusState.moveKeypad(KeypadDirection.DOWN); onFocusChanged(); true }
        GameKeys.LEFT -> { focusState.moveKeypad(KeypadDirection.LEFT); onFocusChanged(); true }
        GameKeys.RIGHT -> { focusState.moveKeypad(KeypadDirection.RIGHT); onFocusChanged(); true }
        GameKeys.ENTER, GameKeys.KP_ENTER, GameKeys.SPACE -> {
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
        GameKeys.UP, GameKeys.LEFT -> { focusState.moveToolbar(frame, -1); onFocusChanged(); true }
        GameKeys.DOWN, GameKeys.RIGHT -> { focusState.moveToolbar(frame, 1); onFocusChanged(); true }
        GameKeys.ENTER, GameKeys.KP_ENTER, GameKeys.SPACE -> {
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
        modifierBits: Int
    ): Boolean = adapter.shouldYieldPresentationKey(
        keyId = keyCode,
        keyboardEntryActive = keyboardEntryActive,
        activeLayer = controller.effectiveModifierLayer(),
        modifiers = toModifiers(modifierBits),
        isAlphabeticKey = GameKeys.isLetter(keyCode, scanCode)
    )

    fun keyPressed(
        controller: CalculatorController,
        keyCode: Int,
        scanCode: Int,
        modifierBits: Int,
        onFreshAction: () -> Unit = {}
    ): Boolean {
        val freshPress = heldForSound.add(keyCode)
        val result = adapter.onKeyPress(
            keyId = keyCode,
            isModifierOnlyKey = isModifierOnlyKey(keyCode),
            modifiers = toModifiers(modifierBits),
            shortcut = CalculatorKeyMappings.matchCalculatorShortcut(keyCode, scanCode),
            specialKey = toSpecialKey(keyCode),
            activeLayer = controller.effectiveModifierLayer(),
            isSystemPassThroughKey = isSystemPassThroughKey(keyCode),
            isAlphabeticKey = GameKeys.isLetter(keyCode, scanCode)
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
        modifierBits: Int,
        onFreshAction: () -> Unit = {}
    ): Boolean {
        val result = adapter.onCharTyped(
            character = codePoint,
            modifiers = toModifiers(modifierBits),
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

        fun hasSystemModifier(modifierBits: Int): Boolean =
            (modifierBits and (GameKeys.MOD_CONTROL or GameKeys.MOD_ALT or GameKeys.MOD_SUPER)) != 0

        private fun toModifiers(modifierBits: Int): KeyboardModifiers = KeyboardModifiers(
            shift = (modifierBits and GameKeys.MOD_SHIFT) != 0,
            control = (modifierBits and GameKeys.MOD_CONTROL) != 0,
            alt = (modifierBits and GameKeys.MOD_ALT) != 0,
            superKey = (modifierBits and GameKeys.MOD_SUPER) != 0
        )

        fun isModifierOnlyKey(keyCode: Int): Boolean = when (keyCode) {
            GameKeys.LEFT_SHIFT,
            GameKeys.RIGHT_SHIFT,
            GameKeys.LEFT_CONTROL,
            GameKeys.RIGHT_CONTROL,
            GameKeys.LEFT_ALT,
            GameKeys.RIGHT_ALT,
            GameKeys.LEFT_SUPER,
            GameKeys.RIGHT_SUPER,
            GameKeys.CAPS_LOCK,
            GameKeys.NUM_LOCK,
            GameKeys.SCROLL_LOCK -> true
            else -> false
        }

        /**
         * Vanilla/OS function and accessibility keys pass through unless explicitly bound to a
         * calculator shortcut (shortcuts are matched before this check). Keeps F2 screenshot,
         * F3 debug, F11 fullscreen and Tab intact.
         */
        fun isSystemPassThroughKey(keyCode: Int): Boolean =
            GameKeys.isFunctionKey(keyCode) ||
                keyCode == GameKeys.PRINT_SCREEN ||
                keyCode == GameKeys.PAUSE ||
                keyCode == GameKeys.MENU ||
                keyCode == GameKeys.TAB ||
                keyCode == GameKeys.ESCAPE

        private fun toSpecialKey(keyCode: Int): KeyboardSpecialKey? = when (keyCode) {
            GameKeys.ENTER -> KeyboardSpecialKey.ENTER
            GameKeys.KP_ENTER -> KeyboardSpecialKey.KP_ENTER
            GameKeys.BACKSPACE -> KeyboardSpecialKey.BACKSPACE
            GameKeys.DELETE -> KeyboardSpecialKey.DELETE
            GameKeys.LEFT -> KeyboardSpecialKey.LEFT
            GameKeys.RIGHT -> KeyboardSpecialKey.RIGHT
            GameKeys.UP -> KeyboardSpecialKey.UP
            GameKeys.DOWN -> KeyboardSpecialKey.DOWN
            GameKeys.KP_0 -> KeyboardSpecialKey.KP_0
            GameKeys.KP_1 -> KeyboardSpecialKey.KP_1
            GameKeys.KP_2 -> KeyboardSpecialKey.KP_2
            GameKeys.KP_3 -> KeyboardSpecialKey.KP_3
            GameKeys.KP_4 -> KeyboardSpecialKey.KP_4
            GameKeys.KP_5 -> KeyboardSpecialKey.KP_5
            GameKeys.KP_6 -> KeyboardSpecialKey.KP_6
            GameKeys.KP_7 -> KeyboardSpecialKey.KP_7
            GameKeys.KP_8 -> KeyboardSpecialKey.KP_8
            GameKeys.KP_9 -> KeyboardSpecialKey.KP_9
            GameKeys.KP_DECIMAL -> KeyboardSpecialKey.KP_DECIMAL
            GameKeys.KP_ADD -> KeyboardSpecialKey.KP_ADD
            GameKeys.KP_SUBTRACT -> KeyboardSpecialKey.KP_SUBTRACT
            GameKeys.KP_MULTIPLY -> KeyboardSpecialKey.KP_MULTIPLY
            GameKeys.KP_DIVIDE -> KeyboardSpecialKey.KP_DIVIDE
            else -> null
        }
    }
}
