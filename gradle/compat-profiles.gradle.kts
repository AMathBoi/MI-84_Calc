// Applied only when -Pmi84.compatProfile=<name> is given: adds the pinned third-party mods of one
// profile from mod/versions/<target>/compat-mods.json to the development client. They are never compiled against, bundled
// or published, and a build without the property neither sees this file nor its repository.
import groovy.json.JsonSlurper
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.jar.JarFile
import java.util.zip.ZipInputStream

val profileName = providers.gradleProperty("mi84.compatProfile").get()

@Suppress("UNCHECKED_CAST")
val pins = JsonSlurper().parse(file("compat-mods.json"), "UTF-8") as Map<String, Any>

@Suppress("UNCHECKED_CAST")
val profiles = pins["profiles"] as Map<String, List<String>>

@Suppress("UNCHECKED_CAST")
val mods = pins["mods"] as Map<String, Map<String, String>>
val selected = requireNotNull(profiles[profileName]) {
    "Unknown mi84.compatProfile '$profileName'; known: ${profiles.keys.sorted().joinToString()}"
}.map { name -> requireNotNull(mods[name]) { "Profile $profileName names an unpinned mod: $name" } }

repositories {
    exclusiveContent {
        forRepository {
            maven {
                name = "Modrinth"
                url = uri("https://api.modrinth.com/maven")
            }
        }
        filter { includeGroup("maven.modrinth") }
    }
}

fun hash(content: ByteArray): String =
    MessageDigest.getInstance("SHA-512").digest(content).joinToString("") { "%02x".format(it) }

/** One JAR shipped inside a mod. Loom drops nested JARs from development mods, so they are added separately. */
class NestedMod(val id: String, val version: String, val provides: List<String>, val content: ByteArray)

fun entries(jar: ByteArray): Map<String, ByteArray> = buildMap {
    ZipInputStream(jar.inputStream()).use { zip ->
        generateSequence { zip.nextEntry }.filter { it.name == "fabric.mod.json" || it.name.endsWith(".jar") }.forEach { entry ->
            put(entry.name, ByteArrayOutputStream().also { zip.copyTo(it) }.toByteArray())
        }
    }
}

@Suppress("UNCHECKED_CAST")
fun metadata(files: Map<String, ByteArray>): Map<String, Any> =
    // Some mods keep raw line breaks inside JSON strings, which a strict parser refuses.
    JsonSlurper().parseText(files.getValue("fabric.mod.json").toString(Charsets.UTF_8).replace(Regex("[\\r\\n\\t]"), " "))
        as Map<String, Any>

fun nestedMods(jar: ByteArray): List<NestedMod> {
    val files = entries(jar)
    @Suppress("UNCHECKED_CAST")
    val declared = metadata(files)["jars"] as? List<Map<String, String>> ?: return emptyList()
    return declared.flatMap { reference ->
        val content = files.getValue(reference.getValue("file"))
        val description = metadata(entries(content))
        @Suppress("UNCHECKED_CAST")
        val provides = description["provides"] as? List<String> ?: emptyList()
        listOf(NestedMod(description["id"] as String, description["version"] as String, provides, content)) + nestedMods(content)
    }
}

fun versionKey(version: String): String =
    Regex("\\d+").findAll(version.substringBefore('+')).joinToString(".") { it.value.padStart(8, '0') }

/**
 * Loom refuses a mod whose mixins were remapped by a newer Loom than this project's. Fabric Loader can
 * remap such a JAR itself when the development client starts, including the JARs nested in it.
 */
fun needsLoaderRemapping(jar: File): Boolean = JarFile(jar).use { file ->
    val attributes = file.manifest?.mainAttributes ?: return false
    val builtWith = attributes.getValue("Fabric-Loom-Version") ?: return false
    val current = providers.gradleProperty("loom_version").get().substringBefore('-')
    val minor = Regex("^\\d+\\.\\d+").find(builtWith)?.value ?: return false
    attributes.getValue("Fabric-Loom-Mixin-Remap-Type").equals("static", ignoreCase = true) &&
        versionKey(minor) > versionKey(current)
}

val artifacts = selected.map { mod ->
    val file = configurations.detachedConfiguration(dependencies.create(mod.getValue("module")))
        .apply { isTransitive = false }.singleFile
    check(hash(file.readBytes()) == mod.getValue("sha512")) { "${mod.getValue("file")} does not match its pinned SHA-512" }
    mod.getValue("module") to file
}
val (loaderRemapped, loomRemapped) = artifacts.partition { (_, file) -> needsLoaderRemapping(file) }

loomRemapped.forEach { (module, _) ->
    dependencies.add("modLocalRuntime", dependencies.create(module).also {
        (it as ModuleDependency).isTransitive = false
    })
}
if (loaderRemapped.isNotEmpty()) {
    val paths = loaderRemapped.joinToString(File.pathSeparator) { (_, file) -> file.path }
    tasks.withType<JavaExec>().matching { it.name == "runClient" }.configureEach {
        systemProperty("fabric.addMods", paths)
    }
}

val resolved = loomRemapped.map { (_, file) -> file.readBytes() }
val topLevelIds = resolved.map { metadata(entries(it))["id"] as String }.toSet()

// Fabric API, its Kotlin adapter and Mixin Extras already belong to the normal development client.
fun isPlatform(id: String) = id.startsWith("fabric-") || id == "mixinextras"

val nestedDirectory = layout.buildDirectory.dir("compat-mods").get().asFile
resolved.flatMap(::nestedMods)
    .filterNot { it.id in topLevelIds || isPlatform(it.id) }
    // Loader skips a nested placeholder when the library it stands in for is installed.
    .filterNot { mod -> mod.provides.any(topLevelIds::contains) }
    .groupBy { it.id }
    .values
    .map { copies -> copies.maxBy { versionKey(it.version) } }
    .forEach { mod ->
        val target = nestedDirectory.resolve("${mod.id}-${hash(mod.content).take(12)}.jar")
        if (!target.isFile || !target.readBytes().contentEquals(mod.content)) {
            target.parentFile.mkdirs()
            target.writeBytes(mod.content)
        }
        dependencies.add("modLocalRuntime", files(target))
    }
