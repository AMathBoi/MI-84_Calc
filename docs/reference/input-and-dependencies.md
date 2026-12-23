# Input And Dependencies

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

# MI-84 Button Behavior Reference

This document explains what each physical button is intended to do, how it is used, and what each
menu contains. `BUTTON_MATRIX.md` remains the compact authoritative status table. This reference
does not claim that planned or deferred behavior is currently implemented.

## General input rules

- Normal is the default layer.
- `2nd` selects the blue legend for one non-modifier key. Pressing `2nd` again cancels it.
- `Alpha` selects the green legend for one non-modifier key. Pressing `Alpha` again cancels it.
- `2nd` then `Alpha` enables persistent A-LOCK, shown as a prefix in the gray mode header. Pressing
  Alpha again cancels it.
- Pressing the other modifier switches layers: Alpha then `2nd` selects 2nd, and 2nd then `Alpha`
  enables A-LOCK rather than silently acting like one-shot Alpha. A temporary 2nd command while
  A-LOCK is active returns to A-LOCK afterward.
- A non-modifier key always consumes the active one-shot layer, including an unavailable or
  no-function mapping. Shifted input never falls through to Normal.
- Menus use left/right to change tabs, up/down to move, Enter to select, Clear to cancel, and their
  displayed number or letter as a direct hotkey.
- A menu item ending in `...` opens another screen or parameter wizard.
- Every new menu, screen, prompt, template, indicator, and full-screen presentation is deferred
  until a visual review.

## Focused keyboard input, toolbar, help, hints and settings

Pure `input/CalculatorKeyboardInput.kt` + thin Minecraft bridge feed typed `CalculatorKey`/
`CalculatorCommand` dispatch; mouse-only stays complete. Controlled by Settings `keyboardInput`
(default on) and inactive while closed, unfocused, or in gameplay/text fields.

- **Focus & isolation**: Dedicated starts focused when enabled; sidecar starts unfocused (vanilla
  `1`–`9`/`Q`/`F`/`E` and recipe search untouched), focuses on body click or `Tab`, and blurs on
  slot/search/outside click. Never steals `Ctrl`/`Alt`/`Super`, `F2`, `F3`, or `F11`.
- **Tab / Keypad / Toolbar**: `Tab`/`Shift+Tab` traverse `Entry` → `Keypad` (all 50 keys via arrows
  + `Enter`/`Space`, amber outline) → toolbar (`Close`, `Help`, `Settings`, sidecar `Swap Side`,
  `Smaller`, `Larger`, `Reset`). Dedicated wraps; sidecar exits cleanly to vanilla inventory controls.
  `Escape` from Keypad/Toolbar returns to `Entry`; from `Entry` dismisses overlays then closes
  (dedicated) or blurs (sidecar). With `keyboardInput` off, `Tab` still reaches Toolbar.
- **Precedence & repeat**: (1) `Ctrl`/`Alt`/`Super`, (2) `Escape`, (3) focused Alpha/A-LOCK letters
  (`A`–`Z`) yield colliding printable bindings (`E`/`H`/`N`/`K` or rebound letters; Normal/2nd/unfocused
  and non-letter bindings unchanged), (4) `E`/`H`/`N`/`K` (yielding to recipe search), (5) rebindable
  shortcuts (`F6`=2nd, `F7`=Alpha, `Home`=Quit; `Clear`/views unbound), (6) special/numpad keys in
  `keyPressed` (suppressing paired `charTyped`), (7) `charTyped` (`0`–`9`, `.`, `,`, `+-*/^()`, `_`→`(−)`,
  `{`/`}`, `X`, Alpha `A`–`Z`). Arrows, `Backspace`, Normal `Delete` repeat; submit/modifiers/shortcuts/
  printable/Keypad activation do not. `Backspace` ([Editing And Lists](editing-and-lists.md)) keeps
  `A-LOCK`/modifiers.
