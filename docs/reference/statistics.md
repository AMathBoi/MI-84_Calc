# Statistics

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

### STAT

STAT opens a three-tab statistics menu.

#### EDIT

The EDIT tab has `1:Edit...`,
`2:SortA(`, `3:SortD(` and `4:ClrList`, which paste the [list commands](list-arithmetic.md#commands) on Home.
SetUpEditor stays visibly unavailable. Edit shows all six lists through
a three-column horizontal viewport, ending at `L4`–`L6`. Rows scroll only through each selected
list's next-empty `_` cell. The original header spacing is retained, and a
small gap separates the gray header divider from the first row; vertical dividers separate the
visible list columns. A full table-row clearance prevents the lowest highlight from reaching the
bottom `Ln(row)=entry` line. Moving Up from a first-row cell selects its list header and loads a
literal such as `L1={2,2,2}` into the bottom entry line. The first Enter on a selected header locks
the bottom line for normal cursor editing; a subsequent Enter replaces the list when the literal is
valid, clears it when the entry is empty, and restores the prior literal on syntax error. Enter from
a normal cell evaluates a real scalar expression and advances one row. The table formats the result
using the active display settings without discarding its full stored precision. Lists contain at
most 999 elements; a full list keeps its final row selected instead of exposing a 1,000th entry.
Complex cell editing remains deferred.

| Item | Behavior |
|---|---|
| `1:Edit...` | Opens the list editor. |
| `2:SortA(` | Sorts one or more lists in ascending order. |
| `3:SortD(` | Sorts one or more lists in descending order. |
| `4:ClrList` | Clears the named lists. |
| `5:SetUpEditor` | Chooses which lists appear in the list editor. |

#### CALC

Every row runs except `Manual-Fit`, which stays dimmed.

| Home entry | Finds |
|---|---|
| `1-Var Stats [list[,frequencies]]` | x̄ Σx Σx² Sx σx n minX Q₁ Med Q₃ maxX |
| `2-Var Stats [Xlist,Ylist[,frequencies]]` | the same up to n, ȳ Σy Σy² Sy σy Σxy, smallest and largest x and y |
| A regression `[Xlist,Ylist[,frequencies][,Yₙ]]` | its coefficients, RegEQ, and all sums and deviations of 2-Var Stats |
| `SinReg [iterations,][Xlist,Ylist[,period][,Yₙ]]` | the same, without frequencies |

| Regression | Model | Also |
|---|---|---|
| `LinReg(ax+b)`, `LinReg(a+bx)` | a line | r², r |
| `Med-Med` | ax+b through three median points | x₁–y₃ |
| `QuadReg`, `CubicReg`, `QuartReg` | polynomials | R² |
| `LnReg`, `ExpReg`, `PwrReg` | a+b·ln(x), a·b^x, a·x^b | r², r of the line through the logarithms |
| `Logistic`, `SinReg` | c/(1+ae^(⁻bx)), a·sin(bx+c)+d | |

- Without lists they use `L1` and `L2`; a regression may name only its Y function. Lists are names, not expressions.
- Each is a whole entry that answers `Done` and leaves Ans. `CalculatorStoreCommands` reads it and
  `StatisticsCalculation` calculates it. The variables, list `RESID` and Y= equation are stored together or not at all.
- A regression leaves y minus the fitted value in `RESID`, in the original y and for every element, also one with frequency 0.
- `DiagnosticOn`, `DiagnosticOff`, `STATWIZARD ON` and `STATWIZARD OFF` are entries too. They change the MODE rows of
  the same name. Diagnostics only shows or hides r², r and R²; the variables always have them.

**Form.** With STAT WIZARDS on (the default) a row opens a form: `List` or `Xlist`/`Ylist`, `FreqList`, `Store RegEQ`,
`Calculate`. SinReg has `Iterations` (3) and `Period`, which takes an expression, instead of `FreqList`. List boxes take `L1`–`L6` or a name typed or chosen in LIST NAMES, the last box a name from Y-VARS or
F4; nothing else enters. A whole name replaces the one in the box. Up, Down and Enter move, Enter on Calculate runs, and a missing
list is selected instead. Clear empties a box, then leaves to the screen before STAT. Boxes keep their text for the
session and are shared by the commands. Goto after an error shows the entry on Home. With the setting off, the row pastes the command.

**Results.** Seven rows under the title, `↓` or `↑` on the edge row when there are more. Up and Down scroll, Enter and
Clear return to Home. An undefined value has an empty row.

**Rules.**

- Sums are exact and each result is rounded once to 34 digits. RegEQ has 14-digit coefficients, as on the reference, so Y= and
  `RegEQ` are slightly less exact than `a` and `b`. Y= equations hold 200 characters, and the selected row pans.
- Frequencies are real and not negative. Sx and Sy are undefined for n≤1 or any fractional frequency.
- Quartiles are medians of the halves, without the middle element of an odd number. With fractional frequencies they are where
  a quarter, half and three quarters of n are passed.
- Constant y has a line, but no r. Work is counted; long lists run in the background and ON/Clear stops them.

**Fits.**

- Polynomials are solved exactly in whole numbers, so years and other offsets cost no digits.
- `Med-Med` orders by x into three equal groups; one element left over goes to the middle and two to the outer groups. Equal x stay
  together where most of them are, or in the outer group.
- `Logistic` starts from the best 6 of 154 curves spread over the data and takes damped Gauss-Newton steps, at most 200 each, until
  a step changes no parameter by more than 1E-13 of it. The best that settles wins; if none does, that is ITERATIONS.
- `SinReg` scans waves from a quarter wave in the data up to two elements a wave, then refines the 1–16 best as above: `iterations`
  is that number. A period picks the ones next to it. a and b are positive and c is from −π to π. RegEQ is in radians in
  either angle mode. Values that slower and slower waves fit better, such as a line, are SINGULAR MATRIX.

| Input | Error |
|---|---|
| Empty list, unknown list, different sizes | INVALID DIMENSION, UNDEFINED, DIMENSION MISMATCH |
| A number, a literal or a calculation instead of a name | DATA TYPE, SYNTAX, SYNTAX |
| Too few or too many lists | ARGUMENT |
| Negative frequency; all zero; one point counted once in two lists | STAT; DIVISION BY ZERO; the same |
| All x equal, or fewer different x than a polynomial has coefficients | DOMAIN |
| x≤0 in LnReg/PwrReg, y≤0 in ExpReg/PwrReg, also at frequency 0; iterations not 1–16; period not above 0 | DOMAIN |
| Med-Med without three groups; Logistic with fewer than 3 different x | STAT |
| SinReg with fewer than 4 elements | INVALID DIMENSION |
| Logistic or SinReg without one best curve; Logistic that does not settle | SINGULAR MATRIX; ITERATIONS |

#### Statistics variables

VARS `8:Statistics...` has XY, Σ, EQ, TEST and PTS. `CalculatorStatisticsVariable` stores each as one sign, so `ⓐ` is
never the letter `A`. They work in every real field and in RCL, and cannot be stored into. RegEQ inserts its text.
The coefficient `e` is not the constant. TEST is dimmed. Each command replaces the whole set, so Q₁ is UNDEFINED after a regression. A change to a
list it used clears the set; other lists do not. Raw values are saved in `mi84_calc_statistics.txt`; without the file they are undefined.

Compared with the ti84calc.com simulator (OS unknown).
There, iterations are steps, and poor waves are results. A RegEQ that does not fit its line is refused with a reason.

#### TESTS

Dimmed rows; inference is excluded. Z and t tests and intervals for one or two samples (`1:Z-Test...` to `4:2-SampTTest...`,
`7:ZInterval...` to `0:2-SampTInt...`) and for proportions (`5`, `6`, `A`, `B`), `C:χ²-Test...`, `D:χ²GOF-Test...`,
`E:2-SampFTest...`, `F:LinRegTTest...`, `G:LinRegTInt...` and `H:ANOVA(`.

