#!/usr/bin/env python3
"""Reproducibly build and validate MI-84's bundled Clean typography TTF subsets.

Upstream source: DejaVu Fonts 2.37 (DejaVuSansMono.ttf & DejaVuSansMono-Bold.ttf),
redistributed under the Bitstream Vera + Arev + DejaVu public-domain license (see
`THIRD_PARTY_LICENSES.txt`). Subsets are renamed per the modification clause so
reserved trademark names ("Bitstream", "Vera", "Tavmjong Bah", "Arev") are not
used in the derived font name tables.

Usage:
  python3 scripts/build_clean_fonts.py --check             # validate bundled TTFs (no OS fonts needed)
  python3 scripts/build_clean_fonts.py                     # regenerate from DejaVu 2.37
  python3 scripts/build_clean_fonts.py --check-reproduce   # verify exact match against DejaVu 2.37
"""
from __future__ import annotations

import argparse
import copy
import hashlib
import io
import sys
from pathlib import Path

from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.subset import Options, Subsetter
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[1]
FONT_DIR = ROOT / "mod/src/main/resources/assets/mi84_calc/font"

# Fixed deterministic head timestamps (2026-12-21T00:00:00Z in Mac epoch seconds since 1904-01-01).
FIXED_TIMESTAMP = 3880627200

# ᵀ is left to the pixel font that every Clean font falls back to: its thin bar vanishes at GUI scale 2,
# and what remains looks like the mark for minutes.
EXTRA_CHARS = (
    "−–—×÷√πθΘΔΣ≤≥≠≈±∞"
    "→←↑↓↔▲▼◀▶►•·°□␣"
    "₀₁₂₃₄₅₆₇₈₉⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻ⁿˣʳ"
    "…‘’“”" "σȳχμ∫"
)

# x̄ is two characters in Unicode. LcdText draws it as this one from the private area.
X_BAR = 0xE000
# The sign of a negative number, from NegativeSign.kt: shorter and higher than the minus, whose right edge it keeps.
NEGATIVE = 0xE001

REQUIRED_CHARS = (
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    " +-*/=(){}[]^,.:;\"'?_<>!'|#&@~$`\\|"
    "−–×÷√πθΘΔΣ≤≥≠→↑↔►•·°□␣"
    "₀₁₂₃₄₅₆₇₈₉¹²³⁻ˣʳ▲▼◀▶↓σȳχμ∫\ue000\ue001"
)

UNICODES = sorted(set(range(0x20, 0x7F)) | set(range(0xA0, 0x100)) | {ord(c) for c in EXTRA_CHARS} | {X_BAR, NEGATIVE})

# A seventh of the height of a capital letter, as in the pixel font.
NEGATIVE_RISE = 213

RESERVED_WORDS = ("bitstream", "vera", "tavmjong", "arev")

SPECS = [
    {
        "source": "DejaVuSansMono.ttf",
        "source_sha256": "b5babc084554ebdd142fe099d8b7c573ff161738bca913723d3e84f5c3df1c78",
        "output": FONT_DIR / "mi84_clean_mono.ttf",
        "family": "MI84 Clean Mono",
        "subfamily": "Regular",
        "full_name": "MI84 Clean Mono",
        "ps_name": "MI84CleanMono-Regular",
        "unique_id": "MI84 Clean Mono 1.0 (subset of DejaVu 2.37)",
    },
    {
        "source": "DejaVuSansMono-Bold.ttf",
        "source_sha256": "738db66c1f30008ddc331e46ba373f0b28c9455f54f0174e4aee670d6999193a",
        "output": FONT_DIR / "mi84_clean_mono_bold.ttf",
        "family": "MI84 Clean Mono",
        "subfamily": "Bold",
        "full_name": "MI84 Clean Mono Bold",
        "ps_name": "MI84CleanMono-Bold",
        "unique_id": "MI84 Clean Mono Bold 1.0 (subset of DejaVu 2.37)",
    },
]


def rename_font(font: TTFont, spec: dict) -> None:
    name_table = font["name"]
    replacements = {
        1: spec["family"],
        2: spec["subfamily"],
        3: spec["unique_id"],
        4: spec["full_name"],
        5: "Version 1.0; subset of DejaVu 2.37",
        6: spec["ps_name"],
        16: spec["family"],
        17: spec["subfamily"],
    }
    # Keep only standard Unicode/Windows/Mac naming records, replacing font-name IDs cleanly.
    kept = []
    for record in name_table.names:
        if record.nameID in replacements:
            record.string = replacements[record.nameID]
            kept.append(record)
        elif record.nameID in (0, 7, 8, 9, 10, 11, 12, 13, 14):
            # Keep copyright/license/vendor attribution untouched.
            kept.append(record)
    name_table.names = kept


