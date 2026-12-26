package net.amathboi.mi84mod.client.calculator.ui

import java.util.IdentityHashMap
import kotlin.math.max
import kotlin.math.min

/** One widget on an open screen, with those inside it. [key] is the same object for as long as the widget exists. */
class ScreenWidgetArea(
    val key: Any,
    val area: GuiRect,
    val visible: Boolean = true,
    val children: List<ScreenWidgetArea> = emptyList()
)

/** Finds the controls other mods put around an inventory among the widgets of its screen. */
object ModControls {
    /**
     * The areas to keep clear, by the widget they belong to; none for a visible widget that is in nobody's way.
     * Vanilla's own widgets need no exception: they are inside the [container] or have no area. A widget over the
     * whole container is a background or a group, so only the widgets inside it count.
     */
    fun outside(widgets: List<ScreenWidgetArea>, container: GuiRect, screenWidth: Int, screenHeight: Int): Map<Any, List<GuiRect>> {
        val areas = LinkedHashMap<Any, List<GuiRect>>()
        fun visit(widget: ScreenWidgetArea, around: GuiRect?) {
            if (!widget.visible) return
            val area = onScreen(widget.area, screenWidth, screenHeight)?.takeUnless { container in it }
            if (area != null) areas[widget.key] = listOf(area).filter { it !in container && (around == null || it !in around) }
            widget.children.forEach { visit(it, area ?: around) }
        }
        widgets.forEach { visit(it, null) }
        return areas
    }

    /** The visible part of [area], or null without one. */
    fun onScreen(area: GuiRect, screenWidth: Int, screenHeight: Int): GuiRect? =
        GuiRect(max(area.left, 0), max(area.top, 0), min(area.right, screenWidth), min(area.bottom, screenHeight))
            .takeIf { it.left < it.right && it.top < it.bottom }

    private operator fun GuiRect.contains(other: GuiRect): Boolean =
        left <= other.left && top <= other.top && right >= other.right && bottom >= other.bottom
}

/**
 * The controls to keep clear of, sampled once per frame. One that was shown keeps its place after it is hidden,
 * until [forget]: otherwise the calculator would jump back and forth with something that is only there while the
 * pointer is over it. A single frame does not count, because mods may still be setting up their widgets.
 */
class ShownControls {
    private var container: GuiRect? = null
    private var lastFrame: Map<Any, List<GuiRect>> = IdentityHashMap()
    private val remembered = IdentityHashMap<Any, List<GuiRect>>()

    var areas: List<GuiRect> = emptyList()
        private set

    /**
     * Takes the areas of the controls visible [now]; one that moved to where it needs none leaves nothing behind.
     * Areas remembered for another place of the [container] are dropped.
     */
    fun update(container: GuiRect, now: Map<Any, List<GuiRect>>) {
        if (container != this.container) forget()
        this.container = container
        val shown = IdentityHashMap(now)
        shown.forEach { (key, areas) ->
            if (key in lastFrame && remembered.put(key, areas) != areas) {
                // The same control made anew.
                remembered.entries.removeIf { it.key !in shown && it.value == areas }
            }
        }
        lastFrame = shown
        val hidden = remembered.filterKeys { it !in shown }.values.flatten().sortedWith(compareBy(GuiRect::left, GuiRect::top))
        areas = (now.values.flatten() + hidden).distinct()
    }

    fun forget() {
        container = null
        lastFrame = IdentityHashMap()
        remembered.clear()
        areas = emptyList()
    }
}
