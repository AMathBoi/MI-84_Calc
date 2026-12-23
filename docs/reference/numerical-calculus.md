# Numerical calculus: `nDeriv(`, `fnInt(`, `Σ(`

Paths: [source map](../source-map.md). Values and tokens: [typed values](values-and-tokens.md).
Errors and recovery: [Home errors](home-errors.md). Extrema and roots: [numerical solving](numerical-solving.md).

## Entry

| Function | Arguments | Result |
|---|---|---|
| `nDeriv(` | expression, variable, value [, step] | Symmetric quotient `(f(v+h)−f(v−h))/2h`, step `0.001` |
| `fnInt(` | expression, variable, lower, upper [, tolerance] | Adaptive integral, tolerance `1E-5` |
| `Σ(` | expression, variable, start, end | Sum over start, start+1, … up to end |

- They are in MATH (8, 9, 0), F2 FUNC (2, 3, 4) and CATALOG, and paste into Home, Y=, WINDOW, table and list
  fields and the fraction box by the [normal rules](math-menus.md#where-a-menu-came-from).
- On Home, in Y=, WINDOW and the solver they open as [templates](calculus-templates.md); typed text means the same.
- The variable is one letter A–Z or `θ`. Anything else is SYNTAX at that argument.
- [Field limits](editing-and-lists.md#long-lines-and-limits) apply where a call is text.

## The bound variable

- Inside the expression the variable means the current value; afterwards the stored one is untouched, also
  after an error or a stop. Value, bounds, step and tolerance are outside and use the stored variable.
- A Y function named inside the expression sees the bound value too: `fnInt(Y₁,X,0,1)`.
- `seq(` uses the same binding since 1.0, so `seq(Y₁,X,1,3)` varies `Y₁`; before, `Y₁` kept the stored X. This
  correction came with the structural step that should have changed no behavior.
- `Σ(` adds complex terms, explicit `i` also in Real mode. `nDeriv(` and `fnInt(` are real only.

## Results

- `nDeriv(` is an estimate, as on TI: `X³` at 2 gives `12.000001`, `abs(X)` at 0 gives 0 and `1/X` at 0 gives
  1000000 although no derivative exists. A smaller step does not always help.
- `fnInt(` aims at 1E-10 and accepts the tolerance as the worst case, absolute up to a result of 1 and relative
  above. It is usually closer to the true value than the simulator (`√(X)` over 0…1 is within 1E-9 of 2/3; the simulator shows 0.666666877).
  Results keep 14 digits. Reversed bounds change the sign.
- `Σ(` counts its terms first, so numbers too large to grow by 1 (`Σ(X,X,1E40,1E40)`) still end. An end rounded
  below its last term, such as `1/3+2`, includes it.
- A narrow peak between samples can be missed, as with any sampling method. No error can detect that.
- Angles follow the mode: `nDeriv(sin(X),X,0)` in Degree is 0.0174532925.

## Errors

| Error | Cause |
|---|---|
| ARGUMENT | Wrong argument count |
| DATA TYPE | Complex expression, value or bound where a real one is needed |
| DOMAIN | Step 0 or complex, or a tolerance of 0 or less |
| INCREMENT | `Σ(` start above end |
| ILLEGAL NEST | In the expression: `fnInt(` in `fnInt(`, `Σ(` in `Σ(`, or a third `nDeriv(` level. Mixed calls and calls in bounds are fine |
| TOLERANCE NOT MET | The integral does not settle, such as `1/X` from 0 to 1. Never answered with a partial value |
| BREAK | Stopped by the user |
| `MI-84: TOO LONG` | MI-84's own work limit, not a TI error |

An error inside the expression points there; the others point at the call's `)`.

## Long calculations

- A Home entry with one of these functions, `fMin(`, `fMax(` or `solve(`, also through a Y function or window variable, runs beside the game. So
  does one whose names stand for more than 2,000 characters.
  After a quarter second the status line says `ON OR CLEAR STOPS` and `BUSY`. Other keys wait; the game, inventory and search work.
- **ON** or **Clear** stops with BREAK, then Quit or Goto. **2nd Quit** or focused Escape returns to the entry
  without an error. Closing the calculator does the same.
- The entry is calculated from the values at Enter. Only a finished answer is stored, and all of it at once: history,
  Ans, variables and lists. A stopped or outdated one changes nothing.
- One limit covers everything an entry reads, however deeply calls are nested: 50,000,000 values on Home, 100,000
  for each graph or table value, 10,000 for a WINDOW or table setup field. A larger graph value is undefined, a field is refused.
- Names that repeat each other (`Y₂=Y₁+Y₁+…`, `Y₃=Y₂+Y₂+…`) may stand for 100,000 characters in one expression. More is
  `TOO LONG` at the name, found before the text is built. Each name read counts toward the limit above.
- Graph and table values fill in while `BUSY` shows; a table cell stays blank until known. ON does nothing there: leaving
  the view stops them. ZoomFit waits for its values: each point is
  read once as finished, pending or undefined, so a value that arrives during the pass is not left out.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown).
Guide: TI-RG-CE PDF pp.39, 58, 82 (syntax), 103–107 (errors). Not blanket parity:

- The default step 0.001 is inferred from simulator results; the guide does not print it. The integration method is MI-84's own.
- BREAK was not observed on the simulator; the guide says ON stops an evaluation. Clear, Escape and Quit are MI-84 additions.
- A whole list inside a call is `MI-84: LIST FORM`; TI says DATA TYPE. An element such as `L1(2)` works.
- `1/X²` from 1 to 1E99 is OVERFLOW on the simulator and 1 here. An `e^(` result too small for the engine is `MI-84: TOO SMALL`; TI uses 0.
- F2 order is MI-84's.
