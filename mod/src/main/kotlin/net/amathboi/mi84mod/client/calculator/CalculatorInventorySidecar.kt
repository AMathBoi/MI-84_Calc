package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.controller.InventoryToggleResult
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.InventoryArrangement
import net.amathboi.mi84mod.client.calculator.ui.PointerReleaseOwnership
import net.amathboi.mi84mod.client.calculator.ui.SidecarAutoSide
import net.amathboi.mi84mod.client.calculator.ui.SidecarInput
import net.amathboi.mi84mod.client.calculator.ui.SidecarSpace
import net.amathboi.mi84mod.client.compat.RecipeViewers
import net.amathboi.mi84mod.client.platform.ClientHooks
import net.amathboi.mi84mod.client.platform.ScreenListener
import net.minecraft.client.InputType
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.EditBox
//? if <26.4
import net.minecraft.client.gui.navigation.FocusNavigationEvent
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen

/**
 * Survival, Creative and supported replacement inventory integration: the calculator badge, the N/H/K keys and a sidecar
 * docked beside the occupied inventory area ([InventorySpaceReader]). Any container screen can be
 * attached; the client initializer decides which ones are. When no sidecar fits (or Dedicated
 * presentation is preferred), H/badge opens the dedicated screen instead.
 *
 * The sidecar starts unfocused so vanilla container keys and recipe search stay untouched. Clicking
 * the calculator body or Tabbing into it focuses the widget; Tab/Shift-Tab exit cleanly back to
 * vanilla controls without a focus trap. Toolbar clicks leave focus with whichever side has it.
 *
 * Creative's Search tab keeps its search box focused and handles keys and characters itself, so while
 * the calculator is focused nothing may reach it, and while it is not, every key belongs to search.
 * From 26.4 on that box takes text only while it has the focus, so the calculator hands it back.
 *
 * Item viewers and inventory mods act on keys and mouse buttons before the screen does, so the calculator takes
 * its own earlier still ([claimKey], [pressButton]). While a viewer's own search has the focus, the calculator
 * gives up its own.
 */
object CalculatorInventorySidecar {
    /** Key and character routing for the attached screen. */
    private var routes: InputRoutes? = null

    private class InputRoutes(
        val screen: AbstractContainerScreen<*>,
        val isTyping: () -> Boolean,
        val consumeKey: (key: Int, scancode: Int, modifiers: Int) -> Boolean,
        val consumeCreativeChar: (codePoint: Char, modifiers: Int) -> Boolean,
        val isOnCalculator: (mouseX: Double, mouseY: Double) -> Boolean,
        val press: (mouseX: Double, mouseY: Double, button: Int) -> SidecarInput.Press,
        val click: (mouseX: Double, mouseY: Double, button: Int) -> Unit,
        /** The buttons whose press the calculator claimed for itself. */
        val claimedButtons: PointerReleaseOwnership,
        /** The buttons whose press the inventory's screen gave to the calculator. */
        val sharedButtons: PointerReleaseOwnership
    )

    private fun routesOf(screen: Screen?): InputRoutes? = routes?.takeIf { it.screen === screen }

    /** The side AUTO chose for the sidecar that is shown now. */
    private val autoSide = SidecarAutoSide()

    /** The controls other mods show on the attached screen. */
    private val otherControls = InventoryControls()

    @Volatile
    private var lastArrangement: Pair<ArrangementInputs, InventoryArrangement>? = null

    /** True when a character typed in [screen] belongs to the calculator and must not reach search. */
    fun consumeCreativeChar(screen: CreativeModeInventoryScreen, codePoint: Char, modifiers: Int): Boolean =
        routesOf(screen)?.consumeCreativeChar?.invoke(codePoint, modifiers) == true

