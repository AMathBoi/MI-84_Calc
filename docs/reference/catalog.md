# CATALOG

Contract for `2nd+0`. Paths: [source map](../source-map.md). Tokens: [typed values](values-and-tokens.md).

CATALOG is **partial**: it lists the 187 TI catalog commands MI-84 can already run. The simulator lists
hundreds. Commands MI-84 cannot run are left out, not shown as unavailable.

## Keys

| Key | List | Help |
|---|---|---|
| Up / Down | Move one row; both ends wrap | Ignored |
| Letter | First entry filed under it, or under the next letter that has one | Ignored |
| `θ`, or a letter after the last entry | First symbol, `!` | Ignored |
| Enter | Paste | Paste |
| `+` | Open help | Back to the list |
| Clear, focused Escape | Close | Back to the list |
| 2nd Quit | Close and go Home | Back to the list |
| Trace / Graph | Open that view | PASTE / ESC, shown above those keys |
| Y=, Window, Zoom, Mode, menu keys | Close and open that screen | Same |
| 2nd 0 | Return to the first row | Return to the first row of the list |

A-LOCK turns on with CATALOG so letters jump at once. It is off in help, and closing CATALOG restores
the earlier setting. Alpha turns it off; then a letter needs Alpha first. Other keys do nothing, and a
one-shot 2nd or Alpha is always used up. The Home error screen ignores `2nd+0`.

## Pasting

CATALOG covers the screen it was opened from and keeps its text, cursor and open fraction. Opening it
from a menu uses the screen under that menu. Pasting uses the editor's own insert or overwrite rule.

| Opened from | Accepts |
|---|---|
| Home | Every entry; `i`, the seven `►` conversions and the commands `ClrList`, `Fill(`, `SortA(`, `SortD(`, `Matr►list(`, `List►matr(` `FnOn`, `FnOff`, `Func`, `Param`, the [mode commands](screens-and-modes.md#commands) and the [statistics commands](statistics.md#calc) only here ([same rule in MATH](math-menus.md#where-a-menu-came-from)) |
| Y=, WINDOW, Numeric Solver, calculus box, [matrix](matrices.md) cell | Real entries, list functions, `n/d`, `Un/d`, [`piecewise(`](piecewise.md), [calculus templates](calculus-templates.md) |
| Fraction box | Real entries and list functions |
| Piecewise box | Real entries, list functions, `n/d`, `Un/d`, calculus templates |
| Variable box | Nothing |
| Box of a [statistics form](statistics.md#calc) | Nothing: its names come from LIST and VARS. `Period` takes what a real value may contain |
| Box of a [DISTR form](distributions.md#forms) | Real entries |
| TblStart, ΔTbl, Ask X cell | Real entries and list functions |
| List cell | The same. Outside Home, all these fields need one real result |
| Matrix dimension, Auto/Ask rows, list header, other TABLE cells, MODE, GRAPH, other screens | Nothing |

Rows that cannot be pasted are dimmed. Enter on one opens its help with the reason and no PASTE. Nothing
is sent to Home instead. If the editor refuses the text, for example because its line is full, CATALOG
stays open and says so.

## Offered entries

- Letters (155), among them the [mode](screens-and-modes.md#commands), [distribution](distributions.md), [regression](statistics.md) and [drawing](drawings.md) commands and: `abs(` `and` `angle(` `Ans` `augment(` `ClrList` `conj(` `cos(` `cos⁻¹(` `cosh(` `cosh⁻¹(` `cumSum(` `►Dec` `det(` `DiagnosticOff` `DiagnosticOn` `dim(` `►DMS` `e` `e^(` `EE` `►F↔D` `Fill(`
  `fMax(` `fMin(` `fnInt(` `FnOff` `FnOn` `fPart(` `►Frac` `Func` `gcd(` `i` `identity(` `imag(` `int(` `iPart(` `lcm(` `LinReg(a+bx)` `LinReg(ax+b)` `ΔList(` `List►matr(` `ln(` `log(` `logBASE(` `Matr►list(` `max(` `mean(` `median(`
  `min(` `nCr` `n/d` `nDeriv(` `►n/d↔Un/d` `not(` `nPr` `or` `Param` `piecewise(` `Polar` `►Polar` `PolarGC` `prod(` `P►Rx(` `P►Ry(` `rand` `randBin(` `randInt(` `randIntNoRep(` `randM(` `randNorm(` `real(`
  `►Rect` `RectGC` `ref(` `remainder(` `round(` `*row(` `row+(` `*row+(` `rowSwap(` `rref(` `R►Pr(` `R►Pθ(`
  `seq(` `sin(` `sin⁻¹(` `sinh(` `sinh⁻¹(` `solve(` `SortA(` `SortD(` `STATWIZARD OFF` `STATWIZARD ON` `stdDev(` `sum(` `Σ(` `tan(` `tan⁻¹(` `tanh(` `tanh⁻¹(` `Un/d` `1-Var Stats` `2-Var Stats` `variance(` `xor`
- Symbols (32): `!` `°` `ʳ` `ᵀ` `x√(` `³` `³√(` `=` `≠` `<` `>` `≤` `≥` `⁻¹` `²` `^` `10^(` `√(` `*` `/` `+`
  `−` `{` `[` `(` `}` `]` `)` `,` `'` `"` `π`

Left out although MI-84 has them: `⁻` (it has its own key, `(−)`) and `→`,
which was not in the captured simulator list. Variables, list names and the old `nthRoot(` spelling are
not catalog commands. Everything else in TI's catalog waits for its own domain.

Help states MI-84's limits, such as real-only domains for hyperbolics and counting
([real scalar functions](real-scalar-functions.md)).

## Adding a command

Add its token and evaluator support, then one row in `CalculatorCatalog.entries` at its TI position.
Navigation, help and allowed editors follow from the row. The token registry test fails until a new
function or symbol has a row or is deliberately excluded.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown). Guides: TI-RG-CE PDF pp.7–10 and
TI-GSG-CE-570 PDF pp.21, 37, 52 state the letter jump, `θ` to `!`, wrap, Enter, and PASTE/ESC help.

- From MODE and GRAPH the simulator pastes to Home. MI-84 refuses; the guide says PASTE is missing when
  the earlier screen has no active cursor.
- The simulator's help has a line for typing arguments. MI-84 types them in the editor after pasting.
- With A-LOCK on, the simulator's Y= key opens the FRAC menu. MI-84 opens Y=, as its other menus do.
- `x√(` and `EE` use MI-84's menu spelling. `nCr` and `nPr` insert infix counting operators; legacy
  prefix `nCr(n,r)` / `nPr(n,r)` stays readable only.
