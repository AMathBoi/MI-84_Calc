# Editing And Lists

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

### Editing, system, and data menus

#### Long lines and limits

What is typed is what is calculated. A key, paste, recall or menu row that does not fit is refused whole; the text stays as it is.

| Field | Characters |
|---|---|
| Home, Y=, TABLE and list headers, every box of a fraction, template or form | 200 |
| Solver sides and values, matrix and list cells, Ask X, X on the graph | 31 |
| WINDOW and TBLSET values | 16 |
| Matrix size | 2 digits |

A calculus or piecewise template counts as one. A finished fraction must fit its line, so its boxes stop earlier
in an almost full one. The status strip then shows, inverted until the next key and narrated: `FULL: NOTHING ADDED`; `NOT POSSIBLE HERE`
for a key the line does not take at the cursor; `A BOX IS EMPTY` for Enter in an unfinished fraction; `UNFINISHED n/d REMOVED` where
leaving a screen gave one up. A finished fraction goes into its line on every way out. RCL, CATALOG and DISTR forms give their own reason.

- **MathPrint** keeps one line, with `◄` and `►` where it goes on. It moves only when the cursor reaches an edge, and shows whole letters.
- **Classic** wraps at the last column, also in history. An entry taller than the LCD shows the lines around the cursor and small arrows.
- 2nd Left and 2nd Right go to the start and the end of a line or box.
- On a selected history input Left and Right scroll (MI-84's own; the simulator only cuts it). Enter copies all of it.
- Versions before this one keep long history rows. They cut the unfinished Home line and Y= equations at 31, and save that.

#### 2nd Mode: QUIT

Returns to Home from any view and clears transient selection/navigation state. This is complete.

#### 2nd Del: INS

Toggles insert versus overwrite editing. Insert mode adds before the cursor; overwrite mode replaces
the token under the cursor in Home, Y=, Window, and TABLE SETUP value rows. The mode is transient,
starts in overwrite, and persists while moving between supported editors. Insert mode uses the
reviewed blinking underscore cursor while preserving the token beneath it.

#### Backspace (computer keyboard)

`Backspace` is a dedicated backward-edit command (`CalculatorCommand.Backspace`), distinct from the
physical forward `Del` key and not a claim about a TI-84 hardware key. Forward `Del` continues to
delete the token at the cursor, while `Backspace` deletes one atomic token immediately before the
cursor and moves the cursor left across it:

- **Home**: deletes the token before the cursor (`frac(...)`, `mixed(...)`, `sin(`, `sin⁻¹(`,
  `sqrt(`, `10^(`, `e^(`, `Ans`, `EE`, `->`, `and`/`or`/`xor`, named variables `Y₁`–`Y₀`/`Xmin`/etc.,
  `L1`–`L6`, `@NAME` lists, or one character). No-op at cursor 0 or while browsing history.
- **Y=, Window, TBLSET**: token-aware deletion before the cursor in editable expression/value rows;
  no-op at cursor 0 or on TBLSET Auto/Ask option rows.
- **TABLE**: token-aware deletion before the cursor in locked Y-header editing and Ask X entry;
  no-op on unlocked headers, Auto X cells, and Y value cells.
- **STAT→Edit**: drops the last letter in named-list creation, deletes before cursor in locked
  header literals, and performs token-aware deletion at the end of cell entry; no-op on unlocked
  headers or empty buffers.
- **Raised exponent**: from behind it goes in; at the start of the box it takes the box away and leaves the text.
- **Structured fraction template (`n/d`, `Un/d`)**: token-aware deletion before the cursor within
  the active field only; stops at cursor 0 without crossing fields or mutating the backing editor.
- **Non-editable views/overlays** (Mode, Format, Zoom, Zoom Factors, Graph, STAT PLOT, compact
  menus, F1–F4 overlays): no-op; never mutates any hidden editor. Preserves `A-LOCK` and modifiers.

#### 2nd Alpha: A-LOCK

Enables persistent Alpha input until Alpha is pressed again. The gray header begins with `A-LOCK`
while it is active. Non-modifier Alpha commands and placeholders do not consume the lock. Pressing
2nd temporarily selects one 2nd command, then returns to A-LOCK. Compact-menu navigation, numeric
hotkeys, and direct view exits remain physical controls while locked.

#### 2nd X,T,θ,n: LINK

- **SEND**: choose typed variables to transmit.
- **RECEIVE**: wait for and accept a transfer.

This remains deferred until MI-84 has a defined local or remote transfer mechanism.

#### 2nd Stat: LIST

The reviewed LIST compact menu uses `NAMES`, `OPS`, and `MATH` tabs. NAMES exposes active built-in
`L1`–`L6` insertion; OPS supports correlated multi-list SortA/SortD, dim, Fill, compact and calculator-style seq forms, cumSum, ΔList, and augment, while MATH supports min, max, mean, median,
sum, prod, stdDev, and variance. Sort, Fill and the matrix conversions are
[commands](list-arithmetic.md#commands) that answer `Done`. User-defined list names created in STAT→Edit
appear after the built-ins as dynamic NAMES rows. Select remains deferred with interactive
statistics/plots. Commands chosen while STAT Edit is open go to Home.

LIST function entries are whole forward-editor tokens and use the standard omitted-final-parenthesis
completion: for example, `min(L1` submits as `min(L1)`.

`seq(expression,variable,start,end[,step])` substitutes only complete scalar-variable tokens.
Function names, `Ans`, `EE`, graph-variable tokens, built-in lists, and user-named list references
remain intact even when their stored spelling contains the chosen variable letter.

When a list-table header is selected, `2nd` + Del opens a temporary `_` header immediately to its
left. Alpha keys supply an uppercase name of up to five characters; Enter creates the persistent
empty list. Clear cancels the temporary tab. The named list then behaves like a built-in list in the
editor, LIST NAMES menu, and exact Home evaluation. Named-list references are distinct from Alpha
scalars: a list named `A` is stored as a dedicated list token and rendered in Home with an `L`
prefix beside its name (`LA`), while Alpha `A` remains the scalar variable. LIST NAMES always shows
user-defined lists after `L1`–`L6`.

An exact built-in list reference submitted in Home displays as compact space-separated braces, such
as `L1` → `{8 6}`. A literal entered with `2nd` + `(` / `)` evaluates scalar elements in the same
form, for example `{2+2,3*2}` → `{4 6}`. STAT→Edit cells accept real scalar expressions such as
`sin(`, constants, variables, and arithmetic; only the formatted cell text is rounded, while the
evaluated value retains full internal precision.

`→` stores a list result in `L1`–`L6` or a named list, which is [created if missing](list-arithmetic.md#creating-and-resizing), for example `{1,2,3}→L1`, `L1→L2` or
`cumSum(L1)→L6`. Close the brace first; the reference simulator also accepts `{1,2→L3`. Reopening STAT→Edit reloads the
selected header, so a list stored from Home is shown and an unfinished header edit is discarded.
`rand(5)→L1` and the other counted [random functions](random-functions.md) give lists too.
Arithmetic (`L1*2+1`), elements (`L1(2)`, `9→L1(4)`), list Ans and unsupported forms: [list arithmetic](list-arithmetic.md).

**NAMES** contains `L1`–`L6` and user-defined list names.

**OPS** contains, in TI order, `SortA(`, `SortD(`, `dim(`, `Fill(`, `seq(`, `cumSum(`, `ΔList(`, `Select(` (unavailable),
`augment(`, `List►matr(`, `Matr►list(` and `L (list name)`, which marks the letters after it as a list name.

**MATH** contains `min(`, `max(`, `mean(`, `median(`, `sum(`, `prod(`, `stdDev(`,
and `variance(`.

