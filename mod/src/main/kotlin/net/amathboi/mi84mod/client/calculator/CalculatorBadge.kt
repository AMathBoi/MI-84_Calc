package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.BadgePlacement
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarration
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
//? if <1.21.11
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.narration.NarratedElementType
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component

/** Inventory badge that opens/toggles the calculator; replaces the ambiguous 0.3 `X` button. */
class CalculatorBadge(onPress: OnPress) :
    Button(0, 0, SIZE, SIZE, Component.translatable("mi84_calc.badge"), onPress, DEFAULT_NARRATION) {
    private var lastTooltipKey: String? = null

    init {
        refreshTooltip()
    }

    /** Shows the badge at [bounds], or hides it when there is no place for it. */
    fun moveTo(bounds: GuiRect?) {
        visible = bounds != null
        bounds?.let { setPosition(it.left, it.top) }
    }

    private fun refreshTooltip() {
        val bindings = CalculatorKeyMappings.bindingLabels()
        val keyLabel = bindings.displayOrUnbound(bindings.toggleCalculator)
        if (keyLabel != lastTooltipKey) {
            lastTooltipKey = keyLabel
            setTooltip(Tooltip.create(Component.translatable("mi84_calc.badge.tooltip", keyLabel)))
        }
    }

    //? if >=26.4 {
    /*// Showing the calculator leaves the keyboard where it was, for example in Creative's search.
    override fun shouldTakeFocusAfterInteraction(): Boolean = false

    override fun extractContents(guiGraphics: GuiGraphics) {
        refreshTooltip()
        extractDefaultSprite(guiGraphics)
        drawIcon(guiGraphics)
    }
    *///?} elif >=1.21.11 {
    /*override fun renderContents(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        refreshTooltip()
        renderDefaultSprite(guiGraphics)
        drawIcon(guiGraphics)
    }
    *///?} else {
    override fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        refreshTooltip()
        super.renderWidget(guiGraphics, mouseX, mouseY, delta)
    }

    override fun renderString(guiGraphics: GuiGraphics, font: Font, color: Int) = drawIcon(guiGraphics)
    //?}

    private fun drawIcon(guiGraphics: GuiGraphics) {
        CalculatorChrome.drawCalculatorIcon(
            MinecraftCanvas(guiGraphics),
            x + (SIZE - 10) / 2,
            y + (SIZE - 14) / 2,
            CalculatorUiPreferenceStore.shared.preferences.colorway
        )
    }

    override fun updateWidgetNarration(narrationElementOutput: NarrationElementOutput) {
        val narration = CalculatorNarration.describeBadge(CalculatorKeyMappings.bindingLabels())
        narrationElementOutput.add(NarratedElementType.TITLE, Component.literal(narration.title))
        narrationElementOutput.add(NarratedElementType.USAGE, Component.literal(narration.usage))
    }

    companion object {
        const val SIZE = BadgePlacement.SIZE
    }
}
