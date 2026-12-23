# Test And Angle

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

#### 2nd Math: TEST

This reviewed compact menu is implemented. Left/right changes tabs, up/down changes rows, Enter or
a displayed numeric hotkey pastes an available token and returns to the originating Home, Y=, or
Window editor, and Clear returns without editing. When opened from another view, selection returns
to Home. Direct view keys cancel the menu and open their view.

**TEST**

1. `=`
2. `≠`
3. `>`
4. `≥`
5. `<`
6. `≤`

Relations return numeric Boolean `1` or `0`.

**LOGIC**

1. `and`
2. `or`
3. `xor`
4. `not(`

Zero is false and nonzero is true.

**CONDITIONS**

The tab pastes sixteen condition forms, such as `X<`, `≤XandX<` and `abs(X)≥`, into the current line. They are
meant for [piecewise functions](piecewise.md#conditions), which own the list, and work in any real entry line.

#### 2nd Apps: ANGLE

This reviewed single-tab compact menu shows all eight rows at once. It uses the same arrows,
numeric-hotkey, Enter, Clear, origin-return, A-LOCK, and direct-view behavior as TEST. There is no
bottom navigation guide.

1. degree marker `°`
2. minute marker `'`
3. radian marker `ʳ`
4. `►DMS`
5. `R►Pr(`
6. `R►Pθ(`
7. `P►Rx(`
8. `P►Ry(`

The seconds marker `"` is Alpha `+`. CATALOG has all four marks and `►DMS`.

`R►Pr(x,y)` returns radius, `R►Pθ(x,y)` returns the polar angle in the active Angle Unit, and
`P►Rx(r,θ)` / `P►Ry(r,θ)` interpret θ in that unit.

## Angle marks

Postfix `°` reads the value before it as degrees and `ʳ` as radians, converting to the active Angle
Unit. They bind before `^` and take a parenthesized value: `(π/2)ʳ`.

`degrees°minutes'` and `degrees°minutes'seconds"` are **one number of degrees** (`DmsNotation`):

- All parts are typed numbers; decimals and `EE` are allowed. `A°15'` and `(30)°(15)'` are not.
- Minutes need degrees, and seconds need minutes. Write `0°15'` for 15 minutes.
- Parts of 60 or more add up: `30°75'90"` is 31.275. A sign before the entry covers all of it.
- The Angle Unit does **not** change the value. In Radian mode `sin(30°15')` is the sine of 30.25
  radians; `sin(30°15'°)` converts it. This is what the simulator does.
- It is a factor like any number: `30°15'(2)`, `30°15'π`. A number straight after `'` must be seconds.
- A number typed straight after `30°` must be minutes: `30°15`, `30°2` and `30°15°` are errors, never a
  product. `30°(2)`, `30°*2`, `30°π` and `30°A` multiply, and so does a number after any other marked
  operand: `(30)°15`, `A°15`, `30ʳ15`.

Malformed entries are SYNTAX at the mark that does not fit (`15|'`, `30°30|"`), or where the minutes or
seconds mark is missing (`30°15|+1`, `30°15'10|`). Every mark ends an operand, so operators, `x²`, `→` and `)` may follow.
Each is one character for the cursor, DEL and Backspace; `(−)` after a mark multiplies: `30°(−)2` is `30°*-2`.
They work in every expression field.

## ►DMS

Ends a Home entry and shows a real answer as `D°M'S"`, always with three parts. On a blank line it
converts Ans. It changes no value: Ans, stores, RCL and saved history keep all digits, and Ans no
longer counts as shown as a fraction. MODE notation, decimals and fraction answers do not apply.

- Seconds are rounded to thousandths, or to hundredths below one second in total and from 100000
  degrees. Rounding carries: `59.9999999►DMS` is `60°0'0"`.
- From 1000000 degrees on the answer stays an ordinary number in the MODE notation.
- A negative value keeps its sign, also when it rounds to zero (`-0°0'0.04"`).
- `►DMS+1`, `►DMS→A`, `(30►DMS)` and a second conversion are SYNTAX at `►DMS`. Lists and complex values
  are DATA TYPE there; `real(` gives a part that can be shown.
- Menus and CATALOG outside Home refuse it as they do [`►Frac`](math-menus.md#where-a-menu-came-from).
- Reusing the answer row inserts its text, which reads back as the shown, rounded number of degrees.

## Evidence and known differences

- **Official** (TI-RG-CE PDF pp.34, 94, 101–102): `value►DMS`, `degrees°minutes'seconds"`, the ANGLE rows
  and Alpha `"`. The guide gives no rounding, range or error rules.
- **Simulator** (ti84calc.com, OS unknown): grammar, errors, Goto and output were compared in both angle units.
- **Inferred**: the exact switch between two and three decimals (observed at 0.97 s and 3.6 s), `EE` in
  minutes and seconds, and the sign of a negative value that rounds to `0°0'0"`.
- **Changed from 0.3**: `30°15` was a product (7.853981634 in Radian, 450 in Degree) and is now SYNTAX, as
  on the simulator (frame E, observed in Radian mode only). Saved entries, answers and Y= text keep their
  bytes. Evaluating such text again fails, and a graph or table shows no value. Write `30°*15`.