    /**
     * Offers a pressed or repeated key to the focused calculator before any other mod sees it. True when it was
     * dealt with; the few keys the calculator leaves over go to vanilla only. A key that is not the calculator's
     * alone is left to other mods first and reaches it through the screen's own key event.
     */
    fun claimKey(screen: Screen, key: Int, scancode: Int, modifiers: Int): Boolean {
        val routes = routesOf(screen) ?: return false
        val minecraft = Minecraft.getInstance()
        val claimed = SidecarInput.claimsKey(
            modifierOnly = CalculatorKeyboardBridge.isModifierOnlyKey(key),
            functionKey = key != GameKeys.TAB && key != GameKeys.ESCAPE &&
                CalculatorKeyboardBridge.isSystemPassThroughKey(key),
            calculatorKey = CalculatorKeyMappings.isCalculatorKey(key, scancode),
            gameShortcut = GameKeys.isNarratorShortcut(key, scancode, modifiers) || GameKeys.isDebugKeyHeld() ||
                minecraft.options.keyFullscreen.matches(key, scancode) || minecraft.options.keyScreenshot.matches(key, scancode)
        )
        return claimed && routes.consumeKey(key, scancode, modifiers)
    }

    /** True while keys typed on [screen] go to the calculator. */
    fun isTyping(screen: Screen): Boolean = routesOf(screen)?.isTyping?.invoke() == true

    /** True over the calculator, its open toolbar and the visible badge. */
    fun isOnCalculator(screen: Screen?, mouseX: Double, mouseY: Double): Boolean =
        routesOf(screen)?.isOnCalculator?.invoke(mouseX, mouseY) == true

    /**
     * Handles a mouse press before any other mod sees it, and tells who else may. A press elsewhere takes the focus
     * from the calculator: viewers remember which widget had it when their search takes it, and later restore that one.
     */
    fun pressButton(screen: Screen, mouseX: Double, mouseY: Double, button: Int, modifiers: Int): SidecarInput.Press {
        val routes = routesOf(screen) ?: return SidecarInput.Press.INVENTORY
        val press = routes.press(mouseX, mouseY, button)
        routes.claimedButtons.press(button, press == SidecarInput.Press.CALCULATOR)
        if (press == SidecarInput.Press.CALCULATOR) {
            // As vanilla does before it calls the screen.
            screen.afterMouseAction()
            //? if >=26.4 {
            /*routes.click(mouseX, mouseY, button)
            *///?} else {
            val control = (modifiers and GameKeys.MOD_CONTROL) != 0
            val used = if (GameInput.controlClicksRight && button == GameKeys.MOUSE_LEFT && control) GameKeys.MOUSE_RIGHT else button
            GameInput.clickOn(screen) { routes.click(mouseX, mouseY, used) }
            //?}
        }
        return press
    }

    /**
     * True when this release ends a press the calculator claimed. Nobody else saw the press, and with a carried stack
     * outside the container, AbstractContainerScreen.mouseReleased would throw it.
     */
    fun releaseButton(screen: Screen, button: Int): Boolean {
        val claimed = routesOf(screen)?.claimedButtons?.consumeRelease(button) == true
        // End the drag the skipped release would have ended; otherwise the still-focused badge
        // receives the next release and swallows placing a carried stack.
        if (claimed && button == GameKeys.MOUSE_LEFT) screen.isDragging = false
        return claimed
    }

    /** True while [button] is held after a press the calculator and others got. */
    fun ownsButton(screen: Screen?, button: Int): Boolean = routesOf(screen)?.sharedButtons?.isOwned(button) == true

