# MI-84 Calculator

A TI-84-style graphing calculator, right inside Minecraft. Press **H** to open it while you play,
or dock it beside your Survival or Creative inventory. Click the keys or type with your keyboard.

**Minecraft 1.21.1 · Fabric · Java 21 · Client-side only**

![MI-84 in Minecraft, showing a fraction, a root and a matrix grid](https://raw.githubusercontent.com/AMathBoi/MI-84_Calc/v1.0/docs/images/home-v1.0.png)

## More than basic arithmetic

- **Scientific calculations:** real and complex numbers, trigonometry, fractions, roots and raised
  exponents. Use structured MathPrint entry or a single line in Classic mode.
- **Graphing:** ten Y functions, parametric and polar curves, trace, zoom, tables and split screens.
  Find zeros, extrema, intersections, derivatives and definite integrals with graph CALC.
- **Lists and statistics:** list editing and arithmetic, 1-Var and 2-Var Stats, regressions,
  probability distributions, and Scatter and Line plots.
- **Matrices:** store and edit `[A]`–`[J]`, perform matrix arithmetic, or fill in a matrix grid
  directly in an expression.
- **Calculus and solving:** numerical derivatives, integrals and sums, piecewise functions and a
  Numeric Solver.
- **Saved work:** history, variables, equations, lists, matrices and settings persist between sessions.

![MI-84 graphing two functions with Trace enabled](https://raw.githubusercontent.com/AMathBoi/MI-84_Calc/v1.0/docs/images/graph-v1.0.png)

## Made for playing

The calculator opens in its own screen or docks beside the inventory when there is room. Click it
to focus your keyboard input; click outside or press **Escape** to return input to Minecraft.
A **Focused** label shows where your typing will go.

Choose a White, Black or Graphite shell, with Pixel or Clean text. Drag the header to move the
calculator and use the side toolbar for size, layout, Help and Settings. Keyboard shortcuts are
rebindable in Minecraft's Controls menu. Key hints, narration support, reduced motion and an
optional quiet key click are available in Settings.

## Install

Requires **Minecraft 1.21.1**, **Java 21** and **Fabric Loader 0.19.2 or newer**, plus:

- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin)

Install dependency versions for Minecraft 1.21.1. Place their JARs and `mi84_calc-1.0.jar` in your
profile's `mods` folder, removing any older MI-84 JAR. Launch the game and press **H**.

Install MI-84 on your client; the server does not need it. This release supports Fabric on
Minecraft 1.21.1.

## Quick controls

| Control | Action |
|---|---|
| **H** | Open the calculator during gameplay or from the inventory |
| Calculator badge | Open from the inventory, including Creative's Search tab |
| Mouse | Click calculator keys and toolbar controls |
| Digits, operators and **Enter** | Type and calculate |
| Arrow keys | Move the cursor or navigate menus |
| **Backspace / Delete** | Delete before / after the cursor |
| **F6 / F7** | Activate `2nd` / `Alpha` |
| **Home** | Run the calculator's Quit command |
| **Tab / Shift+Tab** | Move focus between entry, keypad and toolbar |

In Creative's Search tab, **H** types into search, so use the badge to open the calculator.
For a matrix grid in MathPrint, click **Alpha → F3 (Zoom)** on the calculator; this is not your
keyboard's F3 key. Open **Help** for the full controls.

## Scope and compatibility

MI-84 supports a subset of TI-84 features. It is not a complete device emulator. Programs, apps,
finance, statistical inference, sequence graphs and TI file transfers are not included. Stat plots
render Scatter and Line only.

Existing 0.3 save files load in 1.0. Negative-sign entry now follows `5(−)2 = −10`, and `Y₁(3)`
evaluates the stored function at 3. In MathPrint, press Right to leave a raised exponent.
Back up calculator files before downgrading: older versions truncate Y= equations longer than
31 characters.

Smaller windows and GUI scale 1 have not been verified. Minecraft tutorial toasts can temporarily
cover part of a right-docked header. Audible sound, screen-reader playback and desktop GPU
performance have not been verified.

[Full documentation](https://github.com/AMathBoi/MI-84_Calc/blob/v1.0/docs/README.md) ·
[Supported features](https://github.com/AMathBoi/MI-84_Calc/blob/v1.0/FEATURE_STATUS.md) ·
[Changelog](https://github.com/AMathBoi/MI-84_Calc/blob/v1.0/CHANGELOG.md) ·
[Report a bug](https://github.com/AMathBoi/MI-84_Calc/issues)
