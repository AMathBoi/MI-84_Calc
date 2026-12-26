plugins {
    id("net.neoforged.moddev.legacyforge")
    id("org.jetbrains.kotlin.jvm")
    `maven-publish`
}

evaluationDependsOn(":core")
apply(from = rootProject.file("gradle/mod-common.gradle.kts"))

repositories {
    exclusiveContent {
        forRepository { maven("https://thedarkcolour.github.io/KotlinForForge/") { name = "Kotlin for Forge" } }
        filter { includeGroup("thedarkcolour") }
    }
    // APIs of the optional recipe viewers, each repository limited to its own artifact.
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com/") { name = "BlameJared" } }
        filter { includeGroup("mezz.jei") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.shedaniel.me/") { name = "shedaniel" } }
        filter {
            includeModule("me.shedaniel", "RoughlyEnoughItems-api-forge")
            includeModule("me.shedaniel.cloth", "basic-math")
        }
    }
    exclusiveContent {
        forRepository { maven("https://repo.sleeping.town/") { name = "Sleeping Town" } }
        filter { includeGroup("dev.emi") }
    }
}

legacyForge {
    version = "${property("minecraft_version")}-${property("forge_version")}"

    mods {
        register("mi84_calc") {
            sourceSet(sourceSets.main.get())
            sourceSet(project(":core").sourceSets.main.get())
        }
    }

    runs {
        register("client") {
            client()
            gameDirectory = extra["gameDirectory"] as File
        }
    }
}

mixin {
    add(sourceSets.main.get(), "mi84_calc.refmap.json")
    config("mi84_calc.client.mixins.json")
}

dependencies {
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
    implementation("thedarkcolour:kotlinforforge:${property("kotlin_for_forge_version")}")

    // Recipe viewers are optional: compiled against only, never bundled, required or loaded without them.
    listOf(
        "mezz.jei:jei-${property("minecraft_version")}-common-api:${property("jei_api_version")}",
        "me.shedaniel:RoughlyEnoughItems-api-forge:${property("rei_api_version")}",
        "dev.emi:emi-forge:${property("emi_api_version")}:api"
    ).forEach { api -> "modCompileOnly"(api) { isTransitive = false } }
    // The rectangles in REI's API.
    compileOnly("me.shedaniel.cloth:basic-math:${property("rei_math_version")}") { isTransitive = false }
}

tasks.named("createMinecraftArtifacts") { dependsOn("stonecutterGenerate") }

tasks.named<Jar>("jar") { manifest.attributes("MixinConfigs" to "mi84_calc.client.mixins.json") }
// The published JAR: Forge runs Minecraft with its own member names. The one it is made from stays in build/devlibs.
tasks.named<AbstractArchiveTask>("reobfJar") { destinationDirectory = base.libsDirectory }
tasks.named("assemble") { dependsOn("reobfJar") }

tasks.named<ProcessResources>("processResources") {
    exclude("fabric.mod.json", "META-INF/neoforge.mods.toml")
    val mixinConfigStart = "\"required\": true, \"minVersion\": \"0.8.5\", \"refmap\": \"mi84_calc.refmap.json\","
    inputs.property("mixinConfigStart", mixinConfigStart)
    filesMatching("mi84_calc.client.mixins.json") {
        filter { line -> line.replace("\"required\": true,", mixinConfigStart) }
    }
}
