package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.controller.InventoryToggleResult
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationPreference
import net.amathboi.mi84mod.client.calculator.ui.PointerReleaseOwnership
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents
import net.fabricmc.fabric.api.client.screen.v1.Screens
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.navigation.FocusNavigationEvent
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import org.lwjgl.glfw.GLFW

/**
 * Survival and Creative inventory integration: the calculator badge, the N/H/K keys and a sidecar
 * docked beside the occupied inventory area (container and its tabs, shifted recipe book and
 * status-effect column). When no sidecar fits (or Dedicated presentation is preferred), H/badge opens the dedicated screen instead.
 *
 * The sidecar starts unfocused so vanilla container keys and recipe search stay untouched. Clicking
 * the calculator body or Tabbing into it focuses the widget; Tab/Shift-Tab exit cleanly back to
 * vanilla controls without a focus trap. Toolbar clicks leave focus with whichever side has it.
 *
 * Creative's Search tab keeps its search box focused and handles keys and characters itself, so while
 * the calculator is focused nothing may reach it, and while it is not, every key belongs to search.
 */
object CalculatorInventorySidecar {
    private const val INVENTORY_WIDTH = 176
    private const val CREATIVE_WIDTH = 195
    private const val RECIPE_BOOK_WIDTH = 147
    private const val RECIPE_BOOK_OFFSET = 86
    private const val EFFECTS_GAP = 2
    private const val EFFECTS_COMPACT_WIDTH = 32
    private const val EFFECTS_FULL_WIDTH = 120
    private const val BADGE_MARGIN = 10

    /** Character routing for the attached Creative screen; Survival uses ordinary focus routing. */
    private var creativeChars: Pair<CreativeModeInventoryScreen, (Char, Int) -> Boolean>? = null

    /** True when a character typed in [screen] belongs to the calculator and must not reach search. */
    fun consumeCreativeChar(screen: CreativeModeInventoryScreen, codePoint: Char, modifiers: Int): Boolean =
        creativeChars?.let { (owner, consume) -> owner === screen && consume(codePoint, modifiers) } == true

