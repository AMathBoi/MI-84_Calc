# Scalar Entry

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

## Normal layer

### Graph and view keys

| Key | Behavior and use |
|---|---|
| Y= | Opens the editor for `Y1`–`Y9` and `Y0`: [functions](graph-views.md#functions). |
| Window | Opens the existing graph-window editor. Arrows select settings. The first typed character replaces a value; after an arrow, Del or Backspace it is edited in place. `Xres` must evaluate to an exact integer from 1 through 8 before the window can be graphed. |
| Zoom | Opens ZOOM on its first row; Left and Right change to MEMORY and back. Number and Alpha A-G hotkeys select operations. |
| Trace | Opens Graph with a trace cursor. Left/right change X; up/down change active equation. |
| Graph | Opens the existing graph view and plots all used functions. |
| Mode | Opens the existing persistent Mode editor. |

### Editing and navigation keys

| Key | Behavior and use |
|---|---|
| 2nd | Activates or cancels the one-shot 2nd layer. |
| Del | Forward-deletes the token at the editor cursor. |
| Down / Up | Move selections, history, menu rows, settings, equations, or traced functions. |
| Alpha | Activates or cancels the one-shot Alpha layer. |
| X,T,θ,n | Inserts `X`, `T` or `θ` by [graph type](parametric-and-polar.md). |
| Left / Right | Move an edit cursor, option selection, menu tab, trace point, or zoom cursor. |
| Clear | Clears active input or cancels the current operation. Empty Home input hides visible history. |
| sto→ | Inserts `→` after a complete operand, or `Ans→` on a blank Home line, including `1.` and `}`. Follow it with Normal X or Alpha A–Z/θ for a scalar, or `L1`–`L6`/a LIST NAMES entry for a [list](editing-and-lists.md). |
| On | Stops a [long calculation](numerical-calculus.md). It does not switch the calculator on or off. |
| Enter | Submits an expression, confirms a selection, or recalls a selected valid history row. On a blank Home line it runs the last entry again. |

### Direct expression keys

| Keys | Behavior and use |
|---|---|
| `0`–`9` | Insert digits. In an existing menu, physical numeric hotkeys may select items. |
| `+`, `−`, `×`, `÷` | Insert binary operators. Empty Home input begins an `Ans` expression where supported. |
| `^` | Opens a [raised exponent](expression-rules.md#raised-exponents), left with Right; in Classic it inserts `^`. A blank line starts with `Ans`. |
| `.` | Inserts a decimal point. A trailing point completes the number: `1.+5` is 6 and `1.` is 1. |
| `(−)` | Types a [negative sign](#negative-sign) at the cursor. It never subtracts and never changes a finished value. |
| `(` and `)` | Insert grouping parentheses. |
| `,` | Inserts a comma. Variables, functions and `(` may follow it, as in `max(2,A)`. It separates arguments. |
| `x²` | Squares the value before it, or `Ans`: [powers](expression-rules.md#powers). |
| `x⁻¹` | Reciprocal of the value before it, or `Ans`. |
| `sin`, `cos`, `tan`, `log`, `ln` | Insert the named function and an opening parenthesis. |

### Negative sign

- After a complete value the sign multiplies, as in the simulator: `5(−)2` is −10, `8(−)5` is −40, `4x²(−)3` is −48, `2+3(−)4` is −10. MI-84 shows the `*` at once, the simulator after Enter.
- After an operator, `(`, `,` or at the start it is the sign of what follows: `5−(−)2` is 7, `(−)(−)3` is 3, `3EE(−)2` is .03.
- It overwrites the character under the cursor and inserts in [INS mode](editing-and-lists.md#2nd-del-ins), like every key. DEL removes it.
- Every field with the key follows this: Home, Y=, boxes, WINDOW, TBLSET, TABLE, solver, list and matrix cells, forms, CALC. Where typing replaces a selected value, `(−)` starts the new one.
- On the LCD the sign is shorter and higher than a subtraction, in entries and answers, at every size and in both text styles. `NegativeSign` tells them apart from the text when it is drawn; stored, copied and spoken text has the same `-` for both.
- In 0.3 the key changed the sign of the finished value, and `5(−)2` was −52.

### Scalar variables

- `A`–`Z` and `θ` are persistent scalar variables. Every variable defaults to real zero, so there
  is no undefined-variable state.
- Store with `expression→variable`; for example, `5→A` and `i→B`. Real and complex values store
  in every MODE and keep their type ([complex numbers](complex-numbers.md)).
- Scalar values are saved in `config/mi84_calc_scalar_variables.txt` through
  `CalculatorPersistence`.
- X remains the normal graph variable. Its real component continues to be mirrored in the legacy
  `x` line of `mi84_calc_display_memory.txt`; a legacy X is imported when the scalar file has none.
- During graph evaluation, X is the sampled graph coordinate rather than its stored Home value.
  Other real scalar variables are available to equations. A complex result makes that
  graph evaluation undefined.
- Juxtaposed variables use implicit multiplication, such as `2A` and `AX`.

### Implemented nonvisual evaluator foundations

The TEST/LOGIC, ANGLE and MATH menus enter them; [DISTR functions](distributions.md) have their own page.

- Arithmetic is evaluated before `=`, `≠`, `>`, `≥`, `<`, and `≤`. Relations are evaluated before
  `and`; `or` and `xor` share the next precedence level and evaluate left to right. A relation or
  Boolean operation returns numeric `1` or `0`.
- Zero is false and every nonzero real value is true. Complex `=` and `≠` compare both components;
  ordered comparisons and logic report DATA TYPE for complex values.
- Function calls accept comma-separated arguments and reject missing arguments, stray top-level
  commas, and unsupported arities. Brackets [left open](expression-rules.md#brackets-left-open) at the end are closed.
- `and`, `or`, and `xor` move, overwrite, and forward-delete as whole editor tokens.
- `abs(x)` returns an absolute value or complex magnitude. `round(x)` rounds to ten significant
  digits and `round(x,n)` rounds to 0–9 decimal places; both use half-up rounding.
- `iPart(x)` truncates toward zero, `fPart(x)` returns `x-iPart(x)`, and `int(x)` floors.
- `min` and `max` accept exactly two scalar arguments. `gcd` and `lcm` require two nonnegative
  integers no larger than `1E12`. `remainder(a,b)` requires a nonnegative whole-number dividend and
  a positive whole-number divisor.
- [Distributions](distributions.md) and [random numbers](random-functions.md) have their own contracts.

## Normal-layer menus

These buttons open larger menu domains. Some reviewed slices are implemented while the remaining
items are unavailable according to the authoritative statuses in `BUTTON_MATRIX.md`.

