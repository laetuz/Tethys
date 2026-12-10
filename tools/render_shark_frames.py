#!/usr/bin/env python3
"""Render Tethys ASCII shark frames, dirt, and preview assets for the WFF watch face.

Parses SHARK_NORMAL..SHARK_NORMAL4 from shared/Shark.kt and generates:
  - shark_frame_{1..4}.png                 (green, transparent)
  - shark_frame_{1..4}_ambient.png         (white, transparent)
  - dirt.png / dirt_ambient.png            (braille ground strip)
  - preview.png                            (450x450 picker preview)
  - resources/screenshots/wear/watchface-active.png / watchface-ambient.png

Uses DejaVu Sans (bundled with matplotlib) because it covers the Braille
Patterns block used by the ASCII art. Ordinary spaces in the art are
normalized to U+2800 (braille blank) so every column shares the braille
cell advance and the grid stays aligned.

Requires Pillow and matplotlib:
  pip install pillow matplotlib
  python3 tools/render_shark_frames.py
"""

import math
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SHARK_KT = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/Shark.kt"
DIRT_KT = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/DirtSurface.kt"
OUT_DIR = ROOT / "watchFaceApp/src/main/res/drawable-nodpi"

GREEN = (0, 255, 0, 255)
WHITE = (255, 255, 255, 255)
FONT_SIZE = 20
DIRT_FONT_SIZE = 14
DIRT_WIDTH = 450
FRAME_NAMES = ("SHARK_NORMAL", "SHARK_NORMAL2", "SHARK_NORMAL3", "SHARK_NORMAL4")
BUBBLE_FRAMES = 8
BUBBLE_RISE = 25
BUBBLE_CYCLE = 300
BUBBLE_TRACKS = (
    (170, 30, 0),
    (232, 38, 2),
    (282, 26, 4),
    (302, 34, 6),
)