    fun attach(screen: EffectRenderingInventoryScreen<*>) {
        val session = CalculatorSession.shared
        val preferences = CalculatorUiPreferenceStore.shared
        val badge = CalculatorBadge(BADGE_MARGIN, screen.height - CalculatorBadge.SIZE - BADGE_MARGIN) {
            toggle(screen)
        }
        badge.visible = preferences.preferences.badgeVisible
        val widget = CalculatorWidget(
            session,
            preferences,
            { if (session.sidecarOpen) frame(screen) else null },
            onClose = session::closeSidecar,
            onHelp = { openHelp(firstOpen = false) },
            onSettings = { openSettings() },
            wrapFocus = false,
            initialEntryFocused = false
        )
        val heldPresentationKeys = mutableSetOf<Int>()

        fun blurCalculator() {
            widget.clearEntryFocus()
            if (screen.focused === widget) screen.focused = null
        }

        creativeChars = (screen as? CreativeModeInventoryScreen)?.let {
            it to { codePoint, modifiers ->
                if (widget.hasCalculatorFocus()) {
                    widget.charTyped(codePoint, modifiers)
                    true
                } else {
                    // The character of a key the calculator consumed, such as H closing the sidecar.
                    heldPresentationKeys.isNotEmpty()
                }
            }
        }

        ScreenKeyboardEvents.allowKeyPress(screen).register { _, key, scancode, modifiers ->
            if (!session.sidecarOpen || frame(screen) == null) {
                if (widget.hasCalculatorFocus()) blurCalculator()
            }
            val searchActive = creativeSearchActive(screen)
            if (widget.hasCalculatorFocus()) {
                if (CalculatorKeyboardBridge.hasSystemModifier(modifiers)) return@register !searchActive
                if (key == GLFW.GLFW_KEY_ESCAPE) {
                    if (heldPresentationKeys.add(key)) {
                        when {
                            widget.isNonEntryFocus() && preferences.preferences.keyboardInputEnabled ->
                                widget.returnToEntry()
                            widget.isNonEntryFocus() -> blurCalculator()
                            !session.controller.dismissTransientOverlay() -> blurCalculator()
                        }
                    }
                    return@register false
                }
                if (!widget.shouldYieldPresentationKey(key, scancode, modifiers)) {
                    when {
                        Minecraft.getInstance().options.keyInventory.matches(key, scancode) -> {
                            blurCalculator()
                            // Creative search would type the key instead of closing the inventory.
                            if (searchActive) screen.onClose()
                            return@register !searchActive
                        }
                        !CalculatorKeyMappings.toggleCalculator.isUnbound &&
                            CalculatorKeyMappings.toggleCalculator.matches(key, scancode) -> {
                            if (heldPresentationKeys.add(key)) {
                                blurCalculator()
                                toggle(screen)
                            }
                            return@register false
                        }
                        !CalculatorKeyMappings.resetLayout.isUnbound &&
                            CalculatorKeyMappings.resetLayout.matches(key, scancode) -> {
                            widget.suppressNextChar()
                            if (heldPresentationKeys.add(key)) preferences.update { it.resetLayout() }
                            return@register false
                        }
                        !CalculatorKeyMappings.toggleBadge.isUnbound &&
                            CalculatorKeyMappings.toggleBadge.matches(key, scancode) -> {
                            widget.suppressNextChar()
                            if (heldPresentationKeys.add(key)) {
                                preferences.update { it.copy(badgeVisible = !it.badgeVisible) }
                                badge.visible = preferences.preferences.badgeVisible
                            }
                            return@register false
                        }
                    }
                }
                // Consumed keys are blocked from vanilla container handling (1-9, Q, F, T, yielded
                // Alpha E/H/N/K, Keypad/Toolbar arrows/Enter/Space); Tab exits back to vanilla.
                if (widget.keyPressed(key, scancode, modifiers)) return@register false
                if (searchActive && !widget.hasCalculatorFocus()) blurCalculator()
                return@register !searchActive
            }
            // Repeats of a key the calculator consumed stay consumed until it is released.
            if (key in heldPresentationKeys) return@register false
            if (searchActive) {
                // Search ignores Tab, so it can reach the sidecar; every other key is search input.
                if (key != GLFW.GLFW_KEY_TAB || CalculatorKeyboardBridge.hasSystemModifier(modifiers)) return@register true
                val forward = (modifiers and GLFW.GLFW_MOD_SHIFT) == 0
                if (widget.nextFocusPath(FocusNavigationEvent.TabNavigation(forward)) == null) return@register true
                screen.focused = widget
                return@register false
            }

            val calculatorKeys = listOf(
                CalculatorKeyMappings.resetLayout,
                CalculatorKeyMappings.toggleCalculator,
                CalculatorKeyMappings.toggleBadge
            )
            when {
                calculatorKeys.none { !it.isUnbound && it.matches(key, scancode) } -> true
                // Typing in the recipe-book search box: route the key exactly as vanilla would.
                recipeSearchConsumes(screen, key, scancode, modifiers) -> false
                !CalculatorKeyMappings.resetLayout.isUnbound &&
                    CalculatorKeyMappings.resetLayout.matches(key, scancode) -> {
                    if (heldPresentationKeys.add(key)) preferences.update { it.resetLayout() }
                    false
                }
                !CalculatorKeyMappings.toggleCalculator.isUnbound &&
                    CalculatorKeyMappings.toggleCalculator.matches(key, scancode) -> {
                    if (heldPresentationKeys.add(key)) {
                        blurCalculator()
                        toggle(screen)
                    }
                    false
                }
                !CalculatorKeyMappings.toggleBadge.isUnbound &&
                    CalculatorKeyMappings.toggleBadge.matches(key, scancode) -> {
                    if (heldPresentationKeys.add(key)) {
                        preferences.update { it.copy(badgeVisible = !it.badgeVisible) }
                        badge.visible = preferences.preferences.badgeVisible
                    }
                    false
                }
                else -> true
            }
        }
        ScreenKeyboardEvents.afterKeyRelease(screen).register { _, key, scancode, modifiers ->
            heldPresentationKeys.remove(key)
            widget.keyReleased(key, scancode, modifiers)
        }
        ScreenEvents.remove(screen).register { _ ->
            if (creativeChars?.first === screen) creativeChars = null
            heldPresentationKeys.clear()
            blurCalculator()
        }
        // A press consumed by the calculator, toolbar or badge must not reach vanilla's release
        // handling: with a carried stack outside the container, AbstractContainerScreen.mouseReleased
        // would throw it. Ownership is per mouse button so other vanilla gestures stay untouched.
        val releaseOwnership = PointerReleaseOwnership()
        ScreenMouseEvents.allowMouseClick(screen).register { _, mouseX, mouseY, button ->
            if (!widget.isOverToolbar(mouseX, mouseY)) return@register true
            // Handled here because vanilla would focus the calculator, taking typing away from search.
            releaseOwnership.press(button, true)
            widget.mouseClicked(mouseX, mouseY, button)
            false
        }
        ScreenMouseEvents.beforeMouseClick(screen).register { _, mouseX, mouseY, button ->
            val onCalculator = widget.isMouseOver(mouseX, mouseY)
            val onBadge = badge.visible && badge.isMouseOver(mouseX, mouseY)
            releaseOwnership.press(button, onCalculator || onBadge)
            if (!onCalculator) {
                blurCalculator()
            }
        }
        ScreenMouseEvents.allowMouseRelease(screen).register { _, _, _, button ->
            val owned = releaseOwnership.consumeRelease(button)
            // End the drag the skipped release would have ended; otherwise the still-focused badge
            // receives the next release and swallows placing a carried stack.
            if (owned && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) screen.isDragging = false
            !owned
        }
        Screens.getButtons(screen).add(badge)
        // Added after the badge so the calculator renders above inventory chrome.
        Screens.getButtons(screen).add(widget)
    }

