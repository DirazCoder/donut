#!/usr/bin/env python3
"""Glacier: a night-ice skin for Android 1.6 (Donut).

Usage: glacier.py <frameworks/base>
Rewrites the framework resources in place and prints every changed file,
relative to that directory (the build workflow feeds this list to `touch`).

Design
------
* Ground:      deep navy-black #0c1116 (was Donut's #1a1a1a)
* Surfaces:    dark steel #1a222b..#2c3844 with a 1px #3a4652 stroke
* Accent:      glacier cyan #45d6e0 for pressed / focused / selected / on
* Semantics:   amber and red survive only as warnings and errors
* Text:        every "light surface" text flips to ice white through the
               bright/dim_foreground_light color resources, which cascade
               through all the text selectors at once
* Glyphs:      grayscale art is lifted and cooled; orange/green/blue/yellow
               accent hues are mapped to the glacier accent
* Wallpaper:   a generated aurora over night ice replaces the stock photo
"""

import sys
from fnmatch import fnmatch
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

# ---------------------------------------------------------------- palette

BG = (0x0C, 0x11, 0x16)          # screen ground
BG_TINT = (0x10, 0x16, 0x1D)     # status bar / chrome ground
SURFACE = (0x1A, 0x22, 0x2B)     # widget body
SURFACE_TOP = (0x2C, 0x38, 0x44)      # top bevel
SURFACE_DIM = (0x14, 0x1A, 0x21)       # disabled body
STROKE = (0x3A, 0x46, 0x52)       # 1px outline
ACCENT = (0x45, 0xD6, 0xE0)       # glacier cyan
ACCENT_TOP = (0x6F, 0xE6, 0xEE)   # pressed gradient top
ACCENT_DIM = (0x1F, 0x7F, 0x92)   # pressed gradient bottom / deep teal
AMBER = (0xFF, 0xC8, 0x57)        # warning fill only
TEXT = (0xF2, 0xF6, 0xF8)
TEXT_DIM = (0xB0, 0xBE, 0xC5)
WASH_ALPHA = 110                  # selection wash alpha


def lerp(a, b, t):
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(a, b))


def clamp(v):
    return 0 if v < 0 else 255 if v > 255 else v


# ------------------------------------------------------- pixel recipes


def ramp(r, g, b):
    """Lift and cool a grayscale pixel: monotonic, so contrast survives."""
    v = (r + g + b) / 3.0
    return (clamp(int(v * 0.78 + 60)), clamp(int(v * 0.80 + 66)), clamp(int(v * 0.84 + 74)))


def glyph_px(r, g, b, a):
    """Glyph remap: grays get the cool ramp, accent hues go glacier cyan.

    Red stays red (errors), so semantics survive the reskin.
    """
    mx, mn = max(r, g, b), min(r, g, b)
    if mx - mn <= 28:
        out = ramp(r, g, b)
        return (*out, a)
    if mx == r and g > 45 and b < 0.6 * mx + 40:
        return (*ACCENT, a)          # orange / yellow -> cyan
    if mx == g and g > 90:
        return (*ACCENT, a)          # green -> cyan
    if mx == b and b > 90 and r == mn:
        return (*ACCENT, a)          # blue -> cyan
    return (r, g, b, a)              # red and oddities keep their hue


# ------------------------------------------------------------ PNG engine


def transform_png(path, fn, nine_patch):
    im = Image.open(path).convert("RGBA")
    w, h = im.size
    px = im.load()
    x0, y0, x1, y1 = (1, 1, w - 1, h - 1) if nine_patch else (0, 0, w, h)
    if x1 <= x0 or y1 <= y0:
        return False
    mask = [[False] * (x1 - x0) for _ in range(y1 - y0)]
    changed = False
    for y in range(y0, y1):
        for x in range(x0, x1):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            nr, ng, nb, na = fn(x, y, r, g, b, a, x0, y0, x1, y1)
            if (nr, ng, nb, na) != (r, g, b, a):
                px[x, y] = (nr, ng, nb, clamp(na))
                changed = True
            mask[y - y0][x - x0] = a > 0
    if changed:
        im.save(path)
    return changed


