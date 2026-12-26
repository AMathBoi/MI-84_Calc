package net.amathboi.mi84mod.client.calculator.input

import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuId

/** Non-printable and numpad keyboard keys translated by platform bridges. */
enum class KeyboardSpecialKey {
    ENTER,
    KP_ENTER,
    BACKSPACE,
    DELETE,
    LEFT,
    RIGHT,
    UP,
    DOWN,
    KP_0,
    KP_1,
    KP_2,
    KP_3,
    KP_4,
    KP_5,
    KP_6,
    KP_7,
    KP_8,
    KP_9,
    KP_DECIMAL,
    KP_ADD,
    KP_SUBTRACT,
    KP_MULTIPLY,
    KP_DIVIDE
}

/** Rebindable calculator-internal shortcuts (active only while calculator entry is focused). */
enum class CalculatorShortcut {
    SECOND,
    ALPHA,
    QUIT_HOME,
    CLEAR,
    VIEW_Y_EQUALS,
    VIEW_WINDOW,
    VIEW_ZOOM,
    VIEW_TRACE,
    VIEW_GRAPH,
    VIEW_MODE,
    VIEW_TABLE,
    VIEW_STAT,
    VIEW_MATH
}

/** Platform-independent keyboard modifier flags. */
data class KeyboardModifiers(
    val shift: Boolean = false,
    val control: Boolean = false,
    val alt: Boolean = false,
    val superKey: Boolean = false
) {
    /** System/OS chords (Ctrl/Alt/Super) must never be stolen by calculator entry. */
    val hasSystemModifier: Boolean get() = control || alt || superKey
}

/** Typed action emitted by [CalculatorKeyboardAdapter] for dispatch into CalculatorController. */
sealed interface CalculatorKeyboardAction {
    data class PressKey(val key: CalculatorKey) : CalculatorKeyboardAction
    data class ExecuteCommand(val command: CalculatorCommand) : CalculatorKeyboardAction
}

/**
 * Outcome of handling one keyboard event while calculator entry is focused.
 * [consumed] blocks vanilla container/screen fallthrough; [action] is non-null when a typed
 * calculator event should be dispatched.
 */
data class KeyboardEventResult(
    val consumed: Boolean,
    val action: CalculatorKeyboardAction? = null
)

/**
 * Pure, Minecraft-free keyboard adapter for focused calculator entry.
 *
 * - Non-printable keys, numpad keys, and rebindable calculator shortcuts are handled in [onKeyPress].
 * - OS-layout-translated printable characters (digits, decimal, comma, arithmetic, parentheses,
 *   list braces, matrix brackets, variable X, and Alpha A–Z) are handled in [onCharTyped].
 * - Numpad keys and shortcuts suppress their paired [onCharTyped] callback to prevent double entry.
 * - Navigation (arrows), Backspace, and Normal forward Delete repeat when held; Enter, modifier
 *   toggles, 2nd+Delete (INS), shortcuts, and printable entry do not repeat when held.
 */
class CalculatorKeyboardAdapter {
    /** Maps currently held key IDs to whether holding that key is permitted to repeat. */
    private val heldKeys = mutableMapOf<Int, Boolean>()
    private var suppressedChar: Char? = null
    private var suppressAnyNextChar = false
    private var lastKeyWasRepeat = false

    fun reset() {
        heldKeys.clear()
        suppressedChar = null
        suppressAnyNextChar = false
        lastKeyWasRepeat = false
    }

    /** Suppresses the paired charTyped after an outer screen control consumed a key press. */
    fun suppressNextChar() {
        suppressAnyNextChar = true
    }

    /**
     * Returns true when a printable presentation/inventory binding (such as E/H/N/K or a rebound
     * letter) must yield to focused calculator Alpha/A-LOCK letter entry. Non-letter bindings,
     * Escape, Normal/2nd layers, unfocused states, and Ctrl/Alt/Super chords never yield. A key
     * held across one-shot Alpha consumption keeps yielding until released so repeat cannot close.
     */
    fun shouldYieldPresentationKey(
        keyId: Int,
        keyboardEntryActive: Boolean,
        activeLayer: ModifierLayer,
        modifiers: KeyboardModifiers,
        isAlphabeticKey: Boolean
    ): Boolean = keyboardEntryActive &&
        !modifiers.hasSystemModifier &&
        isAlphabeticKey &&
        (activeLayer == ModifierLayer.ALPHA || keyId in heldKeys)