def find_mono_font() -> tuple[str, int]:
    candidates: list[str] = []
    try:
        import matplotlib

        candidates.append(
            str(Path(matplotlib.get_data_path()) / "fonts/ttf/DejaVuSans.ttf")
        )
    except ImportError:
        pass
    candidates += [
        "/System/Library/Fonts/Supplemental/DejaVuSans.ttf",
        "/Library/Fonts/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    ]
    for path in candidates:
        if Path(path).exists():
            try:
                font = ImageFont.truetype(path, FONT_SIZE)
            except OSError:
                continue
            if font.getmask("\u2801").getbbox() is not None:
                return path, 0
    raise SystemExit("DejaVu Sans not found; install matplotlib or a DejaVu font")


def trim_indent(raw: str) -> str:
    lines = raw.split("\n")
    if lines and lines[0].strip() == "":
        lines = lines[1:]
    if lines and lines[-1].strip() == "":
        lines = lines[:-1]
    indents = [len(line) - len(line.lstrip()) for line in lines if line.strip()]
    common = min(indents) if indents else 0
    return "\n".join(line[common:] if line.strip() else "" for line in lines)


def load_arts() -> list[str]:
    source = SHARK_KT.read_text(encoding="utf-8")
    frames = []
    for name in FRAME_NAMES:
        match = re.search(
            rf'val {name}\s*=\s*"""\n(.*?)\n"""\.trimIndent\(\)',
            source,
            re.DOTALL,
        )
        if not match:
            raise SystemExit(f"Could not find {name} in {SHARK_KT}")
        frames.append(trim_indent(match.group(1)))
    return frames


def load_dirt_patterns() -> tuple[str, str]:
    source = DIRT_KT.read_text(encoding="utf-8")
    top = re.search(r'TOP_PATTERN = "([^"]+)"', source)
    bottom = re.search(r'BOTTOM_PATTERN = "([^"]+)"', source)
    if not top or not bottom:
        raise SystemExit(f"Could not find dirt patterns in {DIRT_KT}")
    return top.group(1), bottom.group(1)


def normalize(art: str) -> str:
    return art.replace(" ", "\u2800")


def art_canvas(arts: list[str], font: ImageFont.FreeTypeFont) -> tuple[int, int]:
    ascent, descent = font.getmetrics()
    line_height = ascent + descent
    probe = ImageDraw.Draw(Image.new("RGBA", (8, 8)))
    max_width = max(
        probe.textlength(line, font=font)
        for art in arts
        for line in normalize(art).split("\n")
    )
    max_lines = max(len(art.split("\n")) for art in arts)
    return int(max_width + 2), line_height * max_lines + 2


def render_art(art: str, font_path: str, size: tuple[int, int], color) -> Image.Image:
    font = ImageFont.truetype(font_path, FONT_SIZE)
    ascent, descent = font.getmetrics()
    image = Image.new("RGBA", size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    for i, line in enumerate(normalize(art).split("\n")):
        draw.text((1, 1 + i * (ascent + descent)), line, font=font, fill=color)
    return image


def render_dirt(font_path: str, color) -> Image.Image:
    font = ImageFont.truetype(font_path, DIRT_FONT_SIZE)
    ascent, descent = font.getmetrics()
    line_height = ascent + descent
    probe = ImageDraw.Draw(Image.new("RGBA", (8, 8)))
    char_width = probe.textlength("\u2812", font=font)
    count = int(DIRT_WIDTH / char_width) + 2
    top_pattern, bottom_pattern = load_dirt_patterns()

    def repeat(pattern: str) -> str:
        return (pattern * (count // len(pattern) + 1))[:count]

    image = Image.new("RGBA", (DIRT_WIDTH, line_height * 2 + 2), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.text((0, 1), repeat(top_pattern), font=font, fill=color)
    draw.text((0, 1 + line_height), repeat(bottom_pattern), font=font, fill=color)
    return image


def render_bubbles(font_path: str, color, frame: int) -> Image.Image:
    image = Image.new("RGBA", (450, 450), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    for x, size, phase in BUBBLE_TRACKS:
        offset = ((frame * BUBBLE_RISE) + phase * BUBBLE_RISE) % BUBBLE_CYCLE
        y = 420 - offset
        wobble = math.sin((frame + phase) * math.pi / 4) * 4
        if 120 <= y <= 430:
            font = ImageFont.truetype(font_path, size)
            draw.text((x + wobble, y), "\u00b0", font=font, fill=color, anchor="mm")
    return image


def render_preview(frame: Image.Image, dirt: Image.Image, font_path: str, color) -> Image.Image:
    preview = Image.new("RGBA", (450, 450), (0, 0, 0, 255))
    draw = ImageDraw.Draw(preview)

    time_font = ImageFont.truetype(font_path, 58)
    draw.text((225, 68), "12:34", font=time_font, fill=color, anchor="mm")

    bubble_font = ImageFont.truetype(font_path, 22)
    for x, y in ((170, 250), (286, 304), (208, 214), (312, 172), (150, 330)):
        draw.text((x, y), "\u00b0", font=bubble_font, fill=color, anchor="mm")

    target_width = 400
    scale = target_width / frame.width
    resized = frame.resize(
        (target_width, max(1, round(frame.height * scale))),
        Image.LANCZOS,
    )
    preview.alpha_composite(
        resized, ((450 - resized.width) // 2, (450 - resized.height) // 2)
    )

    info_font = ImageFont.truetype(font_path, 30)
    draw.text((225, 382), "85%  4231", font=info_font, fill=color, anchor="mm")
    preview.alpha_composite(dirt, (0, 450 - dirt.height))
    return preview


def main() -> None:
    arts = load_arts()
    font_path, _ = find_mono_font()
    font = ImageFont.truetype(font_path, FONT_SIZE)
    canvas = art_canvas(arts, font)

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for i, art in enumerate(arts, start=1):
        render_art(art, font_path, canvas, GREEN).save(OUT_DIR / f"shark_frame_{i}.png")
        render_art(art, font_path, canvas, WHITE).save(
            OUT_DIR / f"shark_frame_{i}_ambient.png"
        )

    dirt = render_dirt(font_path, GREEN)
    dirt.save(OUT_DIR / "dirt.png")
    dirt_ambient = render_dirt(font_path, WHITE)
    dirt_ambient.save(OUT_DIR / "dirt_ambient.png")

    for i in range(BUBBLE_FRAMES):
        render_bubbles(font_path, GREEN, i).save(OUT_DIR / f"bubbles_frame_{i + 1}.png")
        render_bubbles(font_path, WHITE, i).save(
            OUT_DIR / f"bubbles_frame_{i + 1}_ambient.png"
        )

    frame_1 = render_art(arts[0], font_path, canvas, GREEN)
    preview = render_preview(frame_1, dirt, font_path, GREEN)
    preview.save(OUT_DIR / "preview.png")

    screenshot_dir = ROOT / "resources/screenshots/wear"
    screenshot_dir.mkdir(parents=True, exist_ok=True)
    preview.save(screenshot_dir / "watchface-active.png")
    frame_1_ambient = render_art(arts[0], font_path, canvas, WHITE)
    ambient = render_preview(frame_1_ambient, dirt_ambient, font_path, WHITE)
    ambient.save(screenshot_dir / "watchface-ambient.png")

    print(f"font: {font_path}")
    print(f"frame size: {canvas[0]}x{canvas[1]} (aspect {canvas[0] / canvas[1]:.3f})")
    print(f"dirt size: {DIRT_WIDTH}x{dirt.height}")
    displayed_width = 400
    print(
        f"suggested PartImage: width={displayed_width} "
        f"height={round(displayed_width / (canvas[0] / canvas[1]))}"
    )


if __name__ == "__main__":
    main()