def outline(path, nine_patch, color):
    """Stroke every fully-opaque content pixel that borders a soft edge.

    Run after the fill pass; reads back the saved file, so the alpha mask
    of the art (corners, shadows) defines the outline.
    """
    im = Image.open(path).convert("RGBA")
    w, h = im.size
    px = im.load()
    x0, y0, x1, y1 = (1, 1, w - 1, h - 1) if nine_patch else (0, 0, w, h)
    touched = False
    for y in range(y0, y1):
        for x in range(x0, x1):
            r, g, b, a = px[x, y]
            if a < 240:
                continue
            neighbours = ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))
            edge = False
            for nx, ny in neighbours:
                if nx < x0 or ny < y0 or nx >= x1 or ny >= y1:
                    edge = True
                    break
                na = px[nx, ny][3]
                if na < 200:
                    edge = True
                    break
            if edge:
                px[x, y] = (*color, a)
                touched = True
    if touched:
        im.save(path)
        return True
    return False


def make_chrome(state):
    """Widget body recipe by interaction state."""

    def fn(x, y, r, g, b, a, x0, y0, x1, y1):
        if a < 255 and max(r, g, b) < 16:
            return (0, 0, 0, a // 4)          # fade the drop shadow
        t = (y - y0) / max(1.0, (y1 - 1) - y0)
        if state == "pressed":
            return (*lerp(ACCENT_TOP, ACCENT_DIM, t), a)
        if state == "selected":
            return (*lerp(SURFACE_TOP, SURFACE, t), a)
        if state == "disabled":
            return (*SURFACE_DIM, a)
        return (*lerp(SURFACE_TOP, SURFACE, t), a)

    return fn


def make_flat(color, keep_alpha=True):
    def fn(x, y, r, g, b, a, x0, y0, x1, y1):
        return (*color, a if keep_alpha else 255)

    return fn


def make_glyph():
    def fn(x, y, r, g, b, a, x0, y0, x1, y1):
        return glyph_px(r, g, b, a)

    return fn


def underline_pass(path, nine_patch, color, depth):
    """Paint the bottom content rows (a text field's focus line)."""
    im = Image.open(path).convert("RGBA")
    w, h = im.size
    px = im.load()
    x0, y0, x1, y1 = (1, 1, w - 1, h - 1) if nine_patch else (0, 0, w, h)
    solid_rows = [y for y in range(y0, y1) if any(px[x, y][3] > 0 for x in range(x0, x1))]
    if not solid_rows:
        return False
    bottom = solid_rows[-1]
    changed = False
    for y in range(max(y0, bottom - depth + 1), bottom + 1):
        for x in range(x0, x1):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            px[x, y] = (*color, a)
            changed = True
    if changed:
        im.save(path)
    return changed


def make_wash():
    """Translucent cyan selection wash; keeps the art's alpha shape."""

    def fn(x, y, r, g, b, a, x0, y0, x1, y1):
        return (*ACCENT, WASH_ALPHA if a >= WASH_ALPHA else a)

    return fn


# ---------------------------------------------------------------- rules
# First match wins. (pattern, recipe) — recipes are applied to the
# drawable's interaction state where the pattern family has states.

EXACT = {
    # battery meter fills: semantics first
    "battery_charge_fill_full.9.png": (make_flat(ACCENT), None),
    "battery_charge_fill_warning.9.png": (make_flat(AMBER), None),
    "battery_charge_fill_empty.9.png": (make_flat((0xE5, 0x48, 0x4D)), None),
    # tiny 3x3 menu item solids
    "menuitem_background_solid_focused.9.png": (make_flat(ACCENT, keep_alpha=False), None),
    "menuitem_background_solid_pressed.9.png": (make_flat(ACCENT, keep_alpha=False), None),
    # progress spinner fills
    "screen_progress_inner.9.png": (make_flat(ACCENT), None),
    "spinner_black_16.png": (make_flat(TEXT_DIM, keep_alpha=False), None),
    "spinner_black_20.png": (make_flat(TEXT_DIM, keep_alpha=False), None),
    "spinner_black_48.png": (make_flat(TEXT_DIM, keep_alpha=False), None),
    "spinner_black_76.png": (make_flat(TEXT_DIM, keep_alpha=False), None),
    # full-bleed backgrounds: flat ground, no stroke
    "statusbar_background.png": (make_flat(BG_TINT, keep_alpha=False), None),
    "title_bar_tall.png": (make_flat(BG_TINT, keep_alpha=False), None),
    "bottombar_565.png": (make_flat(BG_TINT, keep_alpha=False), None),
    "status_bar_background.png": (make_flat(BG_TINT, keep_alpha=False), None),
    "loading_tile.png": (make_flat(SURFACE), None),
    "blank_tile.png": (make_flat(SURFACE), None),
    "no_tile_128.png": (make_flat(SURFACE), None),
    # key-press flash: bright accent so it reads against the dark keyboard
    "keyboard_key_feedback_background.9.png": (make_flat(ACCENT_TOP), None),
    "keyboard_key_feedback_more_background.9.png": (make_flat(ACCENT_TOP), None),
    # selection washes
    "list_selector_background_pressed.9.png": (make_wash(), None),
    "list_selector_background_focus.9.png": (make_wash(), None),
    "list_selector_background_longpress.9.png": (make_wash(), None),
    "grid_selector_background_pressed.9.png": (make_wash(), None),
    "grid_selector_background_focus.9.png": (make_wash(), None),
    "highlight_pressed.9.png": (make_wash(), None),
    "highlight_selected.9.png": (make_wash(), None),
    "menuitem_background_focus.9.png": (make_wash(), None),
    "menuitem_background_pressed.9.png": (make_wash(), None),
    "gallery_unselected_pressed.9.png": (make_wash(), None),
    "status_bar_item_background_focus.9.png": (make_wash(), None),
    "status_bar_item_background_pressed.9.png": (make_wash(), None),
    "icon_highlight_rectangle.9.png": (make_wash(), None),
    "icon_highlight_square.9.png": (make_wash(), None),
    "pressed_application_background_static.png": (make_flat(ACCENT), None),
    "focused_application_background_static.png": (make_flat(ACCENT), None),
    "status_bar_item_app_background_normal.9.png": (make_flat(SURFACE), None),
    # keep dark chrome quiet
    "title_bar_shadow.9.png": (None, None),
}

# (pattern, chrome?, stroke-by-state, underline) families — most
# specific first; the walker stops at the first hit.
CHROME_FAMILIES = [
    "btn_default_small*",
    "btn_default*",
    "btn_dropdown*",
    "btn_erase*",
    "btn_global_search*",
    "btn_search_dialog*",
    "btn_media_player*",
    "textfield*",
    "editbox_background*",
    "editbox_dropdown_background*",
    "spinner_normal*",
    "spinner_press*",
    "spinner_select*",
    "spinner_dropdown_background*",
    "search_dropdown_background*",
    "search_plate*",
    "pickerbox_*",
    "timepicker_input*",
    "tab_*",
    "title_bar_portrait*",
    "activity_title_bar*",
    "popup_*",
    "panel_background*",
    "panel_picture_frame_bg_normal*",
    "menu_background*",
    "menu_submenu_background*",
    "dark_header*",
    "light_header*",
    "toast_frame*",
    "keyboard_background*",
    "keyboard_popup_panel_background*",
    "keyboard_textfield_selected*",
    "btn_keyboard_key*",
    "scrollbar_handle_*",
    "code_lock_*",
    "screen_progress_frame*",
    "zoom_plate*",
    "gallery_selected_*",
    "gallery_unselected_default*",
    "picture_frame*",
    "btn_check_label_background*",
    "btn_radio_label_background*",
    "btn_star_label_background*",
    "status_bar_close_on*",
    "status_bar_header_background*",
    "status_bar_item_background_normal*",
    "btn_code_lock_touched*",
    "btn_dialog_*",
    "btn_zoom_*",
    "btn_circle*",
    "spinnerbox_arrow_*",
]

GLYPH_FAMILIES = [
    "expander_ic_*",
    "submenu_arrow*",
    "btn_check*",
    "btn_radio*",
    "btn_star*",
    "btn_rating_star*",
    "btn_toggle*",
    "btn_plus*",
    "btn_minus*",
    "btn_close*",
    "btn_square_overlay*",
    "btn_code_lock_default*",
    "timepicker_up_*",
    "timepicker_down_*",
    "seek_thumb*",
    "progressbar_indeterminate*",
    "checkbox_*_background*",
    "radiobutton_*_background*",
    "button_onoff_indicator_*",
    "battery_charge_background*",
    "battery_low_battery*",
    "frame_gallery_thumb*",
    "panel_picture_frame_bg_focus*",
    "panel_picture_frame_bg_pressed*",
    "ic_*",
    "sym_*",
    "stat_*",
    "arrow_*_float*",
    "ime_qwerty*",
    "menuitem_checkbox*",
    "call_contact*",
    "star_*",
    "rate_star_*",
]

# Content-specific art the skin must not touch.
SKIP = [
    "emo_*",            # yellow smileys
    "presence_*",       # green/red/yellow availability dots
    "maps_*", "ic_maps_*", "compass_*", "reticle*",
    "indicator_code_lock_*",   # green/red unlock-pattern feedback
    "unknown_image*",
    "picture_emergency*",
    "clock_dial*",       # the analog clock face stays stock
    "clock_hand_*",
    "stat_notify_sdcard*",     # pure white already
    "ic_notification_overlay*",  # red badge overlay
    "indicator_input_error*",
    "battery_charge_background*",
]


def state_of(name):
    if "_disable" in name:
        return "disabled"
    if "_pressed" in name or "_press" in name:
        return "pressed"
    if "_selected" in name or "_focus" in name or "_focused" in name:
        return "selected"
    return "normal"


# ------------------------------------------------------------ xml edits

COLORS_EDITS = [
    ('<drawable name="screen_background_dark">#ff1a1a1a</drawable>',
     '<drawable name="screen_background_dark">#ff0c1116</drawable>'),
    ('<color name="background_dark">#ff1a1a1a</color>',
     '<color name="background_dark">#ff0c1116</color>'),
    ('<color name="bright_foreground_light">#ff000000</color>',
     '<color name="bright_foreground_light">#fff2f6f8</color>'),
    ('<color name="bright_foreground_light_disabled">#80000000</color>',
     '<color name="bright_foreground_light_disabled">#80eef4f8</color>'),
    ('<color name="dim_foreground_light">#323232</color>',
     '<color name="dim_foreground_light">#ffb0bec5</color>'),
    ('<color name="dim_foreground_light_disabled">#80323232</color>',
     '<color name="dim_foreground_light_disabled">#80b0bec5</color>'),
    ('<color name="dim_foreground_dark">#bebebe</color>',
     '<color name="dim_foreground_dark">#ffb0bec5</color>'),
    ('<color name="dim_foreground_dark_disabled">#80bebebe</color>',
     '<color name="dim_foreground_dark_disabled">#80b0bec5</color>'),
    ('<color name="hint_foreground_light">#808080</color>',
     '<color name="hint_foreground_light">#8a9aa6</color>'),
    ('<color name="hint_foreground_dark">#808080</color>',
     '<color name="hint_foreground_dark">#8a9aa6</color>'),
    ('<drawable name="selected_day_background">#ff0092f4</drawable>',
     '<drawable name="selected_day_background">#ff45d6e0</drawable>'),
    ('<color name="search_url_text_normal">#7fa87f</color>',
     '<color name="search_url_text_normal">#7fd6de</color>'),
    ('<color name="search_url_text_selected">@android:color/black</color>',
     '<color name="search_url_text_selected">@android:color/white</color>'),
    ('<color name="search_url_text_pressed">@android:color/black</color>',
     '<color name="search_url_text_pressed">@android:color/white</color>'),
    ('<drawable name="status_bar_closed_default_background">#ff000000</drawable>',
     '<drawable name="status_bar_closed_default_background">#ff10161d</drawable>'),
    ('<drawable name="status_bar_opened_default_background">#ff000000</drawable>',
     '<drawable name="status_bar_opened_default_background">#ff10161d</drawable>'),
]

LAYOUT_TEXT = [
    ("layout/status_bar.xml", "#ff000000", "#fff2f6f8", 2),
    ("layout/status_bar_expanded.xml", "#ff000000", "#fff2f6f8", 1),
    ("layout/status_bar_latest_event_content.xml", "#ff000000", "#fff2f6f8", 3),
    ("layout/simple_dropdown_item_2line.xml", "#323232", "#ffb0bec5", 1),
    ("layout/character_picker_button.xml", "#FF000000", "#fff2f6f8", 1),
]

SHAPE_EDITS = [
    ("drawable/progress_horizontal.xml", [
        ("#ff9d9e9d", "#ff3a4652"), ("#ff5a5d5a", "#ff232d36"), ("#ff747674", "#ff2c3944"),
        ("#80ffd300", "#8045d6e0"), ("#80ffb600", "#802aa8b5"), ("#a0ffcb00", "#a02aa8b5"),
        ("#ffffd300", "#ff45d6e0"), ("#ffffb600", "#ff2aa8b5"), ("#ffffcb00", "#ff6fe6ee"),
    ]),
    ("drawable/list_highlight_active.xml", [
        ("#FFFFFFFF", "#33FFFFFF"), ("#A8EFC123", "#4045D6E0"), ("#FFE3AE00", "#6645D6E0"),
    ]),
    ("drawable/list_highlight_inactive.xml", [
        ("#10f3d465", "#1445D6E0"), ("#FFE3AE00", "#6645D6E0"),
    ]),
]

TAB_TEXT = [("color/tab_indicator_text.xml", "#323232", "#ff45d6e0")]


def apply_text_edits(res, edits, expect):
    """Apply (old, new) replacements to one file; every pair must hit."""
    path = res / edits
    xml = path.read_text()
    for old, new, _count in expect:
        if xml.count(old) < 1:
            raise SystemExit(f"{edits}: expected to find {old!r}")
        xml = xml.replace(old, new)
    path.write_text(xml)
    return path


# ----------------------------------------------------------- wallpaper


def make_wallpaper(path):
    """Aurora over night ice, 640x480 to match the stock asset."""
    import math
    import random

    rng = random.Random(1745)
    w, h = 640, 480
    im = Image.new("RGB", (w, h))
    dr = ImageDraw.Draw(im)
    # vertical night gradient
    for y in range(h):
        c = lerp((0x05, 0x08, 0x0D), (0x14, 0x1C, 0x24), y / h)
        dr.line([(0, y), (w, y)], fill=c)
    # aurora curtains
    aurora = Image.new("RGB", (w, h), (0, 0, 0))
    da = ImageDraw.Draw(aurora)
    for band, phase, spread, col in [
        (0.30, 1.2, 40, (0x1F, 0x7F, 0x92)),
        (0.22, 2.6, 70, (0x2A, 0xA8, 0xB5)),
        (0.16, 4.0, 55, (0x45, 0xD6, 0xE0)),
        (0.40, 5.5, 90, (0x17, 0x6B, 0x78)),
    ]:
        pts = [(x, h * band + math.sin(x / 90.0 + phase) * spread) for x in range(w + 1)]
        for i in range(len(pts) - 1):
            da.line([pts[i], pts[i + 1]], fill=col, width=3)
    aurora = aurora.filter(ImageFilter.GaussianBlur(18))
    im = ImageChops.screen(im, aurora)
    # stars
    for _ in range(160):
        x, y = rng.randrange(w), rng.randrange(int(h * 0.75))
        b = rng.randrange(90, 255)
        dr.point((x, y), fill=(b, b, min(255, b + 20)))
    # horizon ice ridge
    ridge = [(0, h)]
    for x in range(0, w + 1, 32):
        ridge.append((x, int(h * 0.82 + math.sin(x / 70.0) * 14)))
    ridge.append((w, h))
    dr.polygon(ridge, fill=(0x0A, 0x10, 0x15))
    im.save(path, quality=90)


# ----------------------------------------------------------------- main


def main(base):
    base = Path(base)
    res = base / "core/res/res"

    changed = []
    used_exact = {k: False for k in EXACT}
    used_chrome = {p: False for p in CHROME_FAMILIES}
    used_glyph = {p: False for p in GLYPH_FAMILIES}

    for path in sorted(res.glob("drawable*/*.png")):
        name = path.name
        nine = name.endswith(".9.png")

        if name in EXACT:
            fn, _u = EXACT[name]
            used_exact[name] = True
            if fn is None:
                continue
            if transform_png(path, fn, nine):
                changed.append(path)
            continue

        fam = next((p for p in CHROME_FAMILIES if fnmatch(name, p)), None)
        if fam:
            used_chrome[fam] = True
            state = state_of(name)
            fill = make_chrome(state)
            touched = transform_png(path, fill, nine)
            # outline
            outline_col = {"pressed": ACCENT_DIM, "selected": ACCENT,
                           "disabled": (0x26, 0x30, 0x39)}.get(state, STROKE)
            if state == "normal" and ("textfield" in name or "search_plate" in name
                                      or "editbox_background" in name
                                      or "keyboard_textfield" in name):
                touched = underline_pass(path, nine, STROKE, 2) or touched
            elif state in ("selected", "pressed") and ("textfield" in name or "search_plate" in name
                                                       or "editbox_background" in name
                                                       or "keyboard_textfield" in name):
                touched = underline_pass(path, nine, ACCENT, 3) or touched
            elif "tab_" in name and state in ("pressed", "selected"):
                touched = underline_pass(path, nine, ACCENT, 3) or touched
            else:
                touched = outline(path, nine, outline_col) or touched
            if touched:
                changed.append(path)
            continue

        fam = next((p for p in GLYPH_FAMILIES if fnmatch(name, p)), None)
        if fam:
            used_glyph[fam] = True
            if transform_png(path, make_glyph(), nine):
                changed.append(path)
            continue

        if any(fnmatch(name, p) for p in SKIP):
            continue

        # auto-ramp: untouched pure-grayscale art gets the cool lift
        im = Image.open(path).convert("RGBA")
        px = im.load()
        w, h = im.size
        x0, y0, x1, y1 = (1, 1, w - 1, h - 1) if nine else (0, 0, w, h)
        chroma_max = 0
        for y in range(y0, y1):
            for x in range(x0, x1):
                r, g, b, a = px[x, y]
                if a:
                    chroma_max = max(chroma_max, max(r, g, b) - min(r, g, b))
        if chroma_max <= 30:
            if transform_png(path, make_glyph(), nine):
                changed.append(path)
        else:
            print(f"note: left {path.relative_to(base)} untouched", file=sys.stderr)

    # wallpaper
    wp = res / "drawable/default_wallpaper.jpg"
    make_wallpaper(wp)
    changed.append(wp)

    # colors / layouts / shapes
    colors = res / "values/colors.xml"
    xml = colors.read_text()
    for old, new in COLORS_EDITS:
        if old not in xml:
            raise SystemExit(f"colors.xml: expected to find {old!r}")
        xml = xml.replace(old, new)
    colors.write_text(xml)
    changed.append(colors)

    for rel, old, new, n in LAYOUT_TEXT:
        path = res / rel
        xml = path.read_text()
        if xml.count(old) < n:
            raise SystemExit(f"{rel}: expected {n}x {old!r}, found {xml.count(old)}")
        xml = xml.replace(old, new)
        path.write_text(xml)
        changed.append(path)

    for rel, pairs in SHAPE_EDITS:
        path = res / rel
        xml = path.read_text()
        for old, new in pairs:
            if old not in xml:
                raise SystemExit(f"{rel}: expected to find {old!r}")
            xml = xml.replace(old, new)
        path.write_text(xml)
        changed.append(path)

    for rel, old, new in TAB_TEXT:
        path = res / rel
        xml = path.read_text()
        if old not in xml:
            raise SystemExit(f"{rel}: expected to find {old!r}")
        xml = xml.replace(old, new)
        path.write_text(xml)
        changed.append(path)

    # every family rule must have matched something: catches stale globs
    dead = [k for k, v in used_exact.items() if not v] \
        + [p for p, v in used_chrome.items() if not v] \
        + [p for p, v in used_glyph.items() if not v]
    if dead:
        raise SystemExit(f"rules matched nothing: {sorted(dead)}")

    for p in sorted(set(changed)):
        print(p.relative_to(base))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("usage: glacier.py <frameworks/base>")
    main(sys.argv[1])
