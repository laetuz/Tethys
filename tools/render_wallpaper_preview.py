#!/usr/bin/env python3
"""Render the live wallpaper picker thumbnail (480x480 PNG) from the braille art."""

import random
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont
from matplotlib import font_manager

ROOT = Path(__file__).resolve().parent.parent
SHARK_SRC = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/Shark.kt"
FISH_SRC = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/FishArt.kt"
OUT = ROOT / "composeApp/src/androidMain/res/drawable-nodpi/wallpaper_preview.png"

SIZE = 480
GREEN = (0, 255, 65)


def extract(source: Path, name: str) -> str:
    text = source.read_text(encoding="utf-8")
    match = re.search(r'val ' + name + r' = """\n(.*?)\n"""', text, re.S)
    if not match:
        raise SystemExit(f"art {name} not found in {source}")
    lines = match.group(1).split("\n")
    return "\n".join(line.replace(" ", "\u2800") for line in lines)


def render(text: str, font: ImageFont.FreeTypeFont, color, alpha: int) -> Image.Image:
    scratch = Image.new("RGBA", (1600, 1600), (0, 0, 0, 0))
    draw = ImageDraw.Draw(scratch)
    draw.multiline_text((20, 20), text, font=font, fill=color + (alpha,), spacing=0)
    box = scratch.getbbox()
    return scratch.crop(box) if box else scratch


def scaled(text: str, font_path: str, size: int, width: int, color, alpha=255) -> Image.Image:
    font = ImageFont.truetype(font_path, size)
    art = render(text, font, color, alpha)
    height = round(art.height * width / art.width)
    return art.resize((width, height), Image.LANCZOS)


def main() -> None:
    random.seed(7)
    sans = font_manager.findfont("DejaVu Sans")
    mono = font_manager.findfont("DejaVu Sans Mono")

    canvas = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 255))

    details = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(details)

    # plants rooted along the bottom
    for x, glyphs in ((34, "|}|"), (84, "}{"), (148, "|{|"), (330, "}|{"), (392, "{|"), (438, "}")):
        font = ImageFont.truetype(mono, 24)
        art = render("\n".join(glyphs), font, GREEN, 150)
        details.alpha_composite(art, (x, SIZE - 44 - art.height))

    # ground braille texture
    ground_font = ImageFont.truetype(mono, 18)
    ground = render("\u2844" * 24, ground_font, GREEN, 90)
    details.alpha_composite(ground, (24, SIZE - 30))

    # fish
    minnow = scaled(extract(FISH_SRC, "MINNOW_LEFT"), sans, 44, 120, GREEN, 210)
    details.alpha_composite(minnow, (62, 58))
    angler = scaled(extract(FISH_SRC, "ANGLER_LURE_ON_LEFT"), sans, 44, 200, GREEN, 220)
    details.alpha_composite(angler, (250, 306))

    # shark
    shark = scaled(extract(SHARK_SRC, "SHARK_NORMAL"), sans, 46, 430, GREEN, 255)
    details.alpha_composite(shark, ((SIZE - shark.width) // 2, 148))

    # bubbles
    for _ in range(26):
        x = random.randint(20, SIZE - 20)
        y = random.randint(30, SIZE - 60)
        r = random.choice((1, 2, 2, 3, 3, 4))
        d.ellipse((x - r, y - r, x + r, y + r), outline=GREEN + (random.randint(60, 150),), width=1)

    # compose glow
    glow_layer = details.filter(ImageFilter.GaussianBlur(4))
    canvas.alpha_composite(glow_layer)
    canvas.alpha_composite(details)

    OUT.parent.mkdir(parents=True, exist_ok=True)
    canvas.convert("RGB").save(OUT)
    print(f"wrote {OUT.relative_to(ROOT)} ({OUT.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
