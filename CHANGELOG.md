# Changelog

Notable changes to MI-84 Calculator.

## 1.0 - 2026-12-23

The Block Classic GUI redesign and a much larger calculator, for Minecraft 1.21.1 Fabric (Java 21,
client-only). Files saved by 0.3 still work.

### Added

- **Block Classic shell and pixel typography**: 160×332 shell in three colorways (**White**, **Black**,
  **Graphite**), 142×84 LCD, custom 7/5/4-unit pixel LCD fonts, version readout, key
  focus rings, press feedback, and static modifier legends.
- **Dedicated screen and sidecar**: Shared `CalculatorSession` from gameplay (`H`) or beside the
  inventory (`H` or pixel badge), dedicated fallback when tight, whole-pixel scaling,
  clamped drag/resize, and v1 persistent UI preferences (`mi84_calc_ui_preferences.txt`).
- **Focused computer-keyboard entry and editing**: Typed input for digits, numpad,
  operators, brackets, `X`, Alpha `A`–`Z` (before colliding letter
  bindings while focused in Alpha/A-LOCK), arrows, `Delete` and token-aware `Backspace`,
  plus rebindable shortcuts (`F6` 2nd, `F7` Alpha, `Home` Quit, and optional view/clear keys) with
  chat/recipe-search isolation.
- **Toolbar, Help, Hints, Settings, Accessibility**: Toast-safe collapsible toolbar with tooltips, `Tab`/`Shift+Tab`
  focus (`Entry` → `Keypad` → `Toolbar`), 2-tab Help (`Quick Start`, `All Controls`, `Key Binds...`),
  `Focused` tag, key hints, 3-tab Settings (`Theme`/`Layout`/`Input`),
  `Reduce Motion`, optional `Quiet` click sound (`OFF`), and narration.
- **Calculus**: `nDeriv(`, `fnInt(`, `Σ(`, `fMin(`, `fMax(`, `solve(`; ON/Clear stops them.
- **Numeric Solver** (MATH `C`): solves `E1=E2` for a variable.
- **Templates**: calculus, `piecewise(`; CONDITIONS menu.
- **Random numbers**: `rand`, `randInt(` and three more; `seed→rand`.
- **CATALOG** (`2nd+0`): 187 commands, help and `sinh`–`tanh⁻¹`.
- **Raised exponents** for `^`, `e^(`, `10^(`; Right leaves them.
- **Fractions, DMS**: `►Frac`, `►Dec`, toggles, MODE Answers/Type; `30°15'30"`, `►DMS`.
- **Long entries**: Home and boxes hold 200 characters, scroll or wrap; a key that does not fit says so.
- **Lists**: math, `L1(n)`, commands.
- **Statistics**: 1/2-Var Stats and 11 regressions.
- **DISTR**: 17 functions, 4 shades.
- **Y=**: `Y0`, On/Off, colors, 4 line styles. **CALC** (`2nd+TRACE`).
- **MODE**: parametric, polar and split-screen graphs, Classic; `PolarGC`.
- **Matrices** (`2nd+x⁻¹`, `F3`): `[A]`–`[J]`, literals, editor, arithmetic, MATRIX MATH.
- **Complex numbers**: `re^(θi)` mode and the CMPLX menu; `i` works in every mode.
- **RCL** (`2nd+STO→`): copies a stored value or function text.

### Changed

- `(−)` types a short raised sign: `5(−)2` is -10.
- Results show at most 10 digits; stores keep all.
- A list too long for Home ends in `...`.
- TRACE and CALC keep the plot size.
- Enter on a blank line repeats the last entry; menus wrap; typing replaces a WINDOW value.
- The pixel badge, `H` and sidecar work in the Creative inventory; badge clicks work with a carried stack.
- Calculator and badge clicks never drop a carried stack.
- No card on hover; a header tag replaces the blue focus outline; toolbar clicks keep typing focus.
- Mode rows wrap; plot inks have high contrast.
- Loads on Minecraft 1.21.1 only, not on later versions.

### Fixed

- `1.+5` keeps its operator, `X=A` its `A`; Home `→` stores lists (`{1,2,3}→L1`) and STAT→Edit shows them.
- `5²^3` is 15625; `Y₁(3)` is the value at 3; `(-8)^(1/3)` is -2.
- `30°15` is an error.
- ZoomStat fits plots; Right leaves `√`; `STO→` stores Ans.
- Home errors name their type and offer `1:Quit` and `2:Goto`.
- A fraction in WINDOW no longer covers other rows.
- Complex results keep tiny parts: `i²` is `-1+0i`.
- `0^0` is `DOMAIN`; `nPr`/`nCr` are infix; `!` accepts halves from `-0.5` up.

### Known limitations

- No sequence graphs, statistics tests, programs, apps, linking or `[deferred]` plots.
- Verified from 1280×720 to 2560×1440 at GUI scales 2–4, not below.
- Toasts may cover a docked header.
- Not checked: sound, GPU.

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
