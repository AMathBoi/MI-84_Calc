package net.amathboi.mi84mod.client.calculator

import com.mojang.blaze3d.systems.RenderSystem
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import org.joml.Vector3f

/**
 * Pose-aware LCD clipping. Vanilla `GuiGraphics.enableScissor` ignores the pose, but the calculator
 * is drawn through a translated/scaled pose so it can use an integer number of physical pixels per
 * texel. Rectangles are given in the caller's local coordinates and converted to physical pixels.
 * Nested clips intersect; [pop] restores the enclosing clip.
 */
object CalculatorClip {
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
}
