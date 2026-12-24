# Matrices

Matrix values, `2nd+x⁻¹` MATRIX, the matrix editor and storage. Arithmetic, functions and conversions are in
[matrix operations](matrix-operations.md). Paths: [source map](../source-map.md). Types:
[typed values](values-and-tokens.md).

## Values

- `[A]`–`[J]` hold real numbers. A matrix has 1–99 rows, 1–99 columns and at most 400 elements. The size
  is checked before anything is allocated or stored.
- `[A]` and the scalar `A` are different names. A matrix name is one unit for the cursor and Delete. It
  comes only from the MATRIX menu; typed `[`, `A`, `]` is SYNTAX, as on the reference.
- Elements keep the engine's full precision. The screen follows [MODE](number-display.md).

## Home

| Entry | Result |
|---|---|
| `[[1,2,3][4,5,6]]` | A 2×3 matrix. Each element is a real expression. A comma between rows is SYNTAX. |
| `[[1,2][3]]` | INVALID DIMENSION |
| `[A]`, `Ans` | The matrix; Ans keeps its raw elements |
| Row and column after a name | One element, usable in any scalar expression |
| `[[…]]→[A]`, `[B]→[A]`, `Ans→[A]` | Stores the whole matrix |
| `5→` before such an element | Replaces that element of an existing matrix |
| `5→[A]`, `{1,2}→[A]`, `[A]→C`, a list or complex element | DATA TYPE |
| Position outside the matrix | INVALID DIMENSION; one argument instead of two is ARGUMENT |
| Undefined name | UNDEFINED |
| More than 400 elements | MEMORY |
| `{3,2}→dim([A])` | Resizes `[A]`, or creates it with zeros: [sizes](matrix-operations.md#functions) |

A failed entry changes no matrix, scalar, list, Ans or random state. A line holds 200 characters (a name
counts as one), so large matrices are entered in the editor. In MathPrint a literal is shown and edited as a [grid](#grid-alpha-f3-mtrx).

```text
[B](2,3)*10     5→[A](1,2)     [[1/3,2][3,4]]→[C]
```

**Answers.** A matrix that fits is drawn with brackets. A larger one is drawn small, with a line such as
`20×20: rows 1-6, cols 1-7`. Up selects the answer; the arrows then move from element to element and the
visible part follows. Up and Down leave it past the first or last row and Enter leaves it at once. As
TI documents, a matrix answer is not pasted by Enter; use `Ans`.

## Grid (Alpha F3 MTRX)

F3 asks for 1–6 rows and columns: 2×2 first, then the last size of the session. The cursor starts on `OK`, where Enter puts a grid
of zeros at the cursor. Up goes to the numbers, Enter takes one, Left and Right change the list and then the tab, Clear cancels.

| Key in a cell | Effect |
|---|---|
| Typing | Any formula, also fractions, powers, roots, templates and another grid. The 0 of a new cell is typed over |
| Left / Right | Through the formula, then to the cell before or after; out of the grid at both ends |
| Up / Down | The cell above (its end) or below (its start). Past the first or last row: what the key does in that field, such as history |
| Del, INS, Backspace | Stay in the cell |
| Clear | Empties the cell, then the line |
| Comma | Belongs to the cell: outside a function it puts the cell in parentheses, which is SYNTAX |
| `→`, a closing `]` | Ignored |
| Enter | Calculates, or goes on as in that field |

- Before the grid, Del removes it whole and typing replaces it. Behind it `²`, `⁻¹`, `^`, `→[A]` and operators work as after a name.
- An empty cell is a dotted box and SYNTAX; Goto puts the cursor into it. It never counts as 0.
- **Text.** The line keeps `[[1,2][3,4]]`; nothing else is saved, and older versions read it. So every complete literal with equal
  rows is a grid, also one typed by hand, recalled or from an old history, of any size. An unfinished or unequal one stays text.
- **Where.** Home, Y=, solver E1 and E2, and boxes of fractions and calculus templates. Fields for one number (WINDOW, TBLSET, list and matrix cells) and
  the boxes of forms and `piecewise(` refuse it, and F3 says why. Over a screen without an entry line it continues on Home. A grid in a solver box with room for fewer rows is
  shown as text.
- **Classic** has no grid: F3 does nothing, its tab is missing and a matrix is text.
- **Size.** A grid that does not fit the [line](editing-and-lists.md#long-lines-and-limits) is refused whole: 6×6 fits an empty Home line, 4×4
  does not fit a solver side. One wider or taller than the LCD moves with the cursor, with arrows where it goes on. In history a
  tall input gives way to its answer; Up reaches it.

## MATRIX menu

| Tab | Rows |
|---|---|
| NAMES | `[A]`–`[J]` with their size. Pastes the name; `J` is hotkey `0`. |
| MATH | The 16 [functions and commands](matrix-operations.md#functions), hotkeys `1`–`0` and `A`–`F` |
| EDIT | `[A]`–`[J]`. An undefined matrix is created as 1×1 with 0. |

`[` and `]` are `2nd+×` and `2nd+−`, the bracket keys of the keyboard, or CATALOG. NAMES pastes into the
screen it was opened from: Home, Y=, WINDOW, solver, table and list fields and matrix cells. These
fields need one real value, so one element or `det([A])` works and a whole matrix does not: the list editor and matrix cells
keep the entry, WINDOW gives an invalid window, and Y= points are undefined. MODE, a dimension
and other places without a cursor refuse the row.

[RCL](recall.md) copies a matrix as a literal, to Home only.

## Editor

| Key | Dimension | Cell |
|---|---|---|
| Digits | Up to two; the first one replaces the number | Replace the stored value |
| Expression keys, menus, CATALOG, RCL | Refused | Insert, as in other real fields |
| Enter | Set it and go on | Store and go right, then to the next row; the last cell goes to the first. On an unedited cell: edit the stored value |
| Up / Down | Set it and move | Store and move; above row 1 are the dimensions |
| Left / Right | Rows / columns | Move to the next cell, or move the cursor while editing |
| Del, Backspace, INS | Edit in place | Edit in place |
| Clear | Empty the entry; again: stored value | Same |
| 2nd Quit, or another screen | Leave without storing the typed text | Same |

- A dimension takes effect when it is set. Elements keep their row and column, new ones are 0 and
  cut ones are gone. Size 0 is INVALID DIMENSION; more than 400 elements is MEMORY.
- Cells show about nine characters. The bottom line shows the selected one with 14 digits. Leaving it unchanged
  keeps every stored digit. Triangles beside the size show where more cells are.
- A bad value opens the [error screen](home-errors.md): Goto returns to the typed text, Quit goes Home.
  Neither changes the matrix nor adds a history row.

## Saved files

| File | Content |
|---|---|
| `config/mi84_calc_matrices.txt` | `matrices⇥1`, then one line per matrix: name, rows, columns, elements in plain digits |
| `config/mi84_calc_display_memory.txt` | One added line `matrix⇥…`, present only while Ans is a matrix |

- Both are written atomically. No other file changed, and there is no migration.
- A missing file means no matrices. A damaged line is ignored and kept until its name gets a new value.
  A file from a later version is neither read nor replaced; matrices then last for the session.
- Earlier MI-84 versions ignore the matrix file. They skip the `matrix` line, show the answer as text, and drop the
  line on their next save; their Ans is then the newest scalar.
- A running calculation, graph or table reads one immutable snapshot, not later edits.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown). Official guides: TI-RG-CE and TI-GSG-CE-570
state the names, 1–99 and 400-element limits, element stores, RCL and that matrix answers are not pasted.

- Reading an answer element by element, its size line, the triangles and the size hint are MI-84's own.
  How hardware draws large answers was not observed.
- Fractions inside a matrix answer are written on one line.
- The simulator shows a literal typed by hand as text until Enter; MI-84 shows the grid as soon as it is complete.
- After a 6×6 grid the simulator keeps a part of the input above the answer; MI-84 shows only the answer.
