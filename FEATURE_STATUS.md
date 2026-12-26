# MI-84 feature status

Current version 1.1.1 · Minecraft 1.20.1 / 1.21.1 / 1.21.11 / 26.4.x (`~26.4`) · Fabric, NeoForge, Forge · Client-side only

This page summarizes what the release supports and where coverage is limited. MI-84 is a TI-84-style
calculator with its own implementation; it does not provide complete device compatibility.
For individual keys, see the [button matrix](BUTTON_MATRIX.md). The
[documentation index](docs/README.md) links the detailed behavior references.

| Area | Available in 1.1.1 | Limits |
|---|---|---|
| Interface | White, Black and Graphite shells; Pixel or Clean text; dedicated screen and Survival/Creative inventory dock; automatic side, saved layout, badge corners, Help and Settings | Dock falls back to a dedicated screen when space is tight |
| Other inventory mods | JEI, REI and EMI (1.20.1 / 1.21.1; JEI and REI on 1.21.11 / 26.4.x) leave room for the calculator; avoids other mods' buttons, tabs and slots; docks beside Inventorio and Accessories Original inventories | See [tested versions and coverage](docs/mod-compatibility.md); EMI has no 1.21.11 / 26.4 release; Accessories Experimental, chests, machines and backpacks have no docked view |
| Input | All 50 on-screen keys, focused keyboard entry, token-aware Backspace, forward Delete, insert mode, keyboard navigation, rebindable shortcuts and Alpha lock | No clipboard integration or program/text-string editing |
| Arithmetic | Real and complex values, scientific functions, scalar variables, Ans and history | Floating-point calculations; no claim of TI internal precision |
| Math display | Raised exponents, stacked fractions, mixed numbers, roots, calculus templates and matrix grids in MathPrint; one-line Classic entry | `abs(`, `logBASE(` and `x√(` use text entry |
| Calculus and solving | Numerical derivatives, integrals and sums; `fMin(`, `fMax(`, `solve(`, Numeric Solver and piecewise templates | Numerical approximations with bounded calculation time; ON/Clear stops long Home calculations |
| Menus and recall | TEST/LOGIC/CONDITIONS, ANGLE, supported MATH/VARS rows, F1–F4 shortcuts, MATRIX, RCL and CATALOG help for 187 commands | Unavailable features remain marked; CATALOG does not list every supported key action |
| Lists | Real L1–L6 and named lists, editor, literals, stores, arithmetic, element access, transforms and frequency lists | No complex lists; up to 999 elements per list |
| Matrices | Real `[A]`–`[J]`, literals, editor, element access, matrix Ans, arithmetic, functions and MathPrint grid shortcut | Up to 400 elements per matrix; shortcut inserts 1–6 rows and columns |
| Statistics | 1-Var and 2-Var Stats, 11 regressions, entry forms, saved results and statistics variables | No Manual-Fit or statistical inference |
| Probability | 17 distribution functions, entry forms, four shading commands and seeded random-number functions | The random stream does not match a TI calculator's |
| Graphing | Ten Y functions, six parametric pairs, six polar functions, colors, line styles, WINDOW, TRACE, ZOOM, TABLE/TBLSET and FORMAT | No sequence graphs or TRACE on stat plots |
| Graph analysis | CALC value, zero, minimum, maximum, intersect, derivative and integral; Horizontal and Graph-Table split screens | See [CALC](docs/reference/graph-calc.md) for numerical limits and interaction details |
| Stat plots | Saved configuration, Scatter and Line rendering, ZoomStat and list-length validation | Histogram, box plots and the remaining plot type do not render |
| Modes | MathPrint/Classic, Normal/Sci/Eng, Float/fixed digits, angle and complex formats, fraction and answer formats, graph order, statistics options | Some options apply only to supported views; see [modes](docs/reference/screens-and-modes.md) |
| Saving | History, variables, equations, lists, matrices, statistics, random state, graph settings and UI preferences | No TI file exchange, archive/group tools, saved pictures or graph databases |

## Not included

Programs and strings, finance, calculator apps, statistical inference, sequence graphs, standalone
DRAW tools, saved pictures/graph databases, archive/group management, file transfers and device-system
features are outside this release. An unavailable menu row does not indicate an implemented feature.

## Entry and saved-data compatibility

Home, Y= and template entries accept up to 200 characters. Cells and solver sides accept 31;
WINDOW and TBLSET values accept 16. An insertion that exceeds a field's limit is refused visibly.
See [editing](docs/reference/editing-and-lists.md#long-lines-and-limits).

Existing save files load in 1.1, and 1.0 can still read files saved by 1.1. Releases before 1.0
cannot preserve every new feature and truncate Y= equations longer than 31 characters. Back up
calculator files before downgrading. The [changelog](CHANGELOG.md) describes changes to negative-
sign entry and function evaluation.

## Tested displays and input

The interface was checked on a virtual display at these resolution/GUI-scale combinations:

| Resolution | GUI scales |
|---|---|
| 1280×720 | 2, 3 |
| 1920×1080 | 2, 3, 4 |
| 2560×1440 | 3, 4 |

This coverage applies to the scenarios exercised at each size. It does not establish that every
feature was tested at every combination. Smaller windows and GUI scale 1 have not been verified.
Audible sound, screen-reader playback, desktop GPU performance and physical TI-84 behavior have not
been verified. Minecraft tutorial toasts can temporarily cover part of a right-docked header.

Controller input has not been verified. The [compatibility list](docs/mod-compatibility.md) separates
final 1.1 checks from results carried forward from earlier builds.

Detailed references distinguish simulator observations from official TI guide descriptions and
record known differences where they affect use.
