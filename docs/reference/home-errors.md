# Home errors and recovery

Paths: [source map](../source-map.md). Values and tokens: [typed values](values-and-tokens.md).

## What the user sees

- A failed Home entry opens an error screen over Home: an inverted title, `1:Quit`, `2:Goto`, a rule
  and a short explanation. Nothing is recorded and the entry stays unsent.
- **Quit** (`1`, Enter on 1, Clear, 2nd Quit, or Escape while the calculator is focused) adds one history row with
  the result `Error` and clears the entry. 2nd Entry recalls it. Ans, variables and lists are unchanged.
- **Goto** (`2`, or Down/Up then Enter) records nothing and puts the cursor at the error. Only the
  corrected entry is recorded after resubmitting.
- Every other key is ignored, including view keys, Delete and direct view shortcuts. A one-shot 2nd or
  Alpha is used up; A-LOCK stays on and does not hide 1 and 2.
- The error is session state. It survives closing and reopening the calculator, inventory or world. It
  is never saved: after a game restart Home shows the unsent entry without the error screen.

## Error types

| Title | Reported for |
|---|---|
| `ERROR: SYNTAX` | Text that cannot be read, and any failure without a more specific type |
| `ERROR: DIVIDE BY 0` | `/`, fraction templates, `remainder(n,0)`, zero to a negative power |
| `ERROR: NONREAL ANSWERS` | Real mode, real operands: roots and logs of negatives, negative base to a power without an [odd root](expression-rules.md#powers) |
| `ERROR: DOMAIN` | `ln(0)`, `sin⁻¹(2)`, `tan(π/2)`, invalid `!`, `round(`, `gcd(`, `lcm(`, `remainder(`, `nPr`, `nCr` values, root index 0, `0^i` |
| `ERROR: ARGUMENT` | Wrong argument count, such as `sin(1,2)` |
| `ERROR: DATA TYPE` | Scalar where a list is needed (`5→L1`, `sum(5)`, `max(5)`), list as an element, a list with a matrix, a complex value in a real-only function or ordering, a real value before `►Rect`/`►Polar`, a list or complex value before `►DMS` |
| `ERROR: UNDEFINED` / `INVALID DIMENSION` / `MEMORY` | [Matrix](matrices.md) without a value; wrong size or position of a matrix or [list](list-arithmetic.md), empty list, over 999 elements; over 400 matrix elements |
| `ERROR: DIMENSION MISMATCH` / `SINGULAR MATRIX` | Lists or [matrices](matrix-operations.md) whose sizes do not fit, also in a stat plot at GRAPH, TRACE or ZOOM; no inverse |
| `ERROR: STAT` | Negative or all-zero [frequencies](list-arithmetic.md#summaries) |
| `ERROR: OVERFLOW` | Beyond the engine's range |
| `ERROR: ILLEGAL NEST` / `INCREMENT` / `TOLERANCE NOT MET` | [Numerical calculus](numerical-calculus.md#errors) calls; an equation that needs itself is ILLEGAL NEST |
| `ERROR: BOUND` / `BAD GUESS` / `NO SIGN CHANGE` / `SINGULARITY` / `ITERATIONS` / `INVALID DIMENSION` (bounds) | [Extrema and roots](numerical-solving.md#errors), [CALC](graph-calc.md#numbers) |
| `ERROR: INVALID` | A number outside the window in [CALC](graph-calc.md#asking) |
| `ERROR: BREAK` | ON or Clear stopped a [long calculation](numerical-calculus.md#long-calculations) |
| `MI-84: LIST FORM` / `NOT SUPPORTED` / `TOO SMALL` / `TOO LONG` | **MI-84 limits, not TI errors.** TI may calculate these |

[Complex numbers](complex-numbers.md) owns which entries need a complex mode. No MODE setting is an MI-84 limit.

## Position

- `Entry`: a position in the Home text. Text functions point at their `)`, templates (√, roots, n/d,
  nPr, nCr) just after themselves, `!`, angle marks and `►` conversions at themselves, division and powers after
  the operand. A position
  inside a completed fraction moves to its start; one inside a [piecewise template](piecewise.md) opens its box.
- `YEquation`: the failing text belongs to a Y= function. The screen names it and Goto opens Y= there.
  The Home entry waits unsent.
- `SolverEquation`: the text belongs to E1 or E2. Goto opens the [Numeric Solver](numerical-solving.md) there.
- `StatPlot`: the screen names the plot, Goto opens it and Quit goes Home. The reference offers only Quit.
- `Unknown`: WINDOW/ZOOM values cannot be reopened at a position. The screen says so, the option reads `Goto entry`, and the cursor goes to the end.

## Saved history

The file format is unchanged. Older rows keep their text (`Error: Syntax`, the logarithm range
message) and are never rewritten or reinterpreted. No error row can be pasted or become Ans.

## Not affected

Graph and TABLE points stay undefined, and WINDOW, TABLE setup, Ask X and list cells keep their
existing behavior. Their TI error screens need a separate set. The Numeric Solver and the matrix editor use this error screen;
their Quit leaves the Home entry and history alone.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown) and the official guides
(TI-GSG-CE-570 PDF p.76 Quit/Goto and p.10 off/APD; TI-RG-CE PDF pp.103–107 types). This is not blanket parity:

- For a trailing or unclosed `√(` the simulator puts the cursor at the line start; MI-84 uses the end.
- After Goto the simulator hides earlier history; the guide says the previous screen returns, so MI-84 keeps it.
- The overflow limit is about 1E308, not 1E100. Enter does nothing under A-LOCK.
- `logBASE` with base 0 or 1, and `remainder(` with a negative divisor, are DOMAIN by the guide's
  general definition; they were not captured.
- Fresh `Ans` still reports SYNTAX. The guides do not state an initial value; simulator 0 alone is not enough.
