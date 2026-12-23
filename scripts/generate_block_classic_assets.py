#!/usr/bin/env python3
"""Generate the Block Classic calculator shell texture and LCD bitmap fonts.

Source of truth for the original glyph tables and geometry is the selected mockup
`docs/plans/default-calculator.html` (Opus Block Classic). This script ports those tables and the
measured layout (160x332 GUI units, 142x84 LCD) to Minecraft resources at one texel per GUI unit:

  assets/mi84_calc/textures/calculator/block_classic{,_black,_graphite}.png
                                                           static shell per colorway (White default)
  assets/mi84_calc/textures/font/lcd_{large,small,mini}.png bitmap glyph sheets (8x8 cells)
  assets/mi84_calc/font/lcd_{large,small,mini}.json         Minecraft font definitions

The key rectangles below must match `input/CalculatorKeyLayout.kt`; CalculatorArchitectureTest
checks the generated PNG against the Kotlin hitboxes. Modifier state is never baked into the art:
the keypad is a single static image. The package version is drawn at runtime, never baked here.

Run: python3 scripts/generate_block_classic_assets.py [--check]
"""
from __future__ import annotations

import argparse
import io
import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/client/resources/assets/mi84_calc"

# --------------------------------------------------------------------------------------------
# Glyph tables. F_SM/F_MI/F_BG are copied from the mockup; EXTRA_* are original additions for
# characters the calculator LCD already displays (subscripts, comparison signs, menu markers).
# --------------------------------------------------------------------------------------------
F_SM = {
    "A": ".#.|#.#|###|#.#|#.#", "B": "##.|#.#|##.|#.#|##.", "C": ".##|#..|#..|#..|.##",
    "D": "##.|#.#|#.#|#.#|##.", "E": "###|#..|##.|#..|###", "F": "###|#..|##.|#..|#..",
    "G": ".##|#..|#.#|#.#|.##", "H": "#.#|#.#|###|#.#|#.#", "I": "#|#|#|#|#",
    "J": "..#|..#|..#|#.#|.#.", "K": "#.#|#.#|##.|#.#|#.#", "L": "#..|#..|#..|#..|###",
    "M": "#.#|###|###|#.#|#.#", "N": "#..#|##.#|#.##|#..#|#..#", "O": ".#.|#.#|#.#|#.#|.#.",
    "P": "##.|#.#|##.|#..|#..", "Q": ".#.|#.#|#.#|##.|.##", "R": "##.|#.#|##.|#.#|#.#",
    "S": ".##|#..|.#.|..#|##.", "T": "###|.#.|.#.|.#.|.#.", "U": "#.#|#.#|#.#|#.#|###",
    "V": "#.#|#.#|#.#|#.#|.#.", "W": "#.#|#.#|###|###|#.#", "X": "#.#|#.#|.#.|#.#|#.#",
    "Y": "#.#|#.#|.#.|.#.|.#.", "Z": "###|..#|.#.|#..|###",
    "a": "...|##.|.##|#.#|###", "b": "#..|##.|#.#|#.#|##.", "c": "...|.##|#..|#..|.##",
    "d": "..#|.##|#.#|#.#|.##", "e": "...|.#.|###|#..|.##", "f": ".##|#..|###|#..|#..",
    "g": "...|.##|#.#|.##|##.", "h": "#..|##.|#.#|#.#|#.#", "i": "#|.|#|#|#",
    "j": "..#|...|..#|#.#|.#.", "k": "#..|#.#|##.|##.|#.#", "l": "#.|#.|#.|#.|.#",
    "m": ".....|####.|#.#.#|#.#.#|#.#.#", "n": "...|##.|#.#|#.#|#.#", "o": "...|.#.|#.#|#.#|.#.",
    "p": "...|##.|#.#|##.|#..", "q": "...|.##|#.#|.##|..#", "r": "...|#.#|##.|#..|#..",
    "s": "...|.##|#..|..#|##.", "t": ".#.|###|.#.|.#.|..#", "u": "...|#.#|#.#|#.#|.##",
    "v": "...|#.#|#.#|#.#|.#.", "w": "...|#.#|#.#|###|#.#", "x": "...|...|#.#|.#.|#.#",
    "y": "...|#.#|#.#|.##|##.", "z": "...|###|.#.|#..|###",
    "0": "###|#.#|#.#|#.#|###", "1": ".#.|##.|.#.|.#.|###", "2": "##.|..#|.#.|#..|###",
    "3": "##.|..#|.#.|..#|##.", "4": "#.#|#.#|###|..#|..#", "5": "###|#..|##.|..#|##.",
    "6": ".##|#..|###|#.#|###", "7": "###|..#|.#.|.#.|.#.", "8": "###|#.#|###|#.#|###",
    "9": "###|#.#|###|..#|##.",
    " ": "..|..|..|..|..", "-": "...|...|###|...|...", "+": "...|.#.|###|.#.|...",
    "=": "...|###|...|###|...", "(": ".#|#.|#.|#.|.#", ")": "#.|.#|.#|.#|#.",
    "{": ".##|.#.|##.|.#.|.##", "}": "##.|.#.|.##|.#.|##.", "[": "##|#.|#.|#.|##",
    "]": "##|.#|.#|.#|##", "^": ".#.|#.#|...|...|...", ",": ".|.|.|#|#", ".": ".|.|.|.|#",
    ":": ".|#|.|#|.", '"': "#.#|#.#|...|...|...", "?": "##.|..#|.#.|...|.#.",
    "→": "....|..#.|####|..#.|....", "θ": ".#.|#.#|###|#.#|.#.", "π": "....|####|.#.#|.#.#|#..#",
    "√": "..##|..#.|#.#.|#.#.|.#..", "×": "...|#.#|.#.|#.#|...", "÷": ".#.|...|###|...|.#.",
    "␣": "...|...|...|#.#|###", "/": "..#|..#|.#.|#..|#..",
}
F_MI = {"-": "..|##|..", "1": "#|#|#", "2": "##.|.#.|.##", "x": "#.#|.#.|#.#"}
F_BG = {
    "0": ".###.|#...#|#..##|#.#.#|##..#|#...#|.###.", "1": "..#..|.##..|..#..|..#..|..#..|..#..|.###.",
    "2": ".###.|#...#|....#|...#.|..#..|.#...|#####", "3": "#####|...#.|..#..|...#.|....#|#...#|.###.",
    "4": "...#.|..##.|.#.#.|#..#.|#####|...#.|...#.", "5": "#####|#....|####.|....#|....#|#...#|.###.",
    "6": "..##.|.#...|#....|####.|#...#|#...#|.###.", "7": "#####|....#|...#.|..#..|.#...|.#...|.#...",
    "8": ".###.|#...#|#...#|.###.|#...#|#...#|.###.", "9": ".###.|#...#|#...#|.####|....#|...#.|.##..",
    "A": ".###.|#...#|#...#|#####|#...#|#...#|#...#", "B": "####.|#...#|#...#|####.|#...#|#...#|####.",
    "C": ".###.|#...#|#....|#....|#....|#...#|.###.", "D": "###..|#..#.|#...#|#...#|#...#|#..#.|###..",
    "E": "#####|#....|#....|####.|#....|#....|#####", "F": "#####|#....|#....|####.|#....|#....|#....",
    "G": ".###.|#...#|#....|#.###|#...#|#...#|.####", "H": "#...#|#...#|#...#|#####|#...#|#...#|#...#",
    "I": ".###.|..#..|..#..|..#..|..#..|..#..|.###.", "J": "..###|...#.|...#.|...#.|...#.|#..#.|.##..",
    "K": "#...#|#..#.|#.#..|##...|#.#..|#..#.|#...#", "L": "#....|#....|#....|#....|#....|#....|#####",
    "M": "#...#|##.##|#.#.#|#.#.#|#...#|#...#|#...#", "N": "#...#|#...#|##..#|#.#.#|#..##|#...#|#...#",
    "O": ".###.|#...#|#...#|#...#|#...#|#...#|.###.", "P": "####.|#...#|#...#|####.|#....|#....|#....",
    "Q": ".###.|#...#|#...#|#...#|#.#.#|#..#.|.##.#", "R": "####.|#...#|#...#|####.|#.#..|#..#.|#...#",
    "S": ".####|#....|#....|.###.|....#|....#|####.", "T": "#####|..#..|..#..|..#..|..#..|..#..|..#..",
    "U": "#...#|#...#|#...#|#...#|#...#|#...#|.###.", "V": "#...#|#...#|#...#|#...#|#...#|.#.#.|..#..",
    "W": "#...#|#...#|#...#|#.#.#|#.#.#|#.#.#|.#.#.", "X": "#...#|#...#|.#.#.|..#..|.#.#.|#...#|#...#",
    "Y": "#...#|#...#|.#.#.|..#..|..#..|..#..|..#..", "Z": "#####|....#|...#.|..#..|.#...|#....|#####",
    "a": ".....|.....|.###.|....#|.####|#...#|.####", "b": "#....|#....|#.##.|##..#|#...#|#...#|####.",
    "c": ".....|.....|.###.|#....|#....|#...#|.###.", "d": "....#|....#|.##.#|#..##|#...#|#...#|.####",
    "e": ".....|.....|.###.|#...#|#####|#....|.###.", "f": "..##.|.#..#|.#...|###..|.#...|.#...|.#...",
    "g": ".....|.####|#...#|#...#|.####|....#|.###.", "h": "#....|#....|#.##.|##..#|#...#|#...#|#...#",
    "i": "..#..|.....|.##..|..#..|..#..|..#..|.###.", "j": "...#.|.....|..##.|...#.|...#.|#..#.|.##..",
    "k": "#....|#....|#..#.|#.#..|##...|#.#..|#..#.", "l": ".##..|..#..|..#..|..#..|..#..|..#..|.###.",
    "m": ".....|.....|##.#.|#.#.#|#.#.#|#...#|#...#", "n": ".....|.....|#.##.|##..#|#...#|#...#|#...#",
    "o": ".....|.....|.###.|#...#|#...#|#...#|.###.", "p": ".....|.....|####.|#...#|####.|#....|#....",
    "q": ".....|.....|.##.#|#..##|.####|....#|....#", "r": ".....|.....|#.##.|##..#|#....|#....|#....",
    "s": ".....|.....|.###.|#....|.###.|....#|####.", "t": ".#...|.#...|###..|.#...|.#...|.#..#|..##.",
    "u": ".....|.....|#...#|#...#|#...#|#..##|.##.#", "v": ".....|.....|#...#|#...#|#...#|.#.#.|..#..",
    "w": ".....|.....|#...#|#...#|#.#.#|#.#.#|.#.#.", "x": ".....|.....|#...#|.#.#.|..#..|.#.#.|#...#",
    "y": ".....|.....|#...#|#...#|.####|....#|.###.", "z": ".....|.....|#####|...#.|..#..|.#...|#####",
    " ": ".....|.....|.....|.....|.....|.....|.....", "+": ".....|..#..|..#..|#####|..#..|..#..|.....",
    "-": ".....|.....|.....|#####|.....|.....|.....", "*": ".....|..#..|#.#.#|.###.|#.#.#|..#..|.....",
    "×": ".....|#...#|.#.#.|..#..|.#.#.|#...#|.....", "÷": ".....|..#..|.....|#####|.....|..#..|.....",
    "=": ".....|.....|#####|.....|#####|.....|.....", "(": "...#.|..#..|.#...|.#...|.#...|..#..|...#.",
    ")": ".#...|..#..|...#.|...#.|...#.|..#..|.#...", "[": ".###.|.#...|.#...|.#...|.#...|.#...|.###.",
    "]": ".###.|...#.|...#.|...#.|...#.|...#.|.###.", "{": "...##|..#..|..#..|.#...|..#..|..#..|...##",
    "}": "##...|..#..|..#..|...#.|..#..|..#..|##...", ".": ".....|.....|.....|.....|.....|.##..|.##..",
    ",": ".....|.....|.....|.....|.##..|..#..|.#...", "^": "..#..|.#.#.|#...#|.....|.....|.....|.....",
    "/": ".....|....#|...#.|..#..|.#...|#....|.....", ":": ".....|.##..|.##..|.....|.##..|.##..|.....",
    "→": ".....|..#..|...#.|#####|...#.|..#..|.....", "√": "..###|..#..|..#..|..#..|#.#..|.##..|..#..",
    "π": ".....|.....|#####|.#.#.|.#.#.|.#.#.|#...#", "θ": ".###.|#...#|#...#|#####|#...#|#...#|.###.",
    "?": ".###.|#...#|....#|...#.|..#..|.....|..#..", '"': ".#.#.|.#.#.|.....|.....|.....|.....|.....",
    "↑": "..#..|.###.|#.#.#|..#..|..#..|..#..|.....", "_": ".....|.....|.....|.....|.....|.....|#####",
}
# Original additions (not in the mockup) so existing LCD strings do not fall back to vanilla glyphs.
# The sign of a negative number, shorter and one row higher than the minus and in the same place, so that both are equally wide.
# LcdText gets it from NegativeSign.kt.
NEGATIVE = "\ue001"
MINI = {  # 4-row glyphs for compact fraction parts, root indices and sub/superscripts
    "0": "###|#.#|#.#|###", "1": ".#|##|.#|.#", "2": "##.|..#|.#.|###", "3": "###|.##|..#|###",
    "4": "#.#|#.#|###|..#", "5": "###|##.|..#|##.", "6": "#..|###|#.#|###", "7": "###|..#|.#.|.#.",
    "8": "###|###|#.#|###", "9": "###|#.#|###|..#", "-": "...|...|###|...", ".": ".|.|.|#",
    ",": ".|.|#|#", "□": "#.#|...|...|#.#", "X": "#.#|.#.|.#.|#.#", "Y": "#.#|.#.|.#.|.#.",
    "T": "###|.#.|.#.|.#.", "n": "...|##.|#.#|#.#", "r": "...|#.#|##.|#..", "θ": ".#.|###|#.#|.#.",
    "π": "###|#.#|#.#|#.#", "e": ".#.|###|#..|.##", "i": "#|.|#|#", "A": ".#.|#.#|###|#.#",
    "(": ".#|#.|#.|.#", ")": "#.|.#|.#|#.", "+": "...|.#.|###|.#.", "/": "..#|.#.|.#.|#..",
    "x": "...|#.#|.#.|#.#", " ": ".|.|.|.", "*": "#.#.#|.###.|#.#.#|.....", NEGATIVE: "...|.##|...|...",
}
# x̄ is two characters in Unicode. LcdText draws it as this one from the private area, in Clean as well.
X_BAR = "\ue000"
SMALL_EXTRA = {
    "*": "..#..|#.#.#|.###.|#.#.#|..#..", NEGATIVE: "...|.##|...|...|...", "<": "..#|.#.|#..|.#.|..#", ">": "#..|.#.|..#|.#.|#..",
    "!": "#|#|#|.|#", "'": "#|#|.|.|.", ";": ".|#|.|#|#", "_": "...|...|...|...|###",
    "|": "#|#|#|#|#", "%": "#.#|..#|.#.|#..|#.#", "#": "#.#|###|#.#|###|#.#",
    "&": ".#.|#.#|.#.|#.#|.##", "@": ".##|#.#|###|#..|.##", "$": ".##|##.|.#.|.##|##.",
    "~": "....|.#.#|#.#.|....|....", "`": "#.|.#|..|..|..", "\\": "#..|#..|.#.|..#|..#",
    "►": "#..|##.|###|##.|#..", "Δ": ".#.|.#.|#.#|#.#|###", "≤": "..#|.#.|..#|...|###",
    "≥": "#..|.#.|#..|...|###", "≠": "..#|###|.#.|###|#..", "Σ": "###|#..|.#.|#..|###",
    "↔": ".....|.#.#.|#####|.#.#.|.....", "•": "..|##|##|..|..", "·": ".|.|#|.|.",
    "□": "#.#.#|.....|#...#|.....|#.#.#", "¹": "#|#|#|.|.", "²": "##.|.#.|.##|...|...",
    "³": "###|.##|###|...|...", "⁻": "..|##|..|..|..", "ʳ": "##|#.|#.|..|..", "ᵀ": "...|###|.#.|.#.|...", "ᴛ": "...|...|###|.#.|.#.",
    "°": ".#.|#.#|.#.|...|...", "↑": ".#.|###|.#.|.#.|.#.", "A": F_SM["A"],
    # Wider than on the X,T,θ,n key, which has no room, so that it is not taken for an A.
    "θ": ".##.|#..#|####|#..#|.##.",
    "↓": ".#.|.#.|.#.|###|.#.", "σ": "....|.###|#.#.|#.#.|.#..", "ȳ": "###|...|#.#|.##|##.",
    X_BAR: "###|...|#.#|.#.|#.#", "χ": "##..#|.#.#.|..#..|.#.#.|#..##", "μ": "...|#.#|#.#|###|#..",
    "∫": ".##|.#.|.#.|.#.|##.",
}
LARGE_EXTRA = {
    NEGATIVE: ".....|.....|..###|.....|.....|.....|.....",
    "↓": "..#..|..#..|..#..|..#..|#.#.#|.###.|..#..", "σ": ".....|.....|.####|#..#.|#...#|#...#|.###.",
    "ȳ": "#####|.....|#...#|#...#|.####|....#|.###.", X_BAR: "#####|.....|#...#|.#.#.|..#..|.#.#.|#...#",
    "!": "..#..|..#..|..#..|..#..|..#..|.....|..#..", "<": "....#|...#.|..#..|.#...|..#..|...#.|....#",
    ">": "#....|.#...|..#..|...#.|..#..|.#...|#....", "'": "..#..|..#..|.....|.....|.....|.....|.....",
    ";": ".....|.##..|.##..|.....|.##..|..#..|.#...", "|": "..#..|..#..|..#..|..#..|..#..|..#..|..#..",
    "%": "##...|##..#|...#.|..#..|.#...|#..##|...##", "#": ".#.#.|.#.#.|#####|.#.#.|#####|.#.#.|.#.#.",
    "&": ".##..|#..#.|#.#..|.#...|#.#.#|#..#.|.##.#", "@": ".###.|#...#|#.###|#.#.#|#.###|#....|.###.",
    "$": "..#..|.####|#.#..|.###.|..#.#|####.|..#..", "~": ".....|.....|.#...|#.#.#|...#.|.....|.....",
    "`": ".#...|..#..|.....|.....|.....|.....|.....", "\\": ".....|#....|.#...|..#..|...#.|....#|.....",
    "►": "#....|##...|###..|####.|###..|##...|#....", "Δ": ".....|..#..|..#..|.#.#.|.#.#.|#...#|#####",
    "≤": "....#|..##.|##...|..##.|....#|.....|#####", "≥": "#....|.##..|...##|.##..|#....|.....|#####",
    "≠": "....#|...#.|#####|..#..|#####|.#...|#....", "Σ": "#####|#....|.#...|..#..|.#...|#....|#####",
    "↔": ".....|.#.#.|#####|.#.#.|.....|.....|.....", "•": ".....|.....|.###.|.###.|.###.|.....|.....",
    "·": ".....|.....|.....|..#..|.....|.....|.....", "°": ".#...|#.#..|.#...|.....|.....|.....|.....",
    "□": "#.#.#|.....|#...#|.....|#...#|.....|#.#.#",
    "χ": ".....|##..#|.#.#.|..#..|..#..|.#.#.|#..##", "μ": ".....|.....|#..#.|#..#.|#..#.|####.|#....",
    "∫": "...#.|..#.#|..#..|..#..|..#..|#.#..|.#...",
}
DASHES = ("−", "–")  # minus sign and en dash render as the hyphen glyph