    fun onKeyRelease(keyId: Int) {
        heldKeys.remove(keyId)
        if (heldKeys.isEmpty()) {
            lastKeyWasRepeat = false
        }
    }

    fun onKeyPress(
        keyId: Int,
        isModifierOnlyKey: Boolean,
        modifiers: KeyboardModifiers,
        shortcut: CalculatorShortcut?,
        specialKey: KeyboardSpecialKey?,
        activeLayer: ModifierLayer,
        isSystemPassThroughKey: Boolean = false,
        isAlphabeticKey: Boolean = false
    ): KeyboardEventResult {
        if (isModifierOnlyKey) return KeyboardEventResult(consumed = false)

        suppressedChar = null
        suppressAnyNextChar = false

        val isRepeat = keyId in heldKeys
        lastKeyWasRepeat = isRepeat

        if (modifiers.hasSystemModifier) {
            return KeyboardEventResult(consumed = false)
        }

        // Precedence (3) over (5): focused Alpha/A-LOCK alphabetic keys type letters A-Z instead
        // of firing colliding letter-bound view/clear/quit shortcuts (modifier toggles still work).
        val yieldShortcutToAlpha = activeLayer == ModifierLayer.ALPHA &&
            isAlphabeticKey &&
            shortcut != null &&
            shortcut != CalculatorShortcut.ALPHA &&
            shortcut != CalculatorShortcut.SECOND

        if (shortcut != null && !yieldShortcutToAlpha) {
            heldKeys.putIfAbsent(keyId, false)
            suppressAnyNextChar = true
            return if (isRepeat) {
                KeyboardEventResult(consumed = true, action = null)
            } else {
                KeyboardEventResult(consumed = true, action = actionForShortcut(shortcut))
            }
        }

        if (isSystemPassThroughKey) {
            return KeyboardEventResult(consumed = false)
        }

        if (specialKey != null) {
            val action = actionForSpecialKey(specialKey)
            val allowsRepeat = when (specialKey) {
                KeyboardSpecialKey.BACKSPACE,
                KeyboardSpecialKey.LEFT,
                KeyboardSpecialKey.RIGHT,
                KeyboardSpecialKey.UP,
                KeyboardSpecialKey.DOWN -> true
                // Forward Delete repeats in Normal mode, but 2nd+Delete (INS toggle) must not repeat.
                KeyboardSpecialKey.DELETE -> activeLayer == ModifierLayer.NORMAL
                else -> false
            }
            suppressedChar = pairedNumpadChar(specialKey)
            if (isRepeat) {
                val permitted = heldKeys[keyId] == true
                return KeyboardEventResult(
                    consumed = true,
                    action = if (permitted) action else null
                )
            }
            heldKeys[keyId] = allowsRepeat
            return KeyboardEventResult(consumed = true, action = action)
        }

        // Printable/top-row key: block vanilla container hotkeys (1-9, Q, F, T) here and let
        // onCharTyped translate the exact OS-layout character without double entry.
        heldKeys.putIfAbsent(keyId, false)
        return KeyboardEventResult(consumed = true, action = null)
    }

    fun onCharTyped(
        character: Char,
        modifiers: KeyboardModifiers,
        activeLayer: ModifierLayer
    ): KeyboardEventResult {
        if (modifiers.hasSystemModifier) return KeyboardEventResult(consumed = false)

        if (suppressAnyNextChar) {
            suppressAnyNextChar = false
            return KeyboardEventResult(consumed = true, action = null)
        }
        if (suppressedChar != null) {
            val expected = suppressedChar
            suppressedChar = null
            if (expected == character) {
                return KeyboardEventResult(consumed = true, action = null)
            }
        }
        if (lastKeyWasRepeat) {
            return KeyboardEventResult(consumed = true, action = null)
        }

        val action = translateCharacter(character, activeLayer)
        return KeyboardEventResult(consumed = true, action = action)
    }

