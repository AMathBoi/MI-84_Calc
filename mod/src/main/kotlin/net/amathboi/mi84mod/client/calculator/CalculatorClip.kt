package net.amathboi.mi84mod.client.calculator

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import net.minecraft.client.Minecraft
//? if >=26.4 {
/*import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.state.gui.BlitRenderState
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FormattedCharSequence
import org.joml.Matrix3x2f
import org.joml.Vector2f
*///?} elif >=1.21.11 {
/*import net.minecraft.client.gui.navigation.ScreenRectangle
import org.joml.Vector2f
*///?} else {
import com.mojang.blaze3d.systems.RenderSystem
import org.joml.Vector3f
//?}

/**
 * Pose-aware LCD clipping. Vanilla `GuiGraphics.enableScissor` ignores the pose, but the calculator
 * is drawn through a translated/scaled pose so it can use an integer number of physical pixels per
 * texel. Rectangles are given in the caller's local coordinates and converted to physical pixels.
 * Nested clips intersect; [pop] restores the enclosing clip.
 *
 * On 1.21.11 the game draws at frame end and clips to whole GUI units; each pushed rectangle carries
 * its exact physical pixels for `GuiRendererMixin`. From 26.4 on, [fill], [image] and [text] cut what
 * they draw to the physical pixels of the clip themselves via `Clipped26.kt`.
 */
object CalculatorClip {
    //? if >=26.4 {
    /*private data class Rect(val left: Int, val top: Int, val right: Int, val bottom: Int)

    private val stack = ArrayDeque<Rect>()

    fun push(guiGraphics: GuiGraphics, left: Int, top: Int, right: Int, bottom: Int) {
        var rect = physical(guiGraphics, left, top, right, bottom)
        stack.lastOrNull()?.let { outer ->
            rect = Rect(
                max(rect.left, outer.left),
                max(rect.top, outer.top),
                min(rect.right, outer.right),
                min(rect.bottom, outer.bottom)
            )
        }
        stack.addLast(rect)
    }

    private fun physical(guiGraphics: GuiGraphics, left: Int, top: Int, right: Int, bottom: Int): Rect {
        val matrix = guiGraphics.pose()
        val first = matrix.transformPosition(Vector2f(left.toFloat(), top.toFloat()))
        val second = matrix.transformPosition(Vector2f(right.toFloat(), bottom.toFloat()))
        val guiScale = Minecraft.getInstance().window.guiScale
        return Rect(
            (min(first.x, second.x) * guiScale).roundToInt(),
            (min(first.y, second.y) * guiScale).roundToInt(),
            (max(first.x, second.x) * guiScale).roundToInt(),
            (max(first.y, second.y) * guiScale).roundToInt()
        )
    }

    fun pop(guiGraphics: GuiGraphics) {
        stack.removeLastOrNull()
    }

    fun fill(guiGraphics: GuiGraphics, left: Int, top: Int, right: Int, bottom: Int, color: Int) {
        val clip = stack.lastOrNull() ?: return guiGraphics.fill(left, top, right, bottom, color)
        val area = physical(guiGraphics, left, top, right, bottom)
        ClippedFill.add(
            guiGraphics,
            max(area.left, clip.left), max(area.top, clip.top), min(area.right, clip.right), min(area.bottom, clip.bottom),
            color
        )
    }

    /** Draws a region of [texture] at its own size. */
    fun image(
        guiGraphics: GuiGraphics, texture: ResourceLocation, x: Int, y: Int, u: Int, v: Int, width: Int, height: Int, textureWidth: Int, textureHeight: Int
    ) {
        val clip = stack.lastOrNull() ?: return guiGraphics.blit(
            GuiPipeline.TEXTURED, texture, x, y, u.toFloat(), v.toFloat(), width, height, textureWidth, textureHeight
        )
        val source = Minecraft.getInstance().textureManager.getTexture(texture)
        val image = BlitRenderState(
            GuiPipeline.TEXTURED, TextureSetup.singleTexture(source.textureView(), source.sampler()), Matrix3x2f(guiGraphics.pose()),
            x, y, x + width, y + height,
            u.toFloat() / textureWidth, (u + width).toFloat() / textureWidth, v.toFloat() / textureHeight, (v + height).toFloat() / textureHeight,
            -1, guiGraphics.scissorStack.peek()
        )
        val guiScale = Minecraft.getInstance().window.guiScale.toFloat()
        ClippedQuad.addImage(guiGraphics, image, clip.left / guiScale, clip.top / guiScale, clip.right / guiScale, clip.bottom / guiScale)
    }

