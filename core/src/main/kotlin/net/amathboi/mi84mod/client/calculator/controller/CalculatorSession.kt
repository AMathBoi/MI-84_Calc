package net.amathboi.mi84mod.client.calculator.controller

/** What an inventory H/badge activation should do. */
enum class InventoryToggleResult { SIDECAR_SHOWN, SIDECAR_HIDDEN, OPEN_DEDICATED }

/**
 * The single live calculator session for this client. Both presentations (dedicated screen and
 * inventory sidecar) drive the same [controller], so the editor, Mode, Ans, history, pending
 * modifiers and current view survive close/reopen and presentation changes. Domain data keeps
 * its own stores; this class owns only transient presentation intent.
 */
class CalculatorSession(val controller: CalculatorController = CalculatorController()) {
    /** Whether the user wants the sidecar shown when an inventory screen has room for it. */
    var sidecarOpen: Boolean = false
        private set

    /**
     * Tracks whether the first-open help prompt has already been shown during this launch when the
     * user closed it without permanently dismissing it. Session-only; permanent dismissal lives in
     * `CalculatorUiPreferences.helpDismissed`.
     */
    var helpPromptedThisSession: Boolean = false
        private set

    fun markHelpPrompted() {
        helpPromptedThisSession = true
    }

    fun resetHelpPromptForSession() {
        helpPromptedThisSession = false
    }

    fun inventoryToggle(sidecarFits: Boolean): InventoryToggleResult = when {
        sidecarFits && sidecarOpen -> {
            sidecarOpen = false
            InventoryToggleResult.SIDECAR_HIDDEN
        }
        sidecarFits -> {
            sidecarOpen = true
            InventoryToggleResult.SIDECAR_SHOWN
        }
        else -> {
            sidecarOpen = false
            InventoryToggleResult.OPEN_DEDICATED
        }
    }

    fun closeSidecar() {
        sidecarOpen = false
    }

    companion object {
        /** Created on first use, after Fabric has configured the persistent stores' paths. */
        val shared: CalculatorSession get() = lazyShared.value

        /** The session if the calculator was used already; asking does not load the stores. */
        val existing: CalculatorSession? get() = if (lazyShared.isInitialized()) shared else null

        private val lazyShared = lazy { CalculatorSession() }
    }
}
