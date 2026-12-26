import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The calculator without Minecraft. Every target bundles these same classes, so they are Java 17 bytecode
// for Minecraft 1.20.1 and call nothing newer than Java 17.
plugins { id("org.jetbrains.kotlin.jvm") }

group = property("maven_group").toString()
version = property("mod_version").toString()

repositories { mavenCentral() }

dependencies {
    // Both come with the game.
    compileOnly("org.slf4j:slf4j-api:2.0.9")

    testImplementation(kotlin("test-junit5"))
    testImplementation("com.google.code.gson:gson:2.10.1")
    testRuntimeOnly("org.slf4j:slf4j-simple:2.0.9")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        // Also hides newer library functions, such as List.removeLast, which would fail on Java 17.
        freeCompilerArgs.add("-Xjdk-release=17")
        moduleName = "mi84_calc_core"
    }
}

tasks.withType<JavaCompile>().configureEach { options.release = 17 }

// The tests read the fonts and shells the game gets.
sourceSets.test { runtimeClasspath += files(rootProject.file("mod/src/main/resources")) }

val testWorkingDirectory = layout.buildDirectory.dir("test-run")
tasks.test {
    useJUnitPlatform()
    maxParallelForks = 3
    // -Pmi84.testJava=17 runs the tests on the oldest Java a target uses.
    javaLauncher = javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(providers.gradleProperty("mi84.testJava").getOrElse("21"))
    }
    inputs.dir(rootProject.file("mod/src/main/resources"))
    val workingDirectory = testWorkingDirectory.get().asFile
    doFirst { workingDirectory.mkdirs() }
    workingDir(workingDirectory)
}

tasks.check { dependsOn(":verifyCalculatorArchitecture") }
