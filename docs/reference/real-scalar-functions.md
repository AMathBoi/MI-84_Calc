# Real powers, combinatorics, factorial and hyperbolics

Contract for real scalar `^`, `nPr`, `nCr`, `!`, and the six real hyperbolic functions.
Paths: [source map](../source-map.md). Tokens: [values and tokens](values-and-tokens.md).
Discovery: [CATALOG](catalog.md), [Math menus](math-menus.md).

## Real powers (`^`)

- `0^p` for `p > 0` returns `0`.
- `0^-1` (including `0^-1.0`) reports `ERROR: DIVIDE BY 0`.
- `0^0` and `0^p` for any other `p <= 0` (`0^-2`, `0^-.5`, `-0^0`, `(0/5)^(3-3)`) report
  `ERROR: DOMAIN`.
- Unary minus binds looser than `^` (`-2^2 = -4`, `(-2)^2 = 4`); postfix `!` binds tighter
  (`2^3! = 64`). Integer powers of `0`, `1`, and `-1` handle arbitrarily large whole exponents
  without expanding them (`(-1)^1EE13 = 1`).
- `2^3^2 = 512` is right-associative. Signs such as `²` and odd roots of negative numbers: [expression rules](expression-rules.md#powers).

## Permutations and combinations (`nPr`, `nCr`)

- **Domains**: `n` and `r` must be nonnegative whole numbers (`ERROR: DOMAIN` for negatives or
  non-integers). When `r > n`, both return `0` (`3 nCr 5 = 0`, `3 nPr 5 = 0`). `0 nCr 0 = 1`,
  `n nCr 0 = 1`, `n nCr n = 1`, `n nPr 0 = 1`.
- **Exactness and bounds**: results are exact integers via `BigInteger` until the result exceeds
  `MAX_RESULT_DIGITS = 4096` (~`13606` bits, matching the power size cap), where the loop stops
  early with `ERROR: OVERFLOW` (`RESULT_TOO_LARGE`). `n` with over 4096 digits also fails early
  unless `chosen == 0`.
- **Precedence**: infix `nPr` and `nCr` bind looser than `^`, `!`, and unary `-` (`-5 nCr 2` and
  `5 nCr -2` are `DOMAIN`; `5 nCr 2^2 = 5`; `2^3 nCr 2 = 28`; `4! nCr 2 = 276`), tighter than `*`,
  `/`, and implicit multiplication (`2*5 nCr 2*3 = 60`, `10/5 nCr 2 = 1`, `(2)(5) nCr 2 = 20`,
  `5 nCr 2(3) = 30`), and associate left to right (`6 nCr 3 nCr 2 = 190`).
- **Infix entry and legacy storage**: `MATH → PROB` (`2:nPr`, `3:nCr`), `ALPHA F2` (`8:nPr`,
  `9:nCr`) and `CATALOG` insert single-character infix tokens `ℙ` (`nPr`) and `ℂ` (`nCr`).
  On a blank/operator position, the cursor sits in the left operand box (`□C□`); overwrite mode
  completes the left number rather than erasing the sign (only the other counting sign replaces it).
  Linear LCD contexts without structured notation render `ℙ`/`ℂ` as `nPr`/`nCr`.
- Legacy prefix `nPr(n,r)` and `nCr(n,r)` stay readable in old files/history, never offered for
  new entry and never rewritten on save.

## Factorial (`!`)

- **Domain**: whole numbers and half-integers from `-0.5` upward (`2*x` is an integer `>= -1`).
  Negative integers (`(-1)!`), half-integers below `-0.5` (`(-1.5)!`), and non-half fractions
  (`.25!`, `-.25!`) report `ERROR: DOMAIN`.
- **Values and bounds**: whole numbers `0..1000` return exact integers. Half-integers
  `-0.5..999.5` compute `(m - 1/2)! = (1·3·...·(2m-1))·√π / 2^m` with a 60-digit `√π` constant,
  rounded once to the engine's 34-digit `MathContext`. Inputs above `1000` (`1000.5!`, `1001!`)
  report `ERROR: OVERFLOW`.
- On a blank Home line with a prior answer, `MATH → PROB → 4:!` (or `ALPHA F2 → 0:!` / `CATALOG`)
  prepends `Ans!`.

## Real hyperbolic functions

- Six real functions entered via `CATALOG` (at TI alphabetical order): `sinh(`, `cosh(`, `tanh(`,
  `sinh⁻¹(`, `cosh⁻¹(`, `tanh⁻¹(`.
- **Angle mode**: `RADIAN`/`DEGREE` never affects any hyperbolic function.
- **Domains**: `sinh`, `cosh`, `tanh`, `sinh⁻¹` accept all real numbers; `cosh⁻¹(x)` requires
  `x >= 1`; `tanh⁻¹(x)` requires `-1 < x < 1`. Domain failures report `ERROR: DOMAIN` in both
  `REAL` and `a+bi` modes.
- **Stability and tolerance**: `sinh`/`cosh`/`tanh` use JDK `Math`; `sinh⁻¹`/`cosh⁻¹`/`tanh⁻¹`
  use `ln1p` forms and exact `BigDecimal` offsets (`x - 1`, `1 - |x|`) plus asymptotic
  `ln(|x|) + ln(2)` for `|x| > 1e8` to prevent cancellation near `0`/`±1` and squaring overflow
  up to `1E300`. Verified against 80-digit decimal references within `1E-14` relative error.
  `sinh`/`cosh` overflow around `|x| > 710` (`ERROR: OVERFLOW`); `tanh(±1000) = ±1`.

## Scope and deferred overloads

- **Complex operands** report `DATA TYPE` here; powers and mixtures are in [complex numbers](complex-numbers.md).
- Calculus, solver, piecewise and random numbers have their own references, as have the [list forms](list-arithmetic.md) of these functions.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown). Guides: TI-RG-CE PDF pp.29–30, 56–57, 94, 97; EOS precedence
table.

- TI overflows at `1E100` (`70!`, `sinh(231)`); MI-84 preserves its existing engine range (`1000!`,
  `sinh(711)`, 4096-digit cap).
- TI MathPrint nests chained `2^3^2`; MI-84 keeps its linear right-associative reading (`512`).
