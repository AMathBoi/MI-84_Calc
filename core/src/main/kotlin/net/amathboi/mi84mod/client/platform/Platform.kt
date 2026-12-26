package net.amathboi.mi84mod.client.platform

import java.nio.file.Path

/** What the calculator asks the running mod loader. Each loader's entrypoint installs its own at startup. */
interface Platform {
    /** The directory of the calculator's saved files. */
    val configDir: Path

    /** The mod's own version from its loaded metadata, or null when the loader does not know the mod. */
    val modVersion: String?

    fun isModLoaded(id: String): Boolean

    companion object {
        private var installed: Platform? = null

        /** The calculator's stores read their files when first used, so this must be installed before any of them. */
        val current: Platform
            get() = checkNotNull(installed) { "The calculator was used before its mod loader platform was installed" }

        fun install(platform: Platform) {
            installed = platform
        }
    }
}
