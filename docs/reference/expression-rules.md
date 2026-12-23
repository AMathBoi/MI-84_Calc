# Expression rules: powers, calls and brackets

Contract for text that is evaluated on Home, in Y=, WINDOW, TABLE, CALC, the solver, lists and matrices. Parser:
`ScalarExpressionParser.kt`; names and brackets: `CalculatorExpressionEvaluator.kt`, `BracketCompletion.kt`.

## Powers

- **`²`, `⁻¹`, `³`, `ᵀ`, `!`, `°`, `ʳ`** act on the value before them, whatever follows: `5²^3` is 15625, `2³²` is 64, `5²⁻¹` is .04,
  `[A]²³` is `([A]²)³`. This holds for numbers, complex values, lists and matrices.
- **In MathPrint `^`, `e^(` and `10^(` open a raised box.** What is in it is the exponent, and Right leaves it: `2^3 Right +1` is 9, `2^3+1` is 16. See [raised exponents](#raised-exponents).
- On one line, as in Classic, `^` is right-associative: `2^3^2` is 2^9 = 512. A sign in the exponent belongs to the exponent: `2^3²` is 2^9 and `2^3³` is 2^27.
- After `^(…)`, `10^(…)` and `e^(…)` a sign takes the whole power: `2^(3)²` is 64, `10^(3)²` is 1000000.
- `-3²` is −9. The keys `x²`, `x⁻¹` and MATH `³` type the signs; a blank line starts with `Ans`.
- **Odd roots:** in Real a negative number has a power whose exponent is a fraction with an odd denominator: `(-8)^(1/3)` is −2, `(-8)^(2/3)`
  is 4, `(-8)^.12` is `^(3/25)`. A decimal counts when it is that fraction to 13 digits. Other exponents such as `.3` or `1/6` are NONREAL ANSWERS.
  `a+bi` and `re^(θi)` keep the principal value.

## Raised exponents

- The box holds an ordinary formula: sums, fractions, roots, templates and other powers. It scrolls with the line.
- Left and Right step in and out, Up and Down pass by to history or the next row. Clear empties the box first and then the line. A row that is left also leaves its box.
- `^` on a blank line raises `Ans`. After an exponent, `^`, `x²`, `³` and `x⁻¹` take the whole power: `2^3 Right ^ 2` is (2³)² = 64. In the box, `2^3^2` is 2^(3²) = 512.
- The first `)` more than is open stays in the box as `((3))`. An empty box is SYNTAX, and Goto puts the cursor into it.
- The text is `^(…)`: `2^(3+1)`. Text with a bare exponent (`2^3+1`, `2^3^2`, `2^frac(1,2)`), typed in Classic or saved earlier, is raised over exactly what it takes. It keeps its spelling until the line is edited.
- Exponents are raised on Home, in history, Y=, WINDOW, the TABLE footer, solver, matrix entry, forms, templates and trace questions. The graph label, TBLSET, Ask X, list cells and Classic show one line.

## An equation with an argument

`Y₁(6)`, `r₁(θ/2)` and `X₁ᴛ(3)` give the equation where its variable is the argument. That works in every expression, nested, in
`nDeriv(`, `fnInt(` and `seq(`, and for an equation that is switched off.

- The argument is one real number or a list of them, which gives a list. Two arguments, a complex value or a matrix are DATA TYPE, and none is SYNTAX.
- The stored variable does not change. Inside the equation the argument hides it, also in other equations it names.
- `Y₁(3)(2)` and `Y₁*(6)` multiply. `Y₁` alone reads the stored variable, as before.
- An equation that needs itself is ILLEGAL NEST, and Goto opens it in Y=. An empty one is SYNTAX.
- The work is counted and ON stops it.

## Brackets left open

- Brackets open at the end of an entry are closed there: `(1+2`, `{1,2,3`, `mean({85,90`, `[[1,2][3,4`. `→` and a final `►Frac` stay outside: `{1,2→L1`, `(.25►Frac`.
- The text of an equation, or of a WINDOW field that is named, is closed by itself. With `Y₁=4sin(X`, `Y₁+1` is the graph's value plus 1.
- A missing value (`(1+`, `{1,2,`) or a bracket of the wrong kind (`{1,2)`) is SYNTAX there, and Goto finds it. The entry is stored as it was typed.

## Saved text

No file changes its form. Raised exponents are saved as `^(…)`, and `5(−)2` as `5*-2`, which every version reads. `²`, `⁻¹` and `³` are new in saved text; earlier versions saved the keys as `^2`, `^-1` and `^3`. Results already in history stay.

| Saved text | Before | Now |
|---|---|---|
| `5^2^3`, `X^2^3`, all others with `^` | right-associative | the same |
| An equation name directly before `(`: `Y₁(2)`, `Y₂=Y₁(X-1)`, `r₁(3)`, `X₁ᴛ(T)`, raw `Y1(2)` | multiplied | the value at the argument; write `Y₁*(2)` to multiply |
| Text with an open bracket, or with the name of an equation that has one | SYNTAX, no point | an answer |
| An odd root of a negative number in Real | NONREAL ANSWERS, no point | an answer, and a curve left of 0 |
| A `)` too many after a name in a graph, such as `Y₃)` | a point | no point; Home always refused it |

A preview from before these signs keeps text with them and its results. It reports SYNTAX when it calculates such text and leaves such a graph empty, never a wrong value.

## Evidence and differences from the reference

Compared with the ti84calc.com simulator (OS unknown).

- The simulator in Classic reads `2^3^2` from the left, as 64. MI-84 keeps 512 in both modes, as its files always did, so `2^3²^2` is 2^81 here.
- `2e^(1)²`: MI-84 squares `e^(1)`, the simulator squares `2e¹`. Both show it the same way. Write brackets there.
- A box end shows a small arrow in its cursor there and the plain cursor here. The `10` of the `10^` key is a small sign there and two digits here. The exponent is drawn 3 pixels over the base's top, in one small size at every depth, as there.
- An equation without text is INVALID there and SYNTAX here.
