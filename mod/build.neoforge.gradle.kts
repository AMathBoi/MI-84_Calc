plugins {
    id("net.neoforged.moddev")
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
            includeModule("me.shedaniel", "RoughlyEnoughItems-api-neoforge")
            includeModule("me.shedaniel.cloth", "basic-math")
        }
    }
    exclusiveContent {
        forRepository { maven("https://repo.sleeping.town/") { name = "Sleeping Town" } }
        filter { includeGroup("dev.emi") }
    }
}

neoForge {
    version = property("neoforge_version").toString()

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

dependencies {
    implementation("thedarkcolour:kotlinforforge-neoforge:${property("kotlin_for_forge_version")}")

    // Recipe viewers are optional: compiled against only, never bundled, required or loaded without them.
    listOf(
        "mezz.jei:jei-${property("minecraft_version")}-common-api:${property("jei_api_version")}",
        "me.shedaniel:RoughlyEnoughItems-api-neoforge:${property("rei_api_version")}",
        "dev.emi:emi-neoforge:${property("emi_api_version")}:api",
        // The rectangles in REI's API.
        "me.shedaniel.cloth:basic-math:${property("rei_math_version")}"
    ).forEach { api -> compileOnly(api) { isTransitive = false } }
}

tasks.named("createMinecraftArtifacts") { dependsOn("stonecutterGenerate") }

tasks.named<ProcessResources>("processResources") { exclude("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta") }

// Optional third-party mods for a compatibility test client; see compat-mods.json of the target.
if (providers.gradleProperty("mi84.compatProfile").isPresent && gradle.startParameter.taskNames.any { "$path:" in it }) {
    apply(from = rootProject.file("gradle/compat-profiles-neoforge.gradle.kts"))
}
