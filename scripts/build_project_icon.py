#!/usr/bin/env python3
"""Export a closeup of the original calculator's top with its graph open.

Requires Pillow. Run from any directory with: python3 scripts/build_project_icon.py
No generated illustrations or runtime asset modifications. The main icon uses
exact integer pixel scaling; the smaller export is filtered for readability.
"""
from pathlib import Path

from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
SHELL = ROOT / "mod/src/main/resources/assets/mi84_calc/textures/calculator/block_classic.png"
SCREENSHOT = ROOT / "docs/images/graph-v1.0.png"
OUTPUT = ROOT / "docs/branding"


def main():
    screenshot = Image.open(SCREENSHOT).convert("RGB")
    shell = Image.open(SHELL).convert("RGBA")
    assert shell.size == (160, 332), "Review the header crop before regenerating."
    assert screenshot.size == (600, 1040), "Review the screenshot crop before regenerating."

    # Use the complete real LCD (mode strip, graph and readout) in the original
    # shell. Keep its header, rounded corners, bezel and first row of keys.
    lcd = screenshot.crop((66, 85, 492, 337))
    shell.alpha_composite(lcd.resize((142, 84), Image.Resampling.NEAREST).convert("RGBA"), (9, 21))

    # Exact 3x scaling keeps every source pixel square and every text stroke the
    # same thickness. Fill most of the square with the top of the calculator.
    calculator = shell.resize((480, 996), Image.Resampling.NEAREST)
    native = Image.new("RGBA", (512, 512), "#25282b")
    native.alpha_composite(calculator, (16, 16))
    native = native.convert("RGB")

    OUTPUT.mkdir(parents=True, exist_ok=True)
    for size in (512, 256):
        icon = native if size == 512 else native.resize((size, size), Image.Resampling.LANCZOS)
        destination = OUTPUT / f"mi84-icon-{size}.png"
        icon.save(destination, optimize=True)
        print(destination.relative_to(ROOT))


if __name__ == "__main__":
    main()
