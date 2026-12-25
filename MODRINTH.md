# MI-84 Calculator

A TI-84-style graphing calculator inside Minecraft. Press **H** to open it, or keep it beside your
Survival or Creative inventory. Calculate with the on-screen keys or type with your keyboard.

**Minecraft 1.21.1 · Fabric · Java 21 · Client-side only**

![Fractions, roots and a matrix grid in MI-84](https://raw.githubusercontent.com/AMathBoi/MI-84_Calc/v1.1/docs/images/home-v1.1.png)

## Calculations, graphs and data

- Scientific calculations with real and complex numbers, fractions, roots and raised exponents.
- Function, parametric and polar graphs, with Trace, zoom, tables and split screens. Graph CALC
  finds zeros, extrema, intersections, derivatives and definite integrals.
- Lists, 1-Var and 2-Var Stats, regressions, probability distributions, and Scatter and Line plots.
- Matrix storage and arithmetic, an element editor and matrix grids you can fill in directly.
- Numerical calculus, a Numeric Solver, piecewise functions and command help in CATALOG.
- Saved history, variables, equations, lists, matrices and settings between sessions.

Choose structured MathPrint entry or a single line in Classic mode. The calculator comes in White,
Black and Graphite, with Pixel or Clean text.

![Two functions plotted with Trace enabled](https://raw.githubusercontent.com/AMathBoi/MI-84_Calc/v1.1/docs/images/graph-v1.1.png)

## Inventory mod compatibility

Version 1.1 supports inventory mods including **JEI, REI and EMI**. Their item lists leave room for
the calculator, and its layout accounts for supported mods' buttons, tabs and extra slots.
See the [full list of tested mods](https://github.com/AMathBoi/MI-84_Calc/blob/v1.1/docs/mod-compatibility.md)
for versions, test coverage and layout restrictions. None of these mods is required.

The calculator opens on the side with more room. Drag its header or use **Swap Side** to keep it
on your preferred side; **Reset Layout** restores automatic placement. You can also choose the
badge's corner or always open the calculator in its own screen.

![MI-84 beside the inventory with JEI installed](https://raw.githubusercontent.com/AMathBoi/MI-84_Calc/v1.1/docs/images/jei-v1.1.png)

## Install

You need **Minecraft 1.21.1**, **Java 21** and **Fabric Loader 0.19.2 or newer**, plus
[Fabric API](https://modrinth.com/mod/fabric-api) and
[Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) for Minecraft 1.21.1.

Put the dependency JARs and `mi84_calc-1.1.jar` in your profile's `mods` folder. Remove any older
MI-84 JAR, launch Minecraft and press **H**. Only the client needs MI-84; the server does not.

## Controls

Click the docked calculator before typing. Its **Focused** label shows that it has your keyboard
input. Click outside it or press **Escape** to return input to Minecraft.

| Control | Action |
|---|---|
| **H** | Open the calculator during gameplay or from the inventory |
| Inventory badge | Open the calculator, including on Creative's Search tab |
| Digits, operators and **Enter** | Type and calculate |
| Arrow keys | Move the cursor or navigate menus |
| **Backspace / Delete** | Delete before / after the cursor |
| **F6 / F7** | Activate `2nd` / `Alpha` |
| **Home** | Run the calculator's Quit command |
| **Tab / Shift+Tab** | Move focus between entry, keypad and toolbar |

On Creative's Search tab, **H** goes into search, so use the badge to open the calculator. For a
matrix grid in MathPrint, click **Alpha → F3 (Zoom)** on the calculator. This F3 is an on-screen key.

Shortcuts are rebindable in Minecraft's Controls menu. Open **Help** for the full controls, or
**Settings** for appearance, key hints, narration support, reduced motion and optional key clicks.

## Supported features and upgrades

MI-84 implements a subset of TI-84 features. Programs, apps, finance, statistical inference,
sequence graphs and TI file transfers are not included. Stat plots render Scatter and Line only.

Saved work from 1.0 and 0.3 loads in 1.1. An existing 1.0 layout is preserved. Back up calculator
files before downgrading; releases before 1.0 truncate Y= equations longer than 31 characters.

[Documentation](https://github.com/AMathBoi/MI-84_Calc/blob/v1.1/docs/README.md) ·
[Supported features](https://github.com/AMathBoi/MI-84_Calc/blob/v1.1/FEATURE_STATUS.md) ·
[Changelog](https://github.com/AMathBoi/MI-84_Calc/blob/v1.1/CHANGELOG.md) ·
[Report a bug](https://github.com/AMathBoi/MI-84_Calc/issues)
