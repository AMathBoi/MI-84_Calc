# Apps Programs Vars

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

### APPS

APPS opens a scrollable list of installed applications. MI-84 has no application framework yet, so
the first reviewed design should show `No applications installed` rather than pretend that TI apps
are functional. Application launching, storage, and lifecycle are a separate deferred subsystem.

### PRGM

Outside a program editor, PRGM contains:

- **EXEC**: list and run saved programs.
- **EDIT**: list and edit saved programs.
- **NEW**: `1:Create New`.

Inside a future program editor it changes to command tabs:

- **CTL**: `If`, `Then`, `Else`, `For(`, `While`, `Repeat`, `End`, `Pause`, `Lbl`, `Goto`,
  `Wait`, `IS>(`, `DS<(`, `Menu(`, `prgm`, `Return`, `Stop`, `DelVar`, and graph-style commands.
- **I/O**: `Input`, `Prompt`, `Disp`, `DispGraph`, `DispTable`, `Output(`, `getKey`, and
  `ClrHome`.
- **EXEC**: inserts another program call.
- **COLOR/HUB**: remain unavailable unless those systems are deliberately adopted.

### VARS

VARS opens variable-selection menus and pastes the chosen typed variable into the active editor.

- **VARS** categories: Window, Zoom, GDB, Picture, Image, String, Table, and Statistics.
  - **Window** contains its own `X/Y`, `T/θ`, and `U/V/W` tabs. `X/Y` currently provides
    `1:Xmin`, `2:Xmax`, `3:Xscl`, `4:Ymin`, `5:Ymax`, `6:Yscl`, `7:Xres`, `8:ΔX`,
    `9:ΔY`, `0:XFact`, `A:YFact`, and `B:TraceStep`, in that order. `ΔY`, `XFact`, and
    `YFact` are visible but unavailable until their owning behavior is defined. `T/θ` has `Tmin`, `Tmax`
    and `Tstep`, `θmin`, `θmax` and `θstep`; the `U/V/W` tab is deferred.
  - **Zoom** contains its own `ZX/ZY`, `ZT/Zθ`, and `ZU` tabs. `ZX/ZY` currently provides
    `ZXmin`, `ZXmax`, `ZXscl`, `ZYmin`, `ZYmax`, `ZYscl`, and `ZXres`. It deliberately does
    not include `ZΔX` or `ZTraceStep`. `ZT/Zθ` has the same with a `Z`; `ZU` is deferred.
  - **Statistics** opens the [statistics variables](statistics.md#statistics-variables).
  - GDB, Picture, Image, String and Table remain visible but unavailable.
- **Y-VARS** categories: Function, Parametric, Polar, On/Off, Sequence, and Background.
  Function provides `Y1`–`Y9`, `Y0`; Parametric the [names of the pairs](parametric-and-polar.md#pairs); Polar [`r₁`–`r₆`](parametric-and-polar.md#polar-functions); On/Off provides [`FnOn` and `FnOff`](graph-views.md#functions). The others remain deferred with their graph modes.

Available Window, Zoom, statistics and function variables paste a readable typed token into Home, Y=, or
Window and resolve through their backing memory during evaluation. Clear from a nested category
returns to the parent VARS/Y-VARS menu before closing it.

