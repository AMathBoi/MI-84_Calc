package net.amathboi.mi84mod.client.compat

import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import net.amathboi.mi84mod.client.calculator.CalculatorHelpScreen
import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar
import net.amathboi.mi84mod.client.calculator.CalculatorScreen
import net.amathboi.mi84mod.client.calculator.CalculatorSettingsScreen
import net.fabricmc.loader.api.FabricLoader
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
        if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) return
        try {
            InvMoveModule(
                Class.forName("$PACKAGE.module.Module"),
                Class.forName("$PACKAGE.module.config.ModuleConfig"),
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

/**
 * An implementation of InvMove's [module] interface. Every member it needs is looked up here, so that a version
 * without one fails when this is made and not while the player moves.
 */
class InvMoveModule(
    private val module: Class<*>,
    config: Class<*>,
    private val takesKeys: (Screen?) -> Boolean
) : InvocationHandler {
    private val forbidden = constant("Movement", "FORCE_DISABLE")
    private val noOpinion = constant("Movement", "PASS")
    private val anyBackground = constant("Background", "PASS")
    private val movementConfig = config.getConstructor(String::class.java).newInstance("movement")
    private val backgroundConfig = config.getConstructor(String::class.java).newInstance("background")

    init {
        listOf("getId", "getMovementConfig", "getBackgroundConfig").forEach { module.getMethod(it) }
        listOf("shouldAllowMovement", "shouldHideBackground").forEach { module.getMethod(it, Screen::class.java) }
    }

    fun register(registry: Class<*>) {
        val proxy = Proxy.newProxyInstance(module.classLoader, arrayOf(module), this)
        registry.getMethod("registerModule", module).invoke(null, proxy)
    }

    override fun invoke(proxy: Any, method: Method, arguments: Array<out Any?>?): Any? = when (method.name) {
        "getId" -> "mi84_calc"
        "shouldAllowMovement" -> if (takesKeys(arguments?.first() as Screen?)) forbidden else noOpinion
        "shouldHideBackground" -> anyBackground
        "getMovementConfig" -> movementConfig
        "getBackgroundConfig" -> backgroundConfig
        "equals" -> proxy === arguments?.first()
        "hashCode" -> System.identityHashCode(proxy)
        "toString" -> "MI-84 calculator"
        else -> InvocationHandler.invokeDefault(proxy, method, *arguments.orEmpty())
    }

    private fun constant(type: String, name: String): Any =
        Class.forName("${module.name}\$$type", true, module.classLoader).enumConstants.firstOrNull { (it as Enum<*>).name == name }
            ?: throw NoSuchFieldException("$type.$name")
}
