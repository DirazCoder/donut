# Glacier — a night-ice skin for Android 1.6 (Donut)

`skin/glacier.py` reskins the stock Donut framework in place. The build
workflow runs it over `frameworks/base` after the source sync, feeds the
printed file list to the mtime-touch step, and the ROM compiles with the
new look baked into `framework-res.apk`.

    python3 skin/glacier.py <path-to-frameworks/base>

Requires Pillow. It prints every changed file relative to that directory
and exits non-zero if any rule matches nothing — a stale glob should
never silently skip a widget.

## Design

| Token | Value | Used for |
| --- | --- | --- |
| Ground | `#0c1116` | window background, status bar, chrome |
| Surface | `#1a222b → #2c3844` | button / key / panel bodies, top-bevel gradient |
| Stroke | `#3a4652` | 1px outlines on chrome |
| Accent | `#45d6e0` | pressed, focused, selected, checked, stars |
| Warning / error | `#ffc857` / `#e5484d` | battery warning / empty only |

Everything interactive that Donut painted orange (list focus, button
press, tab select, dropdown highlight, app-launch glow) becomes one
glacier cyan. Grays lift into a cool ramp so dark-ground glyphs stay
readable; the orange/green/blue accent hues in icon art map to the same
cyan while red stays red, so errors and battery states keep their
meaning. Text on former light surfaces flips to ice white via the
`bright/dim_foreground_light` color resources, which cascade through
all the framework text selectors at once instead of per-style edits.

Wallpaper is generated at 640x480 (the stock asset's size): an aurora
over night ice with stars and a dark ridge horizon.

## What it touches (563 files on stock android-1.6_r2)

* ~550 PNGs under `core/res/res/drawable*/` — chrome bodies, state
  gradients, selection washes, glyph ramps; nine-patch marker rings are
  preserved by editing only the interior
* `values/colors.xml` — ground, status bar background, foreground
  and hint colors, date-picker and search tints
* `layout/` — hardcoded `#ff000000` status bar text and a few
  `#323232` secondary lines flipped for the dark chrome
* `drawable/progress_horizontal.xml`, `list_highlight_*.xml` — inline
  gradient/stroke colors
* `color/tab_indicator_text.xml` — selected tab label tint
* `drawable/default_wallpaper.jpg` — regenerated

Emoji, presence dots, unlock-pattern feedback and the analog clock face
are deliberately skipped, and the script prints a note for any file it
leaves untouched on purpose so omissions are visible.
