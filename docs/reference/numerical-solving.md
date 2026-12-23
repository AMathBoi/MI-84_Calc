# Numerical solving: `fMin(`, `fMax(`, `solve(` and the Numeric Solver

Paths: [source map](../source-map.md). Bound variables, BUSY, stopping and work limits are those
of [numerical calculus](numerical-calculus.md); error screens those of [Home errors](home-errors.md).

## Functions

| Function | Arguments | Result |
|---|---|---|
| `fMin(` / `fMax(` | expression, variable, lower, upper [, tolerance] | **Where** a local minimum/maximum is, tolerance `1E-5` |
| `solve(` | expression, variable, guess [, `{lower,upper}`] | Where the expression is 0 near the guess, bounds `{-1E99,1E99}` |

- `fMin(` and `fMax(` are MATH 6 and 7; all three are in CATALOG, `solve(` only there, as on TI. They paste by the
  [normal rules](math-menus.md#where-a-menu-came-from) and store nothing: the variable keeps its value, Ans is the coordinate.
- Guess, bounds and tolerance use the stored variable, so `solve(X²-X-1,X,X)` starts at X. The variable is one letter
  or `θ`. Everything is real.
- `fMin(`/`fMax(` narrow the interval by golden section. They find **a local** extremum, never promised to be the
  lowest or highest point, and within the tolerance: `fMin(X²-4X,X,0,5)` is `2.000001075`, as on the simulator.
- `solve(` looks outward from the guess on both sides for a change of sign, then narrows it. Only a value where the
  expression is 0 or changes sign without a jump is an answer. A pole does not hide a root farther out.

## Numeric Solver (MATH C)

**Equation screen.** `E1:` and `E2:` are the two sides, 31 characters each; an empty side is 0. Up/Down change side,
Enter on E2 or **GRAPH** (labelled `OK`) goes on.

**Value screen.** `E1=E2` above one row per variable in order of appearance, then `bound={-1E99,1E99}`. A letter
used only inside `fnInt(` and the like has no row.

| Key | Effect |
|---|---|
| Typing | Replaces the row; Left, Right, Del and Backspace correct it instead. Expressions are fine |
| Up / Down / Enter | Stores the row and moves; Up from the first row returns to the equation |
| **Alpha Enter** (SOLVE), or GRAPH labelled `SOLVE` | Solves for the variable on this row; its value is the guess |
| The same on `bound` | Alpha Enter does nothing; GRAPH, without a label there, opens the graph |
| Clear | Empties the row. Left empty, it keeps its old value |
| 2nd Quit, or a view or menu key | Stores a valid row and leaves; an invalid one stays as typed until the game closes |

- The answer is stored in the variable. A filled square marks it and `E1-E2`; editing removes the marks. Ans and
  Home are untouched. `E1-E2` shows 0 when only rounding is left; after a failure it is the difference at the guess, unmarked.
- Rows show 14 digits; an unedited row keeps every digit. The rows scroll when they do not fit.
- Changing the equation resets the bounds. Equation and bounds survive a restart in `mi84_calc_numeric_solver.txt`
  (E1, E2, lower, upper); the variables have their own file. No older file is read or changed.
- MATH, CATALOG, RCL, F1–F4 and the fraction box work here as in Y=. Outside the solver Alpha Enter does nothing.
- While solving, the status line shows `BUSY`. **ON** or **Clear** stops with BREAK; 2nd Quit or focused Escape
  returns to the row; closing drops the calculation. None of these stores anything.
- Errors use the Home error screen: Goto opens the side or row to correct, Quit goes Home.

## Errors

| Error | Cause |
|---|---|
| ARGUMENT / SYNTAX | Wrong argument count / the variable is not a letter, or `solve(X)` |
| BOUND | Lower not below upper, or a `solve(` guess outside its bounds |
| BAD GUESS | In the solver a guess outside `bound`; anywhere no real value at the guess or around it |
| NO SIGN CHANGE | Nothing within the bounds crosses 0, such as `X²+4` |
| SINGULARITY | The sign changes only at a pole or jump, such as `tan(X)` in 1…2 |
| ITERATIONS | The search did not settle, such as `1/X` from 1.1 |
| INVALID DIMENSION | Bounds without exactly two values |
| DATA TYPE / NONREAL ANSWERS / DOMAIN | Complex value or bounds that are not a list / nonreal sample in `fMin(` / tolerance 0 or less |
| ILLEGAL NEST | A call inside the expression of the same function, such as `solve(` in `solve(`. Mixes and calls in a guess or bound are fine |
| `MI-84: TOO LONG` | MI-84's work limit, not a TI error |

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown).
Guides: TI-RG-CE PDF pp.39, 80 (syntax), 103–107 (errors); TI-GSG-CE-570 PDF pp.57–58 (solver). Not blanket parity:

| Entry | Simulator | MI-84 |
|---|---|---|
| `solve(1/X,X,1)` | ITERATIONS | SINGULARITY: a sample falls on the pole |
| `solve(1/(X-1),X,3,{0,5})` | NO SIGN CHANGE | SINGULARITY |
| `solve(int(X)-.5,X,3)` | 1 | SINGULARITY: a jump is not a root |
| `solve(X²,X,1)` | NO SIGN CHANGE | 0, met exactly by a sample |
| `solve(ln(X),X,-2)` | NO SIGN CHANGE | BAD GUESS, the guide's description |
| `fMin(X²,X,-1E99,1E99)` | OVERFLOW | A coordinate within the tolerance |

- With several roots MI-84 may choose another one than TI. A root that only touches 0 is found only when a sample meets it.
- TI's Classic mode shows `eqn:0=` and `left-rt=0`. MI-84 has only the `E1=E2` form of TI's MathPrint mode, with
  [calculus](calculus-templates.md) and [piecewise](piecewise.md) templates in both sides.
- Up from the first MATH row reaches row C, as on TI.
- A whole list inside a call is `MI-84: LIST FORM`; an element or `sum(L1)` works. TI's behavior for ON while solving, a letter bound inside the equation and
  `solve(` in E1/E2 was not observed. The rebindable GRAPH shortcut always opens the graph.
- A variable is still dropped after `=` on Home. The solver has separate sides, so it is not affected.
