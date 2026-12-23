# Piecewise functions

Contract for `piecewise(` and the CONDITIONS tab. Paths: [source map](../source-map.md).
Values and tokens: [typed values](values-and-tokens.md).

## Opening and editing

MATH `B` or CATALOG first asks for the number of pieces, 1 to 5 (3 at first). Left and Right change it and
wrap, a digit sets it, Down reaches OK and CLEAR, Enter on OK opens the template. It cannot change later;
a spare piece can have the condition `0`.

The template takes the whole LCD: `value ; condition` per piece, with the line it belongs to at the top right.

| Key | In the template |
|---|---|
| Left / Right | Through a box, then to the one before or after it; past the first or last box, back to the line |
| Up / Down | Same column of another piece; past the first or last piece, back to the line, which gets the key |
| Enter | Back to the line, then its own Enter: Home calculates, Y= goes to the next function |
| Clear | Empties the box. When all boxes are empty it removes the template |
| Del, Backspace, 2nd Ins, `(−)`, tokens | As on Home, inside the box |
| MATH, TEST, CATALOG, RCL, F1–F4 | Open over the template and paste into the box; `n/d` opens a fraction in it |
| Quit, Y=, Window, Trace and other screens | Put the template in its line as it is, then go there |

Nothing typed is lost when a key leaves the template; an incomplete fraction in a box is the exception.
In the line a template is one unit for the cursor, Del and overwriting. Left at its end or Right at its start
opens it again. A missing bracket in a box is closed, and a loose comma puts the box in parentheses, so
that no box can reach into the next one.

It opens where `n/d` does: Home, Y=, WINDOW, the Numeric Solver and a [calculus box](calculus-templates.md), but not
inside another piecewise box or a fraction box. Elsewhere MATH leaves its row dimmed and CATALOG says why.

## Meaning

- Stored text is `piecewise(value,condition,value,condition,…)`. Pieces are read in order; the first true
  condition gives the value. A condition is a real number, true unless it is 0.
- Other values and every later piece are not calculated: their errors and empty boxes do not matter.
- Inside a condition, also in parentheses or `not(`, `1<X≤5` is an interval: both comparisons use the same `X`.
  `=` and `≠` may be ends. A typed number in the middle (`2<3<5`) or a third comparison is SYNTAX.
- Everywhere else, including the value boxes and a Y function used in a condition, `2<X<5` keeps its old
  meaning: the 1 or 0 of `2<X` compared with 5.
- It is a scalar operand: it can be stored, nested as text or through Y functions, and used in scoped
  expressions such as `Σ(`. Values may be complex. Graphs have a gap and TABLE shows ERR where no piece applies.

| Error | Reported for, and where Goto opens the template |
|---|---|
| DOMAIN | No condition is true: end of the last condition |
| SYNTAX | An empty box that is reached, or a condition that cannot be read |
| ARGUMENT | An odd count, or more than five pieces, in typed or saved text |
| DATA TYPE | A complex condition |
| `MI-84: LIST FORM` | A whole list as value or condition; elements work. MI-84 limit |

## CONDITIONS

`2nd` TEST, third tab. The rows paste text for a condition; the range rows leave the lower bound to be typed before them.

| Rows | Text |
|---|---|
| 1–4 | `X≤` `X<` `X≥` `X>` |
| 5–8 | `≤XandX≤` `<XandX<` `≤XandX<` `<XandX≤` |
| 9, 0 | `X=` `X≠` |
| A–F | `abs(X)` with `≤` `<` `≥` `>` `=` `≠` |

## Display

A finished template is stacked behind a brace on Home and in Y=, where its row grows and the list scrolls.
Text wider than its column ends in `...`, and so does the trace label; open the template to see all of it. The
selected box scrolls with its cursor. Rows of fixed height (WINDOW, TABLE footer, Numeric Solver) show `{3 pieces}`.

## Limits of MI-84, not of TI

A box holds 200 characters. In a line a template counts as one character, and a line holds four. Files keep
their format, but MI-84 versions before this one cut such a line at their old length.

## Evidence and known differences

TI-GSG-CE-570 PDF pp.43–44; the ti84calc.com simulator (OS unknown).

- The simulator edits in place, and lets a template open inside another one. MI-84 uses the full LCD and refuses; use a Y function.
- The simulator returns lists, rejects two intervals in one condition, and reads `0<2X<5` as a chain. MI-84
  accepts both intervals and reads the last one as an interval, as the guide's rule suggests.
- In WINDOW the simulator pastes the plain function name. MI-84 opens the template.
- An unknown name in a piece that is not used still fails the entry, because names are replaced first.
