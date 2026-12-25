# Inventory integration

MI-84 1.1 accounts for supported mods' buttons, tabs, slots and icons around the player inventory.
It also supports selected replacement inventories and separates calculator input from movement and
sorting actions. All integrations on this page are optional, with no bundled or compile-time mod
dependency. JEI, REI and EMI use [separate viewer plugins](item-viewers.md).

See the [tested-mod list](../mod-compatibility.md) for versions, test coverage and workarounds.

## Widget detection and placement

Before each frame, `InventoryControls` reads the open inventory's widgets, including nested widgets.
`ModControls` retains visible controls that extend outside the inventory. A full-inventory grouping
widget contributes its children instead of blocking the entire screen.

The calculator can shrink, move within its side, use the other side or open in its own screen. The
badge moves along its chosen corner. Automatic placement considers the space beside foreign controls.
`ShownControls` remembers controls that have appeared until the calculator or inventory is reopened.
This prevents hover-only controls from repeatedly moving the calculator as the pointer crosses them,
although their first appearance can require one adjustment.

**Settings > Layout > Avoid Mod Buttons** controls this behavior (`avoidModControls`, enabled by
default). When disabled, users can place the calculator through Swap Side, dragging and badge settings.

## Adapters for custom controls

`compat/InventoryModAdapters.kt` reads supported custom controls through members looked up by name.
Adapters are initialized for installed mods when the first inventory opens. Missing or incompatible
members disable that adapter and produce one log message; the rest of the calculator continues working.
Upstream mod updates therefore require checking these member names against the published JAR.

| Mod | License | Members used | API stability |
|---|---|---|---|
| Inventory Profiles Next | AGPL-3.0 | `ContainerScreenEventHandler.getWidgetPoints`; libIPN rectangle edges | Internal |
| Inventory Tabs | LGPL-3.0 | `TabManager.currentScreen`, `tabs`, `tabPositions`, `currentPage`; `isHidden`, `getMaximumPage`, `getTabArea`, `getPageButton` | Internal |
| Polymorph | LGPL-3.0 | `PolymorphWidgets.getInstance`, `getCurrentWidget`; `IRecipesWidget.getSelectionWidget`; `SelectionWidget.getOutputWidgets` | Published `api` package |
| Trinkets | MIT | `TrinketsApi.getPlayerSlots`, `SlotGroup.getSlotId`; `TrinketScreen` group area, recipe book and handler; `TrinketPlayerScreenHandler` slot width | Public slot API plus internal screen members |

Expandable areas, such as Trinkets rows and Polymorph result choices, are reserved before opening
where possible. These expansion areas affect fitting without choosing the automatic side. Trinkets'
fixed columns to the left of the inventory do contribute to that choice.

## Replacement screens

`ReplacementInventory` explicitly lists the screens that receive a calculator. It does not attach to
arbitrary chests, machines or backpacks. If required members are unavailable, the affected screen is
logged once and left without a docked calculator; vanilla inventory integration is preserved.

| Mod | License | Screen and members used | API stability |
|---|---|---|---|
| Inventorio | All rights reserved | `InventorioScreen`; `InventorioNetworking.getInstance`, `c2sOpenInventorioScreen` | Internal |
| Accessories | MIT | `AccessoriesScreen`; panel `getStartingPanelX`, `getPanelWidth`, `getPanelHeight`, `topPos`; `targetEntityDefaulted`; `AccessoriesMenu.maxScrollableIndex`; `AccessoriesClient.attemptToOpenScreen` | Internal |

The server opens these replacement screens. Returning from Help, Settings or the separate calculator
first opens the normal inventory, then `InventoryReturn` requests the replacement screen. A carried
stack returns to the inventory during the transition.

Accessories' Experimental layout (`AccessoriesExperimentalScreen`) has no supported bounds and does
not receive a docked calculator. Close it with its own shortcut, then open MI-84 during gameplay.

## Mouse, keyboard and movement

`MouseHandlerMixin` and `KeyboardHandlerMixin` intercept calculator input before inventory handlers:

- Presses on the calculator, toolbar or badge include their matching release and drag. Scrolling is
  also consumed there, with the [viewer-search exception](item-viewers.md#input-ownership) described separately.
- Focused calculator keys are consumed, except modifiers, unused function keys, F3 combinations and
  Minecraft's screenshot, full-screen and narrator shortcuts. Key releases are forwarded so held
  keys can clear correctly, and modifiers remain available to gestures outside the calculator.

The inventory receives its close key and Tab when focus leaves the calculator. If a stack is dragged
from the inventory and released over MI-84, `AbstractContainerScreenMixin` leaves it on the pointer.

InvMove reads movement keys directly. `InvMoveSupport` registers a module through its public API
(`InvMove.registerModule`, `Module`, `ModuleConfig`; LGPL-3.0) to pause movement while the calculator
has focus or one of its own screens is open.

## Coverage and remaining limits

Testing used real clicks and keys at 1920×1080, GUI scale 3, with the calculator on both sides.
Combined button and adapter profiles were also checked at 1280×720. At that size, automatic sizing
may choose the separate screen; size 1 can fit beside the inventory. Exact per-mod coverage is in
the [compatibility list](../mod-compatibility.md).

Polymorph's choices can slightly shift a right-docked calculator and overlap Inventory Tabs' last
tab. IPN's layout editor displays the calculator behind it without allowing calculator input.
Unrecognized custom drawing has no detectable bounds; manual placement remains available.
