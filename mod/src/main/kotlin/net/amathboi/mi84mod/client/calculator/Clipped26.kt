/*!stonecutter-disabled
package net.amathboi.mi84mod.client.calculator

import com.mojang.blaze3d.vertex.VertexConsumer
import kotlin.math.ceil
import kotlin.math.floor
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.gui.font.TextRenderable
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.state.gui.BlitRenderState
import net.minecraft.client.renderer.state.gui.GlyphRenderState
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import net.minecraft.util.FormattedCharSequence
import org.joml.Matrix3x2f
import org.joml.Vector2f

/*
 * What CalculatorClip draws on Minecraft 26.4: elements whose corners are already cut to the clip. Left out of the
 * builds for older versions.
 */

/** A rectangle of one color; its edges are in GUI units and fall on physical pixels. */
internal class ClippedFill private constructor(
    private val left: Float,
    private val top: Float,
    private val right: Float,
    private val bottom: Float,
    private val color: Int,
    private val scissor: ScreenRectangle?
) : GuiElementRenderState {
    private val bounds = touchedUnits(left, top, right, bottom, scissor)

    override fun buildVertices(vertexConsumer: VertexConsumer) {
        vertexConsumer.addVertex(left, top, 0f).setColor(color)
        vertexConsumer.addVertex(left, bottom, 0f).setColor(color)
        vertexConsumer.addVertex(right, bottom, 0f).setColor(color)
        vertexConsumer.addVertex(right, top, 0f).setColor(color)
    }

    override fun pipeline(): GuiPipeline = GuiPipeline.DEFAULT
    override fun textureSetup(): TextureSetup = TextureSetup.noTexture()
    override fun scissorArea(): ScreenRectangle? = scissor
    override fun bounds(): ScreenRectangle? = bounds

    companion object {
        /** Takes physical pixels. */
        fun add(graphics: GuiGraphics, left: Int, top: Int, right: Int, bottom: Int, color: Int) {
            if (left >= right || top >= bottom) return
            val guiScale = Minecraft.getInstance().window.guiScale.toFloat()
            graphics.guiRenderState.addGuiElement(
                ClippedFill(
                    left / guiScale, top / guiScale, right / guiScale, bottom / guiScale, color, graphics.scissorStack.peek()
                )
            )
        }
    }
}

/** A glyph or image that crosses the edge of the clip. */
internal class ClippedQuad private constructor(
    private val whole: GuiElementRenderState,
    private val left: Float,
    private val top: Float,
    private val right: Float,
    private val bottom: Float,
    private val bounds: ScreenRectangle?
) : GuiElementRenderState by whole {
    override fun bounds(): ScreenRectangle? = bounds

    override fun buildVertices(vertexConsumer: VertexConsumer) {
        val corners = QuadCorners()
        whole.buildVertices(corners)
        corners.emit(vertexConsumer, left, top, right, bottom)
    }

    companion object {
        /** Takes the clip in GUI units and the position in those of the pose. */
        fun addText(
            graphics: GuiGraphics, font: Font, text: FormattedCharSequence, x: Int, y: Int, color: Int,
            left: Float, top: Float, right: Float, bottom: Float
        ) {
            val pose = Matrix3x2f(graphics.pose())
            val scissor = graphics.scissorStack.peek()
            val prepared = font.prepareText(text, x.toFloat(), y.toFloat(), color, false, false, 0)
            var cut = false
            prepared.visit(object : Font.GlyphVisitor {
                override fun acceptRenderable(renderable: TextRenderable) {
                    val area = pose.areaOf(renderable)
                    cut = cut || area[0] < left || area[1] < top || area[2] > right || area[3] > bottom
                }
            })
            if (!cut) return graphics.text(font, text, x, y, color, false)
            prepared.visit(object : Font.GlyphVisitor {
                override fun acceptRenderable(renderable: TextRenderable) {
                    val area = pose.areaOf(renderable)
                    val bounds = touchedUnits(
                        maxOf(area[0], left), maxOf(area[1], top), minOf(area[2], right), minOf(area[3], bottom), scissor
                    )
                    graphics.guiRenderState.addGuiElement(
                        ClippedQuad(GlyphRenderState(pose, renderable, scissor), left, top, right, bottom, bounds)
                    )
                }
            })
        }

        /** [image] in place of itself, cut to the clip in GUI units. */
        fun addImage(graphics: GuiGraphics, image: BlitRenderState, left: Float, top: Float, right: Float, bottom: Float) {
            val first = image.pose.transformPosition(image.x0.toFloat(), image.y0.toFloat(), Vector2f())
            val second = image.pose.transformPosition(image.x1.toFloat(), image.y1.toFloat(), Vector2f())
            val bounds = touchedUnits(
                maxOf(first.x, left), maxOf(first.y, top), minOf(second.x, right), minOf(second.y, bottom), image.scissorArea
            )
            graphics.guiRenderState.addGuiElement(ClippedQuad(image, left, top, right, bottom, bounds))
        }

        private fun Matrix3x2f.areaOf(glyph: TextRenderable): FloatArray {
            val first = transformPosition(glyph.left(), glyph.top(), Vector2f())
            val second = transformPosition(glyph.right(), glyph.bottom(), Vector2f())
            return floatArrayOf(first.x, first.y, second.x, second.y)
        }
    }
}