# --------------------------------------------------------------------------------------------
# Font helpers mirroring the mockup's runs()/measure()/drawText() (supports x^{...} superscripts).
# --------------------------------------------------------------------------------------------
class Face:
    def __init__(self, glyphs: dict[str, str], height: int, sup: "Face | None" = None):
        self.g = {k: v.split("|") for k, v in glyphs.items()}
        for d in DASHES:
            self.g.setdefault(d, self.g["-"])
        self.h = height
        self.sup = sup

    def glyph(self, ch: str) -> list[str]:
        g = self.g
        return g.get(ch) or g.get(ch.upper()) or g.get(ch.lower()) or g.get("?") or SM.g["?"]


MI = Face(F_MI, 3)
SM = Face(F_SM, 5, MI)
BG = Face(F_BG, 7, SM)


def runs(text: str):
    out, i, buf = [], 0, ""
    while i < len(text):
        if text[i] == "^" and i + 1 < len(text) and text[i + 1] == "{":
            if buf:
                out.append((buf, False))
                buf = ""
            j = text.index("}", i)
            out.append((text[i + 2 : j], True))
            i = j + 1
        else:
            buf += text[i]
            i += 1
    if buf:
        out.append((buf, False))
    return out


def measure(text: str, face: Face) -> int:
    w = n = 0
    for chunk, sup in runs(text):
        f = face.sup if sup else face
        for ch in chunk:
            w += len(f.glyph(ch)[0])
            n += 1
    return w + n - 1 if n else 0


