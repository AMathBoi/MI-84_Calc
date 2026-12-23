# List arithmetic, elements, commands and list Ans

Stores, STAT Edit and the LIST menu: [editing and lists](editing-and-lists.md). Types and tokens:
[typed values](values-and-tokens.md). Error screens: [Home errors](home-errors.md). Paths: [source map](../source-map.md).

## Whole lists

A list is an operand of the one parser: a literal `{…}`, `L1`–`L6`, an existing `@NAME`, `Ans`, or a function's list.

| Works element by element | Forms |
|---|---|
| `+ − * / ^`, implied `*`, negation, `x²`, `x⁻¹`, `!`, `°`, `ʳ` | List with number in either order, list with list |
| Relations, `and`, `or`, `xor`, `not(` | The same; answers are lists of 1 and 0 |
| `nCr`, `nPr`, `x√(`, templates `n/d` and √ | The same |
| Real functions: `sin(`, `ln(`, `e^(`, `abs(`, `gcd(`, `remainder(`, `logBASE(`, `R►Pr(`… | A list in any argument; the number of digits in `round(` stays a number |
| `min(`, `max(` | Two arguments. One list gives its smallest or largest element |

- Two lists need the same size: DIMENSION MISMATCH otherwise. An empty list is INVALID DIMENSION.
- The first element that fails ends the entry with its own error, such as DOMAIN in `ln({1,0})`.
- `sum(`, `mean(`, `dim(` and the other LIST functions nest anywhere: `sum(L1*L2)/L1(3)`, `dim([A])*2`.
- A list with a matrix, or a list as an element (`{L1,2}`), is DATA TYPE.

## Elements

`L1(n)`, `@NAME(n)` and `Ans(n)` are ordinary real numbers. They work on Home and in Y=, WINDOW, TABLE setup, the solver, list and
matrix cells and calls such as `nDeriv(`. n is a whole number from 1 to the size, else INVALID DIMENSION; `L1(1,2)` is ARGUMENT.
`(L1)(2)` and `{1,2}(3)` multiply. `Ans(2)` after a number multiplies too.

`value→L1(n)` replaces element n and answers the value. n one past the end adds an element, also to an empty list, up
to 999. The value is one real number: a list or matrix is DATA TYPE. The position is calculated after the value.

Where one number is needed, a whole list is refused and the text stays: `Y₂=L1*X` is no curve family here, so its
points are undefined. RCL copies the elements of a list only to Home and list cells.

## Ans, stores and limits

- A list answer is Ans with all its digits. The history file keeps it in one optional line `list⇥size⇥elements`; older versions
  ignore that line, and older files need no migration. A list row from an older version is only text and never becomes Ans.
- All changes of an entry are applied together. A failed or stopped one changes no list, matrix, variable, Ans or random state.
- Over 999 elements is INVALID DIMENSION, checked before the list is made. Each element counts toward the
  [work limit](numerical-calculus.md#long-calculations). `seq(` and lists over 100 elements run beside the game; ON or Clear stops them.

## Commands

`Fill(value,L1)`, `SortA(L1[,L2…])`, `SortD(…)` and `ClrList L1[,L2…]` answer `Done` and leave Ans alone. Each is a Home entry of
its own; anywhere else it is SYNTAX. All targets change or none. `CalculatorStoreCommands` owns them with the
[matrix commands](matrix-operations.md).

- Sorting puts the first list in order and moves the others along. Unequal sizes are DIMENSION MISMATCH.
- `Fill(` keeps the size. An empty list is INVALID DIMENSION, a missing one UNDEFINED, a target that is no list name SYNTAX.
- `ClrList` empties lists but keeps their names. It skips a name that does not exist.

## Creating and resizing

| Entry | Effect |
|---|---|
| `n→dim(L1)` | Keeps the first n elements, adds zeros. n is a whole number 0–999, checked first. Answers n |
| `n→dim(@NAME)`, `{1,2}→@NAME`, `5→@NAME(1)` | The same; a new name is created. The LIST OPS row `L (list name)` types the mark, drawn as `L` |
| `{1,2}→NEW` | 2–5 plain letters can only be a list, so they create or replace it |
| `{1,2}→A` | LIST FORM: one plain letter always means the variable. Use `→` with `L (list name)` and `A` |
| `Matr►list([A],@NEW)` | Creates missing targets |

## Summaries

- `sum(` and `prod(` take `list,start[,end]`. A start below 1 or a position that is not whole is DOMAIN; start after end, or
  end past the list, is INVALID DIMENSION.
- `mean(`, `median(`, `stdDev(` and `variance(` take a second list saying how often each element counts. `mean(` and `median(` allow
  fractions there; `stdDev(` and `variance(` do not (DOMAIN).
- Frequencies: other size DIMENSION MISMATCH; a negative one STAT, in `median(` DOMAIN; all zero DIVIDE BY 0, in `median(` STAT.
- An empty list is INVALID DIMENSION. `stdDev(` or `variance(` of a single counted element is DOMAIN.
- `stdDev(` is exactly `√(variance(…))`. Version 0.3 cut it to 14 decimals.

## Long answers on Home

A row breaks only between elements, never inside a number. A complex element wider than the row starts its own row and
continues after its middle sign or after `e^(`, so the row visibly goes on. Real elements always fit. A list too tall
for the LCD ends in `...` after the last whole element shown; Ans keeps all of it. `ui/ListAnswerLines.kt` owns the rule.

## Not calculated

`MI-84: LIST FORM` marks forms TI may have: complex lists in any operation, lists as arguments of random functions, in
`nDeriv(`-type calls or `piecewise(`, and `►Rect`/`►Polar` of a list. `Select(` and `SetUpEditor` stay unavailable.

## Reference and known differences

Compared with the ti84calc.com simulator (OS unknown), not with hardware. TI-RG-CE for the forms.

- Seen there: arithmetic, relations, functions, mismatch and position errors, `9→L1(4)` adding a fourth element, `9→L4(1)`, Ans
  after a list. Not seen: the 999 limit, ON or Clear during list work, `variance(` of one element.
- `L4` alone shows `{}` when empty; TI says INVALID DIMENSION. `L1→A` creates list A there.
- For `L1+[A]` Goto points after the operand; TI points at `[A]`.
- STAT errors keep Goto here; TI shows only Quit. `dim(B` with a plain letter is DATA TYPE there, SYNTAX here.
- `Fill(value,count)` made a list in 0.3. It is no TI form and is now SYNTAX.
- Names are typed whole, so typing over `L1` replaces it.
