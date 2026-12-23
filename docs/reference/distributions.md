# Probability distributions

[Reference index](../../BUTTON_REFERENCE.md). `2nd [DISTR]` opens DISTR and DRAW. Status is in [the matrix](../../BUTTON_MATRIX.md).

## Functions

| Row | Entry | Gives |
|---|---|---|
| 1 | `normalpdf(x[,μ,σ])` | Height of the normal curve |
| 2 | `normalcdf(lower,upper[,μ,σ])` | Probability between two values |
| 3 | `invNorm(area[,μ,σ[,tail]])` | The value with that area below it; see Tails |
| 4 | `invT(area,df)` | The same for Student t |
| 5, 6 | `tpdf(x,df)`, `tcdf(lower,upper,df)` | Student t |
| 7, 8 | `χ²pdf(x,df)`, `χ²cdf(lower,upper,df)` | Chi-square |
| 9, 0 | `Fpdf(x,dfNumer,dfDenom)`, `Fcdf(lower,upper,dfNumer,dfDenom)` | F |
| A, B | `binompdf(trials,p[,x])`, `binomcdf(trials,p[,x])` | Exactly, or at most, x successes; without x the list for 0 to all trials |
| C | `invBinom(area,trials,p)` | The fewest successes whose probability reaches the area |
| D, E | `poissonpdf(μ,x)`, `poissoncdf(μ,x)` | Exactly, or at most, x events |
| F, G | `geometpdf(p,x)`, `geometcdf(p,x)` | First success on, or by, trial x |

μ is 0 and σ is 1 unless given. DRAW has the four shades: [drawings](drawings.md).

- **Tails.** `LEFT` (the default), `CENTER` and `RIGHT` say where the area lies. CENTER answers the list of both ends. They stand
  only as the fourth argument of `invNorm(`; menus reach them through its form or CATALOG.
- **Limits.** `1EE99` and `-1EE99` stand for no limit, but any number works. Reversed limits give the negative probability. χ² and F
  have no values below 0.
- **Areas 0 and 1** give `-1E99` and `1E99` in `invNorm(` and `invT(`.
- **Lists.** x takes a list in the five densities other than `normalpdf(` and `Fpdf(`, and in `binomcdf(`, `poissoncdf(` and
  `geometcdf(`. df does in `tpdf(` and `χ²pdf(`; μ and p do in the Poisson and geometric functions. Other places are DATA TYPE.
- They work wherever a real value does: Home, Y=, TABLE, WINDOW, the solver, lists and templates.

| Input | Error |
|---|---|
| σ or df not above 0; area or p outside 0–1; trials not a whole number from 1; χ² or F density at 0 with df below 2 | DOMAIN |
| Broken x in a discrete density (in a cumulative one its whole part counts); μ of Poisson not above 0; `invBinom(` area 0 | DOMAIN |
| Missing or extra arguments | ARGUMENT |
| Every count of 999 or more trials | INVALID DIMENSION |
| Trials above 2^53, F degrees of freedom above 1E15 | UNSUPPORTED VALUE |
| An inverse or fraction that does not settle | ITERATIONS |

## Forms

With STAT WIZARDS on (MODE or `STATWIZARD ON`) a row opens a form with the reference's labels and defaults. `Paste` writes the whole call,
defaults included, at the cursor of the line it was opened from. Off, the row writes the name.

- Up, Down and Enter move. On `Tail:` Left and Right choose at once.
- An empty box is selected instead of pasting. Only x of a binomial function may stay empty.
- Clear empties a box; in an empty box it leaves, and the line below is as it was. Each function keeps its boxes for the session.
- The first typed character replaces the value of a box; after an arrow, Del or Backspace it is edited in place.
- A box takes real entries. A DISTR row chosen inside a box writes its name there; a DRAW row opens its own form instead.
- Home lines hold 200 characters. A longer call stays in the form with `Too long to paste.` and all its values.

`WizardForm` is what the renderer, narration and key hints need of this form and of the [STAT CALC form](statistics.md#calc).
`DistributionFormState` has the boxes, `DistributionController` the keys.

## Stored text

Each name is one token, so DEL removes it whole. `Fpdf(` and `Fcdf(` are stored as `⒡pdf(` and `⒡cdf(`, because a plain F could
end a list name before it. The tails are the signs `◧`, `◫` and `◨`. ENTRY, RCL, Y= and history keep that text; older files are unchanged.

## Calculation

`ProbabilityDistributions` owns domains and differences, `IncompleteFunctions` the two special functions behind every family.

- No density is integrated. The incomplete gamma function uses its series or a continued fraction, the incomplete beta function a
  continued fraction. Both give the lower and the upper tail, the smaller one directly.
- Their common factor is taken from the distance to the peak and the Stirling remainder, not from differences of large log gammas,
  so large trials and df keep their digits.
- An interval subtracts the pair of tails that is smaller; limits on both sides of the center add.
- `invNorm(` and `invT(` take Newton steps on logarithmic scales inside a bracket, at most 200, until a step changes the value by less
  than 1E-15 of it. `invBinom(` halves the range of counts.
- Each term is a counted step. Lists of cumulative values run in the background; ON and Clear stop them and nothing changes.

**Accuracy.** Results are rounded to 14 digits. All 69 saved values agree within 1E-12 of their size, with tails to 1E-300, trials to
100,000 and df to 1,000,000. They come from mpmath with 60 digits.
A very narrow interval far from the center loses what the subtraction cancels, and for df far below 1 the larger tail is a little less exact.

## Compared with the simulator (OS unknown)

Compared with the ti84calc.com simulator (OS unknown).

- Its normal probabilities are off by about 6E-9, so `normalcdf(5,1E99)` differs by 0.2 % there. MI-84 gives the right digits.
- `invBinom(1,5,.5)` is 5 here and gave no answer there. Left and Right choose the tail there only with Enter.
- The official guide prints C for both `invBinom(` and `poissonpdf(`. MI-84 has the simulator's letters.
- Not observed there: broken df for χ² and F, a list for μ in `poissoncdf(` or p in `geometcdf(`, empty μ or σ boxes. MI-84 takes the first two
  and asks for the last.