def draw_text(px, x: int, y: int, text: str, face: Face, color) -> int:
    cx = x
    for chunk, sup in runs(text):
        f = face.sup if sup else face
        dy = -1 if sup else 0
        for ch in chunk:
            g = f.glyph(ch)
            for j, row in enumerate(g):
                for i, c in enumerate(row):
                    if c == "#":
                        px[cx + i, y + dy + j] = color
            cx += len(g[0]) + 1
    return cx - x - 1


def has_sup(text: str) -> bool:
    return "^{" in text


# --------------------------------------------------------------------------------------------
# Layout: identical arithmetic to the mockup's buildLayout(PA).
# --------------------------------------------------------------------------------------------
W, PITCH, KEY_W, GAP, KEY_H, GRAPH_H, LAST_H = 160, 27, 24, 3, 12, 13, 13
LCD_W, LCD_H, BEZEL_Y, BEZEL_PAD, GAP_AFTER_BEZEL, BOTTOM = 142, 84, 17, 4, 6, 9

# id, kind, label, 2nd legend, alpha legend (the mockup's KEYDEF, behavior columns omitted).
KEYDEF = [
    ("y=", "graph", "Y=", "STAT\nPLOT", "F1"), ("window", "graph", "WINDOW", "TBLSET", "F2"),
    ("zoom", "graph", "ZOOM", "FORMAT", "F3"), ("trace", "graph", "TRACE", "CALC", "F4"),
    ("graph", "graph", "GRAPH", "TABLE", "F5"), ("2nd", "second", "2nd", "", ""),
    ("mode", "func", "MODE", "QUIT", ""), ("del", "func", "DEL", "INS", ""),
    ("alpha", "alpha", "ALPHA", "A-LOCK", ""), ("xt", "func", "X,T,θ,n", "LINK", ""),
    ("stat", "func", "STAT", "LIST", ""), ("math", "func", "MATH", "TEST", "A"),
    ("apps", "func", "APPS", "ANGLE", "B"), ("prgm", "func", "PRGM", "DRAW", "C"),
    ("vars", "func", "VARS", "DISTR", ""), ("clear", "func", "CLEAR", "", ""),
    ("inv", "func", "x^{-1}", "MATRIX", "D"), ("sin", "func", "SIN", "SIN^{-1}", "E"),
    ("cos", "func", "COS", "COS^{-1}", "F"), ("tan", "func", "TAN", "TAN^{-1}", "G"),
    ("pow", "func", "^", "π", "H"), ("sq", "func", "x^{2}", "√", "I"),
    ("comma", "func", ",", "EE", "J"), ("lp", "func", "(", "{", "K"), ("rp", "func", ")", "}", "L"),
    ("div", "func", "÷", "e", "M"), ("log", "func", "LOG", "10^{x}", "N"),
    ("7", "num", "7", "u", "O"), ("8", "num", "8", "v", "P"), ("9", "num", "9", "w", "Q"),
    ("mul", "func", "×", "[", "R"), ("ln", "func", "LN", "e^{x}", "S"),
    ("4", "num", "4", "L4", "T"), ("5", "num", "5", "L5", "U"), ("6", "num", "6", "L6", "V"),
    ("sub", "func", "−", "]", "W"), ("sto", "func", "STO→", "RCL", "X"),
    ("1", "num", "1", "L1", "Y"), ("2", "num", "2", "L2", "Z"), ("3", "num", "3", "L3", "θ"),
    ("add", "func", "+", "MEM", '"'), ("on", "func", "ON", "OFF", ""),
    ("0", "num", "0", "CATALOG", "␣"), ("dot", "num", ".", "i", ":"),
    ("neg", "num", "(−)", "ANS", "?"), ("enter", "enter", "ENTER", "ENTRY", "SOLVE"),
]
KEYS = {k[0]: {"id": k[0], "kind": k[1], "label": k[2], "second": k[3], "alpha": k[4]} for k in KEYDEF}
ROWS_GRAPH = ["y=", "window", "zoom", "trace", "graph"]
ROWS_C1, ROWS_C2 = ["2nd", "mode", "del"], ["alpha", "xt", "stat"]
ROWS_MAIN = [
    ["math", "apps", "prgm", "vars", "clear"], ["inv", "sin", "cos", "tan", "pow"],
    ["sq", "comma", "lp", "rp", "div"], ["log", "7", "8", "9", "mul"], ["ln", "4", "5", "6", "sub"],
    ["sto", "1", "2", "3", "add"], ["on", "0", "dot", "neg", "enter"],
]
BIGLABEL = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "(−)", "(", ")", ",", "^", "÷",
            "×", "−", "+", "x^{-1}", "x^{2}"}


