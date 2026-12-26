import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    id("net.fabricmc.fabric-loom-remap")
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
    exclusiveContent {
        forRepository { maven("https://repo.sleeping.town/") { name = "Sleeping Town" } }
        filter { includeGroup("dev.emi") }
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
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")

    // Recipe viewers are optional: compiled against only, never bundled, required or loaded without them.
    listOfNotNull(
        "mezz.jei:jei-${property("minecraft_version")}-common-api-intermediary:${property("jei_api_version")}",
        "me.shedaniel:RoughlyEnoughItems-api-fabric:${property("rei_api_version")}",
        findProperty("emi_api_version")?.let { "dev.emi:emi-fabric:$it:api" }
    ).forEach { api -> modCompileOnly(api) { isTransitive = false } }
    // The rectangles in REI's API.
    compileOnly("me.shedaniel.cloth:basic-math:${property("rei_math_version")}") { isTransitive = false }
}

// The resources are those of 1.21.1. Where another target differs, its own copies are adjusted here.
val hasEmi = project.hasProperty("emi_api_version")
val extraMixins = project.findProperty("extra_mixins")?.toString()?.split(',').orEmpty()
val renamedKeyCategory = stonecutter.eval(stonecutter.current.version, ">=1.21.11")
tasks.named<ProcessResources>("processResources") {
    exclude("META-INF/mods.toml", "META-INF/neoforge.mods.toml", "pack.mcmeta")
    inputs.property("hasEmi", hasEmi)
    inputs.property("extraMixins", extraMixins)
    inputs.property("renamedKeyCategory", renamedKeyCategory)

    doLast {
        fun edit(file: String, change: (MutableMap<String, Any>) -> Unit) {
            val target = destinationDir.resolve(file)
            @Suppress("UNCHECKED_CAST")
            val content = JsonSlurper().parse(target, "UTF-8") as MutableMap<String, Any>
            change(content)
            target.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(content)) + "\n")
        }
        if (!hasEmi) edit("fabric.mod.json") { (it["entrypoints"] as MutableMap<*, *>).remove("emi") }
        if (extraMixins.isNotEmpty()) {
            edit("mi84_calc.client.mixins.json") { it["client"] = (it["client"] as List<*>) + extraMixins }
        }
        if (renamedKeyCategory) {
            // The game now builds this key from the category's identifier, mi84_calc:main.
            edit("assets/mi84_calc/lang/en_us.json") { it["key.category.mi84_calc.main"] = it.remove("key.categories.mi84_calc")!! }
        }
    }
}

// Optional third-party mods for a compatibility test client; see compat-mods.json of the target. Only for the target
// whose task was asked for: the others have other profiles, or none.
if (providers.gradleProperty("mi84.compatProfile").isPresent && gradle.startParameter.taskNames.any { "$path:" in it }) {
    apply(from = rootProject.file("gradle/compat-profiles.gradle.kts"))
}
