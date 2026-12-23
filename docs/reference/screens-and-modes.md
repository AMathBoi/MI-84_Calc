# Split screens and mode choices

[Reference index](../../BUTTON_REFERENCE.md). Contract for the MODE rows `Screen`, `Math Display` and `Graphing Order` and for the mode commands.
Graphs themselves: [functions](graph-views.md), [other types](parametric-and-polar.md), [CALC](graph-calc.md).

## Screen

| Choice | Graph | Beside it |
|---|---|---|
| Full | Whole LCD | Nothing |
| Horizontal | Upper half | Home, Y=, WINDOW, TABLE or the STAT list editor |
| Graph-Table | Left | A table |

Every other screen takes the whole LCD and then returns to the split: MODE, ZOOM, CALC and all menus, CATALOG, TBLSET, FORMAT, STAT PLOT, errors,
forms, templates, the solver and matrices. In Graph-Table so do Home, Y= and WINDOW. Both halves show the same equations, window, table and Home
as Full does, and the same controllers handle their keys.

- **Keys** go to one half. It has dark bars at its sides, or a dark frame around the table, and is the filled half of the small screen in the
  status strip. Only it has a cursor. The screen reader says "in the upper half" and so on.
- **GRAPH, TRACE, CALC and zooms** give the keys to the graph. Y=, WINDOW, `2nd [TABLE]` and QUIT give them to the other half, which shows
  its last screen while the graph has them.
- **Choosing** a screen, as every way into MODE, ends TRACE and a CALC question. Equations, history, Xmin…Yscl and ZoomSto stay.
- A graph in the background shows no mark, except in Graph-Table for the table. While WINDOW holds an impossible value it keeps the last good window.

## Plot area

The plot never changes its size within a mode: the text rows above and below it are always reserved, so a circle after ZSquare stays round in GRAPH, TRACE and CALC.

| Screen | Pixels | ZStandard to ZSquare | ZDecimal | ZInteger around 0 |
|---|---|---|---|---|
| Full | 139×53 | ±26.5×±10 | ±6.9×±2.6 | ±69×±26 |
| Horizontal | 139×25 | ±57.5×±10 | ±6.9×±1.2 | ±69×±12 |
| Graph-Table | 83×53 | ±15.8×±10 | ±4.1×±2.6 | ±41×±26 |

- `ΔX` and `ΔY` are one pixel and follow the area and Xmin…Ymax. Xmin…Ymax are never changed by a mode. TRACE steps by `ΔX`.
- One row above the plot has the equation, shortened with `...`, or a CALC question. Two rows below have T or θ, then X and Y. Horizontal has one row
  below: a pair has T, X and Y there; a polar function has θ at the top right. Numbers lose digits until they fit.
- Horizontal shows three rows of TABLE and the lists, and three of WINDOW with arrows for more. Home keeps the newest whole entries; of one that is too
  tall it shows the answer.

## Table in Graph-Table

- **GRAPH:** the table of TBLSET with X, T or θ and one column, without a selected cell.
- **TRACE and CALC:** the places TRACE goes through, in the color of the function: X and Y, both coordinates of a pair, or θ and r. The marked row is
  the cursor. It moves down through eight rows, then the rows move up. Going back before the first row starts them again there.
- **`2nd [TABLE]`:** the keys of [TABLE](graph-views.md), eight rows. Right goes on to the next column. The full value is below. A number too wide in the notation of MODE
  is shown in another one, or its exponent as `...`. For functions the graph marks the
  selected X on the curve. TRACE then continues at its last place, as long as that is still on the graph.

## Math Display

Stored text is the same in both, so switching never changes an entry, history, equation or template. The choice only says how it is typed and shown.

| | MathPrint (default) | Classic |
|---|---|---|
| Roots, `Σ(`, `fnInt(`, `nDeriv(` | Drawn | One line: `√(25)`, `nDeriv(X^2,X,3)` |
| Fractions | Stacked | One line `1/2`, with brackets where a sum or neighbor needs them |
| MATH and F2 rows with boxes | Open a [template](calculus-templates.md) | Paste the name |
| [`piecewise(`](piecewise.md) | Asks for the pieces | Pastes the name |
| `n/d`, `Un/d` | Boxes | The same boxes on one line |

MODE closes an open template into its line first. A typed `/` is a division in both; answers follow [Answers](fractions.md).

## Graphing Order

It matters for curves that appear slowly, such as `fnInt(` in Y=. `Sequential` finishes one curve before the next, `Simul` lets all grow
together. A quick curve is there at once in both. The table and TRACE do not wait for the curves.

## Commands

`Full` `Horiz` `G-T` `MATHPRINT` `CLASSIC` `Degree` `Radian` `Normal` `Sci` `Eng` `Float` `Fix ` `Real` `a+bi` `re^θi` in [CATALOG](catalog.md) choose the same as
MODE. Each is a Home entry of its own, answered by `Done`; with anything else it is SYNTAX. The answer already has the new mode.

`Fix ` takes a digit or calculation from 0 to 9; others are DOMAIN, nothing is SYNTAX, two numbers are ARGUMENT. `G-T` and `CLASSIC` typed in
letters stay variables: the commands are signs of their own (stored `◰`, `◳`, `◱`) that only show the name.

## Files

`Screen` and `Math Display` are lines in `mi84_calc_graph_types.txt`, which [keeps unknown lines](parametric-and-polar.md#files). The MODE file keeps its nine rows,
so an older version reads and writes them, starts in Full and MathPrint, and leaves the new lines alone.
An older version cannot run the new commands from history and shows their stored signs.

## Owners

`ui/ScreenLayout.kt` owns every area: `ScreenMode`, `GraphLayout`, `TableLayout`. `ScreenSettingsMemory` has the choices, `ModeRow` the rows.
`CalculatorTableGrid` draws all tables, `TraceTableController` fills the one beside TRACE, `ClassicNotation` writes one line, `CalculatorSamples` orders the curves.

## Compared with the simulator (OS unknown)

Compared with the ti84calc.com simulator (OS unknown).

- The LCD has 142×74 pixels under the status strip, there 320×210: fewer digits and rows, ΔX of other sizes, TraceStep = ΔX and not 2ΔX. ZDecimal has 0.1 as
  there, over fewer pixels. The plot is lighter instead of framed.
- ZInteger zooms at once; there Enter chooses the middle.
- Horizontal shows a question at the top right, there above the coordinates.
- The status strip shows the halves and not `MP`/`CL`.
- Classic shows `³√(` and `x√(index,value)`; its fractions keep boxes while typed. There the index stands before the root.
- MODE has other names and Degree before Radian. `Thick`…, sequence, language and clock rows are left out.