def build_layout():
    lcd = {"x": (W - LCD_W) // 2, "y": BEZEL_Y + BEZEL_PAD, "w": LCD_W, "h": LCD_H}
    bezel = {"x": lcd["x"] - BEZEL_PAD, "y": BEZEL_Y, "w": LCD_W + 2 * BEZEL_PAD,
             "h": BEZEL_PAD + LCD_H + BEZEL_PAD}
    y = bezel["y"] + bezel["h"] + GAP_AFTER_BEZEL
    keypad_top = y
    x0 = (W - (5 * PITCH - GAP)) // 2
    keys = {}

    def row(ids, cols, h):
        nonlocal y
        lines = max(1, *[len(KEYS[i]["second"].split("\n")) for i in ids])
        ky = y + lines * 6
        for i, kid in enumerate(ids):
            keys[kid] = {"x": x0 + cols[i] * PITCH, "y": ky, "w": KEY_W, "h": h}
        top = y
        y = ky + h + 1 + 1
        return top

    row(ROWS_GRAPH, [0, 1, 2, 3, 4], GRAPH_H)
    nav_top = row(ROWS_C1, [0, 1, 2], KEY_H)
    row(ROWS_C2, [0, 1, 2], KEY_H)
    nav = {"x": x0 + 3 * PITCH, "y": nav_top + 2, "w": 2 * PITCH - GAP, "h": y - nav_top - 1 - 2}
    for i, r in enumerate(ROWS_MAIN):
        row(r, [0, 1, 2, 3, 4], LAST_H if i == len(ROWS_MAIN) - 1 else KEY_H)
    height = y + BOTTOM
    cx, cy, t = nav["x"] + nav["w"] // 2, nav["y"] + nav["h"] // 2, 6
    arms = {
        "up": {"x": cx - t, "y": nav["y"], "w": 2 * t + 1, "h": cy - t - nav["y"]},
        "down": {"x": cx - t, "y": cy + t + 1, "w": 2 * t + 1, "h": nav["y"] + nav["h"] - (cy + t + 1)},
        "left": {"x": nav["x"] + 2, "y": cy - t, "w": cx - t - nav["x"] - 2, "h": 2 * t + 1},
        "right": {"x": cx + t + 1, "y": cy - t, "w": nav["x"] + nav["w"] - 2 - (cx + t + 1), "h": 2 * t + 1},
    }
    return {"lcd": lcd, "bezel": bezel, "keys": keys, "nav": nav, "arms": arms, "H": height,
            "keypadTop": keypad_top, "x0": x0}


# --------------------------------------------------------------------------------------------
# Shell drawing (port of drawA/keyA/legend/navA for the resting state).
# --------------------------------------------------------------------------------------------
def hexc(s: str):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255)


