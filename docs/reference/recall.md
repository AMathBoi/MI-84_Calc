# RCL

Contract for `2nd+STO→`. Paths: [source map](../source-map.md). Values and tokens:
[typed values](values-and-tokens.md).

RCL copies the **stored contents** of one variable to the cursor. It does not insert the name, and it
does not evaluate a Y function at the current X. The stored variable never changes, and the copy is
ordinary editable text.

## Keys

`Rcl` appears on the bottom line over the screen it was opened from.

| Key | Prompt | VARS, LIST, MATRIX or F4 menu opened from it |
|---|---|---|
| Alpha letter, `θ`, `X,T,θ,n` | Choose that variable | Menu hotkeys as usual |
| 2nd `L1`–`L6` | Choose that list | Ignored |
| 2nd List, 2nd MATRIX, Vars, Alpha F4 | Open that menu | Open the other menu |
| Enter | Copy and close; with no name, just close | Choose the row; rows without a stored value do nothing |
| Clear, focused Escape | Remove the name, then close | One menu level back, then the prompt |
| 2nd Quit | Close and go Home | Same |
| Y=, Window, Zoom, Trace, Graph, Mode, 2nd screens | Close and open that screen | Same |
| 2nd RCL, 2nd CATALOG, Del, digits, other keys | Ignored | Ignored, except menu movement |

Once a name is chosen, further names are ignored until Clear. A one-shot 2nd or Alpha is always used up.
A-LOCK stays as it was; with it on, keys without an Alpha function keep their normal meaning in the
prompt, so Enter and Clear work. The Home error screen and CATALOG ignore `2nd+STO→`.

## Sources

| Source | Copied text |
|---|---|
| `A`–`Z`, `θ` | Exact stored number; complex as `a+bi` in every mode, `-1+0i` included |
| `L1`–`L6`, existing user-named lists | `{…}` with exact elements; an empty list is `{}` |
| `[A]`–`[J]` | The literal `[[…][…]]` with exact elements |
| `Y1`–`Y9`, `Y0`, [`X₁ᴛ`–`Y₆ᴛ`, `r₁`–`r₆`](parametric-and-polar.md) | The equation text as typed; an empty function copies nothing |
| VARS Window and Zoom rows MI-84 stores | The setting's text |
| VARS Statistics rows that have a value | The exact value; `RegEQ` the equation text. Without a regression its row opens this prompt with `RegEQ is not defined.` |

Not available: strings, pictures, GDBs, table variables, `ΔY`, `XFact`,
`YFact`, and sequence variables. Their menu rows stay dimmed.

Numbers use plain digits, or `EE` below 0.001 and from 10¹⁰ up, whatever [MODE](number-display.md) says. No digit is
rounded. A stored 1/3 has 34 digits, which fit on Home and in Y= but in no cell.

## Copying

The copy is always inserted, even in overwrite mode, and the cursor ends after it. MI-84 has one minus
character and reads `L1` as a list, so `*` is added only where joining would change the meaning:
`2` then a recalled `-1.5` gives `2*-1.5`, and `L` then `1.5` gives `L*1.5`.

| Opened from | Accepts |
|---|---|
| Home | Every source |
| Y=, WINDOW | Real values, and Y=/Window/Zoom text |
| Fraction box, TblStart, ΔTbl, Ask X cell, matrix cell | Real values, and that text |
| List cell | The same, and lists (the cell still needs one real result) |
| Matrix dimension, Auto/Ask rows, list header, other TABLE cells, MODE, GRAPH, other screens | Nothing |

Above the prompt line MI-84 shows the text to be copied, or why it cannot be. A refused copy, including
one that does not fit its line, changes nothing and leaves the prompt open. The prompt is never saved.

## Evidence and known differences

Compared with the ti84calc.com simulator (OS unknown). TI-GSG-CE-570 PDF p.56 (printed 51) gives
the prompt, name paths, Enter, Clear, and copying one Y= function to another.

- The simulator copies 1/3 as `0.3333333333`. MI-84 never shortens a stored value.
- The simulator also copies lists into Y= and WINDOW. MI-84 cannot calculate whole lists there, so it refuses; type `L1(2)` for an element.
- The simulator ignores no menu keys: MATH and CATALOG open, and choosing `SortA(` closes the prompt.
- From MODE the simulator drops the prompt and types the letter on Home. MI-84 explains instead.
- The preview line and the reasons are MI-84's own.
