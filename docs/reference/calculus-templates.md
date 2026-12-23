# Calculus templates

Contract for entering and showing `nDeriv(`, `fnInt(` and `Σ(` as notation. Their arithmetic is in
[numerical calculus](numerical-calculus.md). Paths: [source map](../source-map.md).

## Opening and editing

MATH 8, 9, 0, F2 FUNC 2, 3, 4 and CATALOG open the same template on Home, in Y=, WINDOW and E1/E2 of the
Numeric Solver, and in a box of another template. It takes the whole LCD; the line or template it belongs
to is named at the top right. TblStart, ΔTbl, TABLE and list cells and the fraction box take the name as text, as before.

| Template | Boxes in the order of Right | Up and Down |
|---|---|---|
| `nDeriv(` | variable, expression, value [, step] | expression, value, step |
| `fnInt(` | lower, upper [, tolerance], expression, variable | upper, expression, lower, tolerance |
| `Σ(` | variable, start, end, expression | end, expression, start |

- The variable box takes one letter, A–Z or `θ`, without ALPHA. The letter goes on to the next box, or out behind the
  last one. `nDeriv(` shows it a second time in `X=`. Menus, RCL, CATALOG, digits and signs change nothing there.
- `,` at the end of the last required argument (value or upper limit) adds the step or tolerance box. Inside brackets it is an
  ordinary comma. Left empty, the box is not stored.
- `^` opens a [raised exponent](expression-rules.md#raised-exponents) in a box; Right leaves it before it leaves the box.
- Every other key works as in the [piecewise template](piecewise.md#opening-and-editing): Enter calculates, Clear empties a
  box and then removes an empty template, and a key that leaves puts the text back first, also from nested ones.
- Left at the end or Right at the start of a finished call opens it again. A call that lacks an argument, has too many,
  or names something other than one letter stays text.
- Goto opens the template, and those nested in it, at the box with the error.

## Stored text

The line holds the same call as before, such as `fnInt(X²,X,0,3)`, so files, history, RCL and results do not
change and no file is migrated. A missing bracket in a box is closed, and a loose comma puts the box in
parentheses. MI-84 versions before this one read the text too, but cut lines longer than their old limit.

## Display

- Finished calls are notation on Home, in history, in Y= and in the solver. The limits take at most a third
  of the width and the expression the rest; what does not fit ends in `...`. Open the call to see all of it.
- A call with an explicit step or tolerance stays text, because the notation has no place for it. In history it
  wraps, and a call without one inside it may be notation there.
- WINDOW, the TABLE footer and the trace label show text; so does a piece of a piecewise template. A piecewise
  template inside a call is only named, as `{2 pieces}`.

## Limits of MI-84, not of TI

A box holds 200 characters. In a line a call counts as one character, and a line holds five of them. Templates
nest four deep; deeper, the name is typed as text. Typing stops when a whole template reaches 2000 characters.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown); TI guide `nDeriv(` (Reference Guide PDF p.58).

- The simulator edits in place; MI-84 uses the full LCD. Its MathPrint form has no step or tolerance: a comma in the
  value box is SYNTAX there.
- In WINDOW the simulator pastes the plain name. MI-84 opens the template and then shows text.
- `fMin(`, `fMax(` and `solve(` are text in the simulator's MathPrint mode too.
- This is MathPrint. [Classic](screens-and-modes.md#math-display) types and shows the same text on one line.
