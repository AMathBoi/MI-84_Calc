# Drawings on the graph

[Reference index](../../BUTTON_REFERENCE.md). The drawings are the distribution shades and the
regions of [CALC `∫f(x)dx`](graph-calc.md#region), which follow the same rules for erasing and have no rows here. Status is in [the matrix](../../BUTTON_MATRIX.md).

## Commands

| `2nd [DISTR]` DRAW row | Entry |
|---|---|
| 1 | `ShadeNorm(lower,upper[,μ,σ[,color]])` |
| 2 | `Shade_t(lower,upper,df[,color])` |
| 3 | `Shadeχ²(lower,upper,df[,color])` |
| 4 | `ShadeF(lower,upper,dfNumer,dfDenom[,color])` |

`ClrDraw` erases every drawing and answers `Done` on Home. It is in CATALOG. The DRAW menu of `2nd [PRGM]`, whose first
row it is, does not exist yet, and neither do the other DRAW commands.

- Each is a Home entry of its own; inside a calculation it is SYNTAX. A finished shade answers `Done` and opens the graph.
- **Color** is a number from 10: BLUE (the default), RED, BLACK, MAGENTA, GREEN, ORANGE, BROWN, NAVY, LTBLUE, YELLOW, WHITE,
  LTGRAY, MEDGRAY, GRAY, DARKGRAY (24). Color names from VARS are not available.
- **Form.** With STAT WIZARDS on, a row opens the [DISTR form](distributions.md#forms) with a Color row (Left and Right go round) and
  `Draw`, which runs the command and records it on Home. A command over 200 characters stays in the form with
  `Too long for Home.` Off, the row writes the name. The form opens from any screen and leaves its entry line alone.

| Input | Error |
|---|---|
| Missing or extra arguments | ARGUMENT |
| σ or df not above 0; a color that is not a whole number from 10 to 24 | DOMAIN |
| A list or complex number | DATA TYPE |

A failed or stopped command changes nothing.

## What is shown

The density curve and the region between the limits, down to the x-axis. Under the graph stand `Area=`, `df=` for t and χ², `low=`
and `up=`, each with at most 7 characters.

- **The area is the cumulative function's**, never a count of pixels. Reversed limits give it a minus sign and shade the same region.
- **The window never changes.** In the standard window a normal curve is almost flat: set WINDOW first, for example X −3 to 3 and
  Y −.1 to .5. A region outside the window has no fill, and one narrower than a pixel is one column wide.
- A second shade adds to the first, and the rows are those of the newest. GRAPH and TRACE remove the rows; the [plot](screens-and-modes.md#plot-area) keeps its size.
- Another window (WINDOW, ZOOM or a variable in it) or angle unit erases the drawings when the graph opens. Y= and plots do not, but the
  [region of an integral](graph-calc.md#region) needs its functions unchanged.
- Drawings last for the session and are not saved. The newest 40 are kept.
- With a window that is no window, the graph says so and nothing is drawn.

## Owners

`CalculatorDrawings` holds the shades and what they were made for. `CalculatorStoreCommands` makes the shades, `GraphCalcController` the regions,
`DrawingController` adds, erases and opens the graph, and `CalculatorGraphRenderer` only reads them. The curves are
expressions for the background samples (`CalculatorSamples`), each value with its own step limit.

## Compared with the simulator (OS unknown)

Compared with the ti84calc.com simulator (OS unknown).

- Whether functions lie over or under its fill was not visible, because both were blue. Here functions and plots lie on top; one in the
  color of the fill still disappears in it.
- Its form shows the defaults again each time. Here it keeps its values, like the DISTR forms.
- Not observed there: drawings after power-off, colors other than 10 and 11, Left and Right on Color, FORMAT and plot changes. The
  color names and numbers are TI's.
