# Graph Views

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

## Functions

MODE `Function` behavior is described here; see [parametric and polar graphs](parametric-and-polar.md) for the other graph types. Plot size, ΔX, splits: [screens and modes](screens-and-modes.md). Y= has ten functions, `Y₁`–`Y₉` and `Y₀` last. Each is on or off and has a color and a line. A function is
**used** when it is on and not empty: `YEqualsMemory.used()` decides that alone for GRAPH, TRACE, ZoomFit and TABLE. One that is off still
has its value in expressions. With none used GRAPH is empty, ZoomFit leaves the window, TABLE shows X and TRACE a free cursor.

- **Row:** color box, name, `=`, equation. Left from the first character reaches `=`, then the box; Up/Down keep the column.
  A dark `=` means used. Enter on `=` switches a function that is not empty; Enter on the box opens its dialog. Typing on
  either goes to the start of the equation. Any change of an equation, also by RegEQ or a TABLE header, switches it on.
- **Dialog:** Left/Right change the color or line, Enter and Up/Down change rows, OK keeps, CLEAR (button or key) or leaving
  keeps the old look. Colors have the names of [drawings](drawings.md); the purple of `Y₅` is offered only there. Lines are Thick, Thin,
  Dot-thick and Dot-thin; Shade above/below, Path and Animate are shown as not available and refused.
- **Clear** empties the equation and keeps the look; Clear again restores the first look: the colors of 0.3 and Thin, which is
  as thick as before. The reference starts with Thick. Solid lines fill the gaps of steep parts, dotted ones do not.
- **`FnOn `/`FnOff `** are Home entries of their own, in VARS → Y-VARS → On/Off and CATALOG. Alone they switch all functions; numbers
  or expressions after them switch those, 0 is `Y₀`. Other numbers are DOMAIN, lists DATA TYPE; an error switches nothing.
- **Files:** `mi84_calc_y_equals_memory.txt` keeps its nine lines, which older versions read. `mi84_calc_function_settings.txt` adds one line per
  function (name, On/Off, color, line) and `Y0=`. A missing or damaged part takes its default. Old raw `Y0` stays Y×0.
- **In other expressions:** `Y₁(3)` is the value at 3, and an open bracket ends with its equation: [expression rules](expression-rules.md).

## Window

A row with a stacked fraction is as tall as the fraction. Rows move by whole rows so that the selected one is always complete;
`↑` and `↓` mark more rows. Classic shows one line per row.

## 2nd layer

### Graph-related screens

#### 2nd Y=: STAT PLOT

Main items:

1. `1: Stat Plot 1...`
2. `2: Stat Plot 2...`
3. `3: Stat Plot 3...`
4. `4: PlotsOff`
5. `5: PlotsOn`

The implemented main page uses numbered items `1:` through `5:`. Only the number prefix is inverted
by the cursor. Each plot uses two lines: line one shows `1: Stat Plot 1...Off/On`; line two shows its
type-specific fields and mark. Plot1 is blue, Plot2 is red, and Plot3 is black. Each plot is a button
that opens its editor. `4: PlotsOff` and `5: PlotsOn` change all three plots together.

The editor has Plot1/Plot2/Plot3 tabs across the top. Selecting the tab row and pressing left/right
switches plots. The remaining rows persist On/Off, plot type, and type-specific fields. Scatter and
Line use XList, YList, and Mark. Histogram and modified box use XList, Freq, and Mark. Regular box
uses XList and Freq without Mark. Relative frequency uses Data List, Data Axis (`X`/`Y`), and Mark.
All list fields cycle only through existing built-in or named calculator lists. Types are Scatter,
Line, Histogram, box-and-whisker with outliers, box-and-whisker without outliers, and relative
frequency. Marks are open square, plus, dot, and smaller dot. Clear returns to the main page.

Enabled Scatter and Line plots now render paired real X/Y list values in Graph using their fixed
plot color and selected mark; Line also connects consecutive valid pairs. `ZOOM 9:ZoomStat` fits X and Y to the points of
all shown plots with a margin of 10 % and 17 % of their range, as the reference does; without a point the window stays.
Lists of different lengths are DIMENSION MISMATCH when a graph opens; TRACE follows functions only.
Complex or invalid pairs break a line, and segments are clipped to the graph window.
Histogram, both box plots, and relative-frequency graph rendering remain deferred. Their type names
show `[deferred]` on the main STAT PLOT page and in each plot editor so an enabled configuration
cannot be mistaken for a rendered graph type.

#### 2nd Window: TBLSET

Contains:

- `TblStart`
- `ΔTbl`
- `Indpnt: Auto / Ask`
- `Depend: Auto / Ask`

`2nd` + Window opens the implemented view with `TABLE SETUP` at the top. Up/down selects a row;
left/right moves within `TblStart` or `ΔTbl` and chooses `Auto`/`Ask` on the two mode rows. Enter
advances to the next row. The first typed character replaces the value; after an arrow, Del or Backspace it is edited in place.
Leaving an edited row stores its number (`1/3` as `0.33333333333333`), an empty one gets its last value back, and an
error offers Goto. `ΔTbl` may be negative or a fraction; 0 is DOMAIN when TABLE opens with `Indpnt: Auto`.

#### 2nd Zoom: FORMAT

Contains:

- `RectGC / PolarGC`
- `CoordOn / CoordOff`
- `GridOff / GridDot / GridLine`
- `AxesOn / AxesOff`
- `LabelOff / LabelOn`
- `ExprOn / ExprOff`
- optional graph-color and asymptote choices only if supported by MI-84

`2nd` + Zoom opens the implemented persistent `FORMAT` view. Up/down selects a setting and
left/right changes it. [`RectGC` and `PolarGC`](parametric-and-polar.md#rectgc-and-polargc) choose X, Y or R, θ. Coordinate and expression choices control the trace footer/header ([number display](number-display.md));
grid, axes, and label choices directly affect the graph. Graph-color and asymptote rows are omitted
because the renderer does not support them.

Shades and integral regions lie under the functions and plots: [drawings](drawings.md).

#### 2nd Trace: CALC

Seven items that ask on the graph and store what they find: [CALC on the graph](graph-calc.md).

#### 2nd Graph: TABLE

The fixed left column is `X`, or `T` or `θ` in the [other types](parametric-and-polar.md); the used functions are the other columns. Up/down scrolls rows and left/right scrolls among X
and the available Y columns. X's header and unused columns cannot be selected. Up from the first row
of a Y column selects that Y header, where the list-editor-style bottom `Yₙ=` line can clear or
replace the persistent function. Ordinary cells use the same bottom area to show `X=` or `Yₙ=`.
Enter there keeps the change and returns to the first row; leaving TABLE drops it. In Auto mode, scrolling upward in X continues
through negative row offsets instead of treating the X header as selectable.

With independent `Auto`, row X values are `TblStart + row·ΔTbl`; independent `Ask` accepts X
expressions through the bottom entry line. Dependent `Auto` evaluates every visible Y cell, while
dependent `Ask` leaves cells blank until Enter requests the selected cell. Del removes the asked X row. Undefined
values show `ERR`; values still being calculated are blank, here and in the TRACE footer, which is served first.

