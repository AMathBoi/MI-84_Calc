# Modules and targets

[Architecture](../ARCHITECTURE.md) · [Source map](source-map.md)

## Modules

- `core/` is the calculator without Minecraft. It is compiled once, as Java 17 bytecode for Minecraft 1.20.1, and holds
  all unit tests: `./gradlew :core:test` needs no game. `-Pmi84.testJava=17` runs them on Java 17 instead of 21.
- `mod/` is the thin adapter: loader entrypoint, widget, screens, sidecar, mixins and item viewer plugins. Every target's
  JAR contains the core classes.

The core reaches the game only through these interfaces:

| Interface in core | Gives | Implemented in mod by |
|---|---|---|
| `platform/Platform` | Config directory, mod version, loaded mods | `platform/<loader>/`, as `ClientHooks` |
| `LcdCanvas`, `GuiCanvas` | Drawing | `MinecraftCanvas`, `CalculatorClip` |
| `LcdFontMetrics` | Text widths in the calculator's fonts | `MinecraftFonts` |

`ClientHooks` also covers key registration, client start and tick, and screen events. A loader's API appears only in its own
`client/platform/<loader>/` package, which [Stonecutter](https://stonecutter.kikugie.dev/) leaves out of the other
loaders' targets. The loader's entrypoint calls `Mi84Client.start(hooks)` once.

## Targets

A target is `<Minecraft version>-<loader>`. Stonecutter compiles `mod/src` once for each of them:

| Target | Minecraft range | Java | Build script | Runtime dependencies |
|---|---|---|---|---|
| `1.21.1-fabric` | `1.21.1` | 21 | `build.fabric.gradle.kts` | Fabric Loader 0.19.2+, Fabric API, Fabric Language Kotlin |
| `1.21.1-neoforge` | `[1.21.1]` | 21 | `build.neoforge.gradle.kts` | NeoForge 21.1.200+, Kotlin for Forge 5.11+ |
| `1.21.11-fabric` | `1.21.11` | 21 | `build.fabric.gradle.kts` | Fabric Loader 0.19.2+, Fabric API, Fabric Language Kotlin (no EMI) |
| `26.4.1-fabric` | `~26.4` | 25 | `build.fabric-unobf.gradle.kts` | Fabric Loader 0.20.1+, Fabric API, Fabric Language Kotlin (no EMI) |
| `1.20.1-forge` | `[1.20.1]` | 17 | `build.forge.gradle.kts` | Forge 47.2.0+, Kotlin for Forge 4.11+ |
| `1.20.1-fabric` | `1.20.1` | 17 | `build.fabric.gradle.kts` | Fabric Loader 0.19.2+, Fabric API, Fabric Language Kotlin |

```sh
./gradlew :mod:1.21.1-fabric:build      # one target, with core's tests
./gradlew :mod:buildAll                 # all six targets
./gradlew :mod:1.21.1-fabric:runClient
```

JARs are collected in `build/libs/` as `mi84_calc-<mod version>+<target>.jar`. The mod's own version stays `mod_version`,
which the calculator shows, and saved files are the same on every target. The 1.21.1-fabric client uses `run/`; the others
use `mod/versions/<target>/run/`, because a world cannot be opened again by an older game.

### Adding one

1. Add its `target(...)` line to `settings.gradle.kts`.
2. Create `mod/versions/<target>/gradle.properties` with at least `minecraft_version`, `java_version`, `loader_version` and
   the dependency versions its build script reads. A JAR that also runs on neighboring versions names them in
   `minecraft_range`. Add `compat-mods.json` only for optional test mods.
3. Fabric up to 1.21.11 uses `mod/build.fabric.gradle.kts`, unobfuscated Fabric (26.1+) `mod/build.fabric-unobf.gradle.kts`,
   NeoForge `mod/build.neoforge.gradle.kts` and Forge 1.20.1 `mod/build.forge.gradle.kts` (reobfuscated for Forge).
   Another plugin needs its own `mod/build.<script>.gradle.kts` that applies `gradle/mod-common.gradle.kts` after its
   plugins and gives the client run `extra["gameDirectory"]`. Core classes must belong to the mod in the dev client.
4. For a new loader, implement `ClientHooks` in `platform/<loader>/` and add its metadata file to `mod/src/main/resources`;
   exclude all other loaders' metadata in each loader's build script.
5. Resolve API differences in `mod/src` with version comments, keeping `1.21.1-fabric` active:

   ```kotlin
   //? if >=1.21.11 {
   /*graphics.pose().pushMatrix()
   *///?} else {
   graphics.pose().pushPose()
   //?}
   ```

   `//? if fabric` works the same way. `GameKeys`, `GameTypes` and, from 26.4 on, `Minecraft26` give keys, input events
   and base classes the same shape on every version. Prefer changing one adapter over spreading conditions, and never add
   a condition to `core`. Exclude a package a target cannot compile (such as `compat/emi/` on `>=1.21.11`) with
   `files.disable` in `mod/stonecutter.gradle.kts`, together with its entrypoint. On Fabric, omitting `emi_api_version`
   drops EMI's entrypoint, and `extra_mixins` names target-only mixins. Item viewers find their plugin by entrypoint on
   Fabric and by annotation on Forge and NeoForge.
6. Commit `mod/src` with `1.21.1-fabric` active: `./gradlew "Reset active project"` after switching.

### Version-specific notes

- **Minecraft 1.20.1**: TrueType fonts follow different sizing/offset rules; `gradle/ttf-1.20.1.gradle.kts` rewrites the
  built clean fonts while `mod/src` keeps 1.21 values. Forge brings no MixinExtras (`AbstractContainerScreenMixin` uses
  standard Mixin injectors) and requires `pack.mcmeta`. `InventoryModAdapters` supports both 1.20.1 and 1.21 IPN/Polymorph
  members; `ReplacementInventories` handles Accessories 1.0. On 1.20.1 Fabric with IPN, use FLK 1.14.4 + Loader 0.19.5+.
- **Minecraft 1.21.11**: Deferred GUI rendering clips to whole GUI units; `GuiRendererMixin`, `ScreenRectangleMixin` and
  `PixelClip.kt` restore physical-pixel clipping. `ResourceLocation` is rewritten to `Identifier`.
- **Minecraft 26.4.x**: Unobfuscated client on Java 25 with SDL key codes (`GameKeys`) and `GuiGraphicsExtractor`
  (`Minecraft26.kt`); `Clipped26.kt` clips geometry directly to physical pixels.
