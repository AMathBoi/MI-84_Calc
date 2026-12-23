# Drawing And System

[Reference index](../../BUTTON_REFERENCE.md). Retained 0.3 behavior and intended surfaces;
planned rows are not implementation claims. Current status is in [the matrix](../../BUTTON_MATRIX.md).

#### 2nd Prgm: DRAW

**DRAW** contains `ClrDraw`, `Line(`, `Horizontal`, `Vertical`, `Tangent(`, `DrawF`,
`Shade(`, `DrawInv`, `Circle(`, `Text(`, and `Pen`.

**POINTS** contains `Pt-On(`, `Pt-Off(`, `Pt-Change(`, `Pxl-On(`, `Pxl-Off(`,
`Pxl-Change(`, and `pxl-Test(`.

**STO** contains `StorePic`, `RecallPic`, `StoreGDB`, and `RecallGDB`.

#### 2nd Vars: DISTR

All 17 functions and their forms: [probability distributions](distributions.md).

**DRAW** contains `ShadeNorm(`, `Shade_t(`, `Shadeχ²(`, and `ShadeF(`: [drawings](drawings.md).

#### 2nd x⁻¹: MATRIX

NAMES, EDIT and the editor: [matrices](matrices.md). MATH: [matrix operations](matrix-operations.md).

#### 2nd sto→: RCL

Copies a stored value or function text to the cursor: [RCL](recall.md).

#### 2nd +: MEM

1. `About`
2. `Mem Management/Delete...`
3. `Clear Entries`
4. `ClrAllLists`
5. `Archive...`
6. `UnArchive...`
7. `Reset...`
8. `Group...`
9. `Ungroup...`

Destructive items require confirmation and must be implemented separately from persistence-format
changes.

#### 2nd On: OFF

Turns off the LCD while retaining calculator memory. Normal On wakes it. Closing the Minecraft
inventory and turning off the calculator are different operations.