def add_x_bar(font: TTFont) -> None:
    """Draw x̄ like ȳ, with the x in the place of the y. Every letter of the font is equally wide."""
    names = font.getBestCmap()
    y, y_bar = names[ord("y")], names[ord("ȳ")]
    x_bar = copy.deepcopy(font["glyf"][y_bar])
    [letter] = [part for part in x_bar.components if part.glyphName == y]
    letter.glyphName = names[ord("x")]
    font["glyf"]["x_bar"] = x_bar
    font["hmtx"]["x_bar"] = font["hmtx"][y_bar]
    for table in font["cmap"].tables:
        if table.isUnicode():
            table.cmap[X_BAR] = "x_bar"


def add_negative(font: TTFont) -> None:
    minus = font.getBestCmap()[ord("−")]
    line = font["glyf"][minus]
    pen = TTGlyphPen(None)
    left, bottom, top = line.xMin + (line.xMax - line.xMin) * 2 // 5, line.yMin + NEGATIVE_RISE, line.yMax + NEGATIVE_RISE
    pen.moveTo((left, bottom))
    for corner in ((left, top), (line.xMax, top), (line.xMax, bottom)):
        pen.lineTo(corner)
    pen.closePath()
    font["glyf"]["negative"] = pen.glyph()
    font["hmtx"]["negative"] = (font["hmtx"][minus][0], left)
    for table in font["cmap"].tables:
        if table.isUnicode():
            table.cmap[NEGATIVE] = "negative"


def subset_bytes(source_path: Path, spec: dict) -> bytes:
    font = TTFont(source_path, recalcTimestamp=False)
    add_x_bar(font)
    add_negative(font)
    opts = Options()
    opts.layout_features = ["*"]
    opts.name_IDs = ["*"]
    opts.hinting = True
    opts.desubroutinize = False
    opts.recalc_timestamp = False
    subsetter = Subsetter(options=opts)
    subsetter.populate(unicodes=UNICODES)
    subsetter.subset(font)
    rename_font(font, spec)
    font["head"].created = FIXED_TIMESTAMP
    font["head"].modified = FIXED_TIMESTAMP
    buf = io.BytesIO()
    font.save(buf)
    return buf.getvalue()


def check_bundled() -> int:
    errors = []
    for spec in SPECS:
        out: Path = spec["output"]
        if not out.is_file():
            errors.append(f"missing bundled font: {out.relative_to(ROOT)}")
            continue
        font = TTFont(out)
        cmap = font.getBestCmap()
        missing = [c for c in REQUIRED_CHARS if ord(c) not in cmap]
        if missing:
            errors.append(f"{out.name}: missing glyphs: {''.join(missing)}")
        for name_id in (1, 4, 6):
            val = font["name"].getDebugName(name_id) or ""
            lowered = val.lower()
            for word in RESERVED_WORDS:
                if word in lowered:
                    errors.append(f"{out.name}: nameID {name_id} contains reserved word {word!r}: {val!r}")
        full_name = font["name"].getDebugName(4)
        if full_name != spec["full_name"]:
            errors.append(f"{out.name}: expected full name {spec['full_name']!r}, got {full_name!r}")
    if errors:
        for e in errors:
            print(f"ERROR: {e}", file=sys.stderr)
        return 1
    print("OK: bundled MI84 Clean Mono TTF subsets verified (glyph coverage & licensing names)")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--source-dir", type=Path, default=Path("/usr/share/fonts/TTF"))
    parser.add_argument("--check", action="store_true", help="validate bundled TTFs without requiring OS fonts")
    parser.add_argument("--check-reproduce", action="store_true", help="verify bundled TTFs match DejaVu 2.37 regeneration")
    args = parser.parse_args()

    if args.check:
        return check_bundled()

    for spec in SPECS:
        src = args.source_dir / spec["source"]
        if not src.is_file():
            print(f"ERROR: upstream font not found: {src}", file=sys.stderr)
            return 1
        actual_sha = hashlib.sha256(src.read_bytes()).hexdigest()
        if spec["source_sha256"] and actual_sha != spec["source_sha256"]:
            print(f"NOTE: {src.name} sha256={actual_sha} (expected {spec['source_sha256']})", file=sys.stderr)
        data = subset_bytes(src, spec)
        out: Path = spec["output"]
        if args.check_reproduce:
            if not out.is_file() or out.read_bytes() != data:
                print(f"stale: {out.relative_to(ROOT)}", file=sys.stderr)
                return 1
        else:
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_bytes(data)
            print(f"wrote {out.relative_to(ROOT)} ({len(data)} bytes, sha256={hashlib.sha256(data).hexdigest()})")
    return check_bundled()


if __name__ == "__main__":
    sys.exit(main())
