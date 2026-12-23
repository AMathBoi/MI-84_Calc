package net.amathboi.mi84mod.client.calculator.ui

/**
 * How far a line that is wider than its place is moved to the left. As on the reference calculator it stands still while
 * the cursor moves in what is visible. Where text goes on, an arrow of [mark] units covers the edge.
 */
class LinePan(private val mark: Int) {
    private var line: Any? = null
    private var offset = 0

    /** The offset for [line], which is [width] wide with its cursor, so that the cursor shows in [room]. */
    fun follow(line: Any, cursorLeft: Int, cursorRight: Int, width: Int, room: Int): Int {
        if (line != this.line) offset = 0
        this.line = line
        val farthest = (width - room).coerceAtLeast(0)
        val end = if (cursorRight < width) room - mark else room
        if (cursorRight - offset > end) offset = cursorRight - end
        val start = if (offset > 0) mark else 0
        if (cursorLeft - offset < start) offset = cursorLeft - mark
        offset = offset.coerceIn(0, farthest)
        return offset
    }
}
