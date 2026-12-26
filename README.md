# MI-84 Calculator

A TI-84-style graphing calculator for Minecraft. Solve an expression, plot a graph or work with
matrices using the on-screen keys or your keyboard. Open it in its own screen or beside your inventory.

**Version 1.1.1** · Minecraft **1.20.1, 1.21.1, 1.21.11, 26.4.x** · **Fabric, NeoForge, Forge** · Client-side only

[Download v1.1.1](https://github.com/AMathBoi/MI-84_Calc/releases/tag/v1.1.1) ·
[Documentation](docs/README.md) · [Changelog](CHANGELOG.md) ·
[Report a bug](https://github.com/AMathBoi/MI-84_Calc/issues)

![MI-84 showing a fraction, a root and a matrix](docs/images/home-v1.1.png)

## Install

Choose the JAR matching your Minecraft version and mod loader from the
[release page](https://github.com/AMathBoi/MI-84_Calc/releases/tag/v1.1.1):

| Target JAR | Minecraft | Loader | Java | Required dependencies |
|---|---|---|---|---|
| `mi84_calc-1.1.1+1.21.1-fabric.jar` | 1.21.1 | Fabric 0.19.2+ | 21 | [Fabric API](https://modrinth.com/mod/fabric-api), [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) |
| `mi84_calc-1.1.1+1.21.1-neoforge.jar` | 1.21.1 | NeoForge 21.1.200+ | 21 | [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge) 5.11+ |
| `mi84_calc-1.1.1+1.21.11-fabric.jar` | 1.21.11 | Fabric 0.19.2+ | 21 | Fabric API, Fabric Language Kotlin |
| `mi84_calc-1.1.1+26.4.1-fabric.jar` | 26.4.x (`~26.4`) | Fabric 0.20.1+ | 25 | Fabric API, Fabric Language Kotlin |
| `mi84_calc-1.1.1+1.20.1-forge.jar` | 1.20.1 | Forge 47.2.0+ | 17 | Kotlin for Forge 4.11+ |
| `mi84_calc-1.1.1+1.20.1-fabric.jar` | 1.20.1 | Fabric 0.19.2+ | 17 | Fabric API, Fabric Language Kotlin |

1. Install the required dependencies for your Minecraft version and loader (NeoForge and Forge do not need Fabric API).
2. Put the dependency JARs and the matching MI-84 JAR in your profile's `mods` folder. Remove any older MI-84 JAR.
3. Launch the game and press **H**.

Install MI-84 on your client; the server does not need it. On Minecraft 1.20.1 Fabric with
Inventory Profiles Next, use Fabric Language Kotlin 1.14.4 with Fabric Loader 0.19.5 or newer.

## Get started

Press **H** during gameplay to open the calculator. In a Survival or Creative inventory, press **H**
or click the calculator badge, which starts at the bottom left. The calculator opens on the side
with more room. If neither side fits, it opens in its own screen.

Click the calculator before typing in the inventory view. The **Focused** label shows that it has
your keyboard input. Click outside it or press **Escape** to return input to Minecraft. On Creative's
Search tab, use the badge to open it: **H** types into the search box there.

| Control | Action |
|---|---|
| Mouse | Click any calculator key |
| Digits, numpad, `+ - * / ^ ( )`, Enter | Type and evaluate an expression |
| Arrow keys | Move the cursor or navigate menus |
| Backspace / Delete | Delete before / after the cursor |
| `_` | Enter the calculator's negative sign `(−)` |
| F6 / F7 | Activate `2nd` / `Alpha` |
| Home | Run the calculator's Quit command |
| Tab / Shift+Tab | Move focus between entry, keypad and toolbar |

Shortcuts are rebindable in Minecraft's Controls menu. Open **Help** from the side toolbar for the
full controls. Drag the header or use **Swap Side** to keep the calculator on your chosen side.
**Reset Layout** restores automatic placement. Use **Settings** to change its size, dock side, badge corner, colorway
or font. Settings also offers key hints, narration support, reduced motion and an
optional quiet key click.

## What you can do

- **Calculate:** real and complex arithmetic, scientific functions, fractions, roots and raised
  exponents. MathPrint uses structured boxes; Classic keeps expressions on one line.
- **Graph:** ten Y functions, parametric and polar curves, trace, zoom, tables and split screens.
  Graph CALC finds zeros, extrema, intersections, derivatives and definite integrals.
- **Work with data:** lists, 1-Var and 2-Var Stats, regressions, probability distributions, and
  Scatter and Line plots.
- **Use matrices:** store `[A]`–`[J]`, edit their elements and perform matrix arithmetic. In MathPrint,
  **Alpha → F3 (Zoom)** inserts a matrix grid. This F3 is a calculator key, not your keyboard's F3.
- **Explore expressions:** numerical calculus, a Numeric Solver, piecewise functions, random-number
  functions and a CATALOG with command help.
- **Keep your work:** history, variables, equations, lists, matrices and settings save between sessions.

![Function graph with Trace](docs/images/graph-v1.1.png)

The Block Classic shell comes in White, Black and Graphite. Choose Pixel text or the bundled
Clean font independently of the colorway.

![Layout settings with a live preview](docs/images/settings-v1.1.png)

## Inventory mod compatibility

Version 1.1 adds support for inventory mods including **JEI, REI and EMI**. Their item lists leave
room for the calculator, and its layout accounts for supported mods' buttons, tabs and extra slots.
These mods are optional. See the [full list of tested mods](docs/mod-compatibility.md) for versions,
test coverage and any layout restrictions.

![Calculator beside the Survival inventory, with the JEI item list on the other side](docs/images/jei-v1.1.png)

## Limits and compatibility

MI-84 implements a subset of TI-84 features. It is not a full device emulator. Programs, apps,
finance, statistical inference, sequence graphs and TI file transfers are not included. Stat plots
render Scatter and Line only. See [Feature Status](FEATURE_STATUS.md) for details.

Home, Y= and template entries hold up to 200 characters; cells and solver sides hold 31, and WINDOW
values hold 16. An entry that does not fit is refused with an on-screen notice.

Upgrading from 1.0 preserves your saved work and layout. A calculator you previously moved keeps
its old placement rule until you move it again or reset the layout. When upgrading from an older version:

- `(−)` now inserts a negative sign at the cursor: `5(−)2` gives −10. It no longer flips the number
  you just typed. In MathPrint, press Right to leave a raised exponent before continuing the expression.
- `Y₁(3)` evaluates the stored function at 3; older versions treated it as multiplication.
- Existing save files still load. Back up your profile's calculator files in `config/` before
  downgrading: older versions truncate Y= equations longer than 31 characters.

The interface has been checked at 1280×720 through 2560×1440 using GUI scales 2–4 in selected
combinations. Smaller windows and GUI scale 1 have not been verified. Minecraft tutorial toasts can
cover part of a right-docked header. Audible key clicks, screen-reader playback and desktop GPU
performance have not been verified.

## Build and contribute

With Java 17, 21 and 25 installed, run (Gradle itself needs 25):

```sh
./gradlew :mod:buildAll
```

All six target JARs are written to `build/libs/`. Use `./gradlew :mod:<target>:runClient` (for
example `:mod:1.21.1-fabric:runClient`) to start a development client. See the
[architecture](ARCHITECTURE.md), [modules and targets](docs/targets.md), [source map](docs/source-map.md) and
[behavior references](docs/README.md) before making changes.

When reporting a bug, include your Minecraft and mod versions, window size, GUI scale, calculator
mode and the keys needed to reproduce it. A screenshot helps with display issues.

MI-84 is [MIT licensed](LICENSE). Bundled fonts and other third-party notices are listed in
[THIRD_PARTY_LICENSES.txt](THIRD_PARTY_LICENSES.txt).
