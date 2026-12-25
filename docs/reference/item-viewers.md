# Recipe viewer integration

MI-84 1.1 integrates with JEI, REI and EMI through optional plugins. Each viewer receives the space
occupied by the calculator, toolbar and badge, and arranges its item list around those areas.
The [compatibility list](../mod-compatibility.md) records tested versions and user-facing limits.

## Plugin boundaries

The plugins live in `client/compat/jei`, `rei` and `emi`. Each is registered through its viewer's
entrypoint in `fabric.mod.json` and compiled against that viewer's API. Viewer dependencies are
neither bundled nor required. Their classes are loaded only when the corresponding viewer is present.

`CalculatorScreenAreas` supplies current rectangles on every query, so exclusions follow dragging,
resizing, toolbar changes and badge visibility. Each plugin also connects a `RecipeViewer` to
`RecipeViewerBridge`, which reports search focus, the item-list side where available, and fixed controls.

The badge and calculator avoid fixed viewer controls separately from the item list. These controls
must not depend on MI-84's position, because feeding the calculator's exclusions back into placement
would make the two layouts repeatedly displace one another. REI receives the calculator and expanded
toolbar as one combined exclusion. When EMI replaces JEI's lists, JEI's plugin reports no areas.

| Viewer | Item-list side used by placement | Fixed controls |
|---|---|---|
| JEI | Right | Bottom-left bookmark/history buttons; bottom-right search row |
| REI | Read from its setting | Favorites expansion, settings button and search row beneath the list |
| EMI | Unavailable through the integration; ties prefer left | Bottom-left settings and recipe-tree buttons |

If an installed viewer's API cannot be used, the integration logs the failure once and leaves that
viewer alone. Other calculator features remain available.

## Input ownership

`KeyboardHandlerMixin` applies `ui/SidecarInput` rules before other mods receive calculator input.
While the calculator has focus, viewer shortcuts such as R, U, A, Ctrl+O and Ctrl+F do not act on
items or change the viewer. While viewer search has focus, H, N, K and calculator typing yield to it.

`MouseHandlerMixin` clears calculator focus before forwarding an outside press. This lets viewers
restore the correct previous widget, including Creative's search field. Calculator presses are
normally hidden from other mods, together with their matching release and drag. One left click
without a carried stack is forwarded when viewer search has focus, allowing the viewer to release
that focus. Scrolling over the calculator, toolbar or badge never scrolls the inventory behind it.

## Layout limits

A large calculator beside an item list can leave very little room for the list and search field.
JEI's search field becomes narrow; REI behaves similarly with search below the list, and its page
number can overlap the page arrows. With a full-size calculator on the right, a Top Right badge can
remove the remaining REI list column. A different badge corner or calculator side avoids this.

The integration recognizes EMI's search field in its default centered position. A moved search
field or left-side list needs manual calculator placement. When EMI draws status effects above the
inventory, MI-84 still reserves their normal area beside it.

[Other inventory integrations](inventory-mods.md) cover buttons, slot groups, replacement screens
and movement/sorting mods.
