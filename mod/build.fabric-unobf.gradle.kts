// Fabric from Minecraft 26.1 on. The game is no longer obfuscated, so there are no mappings, and mods are ordinary
// dependencies instead of remapped ones.
import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    id("net.fabricmc.fabric-loom")
    id("org.jetbrains.kotlin.jvm")
    `maven-publish`
}

evaluationDependsOn(":core")
apply(from = rootProject.file("gradle/mod-common.gradle.kts"))

repositories {
    // APIs of the optional recipe viewers, each repository limited to its own artifact.
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com/") { name = "BlameJared" } }
        filter { includeGroup("mezz.jei") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.shedaniel.me/") { name = "shedaniel" } }
        filter {
            includeModule("me.shedaniel", "RoughlyEnoughItems-api-fabric")
            includeModule("me.shedaniel.cloth", "basic-math")
        }
    }
}

loom {
    runs.named("client") { runDirectory = extra["gameDirectory"] as File }

    mods {
        register("mi84_calc") {
            sourceSet(sourceSets.main.get())
            modFiles.from(project(":core").sourceSets.main.get().output)
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    implementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")

    // Recipe viewers are optional: compiled against only, never bundled, required or loaded without them.
    listOf(
        "mezz.jei:jei-${property("minecraft_version")}-common-api:${property("jei_api_version")}",
        "me.shedaniel:RoughlyEnoughItems-api-fabric:${property("rei_api_version")}",
        // The rectangles in REI's API.
        "me.shedaniel.cloth:basic-math:${property("rei_math_version")}"
    ).forEach { api -> compileOnly(api) { isTransitive = false } }
}

// EMI has no release for Minecraft 26, and the key category uses the identifier key.category.mi84_calc.main.
tasks.named<ProcessResources>("processResources") {
    exclude("META-INF/mods.toml", "META-INF/neoforge.mods.toml", "pack.mcmeta")
    doLast {
        fun edit(file: String, change: (MutableMap<String, Any>) -> Unit) {
            val target = destinationDir.resolve(file)
            @Suppress("UNCHECKED_CAST")
            val content = JsonSlurper().parse(target, "UTF-8") as MutableMap<String, Any>
            change(content)
            target.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(content)) + "\n")
        }
        edit("fabric.mod.json") { (it["entrypoints"] as MutableMap<*, *>).remove("emi") }
        edit("assets/mi84_calc/lang/en_us.json") { it["key.category.mi84_calc.main"] = it.remove("key.categories.mi84_calc")!! }
    }
}
