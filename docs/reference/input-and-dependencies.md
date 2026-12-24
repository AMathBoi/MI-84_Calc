# Input and keyboard behavior

[Reference index](../../BUTTON_REFERENCE.md) · [Key-by-key status](../../BUTTON_MATRIX.md)

These rules describe input layers, keyboard focus and navigation. Unavailable key actions consume
a one-shot modifier without running the normal key action.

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

## Related features

- [Menus and mathematical functions](math-menus.md), [CATALOG](catalog.md) and [RCL](recall.md)
- [Lists and editing](editing-and-lists.md), [statistics](statistics.md) and [distributions](distributions.md)
- [Matrices, editor and grid shortcut](matrices.md)
- [Graphs, tables and plot settings](graph-views.md), [graph analysis](graph-calc.md) and [modes](screens-and-modes.md)
- [Numeric Solver](numerical-solving.md) and [piecewise functions](piecewise.md)
- [Unavailable apps, programs and related menus](apps-programs-vars.md)

The [feature summary](../../FEATURE_STATUS.md) lists release-wide limitations.
