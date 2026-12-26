package net.amathboi.mi84mod.client.calculator

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FormattedCharSequence
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline
import net.minecraft.network.chat.FontDescription
*///?} elif >=1.21.11 {
/*import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.FontDescription
*///?} elif <=1.20.1 {
/*import net.minecraft.client.gui.components.AbstractWidget
*///?}

/**
 * The one place that draws the calculator with the game's own graphics. A Minecraft version with another
 * `GuiGraphics` API changes only this adapter, not the renderers in `core`.
 */
class MinecraftCanvas(private val graphics: GuiGraphics) : GuiCanvas {
    private val font: Font = Minecraft.getInstance().font

    override fun fill(left: Int, top: Int, right: Int, bottom: Int, color: Int) =
        //? if >=26.4 {
        /*CalculatorClip.fill(graphics, left, top, right, bottom, color)
        *///?} else {
        graphics.fill(left, top, right, bottom, color)
        //?}

    override fun text(text: String, font: String, x: Int, y: Int, color: Int) {
        //? if >=26.4 {
        /*CalculatorClip.text(graphics, this.font, MinecraftFonts.component(text, font).visualOrderText, x, y, opaque(color))
        *///?} else {
        graphics.drawString(this.font, MinecraftFonts.component(text, font), x, y, color, false)
        //?}
    }

    override fun text(text: String, font: String, x: Float, y: Float, color: Int) =
        transformed(x, y, 1f) { text(text, font, 0, 0, color) }

    override fun image(
        texture: String,
        x: Int,
        y: Int,
        u: Int,
        v: Int,
        width: Int,
        height: Int,
        textureWidth: Int,
        textureHeight: Int
    ) {
        //? if >=26.4 {
        /*CalculatorClip.image(graphics, MinecraftFonts.asset(texture), x, y, u, v, width, height, textureWidth, textureHeight)
        *///?} elif >=1.21.11 {
        /*graphics.blit(RenderPipelines.GUI_TEXTURED, MinecraftFonts.asset(texture), x, y, u.toFloat(), v.toFloat(), width, height, textureWidth, textureHeight)
        *///?} else {
        graphics.blit(MinecraftFonts.asset(texture), x, y, u.toFloat(), v.toFloat(), width, height, textureWidth, textureHeight)
        //?}
    }

    override fun pushClip(left: Int, top: Int, right: Int, bottom: Int) = CalculatorClip.push(graphics, left, top, right, bottom)

    override fun popClip() = CalculatorClip.pop(graphics)

    override fun transformed(x: Float, y: Float, scale: Float, draw: () -> Unit) {
        val pose = graphics.pose()
        //? if >=1.21.11 {
        /*pose.pushMatrix()
        pose.translate(x, y)
        pose.scale(scale, scale)
        draw()
        pose.popMatrix()
        *///?} else {
        pose.pushPose()
        pose.translate(x, y, 0f)
        pose.scale(scale, scale, 1f)
        draw()
        pose.popPose()
        //?}
    }

    override val labelHeight: Int get() = font.lineHeight

    override fun labelWidth(text: String): Int = font.width(text)

    override fun labelStart(text: String, maxWidth: Int): String = font.plainSubstrByWidth(text, maxWidth)

    override fun label(text: String, x: Int, y: Int, color: Int) {
        //? if >=26.4 {
        /*CalculatorClip.text(graphics, font, Component.literal(text).visualOrderText, x, y, opaque(color))
        *///?} else {
        graphics.drawString(font, text, x, y, color, false)
        //?}
    }

    override fun buttonFace(x: Int, y: Int, width: Int, height: Int) {
        //? if >=26.4 {
        /*graphics.blitSprite(GuiPipeline.TEXTURED, BUTTON, x, y, width, height)
        *///?} elif >=1.21.11 {
        /*graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BUTTON, x, y, width, height)
        *///?} elif >1.20.1 {
        graphics.blitSprite(BUTTON, x, y, width, height)
        //?} else {
        /*graphics.blitNineSliced(AbstractWidget.WIDGETS_LOCATION, x, y, width, height, 20, 4, 200, 20, 0, 66)
        *///?}
    }

    /** A screen's own label, with the game's usual shadow. */
    fun label(text: Component, x: Int, y: Int, color: Int) {
        //? if >=26.4 {
        /*graphics.text(font, text, x, y, opaque(color))
        *///?} else {
        graphics.drawString(font, text, x, y, color)
        //?}
    }

    fun centeredLabel(text: Component, centerX: Int, y: Int, color: Int) {
        //? if >=26.4 {
        /*graphics.centeredText(font, text, centerX, y, opaque(color))
        *///?} else {
        graphics.drawCenteredString(font, text, centerX, y, color)
        //?}
    }

    fun outline(x: Int, y: Int, width: Int, height: Int, color: Int) {
        //? if >=26.4 {
        /*graphics.outline(x, y, width, height, color)
        *///?} else {
        graphics.renderOutline(x, y, width, height, color)
        //?}
    }

    /** Shows [lines] above everything else in this frame, in place of any other tooltip. */
    fun tooltip(lines: List<FormattedCharSequence>, positioner: ClientTooltipPositioner, mouseX: Int, mouseY: Int) {
        //? if >=1.21.11 {
        /*graphics.setTooltipForNextFrame(font, lines, positioner, mouseX, mouseY, true)
        *///?} else {
        Minecraft.getInstance().screen?.setTooltipForNextRenderPass(lines, positioner, true)
        //?}
    }

    //? if >=26.4 {
    /*// A color without alpha is opaque for the calculator, as it was for text in 1.21; the game now draws nothing.
    private fun opaque(color: Int): Int = if (color ushr 26 == 0) color or (0xFF shl 24) else color
    *///?}

    //? if >1.20.1 {
    private companion object {
        val BUTTON: ResourceLocation = ResourceLocation.withDefaultNamespace("widget/button")
    }
    //?}
}

/** The mod's fonts and textures under the names the calculator uses for them. */
object MinecraftFonts : LcdFontMetrics {
    private val styles = mutableMapOf<String, Style>()
    private val assets = mutableMapOf<String, ResourceLocation>()

    override fun width(text: String, font: String): Int = Minecraft.getInstance().font.width(component(text, font))

    override fun widthFloat(text: String, font: String): Float =
        Minecraft.getInstance().font.splitter.stringWidth(component(text, font))

    internal fun asset(path: String): ResourceLocation =
        //? if >1.20.1 {
        assets.getOrPut(path) { ResourceLocation.fromNamespaceAndPath("mi84_calc", path) }
        //?} else
        //assets.getOrPut(path) { ResourceLocation("mi84_calc", path) }

    internal fun component(text: String, font: String): Component =
        Component.literal(text).withStyle(styles.getOrPut(font) { Style.EMPTY.withFont(fontOf(asset(font))) })

    //? if >=1.21.11 {
    /*private fun fontOf(asset: ResourceLocation) = FontDescription.Resource(asset)
    *///?} else {
    private fun fontOf(asset: ResourceLocation) = asset
    //?}
}
