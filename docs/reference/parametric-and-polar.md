# Graph types, parametric and polar graphs

[Reference index](../../BUTTON_REFERENCE.md). Functions are in [graph views](graph-views.md), the other CALC items in
[CALC on the graph](graph-calc.md). Sequence graphs are excluded.

## Graph type

MODE → `Graph Type`: Function, Parametric, Polar, Seq. Seq is dimmed and Left/Right do not reach it. The commands `Func`, `Param` and
`Polar` in CATALOG do the same as a Home entry of their own, answered by `Done`.

- Each type keeps its own equations, On/Off, looks and parameter range. Xmin…Yscl are shared.
- Y=, WINDOW, GRAPH, TRACE, ZOOM, TABLE, CALC, F4 YVAR and `X,T,θ,n` follow the type. A change ends TRACE, a CALC question or result and
  drawings, and Y= and WINDOW start on their first row. Stat plots draw in all types.
- `GraphType` alone says which equations a type has, over which variable, in which range and how many rows make a curve.
  `YEqualsMemory.used()` says which of its curves are drawn.

## Pairs

Six pairs `X₁ᴛ`,`Y₁ᴛ` to `X₆ᴛ`,`Y₆ᴛ` over `T`. A pair is **used** when it is on and both rows are filled; half a pair is nowhere.

- **Y=:** one color box, before the X row. Both `=` are dark for a used pair, and Enter on either switches the pair. Up/Down in the box
  column go from pair to pair. Blue, red, black, magenta, green, orange; Thin, like functions. The other rules are those of functions.
