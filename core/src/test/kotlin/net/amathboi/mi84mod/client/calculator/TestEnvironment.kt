package net.amathboi.mi84mod.client.calculator

import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import net.amathboi.mi84mod.client.platform.Platform

object TestEnvironment {
    val configDir: Path = Files.createTempDirectory("mi84-calculator-test")

    init {
        Platform.install(object : Platform {
            override val configDir: Path = this@TestEnvironment.configDir
            override val modVersion: String? = null
            override fun isModLoaded(id: String): Boolean = false
        })
        Runtime.getRuntime().addShutdownHook(Thread {
            if (Files.exists(configDir)) {
                Files.walk(configDir).use { paths ->
                    paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
                }
            }
        })
    }

    fun configure() = Unit
}
