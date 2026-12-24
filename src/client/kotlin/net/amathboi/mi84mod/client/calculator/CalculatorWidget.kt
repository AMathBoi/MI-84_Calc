package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.controller.GraphCalcController
import net.amathboi.mi84mod.client.calculator.input.CalculatorInputEvent
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFocusState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFocusTarget
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarration
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarrationSnapshot
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationControl
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.ComponentPath
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarratedElementType
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.gui.navigation.FocusNavigationEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * Thin Minecraft adapter shared by the dedicated screen and the inventory sidecar. [frameProvider]
 * resolves the current placement (null hides the calculator); the widget delegates layout, focus
 * navigation, key hints, and narration to pure `ui/` models while keeping hit-testing exact.
 */
class CalculatorWidget(
    private val session: CalculatorSession,
    private val preferences: CalculatorUiPreferenceStore,
    private val frameProvider: () -> CalculatorFrame?,
    private val onClose: () -> Unit,
    private val onHelp: () -> Unit,
    private val onSettings: () -> Unit,
    private val wrapFocus: Boolean = true,
    initialEntryFocused: Boolean = false
) : AbstractWidget(0, 0, 0, 0, Component.translatable("mi84_calc.calculator")) {
    private val renderer = CalculatorRenderer(session.controller)
    private val keyboardBridge = CalculatorKeyboardBridge()
    private val focusState = CalculatorFocusState(
        initialTarget = if (initialEntryFocused) CalculatorFocusTarget.Entry else null
    )
    private var frame: CalculatorFrame? = null
    private var dragOffsetX = 0
    private var dragOffsetY = 0
    private var dragging = false
    private var pressedKey: CalculatorKeyLayout.KeyHitbox? = null
    private var lastNarration: CalculatorNarrationSnapshot? = null

    val entryFocused: Boolean get() = focusState.isEntryFocused
    val focusTarget: CalculatorFocusTarget? get() = focusState.target

    fun hasCalculatorFocus(): Boolean = focusState.isFocused && resolveFrame() != null
    fun isNonEntryFocus(): Boolean = focusState.isNonEntryFocused && resolveFrame() != null
    fun isKeyboardEntryActive(): Boolean =
        focusState.isEntryFocused && preferences.preferences.keyboardInputEnabled && resolveFrame() != null

    fun setEntryFocus(focused: Boolean) {
        if (!focused) {
            resetKeyboardState()
            focusState.clear()
            super.setFocused(false)
        } else {
            focusState.focusEntry(preferences.preferences.keyboardInputEnabled)
            super.setFocused(focusState.isFocused)
            if (focusState.isFocused) notifyNarrationIfChanged()
        }
    }

    fun returnToEntry(): Boolean {
        if (!preferences.preferences.keyboardInputEnabled) {
            clearEntryFocus()
            return false
        }
        resetKeyboardState()
        focusState.focusEntry(true)
        super.setFocused(true)
        notifyNarrationIfChanged()
        return true
    }

    fun clearEntryFocus() = setEntryFocus(false)
    fun resetKeyboardState() = keyboardBridge.reset()
    fun suppressNextChar() = keyboardBridge.suppressNextChar()

    fun shouldYieldPresentationKey(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
        keyboardBridge.shouldYieldPresentationKey(
            session.controller, isKeyboardEntryActive(), keyCode, scanCode, modifiers
        )

    override fun setFocused(focused: Boolean) {
        super.setFocused(focused)
        if (!focused) {
            resetKeyboardState()
            focusState.clear()
        } else if (!focusState.isFocused) {
            val entryAllowed = preferences.preferences.keyboardInputEnabled
            // Vanilla refocuses on every click. With typing off, that must not select a toolbar button.
            if (!entryAllowed && isLeftButtonHeld()) return
            resolveFrame()?.let { focusState.enterFromOutside(it, entryAllowed, true) }
            notifyNarrationIfChanged()
        }
    }

    override fun nextFocusPath(event: FocusNavigationEvent): ComponentPath? {
        val current = resolveFrame() ?: return null
        if (isFocused) return null
        val forward = (event as? FocusNavigationEvent.TabNavigation)?.forward ?: true
        focusState.enterFromOutside(current, preferences.preferences.keyboardInputEnabled, forward)
        return ComponentPath.leaf(this)
    }

    private fun resolveFrame(): CalculatorFrame? {
        val resolved = frameProvider()
        frame = resolved
        if (resolved == null) {
            setWidth(0); setHeight(0)
        } else {
            val bounds = resolved.bounds()
            x = bounds.left; y = bounds.top
            setWidth(bounds.right - bounds.left); setHeight(bounds.bottom - bounds.top)
        }
        return resolved
    }

    override fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        var current = resolveFrame() ?: return
        focusState.reconcile(current, preferences.preferences.keyboardInputEnabled)
        if (dragging) {
            if (isLeftButtonHeld()) {
                preferences.preview(current.dragged(preferences.preferences, mouseX - dragOffsetX, mouseY - dragOffsetY))
                current = resolveFrame() ?: return
            } else endDrag()
        }
        val prefs = preferences.preferences
        val hovered = if (!dragging && current.containsCalculator(mouseX.toDouble(), mouseY.toDouble())) {
            CalculatorKeyLayout.keyAt(
                current.toLocalX(mouseX.toDouble()), current.toLocalY(mouseY.toDouble()),
                0, 0, CalculatorKeyLayout.SOURCE_WIDTH, CalculatorKeyLayout.SOURCE_HEIGHT
            )
        } else null
        val focusedKey = (focusState.target as? CalculatorFocusTarget.KeypadKey)?.key?.let(CalculatorKeyLayout::hitbox)
        val focusedControl = (focusState.target as? CalculatorFocusTarget.Toolbar)?.control
        if (pressedKey != null && !isLeftButtonHeld()) pressedKey = null

        val pose = guiGraphics.pose()
        pose.pushPose()
        pose.translate(current.x.toFloat(), current.y.toFloat(), 0f)
        pose.scale(current.scale.toFloat(), current.scale.toFloat(), 1f)
        CalculatorShellRenderer.render(guiGraphics, 0, 0, prefs.colorway, hovered, pressedKey, focusedKey, prefs.typography, focusState.isFocused)
        renderer.render(guiGraphics, 0, 0, CalculatorKeyLayout.SOURCE_WIDTH, CalculatorKeyLayout.SOURCE_HEIGHT, prefs.reduceMotion, prefs.typography)
        pose.popPose()

        val hoveredControl = CalculatorChrome.renderControls(guiGraphics, current, prefs.colorway, mouseX, mouseY, focusedControl)
        CalculatorChrome.renderActiveTooltip(
            current, hoveredControl, focusedControl, focusedKey, prefs.hintsEnabled,
            session.controller.effectiveModifierLayer(), session.controller.state.alphaLocked,
            CalculatorKeyMappings.bindingLabels()
        )
    }

    override fun isMouseOver(mouseX: Double, mouseY: Double): Boolean =
        frame?.interceptsPointer(mouseX, mouseY) == true

    /** True over the toolbar beside the calculator, whose clicks leave typing focus where it is. */
    fun isOverToolbar(mouseX: Double, mouseY: Double): Boolean = resolveFrame()?.controlAt(mouseX, mouseY) != null

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val current = resolveFrame() ?: return false
        if (!current.interceptsPointer(mouseX, mouseY)) return false
        if (current.containsCalculator(mouseX, mouseY)) setEntryFocus(true)
        if (button != 0) return true
        current.controlAt(mouseX, mouseY)?.let { control ->
            if (current.isControlAvailable(control)) activate(control, current)
            return true
        }
        val localX = current.toLocalX(mouseX)
        val localY = current.toLocalY(mouseY)
        if (localY < CalculatorKeyLayout.KEYPAD_TOP) {
            dragging = true
            dragOffsetX = mouseX.toInt() - current.x
            dragOffsetY = mouseY.toInt() - current.y
            return true
        }
        CalculatorKeyLayout.keyAt(localX, localY, 0, 0, CalculatorKeyLayout.SOURCE_WIDTH, CalculatorKeyLayout.SOURCE_HEIGHT)?.let { hitbox ->
            pressedKey = hitbox
            session.controller.dispatch(CalculatorInputEvent(hitbox.key))
            CalculatorChrome.playClickSound(preferences.preferences.clickSound)
            notifyNarrationIfChanged()
        }
        return true
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button == 0) pressedKey = null
        if (!dragging || button != 0) return false
        endDrag()
        return true
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        val current = resolveFrame() ?: return false
        return keyboardBridge.handleFocusedKeyPress(
            session.controller, focusState, current, preferences.preferences.keyboardInputEnabled, wrapFocus,
            keyCode, scanCode, modifiers,
            onActivateControl = { activate(it, current) },
            onFreshAction = {
                CalculatorChrome.playClickSound(preferences.preferences.clickSound)
                notifyNarrationIfChanged()
            },
            onFocusChanged = ::notifyNarrationIfChanged
        )
    }

    override fun keyReleased(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        keyboardBridge.keyReleased(keyCode)
        return false
    }

    override fun charTyped(codePoint: Char, modifiers: Int): Boolean {
        if (focusState.isNonEntryFocused) return !CalculatorKeyboardBridge.hasSystemModifier(modifiers)
        if (!isKeyboardEntryActive()) return false
        return keyboardBridge.charTyped(session.controller, codePoint, modifiers) {
            CalculatorChrome.playClickSound(preferences.preferences.clickSound)
            notifyNarrationIfChanged()
        }
    }

    private fun isLeftButtonHeld(): Boolean =
        GLFW.glfwGetMouseButton(Minecraft.getInstance().window.window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS

    private fun endDrag() {
        dragging = false
        preferences.commit()
    }

    private fun activate(control: CalculatorPresentationControl, current: CalculatorFrame) {
        CalculatorChrome.playClickSound(preferences.preferences.clickSound)
        when (control) {
            CalculatorPresentationControl.TOGGLE_TOOLBAR -> preferences.update { it.copy(toolbarCollapsed = !it.toolbarCollapsed) }
            CalculatorPresentationControl.CLOSE -> { clearEntryFocus(); onClose() }
            CalculatorPresentationControl.HELP -> { clearEntryFocus(); onHelp() }
            CalculatorPresentationControl.SETTINGS -> { clearEntryFocus(); onSettings() }
            CalculatorPresentationControl.SWAP_SIDE -> preferences.update {
                it.copy(dock = if (current.side == CalculatorDock.LEFT) CalculatorDock.RIGHT else CalculatorDock.LEFT)
            }
            CalculatorPresentationControl.SMALLER -> preferences.update { current.resized(it, -1) }
            CalculatorPresentationControl.LARGER -> preferences.update { current.resized(it, 1) }
            CalculatorPresentationControl.RESET -> preferences.update { it.resetLayout() }
        }
    }

    private fun currentNarration(): CalculatorNarrationSnapshot = CalculatorNarration.describeWidget(
        focusState.target, session.controller.state.view, session.controller.effectiveModifierLayer(),
        session.controller.state.alphaLocked, frame, CalculatorKeyMappings.bindingLabels(),
        session.controller.state.homeError, session.controller.state.catalog, session.controller.state.recall,
        session.controller.state.calculation?.noticeable == true, session.controller.state.solver,
        session.controller.state.pieceCount, session.controller.state.template, session.controller.state.matrixEditor,
        session.controller.state.statisticsForm, session.controller.state.statisticsResults, session.controller.state.distributionForm,
        session.controller.state.yEquals, GraphCalcController.narration(session.controller.state), session.controller.state.notice,
        session.controller.state.functionMenu
    )

    private fun notifyNarrationIfChanged() {
        val snapshot = currentNarration()
        if (snapshot != lastNarration) {
            lastNarration = snapshot
            Minecraft.getInstance().screen?.triggerImmediateNarration(false)
        }
    }

    override fun updateWidgetNarration(narrationElementOutput: NarrationElementOutput) {
        val snapshot = currentNarration()
        lastNarration = snapshot
        narrationElementOutput.add(NarratedElementType.TITLE, Component.literal(snapshot.title))
        narrationElementOutput.add(NarratedElementType.USAGE, Component.literal(snapshot.usage))
        snapshot.hint?.let { narrationElementOutput.add(NarratedElementType.HINT, Component.literal(it)) }
    }
}