CA = {
    "edge": "#33373b", "hi": "#ffffff", "lo": "#c3c4be", "face": "#ecece7", "wellDk": "#a9aaa4",
    "wellLt": "#fbfbf8", "bezel": "#2d3135", "lcd": "#c8d2bc", "legend2": "#1670b0",
    "brand": "#2b2f33", "strip": "#344340", "lcdBorder": "#14171a", "shadow": "#9fa09a",
}
PAL = {
    "func": dict(edge="#202428", face="#545b62", hi="#7d868e", lo="#3a4046", txt="#f4f5f0", alpha="#93df86"),
    "graph": dict(edge="#3a3f44", face="#c9ced2", hi="#eef0f2", lo="#9ea5ab", txt="#1d2226", alpha="#257a2e"),
    "num": dict(edge="#4b5055", face="#fbfbf8", hi="#ffffff", lo="#c2c4be", txt="#1d2226", alpha="#257a2e"),
    "enter": dict(edge="#202428", face="#545b62", hi="#7d868e", lo="#3a4046", txt="#f4f5f0", alpha="#93df86"),
    "second": dict(edge="#11506f", face="#2aa0d8", hi="#79cdf2", lo="#1a7aa6", txt="#ffffff", alpha="#ffffff"),
    "alpha": dict(edge="#1f5a22", face="#4cac47", hi="#8fd886", lo="#2f7f2d", txt="#ffffff", alpha="#ffffff"),
    "nav": dict(edge="#202428", face="#545b62", hi="#7d868e", lo="#3a4046", txt="#f4f5f0"),
}
NAV_HUB = {"well": "#2b3035", "hub": "#3d4349"}

