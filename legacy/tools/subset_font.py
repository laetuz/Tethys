#!/usr/bin/env python3
"""Subset DejaVu Sans for Tethys Legacy's braille art and terminal UI.

Requires fontTools (pip install fonttools). Source DejaVuSans.ttf from
matplotlib's mpl-data/fonts/ttf directory or the DejaVu project.
"""

import sys
from pathlib import Path

from fontTools import subset
from fontTools.ttLib import TTFont

UNICODES = [
    "U+0020-007E",
    "U+00A0-00FF",
    "U+2000-206F",
    "U+2661",
    "U+2665",
    "U+2800-28FF",
]

OUT = (
    Path(__file__).resolve().parent.parent
    / "app/src/main/assets/fonts/DejaVuSans.ttf"
)


def main() -> None:
    source = Path(sys.argv[1]) if len(sys.argv) > 1 else None
    if source is None or not source.exists():
        raise SystemExit("usage: subset_font.py /path/to/DejaVuSans.ttf")
    options = subset.Options()
    options.name_IDs = ["*"]
    options.name_legacy = True
    options.name_languages = ["*"]
    font = TTFont(str(source))
    subsetter = subset.Subsetter(options=options)
    codepoints = []
    for item in UNICODES:
        parts = item[2:].split("-")
        start = int(parts[0], 16)
        end = int(parts[-1], 16)
        codepoints.extend(range(start, end + 1))
    subsetter.populate(unicodes=codepoints)
    subsetter.subset(font)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    font.save(str(OUT))
    print(f"wrote {OUT}")


if __name__ == "__main__":
    main()
