#!/usr/bin/env python3
"""Builds the launcher icons in android/libs/branding/src/main/res from icon_source.png.

icon_source.png is the app tile (rounded square, transparent corners). Run from the repo root:
  python3 android/libs/branding/tools/make_icons.py
Needs Pillow and numpy.
"""
import pathlib

import numpy as np
from PIL import Image, ImageDraw

ROOT = pathlib.Path(__file__).resolve().parents[1]
SRC = ROOT / "tools" / "icon_source.png"
RES = ROOT / "src" / "main" / "res"
BACKGROUND = (46, 50, 58)  # Dark backdrop of the adaptive icon.
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
SS = 4  # Supersampling for the circle mask.


def resized(img, size):
    return img.resize((size, size), Image.LANCZOS)


def round_icon(tile, size):
    # Crop the border so the tile fills the circle.
    side = tile.size[0]
    inner = tile.crop((round(side * 0.04), round(side * 0.04), round(side * 0.96), round(side * 0.96)))
    out = resized(inner, size * SS)
    mask = Image.new("L", out.size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, out.size[0] - 1, out.size[1] - 1), fill=255)
    out.putalpha(Image.fromarray(np.minimum(np.asarray(out.getchannel("A")), np.asarray(mask))))
    return out.resize((size, size), Image.LANCZOS)


def on_canvas(tile, canvas, fraction):
    out = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    side = round(canvas * fraction)
    out.alpha_composite(resized(tile, side), ((canvas - side) // 2, (canvas - side) // 2))
    return out


def monochrome(tile, canvas):
    # The deep-blue logo only (the map is light and the teal route arrows have more green).
    a = np.asarray(tile.convert("RGB")).astype(int)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    h, w = r.shape
    logo = (b - r > 100) & (b - g > 55)
    logo[: int(h * 0.30)] = False
    logo[int(h * 0.74):] = False
    ys, xs = np.where(logo)
    box = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
    alpha = Image.fromarray((logo * 255).astype("uint8")).crop(box)
    width = round(canvas * 0.56)
    alpha = alpha.resize((width, round(width * alpha.size[1] / alpha.size[0])), Image.LANCZOS)
    out = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    white = Image.new("RGBA", alpha.size, (255, 255, 255, 255))
    white.putalpha(alpha)
    out.alpha_composite(white, ((canvas - alpha.size[0]) // 2, (canvas - alpha.size[1]) // 2))
    return out


def main():
    tile = Image.open(SRC).convert("RGBA")
    for name, scale in DENSITIES.items():
        legacy, canvas = round(48 * scale), round(108 * scale)
        d = RES / f"mipmap-{name}"
        resized(tile, legacy).save(d / "ic_launcher.png")
        round_icon(tile, legacy).save(d / "ic_launcher_round.png")
        on_canvas(tile, canvas, 0.66).save(d / "ic_launcher_foreground.png")
        Image.new("RGB", (canvas, canvas), BACKGROUND).save(d / "ic_launcher_map_background.png")
        monochrome(tile, canvas).save(d / "ic_launcher_monochrome.png")


if __name__ == "__main__":
    main()