# Colorways change only shell-surface colors (and, for Graphite, the dark key faces so they stay
# distinct from the shell). Geometry, legends' glyphs/positions, the LCD and key kinds are shared.
# Black/Graphite use a lighter 2nd-legend blue for contrast on the darker shell.
DARK_KEYS = dict(edge="#15181b", face="#383e44", hi="#5c646b", lo="#262a2f")
COLORWAYS = {
    "block_classic": ({}, {}),
    "block_classic_black": (
        {"edge": "#08090a", "hi": "#3c4146", "lo": "#121416", "face": "#1d2023", "wellDk": "#0b0c0d",
         "wellLt": "#3c4146", "legend2": "#5cbcf2", "brand": "#eef0ee", "shadow": "#0c0d0e"},
        {},
    ),
    "block_classic_graphite": (
        {"edge": "#25282b", "hi": "#8e949b", "lo": "#4d5258", "face": "#686e75", "wellDk": "#4a4f55",
         "wellLt": "#8e949b", "legend2": "#bfe9ff", "brand": "#f4f5f0", "shadow": "#4a4f55"},
        {"func": DARK_KEYS, "enter": DARK_KEYS, "nav": DARK_KEYS},
    ),
}


def palette_for(name: str):
    shell, keys = COLORWAYS[name]
    ca = {**CA, **shell}
    pal = {kind: {**colors, **keys.get(kind, {})} for kind, colors in PAL.items()}
    return ca, pal


def rect(px, x, y, w, h, col):
    c = hexc(col) if isinstance(col, str) else col
    for j in range(y, y + h):
        for i in range(x, x + w):
            px[i, j] = c


def label_info(k, r):
    s = k["label"]
    face = BG if s in BIGLABEL else SM
    lw = measure(s, face)
    corner = k["alpha"]
    cw = measure(corner, SM) if corner else 0
    cx = r["x"] + r["w"] - 1 - cw
    lx = r["x"] + (r["w"] - lw) // 2
    if corner and lx + lw - 1 >= cx - 1:
        sx = cx - 2 - lw
        if sx >= r["x"] + 2:
            lx = sx
    beside = (not corner) or (lx + lw - 1 < cx - 1)
    return s, face, lw, lx, corner, cx, beside


def draw_shell(layout, ca, pal, *, include_text: bool = True) -> Image.Image:
    H = layout["H"]
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    corner = [4, 2, 1, 1]

    def prof(j):
        if j < 0 or j >= H:
            return None
        k = min(j, H - 1 - j)
        i = corner[k] if k < len(corner) else 0
        return (i, W - i)

    def shrink(p, t):
        def f(j):
            if j < t or j >= H - t:
                return None
            a, b = -10**9, 10**9
            for d in range(-t, t + 1):
                q = p(j + d)
                if not q:
                    return None
                a, b = max(a, q[0]), min(b, q[1])
            return (a + t, b - t)
        return f

    def fill_profile(p, col):
        c = hexc(col)
        for j in range(H):
            q = p(j)
            if q and q[1] > q[0]:
                for i in range(q[0], q[1]):
                    px[i, j] = c

    fill_profile(prof, ca["edge"])
    p1, p3 = shrink(prof, 1), shrink(prof, 3)
    fill_profile(p1, ca["hi"])

    def lo_band(j):
        a, b = p1(j), p1(j - 2)
        if not a or not b:
            return None
        return (max(a[0], b[0] + 2), a[1])

    fill_profile(lo_band, ca["lo"])
    fill_profile(p3, ca["face"])
    if include_text:
        brand = hexc(ca["brand"])
        draw_text(px, 9, 7, "MI-84", BG, brand)
        draw_text(px, 10, 7, "MI-84", BG, brand)
    b, l = layout["bezel"], layout["lcd"]
    rect(px, b["x"] - 1, b["y"] - 1, b["w"] + 2, b["h"] + 2, ca["wellDk"])
    rect(px, b["x"], b["y"], b["w"] + 1, b["h"] + 1, ca["wellLt"])
    rect(px, b["x"], b["y"], b["w"], b["h"], ca["bezel"])
    rect(px, l["x"] - 1, l["y"] - 1, l["w"] + 2, l["h"] + 2, ca["lcdBorder"])
    rect(px, l["x"], l["y"], l["w"], l["h"], ca["lcd"])
    rect(px, l["x"], l["y"], l["w"], 9, ca["strip"])
    for kid, r in layout["keys"].items():
        draw_key(px, KEYS[kid], r, ca, pal, include_text=include_text)
    draw_nav(px, layout, pal)
    return img