    companion object {
        private val ALPHA_KEYS_BY_LETTER: Map<Char, CalculatorKey> = mapOf(
            'A' to CalculatorKey.MATH,
            'B' to CalculatorKey.APPS,
            'C' to CalculatorKey.PROGRAM,
            'D' to CalculatorKey.RECIPROCAL,
            'E' to CalculatorKey.SIN,
            'F' to CalculatorKey.COS,
            'G' to CalculatorKey.TAN,
            'H' to CalculatorKey.POWER,
            'I' to CalculatorKey.SQUARE,
            'J' to CalculatorKey.COMMA,
            'K' to CalculatorKey.OPEN_PARENTHESIS,
            'L' to CalculatorKey.CLOSE_PARENTHESIS,
            'M' to CalculatorKey.DIVIDE,
            'N' to CalculatorKey.LOG,
            'O' to CalculatorKey.DIGIT_7,
            'P' to CalculatorKey.DIGIT_8,
            'Q' to CalculatorKey.DIGIT_9,
            'R' to CalculatorKey.MULTIPLY,
            'S' to CalculatorKey.LN,
            'T' to CalculatorKey.DIGIT_4,
            'U' to CalculatorKey.DIGIT_5,
            'V' to CalculatorKey.DIGIT_6,
            'W' to CalculatorKey.SUBTRACT,
            'X' to CalculatorKey.STORE,
            'Y' to CalculatorKey.DIGIT_1,
            'Z' to CalculatorKey.DIGIT_2
        )

        fun actionForShortcut(shortcut: CalculatorShortcut): CalculatorKeyboardAction = when (shortcut) {
            CalculatorShortcut.SECOND -> CalculatorKeyboardAction.PressKey(CalculatorKey.SECOND)
            CalculatorShortcut.ALPHA -> CalculatorKeyboardAction.PressKey(CalculatorKey.ALPHA)
            CalculatorShortcut.QUIT_HOME -> CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.QuitToHome)
            CalculatorShortcut.CLEAR -> CalculatorKeyboardAction.PressKey(CalculatorKey.CLEAR)
            CalculatorShortcut.VIEW_Y_EQUALS ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.Y_EQUALS))
            CalculatorShortcut.VIEW_WINDOW ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.WINDOW))
            CalculatorShortcut.VIEW_ZOOM ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.ZOOM))
            CalculatorShortcut.VIEW_TRACE ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.BeginTrace)
            CalculatorShortcut.VIEW_GRAPH ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.GRAPH))
            CalculatorShortcut.VIEW_MODE ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.MODE))
            CalculatorShortcut.VIEW_TABLE ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.TABLE))
            CalculatorShortcut.VIEW_STAT ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenCompactMenu(CompactMenuId.STAT))
            CalculatorShortcut.VIEW_MATH ->
                CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenCompactMenu(CompactMenuId.MATH))
        }

        fun actionForSpecialKey(key: KeyboardSpecialKey): CalculatorKeyboardAction = when (key) {
            KeyboardSpecialKey.ENTER,
            KeyboardSpecialKey.KP_ENTER -> CalculatorKeyboardAction.PressKey(CalculatorKey.ENTER)
            KeyboardSpecialKey.BACKSPACE -> CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.Backspace)
            KeyboardSpecialKey.DELETE -> CalculatorKeyboardAction.PressKey(CalculatorKey.DELETE)
            KeyboardSpecialKey.LEFT -> CalculatorKeyboardAction.PressKey(CalculatorKey.LEFT)
            KeyboardSpecialKey.RIGHT -> CalculatorKeyboardAction.PressKey(CalculatorKey.RIGHT)
            KeyboardSpecialKey.UP -> CalculatorKeyboardAction.PressKey(CalculatorKey.UP)
            KeyboardSpecialKey.DOWN -> CalculatorKeyboardAction.PressKey(CalculatorKey.DOWN)
            KeyboardSpecialKey.KP_0 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_0)
            KeyboardSpecialKey.KP_1 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_1)
            KeyboardSpecialKey.KP_2 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_2)
            KeyboardSpecialKey.KP_3 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_3)
            KeyboardSpecialKey.KP_4 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_4)
            KeyboardSpecialKey.KP_5 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_5)
            KeyboardSpecialKey.KP_6 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_6)
            KeyboardSpecialKey.KP_7 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_7)
            KeyboardSpecialKey.KP_8 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_8)
            KeyboardSpecialKey.KP_9 -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_9)
            KeyboardSpecialKey.KP_DECIMAL -> CalculatorKeyboardAction.PressKey(CalculatorKey.DECIMAL)
            KeyboardSpecialKey.KP_ADD -> CalculatorKeyboardAction.PressKey(CalculatorKey.ADD)
            KeyboardSpecialKey.KP_SUBTRACT -> CalculatorKeyboardAction.PressKey(CalculatorKey.SUBTRACT)
            KeyboardSpecialKey.KP_MULTIPLY -> CalculatorKeyboardAction.PressKey(CalculatorKey.MULTIPLY)
            KeyboardSpecialKey.KP_DIVIDE -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIVIDE)
        }

        fun pairedNumpadChar(key: KeyboardSpecialKey): Char? = when (key) {
            KeyboardSpecialKey.KP_0 -> '0'
            KeyboardSpecialKey.KP_1 -> '1'
            KeyboardSpecialKey.KP_2 -> '2'
            KeyboardSpecialKey.KP_3 -> '3'
            KeyboardSpecialKey.KP_4 -> '4'
            KeyboardSpecialKey.KP_5 -> '5'
            KeyboardSpecialKey.KP_6 -> '6'
            KeyboardSpecialKey.KP_7 -> '7'
            KeyboardSpecialKey.KP_8 -> '8'
            KeyboardSpecialKey.KP_9 -> '9'
            KeyboardSpecialKey.KP_DECIMAL -> '.'
            KeyboardSpecialKey.KP_ADD -> '+'
            KeyboardSpecialKey.KP_SUBTRACT -> '-'
            KeyboardSpecialKey.KP_MULTIPLY -> '*'
            KeyboardSpecialKey.KP_DIVIDE -> '/'
            else -> null
        }

        fun translateCharacter(character: Char, activeLayer: ModifierLayer): CalculatorKeyboardAction? {
            return when (character) {
                '0' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_0)
                '1' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_1)
                '2' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_2)
                '3' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_3)
                '4' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_4)
                '5' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_5)
                '6' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_6)
                '7' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_7)
                '8' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_8)
                '9' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_9)
                '.' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DECIMAL)
                ',' -> CalculatorKeyboardAction.PressKey(CalculatorKey.COMMA)
                '+' -> CalculatorKeyboardAction.PressKey(CalculatorKey.ADD)
                '-' -> CalculatorKeyboardAction.PressKey(CalculatorKey.SUBTRACT)
                '*' -> CalculatorKeyboardAction.PressKey(CalculatorKey.MULTIPLY)
                '/' -> CalculatorKeyboardAction.PressKey(CalculatorKey.DIVIDE)
                '^' -> CalculatorKeyboardAction.PressKey(CalculatorKey.POWER)
                '(' -> CalculatorKeyboardAction.PressKey(CalculatorKey.OPEN_PARENTHESIS)
                ')' -> CalculatorKeyboardAction.PressKey(CalculatorKey.CLOSE_PARENTHESIS)
                '_' -> CalculatorKeyboardAction.PressKey(CalculatorKey.NEGATIVE)
                '{' -> if (activeLayer == ModifierLayer.NORMAL) {
                    CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenListLiteral)
                } else {
                    null
                }
                '}' -> if (activeLayer == ModifierLayer.NORMAL) {
                    CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.CloseListLiteral)
                } else {
                    null
                }
                '[' -> if (activeLayer == ModifierLayer.NORMAL) {
                    CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.InsertLeftBracket)
                } else {
                    null
                }
                ']' -> if (activeLayer == ModifierLayer.NORMAL) {
                    CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.InsertRightBracket)
                } else {
                    null
                }
                in 'a'..'z', in 'A'..'Z' -> {
                    val upper = character.uppercaseChar()
                    when {
                        activeLayer == ModifierLayer.ALPHA ->
                            ALPHA_KEYS_BY_LETTER[upper]?.let { CalculatorKeyboardAction.PressKey(it) }
                        // The key types the variable of the graph type, and X stays X.
                        upper == GraphTypeMemory.type.variable.symbol ->
                            CalculatorKeyboardAction.PressKey(CalculatorKey.VARIABLE)
                        upper == 'X' ->
                            CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.InsertVariable(CalculatorVariable.X))
                        else -> null
                    }
                }
                else -> null
            }
        }
    }
}