    fun text(guiGraphics: GuiGraphics, font: Font, text: FormattedCharSequence, x: Int, y: Int, color: Int) {
        val clip = stack.lastOrNull() ?: return guiGraphics.text(font, text, x, y, color, false)
        val guiScale = Minecraft.getInstance().window.guiScale.toFloat()
        ClippedQuad.addText(
            guiGraphics, font, text, x, y, color,
            clip.left / guiScale, clip.top / guiScale, clip.right / guiScale, clip.bottom / guiScale
        )
    }
    *///?} elif >=1.21.11 {
    /*fun push(guiGraphics: GuiGraphics, left: Int, top: Int, right: Int, bottom: Int) {
        val matrix = guiGraphics.pose()
        val first = matrix.transformPosition(Vector2f(left.toFloat(), top.toFloat()))
        val second = matrix.transformPosition(Vector2f(right.toFloat(), bottom.toFloat()))
        val guiScale = Minecraft.getInstance().window.guiScale
        val own = PixelClip(
            (min(first.x, second.x) * guiScale).roundToInt(),
            (min(first.y, second.y) * guiScale).roundToInt(),
            (max(first.x, second.x) * guiScale).roundToInt(),
            (max(first.y, second.y) * guiScale).roundToInt()
        )
        val outer = guiGraphics.scissorStack.peek()?.let { area ->
            pixelsOf(area).`mi84_calc$getPixels`()
                ?: PixelClip(area.left() * guiScale, area.top() * guiScale, area.right() * guiScale, area.bottom() * guiScale)
        }
        val pixels = if (outer == null) own else own.within(outer)
        if (pixels.width == 0 || pixels.height == 0) {
            guiGraphics.scissorStack.push(ScreenRectangle.empty())
            return
        }
        val unitLeft = pixels.left.floorDiv(guiScale)
        val unitTop = pixels.top.floorDiv(guiScale)
        val area = guiGraphics.scissorStack.push(
            ScreenRectangle(
                unitLeft,
                unitTop,
                -(-pixels.right).floorDiv(guiScale) - unitLeft,
                -(-pixels.bottom).floorDiv(guiScale) - unitTop
            )
        )
        pixelsOf(area).`mi84_calc$setPixels`(pixels)
    }

    fun pop(guiGraphics: GuiGraphics) {
        guiGraphics.scissorStack.pop()
    }

    private fun pixelsOf(area: ScreenRectangle) = area as Any as PixelClipHolder
    *///?} else {
    private data class Rect(val left: Int, val top: Int, val right: Int, val bottom: Int)

    private val stack = ArrayDeque<Rect>()

    fun push(guiGraphics: GuiGraphics, left: Int, top: Int, right: Int, bottom: Int) {
        val matrix = guiGraphics.pose().last().pose()
        val first = matrix.transformPosition(Vector3f(left.toFloat(), top.toFloat(), 0f))
        val second = matrix.transformPosition(Vector3f(right.toFloat(), bottom.toFloat(), 0f))
        val guiScale = Minecraft.getInstance().window.guiScale
        var rect = Rect(
            (min(first.x, second.x) * guiScale).roundToInt(),
            (min(first.y, second.y) * guiScale).roundToInt(),
            (max(first.x, second.x) * guiScale).roundToInt(),
            (max(first.y, second.y) * guiScale).roundToInt()
        )
        stack.lastOrNull()?.let { outer ->
            rect = Rect(
                max(rect.left, outer.left),
                max(rect.top, outer.top),
                min(rect.right, outer.right),
                min(rect.bottom, outer.bottom)
            )
        }
        stack.addLast(rect)
        apply(guiGraphics, rect)
    }

    fun pop(guiGraphics: GuiGraphics) {
        stack.removeLastOrNull()
        val outer = stack.lastOrNull()
        if (outer != null) {
            apply(guiGraphics, outer)
        } else {
            guiGraphics.flush()
            RenderSystem.disableScissor()
        }
    }

    private fun apply(guiGraphics: GuiGraphics, rect: Rect) {
        guiGraphics.flush()
        val windowHeight = Minecraft.getInstance().window.height
        RenderSystem.enableScissor(
            rect.left,
            windowHeight - rect.bottom,
            max(0, rect.right - rect.left),
            max(0, rect.bottom - rect.top)
        )
    }
    //?}
}
