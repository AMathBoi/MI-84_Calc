package net.amathboi.mi84mod.client.compat

/**
 * The connected adapters of optional mods. An adapter that fails, for example because the installed version
 * does not match, is reported to [onFailure] once and left alone from then on; everything else keeps working.
 */
open class OptionalModBridge<M : Any, A : Any>(private val onFailure: (M, Throwable) -> Unit) {
    @Volatile
    private var adapters: Map<M, A> = emptyMap()
    private var failed: Set<M> = emptySet()

    /** Connects [adapter], replacing an earlier one of the same mod: mods reload their plugins. */
    @Synchronized
    fun connect(mod: M, adapter: A) {
        if (mod !in failed) adapters = adapters + (mod to adapter)
    }

    @Synchronized
    fun disconnect(mod: M) {
        adapters = adapters - mod
    }

    protected fun adapter(mod: M): A? = adapters[mod]

    open fun isActive(mod: M): Boolean = mod in adapters

    /** Runs a call into or for [mod]; if it fails, that mod is disconnected for good and the result is null. */
    fun <T> guarded(mod: M, call: () -> T): T? = try {
        call()
    } catch (exception: Exception) {
        turnOff(mod, exception)
    } catch (error: LinkageError) {
        // The installed version does not match the one this was written for.
        turnOff(mod, error)
    }

    /** Asks every active adapter; one that fails gives no answer. */
    protected fun <T> active(call: (A) -> T): List<T> = activeByMod(call).values.toList()

    protected fun <T> activeByMod(call: (A) -> T): Map<Any, T> {
        if (adapters.isEmpty()) return emptyMap()
        val answers = LinkedHashMap<Any, T>()
        adapters.entries.filter { isActive(it.key) }.forEach { (mod, adapter) ->
            guarded(mod) { call(adapter) }?.let { answers[mod] = it }
        }
        return answers
    }

    @Synchronized
    private fun turnOff(mod: M, cause: Throwable): Nothing? {
        adapters = adapters - mod
        if (mod !in failed) {
            failed = failed + mod
            onFailure(mod, cause)
        }
        return null
    }
}
