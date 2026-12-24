# CALC on the graph

[Reference index](../../BUTTON_REFERENCE.md). Use `2nd [CALC]` for graph analysis. Function selection, TRACE and TABLE are described in
[graph views](graph-views.md). Status is in [the matrix](../../BUTTON_MATRIX.md).

## Items

| Item | Asks | Shows | Stores |
|---|---|---|---|
| 1 `value` | `X=` | X, Y | X, Y |
| 2 `zero` | Left Bound? Right Bound? Guess? | Zero | X, Y, Ans = X |
| 3 `minimum` | the same | Minimum | X, Y, Ans = X |
| 4 `maximum` | the same | Maximum | X, Y, Ans = X |
| 5 `intersect` | First curve? Second curve? Guess? | Intersection | X, Y, Ans = X |
| 6 `dy/dx` | a point | `dy/dx=` | X, Y, Ans = slope |
| 7 `∫f(x)dx` | Lower Limit? Upper Limit? | `∫f(x)dx=`, `[lower,upper]`, region | X = upper limit, Y there, Ans = area |

The menu works like the others: number, arrows and Enter, Clear leaves. An item opens the graph. With no function used it
only shows the graph.

## Asking

- The status line names the item. The question is black; the function and the coordinates have the function's color.
- The cursor starts in the middle of the window. Left and Right move it like TRACE, Enter takes the point.
- **Function:** Up and Down change it at the first question only, or at the two curve questions. The second curve starts at the next
  used function. Enter on the first curve again does nothing, so with one function there is no intersection.
- **Typing:** a number, variable or calculation opens `X=`. Clear empties it, and Clear again returns to the cursor. The number must lie
  between Xmin and Xmax, else INVALID; Goto returns to the text.
- A bound is a dashed line with an arrow that points inwards. Reversed bounds are noticed after the guess: BOUND, and Goto
  asks for them again. The limits of the integral may be reversed, which changes the sign.
- CoordOff hides the coordinates while asking, not in the result.

## After the result

Enter removes the name in the status line. Clear shows the plain graph. Left and Right start the free cursor there, Up and Down
trace the other functions at that X. A number asks for a new `value`.

Clear, QUIT, GRAPH, Y=, WINDOW, any other view and closing the calculator end a question or result. So does a change of a used
equation, On/Off, the window or the angle unit from anywhere. A finished region stays.

## Numbers

The methods are those of [`solve(`, `fMin(` and `fMax(`](numerical-solving.md) and [`nDeriv(` and `fnInt(`](numerical-calculus.md). They read
the function, never pixels. The window only limits what can be typed and how far `intersect` looks.

- **zero, intersect:** the crossing nearest to the guess. A zero that only touches the axis is found as an extremum of |f| whose
  value vanishes. An asymptote and a small distance from the axis are none. A pole or a jump is SINGULARITY.
- **minimum, maximum:** a smooth extremum has all its digits. At a bound, or of a constant, the answer is just inside, as
  with `fMin(`. A pole inside the bounds is SINGULARITY, not a very low point.
- **dy/dx** is `nDeriv(` with its step .001, so X³ at 2 gives 12.000001. A finer step is used only where the function
  changes within .001 and two finer steps agree.
- **∫f(x)dx** has the tolerance of `fnInt(`, relative for very small regions.
- `value` and `dy/dx` where the function has no value show an empty `Y=` and store nothing.

| Error | Cause | Goto |
|---|---|---|
| INVALID | Number outside Xmin…Xmax | The text |
| BOUND | Left not below right, or the guess outside | First question |
| NO SIGN CHANGE | No zero or intersection; parallel or identical curves | Guess |
| SINGULARITY | Pole or jump | Guess |
| DIVIDE BY 0, NONREAL ANSWERS, … | The function fails inside the bounds | Its line in Y= |
| TOLERANCE NOT MET, ITERATIONS | Not converged | Last question |
| BREAK | ON or Clear stopped it | Last question |

Every item runs beside the game with counted work. BUSY and `ON OR CLEAR STOPS` show it, other keys wait. QUIT stops it and goes Home,
focused Escape stops it and returns to the question.

**Storing** is one step after the answer. An error, a stop or a stale answer stores nothing, draws nothing and leaves Ans. Ans from
the graph is saved as an extra `number` line in the history file, which older versions skip.

## Region

The region of an integral lies between the curve and the x-axis in the color of the function, under curves and plots. It follows the rules
of [drawings](drawings.md): a second one adds to it; another window, another angle unit and `ClrDraw` erase. As on the reference, so does any
changed, added or switched equation, and a new value of a variable (not X or Y) in one that is used. A change of a list, a matrix or Ans in the function does not.

## Owners

`GraphCalcState` holds the running item beside TRACE's cursor. `GraphCalcController` handles its keys and gives the renderer and
narration their rows. `GraphCalculation` holds the job: it takes the curves by name and their graph type; [pairs and polar functions](parametric-and-polar.md#calc) have
items of their own. `CalculatorDisplayMemory.storeGraphPoint` stores.

## Compared with the simulator (OS unknown)

Compared with the ti84calc.com simulator (OS unknown).

- The cursor starts in the middle of the window; there at the last X.
- Extrema are exact where the simulator shows noise. The maximum of X²−4 on −3…3 is a tie: here the right end, there the left.
- 1/X: `zero` is SINGULARITY, there ITERATIONS; the integral over −1…2 is TOLERANCE NOT MET, there DIVIDE BY 0 (as here over −1…1).
- X after an integral is the limit itself; there the nearest pixel. A point without a value changes nothing; there X is stored.
- BOUND offers Goto; there only Quit. For a guess outside the bounds the guide names BAD GUESS; the simulator and MI-84 say BOUND. A touching zero is found from more guesses. Up on row 1 does not go to row 7.
- Not observed there: stopping an item, a guess without a value, other number formats. [PolarGC](parametric-and-polar.md#rectgc-and-polargc) shows R and θ in every row here.