def draw_key(px, k, r, ca, palettes, *, include_text: bool = True):
    pal = palettes[k["kind"]]
    x, y, w, h = r["x"], r["y"], r["w"], r["h"]
    rect(px, x + 1, y + h, w - 2, 1, ca["shadow"])
    rect(px, x + 1, y, w - 2, h, pal["edge"])
    rect(px, x, y + 1, w, h - 2, pal["edge"])
    rect(px, x + 1, y + 1, w - 2, h - 2, pal["face"])
    rect(px, x + 1, y + 1, w - 2, 1, pal["hi"])
    rect(px, x + 1, y + 1, 1, h - 2, pal["hi"])
    rect(px, x + 1, y + h - 2, w - 2, 1, pal["lo"])
    rect(px, x + w - 2, y + 1, 1, h - 2, pal["lo"])
    if not include_text:
        return
    s, face, lw, lx, corner, cx, beside = label_info(k, r)
    ly = y + (h - face.h) // 2 + (1 if has_sup(s) else 0) if beside else y + h - 1 - face.h
    draw_text(px, lx, ly, s, face, hexc(pal["txt"]))
    if corner:
        draw_text(px, cx, y + 1, corner, SM, hexc(pal["alpha"]))
    if k["second"]:
        lines = k["second"].split("\n")
        for i, t in enumerate(lines):
            tw = measure(t, SM)
            draw_text(px, x + (w - tw) // 2, y - 1 - (len(lines) - i) * 6, t, SM, hexc(ca["legend2"]))


def draw_nav(px, layout, palettes):
    n, arms, pal = layout["nav"], layout["arms"], palettes["nav"]
    cx, cy, t = n["x"] + n["w"] // 2, n["y"] + n["h"] // 2, 6
    rect(px, cx - t - 1, n["y"] - 1, 2 * t + 3, n["h"] + 2, pal["edge"])
    rect(px, n["x"] + 1, cy - t - 1, n["w"] - 2, 2 * t + 3, pal["edge"])
    rect(px, cx - t + 1, cy - t + 1, 2 * t - 1, 2 * t - 1, NAV_HUB["well"])
    rect(px, cx - 2, cy - 2, 5, 5, NAV_HUB["hub"])
    txt = hexc(pal["txt"])
    for d, a in arms.items():
        rect(px, a["x"], a["y"], a["w"], a["h"], pal["face"])
        rect(px, a["x"], a["y"], a["w"], 1, pal["hi"])
        rect(px, a["x"], a["y"], 1, a["h"], pal["hi"])
        rect(px, a["x"], a["y"] + a["h"] - 1, a["w"], 1, pal["lo"])
        rect(px, a["x"] + a["w"] - 1, a["y"], 1, a["h"], pal["lo"])
        gx, gy = a["x"] + a["w"] // 2, a["y"] + a["h"] // 2
        for i in range(3):
            ln = 1 + 2 * i
            for s in range(ln):
                if d == "up":
                    px[gx - i + s, gy - 1 + i] = txt
                elif d == "down":
                    px[gx - i + s, gy + 1 - i] = txt
                elif d == "left":
                    px[gx - 1 + i, gy - i + s] = txt
                else:
                    px[gx + 1 - i, gy - i + s] = txt


# --------------------------------------------------------------------------------------------
# Minecraft bitmap fonts. 8x8 cells; ascent 7 / height 8 put the glyph's top row at the draw y.
# Minecraft measures advance from the rightmost non-transparent column, so each glyph carries an
# alpha=1 marker at (designWidth-1, 7): invisible (the text shader discards alpha < 0.1) but it
# preserves the designed advance (width + 1) for glyphs with blank trailing columns.
# --------------------------------------------------------------------------------------------
CELL = 8
COLUMNS = 16
# The two signs of a raised -1 belong together, so they keep their own width where every other glyph has the same.
NARROW = "⁻¹"


def font_glyphs(base: dict[str, str], extra: dict[str, str], top: int = 0,
                lowered: dict[str, tuple[dict[str, str], int]] | None = None):
    glyphs: dict[str, tuple[list[str], int]] = {}
    for table in (base, extra):
        for ch, rows in table.items():
            glyphs[ch] = (rows.split("|"), top)
    for d in DASHES:
        glyphs.setdefault(d, glyphs["-"])
    if "θ" in glyphs:
        glyphs.setdefault("Θ", glyphs["θ"])
    for ch, (rows, offset) in (lowered or {}).items():
        glyphs[ch] = (rows.split("|") if isinstance(rows, str) else rows, offset)
    return glyphs


def write_font(name: str, glyphs, space_advance: int, fallback: str, monospace: int | None):
    chars = [c for c in sorted(glyphs) if c != " "]
    rows = (len(chars) + COLUMNS - 1) // COLUMNS
    sheet = Image.new("RGBA", (COLUMNS * CELL, rows * CELL), (0, 0, 0, 0))
    px = sheet.load()
    char_rows = []
    for index, ch in enumerate(chars):
        rows_, top = glyphs[ch]
        ox, oy = (index % COLUMNS) * CELL, (index // COLUMNS) * CELL
        width = (monospace if ch not in NARROW else None) or max(len(r) for r in rows_)
        assert width <= CELL and top + len(rows_) <= CELL, (name, ch)
        for j, row in enumerate(rows_):
            for i, c in enumerate(row):
                if c == "#":
                    px[ox + i, oy + top + j] = (255, 255, 255, 255)
        if px[ox + width - 1, oy + CELL - 1][3] == 0:
            px[ox + width - 1, oy + CELL - 1] = (255, 255, 255, 1)
    for r in range(rows):
        line = chars[r * COLUMNS : (r + 1) * COLUMNS]
        char_rows.append("".join(line).ljust(COLUMNS, "\u0000"))
    definition = {
        "providers": [
            {"type": "space", "advances": {" ": space_advance}},
            {"type": "bitmap", "file": f"mi84_calc:font/{name}.png", "height": CELL, "ascent": 7,
             "chars": char_rows},
            {"type": "reference", "id": fallback},
        ]
    }
    return sheet, definition


def build_fonts():
    small_sub = {f"₀₁₂₃₄₅₆₇₈₉"[i]: (MINI[str(i)], 2) for i in range(10)}
    large_sub = {f"₀₁₂₃₄₅₆₇₈₉"[i]: (F_SM[str(i)], 3) for i in range(10)}
    large_sup = {ch: (MINI[src], 0) for ch, src in {"¹": "1", "²": "2", "³": "3"}.items()}
    large_sup["⁻"] = ("..|##|..|..", 0)
    large_sup["ʳ"] = ("##|#.|#.", 0)
    large_sup["ᵀ"] = (MINI["T"], 0)
    large_sup["ᴛ"] = (F_SM["T"], 3)
    fonts = {
        "lcd_large": (font_glyphs(F_BG, LARGE_EXTRA, lowered={**large_sub, **large_sup}), 6,
                      "mi84_calc:lcd_small", 5),
        "lcd_small": (font_glyphs(F_SM, SMALL_EXTRA, lowered=small_sub), 3, "minecraft:default", None),
        "lcd_mini": (font_glyphs(MINI, {}), 2, "mi84_calc:lcd_small", None),
    }
    return {name: write_font(name, g, adv, fb, mono) for name, (g, adv, fb, mono) in fonts.items()}


def png_bytes(img: Image.Image) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


CLEAN_TTF_FACES = {
    # LCD faces: baseline aligned so cap tops sit at requested y matching LcdFace capHeight (7/5/4).
    "clean_lcd_large": ("mi84_calc:mi84_clean_mono.ttf", 8.8, 4.0, [0.0, -0.3], "mi84_calc:lcd_large"),
    "clean_lcd_small": ("mi84_calc:mi84_clean_mono.ttf", 6.2, 4.0, [0.0, -2.4], "mi84_calc:lcd_small"),
    "clean_lcd_mini": ("mi84_calc:mi84_clean_mono.ttf", 5.0, 4.0, [0.0, -3.2], "mi84_calc:lcd_mini"),
    # Shell faces: crisp bold monospace for brand, primary keys, 2nd legends, and Alpha corners.
    "clean_brand": ("mi84_calc:mi84_clean_mono_bold.ttf", 10.0, 4.0, [0.0, 0.2], "mi84_calc:lcd_large"),
    "clean_key_big": ("mi84_calc:mi84_clean_mono_bold.ttf", 7.4, 4.0, [0.0, -1.6], "mi84_calc:lcd_large"),
    "clean_key_word": ("mi84_calc:mi84_clean_mono_bold.ttf", 5.0, 4.0, [0.0, -3.3], "mi84_calc:lcd_small"),
    "clean_key_tight": ("mi84_calc:mi84_clean_mono_bold.ttf", 4.6, 4.0, [0.0, -3.5], "mi84_calc:lcd_small"),
    "clean_key_legend": ("mi84_calc:mi84_clean_mono_bold.ttf", 4.5, 4.0, [0.0, -3.6], "mi84_calc:lcd_small"),
    "clean_key_alpha": ("mi84_calc:mi84_clean_mono_bold.ttf", 4.1, 4.0, [0.0, -3.9], "mi84_calc:lcd_mini"),
}


def build_clean_font_definitions():
    defs = {}
    for name, (ttf_file, size, oversample, shift, fallback) in CLEAN_TTF_FACES.items():
        defs[name] = {
            "providers": [
                {
                    "type": "ttf",
                    "file": ttf_file,
                    "size": size,
                    "oversample": oversample,
                    "shift": shift,
                },
                {"type": "reference", "id": fallback},
            ]
        }
    return defs


def clean_shell_name(name: str) -> str:
    return name.replace("block_classic", "block_classic_clean", 1)


def outputs():
    layout = build_layout()
    assert layout["H"] == 332 and layout["lcd"] == {"x": 9, "y": 21, "w": 142, "h": 84}, layout
    # Status-strip fit in every modifier state (mockup check). The default modes fit in full; the
    # renderer falls back to its compact spelling (DEG/RAD, re^θi) for the longest combinations.
    for text in ("NORMAL FLOAT AUTO REAL RADIAN", "NORMAL FLOAT AUTO re^θi DEG"):
        for modifier in ("", "2ND", "ALPHA", "A-LOCK"):
            need = 2 + measure(text, SM) + (4 + measure(modifier, SM) if modifier else 0)
            assert need <= LCD_W - 2, (text, modifier, need)
    files = {}
    mcmeta = (json.dumps({"texture": {"blur": False, "clamp": True}}, indent=2) + "\n").encode()
    for name in COLORWAYS:
        ca, pal = palette_for(name)
        files[ASSETS / f"textures/calculator/{name}.png"] = png_bytes(draw_shell(layout, ca, pal, include_text=True))
        files[ASSETS / f"textures/calculator/{name}.png.mcmeta"] = mcmeta
        clean_name = clean_shell_name(name)
        files[ASSETS / f"textures/calculator/{clean_name}.png"] = png_bytes(
            draw_shell(layout, ca, pal, include_text=False)
        )
        files[ASSETS / f"textures/calculator/{clean_name}.png.mcmeta"] = mcmeta
    for name, (sheet, definition) in build_fonts().items():
        files[ASSETS / f"textures/font/{name}.png"] = png_bytes(sheet)
        files[ASSETS / f"font/{name}.json"] = (json.dumps(definition, indent=2) + "\n").encode()
    for name, definition in build_clean_font_definitions().items():
        files[ASSETS / f"font/{name}.json"] = (json.dumps(definition, indent=2) + "\n").encode()
    return layout, files


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="fail if generated files are stale")
    parser.add_argument("--print-layout", action="store_true")
    args = parser.parse_args()
    layout, files = outputs()
    if args.print_layout:
        print(json.dumps(layout))
        return 0
    stale = [p for p, data in files.items() if not p.is_file() or p.read_bytes() != data]
    if args.check:
        for p in stale:
            print(f"stale: {p.relative_to(ROOT)}")
        return 1 if stale else 0
    for p in stale:
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(files[p])
        print(f"wrote {p.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
