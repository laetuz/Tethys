#!/usr/bin/env python3
"""Generate Art.java for the standalone legacy app from the shared Kotlin art."""

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
SHARK = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/Shark.kt"
FISH = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/FishArt.kt"
EGG = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/Egg.kt"
DIRT = ROOT / "shared/src/commonMain/kotlin/id/neotica/tethys/ui/screen/characters/DirtSurface.kt"
OUT = (
    ROOT
    / "legacy/app/src/main/java/id/neotica/tethys/legacy/Art.java"
)


def kotlin_triple(source: Path, name: str, private: bool = True) -> str:
    text = source.read_text(encoding="utf-8")
    prefix = "private val" if private else "val"
    match = re.search(
        rf'{prefix} {name}\s*=\s*"""\n(.*?)\n"""\.trimIndent\(\)',
        text,
        re.DOTALL,
    )
    if not match:
        raise SystemExit(f"Could not find {name} in {source}")
    return trim_indent(match.group(1))


def kotlin_const(source: Path, name: str) -> str:
    text = source.read_text(encoding="utf-8")
    match = re.search(rf'const val {name} = "([^"]*)"', text)
    if not match:
        raise SystemExit(f"Could not find {name} in {source}")
    return match.group(1)


def trim_indent(raw: str) -> str:
    lines = raw.split("\n")
    indents = [len(line) - len(line.lstrip()) for line in lines if line.strip()]
    common = min(indents) if indents else 0
    return "\n".join(line[common:] if line.strip() else "" for line in lines)


def art_value(raw: str) -> str:
    normalized = raw.replace(" ", "\u2800")
    out = []
    for ch in normalized:
        if ch == "\n":
            out.append("\\n")
        elif ch == "\\":
            out.append("\\\\")
        elif ch == '"':
            out.append('\\"')
        elif ord(ch) < 32 or ord(ch) > 126:
            out.append(f"\\u{ord(ch):04x}")
        else:
            out.append(ch)
    return "".join(out)


def main() -> None:
    shark1 = kotlin_triple(SHARK, "SHARK_NORMAL", private=False)
    shark2 = kotlin_triple(SHARK, "SHARK_NORMAL2", private=False)
    minnow = kotlin_triple(FISH, "MINNOW_LEFT")
    puffer = kotlin_triple(FISH, "PUFFER_LEFT")
    egg_intact = kotlin_triple(EGG, "EGG_INTACT")
    egg_crack_1 = kotlin_triple(EGG, "EGG_CRACK_1")
    egg_crack_2 = kotlin_triple(EGG, "EGG_CRACK_2")
    dirt_top = kotlin_const(DIRT, "TOP_PATTERN")
    dirt_bottom = kotlin_const(DIRT, "BOTTOM_PATTERN")

    lines = [
        "package id.neotica.tethys.legacy;",
        "",
        "final class Art {",
        f'    static final String[] SHARK_FRAMES = {{"{art_value(shark1)}", "{art_value(shark2)}"}};',
        f'    static final String MINNOW = "{art_value(minnow)}";',
        f'    static final String PUFFER = "{art_value(puffer)}";',
        f'    static final String EGG_INTACT = "{art_value(egg_intact)}";',
        f'    static final String EGG_CRACK_1 = "{art_value(egg_crack_1)}";',
        f'    static final String EGG_CRACK_2 = "{art_value(egg_crack_2)}";',
        f'    static final String DIRT_TOP = "{art_value(dirt_top)}";',
        f'    static final String DIRT_BOTTOM = "{art_value(dirt_bottom)}";',
        "",
        "    private Art() {",
        "    }",
        "",
        "    static String mirror(String art) {",
        "        String[] lines = art.split(\"\\n\", -1);",
        "        int max = 0;",
        "        for (String line : lines) {",
        "            if (line.length() > max) {",
        "                max = line.length();",
        "            }",
        "        }",
        "        StringBuilder out = new StringBuilder();",
        "        for (int row = 0; row < lines.length; row++) {",
        "            if (row > 0) {",
        "                out.append('\\n');",
        "            }",
        "            String line = lines[row];",
        "            for (int col = max - 1; col >= 0; col--) {",
        "                char ch = col < line.length() ? line.charAt(col) : '\\u2800';",
        "                out.append(mirrorBraille(ch));",
        "            }",
        "        }",
        "        return out.toString();",
        "    }",
        "",
        "    private static char mirrorBraille(char ch) {",
        "        if (ch < '\\u2800' || ch > '\\u28ff') {",
        "            return ch;",
        "        }",
        "        int base = ch - 0x2800;",
        "        int mirrored = 0;",
        "        if ((base & 0x01) != 0) mirrored |= 0x08;",
        "        if ((base & 0x08) != 0) mirrored |= 0x01;",
        "        if ((base & 0x02) != 0) mirrored |= 0x10;",
        "        if ((base & 0x10) != 0) mirrored |= 0x02;",
        "        if ((base & 0x04) != 0) mirrored |= 0x20;",
        "        if ((base & 0x20) != 0) mirrored |= 0x04;",
        "        if ((base & 0x40) != 0) mirrored |= 0x80;",
        "        if ((base & 0x80) != 0) mirrored |= 0x40;",
        "        return (char) (0x2800 + mirrored);",
        "    }",
        "}",
        "",
    ]
    OUT.write_text("\n".join(lines), encoding="utf-8")
    print(f"wrote {OUT}")


if __name__ == "__main__":
    main()
