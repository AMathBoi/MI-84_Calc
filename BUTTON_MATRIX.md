# MI-84 Button Matrix

This is the behavioral contract for the calculator's 50 physical keys. It records both the current
implementation and the intended TI-84-style Normal, 2nd, and Alpha meanings. Detailed behavior and
menu contents live in [BUTTON_REFERENCE.md](BUTTON_REFERENCE.md).

An unimplemented shifted command remains an explicit placeholder in code until its own implementation
change. It must consume the active modifier and must never fall through to the Normal command.

## Status vocabulary

- **Complete**: implemented and usable in the relevant existing views.
- **Partial**: implemented in some contexts but not all documented contexts.
- **Not implemented**: planned behavior that can use an existing view or editor.
- **Deferred — visual review**: requires a new menu, screen, prompt, template, indicator, or other
  presentation that must be visually approved before implementation.
- **Deferred — subsystem**: depends on a major domain such as lists, matrices, statistics,
  programming, linking, or applications. It also requires visual review if it creates a new view.
- **No shifted function**: the artwork has no shifted meaning. The modifier is consumed without
  performing the Normal command.

View-specific editors may interpret a typed command differently. For example, a digit edits Home,
Y=, or Window depending on the active view.

| Physical key | Normal command | Normal status | 2nd command | 2nd status | Alpha command | Alpha status |
|---|---|---|---|---|---|---|
| Y= | Open Y= view | Complete: [functions](docs/reference/graph-views.md#functions), [pairs, polar](docs/reference/parametric-and-polar.md) | STAT PLOT menu | Partial — configuration, Scatter, Line; other types marked `[deferred]` | F1 FRAC function-menu overlay | Complete — templates and [conversions](docs/reference/fractions.md) |
| Window | Open Window view, with T or θ range | Complete | TBLSET screen | Complete — TABLE SETUP with persistent values and Auto/Ask | F2 FUNC function-menu overlay | Complete — scalar and [calculus](docs/reference/calculus-templates.md) rows |
| Zoom | Open Zoom view | Complete | FORMAT screen | Complete — no colors or asymptotes | F3 MTRX function-menu overlay | Complete — [matrix grid](docs/reference/matrices.md#grid-alpha-f3-mtrx), MathPrint only |
| Trace | Begin trace in Graph | Complete | [CALC](docs/reference/graph-calc.md) menu | Complete | F4 YVAR shortcut menu | Complete — Y1–Y9, Y0, or those of the graph type |
| Graph | Open Graph view | Complete | TABLE view | Complete — Auto/Ask values, editable Y headers | F5 context-sensitive special menu | Deferred — visual review |
| 2nd | Toggle one-shot 2nd layer | Complete | Toggle/cancel 2nd | Complete | Switch from Alpha to 2nd | Complete |
| Mode | Open Mode view | [Complete](docs/reference/screens-and-modes.md) | Quit: return to Home | Complete | No shifted function | No shifted function |
| Del | Forward delete | Complete | INS: toggle insert/overwrite editing; create a named list when a STAT→Edit header is selected | Complete — context-sensitive behavior with a visible insert cursor | No shifted function | No shifted function |
| Down | Move/select down | Complete | No shifted function | No shifted function | No shifted function | No shifted function |
| Up | Move/select up | Complete | No shifted function | No shifted function | No shifted function | No shifted function |
| Alpha | Toggle one-shot Alpha layer | Complete | A-LOCK: persistent Alpha lock | Complete | Toggle/cancel Alpha | Complete |
| X,T,θ,n | Insert `X`, `T` or `θ` by graph type | Complete | LINK SEND/RECEIVE screen | Deferred — subsystem and visual review | Open direct `n/d` fraction template | Complete |
| Stat | STAT EDIT, CALC | Partial — lists, Stats and regressions: [here](docs/reference/statistics.md); other rows deferred | LIST NAMES/OPS/MATH menu | Complete for real lists; `Select(` is unavailable | No shifted function | No shifted function |
| Left | Move/select left | Complete | Line start | Complete | No shifted function | No shifted function |
| Right | Move/select right | Complete | Line end | Complete | No shifted function | No shifted function |
| Math | MATH/NUM/CMPLX/PROB/FRAC menu | Complete: scalar, [calculus](docs/reference/calculus-templates.md), [piecewise](docs/reference/piecewise.md), [random](docs/reference/random-functions.md), template, conversion rows | TEST/LOGIC/CONDITIONS menu | Complete | Insert `A`; Zoom shortcut A in Zoom | Complete |
| Apps | Installed-applications menu | Deferred — subsystem and visual review | ANGLE menu | Complete: all eight rows; `►DMS` on Home only | Insert `B`; Zoom shortcut B in Zoom | Complete |
| Prgm | PRGM EXEC/EDIT/NEW menu | Deferred — subsystem and visual review | DRAW/POINTS/STO menu | Deferred | Insert `C`; Zoom shortcut C in Zoom | Complete |
| Vars | VARS/Y-VARS menu | Partial — Window and Zoom (X/Y, T, θ), Statistics, Y-VARS Function, Parametric, Polar and On/Off; others visibly unavailable | DISTR/DRAW menu | [DISTR](docs/reference/distributions.md), [DRAW](docs/reference/drawings.md) | No shifted function | No shifted function |
| Clear | Clear active editor/value; stop a long Home calculation | Complete | No shifted function | No shifted function | No shifted function | No shifted function |
| x⁻¹ | Apply/insert reciprocal | Complete | MATRIX NAMES/MATH/EDIT menu | Complete — [values](docs/reference/matrices.md), [MATH](docs/reference/matrix-operations.md) | Insert `D`; Zoom shortcut D in Zoom | Complete |
| sin | Insert `sin(` | Complete | Insert `sin⁻¹(` | Complete | Insert `E`; Zoom shortcut E in Zoom | Complete |
| cos | Insert `cos(` | Complete | Insert `cos⁻¹(` | Complete | Insert `F`; Zoom shortcut F in Zoom | Complete |
| tan | Insert `tan(` | Complete | Insert `tan⁻¹(` | Complete | Insert `G`; Zoom shortcut G in Zoom | Complete |
| ^ | Open a [raised exponent](docs/reference/expression-rules.md#raised-exponents) | Complete | Insert `π` | Complete | Insert `H` | Complete |
| x² | Apply/insert square | Complete | Insert `√(`; Right leaves it | Complete | Insert `I` | Complete |
| , | Insert comma | Complete | Insert `EE` exponent marker | Complete — exponent limited to `-308..308` with explicit range errors | Insert `J` | Complete |
| ( | Insert opening parenthesis | Complete | Insert `{` list opener | Complete — Home and supported expression editors plus list-header editing | Insert `K` | Complete |
| ) | Insert closing parenthesis | Complete | Insert `}` list closer | Complete — Home and supported expression editors plus list-header editing | Insert `L` | Complete |
| ÷ | Insert division operator | Complete | Insert Euler's constant `e` | Complete | Insert `M` | Complete |
| log | Insert `log(` | Complete | Open `10` with a raised exponent | Complete | Insert `N` | Complete |
| 7 | Insert digit / Zoom hotkey 7 | Complete | Insert sequence variable `u` | Deferred — subsystem | Insert `O` | Complete |
| 8 | Insert digit / Zoom hotkey 8 | Complete | Insert sequence variable `v` | Deferred — subsystem | Insert `P` | Complete |
| 9 | Insert digit / Zoom hotkey 9 | Complete | Insert sequence variable `w` | Deferred — subsystem | Insert `Q` | Complete |
| × | Insert multiplication operator | Complete | Insert `[` matrix opener | Complete | Insert `R` | Complete |
| ln | Insert `ln(` | Complete | Open `e` with a raised exponent | Complete | Insert `S` | Complete |
| 4 | Insert digit / menu hotkey 4 | Complete | Insert list name `L4` | Complete | Insert `T` | Complete |
| 5 | Insert digit / Zoom hotkey 5 | Complete | Insert list name `L5` | Complete | Insert `U` | Complete |
| 6 | Insert digit / Zoom hotkey 6 | Complete | Insert list name `L6` | Complete | Insert `V` | Complete |
| − | Insert subtraction operator | Complete | Insert `]` matrix closer | Complete | Insert `W` | Complete |
| sto→ | Insert store operator | Complete for scalars, real lists, matrices, elements, `dim(`; `Ans→` on a blank line | RCL prompt: copy a stored value to the cursor | Partial — scalars, lists, Y functions, stored VARS; see [RCL](docs/reference/recall.md) | Insert `X` | Complete |
| 1 | Insert digit / menu hotkey 1 | Complete | Insert list name `L1` | Complete | Insert `Y` | Complete |
| 2 | Insert digit / menu hotkey 2 | Complete | Insert list name `L2` | Complete | Insert `Z` | Complete |
| 3 | Insert digit / menu hotkey 3 | Complete | Insert list name `L3` | Complete | Insert `θ` | Complete |
| + | Insert addition operator | Complete | MEM menu | Deferred — visual review | Insert seconds mark `"` | Complete for [DMS](docs/reference/test-and-angle.md#angle-marks); text strings deferred |
| On | Wake/cancel calculator operation | Partial — stops a [long Home calculation](docs/reference/numerical-calculus.md); wake deferred | OFF: turn LCD off while retaining memory | Deferred — visual review | No shifted function | No shifted function |
| 0 | Insert digit / Zoom hotkey 0 | Complete | CATALOG list and help | Partial — implemented commands; see [CATALOG](docs/reference/catalog.md) | Insert space | Deferred — subsystem |
| . | Insert decimal point | Complete | Insert imaginary unit `i` | Complete | Insert colon `:` | Deferred — subsystem |
| (−) | Insert a [negative sign](docs/reference/scalar-entry.md#negative-sign) | Complete | Insert `Ans` | Complete | Insert question mark `?` | Deferred — subsystem |
| Enter | Submit/confirm/select; on a blank Home line repeat the last entry | Complete | ENTRY: recall earlier Home entries | Complete | SOLVE in [Numeric Solver](docs/reference/numerical-solving.md) | Complete — only there |

## View interpretation summary

| View | Accepted primary command groups |
|---|---|
| Home | Numeric editing, functions, operators, history navigation, submit |
| Y= | Equations, On/Off, color and line, one of each for a pair |
| Window | Numeric expression editing and setting selection |
| TABLE SETUP | Numeric expression editing plus Auto/Ask selection |
| TABLE | Auto/Ask X and Y cells, scrolling, and Y-header editing |
| FORMAT | Persistent graph-format selection |
| Mode | Option navigation; sequence is unavailable |
| Zoom | Tabs, menu movement, physical numeric and Alpha A-G shortcuts |
| Zoom Factors | Factor movement, selection, numeric shortcuts 1-6 |
| STAT menu / list editor | Tabs, real lists, header literals, named lists |
| Statistics and DISTR forms, results | Boxes, Calculate or Paste; Up/Down, Clear leaves |
| STAT PLOT | Main actions, Plot1–Plot3 tabs, plot settings |
| Numeric Solver | Edit equation and rows; Alpha Enter or labelled GRAPH solves |
| Home BUSY | ON/Clear stop, 2nd Quit/Escape return to the entry; others wait: [here](docs/reference/numerical-calculus.md) |
| Home error | `1`/Enter/Clear/2nd Quit quits, `2` or Down+Enter goes to the error; other keys ignored: [Home errors](docs/reference/home-errors.md) |
| CATALOG | Letters jump, Up/Down move, Enter pastes where it was opened, `+` opens help, Clear cancels: [CATALOG](docs/reference/catalog.md) |
| RCL prompt | A letter, list or VARS/LIST/F4 row names the source, Enter copies its contents, Clear steps back: [RCL](docs/reference/recall.md) |
| Compact token menu | Tabs, rows, displayed hotkeys, Enter selection, Clear cancellation, direct-view exits |
| Graph | Trace or interactive zoom cursor movement |

## Placeholder policy

- Replace one placeholder at a time with a typed command and regression tests.
- Record the intended behavior in this matrix before implementation.
- Define behavior in every affected view, including whether the key is ignored.
- Preserve one-shot modifier consumption even when the selected feature remains deferred.
- Do not start a deferred visual feature until its menu or screen has been separately reviewed.
- Never implement shifted behavior by checking a displayed legend string.
- Focused computer-keyboard entry and its distinct `Backspace` backward-edit command feed the same
  typed dispatch without adding a 51st physical key or altering forward `Del`; see
  [Input And Dependencies](docs/reference/input-and-dependencies.md) and
  [Editing And Lists](docs/reference/editing-and-lists.md).