    fun attach(screen: AbstractContainerScreen<*>) {
        val session = CalculatorSession.shared
        val preferences = CalculatorUiPreferenceStore.shared
        val badge = CalculatorBadge { toggle(screen) }
        startOver(screen)
        badge.moveTo(arrangement(screen).badge)
        CalculatorScreenAreas.attach(screen, badge)
        val widget = CalculatorWidget(
            session,
            preferences,
            { if (session.sidecarOpen) frame(screen) else null },
            onClose = session::closeSidecar,
            onHelp = { openHelp(screen, firstOpen = false) },
            onSettings = { openSettings(screen) },
            onReset = ::resetLayout,
            wrapFocus = false,
            initialEntryFocused = false
        )
        val heldPresentationKeys = mutableSetOf<Int>()

        fun dropFocus() {
            widget.clearEntryFocus()
            if (screen.focused === widget) screen.focused = null
        }

        fun blurCalculator() {
            val hadFocus = screen.focused === widget
            dropFocus()
            if (hadFocus) returnToCreativeSearch(screen)
        }

        /** Runs [key] on the focused calculator; true when vanilla should see it as well. */
        fun focusedKey(key: Int, scancode: Int, modifiers: Int): Boolean {
            val searchActive = creativeSearchOpen(screen)
            val inventoryKey = Minecraft.getInstance().options.keyInventory.matches(key, scancode)
            if (CalculatorKeyboardBridge.hasSystemModifier(modifiers)) {
                // An inventory with a focused text field on it does not close.
                //? if >=26.4
                //if (!searchActive && (inventoryKey || key == GameKeys.ESCAPE)) blurCalculator()
                return SidecarInput.reachesInventory(inventoryKey || key == GameKeys.ESCAPE, focusKept = true, searchActive)
            }
            if (key == GameKeys.ESCAPE) {
                if (heldPresentationKeys.add(key)) {
                    when {
                        widget.isNonEntryFocus() && preferences.preferences.keyboardInputEnabled ->
                            widget.returnToEntry()
                        widget.isNonEntryFocus() -> blurCalculator()
                        !session.controller.dismissTransientOverlay() -> blurCalculator()
                    }
                }
                return false
            }
            if (!widget.shouldYieldPresentationKey(key, scancode, modifiers)) {
                when {
                    inventoryKey -> {
                        blurCalculator()
                        // Creative search would type the key instead of closing the inventory.
                        if (searchActive) screen.onClose()
                        return !searchActive
                    }
                    !CalculatorKeyMappings.toggleCalculator.isUnbound &&
                        CalculatorKeyMappings.toggleCalculator.matches(key, scancode) -> {
                        if (heldPresentationKeys.add(key)) {
                            blurCalculator()
                            toggle(screen)
                        }
                        return false
                    }
                    !CalculatorKeyMappings.resetLayout.isUnbound &&
                        CalculatorKeyMappings.resetLayout.matches(key, scancode) -> {
                        widget.suppressNextChar()
                        if (heldPresentationKeys.add(key)) resetLayout()
                        return false
                    }
                    !CalculatorKeyMappings.toggleBadge.isUnbound &&
                        CalculatorKeyMappings.toggleBadge.matches(key, scancode) -> {
                        widget.suppressNextChar()
                        if (heldPresentationKeys.add(key)) {
                            preferences.update { it.copy(badgeVisible = !it.badgeVisible) }
                            badge.moveTo(arrangement(screen).badge)
                        }
                        return false
                    }
                }
            }
            // Consumed keys are blocked from vanilla container handling (1-9, Q, F, T, yielded
            // Alpha E/H/N/K, Keypad/Toolbar arrows/Enter/Space); Tab exits back to vanilla.
            if (widget.keyPressed(key, scancode, modifiers)) return false
            val focusKept = widget.hasCalculatorFocus()
            if (searchActive && !focusKept) blurCalculator()
            return SidecarInput.reachesInventory(closesInventory = false, focusKept, searchActive)
        }

        fun consumeFocusedKey(key: Int, scancode: Int, modifiers: Int): Boolean {
            // Repeats of a key the calculator consumed stay consumed until it is released.
            if (!widget.hasCalculatorFocus()) return key in heldPresentationKeys
            if (RecipeViewers.bridge.searchFocused || !session.sidecarOpen || frame(screen) == null) {
                blurCalculator()
                return false
            }
            //? if >=26.4
            //if (!widget.isKeyboardEntryActive() || key == GameKeys.TAB)
            when (key) {
                GameKeys.TAB -> Minecraft.getInstance().setLastInputType(InputType.KEYBOARD_TAB)
                in GameKeys.RIGHT..GameKeys.UP -> Minecraft.getInstance().setLastInputType(InputType.KEYBOARD_ARROW)
            }
            if (focusedKey(key, scancode, modifiers)) {
                screen.afterKeyboardAction()
                screen.keyPressed(key, scancode, modifiers)
            }
            return true
        }

        fun consumeCreativeChar(codePoint: Char, modifiers: Int): Boolean =
            if (widget.hasCalculatorFocus()) {
                widget.charTyped(codePoint, modifiers)
                true
            } else {
                // The character of a key the calculator consumed, such as H closing the sidecar.
                heldPresentationKeys.isNotEmpty()
            }

        fun isOnWidget(mouseX: Double, mouseY: Double): Boolean =
            widget.isMouseOver(mouseX, mouseY) || widget.isOverToolbar(mouseX, mouseY)

        fun isOnCalculator(mouseX: Double, mouseY: Double): Boolean =
            isOnWidget(mouseX, mouseY) || badge.visible && badge in screen.children() && badge.isMouseOver(mouseX, mouseY)

        val sharedButtons = PointerReleaseOwnership()
        routes = InputRoutes(
            screen,
            isTyping = widget::hasCalculatorFocus,
            ::consumeFocusedKey,
            ::consumeCreativeChar,
            ::isOnCalculator,
            press = { mouseX, mouseY, button ->
                if (!isOnWidget(mouseX, mouseY)) blurCalculator()
                val onCalculator = isOnCalculator(mouseX, mouseY)
                val leftButton = button == GameKeys.MOUSE_LEFT
                val carryingStack = !screen.menu.carried.isEmpty
                // The toolbar leaves typing to search.
                if (onCalculator && leftButton && !carryingStack && !widget.isOverToolbar(mouseX, mouseY)) RecipeViewers.releaseSearch()
                SidecarInput.press(onCalculator, leftButton, viewerSearchFocused = RecipeViewers.bridge.searchFocused, carryingStack)
            },
            click = { mouseX, mouseY, button ->
                // On the toolbar vanilla would focus the calculator, taking typing away from search.
                if (widget.isOverToolbar(mouseX, mouseY)) widget.mouseClicked(mouseX, mouseY, button)
                else screen.mouseClicked(mouseX, mouseY, button)
            },
            claimedButtons = PointerReleaseOwnership(),
            sharedButtons
        )

        fun allowKey(key: Int, scancode: Int, modifiers: Int): Boolean {
            // Typing in an item viewer's search box.
            if (RecipeViewers.bridge.searchFocused) return true
            // The keys a focused calculator did not claim: the inventory must not act on them either.
            if (consumeFocusedKey(key, scancode, modifiers)) return false
            //? if >=26.4 {
            /*// Typing in any text field on the inventory, such as either search box.
            if (screen.isInputCaptured) return true
            *///?} else {
            if (creativeSearchOpen(screen)) {
                // Search ignores Tab, so it can reach the sidecar; every other key is search input.
                if (key != GameKeys.TAB || CalculatorKeyboardBridge.hasSystemModifier(modifiers)) return true
                val forward = (modifiers and GameKeys.MOD_SHIFT) == 0
                if (widget.nextFocusPath(FocusNavigationEvent.TabNavigation(forward)) == null) return true
                screen.focused = widget
                return false
            }
            //?}

            val calculatorKeys = listOf(
                CalculatorKeyMappings.resetLayout,
                CalculatorKeyMappings.toggleCalculator,
                CalculatorKeyMappings.toggleBadge
            )
            return when {
                calculatorKeys.none { !it.isUnbound && it.matches(key, scancode) } -> true
                // Typing in the recipe-book search box: route the key exactly as vanilla would.
                //? if <26.4
                recipeSearchConsumes(screen, key, scancode, modifiers) -> false
                !CalculatorKeyMappings.resetLayout.isUnbound &&
                    CalculatorKeyMappings.resetLayout.matches(key, scancode) -> {
                    if (heldPresentationKeys.add(key)) resetLayout()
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
                        badge.moveTo(arrangement(screen).badge)
                    }
                    false
                }
                else -> true
            }
        }

