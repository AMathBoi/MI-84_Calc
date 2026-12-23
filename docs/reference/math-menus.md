# Math Menus

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

### MATH

MATH opens five tabs. Selecting a function normally pastes a token or template into the active
expression. The longer MATH and NUM tabs use the shared nine-row scrolling viewport. Numeric
hotkeys select `0`–`9`; displayed `A`–`D` rows use Alpha plus the corresponding physical key.

#### MATH

1. `►Frac`
2. `►Dec`
3. cube
4. cube root
5. nth root
6. `fMin(`
7. `fMax(`
8. `nDeriv(`
9. `fnInt(`
0. `Σ(`
A. `logBASE(`
B. `piecewise(`
C. `Numeric Solver...`

#### NUM

1. `abs(`
2. `round(`
3. `iPart(`
4. `fPart(`
5. `int(`
6. `min(`
7. `max(`
8. `lcm(`
9. `gcd(`
0. `remainder(`
A. `►n/d↔Un/d`
B. `►F↔D`
C. mixed-number template
D. fraction template

#### CMPLX

1. `conj(`
2. `real(`
3. `imag(`
4. `angle(`
5. `abs(`
6. `►Rect`
7. `►Polar`

#### PROB

1. `rand`
2. `nPr`
3. `nCr`
4. factorial `!`
5. `randInt(`
6. `randNorm(`
7. `randBin(`
8. `randIntNoRep(`

#### FRAC

1. fraction template
2. mixed-number template
3. `►F↔D`
4. `►n/d↔Un/d`

The implemented menu follows the approved availability review:

- **MATH**: cube, cube root, nth root, `logBASE(`, `►Frac`, `►Dec`, [`nDeriv(`, `fnInt(`, `Σ(`](calculus-templates.md) (templates),
  [`fMin(`, `fMax(` and the Numeric Solver](numerical-solving.md) are available. [`piecewise(`](piecewise.md) opens a template. Square, cube, and nth roots display as radicals with a small gap before
  the radicand and an overbar that grows with it. Their visual weight is slightly enlarged to match
  a structured fraction. Only an empty indexed-root index has a dotted placeholder; the radicand
  remains unboxed. Right advances from the index to the radicand and then exits the completed
  notation.
- **NUM**: the ten scalar helpers and both shared fraction templates and both conversions are available.
- **CMPLX**: all seven rows are available on Home ([complex numbers](complex-numbers.md)), where a blank line
  starts `►Rect` and `►Polar` with `Ans`. From any other screen those two do nothing and show `[Home only]`.
- **PROB**: `nPr`, `nCr`, and `!` are available ([real scalar functions](real-scalar-functions.md)).
  `nPr` and `nCr` insert infix counting signs displayed with compact lowered operands around an
  enlarged `P` or `C` (dotted placeholders when empty, lowered cursor inside each operand); legacy
  prefix `nPr(n,r)`/`nCr(n,r)` in old files stays readable. `rand` and the four `rand…(` rows are
  [random functions](random-functions.md).
- **FRAC**: the shared fraction and mixed-number templates and both conversions are available. The four
  fraction conversions follow [fraction answers](fractions.md) and, like `►Rect`, work on Home only.

### Where a menu came from

MATH, TEST, ANGLE, VARS, STAT, LIST and F1–F4 remember the screen and open fraction they were opened from.

- A chosen token goes to that entry line at its cursor: Home, Y=, WINDOW, the Numeric Solver, TblStart/ΔTbl, an Ask X
  cell, a list cell or the open fraction box. This is the paste CATALOG uses, so nothing falls back to Home.
- `CatalogNeed.of(token)` says what a token works on and `CatalogOrigin` what an origin takes, for CATALOG and
  these menus alike. A refused row is dimmed, does nothing and leaves the menu open: `[Home only]` for the six
  conversions (`►Rect`, `►Polar`, `►Frac`, `►Dec`, `►F↔D`, `►n/d↔Un/d`, `►DMS`), `[not here]` for the rest (list tokens in a real field, `n/d` in a cell or fraction box, and every
  token from a TABLE value, a list header or a TBLSET choice).
- Menus differ from CATALOG in two 0.3 rules: they still put list text into Y= and WINDOW, and from a screen without
  an entry line (GRAPH, MODE, ZOOM) they continue on Home, except for the conversions.
- Tabs and rows wrap: Left from MATH is FRAC, Up from the first row is the last. On a blank Home line `³` starts with Ans, as `x²` does.
- Clear and Escape go back to the origin with its open fraction. A second menu key or CATALOG keeps the first origin.
- The field's own rules still apply: a token that does not fit its [field](editing-and-lists.md#long-lines-and-limits)
  is not entered. `(-)` negates a whole cell or box entry.
