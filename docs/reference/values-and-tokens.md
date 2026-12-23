# Typed values and tokens

Vocabulary and evaluation contract. Paths: [source map](../source-map.md).

## Values and evaluation

- `CalculatorValue` is a scalar, a list or a real [matrix](matrices.md). A scalar with an imaginary part, **even zero**, is complex;
  `realOrNull()` is the only way to treat it as real. Strings and programs have no value type.
- `CalculatorEvaluation` is `Success(value, display)` or `Failure(error, location)`. `display` is LCD
  and history text ([number display](number-display.md)). Ans, stores and list cells use the typed value,
  never parsed display text.
- `CalculatorError` separates TI types from MI-84's own limits, and locations are `Entry`, `YEquation`
  or `Unknown`. [Home errors](home-errors.md) owns types, positions, recovery and old saved rows.
- `CalculatorExpressionEvaluator` is the one shared path. It reads stores through
  `CalculatorEvaluationEnvironment` and owns no data. One parser reads every type, and its
  operands choose real or [complex](complex-numbers.md) arithmetic.
- Home, list cells and TABLE X/setup entries use `evaluate` (the last two accept only real results).
  Graph samples, TABLE Y values and WINDOW fields use `evaluateAt`, which needs a real result.
- Scalars, lists and matrices become Ans. The `Done` of a [matrix command](matrix-operations.md) leaves Ans as it was.
- An evaluation reads an immutable snapshot of the stores and returns its writes; the thread that owns the
  stores applies them. `nDeriv(`, `fnInt(`, `Σ(`, `fMin(`, `fMax(`, `solve(` and `seq(` bind a variable for their expression only:
  [numerical calculus](numerical-calculus.md).

## One scalar parser

In 0.3 a real parser ran the whole entry and, in `a+bi` only, a second Double-based complex parser
reran it after a failure. The type belonged to the entry, so `i+5 nCr 2` could not keep its real part exact, REAL
could not accept `i`, and `i²` lost its complex type. Real or complex now follows each operand, which a
whole-entry fallback cannot express without keeping two copies of the grammar.

| Before | Now |
|---|---|
| `RealExpressionParser` grammar, positions | `ScalarExpressionParser` |
| `RealExpressionParser` powers, functions, exact trig, argument errors | `RealFunctionEvaluator`; a negative `logBASE(` base is now NONREAL ANSWERS, not DOMAIN |
| `ComplexExpressionEvaluator` grammar and fallback | removed; `ScalarExpressionParser` picks the rule per operand |
| `ComplexNumber` arithmetic, powers, logs | `ComplexScalarFunctions` on decimal parts |
| complex trig and inverse trig | removed: DATA TYPE or DOMAIN |
| `RealScalarFunctions`, `ExactFractionParser` | same owner |

A comparison of 1656 older cases found 36 differences, none from a real value of the old parser.

## List outcomes and stores

- Lists are operands of the same parser: [list arithmetic](list-arithmetic.md) owns elementwise rules, elements,
  list Ans and limits. The separate list evaluator, which read list text in fragments, is gone. Errors in list text have positions.
- `CalculatorTokens.refersToList` recognizes braces, `L1`–`L6`, `@NAME`, list-only functions and random functions with a count.
  Only the exact fraction display still asks it, because `ExactFractionParser` knows no lists.
- `MI-84: LIST FORM` is a list form the engine does not calculate. The title is MI-84's own, **not a TI error or parity**.
- `→` stores a list value in `L1`–`L6` or a [new or existing name](list-arithmetic.md#creating-and-resizing), and a number in an element
  `L1(n)`. A scalar into a list is DATA TYPE; an empty list is SYNTAX. A complex list, or a list into one letter (`{1,2}→A`), is unsupported.
- Expressions never write. Commands such as `Fill(` are Home entries read by `CalculatorStoreCommands`, which gives back all
  changes together. Any failure leaves lists, scalars and Ans unchanged.
- Scalar `L` beside a typed 1–6 is entered as `L*1`, because saved text `L1` always means the list.
  Deleting that `*` makes a list name.
- Older versions saved Alpha L then 2 and the list name `L2` as the same bytes, so a saved `L2+X` does
  not show which was meant. It is now always the list: undefined in Y= and refused in WINDOW (Graph, Trace and
  ZoomFit skip or refuse it), a list result on Home. Loading and later saves keep the text;
  there is no migration. Retype it as `L*2+X` for the scalar. Old history results and Ans are kept.

## Tokens

- The enum constant (`CalculatorFunction`, `CalculatorSymbol`, `CalculatorVariable`,
  `CalculatorListName`, `CalculatorMatrixName`, `CalculatorStatisticsVariable`, `CalculatorStatisticsCommand`, `CalculatorWindowVariable`, `CalculatorZoomVariable`, `CalculatorYFunction`)
  is the identity. `CalculatorTokens.all` lists them.
- `storage` is raw expression text in save files and **must not change**. `display` is only a menu
  label and may differ (`root` shows `x√(`; `[A]` is stored as `Ⓐ`). `entryText` is what a key or menu inserts.
- `legacyStorage` (`Y1` for `Y₁`) and `LEGACY` tokens (`nthRoot`, prefix `nPr`/`nCr`) stay readable,
  are never offered for entry and are never rewritten in saved text; menus insert infix `ℙ`/`ℂ`
  ([real scalar functions](real-scalar-functions.md)).
- `realArguments`, `complexArguments` and `listArguments` give the accepted counts for each value type;
  null means that type is rejected (DATA TYPE for complex). They describe this engine, not TI's overloads.
- `CalculatorTokenTable` matches the longest spelling first and rejects duplicates, so `Y₁` beats
  scalar `Y`, and `logBASE` beats `log`. Home/list entry and graph fields use different forward
  tables; Backspace shares one. Substitution matches whole identifiers.
- A complete [`piecewise(`](piecewise.md) template is one unit for editing and counts as one character of a line.
- Unavailable menu rows are not tokens. Menu state keeps their reason text.

## Adding a token later

Add the enum constant with its argument ranges, implement it for the types it accepts, then
reference it from the menu or command. Recognition, atomic editing and auto-closing follow from the
registry. `tokenRegistryMatchesMenuEntryAndWhatEachEvaluatorAccepts` fails if they disagree. User
list names are data, so they are matched by the list store instead of the registry.

## Kept baseline quirks

Since 1.0 `Y₁(2)` is no longer a multiplication but [the value at 2](expression-rules.md#an-equation-with-an-argument), and a
variable after a relation or `and`/`or`/`xor` is no longer dropped.
