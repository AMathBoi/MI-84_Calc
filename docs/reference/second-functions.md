# Second Functions

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

### Direct 2nd entry functions

The scalar entries—`Ans`, `i`, `π`, `e`, inverse trig, exponential functions, `sqrt(`, and
`EE`—are implemented in Home, Y=, and Window. The evaluator retains linear internal tokens while
approved roots use nonlinear LCD notation; the other rows retain the status recorded in
`BUTTON_MATRIX.md`.

| Physical key | 2nd result | Use |
|---|---|---|
| sin / cos / tan | `sin⁻¹(` / `cos⁻¹(` / `tan⁻¹(` | Inverse trig using Degree or Radian mode. Common 30°/45°/90° families and equivalent radian values use deterministic forward/inverse identities; tangent at odd multiples of 90° reports DOMAIN. Values outside the real domain report DOMAIN in every mode. |
| ^ | `π` | Inserts the pi constant and supports implicit multiplication such as `2π`. |
| x² | `sqrt(` | Inserts a principal square-root function displayed as an adaptive radical. In MathPrint Right at the end leaves the root, so `√16 Right +9` is 13; negative real inputs require `a+bi` or `re^(θi)`. |
| comma | `EE` | Appends to a completed decimal mantissa, such as `1.2EE5`. `(−)` next types the exponent's sign; after its digits it multiplies. Exponents are limited to `-308..308`; overflow reports OVERFLOW, while nonzero underflow reports `MI-84: TOO SMALL` ([Home errors](home-errors.md)). |
| `(` / `)` | `{` / `}` | Opens/closes a [list](list-arithmetic.md) literal. |
| ÷ | `e` | Inserts Euler's constant and supports implicit multiplication. |
| log | `10^(` | `10` with a [raised exponent](expression-rules.md#raised-exponents), left with Right. In Classic the text `10^(`; an omitted bracket is completed. |
| 7 / 8 / 9 | `u` / `v` / `w` | Sequence variables; unavailable. |
| × / − | `[` / `]` | Opens/closes a row of a [matrix](matrices.md) literal. |
| ln | `e^(` | `e` in the same way. |
| 1–6 | `L1`–`L6` | Inserts a built-in list. |
| 0 | CATALOG | Opens the command list with letter jumps and syntax help; partial coverage and paste rules are in [CATALOG](catalog.md). |
| . | `i` | Inserts the imaginary unit on Home, in every MODE, with implicit multiplication such as `2i` ([complex numbers](complex-numbers.md)). |
| (−) | `Ans` | Explicitly inserts the most recent valid raw real or rectangular-complex answer, skipping invalid history rows. |
| Enter | ENTRY | In Home, replaces the active edit line with the newest submitted input. Repeated ENTRY walks backward and stops at the oldest retained input. A different Home command resets the cycle; ENTRY cancels up/down history selection. |

