# Matrix operations

R2D contract for matrix arithmetic, MATRIX MATH and list conversions. Values, names, the editor and
files: [matrices](matrices.md). Owners: `CalculatorMatrixOperations` (arithmetic), `ScalarExpressionParser`
(grammar), `CalculatorStoreCommands` (commands that only store).

## Arithmetic

| Entry | Rule |
|---|---|
| `[A]+[B]`, `[A]-[B]`, `[A]=[B]`, `[A]≠[B]` | Same size, else DIMENSION MISMATCH. The tests answer 1 or 0 |
| `2[A]`, `[A]*2`, `-[A]` | Every element |
| `[A][B]`, `[A]*[B]` | Columns of `[A]` = rows of `[B]`, else DIMENSION MISMATCH |
| `[A]⁻¹`, `[A]²`, `[A]^n` | Square, else INVALID DIMENSION. `n` is −1 or a whole number 0–255, else DOMAIN; `^0` is the identity |
| `abs(` `round(` `iPart(` `fPart(` `int(` | Each element |
| `[A]/2`, `[A]+1`, `[A]>[B]`, `2^[A]`, `sin([A])`, complex factors | DATA TYPE, as on TI. Use `.5[A]` or `[A][B]⁻¹` |

- It is the one scalar grammar with its precedence: `-[A]²` is `-([A]²)`, and names, literals, Ans and groups
  such as `([A]+[B])⁻¹` multiply without a sign. `[A]⁻¹ᵀ` and `[A]ᵀ⁻¹` both work.
- An element comes only from a name or Ans: `([A]+[B])(1,2)` is SYNTAX.
- Each sign acts on the value before it: `[A]²³` is `([A]²)³`. [Powers](expression-rules.md#powers).

## Functions

| Entry | Result |
|---|---|
| `det(m)` | Determinant of a square matrix |
| `mᵀ` | Rows and columns swapped; on an empty Home line it takes Ans |
| `dim(m)` | `{rows columns}`. `{r,c}→dim([A])` resizes: kept elements stay in place, new ones are 0 |
| `identity(n)`, `randM(r,c)` | Sizes are whole numbers 1–99, else INVALID DIMENSION |
| `augment(m,m)` | Columns side by side; different row counts are DIMENSION MISMATCH |
| `cumSum(m)` | Running totals down each column |
| `ref(m)`, `rref(m)` | Row echelon forms. More rows than columns is INVALID DIMENSION |
| `rowSwap(m,a,b)`, `row+(m,a,b)` | Swap rows; add row a to row b |
| `*row(k,m,a)`, `*row+(k,m,a,b)` | Multiply row a; add k·row a to row b. A missing row is INVALID DIMENSION |

`randM(` gives whole numbers −9 to 9 from MI-84's [own generator](random-functions.md), not TI's stream.
`dim(`, `cumSum(` and `augment(` take lists too. `dim([A])` is an ordinary [list](list-arithmetic.md), so
`dim([A])*2` and `sum(dim([A]))` work.

**Commands** answer `Done`, leave Ans alone, and are a Home entry of their own; anywhere else they are SYNTAX.

| Command | Stores |
|---|---|
| `Fill(value,[A])` | The value in every element of an existing matrix |
| `Matr►list(m,L1,L2…)` | Columns from the first on. Extra lists stay unchanged, extra columns are left out |
| `Matr►list(m,column,L1)` | One column |
| `List►matr(L1,{1,2}…,[A])` | Lists as columns. Shorter ones end in 0 |

`Matr►list(` targets are `L1`–`L6` or list names; a new name is created. All targets change or none. `Fill(value,L1)`, the sorts and
`ClrList` follow the same rules: [list commands](list-arithmetic.md#commands).

```text
rref(augment([A],[B]))     [A]⁻¹[B]     Σ(det([[X,1][1,X]]),X,1,3)     List►matr(L1,L2,[C])
```

## Precision and limits

- Results keep 34 digits; products and elimination work with 50. Elimination picks the largest pivot.
- **One rule for zero:** when a subtraction in `det(`, `⁻¹`, `ref(` or `rref(` leaves at most 10⁻¹² of the larger
  operand, the rest is 0. A column without a pivot then gives determinant 0 or SINGULAR MATRIX. So `[[1/3,2/3][1,2]]`
  is singular, `[[1,1][1,1+10⁻¹¹]]` is not, and small numbers alone never are. Rows that agree in 12
  digits count as dependent even if they are not.
- Products, and the inverse's own side, drop only rests below 10⁻²⁸ of their terms. `[A]⁻¹[A]` shows a
  clean identity for ordinary matrices; a badly conditioned one can still show small remainders.
- A result over 99 rows or columns is INVALID DIMENSION, over 400 elements MEMORY. This is checked before any
  of it is made.
- Work counts toward the [limits](numerical-calculus.md#long-calculations). Home entries with a matrix over 36
  elements, `identity(` or `randM(` run away from the game thread; ON or Clear stops them. A stopped or failed
  entry changes no matrix, list, Ans or random state. In a field or cell, `det([A]^255)` of a 20×20 matrix is over the limit.

## Reference and known differences

Compared with the ti84calc.com simulator (OS unknown), not with hardware. TI-RG-CE for syntax.

- The guide prints `matrix^power` as "elements raised to power"; the simulator multiplies matrices, and so does MI-84.
- The simulator keeps a difference of 10⁻¹⁰ and drops one of 10⁻¹². The exact cutoff is unknown.
- Its own rounding shows, for example `fPart(` of an inverse gives −1 for −2. MI-84 does not copy that.
- `[A]ᴇ2` is in the guide and not in MI-84. F3 MTRX templates are unavailable.
