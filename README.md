The Minecraft Instruments 84: an all-in-one calculator for blocky calculations!

**Version 1.0** targets **Minecraft 1.21.1 Fabric** (Java 21) and is client-side only. It delivers
the Block Classic GUI and a much larger calculator: matrices, statistics, distributions, parametric and
polar graphs, CALC and a Numeric Solver. It is not a complete TI-84. This is a local review
candidate; it has not been published.

## Dependencies

- Minecraft `1.21.1` with Fabric Loader `>=0.19.2` and Java `>=21`
- Fabric API (`fabric-api`)
- Fabric Language Kotlin (`fabric-language-kotlin`)

## Use

- **Open & close**: Press `H` during gameplay for a dedicated focused calculator screen (`H`,
  `Escape`, or `E` closes it). In your Survival or Creative inventory, press `H` or click the bottom-left pixel
  calculator badge to dock the sidecar beside the inventory; when space is tight (or Full Screen
  is preferred), it opens the dedicated view instead and `H` returns to the inventory.
- **Mouse & keyboard input**: Click any of the 50 physical keys anytime, or type directly when
  focused (`0`–`9`, numpad, `.`, `,`, `+ - * / ^ ( )`, `_` for `(−)`, `{`/`}`, `X`, `Enter`,
  arrows, `Delete` forward, token-aware `Backspace`). In the inventory sidecar, the calculator
  starts unfocused so vanilla container shortcuts, recipe search and Creative search stay untouched (on the
  Creative Search tab `H` types, so open it with the badge); click the
  calculator or press `Tab` to focus, and click outside or press `Escape` to blur. A small `Focused`
  tag beside `MI-84` shows when the calculator has your typing.
- **Keyboard navigation & modifiers**: `Tab` / `Shift+Tab` cycle between typing (`Entry`), the
  50-key `Keypad` (arrows + `Enter`/`Space`), and the side toolbar; `Escape` returns to typing.
  Defaults `F6` (`2nd`), `F7` (`Alpha`), `2nd` then `Alpha` (`A-LOCK`), and `Home` (`Quit`) are
  rebindable under Controls along with `H`, `N` (Reset Layout), `K` (Toggle Badge), and optional
  view/clear shortcuts. While Alpha/A-LOCK is active and focused, `A`–`Z` type calculator letters.
- **Toolbar, Help & Settings**: Drag by the header; the toast-safe side toolbar offers Close, Help,
  Settings, Swap Side (sidecar), Smaller, Larger, and Reset Layout. Its top arrow collapses the
  toolbar to one button and brings it back. Settings (`Theme` / `Layout` /
  `Input`) configure the 3 Block Classic colorways (White default, Black, Graphite),
  independent Pixel (default) or Clean typography, inventory presentation, dock side, whole-pixel
  size, badge and toolbar visibility, keyboard input, hints
  for keyboard-selected keys, optional quiet click sound (off by default), reduce motion, and first-open Help.

## Version 1.0 highlights

- **Block Classic GUI redesign**: Crisp pixel-art shell in 3 colorways, 142×84 LCD with custom
  pixel bitmap fonts or optional bundled Clean Mono text, static modifier legends, dedicated and inventory sidecar views with clamped
  whole-pixel scaling, live Help/Settings screens, and deterministic narration.
- **Focused keyboard & accessibility**: Typed computer-keyboard entry, token-aware `Backspace`,
  keyboard-reachable 50-key keypad and toolbar, live key-binding hints, and carried-stack safety.
- **Scientific, list & graph engine**: Real and complex math, raised exponents, persistent history and
  scalar variables, structured fractions/roots/combinatorics, TEST/LOGIC and partial ANGLE/MATH/
  VARS/F1/F2/F4 menus, persistent L1–L6 and named lists (`STAT→Edit`, `LIST`), matrices, regressions,
  distributions, `Y1`–`Y0`, parametric and polar graphs with Window/Trace/Zoom/CALC/TABLE/FORMAT, split
  screens, and Scatter/Line STAT PLOT rendering.

## Screenshots (v1.0)

![MI-84 v1.0 Home view with structured fraction and radical math](docs/images/home-v1.0.png)

![MI-84 v1.0 Graph view with dual-curve plot and Trace readout](docs/images/graph-v1.0.png)

![MI-84 v1.0 Settings screen with live colorway preview](docs/images/settings-v1.0.png)

## Current limitations

- **Changed since older versions**: `(−)` types a sign, drawn shorter and higher than a subtraction, at the cursor, so `5(−)2` is −10 and no longer −52. `^` opens a raised
  exponent, left with the right arrow. Saved text keeps its value, but `Y₁(3)` is now the value at 3 and no longer `Y₁` times 3.
- **Entry length**: Home, Y= and boxes hold 200 characters, a cell or solver side 31, a WINDOW value 16. A key that
  does not fit changes nothing, and the status strip says so. Older versions cut longer Y= equations at 31.
- **Not full TI-84 parity**: Sequence graphs, matrix templates (`F3`), programming, apps and statistics
  tests are not included; their rows are marked as unavailable.
- **STAT PLOT types**: Histogram, box-plot, and relative-frequency entries are marked `[deferred]`;
  only Scatter and Line render.
- **Display sizes**: Verified across the normal-size QA matrix (1280×720, 1920×1080, 2560×1440 at
  GUI scales 2–4). Sub-720p windows and GUI scale 1 are not verified targets. Active tutorial toasts
  can temporarily cover a right-docked calculator header/status strip; controls remain accessible.
- **Platform & audio**: Client-side only for Minecraft 1.21.1 Fabric; automated headless QA verifies
  UI/sound dispatch and narration text, not acoustic playback or desktop GPU performance.

See [Feature Status](FEATURE_STATUS.md) for the complete public implementation table and
[Changelog](CHANGELOG.md) for release details.

## Building and documentation

Run `./gradlew build` with Java 21; the JAR is written to `build/libs/`. `./gradlew runClient` starts a development client.

The [documentation index](docs/README.md) links the behavior references. [Architecture](ARCHITECTURE.md) and the
[source map](docs/source-map.md) describe the code.
