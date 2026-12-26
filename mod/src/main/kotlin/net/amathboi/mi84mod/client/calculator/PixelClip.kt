/*!stonecutter-disabled
package net.amathboi.mi84mod.client.calculator

import kotlin.math.max
import kotlin.math.min

/** A clip in physical pixels from the window's top left, for versions that clip to whole GUI units by themselves. */
data class PixelClip(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = max(0, right - left)
    val height: Int get() = max(0, bottom - top)

    fun within(outer: PixelClip) =
        PixelClip(max(left, outer.left), max(top, outer.top), min(right, outer.right), min(bottom, outer.bottom))
}

/** Added to the game's own rectangle by a mixin. */
interface PixelClipHolder {
    fun `mi84_calc$getPixels`(): PixelClip?
    fun `mi84_calc$setPixels`(pixels: PixelClip?)
}
*/