# Changelog

Notable changes to MI-84 Calculator.

## 1.1.1 - 2026-12-25

Multi-version and multi-loader release of the 1.1 calculator. All six targets share the same
calculator core, UI behavior and saved file format, and remain client-side only.

### Supported targets

- **Minecraft 1.21.1 (Fabric)** — Java 21, Fabric Loader 0.19.2+, Fabric API, Fabric Language Kotlin.
- **Minecraft 1.21.1 (NeoForge)** — Java 21, NeoForge 21.1.200+, Kotlin for Forge 5.11+.
- **Minecraft 1.21.11 (Fabric)** — Java 21, Fabric Loader 0.19.2+, Fabric API, Fabric Language Kotlin.
  Includes JEI and REI integration (EMI has no 1.21.11 release).
- **Minecraft 26.4.x (`~26.4`, Fabric)** — Java 25, Fabric Loader 0.20.1+, Fabric API, Fabric
  Language Kotlin. Tested on 26.4 and 26.4.1; includes JEI and REI integration (EMI has no 26.4 release).
- **Minecraft 1.20.1 (Forge)** — Java 17, Forge 47.2.0+, Kotlin for Forge 4.11+.
- **Minecraft 1.20.1 (Fabric)** — Java 17, Fabric Loader 0.19.2+, Fabric API, Fabric Language Kotlin.
  With Inventory Profiles Next on 1.20.1 Fabric, use Fabric Language Kotlin 1.14.4 and Fabric Loader 0.19.5+.

### Packaging and compatibility

- Split the calculator engine and renderers into a Minecraft-independent core module with Stonecutter
  multi-target builds (`mi84_calc-1.1.1+<minecraft>-<loader>.jar`).
- Saved history, variables, equations, lists, matrices, statistics, random state and UI preferences use
  the same filenames and formats across all supported versions and loaders.
- Fixed REI click focus after searching on Minecraft 1.21.11 and 26.4.x, and kept Minecraft's
  input-idle framerate limiter awake while typing into the calculator.

## 1.1 - 2026-12-24

Inventory mod compatibility for Minecraft 1.21.1 Fabric. Requires Java 21 and remains client-side only.
See the [tested-mod list](docs/mod-compatibility.md) for versions, coverage and known layout limits.

### Inventory compatibility

- JEI, REI and EMI item lists now leave room for the calculator, toolbar and badge. Calculator input
  stays separate from viewer search and shortcuts.
- The layout accounts for supported mods' buttons, tabs and extra slots, including Trinkets,
  Inventory Profiles Next and Inventory Tabs.
- The calculator can dock beside Inventorio and Accessories' **Original** inventory layout.
- Calculator mouse gestures no longer transfer items through supported sorting mods. InvMove pauses
  movement while the calculator has focus or its separate screens are open.

### Layout and controls

- Automatic placement chooses the side with more usable space and keeps it while it fits.
- Dragging the header or using **Swap Side** saves your preferred side. **Reset Layout** or **Auto**
  in Settings restores automatic placement.
- The badge can use any corner and moves around supported controls.
- Open recipe-book category tabs are included in the layout.
- In narrow windows, the badge moves to preserve a manually selected calculator side.
- A stack dragged from the inventory and released over the calculator stays on the pointer.
- Keys such as Ctrl+Q no longer act on inventory items while the calculator has focus.
- The packaged mod icon now matches the Modrinth project icon.

### Upgrading

Saved work and settings from 1.0 still load. A calculator moved in 1.0 keeps its previous placement
rule until moved again or reset; Settings identifies this as **Auto (as in 1.0)**. Version 1.0 can
read 1.1 save files, but ignores the new settings and removes them when it saves.

## 1.0 - 2026-12-23

A redesigned calculator interface and expanded mathematics tools for Minecraft 1.21.1 Fabric.
Requires Java 21. This is a client-side mod; existing 0.3 save files still load.

### Interface and controls

- New Block Classic shell in White, Black and Graphite, with Pixel or Clean text.
- Dedicated calculator screen and a docked view for Survival and Creative inventories. The docked
  view opens as a separate screen when there is not enough room.
- Keyboard entry, rebindable shortcuts, keyboard navigation of all 50 keys and the toolbar,
  token-aware Backspace, and a visible focus label.
- Dragging, whole-pixel resizing and saved layout preferences; collapsible toolbar, Help and Settings.
- Key hints, narration support, reduced motion and optional quiet key clicks, off by default.
- Calculator and badge clicks preserve carried inventory stacks. Inventory search keeps keyboard
  input when the calculator is unfocused.

### Mathematics and data

- Numerical derivatives, integrals and sums; minimum, maximum and root functions; Numeric Solver.
  ON or Clear stops a long calculation.
- Structured calculus and piecewise templates, raised exponents and longer entries: up to
  200 characters on Home, in Y= and in template boxes.
- Matrices `[A]`–`[J]`, an editor, arithmetic, matrix functions and MathPrint grid entry through
  Alpha → F3 (Zoom).
- List arithmetic, element access, list commands, ranges and frequency lists.
- 1-Var and 2-Var Stats, 11 regression models, saved statistics results, and 17 probability
  distribution functions with entry forms and four graph-shading commands.
- Ten Y functions, six parametric pairs and six polar functions, with color and line settings.
  Graph CALC provides value, zero, minimum, maximum, intersect, derivative and integral tools.
