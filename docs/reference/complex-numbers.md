# Complex numbers

Contract for scalar complex values, `REAL` / `a+bi` / `re^(θi)` MODE, the CMPLX helpers and the
`►Rect` / `►Polar` conversions. Paths: [source map](../source-map.md). Types: [values and tokens](values-and-tokens.md).

## Types decide the arithmetic

- A value is complex when it has an imaginary part, **even zero**. `i^2` is `-1+0i`, not `-1`, and stays
  complex through Ans, `→`, RCL and a restart. `real(`, `imag(`, `abs(`, `angle(` and comparisons give real values.
- Real operands use the real rules first. Only when they have no real result does the mode matter:
  REAL reports `NONREAL ANSWERS`; `a+bi` and `re^(θi)` continue with complex arithmetic.
- An entry that contains `i`, or a complex Ans or variable, calculates in **every** mode. `2+i` works in REAL,
  but `i+√(-4)` is still NONREAL ANSWERS there, because `√(-4)` has a real operand.
- Real-only functions work beside complex values (`i+5 nCr 2` is `10+i`) and report `DATA TYPE` when they
  receive one, even `5+0i`: trig, inverse trig, hyperbolics, `!`, `nPr`, `nCr`, `°`, `ʳ`, `min(`, `max(`, `gcd(`,
  `lcm(`, `remainder(`, `Un/d`, `and` `or` `xor` `not(`, `<` `>` `≤` `≥`. `sin⁻¹(2)` is DOMAIN in every mode.

## Functions

| Input | Result |
|---|---|
| `+ − × ÷`, whole powers | Each part is exact to 34 digits. `÷` by `0+0i` is DIVIDE BY 0 |
| `^`, roots, `√(`, `ln(`, `log(`, `logBASE(`, `e^(`, `10^(` | Principal value; the angle is in (−π, π] |
| `conj(` `real(` `imag(` `abs(` `angle(` | Real or complex argument. `angle(` uses the MODE angle unit; `angle(0)` is 0 |
| `iPart(` `fPart(` `int(` `round(` | Applied to each part |
| `=` `≠` | Compare both parts exactly; `2+0i=2` is 1 |

- `0` to a complex power, `(0i)^0`, `ln(0i)`, root index 0 and base 1 are DOMAIN; `(0i)^-1` is DIVIDE BY 0.
- Powers of `±1` and `±i` accept any whole exponent. Others stop at 4096 digits (`OVERFLOW`, `MI-84: TOO SMALL`)
  or beyond an exponent of 1E15 (`MI-84: NOT SUPPORTED`), where no correct digit would remain.
- Real roots come first: `³√(-8)` is `-2` in all modes.
- `n/d` divides complex values. Each part of the answer can be a [fraction](fractions.md).

## Showing a result

- REAL and `a+bi` show `a+bi`: a zero real part is left out (`2i`), a zero imaginary part is shown (`+0i`), and
  a part of 1 is `i`. `re^(θi)` shows `r` and `θ` for every complex result: `1e^(3.141592654i)`, `0e^(0i)`.
  `θ` follows the angle unit. Real results look the same in all modes.
- [Number display](number-display.md) formats each part or `r` and `θ` separately.
- A part more than 1E15 times smaller than the other is shown as zero. This is display only: the raw part is
  always kept (`imag(Ans)` finds it), and changing MODE never changes a stored value.
- `►Rect` and `►Polar` choose the form of one complex Home result. They end the entry, do not change MODE, and
  Ans keeps its rectangular value. A real value is DATA TYPE; anything after them, including `→`, is SYNTAX, and Goto
  lands on the `►`. On a blank line they start with `Ans`.
- Reusing a polar row (Up, Enter) inserts its rectangular form, since `e^(θi)` text is read in radians.

## Entry

`MATH → CMPLX` and [CATALOG](catalog.md) insert all seven rows. Both conversions and `i` are for Home:
elsewhere CATALOG refuses them, the two MATH rows are dimmed as `[Home only]`, and the `i` key is ignored.
Both menus ask the same typed [origin rule](math-menus.md#where-a-menu-came-from). The helpers go into the
field MATH was opened from: Y=, WINDOW, TBLSET values, Ask X and list cells and fraction boxes. The final result
there must be real, such as `imag(√(X))` in `a+bi`.

## Tolerance

Values from `^`, roots and logarithms are Doubles. Tests require each part within 1E-14 of `|re|+|im|` against
60-digit references, and the small real parts of `ln(1+1E-9i)` and `√(-1-1E-9i)` within 1E-14 of themselves.
`e^(πi)` therefore holds an imaginary part near 1E-16, shown as `+0i`.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown). Guides: TI-GSG-CE-570 complex-number modes and
TI-RG-CE entries for each function and Type error. This is not blanket parity:

- **DEGREE**: the simulator reports DOMAIN for `ln(-1)`, `log(i)` and complex exponents. The guide says polar
  arguments are always read in radians, so MI-84 calculates them in radians in either unit. Disputed.
- Simulator powers with an odd root are real in every mode. MI-84 has [the same in REAL](expression-rules.md#powers) and keeps the principal value otherwise.
- `i=2` is DATA TYPE on the simulator. The guide allows both types, so MI-84 answers 0.
- A list keeps its real elements plain beside complex ones. [List arithmetic](list-arithmetic.md) is real only:
  complex lists in an operation or a store report `MI-84: LIST FORM`.
- Overflow starts near 1E308 for Double functions, not at 1E100.

Ledger rows covered for scalars, not promoted: `CAT-CONJ-01`, `CAT-REAL-01`, `CAT-IMAG-01`, `CAT-ANGLE-01`,
`CAT-ABS-02`, `CAT-TO-RECT-01`, `CAT-TO-POLAR-01`, `MODE-COMPLEX-01`.
