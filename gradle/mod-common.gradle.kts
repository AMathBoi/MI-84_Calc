// What every target of the mod shares, whichever loader plugin builds it. Applied by mod/build.<loader>.gradle.kts
// after its plugins; per-target values come from mod/versions/<target>/gradle.properties.
val releaseVersion = property("mod_version").toString()
val javaVersion = property("java_version").toString()

group = property("maven_group").toString()
version = "$releaseVersion+$name"

extensions.configure<BasePluginExtension> {
    archivesName = "mi84_calc"
    libsDirectory = rootProject.layout.buildDirectory.dir("libs")
}

extensions.configure<JavaPluginExtension> {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    withSourcesJar()
}
tasks.withType<JavaCompile>().configureEach { options.release = javaVersion.toInt() }

// The calculator itself is compiled once, in core, and becomes part of the mod's own JAR.
val core = project(":core").extensions.getByType<SourceSetContainer>()["main"]
dependencies { "implementation"(core.output) }

tasks.named<Jar>("jar") {
    from(core.output)
    from(rootProject.file("LICENSE")) { rename { "${it}_mi84_calc" } }
    from(rootProject.file("THIRD_PARTY_LICENSES.txt")) { rename { "THIRD_PARTY_LICENSES_mi84_calc.txt" } }
}
tasks.named<Jar>("sourcesJar") { from(core.allSource) }

tasks.named<ProcessResources>("processResources") {
    val values = mapOf(
        "version" to releaseVersion,
        // A target that also runs on neighboring versions names them all.
        "minecraft" to (project.findProperty("minecraft_range") ?: project.property("minecraft_version")).toString(),
        "java" to javaVersion,
        "loader" to project.property("loader_version").toString()
    )
    inputs.properties(values)
    filesMatching(listOf("fabric.mod.json", "META-INF/*.toml", "*.mixins.json")) { expand(values) }
}

if (property("minecraft_version") == "1.20.1") apply(from = rootProject.file("gradle/ttf-1.20.1.gradle.kts"))

tasks.named("check") { dependsOn(":core:check", ":verifyCalculatorArchitecture") }

// Optional separate game directory for automated client tests. Without it, runClient uses run/ in the repository for
// the version the mod was written for, and a directory of its own for every other target: worlds do not survive
// being opened by an older game.
extra["gameDirectory"] = providers.gradleProperty("mi84.agentGameDir").orNull?.let { path ->
    val directory = rootProject.file(path)
    require(Regex("outputs/agent-game/[A-Za-z0-9][A-Za-z0-9_-]{0,31}").matches(path) &&
            directory.canonicalFile == rootDir.canonicalFile.resolve(path) &&
            directory.resolve(".mi84-agent-game.json").isFile) {
        "mi84.agentGameDir must be a prepared outputs/agent-game/<part> directory"
    }
    directory
} ?: if (name == "1.21.1-fabric") rootProject.file("run") else file("run")

extensions.configure<PublishingExtension> {
    publications {
        register<MavenPublication>("mavenJava") {
            artifactId = "mi84_calc"
            from(components["java"])
        }
    }
}
