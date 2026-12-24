# MI-84 feature status

Current version 1.0 (local GUI redesign release candidate), Minecraft 1.21.1 Fabric / Java 21.
Version 1.0 provides the Block Classic GUI redesign and the calculator domains below on the 0.3 engine; it does **not** claim full TI-84
compatibility. Implemented means available in supported views; partial means useful coverage with
unavailable dependent features. Deferred is not complete. The [button matrix](BUTTON_MATRIX.md) is
the single key-by-key status table; detailed contracts are in the
[reference index](BUTTON_REFERENCE.md).

| Area | Available in 1.0 | Remaining |
|---|---|---|
| GUI & presentation | Block Classic shell in 3 colorways (White/Black/Graphite), Pixel default plus optional Clean typography, dedicated screen + Survival/Creative inventory sidecar with fallback, clamped whole-pixel scaling, toast-safe collapsible toolbar, header focus tag, quick-start Help, 3-tab Settings, narration, persistent v1 UI prefs | sub-720p and GUI scale 1 remain unverified |
| Editing & input | Complete 50-key mouse keypad, focused computer-keyboard entry, token-aware Backspace vs forward Delete, Tab/Keypad/Toolbar navigation, rebindable shortcuts, hints for keyboard-selected keys, Alpha letter precedence, carried-stack protection, INS, ENTRY, A-LOCK | Strings/program text excluded; clipboard/chords not selected |
| Calculation | Real and complex arithmetic with `a+bi`/`re^(θi)` results and helpers, scientific functions, `nDeriv(`/`fnInt(`/`Σ(`, `fMin(`/`fMax(`/`solve(` and the Numeric Solver, `piecewise(` with a 1–5-piece template, random numbers with a seed, stoppable calculation, Ans, scalar storage/history, typed Home errors with Quit/Goto | The listed exclusions |
| Math display | [Raised exponents](docs/reference/expression-rules.md#raised-exponents), stacked fractions, mixed numbers, roots, combinatorics, derivative/integral/sum templates, [matrix grids](docs/reference/matrices.md#grid-alpha-f3-mtrx), or one line in Classic; `►Frac`/`►Dec`, toggles and `►DMS` on Home | `abs(`, `logBASE(` and `x√(` are not boxes |
| Menus | TEST/LOGIC/CONDITIONS; ANGLE; partial MATH/VARS; FRAC/FUNC/MTRX/YVAR overlays; MATRIX; CATALOG with help for the 187 commands MI-84 runs; RCL for scalars, lists, matrices, Y functions and Window/Zoom/Statistics | CATALOG lacks TI commands MI-84 only has as keys (`ZStandard`, `PlotsOn`, `CoordOn`); excluded features stay unavailable |
| Lists | Real L1–L6 and named lists, STAT Edit, literals, Home `→` stores and new names, transforms, commands, ranges and frequencies, [arithmetic, elements and list Ans](docs/reference/list-arithmetic.md) | No complex lists |
| Graphs | Ten Y functions, six [parametric pairs and six polar functions](docs/reference/parametric-and-polar.md) with On/Off, color and line, Window, trace/zoom, TABLE/TBLSET, rectangular FORMAT, [CALC](docs/reference/graph-calc.md), Horizontal and Graph-Table [split screens](docs/reference/screens-and-modes.md) | TRACE on stat plots; sequence graphs excluded |
| Stat plots | Persistent configurations; Scatter/Line rendering; ZoomStat; DIMENSION MISMATCH for lists of unequal length | Additional plot types not selected |
| Typed domains | Persistent real/complex scalars, real lists and real [matrices](docs/reference/matrices.md) `[A]`–`[J]` with literals, elements, matrix Ans, an editor, [arithmetic and functions](docs/reference/matrix-operations.md) | String/program/picture domains excluded |
| Statistics | 1-Var and 2-Var Stats, all regressions except Manual-Fit, STAT WIZARDS form, results, [variables](docs/reference/statistics.md); 17 [probability functions](docs/reference/distributions.md) with forms and four [shades](docs/reference/drawings.md) | Inference excluded |
| Mode | Persistent choices, also as Home commands; graph type and order, screen, MathPrint/Classic; Normal/Sci/Eng and Float/0–9 display checked against the reference, angle, complex number format, Fraction Type, Answers (Home), Stat Diagnostics and Wizards | Seq is shown as unavailable |
| System | Logged persistence for existing domains and v1 UI preferences | MEM/archive/apps/transfers/device imitations excluded |

## Not included

Programs/strings, finance, apps, file exchange, inference, sequence graphs, standalone DRAW,
pictures/GDB, archive/groups and device imitations are not part of the mod.
Normal saving and existing features remain. Unavailable rows are not implementation claims.

## Tested sizes and known compatibility notes

- Verified on the normal-size QA matrix (1280×720 at GUI 2/3, 1920×1080 at GUI 2/3/4, 2560×1440 at
  GUI 3/4) on a virtual display. That does not prove audible sound, screen-reader playback or
  desktop GPU performance.
- Historical 854×480 / Auto and GUI scale 1 are outside the v1.0 normal-size QA target.
- The saved sixth stat-plot enum is named `RELATIVE_FREQUENCY`; TI's documentation describes
  `NormProbPlot`. Additional plot renderers are not selected. Preserve saved data and do not silently
  rename the enum or turn this excluded expansion into a release gate.
