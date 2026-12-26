package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBindingLabels
import net.amathboi.mi84mod.client.calculator.ui.CalculatorClickSound
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorKeyHints
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarration
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationControl
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.calculator.ui.KeyHintContent
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Tooltip
//? if >1.20.1 {
import net.minecraft.client.gui.navigation.ScreenRectangle
//?} else
//import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.inventory.tooltip.BelowOrAboveWidgetTooltipPositioner
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents

/** The game's own feedback for the calculator: anchored tooltips and the quiet click sound. */
object CalculatorFeedback {
    fun tooltip(
        control: CalculatorPresentationControl,
        frame: CalculatorFrame,
        bindings: CalculatorBindingLabels
    ): Component = Component.literal(CalculatorNarration.describeControl(control, frame, bindings))

    private fun showControlTooltip(
        canvas: MinecraftCanvas,
        mouseX: Int,
        mouseY: Int,
        control: CalculatorPresentationControl,
        frame: CalculatorFrame,
        bindings: CalculatorBindingLabels,
        anchorToControl: Boolean
    ) {
        canvas.tooltip(
            Tooltip.splitTooltip(Minecraft.getInstance(), tooltip(control, frame, bindings)),
            if (anchorToControl) beside(frame.controlBounds(control)) else DefaultTooltipPositioner.INSTANCE,
            mouseX,
            mouseY
        )
    }

    private fun showKeyHintTooltip(canvas: MinecraftCanvas, mouseX: Int, mouseY: Int, hint: KeyHintContent, anchorRect: GuiRect) {
        val font = Minecraft.getInstance().font
        canvas.tooltip(hint.lines.flatMap { font.split(Component.literal(it), 220) }, beside(anchorRect), mouseX, mouseY)
    }

    /** Toolbar tooltips, plus a hint for the key selected with the keyboard. Hovering a key shows nothing. */
    fun renderActiveTooltip(
        canvas: MinecraftCanvas,
        mouseX: Int,
        mouseY: Int,
        frame: CalculatorFrame,
        hoveredControl: CalculatorPresentationControl?,
        focusedControl: CalculatorPresentationControl?,
        focusedKey: CalculatorKeyLayout.KeyHitbox?,
        hintsEnabled: Boolean,
        activeLayer: ModifierLayer,
        alphaLocked: Boolean,
        bindings: CalculatorBindingLabels
    ) {
        when {
            hoveredControl != null -> showControlTooltip(canvas, mouseX, mouseY, hoveredControl, frame, bindings, anchorToControl = false)
            focusedControl != null -> showControlTooltip(canvas, mouseX, mouseY, focusedControl, frame, bindings, anchorToControl = true)
            hintsEnabled && focusedKey != null -> showKeyHintTooltip(
                canvas, mouseX, mouseY,
                CalculatorKeyHints.buildHint(focusedKey.key, activeLayer, alphaLocked, bindings, keypadFocused = true),
                frame.keyScreenBounds(focusedKey)
            )
        }
    }

    fun playClickSound(setting: CalculatorClickSound) {
        if (setting != CalculatorClickSound.QUIET) return
        Minecraft.getInstance().soundManager.play(
            //? if >=26.4 {
            /*SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.15f, 0.2f)
            *///?} else {
            SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.15f, 0.2f)
            //?}
        )
    }

    //? if >1.20.1 {
    private fun beside(rect: GuiRect) = BelowOrAboveWidgetTooltipPositioner(
        ScreenRectangle(rect.left, rect.top, rect.right - rect.left, rect.bottom - rect.top)
    )
    //?} else {
    /*// This version places tooltips only beside a widget, so it gets one that is never shown.
    private fun beside(rect: GuiRect) = BelowOrAboveWidgetTooltipPositioner(
        Button.builder(Component.empty()) {}.bounds(rect.left, rect.top, rect.right - rect.left, rect.bottom - rect.top).build()
    )
    *///?}
}
