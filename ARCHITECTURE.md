# MI-84 architecture

MI-84 version 1.1 is a client-only Fabric mod for Minecraft 1.21.1 / Java 21 with Mojang mappings.
A shared `CalculatorSession` powers dedicated and inventory views with three colorways, focused input
and narration. Clean text uses a bundled TrueType font.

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

See the [source map](docs/source-map.md) for file ownership and
[button references](BUTTON_REFERENCE.md) for editing and view behavior.

## Input rules

Resolve physical modifiers first, then active-view overrides, the active layer's typed command,
direct transitions, and the active view controller. The controller remains the single entry point.
Normal mappings are exhaustive. Unsupported primary commands and shifted placeholders are explicit;
shifted inputs consume one-shot layers without falling through to Normal.

2nd/Alpha are normally one-shot. Repeating one cancels it; 2nd then Alpha enables session A-LOCK.
Alpha cancels A-LOCK; temporary 2nd returns to it. Pending 2nd/Alpha/A-LOCK is presented only in the
LCD status strip and cursor, never in keypad art. Quit returns Home, except that an active F1/F2/F4
overlay closes onto its editable origin.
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
  Check the sixth plot's RelFreq naming against TI's; do not rename persisted enum values.
- Presentation: whole physical pixels per texel (`pixelScale`), so 720p/GUI 3 draws at 2 px with exact
  inverse hit-testing; scissors go through pose-aware `CalculatorClip`. Control strips shift below
  vanilla's first toast slot (160×32). Small windows only clamp.
  `mi84_calc_ui_preferences.txt` (v1) has additive keys: unknown ones are ignored, malformed ones fall back, layout reset
  keeps all but placement and size, a newer version is read-only. Sidecar open state, focus and
  modifiers are not saved. Pure `ui/` models own focus, key hints, Help and narration.
- Sidecar space: `InventorySpaceReader` turns container bounds, recipe book and effects into
  `ui/SidecarSpace`. `CalculatorScreenAreas` alone gives the calculator's own live rectangles.
  Attachment is limited to vanilla inventories and [supported replacement screens](docs/reference/inventory-mods.md).
  [Viewer plugins](docs/reference/item-viewers.md) and foreign-control adapters provide additional layout bounds.
- Placement (`ui/InventoryArrangement`): AUTO chooses the wider usable side when opened, rebuilt or reset,
  and retains it while it fits. The badge does not influence this choice. Width differences up to 8 units
  are ties, resolved by viewer-list avoidance, scale, foreign-control clearance and then left.
  Dragging or Swap Side pins the side. A moved AUTO layout from 1.0 retains its old rule through
  `autoRule=v1.0`, independent of badge corner. The badge moves around obstacles without forcing a side change.
- Toolbar presses preserve keyboard focus. Calculator and badge gestures consume the corresponding
  press, drag, release and scroll; stacks released over the calculator remain on the pointer.
- Focused calculator input is intercepted before other mods, including Creative search character handling.
  Otherwise Creative search receives all keys except Tab.
- Renderers normally only read state. The Home overflow hides off-LCD rows; keep it non-destructive.

## Extending the calculator

1. Update [BUTTON_MATRIX.md](BUTTON_MATRIX.md) before changing button behavior; specify all affected
   views, modifier consumption, origin return and cancellation.
2. Add a typed command/override; implement in the owning controller/domain, never the widget.
3. Add meaningful mapping, transition and domain regressions. Characterize untested behavior before
   moving it. Validate new tokens in Home, Y=, tables and stored expressions.
4. Run `./gradlew check build`, then try the change in the game, in the dedicated screen and in both inventories.
5. Update the owning reference only.

Widget must remain <=300 lines; input/controller/ui may not import Minecraft. Gradle's
`verifyCalculatorArchitecture` enforces these boundaries and release-document version markers.
A file nearing 700 lines needs review.

## Release gate

Set `mod_version` plus matching README/status/changelog markers. Reconcile affected button contracts
and scope, run `./gradlew clean check build` and `git diff --check`, inspect remapped JAR version,
client environment, license/icon/assets, and complete affected in-game QA. Check ordinary inventory
close/reopen, settings reload and legacy persistence when affected. A local JAR is not a published
release. Tags, uploads and publishing require explicit release authorization.