        ClientHooks.current.listen(screen, object : ScreenListener {
            override fun allowKeyPress(key: Int, scancode: Int, modifiers: Int): Boolean = allowKey(key, scancode, modifiers)

            override fun afterKeyRelease(key: Int, scancode: Int, modifiers: Int) {
                heldPresentationKeys.remove(key)
                widget.keyReleased(key, scancode, modifiers)
            }

            override fun removed() {
                if (routes?.screen === screen) {
                    routes = null
                    otherControls.forget()
                }
                CalculatorScreenAreas.detach(screen)
                heldPresentationKeys.clear()
                dropFocus()
            }

            // The first frame drawn settles AUTO's side: by then every other mod has finished its own setup.
            override fun beforeRender() {
                // Typing goes to one place, however the viewer's search got the focus.
                if (widget.hasCalculatorFocus() && RecipeViewers.bridge.searchFocused) blurCalculator()
                // A calculator that was closed or takes no typing leaves the keyboard to the inventory.
                //? if >=26.4
                //if (screen.focused === widget && !widget.hasCalculatorFocus()) blurCalculator()
                otherControls.update(screen)
                val arrangement = arrangement(screen)
                if (session.sidecarOpen) autoSide.settle(arrangement.frame)
                badge.moveTo(arrangement.badge)
            }

            // Only shared presses come this way; the others are claimed in pressButton and releaseButton.
            override fun allowMouseClick(mouseX: Double, mouseY: Double, button: Int): Boolean {
                if (!widget.isOverToolbar(mouseX, mouseY)) return true
                // Handled here because vanilla would focus the calculator, taking typing away from search.
                sharedButtons.press(button, true)
                widget.mouseClicked(mouseX, mouseY, button)
                return false
            }

            override fun beforeMouseClick(mouseX: Double, mouseY: Double, button: Int) {
                sharedButtons.press(button, isOnCalculator(mouseX, mouseY))
            }

            override fun allowMouseRelease(button: Int): Boolean {
                val owned = sharedButtons.consumeRelease(button)
                if (owned && button == GameKeys.MOUSE_LEFT) screen.isDragging = false
                return !owned
            }
        })
        ClientHooks.current.addWidget(screen, badge)
        // Added after the badge so the calculator renders above inventory chrome.
        ClientHooks.current.addWidget(screen, widget)
    }

    //? if >=1.21.11 && <26.4 {
    /*/** The screen itself asks its recipe book first, whatever has the focus. */
    private fun recipeSearchConsumes(
        screen: AbstractContainerScreen<*>,
        key: Int,
        scancode: Int,
        modifiers: Int
    ): Boolean {
        val recipeBook = InventorySpaceReader.recipeBook(screen) ?: return false
        return recipeBook.isVisible && recipeBook.keyPressed(key, scancode, modifiers)
    }
    *///?} elif <1.21.11 {
    /**
     * Vanilla sends keys to the focused recipe book, which consumes them while its search box has
     * focus. Ask it first so calculator keys never steal text entry from the search field.
     */
    private fun recipeSearchConsumes(
        screen: AbstractContainerScreen<*>,
        key: Int,
        scancode: Int,
        modifiers: Int
    ): Boolean {
        val recipeBook = InventorySpaceReader.recipeBook(screen) ?: return false
        return screen.focused === recipeBook && recipeBook.isVisible &&
            recipeBook.keyPressed(key, scancode, modifiers)
    }
    //?}

    /** Creative's search box is visible exactly while the Search tab is selected. */
    private fun creativeSearch(screen: AbstractContainerScreen<*>): EditBox? =
        (screen as? CreativeModeInventoryScreen)?.children()?.firstNotNullOfOrNull { child -> (child as? EditBox)?.takeIf { it.isVisible } }

    private fun creativeSearchOpen(screen: AbstractContainerScreen<*>): Boolean = creativeSearch(screen) != null

    private fun returnToCreativeSearch(screen: AbstractContainerScreen<*>) {
        //? if >=26.4
        //if (!RecipeViewers.bridge.searchFocused) creativeSearch(screen)?.let { screen.focused = it }
    }

    private fun toggle(screen: AbstractContainerScreen<*>) {
        val session = CalculatorSession.shared
        val preferences = CalculatorUiPreferenceStore.shared
        startOver(screen)
        val sidecarFits = frame(screen) != null
        when (session.inventoryToggle(sidecarFits)) {
            InventoryToggleResult.OPEN_DEDICATED -> {
                val minecraft = Minecraft.getInstance()
                val inventory = InventoryReturn.to(screen)
                minecraft.player?.closeContainer()
                minecraft.setScreen(CalculatorHelpScreen.wrapFirstOpen(CalculatorScreen(inventory)))
            }
            InventoryToggleResult.SIDECAR_SHOWN -> {
                val minecraft = Minecraft.getInstance()
                val carryingStack = minecraft.player?.containerMenu?.carried?.isEmpty == false
                if (!carryingStack && !preferences.preferences.helpDismissed && !session.helpPromptedThisSession) {
                    session.markHelpPrompted()
                    openHelp(screen, firstOpen = true)
                }
            }
            InventoryToggleResult.SIDECAR_HIDDEN -> Unit
        }
    }

    /**
     * Help replaces the inventory like settings/dedicated fallback, then reopens it with state intact.
     */
    private fun openHelp(screen: AbstractContainerScreen<*>, firstOpen: Boolean) {
        val minecraft = Minecraft.getInstance()
        val inventory = InventoryReturn.to(screen)
        minecraft.player?.closeContainer()
        minecraft.setScreen(CalculatorHelpScreen(inventory, firstOpen = firstOpen))
    }

    /** Settings replace the inventory like the dedicated fallback, then reopen it with the sidecar. */
    private fun openSettings(screen: AbstractContainerScreen<*>) {
        val minecraft = Minecraft.getInstance()
        val inventory = InventoryReturn.to(screen)
        minecraft.player?.closeContainer()
        minecraft.setScreen(CalculatorSettingsScreen(inventory))
    }

    private fun resetLayout() {
        routes?.screen?.let(::startOver)
        CalculatorUiPreferenceStore.shared.update { it.resetLayout() }
    }

    /** Lets AUTO choose again, from what is on [screen] now. */
    private fun startOver(screen: AbstractContainerScreen<*>) {
        autoSide.forget()
        otherControls.forget()
        otherControls.update(screen)
    }

    /**
     * Sidecar placement for the screen's current state, or null when Dedicated is preferred or tight, or when
     * another mod has taken the calculator off the screen, as Inventorio can be told to do with foreign controls.
     */
    fun frame(screen: AbstractContainerScreen<*>): CalculatorFrame? =
        arrangement(screen).frame?.takeIf { screen.children().any { it is CalculatorWidget } }

    /**
     * Read live on every call, but computed again only when something it depends on has changed: item viewers
     * ask for the calculator's areas many times per frame.
     */
    private fun arrangement(screen: AbstractContainerScreen<*>): InventoryArrangement {
        val inputs = ArrangementInputs(
            InventorySpaceReader.read(screen, otherControls),
            Minecraft.getInstance().window.guiScale.toInt(),
            CalculatorUiPreferenceStore.shared.preferences,
            autoSide.side,
            CalculatorSession.shared.sidecarOpen
        )
        lastArrangement?.let { (lastInputs, result) -> if (lastInputs == inputs) return result }
        return inputs.arrange().also { lastArrangement = inputs to it }
    }

    private data class ArrangementInputs(
        val space: SidecarSpace,
        val guiScale: Int,
        val preferences: CalculatorUiPreferences,
        val shownSide: CalculatorDock?,
        val calculatorShown: Boolean
    ) {
        fun arrange() = InventoryArrangement.of(space, guiScale, preferences, shownSide, calculatorShown)
    }
}
