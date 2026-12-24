# Alpha Functions

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

## Alpha layer

### F1–F5 function menus

F1, F2, and F4 use an approved function-menu overlay rather than the full-view compact menu used by
TEST and ANGLE. The active calculator view remains visible behind a boxed option list. The active
tab is shown along the bottom beside `FRAC`, `FUNC`, `MTRX`, and `YVAR`; Left and Right switch tabs.
The option box grows with the active tab, so FRAC leaves most of the underlying view visible while
FUNC uses most of the LCD.

F1–F4 stay over the screen they were opened from and paste into its entry line, cell or open fraction
box, under the same [origin rule](math-menus.md#where-a-menu-came-from) as MATH. A refused row is dimmed
and does nothing. Over a screen without an entry line (GRAPH, MODE, ZOOM) a chosen row continues on Home,
except the two conversions. `2nd` + Mode (Quit) closes the overlay and keeps the screen under it.
Where no matrix can be entered, the MTRX tab says so; Classic leaves the tab out.

- **F1 FRAC**: fraction and mixed-number templates, then `►n/d↔Un/d` and `►F↔D`
  ([fraction answers](fractions.md)). Template entry uses stacked
  whole/numerator/denominator fields inline at the active text cursor. Fraction digits are smaller
  than ordinary entry text, and the complete stacked fraction is about 50% taller than a normal
  number. Completed templates and reduced answers keep the visible fraction bar instead of exposing
  internal `frac(x,y)` text. A completed structured fraction is one cursor/overwrite/delete token.
  The bar uses a half-logical-pixel render transform, is separated from the active field highlight,
  and grows with the wider of the numerator or denominator. Left from immediately after a completed
  fraction reopens its denominator; another Left selects its numerator (and then the whole-number
  field for a mixed number). Inside each field, only the character under the forward cursor is
  inverted; it uses the standard half-second blink and is positioned from the scaled glyph metrics
  so repeated or wide digits remain centered. Left/Right, typing, and Delete operate on individual
  elements. Moving Left past the first numerator or whole-number element commits valid edits and
  exits to a narrow cursor before the fraction; an incomplete edit restores the original token.
  Enter with both boxes filled calculates the line, or does what Enter does in that editor. A box takes a whole formula; the finished
  fraction must fit its [line](editing-and-lists.md#long-lines-and-limits). A root in it shows as `√(`.
  Moving Right from that position reopens the first numerator or whole-number field and traverses
  the fraction element by element before exiting after the denominator.
  Recalling a fractional result from Home history restores the same
  structured fraction instead of ordinary `/` division. MODE Answers and Fraction Type choose
  how a result is shown.
- **F2 FUNC**: absolute value, arbitrary-base logarithm, square/nth root, permutations,
  combinations, factorial and [`nDeriv(`, `fnInt(`, `Σ(`](numerical-calculus.md) are available.
- **F3 MTRX**: asks for a size and puts a [matrix grid](matrices.md#grid-alpha-f3-mtrx) at the cursor.
- **F4 YVAR**: a two-column function-variable menu, with `1`–`5` in the left column and `6`–`9`, `0`
  in the right. They paste distinct subscripted `Y₁`–`Y₉`, `Y₀` function-reference tokens. Legacy
  persisted raw `Y1`–`Y9` references still load, while typing a digit after scalar `Y` inserts
  explicit multiplication and cannot silently select a graph function.
- **F5 SPECIAL**: context-sensitive commands for an interactive graph, drawing operation, or program
  editor. It has no global fixed contents and does nothing where no special menu is available.

Alpha X,T,θ,n directly opens the same `n/d` structured fraction editor used by F1, on any
screen that takes a template. TABLE SETUP values, Ask X and list cells and an open fraction box refuse it;
screens without an entry line continue on Home.

### Letters and symbols

| Physical keys | Alpha result |
|---|---|
| Math, Apps, Prgm | `A`, `B`, `C` |
| x⁻¹, sin, cos, tan | `D`, `E`, `F`, `G` |
| ^, x², comma, `(`, `)`, ÷, log | `H` through `N` |
| 7, 8, 9, ×, ln | `O` through `S` |
| 4, 5, 6, − | `T` through `W` |
| sto→, 1, 2 | `X`, `Y`, `Z` |
| 3 | `θ` |
| + | quote `"` |
| 0 | space |
| . | colon `:` |
| (−) | question mark `?` |
| Enter | SOLVE in the [Numeric Solver](numerical-solving.md) only |

Alpha A-G already act as physical Zoom shortcuts while the Zoom view is active. Outside Zoom, all
letters and `θ` insert their persistent scalar variable. Quote, space, colon, and question mark are
deferred with strings/programming.

| View | Alpha A–Z/θ behavior |
|---|---|
| Home | Inserts the variable at the edit cursor using the active insert/overwrite mode. |
| Y= | Inserts the variable into the selected equation. |
| Window | Inserts the variable into the selected setting expression. |
| Mode | Consumes Alpha and performs no setting change. |
| Graph / Trace | Consumes Alpha and leaves graph interaction unchanged. |
| Zoom | Physical Alpha A–G retain their existing Zoom shortcuts; H–Z/θ are consumed with no menu action. |
| Zoom Factors | Consumes Alpha and leaves factor selection unchanged. |

## Keys with no shifted function

When their artwork has no legend, Mode, arrows, Clear, Stat/Vars Alpha mappings, On Alpha, and other
blank cells perform no shifted action. They still consume the active one-shot modifier. This explicit
no-op prevents accidental Normal behavior.
