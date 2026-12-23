from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent
logo_path = ROOT / "assets" / "inventwo-logo.png"
tab_path = ROOT / "assets" / "tablet-outline.png"
out_dir = ROOT / "app" / "src" / "main" / "res"
preview = ROOT / "icon-preview.png"

OUTLINE = (208, 208, 208, 255)
BG = (0, 0, 0, 255)

logo = Image.open(logo_path).convert("RGBA")
tab = Image.open(tab_path).convert("RGBA")

tab_px = tab.load()
tablet = Image.new("RGBA", tab.size, (0, 0, 0, 0))
out_px = tablet.load()
for y in range(tab.size[1]):
    for x in range(tab.size[0]):
        r, g, b, a = tab_px[x, y]
        lum = (r + g + b) / 3
        if lum < 210:
            alpha = int(max(0, min(255, (210 - lum) * 255 / 210)))
            out_px[x, y] = (OUTLINE[0], OUTLINE[1], OUTLINE[2], alpha)

logo_px = logo.load()
mark = Image.new("RGBA", logo.size, (0, 0, 0, 0))
mark_px = mark.load()
for y in range(logo.size[1]):
    for x in range(logo.size[0]):
        r, g, b, a = logo_px[x, y]
        if a < 8:
            continue
        if g > r + 15 and g > b + 15:
            mark_px[x, y] = (r, g, b, a)
        elif r > 230 and g > 230 and b > 230:
            # Das i in der Raute bleibt hell, damit es auf Schwarz sichtbar ist.
            mark_px[x, y] = (232, 232, 232, a)
        elif g > r and g > b:
            mark_px[x, y] = (r, g, b, a)


def compose(size, pad_ratio):
    canvas = Image.new("RGBA", (size, size), BG)
    pad = int(size * pad_ratio)
    max_w = size - 2 * pad
    max_h = size - 2 * pad
    scale = min(max_w / tablet.size[0], max_h / tablet.size[1])
    tw = max(1, int(tablet.size[0] * scale))
    th = max(1, int(tablet.size[1] * scale))
    tablet_r = tablet.resize((tw, th), Image.Resampling.LANCZOS)
    tx = (size - tw) // 2
    ty = (size - th) // 2
    canvas.alpha_composite(tablet_r, (tx, ty))

    logo_w = int(tw * 0.42)
    logo_h = int(mark.size[1] * logo_w / mark.size[0])
    mark_r = mark.resize((logo_w, logo_h), Image.Resampling.LANCZOS)
    lx = tx + (tw - logo_w) // 2
    ly = ty + (th - logo_h) // 2
    canvas.alpha_composite(mark_r, (lx, ly))
    return canvas


fg = compose(432, 0.18)
fg_fg = fg.copy()
px = fg_fg.load()
for y in range(fg_fg.size[1]):
    for x in range(fg_fg.size[0]):
        r, g, b, a = px[x, y]
        if r < 12 and g < 12 and b < 12:
            px[x, y] = (0, 0, 0, 0)

bg = Image.new("RGBA", (432, 432), BG)
master = compose(512, 0.08)
master.save(preview)

sizes = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}
for folder, size in sizes.items():
    directory = out_dir / folder
    directory.mkdir(parents=True, exist_ok=True)
    icon = master.resize((size, size), Image.Resampling.LANCZOS)
    icon.save(directory / "ic_launcher.png")
    icon.save(directory / "ic_launcher_round.png")

drawable = out_dir / "drawable"
drawable.mkdir(parents=True, exist_ok=True)
fg_fg.save(drawable / "ic_launcher_foreground.png")
bg.save(drawable / "ic_launcher_background.png")
print("wrote", preview)