- Horizontal and Graph-Table split screens, Classic entry, graph order and additional mode commands.
- Additional random-number functions and saved seed state, complex-number tools, fraction and
  DMS conversions, expanded RCL, and a CATALOG with help for 187 supported commands.

### Corrections and behavior changes

- `(−)` inserts a short raised negative sign at the cursor. `5(−)2` now gives −10 instead of −52.
- `Y₁(3)` evaluates the stored function at 3 instead of multiplying its value by 3.
- Corrected postfix powers such as `5²^3` and real odd roots such as `(-8)^(1/3)`.
- Expressions can omit trailing closing brackets where supported; malformed entries show a typed
  error with Quit and Goto options.
- Full entry fields report that a key was refused instead of silently ignoring it.
- Fractions no longer overlap adjacent WINDOW rows or lose their denominator in the TABLE footer.
- Mismatched stat-plot list lengths report DIMENSION MISMATCH; ZoomStat fits the plotted data.
- Results display up to 10 significant digits while stored values retain the engine's precision.
- Fixed calculation-cancellation tests so their results do not depend on machine speed.
- Restricted the Minecraft dependency to 1.21.1, the version this release targets.

### Limitations and upgrade notes

- Programs, apps, finance, statistical inference, sequence graphs and TI file transfers are not
  included. Stat plots render Scatter and Line only.
- Older versions truncate saved Y= equations longer than 31 characters. Back up calculator files
  before downgrading.
- Display checks cover selected GUI scales 2–4 at 1280×720 through 2560×1440. Smaller windows and
  GUI scale 1 have not been verified; tutorial toasts can cover part of a docked header.
- Audible sound, screen-reader playback and desktop GPU performance have not been verified.

## 0.3 - 2026-08-04

### Added

- Persistent real `L1`–`L6` and user-named lists, a TI-84-style STAT→Edit table, list literals, and
  LIST NAMES/OPS/MATH operations including sequences, sorting, Fill, and summaries.
- Persistent TABLE SETUP and graph TABLE views with Auto/Ask independent and dependent values,
  signed row scrolling, editable Y headers, and visible error cells.
- Persistent FORMAT controls for rectangular coordinates, trace readouts, grid, axes, labels, and
  expression visibility.
- Persistent STAT PLOT configuration for three fixed-color plots, including Scatter and Line graph
  rendering with selectable marks and clipped line segments.

### Changed

- `Xres` now accepts only exact integer values from 1 through 8, matching the TI-84 range.
- The mod is declared client-only in Fabric metadata.
- Documentation now distinguishes available list, table, format, and plot features from deferred
  systems.

### Fixed

- A full 999-element list no longer exposes or attempts to commit an invalid 1,000th element.
- Complex division remains stable when finite operands have extremely large or small magnitudes;
  genuine overflow and underflow now produce explicit calculator errors.
- `seq(` substitutes only the selected scalar variable token and no longer corrupts identifiers
  such as `Ans`, `logBASE`, graph variables, or list names.
- Insert mode now uses a blinking underscore cursor while preserving the character beneath it.

### Known limitations

- Histogram, both box-plot types, and relative-frequency plot configuration are visible but remain
  marked `[deferred]`; Scatter and Line are the rendered STAT PLOT types in 0.3.
- Polar/sequence graphing, graph CALC, matrices, statistics calculations, programs, apps, linking,
  and several dependent menu rows remain unavailable.
- The overlay can be clipped at unusually small GUI dimensions and is not clamped after resizing.
- Calculator position is retained between inventory sessions but not across game restarts.
- Recalling a history input longer than the 31-character editor limit fails without an on-screen
  error.

## 0.2 - 2026-07-28

### Added

- In-inventory graphing with configurable Window settings, trace navigation, and Zoom/Memory tools.
- Persistent calculation history, scalar variables, Y= equations, Window settings, Mode settings,
  and zoom memory.
- Real and rectangular-complex expression evaluation, including angle-aware trigonometry,
  scientific/engineering/fixed display modes, `Ans`, and implicit multiplication.
- Structured fraction and mixed-number entry, roots, logarithms, permutations, combinations, and
  factorial.
- TEST/LOGIC, ANGLE, MATH/NUM/CMPLX/PROB/FRAC compact menus and FRAC/FUNC bottom-tab overlays.
- Configurable inventory-only controls for calculator visibility, its toggle button, and position
  reset.

### Changed

- Visible but unfinished calculator operations are explicitly unavailable instead of falling back
  to a different key action.
- Named Y-function insertions now use distinct Y₁–Y₉ tokens while existing raw `Y1`–`Y9` saves
  remain compatible; scalar `Y` followed by a digit stays scalar multiplication.
- Scientific `EE` exponents are limited to ±308, and floating-function conversion reports an
  explicit range error instead of silently underflowing a nonzero value to zero.

### Fixed

- Common 30°/45°/60°/90° forward and inverse trigonometric identities now normalize
  deterministically; tangent at odd multiples of 90° reports a domain error.
- Graph sampling checks actual midpoints so pole-like discontinuities are not joined as asymptotes.
- The `(−)` key now toggles the active operand in Y= and Window as well as Home.
- F4 YVAR, nested VARS, direct fraction-template, and shifted Y= status documentation now matches
  the implementation.

### Known issues at release

- Insert mode has no visual indicator.
- The fixed-size overlay can be clipped at unusually small GUI dimensions and is not clamped after
  a resize.
- Stored Mode choices whose owning graph/statistics/exact-answer systems are deferred do not yet
  alter behavior.
