# Random functions

R2B contract for `rand`, `randInt(`, `randNorm(`, `randBin(` and `randIntNoRep(`. Keys: [math menus](math-menus.md#prob).
Lists: [editing and lists](editing-and-lists.md). Errors: [Home errors](home-errors.md).

## Functions

They are in MATH PROB and [CATALOG](catalog.md). The optional count makes a list, even when it is 1.

| Entry | Value |
|---|---|
| `rand`, `rand(count)` | Between 0 and 1, never either |
| `randInt(lower,upper[,count])` | Whole numbers, ends included; the ends may be given in either order |
| `randNorm(mean,deviation[,count])` | Normally distributed; a negative deviation is accepted and 0 gives the mean |
| `randBin(trials,probability[,count])` | Successes in that many trials |
| `randIntNoRep(lower,upper[,count])` | A list of different whole numbers; without a count, all of them shuffled |

- One value is an ordinary real operand: `10rand`, `rand5` and `rand+rand` (two draws) work. A counted one is a
  [list operand](list-arithmetic.md): `rand(5)→L1`, `rand(3)+1`, `mean(randInt(1,6,50))`.
- Every value of an entry is drawn from left to right. `Ans`, recall and a changed display format show the
  value that was drawn; they never draw again.

| Error | Cause |
|---|---|
| `DOMAIN` | Count, trials or an end that is not whole; count or trials below 1; probability outside 0–1; more elements than `randIntNoRep(` has |
| `INVALID DIMENSION` | A list longer than 999. `randIntNoRep(1,1EE12,5)` is fine: the interval itself is never written out |
| `ARGUMENT` | A wrong number of arguments |
| `DATA TYPE` | A complex argument or seed, a list as seed, `sum(randInt(1,6))` |
| `MI-84: NOT SUPPORTED` | An end beyond ±10^18 (TI itself holds 14 digits) |
| `MI-84: TOO LONG` | More draws than one entry may make: each value and each `randBin(` trial is one step of the [work limit](numerical-calculus.md#long-calculations) |
| `MI-84: LIST FORM` | Lists as arguments |

Arguments are checked before the first draw. An entry with `randBin(` runs like nDeriv(, so ON or Clear can stop it.

## Seed and sequence

- `seed→rand` starts the sequence that belongs to the seed; the answer is the number entered. The same seed
  gives the same numbers in all five functions. A new calculator starts with seed 0, and `0→rand` restores that.
- Only the size of the whole part of a seed counts: `-7.9` is `7`. The reference simulator does the same.
- **The numbers are not TI's.** MI-84 uses its own generator (SplitMix64, `CalculatorRandom`), apart from the
  game's. The same seed on a TI calculator gives other numbers.
- `CalculatorRandomMemory` keeps the 64-bit state in `mi84_calc_random.txt`, so the sequence goes on after a
  restart. Older versions have no such file. A missing or unreadable one means seed 0 and affects no other file.

## Who draws

An evaluation draws from a copy of the state in its snapshot. The owner stores the new state together with
the result, so a refused, stopped or abandoned entry uses up nothing and changes no store.

| Place | Rule |
|---|---|
| Home entry, STAT Edit cell or `{...}` header, Ask X, a solver value or bounds | Draws once when it is committed; the state is saved once |
| Graph, TRACE, TABLE, WINDOW, TblStart/ΔTbl | A fixed function of state, expression and X. Redrawing changes nothing and nothing is saved |
| The solver's search | Its own copy, so the same search gives the same end |

The next committed draw therefore changes a random graph. Two Y functions with the same text show the same
values; both rules are MI-84's own.

## Long lists on Home

A list too tall for the LCD ends in `...`. [Long answers](list-arithmetic.md#long-answers-on-home) owns how rows break.
Store the list and open STAT Edit to see every element.

## Reference

Compared with the ti84calc.com simulator (OS unknown), not with hardware. TI-RG-CE PDF pp.67–68
(syntax), TI-GSG-CE-570 PDF pp.48–49 (seeds). Not blanket parity:

- With STAT WIZARDS on, TI opens an entry form for these functions; MI-84 always pastes the text.
- The simulator accepts lists as arguments (`randInt({1,2},6)`); MI-84 does not. `randM(`: [matrix operations](matrix-operations.md).
- A formula in a STAT Edit header (`rand(5)`) is refused; use `rand(5)→L1`.