    /**
     * Vanilla sends keys to the focused recipe book, which consumes them while its search box has
     * focus. Ask it first so calculator keys never steal text entry from the search field.
     */
    private fun recipeSearchConsumes(
        screen: EffectRenderingInventoryScreen<*>,
        key: Int,
        scancode: Int,
        modifiers: Int
    ): Boolean {
        val recipeBook = (screen as? InventoryScreen)?.recipeBookComponent ?: return false
        return screen.focused === recipeBook && recipeBook.isVisible &&
            recipeBook.keyPressed(key, scancode, modifiers)
    }

    /** Creative's search box is visible and accepts input exactly while the Search tab is selected. */
    private fun creativeSearchActive(screen: EffectRenderingInventoryScreen<*>): Boolean =
        screen is CreativeModeInventoryScreen && screen.children().any { it is EditBox && it.canConsumeInput() }

    private fun toggle(screen: EffectRenderingInventoryScreen<*>) {
        val session = CalculatorSession.shared
        val preferences = CalculatorUiPreferenceStore.shared
        val sidecarFits = frame(screen) != null
        when (session.inventoryToggle(sidecarFits)) {
            InventoryToggleResult.OPEN_DEDICATED -> {
                val minecraft = Minecraft.getInstance()
                minecraft.player?.closeContainer()
                minecraft.setScreen(CalculatorHelpScreen.wrapFirstOpen(CalculatorScreen(returnToInventory = true)))
            }
            InventoryToggleResult.SIDECAR_SHOWN -> {
                val minecraft = Minecraft.getInstance()
                val carryingStack = minecraft.player?.containerMenu?.carried?.isEmpty == false
                if (!carryingStack && !preferences.preferences.helpDismissed && !session.helpPromptedThisSession) {
                    session.markHelpPrompted()
                    openHelp(firstOpen = true)
                }
            }
            InventoryToggleResult.SIDECAR_HIDDEN -> Unit
        }
    }

    /**
     * Help replaces the inventory like settings/dedicated fallback, then reopens it with state intact.
     * [InventoryScreen] redirects itself to the Creative screen (and its last tab) when appropriate.
     */
    private fun openHelp(firstOpen: Boolean) {
        val minecraft = Minecraft.getInstance()
        minecraft.player?.closeContainer()
        minecraft.setScreen(CalculatorHelpScreen({ minecraft.player?.let(::InventoryScreen) }, firstOpen = firstOpen))
    }

    /** Settings replace the inventory like the dedicated fallback, then reopen it with the sidecar. */
    private fun openSettings() {
        val minecraft = Minecraft.getInstance()
        minecraft.player?.closeContainer()
        minecraft.setScreen(CalculatorSettingsScreen({ minecraft.player?.let(::InventoryScreen) }))
    }

    /** Sidecar placement for the screen's current state, or null when Dedicated is preferred or tight. */
    fun frame(screen: EffectRenderingInventoryScreen<*>): CalculatorFrame? {
        val minecraft = Minecraft.getInstance()
        val preferences = CalculatorUiPreferenceStore.shared.preferences
        if (preferences.preferredPresentation == CalculatorPresentationPreference.DEDICATED) {
            return null
        }
        val containerWidth = if (screen is CreativeModeInventoryScreen) CREATIVE_WIDTH else INVENTORY_WIDTH
        val recipeBook = (screen as? InventoryScreen)?.recipeBookComponent
        val centeredLeft = (screen.width - containerWidth) / 2
        val leftPos = recipeBook?.updateScreenPosition(screen.width, containerWidth) ?: centeredLeft
        val occupiedLeft = if (recipeBook?.isVisible == true && leftPos != centeredLeft) {
            (screen.width - RECIPE_BOOK_WIDTH) / 2 - RECIPE_BOOK_OFFSET
        } else {
            leftPos
        }
        var occupiedRight = leftPos + containerWidth
        if (minecraft.player?.activeEffects?.isNotEmpty() == true) {
            val effectsLeft = occupiedRight + EFFECTS_GAP
            val room = screen.width - effectsLeft
            if (room >= EFFECTS_COMPACT_WIDTH) {
                occupiedRight = effectsLeft + if (room >= EFFECTS_FULL_WIDTH) EFFECTS_FULL_WIDTH else EFFECTS_COMPACT_WIDTH
            }
        }
        val reservedLeft = if (preferences.badgeVisible) {
            BADGE_MARGIN + CalculatorBadge.SIZE + CalculatorPresentationLayout.MARGIN
        } else {
            CalculatorPresentationLayout.MARGIN
        }
        return CalculatorPresentationLayout.sidecar(
            screen.width,
            screen.height,
            minecraft.window.guiScale.toInt(),
            occupiedLeft,
            occupiedRight,
            preferences,
            reservedLeft
        )
    }
}
