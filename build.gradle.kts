plugins {
    base
    id("org.jetbrains.kotlin.jvm") apply false
    id("net.fabricmc.fabric-loom-remap") apply false
    id("net.fabricmc.fabric-loom") apply false
}

val verifyCalculatorArchitecture = tasks.register("verifyCalculatorArchitecture") {
    group = "verification"
    description = "Checks the calculator's Minecraft boundary and required maintenance documents."
    val coreSource = file("core/src/main")
    val modSource = file("mod/src/main")
    // The core knows neither the game nor a mod loader.
    val gameTypes = listOf("net.minecraft", "com.mojang", "net.fabricmc", "net.neoforged", "net.minecraftforge", "org.lwjgl")
    // Each optional viewer's types stay in the one package that only that viewer loads, and each loader's in its own.
    val optionalPackages = mapOf(
        "mezz.jei" to "compat/jei",
        "me.shedaniel" to "compat/rei",
        "dev.emi.emi" to "compat/emi",
        "net.fabricmc" to "platform/fabric",
        "net.neoforged" to "platform/neoforge",
        "net.minecraftforge" to "platform/forge"
    )
    val widgetSource = modSource.resolve("kotlin/net/amathboi/mi84mod/client/calculator/CalculatorWidget.kt")
    val architectureDocument = file("ARCHITECTURE.md")
    val buttonMatrix = file("BUTTON_MATRIX.md")
    val readme = file("README.md")
    val changelog = file("CHANGELOG.md")
    val featureStatus = file("FEATURE_STATUS.md")
    val releaseVersion = providers.gradleProperty("mod_version").get()
    inputs.property("releaseVersion", releaseVersion)
    inputs.files(
        fileTree(coreSource),
        fileTree(modSource),
        architectureDocument,
        buttonMatrix,
        readme,
        changelog,
        featureStatus
    )

    doLast {
        fun sources(directory: File) = directory.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java") }.toList()
        val coreFiles = sources(coreSource)
        val modFiles = sources(modSource)
        check(coreFiles.isNotEmpty() && modFiles.isNotEmpty()) { "The calculator's sources are not where this check looks" }
        coreFiles.forEach { sourceFile ->
            gameTypes.forEach { types ->
                check(types !in sourceFile.readText()) {
                    "${sourceFile.relativeTo(projectDir)} crosses the documented Minecraft boundary with $types"
                }
            }
        }
        modFiles.forEach { sourceFile ->
            optionalPackages.forEach { (types, home) ->
                check(types !in sourceFile.readText() || home in sourceFile.invariantSeparatorsPath) {
                    "${sourceFile.relativeTo(projectDir)} uses the optional $types outside $home"
                }
            }
        }
        check(widgetSource.readLines().size <= 300) {
            "CalculatorWidget.kt must remain a thin adapter; extract behavior before it exceeds 300 lines"
        }
        check(architectureDocument.isFile && buttonMatrix.isFile) {
            "ARCHITECTURE.md and BUTTON_MATRIX.md are required maintenance contracts"
        }
        check("Version $releaseVersion" in readme.readText()) {
            "README.md must identify release version $releaseVersion"
        }
        check("version $releaseVersion" in featureStatus.readText()) {
            "FEATURE_STATUS.md must identify release version $releaseVersion"
        }
        check("## $releaseVersion -" in changelog.readText()) {
            "CHANGELOG.md must contain a release section for $releaseVersion"
        }
    }
}

tasks.check { dependsOn(verifyCalculatorArchitecture) }
