pluginManagement {
	repositories {
		maven("https://maven.fabricmc.net/") { name = "Fabric" }
		maven("https://maven.neoforged.net/releases") { name = "NeoForged" }
		maven("https://maven.kikugie.dev/releases") { name = "KikuGie" }
		mavenCentral()
		gradlePluginPortal()
	}

	plugins {
		id("org.jetbrains.kotlin.jvm") version providers.gradleProperty("kotlin_version")
		// Minecraft up to 1.21.11; newer versions are not obfuscated and use net.fabricmc.fabric-loom.
		id("net.fabricmc.fabric-loom-remap") version providers.gradleProperty("loom_version")
		id("net.fabricmc.fabric-loom") version providers.gradleProperty("loom_version")
		id("net.neoforged.moddev") version providers.gradleProperty("moddev_version")
		// Minecraft Forge 1.20.1, where mods are published with Forge's own names.
		id("net.neoforged.moddev.legacyforge") version providers.gradleProperty("moddev_version")
	}
}

plugins {
	id("dev.kikugie.stonecutter") version "0.10.1"
}

// Should match your modid
rootProject.name = "mi84_calc"

include(":core")

// One line per target: "<Minecraft version>-<loader>". Its versions are in mod/versions/<target>/gradle.properties
// and it is built by mod/build.<loader>.gradle.kts.
stonecutter {
	create("mod") {
		fun target(minecraft: String, loader: String, script: String = loader) =
			version("$minecraft-$loader", minecraft).buildscript("build.$script.gradle.kts")

		target("1.21.1", "fabric")
		target("1.21.1", "neoforge")
		target("1.21.11", "fabric")
		target("26.4.1", "fabric", "fabric-unobf")
		target("1.20.1", "forge")
		target("1.20.1", "fabric")
		vcsVersion = "1.21.1-fabric"
	}
}
