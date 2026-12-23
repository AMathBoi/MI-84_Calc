package net.amathboi.mi84mod.client.calculator.ui

/** Why a key changed nothing in the entry line. The status strip shows [text] until the next key. */
enum class EntryNotice(val text: String, val spoken: String) {
    FULL("FULL: NOTHING ADDED", "The line is full, nothing was added."),
    NOT_HERE("NOT POSSIBLE HERE", "This key does nothing at the cursor."),
    EMPTY_BOX("A BOX IS EMPTY", "A box of the fraction is empty."),
    FRACTION_REMOVED("UNFINISHED n/d REMOVED", "The unfinished fraction was removed.")
}
