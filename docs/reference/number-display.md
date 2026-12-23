# Number display

How MODE rows 1 and 2 turn a calculated value into LCD text. Owner:
`calculator/CalculatorNumberFormat.kt`, reached through `ModeSettingsMemory`.

## Values are never rounded for display

Formatting reads a value and returns text. Ans, `→` stores, list cells, RCL, graph samples and saved raw
fields keep the engine's own digits (34 for `1/3`). Ans after `1/3` is therefore not `0.3333333333`.
Showing `1` for `Ans*3` is display rounding only: **MI-84's arithmetic is not TI's**, and TI's internal
precision is still an open source question.

## Rules

A result shows at most **10 digits**, rounded half up, in every mode.

| Setting | Text |
|---|---|
| Float | Up to 10 digits, trailing zeros removed: `2/3` → `0.6666666667`, `0.00123456789` → `0.0012345679` |
| 0–9 (Fix) | That many decimals while they fit in 10 digits: `9.999` Fix2 → `10.00`; `1234567.891` Fix9 → `1234567.891` |
| Normal | Plain digits, but Sci below 0.001 or when the whole part needs more than 10 digits: `0.000999` → `9.99E-4`, `9999999999.5` → `1E10` |
| Sci | One digit before the point: `12345` → `1.2345E4`, `0` → `0E0` |
| Eng | One to three digits and an exponent that is a multiple of 3, also for tiny values: `0.00012` → `120E-6` |

- The 0.001 test uses the unrounded value, so `0.00099999999999` is `1E-3`, not `0.001`.
- Rounding that carries moves the exponent: `999.96` Fix1 is `1.0E3` in Sci and Eng.
- A negative value that rounds to nothing keeps its sign: `-0.001` Fix2 is `-0.00`.
- `E` in a result is the exponent. Complex parts, or `r` and `θ`, are formatted one at a time; an imaginary
  part of 1 is just `i`. Forms and hidden residue: [complex numbers](complex-numbers.md).
- Exact fraction results do not use these rules; [Fraction answers](fractions.md) owns Answers and Fraction Type.

## Where it applies

- **Home** results and list results use the mode at the time of Enter. Changing MODE does not rewrite rows
  already shown, and rows saved by older versions keep their long text.
- **Reusing a result** (Up, Enter) copies the digits shown, with `E` entered as the EE token; a polar row is
  copied as `a+bi`. Use Ans or RCL
  for the exact value. RCL still refuses a value too long for the line.
- **List and TABLE cells** use the same mode with as many digits as the column holds, so an exponent is
  never cut off. The list entry line keeps every stored digit.
- **TABLE bottom line** shows 14 digits in every mode, as the reference does.
- **Trace** coordinates keep their own 10-character readout with up to 6 decimals. Fix lowers that limit;
  trailing zeros are dropped and Sci/Eng do not apply. WINDOW, ZOOM and TABLE SETUP show what was typed.
- The status strip shows `FLOAT` or `FIX0`–`FIX9`. MODE still lists `Float 0 1 … 9`.

## Evidence and known differences

TI-GSG-CE-570 printed 22 (the three notations, the 10-digit and .001 limits, FIX# in the status bar, decimal
settings for Home answers and graph coordinates) and the ti84calc.com simulator (OS unknown).

- In a list with a complex element the simulator adds a zero part to real elements (`0.33+0.00i`).
- Its trace shows tiny values as `1.5152E-6`. MI-84 shows `0`, and `OVERFLOW` when 10 characters are too few.
- Its columns hold 6 characters; MI-84's are wider and show more digits.
- Reused list results still contain spaces instead of commas, as before.
