#!/usr/bin/env python3
"""Render a small legacy live-wallpaper preview without third-party packages."""

import struct
import zlib
from pathlib import Path

WIDTH = 320
HEIGHT = 240
OUT = (
    Path(__file__).resolve().parent.parent
    / "app/src/main/res/drawable/wallpaper_preview.png"
)

BLACK = (0, 0, 0)
SHARK = (0, 255, 65)
PLANT = (0, 200, 83)
BUBBLE = (0, 163, 42)
GROUND = (12, 82, 32)
FISH = (0, 255, 65)
FOOD = (182, 255, 122)


class Canvas:
    def __init__(self):
        self.pixels = [[BLACK for _ in range(WIDTH)] for _ in range(HEIGHT)]

    def put(self, x, y, color):
        if 0 <= x < WIDTH and 0 <= y < HEIGHT:
            self.pixels[y][x] = color

    def rect(self, x, y, w, h, color):
        for py in range(max(0, y), min(HEIGHT, y + h)):
            row = self.pixels[py]
            for px in range(max(0, x), min(WIDTH, x + w)):
                row[px] = color

    def circle(self, cx, cy, radius, color):
        r2 = radius * radius
        for py in range(cy - radius, cy + radius + 1):
            for px in range(cx - radius, cx + radius + 1):
                if (px - cx) ** 2 + (py - cy) ** 2 <= r2:
                    self.put(px, py, color)

    def ring(self, cx, cy, radius, color):
        r2 = radius * radius
        inner = (radius - 1) * (radius - 1)
        for py in range(cy - radius, cy + radius + 1):
            for px in range(cx - radius, cx + radius + 1):
                d = (px - cx) ** 2 + (py - cy) ** 2
                if inner < d <= r2:
                    self.put(px, py, color)

    def line(self, x1, y1, x2, y2, color, thickness=1):
        steps = max(abs(x2 - x1), abs(y2 - y1), 1)
        for i in range(steps + 1):
            x = round(x1 + (x2 - x1) * i / steps)
            y = round(y1 + (y2 - y1) * i / steps)
            if thickness <= 1:
                self.put(x, y, color)
            else:
                self.rect(x - thickness // 2, y - thickness // 2, thickness, thickness, color)

    def ellipse(self, cx, cy, rx, ry, color):
        for py in range(cy - ry, cy + ry + 1):
            for px in range(cx - rx, cx + rx + 1):
                dx = (px - cx) / float(rx)
                dy = (py - cy) / float(ry)
                if dx * dx + dy * dy <= 1.0:
                    self.put(px, py, color)

    def triangle(self, p1, p2, p3, color):
        xs = [p1[0], p2[0], p3[0]]
        ys = [p1[1], p2[1], p3[1]]
        for py in range(min(ys), max(ys) + 1):
            for px in range(min(xs), max(xs) + 1):
                d1 = (px - p2[0]) * (p1[1] - p2[1]) - (p1[0] - p2[0]) * (py - p2[1])
                d2 = (px - p3[0]) * (p2[1] - p3[1]) - (p2[0] - p3[0]) * (py - p3[1])
                d3 = (px - p1[0]) * (p3[1] - p1[1]) - (p3[0] - p1[0]) * (py - p1[1])
                has_neg = d1 < 0 or d2 < 0 or d3 < 0
                has_pos = d1 > 0 or d2 > 0 or d3 > 0
                if not (has_neg and has_pos):
                    self.put(px, py, color)

    def write_png(self, path):
        raw = bytearray()
        for row in self.pixels:
            raw.append(0)
            for r, g, b in row:
                raw.extend((r, g, b))

        def chunk(kind, data):
            return (
                struct.pack(">I", len(data))
                + kind
                + data
                + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)
            )

        png = b"\x89PNG\r\n\x1a\n"
        png += chunk(b"IHDR", struct.pack(">IIBBBBB", WIDTH, HEIGHT, 8, 2, 0, 0, 0))
        png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        png += chunk(b"IEND", b"")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(png)


def main():
    c = Canvas()
    c.rect(0, 0, WIDTH, HEIGHT, BLACK)

    # Plants
    for x, h in ((38, 64), (78, 48), (246, 58), (286, 40)):
        c.line(x, HEIGHT - 18, x + 5, HEIGHT - 18 - h, PLANT, 2)
        c.line(x + 2, HEIGHT - 18 - h // 2, x - 9, HEIGHT - 18 - h * 2 // 3, PLANT, 2)
        c.line(x + 3, HEIGHT - 18 - h // 2, x + 14, HEIGHT - 18 - h * 2 // 3, PLANT, 2)

    # Bubbles
    for cx, cy, radius in ((112, 158, 6), (126, 132, 4), (207, 146, 4), (232, 108, 3)):
        c.ring(cx, cy, radius, BUBBLE)

    # Small fish
    c.ellipse(104, 112, 13, 5, FISH)
    c.triangle((91, 112), (82, 105), (82, 119), FISH)
    c.ellipse(216, 100, 11, 4, FISH)
    c.triangle((227, 100), (236, 94), (236, 106), FISH)

    # Shark silhouette
    c.ellipse(166, 138, 52, 18, SHARK)
    c.triangle((130, 132), (148, 96), (160, 132), SHARK)
    c.triangle((192, 138), (224, 118), (214, 146), SHARK)
    c.triangle((124, 138), (96, 116), (108, 140), SHARK)
    c.triangle((124, 138), (98, 158), (112, 146), SHARK)
    c.triangle((188, 150), (198, 168), (176, 150), SHARK)
    c.circle(203, 131, 2, BLACK)

    # Feed pellet
    c.circle(154, 204, 3, FOOD)

    # Dirt/ground
    c.rect(0, HEIGHT - 18, WIDTH, 18, GROUND)
    for x in range(0, WIDTH, 12):
        c.rect(x + 2, HEIGHT - 15, 5, 2, PLANT)
        c.rect(x + 7, HEIGHT - 10, 4, 2, PLANT)

    c.write_png(OUT)
    print(f"wrote {OUT}")


if __name__ == "__main__":
    main()