- **Help, hints, settings & narration**: 2-tab Help (`Basics`/`Controls` + `Key Binds...`) opens
  once until dismissed (`helpDismissed`) and reopens from `?`. Hover/focus hints derive from
  `CalculatorKeyBindings` (marking deferred actions unavailable; [CATALOG](catalog.md) is `2nd+0`),
  update live after rebinding/unbinding, and keep keypad art static. 3-tab Settings (`Theme`/`Layout`/
  `Input`) fit 720p/GUI 3 (colorway, presentation, dock, size, badge, `Reset Layout`, keyboard input,
  hints, quiet click sound, reduce motion, first-open help, `Key Binds...`). `CalculatorNarration`
  exposes deterministic view/modifier/focus titles and usages for widget and badge.

## Deferred-surface dependency index

The detailed sections below define the tabs, items, and use of each planned surface. This index
records the prerequisite subsystem and confirms the visual gate without repeating each item list.

| Surface | Required foundation | Visual-review rule |
|---|---|---|
| STAT EDIT/CALC/TESTS | Lists first; statistics and parameter validation per operation | Review the list editor, each menu, and each parameter wizard separately |
| MATH/NUM/CMPLX/PROB/FRAC | Evaluator primitives; MathPrint only for templates that need it | Review tabs, unavailable rows, and every template before exposure |
| APPS | A deliberately designed application storage and lifecycle, or an explicit unsupported decision | First review the empty state; review launching only after the subsystem exists |
| PRGM EXEC/EDIT/NEW and command tabs | Program and string storage, editor, interpreter, and I/O model | Review program lists, editor states, and command tabs separately |
| VARS/Y-VARS and F4 YVAR | Only typed variables backed by an implemented memory/graph domain | Review category tabs, unavailable rows, and selection return behavior |
| STAT PLOT | Stable lists and graph-plot rendering | Configuration plus Scatter/Line rendering are reviewed and implemented; distribution renderers remain separately gated |
| TBLSET and TABLE | Table settings/evaluation using graph functions | Approved and implemented with signed Auto rows, Auto/Ask entry, scrolling, editable Y headers, and error cells |
| FORMAT | Graph renderer support for every option shown | Do not display decorative settings that have no runtime effect |
| Graph CALC | Numerical methods and interaction state | Implemented: [CALC on the graph](graph-calc.md) |
| INS indicator | Insert/overwrite editor state | Reviewed and implemented as a blinking underscore cursor in insert mode |
| A-LOCK indicator | General scalar Alpha input | Reviewed and implemented 2026-07-26 |
| LINK | A safe transfer format and local or remote transport | Review SEND and RECEIVE only after the transport is defined |
| LIST | Typed list values, storage, evaluator operations, and editor | Review NAMES/OPS/MATH and list-editor states separately |
| TEST/LOGIC/CONDITIONS | Relational and numeric-Boolean evaluator support | Reviewed and implemented; CONDITIONS serves [piecewise functions](piecewise.md) |
| ANGLE | Angle tokens/conversions and current angle-mode semantics | Reviewed; all eight rows implemented |
| DRAW/POINTS/STO | Graph overlay state plus picture/GDB storage for STO | Review drawing interactions separately from storage menus |
| DISTR/DRAW | Numerically validated distribution functions; graph shading for DRAW | Numeric tab [implemented](distributions.md); shading separate |
| MATRIX | [Typed matrices](matrices.md), storage, editor | NAMES/MATH/EDIT implemented; templates remain |
| RCL | Typed scalars, lists, Y functions, Window/Zoom | Implemented for these: [RCL](recall.md); each later domain adds its own |
| MEM | Persistence ownership and recovery behavior for each item | Review reporting, confirmation, destructive, archive, and grouping flows separately |
| OFF/ON | LCD power state distinct from overlay visibility | Review wake, cancellation, header, and inventory reopen behavior |
| F1/F2/F3/F4 and Alpha fraction template | Approved token/template primitives; matrices for F3 | F1/F2/F4 and the direct Alpha fraction shortcut are implemented; F3 waits for matrix templates |
| F5 SPECIAL | A specific implemented context such as graph interaction or program editing | Define that context's exact items here, then review it before implementation |
| Numeric Solver / Alpha Enter SOLVE | Solver domain and screen | [Implemented](numerical-solving.md); SOLVE does nothing elsewhere |

