package net.amathboi.mi84mod.client.compat

import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy

/**
 * An implementation of InvMove's [module] interface. Every member it needs is looked up here, so that a version
 * without one fails when this is made and not while the player moves.
 */
class InvMoveModule<S : Any>(
    private val module: Class<*>,
    config: Class<*>,
    private val screenType: Class<S>,
    private val takesKeys: (S?) -> Boolean
) : InvocationHandler {
    private val forbidden = constant("Movement", "FORCE_DISABLE")
    private val noOpinion = constant("Movement", "PASS")
    private val anyBackground = constant("Background", "PASS")
    private val movementConfig = config.getConstructor(String::class.java).newInstance("movement")
    private val backgroundConfig = config.getConstructor(String::class.java).newInstance("background")

    init {
        listOf("getId", "getMovementConfig", "getBackgroundConfig").forEach { module.getMethod(it) }
        listOf("shouldAllowMovement", "shouldHideBackground").forEach { module.getMethod(it, screenType) }
    }

    fun register(registry: Class<*>) {
        val proxy = Proxy.newProxyInstance(module.classLoader, arrayOf(module), this)
        registry.getMethod("registerModule", module).invoke(null, proxy)
    }

    override fun invoke(proxy: Any, method: Method, arguments: Array<out Any?>?): Any? = when (method.name) {
        "getId" -> "mi84_calc"
        "shouldAllowMovement" -> if (takesKeys(arguments?.first()?.let(screenType::cast))) forbidden else noOpinion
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