- **`FnOn `/`FnOff `** take the numbers 1–6 for pairs; others are DOMAIN.
- **Names** are single tokens in every expression, in all types, and use the stored `T`. They are in VARS → Y-VARS → Parametric, in F4 and for
  RCL. An empty one is SYNTAX and a circular one ILLEGAL NEST; `X₁ᴛ(3)` is [its value at 3](expression-rules.md#an-equation-with-an-argument). `X₁ᴛ` is never `X`, `X*1` or `T`. A RegEQ cannot go into a pair.
- `X,T,θ,n` types `T` here; `X` is `ALPHA STO→`. On a keyboard T and X type themselves.

## Polar functions

Six functions `r₁` to `r₆` of `θ`, in the angle unit of MODE. The point is x = r cos θ, y = r sin θ, so a negative r lies on the other side. One is **used** when it
is on and filled. What this page says of T and pairs holds for θ and these, except:

- **Y=** has one row and one box each, in the same six colors. `FnOn `/`FnOff ` take 1–6. `X,T,θ,n` types `θ`.
- **Names** `r₁`…`r₆` use the stored `θ`. They are neither the variable `R` nor the `r` of a regression. VARS → Y-VARS → Polar, F4, RCL.
- **WINDOW** has `θmin`, `θmax`, `θstep` with the starting values and errors of T. VARS has them and `Zθmin`….
- **TABLE** has `θ` and one column of r for each function.
- **CALC** has 1 `value`, 2 `dy/dx` and 3 `dr/dθ`, the slope of r per unit of θ. A cusp, like that of 2+2cos(θ) at π, is DIVIDE BY 0 for `dy/dx`. Every result
  stores R, θ, X and Y.

## RectGC and PolarGC

[FORMAT](graph-views.md#2nd-zoom-format), or `RectGC` and `PolarGC` as Home entries of their own, choose the coordinates of TRACE, the free cursor and CALC. The graph stays.

| Type | RectGC | PolarGC |
|---|---|---|
| Function, free cursor | `X=` `Y=` | `R=` `θ=` of the point |
| Parametric | `T=`, `X=` `Y=` | `T=`, `R=` `θ=` of the point |
| Polar | `θ=`, `X=` `Y=` | `R=` `θ=` of the function: r with its sign and the θ traced |

Of a point, R is never negative and −π < θ ≤ π, or −180 < θ ≤ 180; the origin is 0, 0. A coordinate below 10⁻¹² of the window counts as 0, so that rounding
does not turn the angle. With PolarGC a CALC result stores R and θ beside X and Y in every type.

## Range

WINDOW starts with `Tmin`, `Tmax`, `Tstep`; `Xres`, `ΔX` and `TraceStep` are not used. The start is 0, 6.283185307, 0.13089969389957. ZStandard sets
that, or 0, 360, 7.5 in Degree; MODE alone does not. VARS has `Tmin`… and, from ZoomSto, `ZTmin`… to read. Storing into them is not possible.

The curve has a point at Tmin and after every Tstep up to Tmax, which counts as reached within a millionth of a step. A step that misses Tmax stops before it.
Tmin above Tmax needs a negative step. Tmin = Tmax is one point.

| Range | At GRAPH, TRACE, ZOOM and CALC |
|---|---|
| Tstep 0 | DOMAIN |
| Wrong sign, or more than 5000 steps | WINDOW RANGE |
| A row that is no number | WINDOW RANGE |

Goto opens WINDOW on that row.

## Curve

Neighboring points are connected and cut at the edge of the window. A point with an undefined coordinate leaves a gap. Dots keep their distance along
the curve, whatever the step. Up to 200 quick steps are calculated at once; slow equations and longer ranges beside the game, and the curve
grows as they arrive.

- **ZoomFit** fits both axes: Y exactly, X together with 0. It waits for slow pairs.
- **ZoomSto/ZoomRcl** keep T with the window, ZPrevious does not. The other zooms leave T alone.

## TRACE and TABLE

- TRACE shows both equations above, `T=` and then `X=`, `Y=` below ([one row in Horizontal](screens-and-modes.md#plot-area)), all in the number format of [MODE](number-display.md). It starts at Tmin. Left and Right go by
  Tstep and stop at the ends, Up and Down change the pair at the same T. Outside the window the numbers stay and the mark is not drawn.
  An undefined value is empty.
- TABLE has `T` and two columns for each used pair. A header edits its own row. TblStart and ΔTbl are those of functions. Undefined is `ERR`.

## CALC

| Item | Shows | Ans |
|---|---|---|
| 1 `value` | T, X, Y | Unchanged |
| 2 `dy/dx` | `dy/dx=` | dy/dt ÷ dx/dt |
| 3 `dy/dt` | `dy/dt=` | Slope of Y |
| 4 `dx/dt` | `dx/dt=` | Slope of X |

Asking works as for functions, with `T=` for a typed number between Tmin and Tmax, else INVALID. Each result stores T, X and Y. The slopes have the
step of `nDeriv(`; one that only consists of rounding is 0. `dy/dx` where dx/dt is 0 is DIVIDE BY 0. Without both coordinates the missing one is empty and
nothing is stored. After a result Left and Right go on along the curve.

## Files

`mi84_calc_graph_types.txt`, one `name<tab>value` per line: `Type`, the equations, `X₁ᴛ look`, `Tmin`…, `ZTmin`…, and the same for `r₁` and θ. It is written at the first change.
Unknown lines stay, unreadable ones take their default. The MODE, Y= and WINDOW files keep the lines that every version reads. Older versions never open the
new file; they start in Function with everything they know, and nothing of the pairs or polar functions is lost.
PolarGC is a word in the FORMAT file that always had RectGC; a version without it shows RectGC and writes that when FORMAT changes there.

## Compared with the simulator (OS unknown)

Compared with the ti84calc.com simulator (OS unknown).

- Lines start Thin; there Thick. Steps beyond 5000 are refused here; not tried there.
- A bad Tstep is an error at the graph with Goto; there 0 is refused while typing and a wrong sign offers only Quit. The guide names WINDOW RANGE.
- TRACE does not store T and takes no typed T, as in FUNCTION; there both. CALC stores it.
- After a typed T that is no step, the arrows go to the next step; there they add Tstep.
- With PolarGC, `dy/dx`, `zero` and the integral of a function keep X and Y there; here every CALC row has R and θ.
- TRACE and the free cursor store R, θ, X and Y there and nothing here.
- `5→Tmin` works there. F4 in this mode was not compared.
