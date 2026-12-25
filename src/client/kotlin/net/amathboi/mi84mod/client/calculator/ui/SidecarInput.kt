package net.amathboi.mi84mod.client.calculator.ui

/**
 * Who gets a key or a mouse press while an inventory shows the calculator. Other mods read keys and mouse buttons
 * before the inventory does, some of them to move items, so the calculator has to claim its own before them.
 */
object SidecarInput {
    enum class Press {
        /** For the calculator alone; no other mod is told about it or about its release. */
        CALCULATOR,

        /** The calculator uses it, but others see it as well. */
        SHARED,
        INVENTORY
    }

    /**
     * True when the focused calculator claims a key before every other mod. Modifier keys belong to nobody alone,
     * function keys only to the calculator when one of [calculatorKey] is bound there, and the game's own shortcuts
     * and debug combinations keep working.
     */
    fun claimsKey(modifierOnly: Boolean, functionKey: Boolean, calculatorKey: Boolean, gameShortcut: Boolean): Boolean =
        !modifierOnly && !gameShortcut && (!functionKey || calculatorKey)

    /**
     * True when the inventory still gets a key the focused calculator was offered: one that closes the inventory, or
     * one that took the focus out of the calculator, such as Tab. Everything else could throw or move the item under
     * the pointer. An active Creative search would type the key instead, so it gets none.
     */
    fun reachesInventory(closesInventory: Boolean, focusKept: Boolean, creativeSearchActive: Boolean): Boolean =
        !creativeSearchActive && (closesInventory || !focusKept)

    /**
     * A press on the calculator is shared only to let an item viewer give up its search focus, which it does when it
     * sees a left press elsewhere. With a stack on the pointer it is never shared: other mods could move or throw it.
     */
    fun press(onCalculator: Boolean, leftButton: Boolean, viewerSearchFocused: Boolean, carryingStack: Boolean): Press = when {
        !onCalculator -> Press.INVENTORY
        viewerSearchFocused && leftButton && !carryingStack -> Press.SHARED
        else -> Press.CALCULATOR
    }
}
