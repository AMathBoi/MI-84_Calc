# Fraction answers

R1D1 contract for fraction results, `►Frac` / `►Dec` / `►F↔D` / `►n/d↔Un/d`, and MODE **Fraction Type** and
**Answers**. Template entry: [Alpha functions](alpha-functions.md). Paths: [source map](../source-map.md).

## A fraction is only a way to show a value

Ans, `→` stores, list cells and RCL keep the engine's own value ([number display](number-display.md)). The shown
fraction is never read back. History rows store the shown text beside the raw value, in the existing file format:
`7/2`, `3_1/2`, `7/2+5/3i`, `{1/2 2}`. Older rows stay as they are.

## Which fraction

- At most 6 digits above and 4 below the bar. A mixed number has at most 3 digits before it (`999 1/2`).
- A conversion takes the first continued-fraction convergent within those limits that differs from the value by
  **less than one unit of its 11th significant digit**. `.33333333333` is `1/3`; `.3333333333` stays decimal.
- Auto uses the exact fraction of the entry. For functions it accepts a match within one unit of the
  14th digit, which covers Double rounding only: `√(4/9)` is `2/3`, `1/2*π` stays decimal.
- A value without such a fraction (`π`, `1/10000`, `1E50`) is shown as a decimal, without an error. Whole values
  use the number format (`4/2` is `2.00E0` in Sci 2); fractions ignore Sci, Eng and Fix.

## MODE

| Setting | Effect |
|---|---|
| Fraction Type `n/d`, `Un/d` | `7/2` or `3 1/2`. Too large for a mixed number: decimal |
| Answers `Auto` | A fraction if the entry holds an `n/d` or `Un/d` template, or an Ans shown as a fraction |
| Answers `Dec` | Decimals, except after a fraction conversion |

A decimal point, `EE`, or an Ans that was shown as a decimal makes an Auto answer decimal. An ordinary `/` does not:
`1/2` alone is `0.5`, while template `1/2` plus `1/3` is `5/6`.

## Conversions

They end a Home entry, change no value or MODE, and start with `Ans` on a blank line. Anything after them, including
`→`, is SYNTAX with Goto on the `►`. They accept real, complex and list results, also in Dec.

| Conversion | Shows |
|---|---|
| `►Frac` | A fraction in the Fraction Type form |
| `►Dec` | Decimals |
| `►F↔D` | Decimals if the entry would be a fraction in Auto, otherwise a fraction |
| `►n/d↔Un/d` | The other form. Without a mixed form (below 1 or over 999) it stays `n/d` |

Only a bare `Ans` has a form of its own, so repeating a toggle alternates. Every other value counts as being in the
MODE form: `3 1/2►n/d↔Un/d` stays `3 1/2` in `n/d` mode, as on the reference.

- **Complex**: each part is converted alone and is always `n/d` (`1.414213562+1/2i`). `re^(θi)` stays decimal.
- **Lists**: each element is converted. List cells and TABLE always show decimals.
- **Where**: Home only, from MATH, NUM, FRAC, F1 or [CATALOG](catalog.md). Elsewhere all of them refuse without
  changing text, cursor or an open box ([origin rule](math-menus.md#where-a-menu-came-from)).

## Mixed templates

`Un/d` needs whole numbers; only the first may be negative. Anything else is SYNTAX and a zero denominator is
DIVIDE BY 0. `n/d` still accepts any real or complex values.

Up and Enter reuse a shown fraction as a template. A copy that does not fit its [line](editing-and-lists.md#long-lines-and-limits) is not inserted.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown). Guides:
TI-GSG-CE-570 printed 16–25 and TI-RG-CE entries.

- `1/2` template `+1/3` is `0.8333333333` on the simulator, which treats an inexact `/` as a decimal. The guide says
  "in fraction form, if possible", so MI-84 answers `5/6`.
- The guide limits each part of `Un/d` to 3 digits. The simulator shows `1 1/1001`, and MI-84 follows it.
- The simulator remembers that a **variable** holds a fraction or decimal. MI-84 stores only the value: `A` alone is
  decimal, and `A+1/2` can be a fraction although `A` was typed as `.25`.
- The guide says Answers also affects list, table and sequence values. MI-84's list cells and TABLE stay decimal.
- The simulator accepts conversions inside Y=. MI-84 keeps them on Home.
- The guide says a fractional `U` may be converted; the simulator and MI-84 report SYNTAX.
- TI writes `◄►`; MI-84 uses the bundled `↔`.

Ledger rows covered for scalars, not promoted: `CAT-TO-FRAC-01`, `CAT-TO-DEC-01`, `CAT-FRAC-DEC-TOGGLE-01`,
`CAT-TO-N-D-UN-D-01`, `CAT-N-OVER-D-01`, `CAT-UN-OVER-D-01`, `MODE-FRACTION-TYPE-01`, `MODE-ANSWERS-01` (Home only),
`MENU-MATH-FRAC-01`, `MENU-FRAC-SHORTCUT-01`, `FLOW-KEY-ND-TEMPLATE-01`.
