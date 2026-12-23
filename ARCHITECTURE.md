# MI-84 architecture

MI-84 version 1.0 is a client-only Fabric mod for Minecraft 1.21.1 / Java 21 using official
Mojang mappings. One shared `CalculatorSession` is presented by a dedicated screen or an inventory
sidecar with three colorways, focused keyboard input, a collapsible toast-safe toolbar, Help/Settings
and narration. Optional Clean typography uses bundled TrueType text in the same geometry.

## Ownership and flow

`Mi84_calcClient` → `CalculatorScreen` or `CalculatorInventorySidecar` → `CalculatorWidget` →
typed `CalculatorInputEvent` → `CalculatorSession.controller.dispatch` → per-view controllers/domain
stores → renderers → widget.

| Layer | Owns | Must not own |
|---|---|---|
| Client integration | Screen/inventory hooks, rebindable N/H/K, badge, close keys, lifecycle | Calculator evaluation |
| Presentation layout | Pure fit/fallback, integer pixel scale, clamping, control bounds, drag/resize | Minecraft types, saving |
| Widget | Drawing a frame, inverse hit-testing, drag/control activation, input forwarding | Menus, expressions, domain rules |
| UI preferences | Versioned dock/size/placement/badge/colorway store via `CalculatorPersistence` | Calculator data |
| Shell/LCD text | Static colorway shell art, runtime version, edge hover/physical press; pixel or bundled Clean LCD faces | Modifier-driven key art, behavior |
| Input | 50 stable key identities, geometry, Normal/2nd/Alpha command resolution | Behavior inferred from label text |
| Controllers | Dispatch, transitions, menu/editor navigation, trace/zoom/table operations | Minecraft GUI imports or rendering |
| UI state | Transient modifiers, cursors, menus, selection, Ask values, trace/zoom state | Saved calculator content |
| Renderers | Status strip, LCD, structured math, tables, menus and graph drawing from state | Key routing or persistence ownership |
| Domain/memory | Evaluation, typed values, persistent settings/data | Widgets or Minecraft GUI dependencies |
| Persistence | Logged temp-file writes and replacement, last-good-file preservation | Silent destructive migration |

[Source map](docs/source-map.md) gives exact owners. [Button references](BUTTON_REFERENCE.md)
contain editing/view behavior.

## Input rules

Resolve physical modifiers first, then active-view overrides, the active layer's typed command,
direct transitions, and the active view controller. The controller remains the single entry point.
Normal mappings are exhaustive. Unsupported primary commands and shifted placeholders are explicit;
shifted inputs consume one-shot layers without falling through to Normal.

2nd/Alpha are normally one-shot. Repeating one cancels it; 2nd then Alpha enables session A-LOCK.
Alpha cancels A-LOCK; temporary 2nd returns to it. Pending 2nd/Alpha/A-LOCK is presented only in the
LCD status strip and cursor; keypad art and legends never change with modifier state. Quit normally returns Home, except that an active
F1/F2/F4 overlay closes while retaining its underlying editable origin.
Focused computer-keyboard entry uses a pure adapter (`input/CalculatorKeyboardInput.kt`) plus
thin Minecraft bridge feeding the same typed `CalculatorKey`/`CalculatorCommand` dispatch, with
distinct token-aware `CalculatorCommand.Backspace`; see
[input rules](docs/reference/input-and-dependencies.md).

## Domain and data contracts

- Existing persistence filenames/formats remain compatible. New stores use `CalculatorPersistence`.
  Format changes need a migration and tests, apart from structural moves.
- Scalar A–Z/θ values support real and rectangular complex data. Legacy display-memory X imports
  when absent from scalar storage; real X continues to mirror the old `x` line.
- Preserve raw `Ans`/list precision independently of formatted display. Home retains at most 1,000
  history entries; Clear hides history without deleting retained data. Lists cap at 999 elements.
- All evaluation returns typed values through one shared evaluator, and tokens come from one registry
  whose stored spellings are save-file text: [values and tokens](docs/reference/values-and-tokens.md).
  [Errors](docs/reference/home-errors.md) are session-only.
- One scalar parser serves both types: real operands use the real rules, and the mode only decides what
  happens without a real result. Keep angle/pole rules. Only [piecewise](docs/reference/piecewise.md) conditions read intervals.
- Calculus, solving and the Numeric Solver may run long: a worker reads an immutable `CalculationSnapshot` within one
  `CalculationWork` limit; only the client tick applies the outcome, whole or not at all:
  [long calculations](docs/reference/numerical-calculus.md#long-calculations).
- Window `Xres` must be an exact integer in 1..8. Trace/zoom math is outside rendering.
  Graph segments crossing undefined or pole-like midpoint samples must not be joined.
- Only Scatter/Line stat plots currently render. Other types remain explicitly deferred.
  Resolve the sixth plot's RelFreq naming against TI's normal-probability plot first; do not rename persisted enum values.
- Presentation: whole physical pixels per texel (`pixelScale`), so 720p/GUI 3 draws at 2 px with exact
  inverse hit-testing; scissors go through pose-aware `CalculatorClip`. Control strips shift below
  vanilla's top-right toast slot (160×32 GUI units) when they would overlap it, and report unavailable
  or fallback actions honestly. A small window clamps scale/position without rewriting preferences. The UI preference file (`mi84_calc_ui_preferences.txt`, v1) uses additive
  keys (`CalculatorUiPreferences`), ignores unknown ones, falls back per malformed key, keeps all but placement and size across layout reset, and is read-only when a newer
  version is found. Sidecar open state, focus and modifiers are session-only. Pure `ui/` models own Tab/Keypad/Toolbar focus, typed-contract key hints, Help
  content, and deterministic narration without Minecraft imports.
- Inventory sidecar: toolbar presses bypass vanilla focus, so typing stays where it was. A press consumed by the calculator or badge suppresses
  its matching release (vanilla would throw a carried stack) and ends the screen's drag state.
- Creative routes characters itself, so one client mixin offers them to the focused calculator first.
  On its Search tab nothing reaches search while the calculator is focused; otherwise every key but
  Tab is search text.
- Renderers normally only read state. The Home overflow operation hides off-LCD rows; keep it
  non-destructive until refactored with characterization tests.

## Extending the calculator

1. Update [BUTTON_MATRIX.md](BUTTON_MATRIX.md) before changing button behavior; specify all affected
   views, modifier consumption, origin return and cancellation. Keep deferrals.
2. Add a typed command/override; implement in the owning controller/domain, never the widget.
3. Add meaningful mapping, transition and domain regressions. Characterize untested behavior before
   moving it. Validate new tokens across Home, Y=, tables and relevant stored expressions.
4. Run `./gradlew check build`, then try the change in the game, in the dedicated screen and in both inventories.
5. Update the owning reference/status only; do not duplicate behavior.

Widget must remain <=300 lines; input/controller/ui may not import Minecraft. Gradle's
`verifyCalculatorArchitecture` enforces these boundaries and release-document version markers.
A file nearing 700 lines warrants an ownership review, not an automatic split.

## Release gate

Set `mod_version` plus matching README/status/changelog markers. Reconcile affected button contracts
and scope, run `./gradlew clean check build` and `git diff --check`, inspect remapped JAR version,
client environment, license/icon/assets, and complete affected in-game QA. Check ordinary inventory
close/reopen, settings reload and legacy persistence when affected. A local JAR is not a published
release. Tags, uploads and publishing require explicit release authorization.
