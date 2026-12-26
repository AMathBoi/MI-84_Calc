# Inventory mod compatibility

MI-84 1.1 supports the recipe viewers, inventory layouts and controls listed below. All are optional.
This page records the versions tested and the restrictions that matter when using them together.

Full matrix tests used Minecraft 1.21.1 Fabric (Loader 0.19.2, Fabric API 0.116.12, Java 21, Linux),
covering Survival and Creative inventories. Additional multi-version ports (`1.21.1-neoforge`,
`1.21.11-fabric`, `26.4.1-fabric` (`~26.4`), `1.20.1-forge`, `1.20.1-fabric`) were verified with
available viewers and mods for each target. On **1.20.1 Fabric** with Inventory Profiles Next, use
Fabric Language Kotlin 1.14.4 and Fabric Loader 0.19.5+ (earlier FLK 1.13.11 crashes IPN at world
load even without MI-84). EMI has no release for 1.21.11 or 26.4.x.

Most checks were repeated on the final 1.1 calculator code. Entries marked **Earlier build** were
tested during 1.1 development and were not repeated after the final toolbar adjustment. They are
included for reference, with that narrower coverage. The release's icon and documentation update
does not change calculator behavior.

## Placement and input

The calculator chooses the side with more usable space and keeps that side while it fits. Nearly
equal spaces use a tie-breaker that accounts for a supported recipe viewer's item list. Dragging the
header or using **Swap Side** saves your side preference; **Reset Layout** restores automatic placement.

Supported buttons, tabs and slots are included in the layout. The calculator may shrink, move
within its side or use its own screen when space is tight. The badge also moves around obstacles;
choose its preferred corner in **Settings > Layout**.

The **Focused** label means typing goes to the calculator. Click outside it to return keyboard
input to the inventory or a viewer's search field. Calculator clicks, drags and scrolling are kept
separate from inventory actions.

## Recipe viewers

| Mod | Tested version | Coverage |
|---|---|---|
| Just Enough Items (JEI) | 19.76.1.484 | Final 1.1 code and packaged JAR |
| Roughly Enough Items (REI) | 16.0.799 | Final 1.1 code and packaged JAR |
| EMI | 1.1.24 | Final 1.1 code and packaged JAR; also tested with JEI |

Their item lists leave room for the calculator, toolbar and badge. With JEI and EMI installed
together, EMI supplies the lists. Typing in the calculator does not trigger viewer shortcuts, and
typing in viewer search does not trigger calculator shortcuts.

If you dock a large calculator on the same side as a list, the remaining list and search field can
be narrow. Use **Swap Side** or reduce the calculator's size. REI's page number can overlap its
arrows in this layout. With a full-size calculator on the right and a **Top Right** badge, REI's
list can disappear entirely; choose another badge corner.

EMI's moved search field and left-side list are not reported through the integration. Choose your
calculator side manually for those layouts. These alternative viewer settings were checked on
earlier 1.1 builds, rather than repeated in the final release checks.

## Buttons, tabs and extra slots

| Mod | Tested version | Coverage and notes |
|---|---|---|
| Trinkets | 3.10.0 | Final 1.1; expanded slot groups |
| Inventory Profiles Next | 2.2.6 + libIPN 6.6.3 | Final 1.1 layout/input checks; sorting checks on an earlier build |
| Inventory Tabs | 1.4.4+1.21 | Final 1.1 |
| Polymorph | 1.2.0+1.21.1 | Final 1.1; opening result choices can shift a right-docked calculator slightly |
| Chest Tracker | 2.6.7 | Final 1.1 |
| Waystones | 21.1.48 | Final 1.1; inventory button enabled |
| Patchouli | 1.21.1-93 | Final 1.1; inventory book button configured |
| Better Advancements | 0.4.3.21 | Final 1.1; inventory button enabled |
| Crafting Tweaks | 21.1.11 | Final 1.1; no added controls appeared in the tested player inventories |
| Better Recipe Book | 1.10.0-rc5 | Earlier build; an open book requires a smaller calculator on the right |
| Status Effect Bars | 1.0.6 | Earlier build; calculator used the left side while effects were visible |
| Traveler's Backpack | 10.1.41 | Earlier build; inventory icon checked, without docking on the backpack screen |

Polymorph's result choices can overlap Inventory Tabs' last tab. MI-84 does not reposition either
mod's controls. IPN's layout editor shows the calculator behind it, but the calculator does not
accept input while that editor is open.

## Replacement inventories

| Mod | Tested version | Coverage and notes |
|---|---|---|
| Inventorio | 1.11.0 | Final 1.1 code and packaged JAR; docking and restart checked |
| Accessories | 1.1.0-beta.54 | Final 1.1 code and packaged JAR; **Original** layout only |

Accessories' **Experimental** layout does not support a docked calculator. Close it with its own
shortcut, then press **H** during gameplay to open MI-84. Chests, machines and backpack screens
also have no docked calculator; close the container and use **H**.

## Movement, sorting and display mods

| Mod | Tested version | Coverage and notes |
|---|---|---|
| Mouse Tweaks | 2.26 | Final 1.1; calculator gestures do not transfer inventory items |
| Mouse Wheelie | 1.16.7 | Final 1.1; calculator gestures do not transfer inventory items |
| Item Scroller | 0.24.60 | Final 1.1; calculator gestures do not transfer inventory items |
| Inventory Essentials | 21.1.20 | Final 1.1; calculator gestures do not transfer inventory items |
| InvMove | 0.9.3 | Final 1.1 code and packaged JAR; movement paused during calculator input |
| AppleSkin | 3.0.6 | Final 1.1; tooltips may draw over the calculator |
| Controlify | 3.0.1 | Earlier build; mouse and keyboard only, no controller checks |
| ShulkerBoxTooltip | 5.1.9 | Earlier build; tooltips may draw over the calculator |
| Inventory HUD+ | 3.4.26 | Earlier build |
| Mod Menu | 11.0.5 | Earlier build |
| FancyMenu | 3.11.2 | Earlier build; dismiss its welcome window before using calculator controls |
| Inventory Item Groups | 1.5.3 | Earlier build |

With InvMove, holding **Space** on Help's focused **Done** button closes Help. Movement can then
resume in the inventory while the key is still held. Movement stays paused while Help remains open.

## Layout workarounds and limits

- Use **Swap Side**, drag the header or make the calculator smaller when a layout is crowded.
- Move the badge to another corner in Settings, or hide it with **K**. On Creative's Search tab,
  use a visible badge to open the calculator because **H** goes into search.
- Set **Inventory Open** to **Full Screen** to always use the calculator's separate screen.
- Turn off **Avoid Mod Buttons** if a mod's reported controls cause unsuitable placement.
- Controls drawn by an unrecognized mod may still overlap the calculator. Arbitrary modpack
  layouts have not been tested.
- A carried stack returns to the inventory when you open Help, Settings or the separate calculator
  screen. Minecraft notices can temporarily cover a right-docked calculator or Top Right badge.
- An upstream mod update can disable its adapter. MI-84 records the failure in the game log and
  keeps its other features available.

[Report a compatibility issue](https://github.com/AMathBoi/MI-84_Calc/issues) with both mod versions,
window size, GUI scale and steps to reproduce it. Implementation details are in the
[viewer integration reference](reference/item-viewers.md) and
[inventory integration reference](reference/inventory-mods.md).