/** Collects the four corners of upright quads and passes them on cut to a rectangle, texture included. */
private class QuadCorners : VertexConsumer {
    private class Corner(val x: Float, val y: Float, val z: Float) {
        var color = 0
        var u = 0f
        var v = 0f
        var light: Pair<Int, Int>? = null
    }

    private val corners = ArrayList<Corner>()

    override fun addVertex(x: Float, y: Float, z: Float): VertexConsumer = apply { corners += Corner(x, y, z) }
    override fun setColor(r: Int, g: Int, b: Int, a: Int): VertexConsumer = setColor((a shl 24) or (r shl 16) or (g shl 8) or b)
    override fun setColor(color: Int): VertexConsumer = apply { corners.last().color = color }
    override fun setUv(u: Float, v: Float): VertexConsumer = apply { corners.last().u = u; corners.last().v = v }
    override fun setUv2(u: Int, v: Int): VertexConsumer = apply { corners.last().light = u to v }

    // Not part of what the GUI draws.
    override fun setUv1(u: Int, v: Int): VertexConsumer = this
    override fun setUv3(u: Float, v: Float): VertexConsumer = this
    override fun setNormal(x: Float, y: Float, z: Float): VertexConsumer = this
    override fun setLineWidth(width: Float): VertexConsumer = this

    fun emit(target: VertexConsumer, left: Float, top: Float, right: Float, bottom: Float) {
        corners.chunked(CORNERS).forEach { quad ->
            val start = quad.reduce { a, b -> if (b.x <= a.x && b.y <= a.y) b else a }
            val end = quad.reduce { a, b -> if (b.x >= a.x && b.y >= a.y) b else a }
            if (start.x >= right || start.y >= bottom || end.x <= left || end.y <= top) return@forEach
            quad.forEach { corner ->
                val x = corner.x.coerceIn(left, right)
                val y = corner.y.coerceIn(top, bottom)
                target.addVertex(x, y, corner.z)
                    .setColor(corner.color)
                    .setUv(between(x, start.x, end.x, start.u, end.u), between(y, start.y, end.y, start.v, end.v))
                corner.light?.let { (u, v) -> target.setUv2(u, v) }
            }
        }
    }

    private fun between(at: Float, start: Float, end: Float, first: Float, last: Float): Float =
        if (end == start) first else first + (at - start) / (end - start) * (last - first)

    private companion object {
        const val CORNERS = 4
    }
}

/** Every GUI unit an area touches: the game puts what comes later above what it overlaps by these. */
private fun touchedUnits(left: Float, top: Float, right: Float, bottom: Float, scissor: ScreenRectangle?): ScreenRectangle? {
    val x = floor(left).toInt()
    val y = floor(top).toInt()
    val units = ScreenRectangle(x, y, ceil(right).toInt() - x, ceil(bottom).toInt() - y)
    return if (scissor != null) scissor.intersection(units) else units.takeIf { it.width > 0 && it.height > 0 }
}
*/