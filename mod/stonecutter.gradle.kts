plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.1-fabric"

val loaders = listOf("fabric", "neoforge", "forge")

stonecutter parameters {
    val loader = node.project.name.substringAfter('-')
    loaders.forEach { constants[it] = (loader == it) }

    // Every target gets the entrypoint and events of its own loader only.
    loaders.forEach { files.disable(it != loader, "net/amathboi/mi84mod/client/platform/$it/") }

    val modern = eval(node.metadata.version, ">=1.21.11")
    val current26 = eval(node.metadata.version, ">=26.4")

    // 1.21.11 clips in physical pixels through mixins; 26.4 clips geometry directly in Clipped26.kt.
    val usesPixelClipMixins = modern && !current26
    listOf("mixin/client/GuiRendererMixin.java", "mixin/client/ScreenRectangleMixin.java", "client/calculator/PixelClip.kt")
        .forEach { files.disable(!usesPixelClipMixins, "net/amathboi/mi84mod/$it") }

    // EMI's newest release is for 1.21.1; newer targets have no emi_api_version either.
    files.disable(modern, "net/amathboi/mi84mod/client/compat/emi/")

    // What the calculator takes from the game under names of its own, for each generation of its drawing and input.
    val calculator = "net/amathboi/mi84mod/client/calculator"
    files.disable(current26, "$calculator/GameTypes.kt")
    files.disable(!current26, "$calculator/Minecraft26.kt", "$calculator/Clipped26.kt")

    // Renamed by the game from 1.21.11 onward.
    replacements.string(modern) { replace("ResourceLocation", "Identifier") }
}

// Builds and checks every target; the JARs are collected in build/libs of the repository.
tasks.register("buildAll") { dependsOn(stonecutter.tasks.named("build")) }
tasks.register("checkAll") { dependsOn(stonecutter.tasks.named("check")) }
