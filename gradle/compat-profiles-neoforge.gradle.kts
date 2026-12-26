// The NeoForge counterpart of compat-profiles.gradle.kts, applied only when -Pmi84.compatProfile=<name> is given: adds
// the pinned third-party mods of one profile from mod/versions/<target>/compat-mods.json to the development client.
// NeoForge loads published mods as they are, with the JARs nested in them, so they need no remapping or unpacking.
import groovy.json.JsonSlurper
import java.security.MessageDigest

val profileName = providers.gradleProperty("mi84.compatProfile").get()

@Suppress("UNCHECKED_CAST")
val pins = JsonSlurper().parse(file("compat-mods.json"), "UTF-8") as Map<String, Any>

@Suppress("UNCHECKED_CAST")
val profiles = pins["profiles"] as Map<String, List<String>>

@Suppress("UNCHECKED_CAST")
val mods = pins["mods"] as Map<String, Map<String, String>>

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

requireNotNull(profiles[profileName]) {
    "Unknown mi84.compatProfile '$profileName'; known: ${profiles.keys.sorted().joinToString()}"
}.forEach { name ->
    val mod = requireNotNull(mods[name]) { "Profile $profileName names an unpinned mod: $name" }
    val dependency = dependencies.create(mod.getValue("module")).also { (it as ModuleDependency).isTransitive = false }
    val content = configurations.detachedConfiguration(dependency).singleFile.readBytes()
    val hash = MessageDigest.getInstance("SHA-512").digest(content).joinToString("") { "%02x".format(it) }
    check(hash == mod.getValue("sha512")) { "${mod.getValue("file")} does not match its pinned SHA-512" }
    dependencies.add("runtimeOnly", dependency)
}
