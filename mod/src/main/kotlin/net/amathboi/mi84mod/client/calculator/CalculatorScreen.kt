package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationLayout
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/**
 * Dedicated focused calculator presentation. Opened by the calculator key during gameplay, or from
 * the inventory when no sidecar fits (or when Dedicated presentation is preferred). Starts
 * calculator-focused when keyboard input is enabled. Escape returns to typing from keypad/toolbar
 * focus first, then dismisses an active menu overlay, then closes to gameplay; E closes; H and
 * Close return to origin. Tab / Shift-Tab traverse Entry -> Keypad -> Toolbar cleanly.
 */
class CalculatorScreen(
    /** The inventory it was opened from, if any. */
    private val returnTo: (() -> Screen?)? = null,
    private val session: CalculatorSession = CalculatorSession.shared,
    private val preferences: CalculatorUiPreferenceStore = CalculatorUiPreferenceStore.shared
) : GameScreen(Component.translatable("mi84_calc.screen.title")) {
    private lateinit var widget: CalculatorWidget
    private val heldScreenKeys = mutableSetOf<Int>()

    override fun init() {
        heldScreenKeys.clear()
        widget = addRenderableWidget(
            CalculatorWidget(
                session,
                preferences,
                {
                    CalculatorPresentationLayout.dedicated(
                        width,
                        height,
                        minecraft?.window?.guiScale?.toInt() ?: 1,
                        preferences.preferences
                    )
                },
                onClose = ::closeToOrigin,
                onHelp = { minecraft?.setScreen(CalculatorHelpScreen({ this }, firstOpen = false, preferences = preferences)) },
                onSettings = { minecraft?.setScreen(CalculatorSettingsScreen({ this }, session = session, preferences = preferences)) },
                wrapFocus = true,
                initialEntryFocused = preferences.preferences.keyboardInputEnabled
            )
        )
        if (preferences.preferences.keyboardInputEnabled) {
            setInitialFocus(widget)
        }
    }

    override fun removed() {
        if (::widget.isInitialized) widget.resetKeyboardState()
        heldScreenKeys.clear()
        super.removed()
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (CalculatorKeyboardBridge.hasSystemModifier(modifiers)) {
            return super.keyPressed(keyCode, scanCode, modifiers)
        }
        if (keyCode == GameKeys.ESCAPE) {
            if (heldScreenKeys.add(keyCode)) {
                when {
                    ::widget.isInitialized && widget.isNonEntryFocus() && preferences.preferences.keyboardInputEnabled ->
                        widget.returnToEntry()
                    !session.controller.dismissTransientOverlay() -> onClose()
                }
            }
            return true
        }
        val yieldToAlpha =
            ::widget.isInitialized && widget.shouldYieldPresentationKey(keyCode, scanCode, modifiers)
        if (!yieldToAlpha) {
            when {
                !CalculatorKeyMappings.toggleCalculator.isUnbound &&
                    CalculatorKeyMappings.toggleCalculator.matches(keyCode, scanCode) -> {
                    if (heldScreenKeys.add(keyCode)) closeToOrigin()
                    return true
                }
                !CalculatorKeyMappings.resetLayout.isUnbound &&
                    CalculatorKeyMappings.resetLayout.matches(keyCode, scanCode) -> {
                    if (::widget.isInitialized) widget.suppressNextChar()
                    if (heldScreenKeys.add(keyCode)) preferences.update { it.resetLayout() }
                    return true
                }
                minecraft?.options?.keyInventory?.matches(keyCode, scanCode) == true -> {
                    if (heldScreenKeys.add(keyCode)) onClose()
                    return true
                }
            }
        }
        if (::widget.isInitialized && widget.keyPressed(keyCode, scanCode, modifiers)) {
            return true
        }
        // Let F2/F3/F11 pass through cleanly without stealing focus; Tab is handled by widget above.
        if (::widget.isInitialized && widget.hasCalculatorFocus()) {
            return false
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        heldScreenKeys.remove(keyCode)
        if (::widget.isInitialized) widget.keyReleased(keyCode, scanCode, modifiers)
        return super.keyReleased(keyCode, scanCode, modifiers)
    }

    override fun charTyped(codePoint: Char, modifiers: Int): Boolean {
        if (::widget.isInitialized && widget.charTyped(codePoint, modifiers)) {
            return true
        }
        return super.charTyped(codePoint, modifiers)
    }

    //? if <=1.20.1 {
    /*override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        renderBackground(guiGraphics)
        super.render(guiGraphics, mouseX, mouseY, delta)
    }

    *///?}
    override fun isPauseScreen(): Boolean = false

    private fun closeToOrigin() {
        val inventory = returnTo?.invoke()
        if (inventory != null) minecraft?.setScreen(inventory) else onClose()
    }
}
