package net.amathboi.mi84mod.client.compat

import net.amathboi.mi84mod.client.calculator.CalculatorHelpScreen
import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar
import net.amathboi.mi84mod.client.calculator.CalculatorScreen
import net.amathboi.mi84mod.client.calculator.CalculatorSettingsScreen
import net.amathboi.mi84mod.client.platform.Platform
import net.minecraft.client.gui.screens.Screen
import org.slf4j.LoggerFactory

/**
 * InvMove lets the player walk while an inventory is open. It reads the movement keys itself and knows only the
 * game's own text fields, so typing in the calculator would walk, jump and sneak. This registers a module of its
 * public API that forbids movement while keys go to the calculator. Its classes are found by name: without InvMove
 * nothing is loaded, and with a version that has a different API it is reported once and left alone.
 */
internal object InvMoveSupport {
    private const val MOD_ID = "invmove"
    private const val PACKAGE = "me.pieking1215.invmove"
    private val logger = LoggerFactory.getLogger("mi84_calc/compat")

    fun connect() {
        if (!Platform.current.isModLoaded(MOD_ID)) return
        try {
            InvMoveModule(
                Class.forName("$PACKAGE.module.Module"),
                Class.forName("$PACKAGE.module.config.ModuleConfig"),
                Screen::class.java,
                ::takesKeys
            ).register(Class.forName("$PACKAGE.InvMove"))
        } catch (exception: ReflectiveOperationException) {
            report(exception)
        } catch (error: LinkageError) {
            report(error)
        }
    }

    private fun takesKeys(screen: Screen?): Boolean = when (screen) {
        null -> false
        is CalculatorScreen, is CalculatorHelpScreen, is CalculatorSettingsScreen -> true
        else -> CalculatorInventorySidecar.isTyping(screen)
    }

    private fun report(cause: Throwable) =
        logger.warn("Typing in the calculator may move the player: the installed version of {} has a different API", MOD_ID, cause)
}
