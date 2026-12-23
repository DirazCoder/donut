#!/usr/bin/env python3
"""Flatten and darken Donut's framework widgets in place.

Usage: reskin.py <frameworks/base>. Prints each changed file, relative to that directory.
"""
import sys
from fnmatch import fnmatch
from pathlib import Path

from PIL import Image

BACKGROUND = "#ff121212"
SURFACE = (0x2a, 0x2a, 0x2e, 255)
SURFACE_DIM = (0x1e, 0x1e, 0x21, 255)
ACCENT = (0x3d, 0x7e, 0xff, 255)
HIGHLIGHT = ACCENT[:3] + (110,)

# First match wins. An underline colour is painted along the bottom of the shape.
RULES = [
    ("btn_default*_disable*", SURFACE_DIM, None),
    ("btn_default*_pressed", ACCENT, None),
    ("btn_default*_selected", SURFACE, ACCENT),
    ("btn_default*_normal", SURFACE, None),
    ("textfield_disabled*", SURFACE_DIM, None),
    ("textfield_selected", SURFACE, ACCENT),
    ("textfield_pressed", SURFACE, ACCENT),
    ("textfield_default", SURFACE, (0x70, 0x70, 0x78, 255)),
    # Translucent, because the same highlight sits over both dark and light lists.
    ("list_selector_background_pressed", HIGHLIGHT, None),
    ("list_selector_background_focus", HIGHLIGHT, None),
    ("list_selector_background_longpress", HIGHLIGHT, None),
    ("popup_*_dark", SURFACE, None),
    ("dark_header", SURFACE_DIM, None),
]

WHITE_TEXT = '<item name="android:textColor">@android:color/white</item>'
BLACK_TEXT = '<item name="android:textColor">@android:color/primary_text_light</item>'


def flatten(path, fill, underline):
    image = Image.open(path).convert("RGBA")
    width, height = image.size
    pixels = image.load()
    # The outer 1px ring holds the nine-patch stretch and padding markers, so leave it alone.
    for x in range(1, width - 1):
        solid = [y for y in range(1, height - 1) if pixels[x, y][3] == 255]
        for y in range(1, height - 1):
            red, green, blue, alpha = pixels[x, y]
            if alpha == 0:
                continue
            if max(red, green, blue) < 16 and alpha < 255:
                # Drop shadow. Fade it so it doesn't read as a smudge.
                pixels[x, y] = (0, 0, 0, alpha // 4)
                continue
            is_underline = underline and solid and solid[-1] - 1 <= y <= solid[-1]
            colour = underline if is_underline else fill
            pixels[x, y] = colour[:3] + (colour[3] * alpha // 255,)
    image.save(path)


def replace_in_style(xml, style, old, new):
    start = xml.index(f'<style name="{style}"')
    end = xml.index("</style>", start)
    block = xml[start:end]
    if old not in block:
        raise SystemExit(f"{style}: expected to find {old!r}")
    return xml[:start] + block.replace(old, new) + xml[end:]


def main(base):
    res = base / "core/res/res"
    changed = []
    unused = {pattern for pattern, _, _ in RULES}
    for path in sorted(res.glob("drawable*/*.9.png")):
        name = path.name.removesuffix(".9.png")
        for pattern, fill, underline in RULES:
            if fnmatch(name, pattern):
                flatten(path, fill, underline)
                unused.discard(pattern)
                changed.append(path)
                break
    if unused:
        raise SystemExit(f"rules matched nothing: {sorted(unused)}")

    colours = res / "values/colors.xml"
    xml = colours.read_text()
    for name in ('drawable name="screen_background_dark"', 'color name="background_dark"'):
        old = f"<{name}>#ff1a1a1a<"
        if old not in xml:
            raise SystemExit(f"colors.xml: expected to find {old!r}")
        xml = xml.replace(old, f"<{name}>{BACKGROUND}<")
    colours.write_text(xml)

    styles = res / "values/styles.xml"
    xml = styles.read_text()
    for style in ("Widget.Button", "Widget.EditText"):
        xml = replace_in_style(xml, style, BLACK_TEXT, WHITE_TEXT)
    gravity = '<item name="android:gravity">center_vertical</item>'
    xml = replace_in_style(xml, "Widget.AutoCompleteTextView", gravity, f"{gravity}\n        {WHITE_TEXT}")
    styles.write_text(xml)

    for path in changed + [colours, styles]:
        print(path.relative_to(base))


if __name__ == "__main__":
    main(Path(sys.argv[1]))
