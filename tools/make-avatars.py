"""Cut the twelve profile avatars out of the supplied sheet.

The sheet (tools/brand/avatars-sheet.webp) is a 4 × 3 grid of circular portraits on
off-white. Each circle is cropped to its own square, unchanged apart from undoing the
sheet's slight vertical squash so the circle is round, and everything outside the
circle is made transparent.

    python3 tools/make-avatars.py

Needs Pillow. Writes foursets-android/app/src/main/res/drawable-nodpi/avatar_<id>.webp
and docs/avatars-preview.png. The ids are what a profile stores (see data/Avatars.kt).
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
SIZE = 320          # px; sharp at the largest on-screen size (60dp at xxxhdpi = 240px)
SCALE = 4           # supersampling for the circle's anti-aliased edge
BACKGROUND = (247, 245, 244)

# Reading order of the sheet, row by row.
GRID = [
    ["male_01", "male_02", "male_03", "male_04"],
    ["female_01", "female_02", "male_05", "male_06"],
    ["female_03", "female_04", "male_07", "male_08"],
]


def runs(counts, threshold=3):
    out, start = [], None
    for i, count in enumerate(counts + [0]):
        if count > threshold and start is None:
            start = i
        elif count <= threshold and start is not None:
            out.append((start, i - 1))
            start = None
    return out


def main():
    sheet = Image.open(ROOT / "tools/brand/avatars-sheet.webp").convert("RGB")
    px = sheet.load()
    ink = lambda p: sum(abs(a - b) for a, b in zip(p, BACKGROUND)) >= 30
    columns = runs([sum(ink(px[x, y]) for y in range(sheet.height)) for x in range(sheet.width)])
    rows = runs([sum(ink(px[x, y]) for x in range(sheet.width)) for y in range(sheet.height)])
    assert len(columns) == 4 and len(rows) == 3, (columns, rows)

    mask = Image.new("L", (SIZE * SCALE, SIZE * SCALE), 0)
    ImageDraw.Draw(mask).ellipse((SCALE, SCALE, SIZE * SCALE - SCALE - 1, SIZE * SCALE - SCALE - 1), fill=255)
    mask = mask.resize((SIZE, SIZE), Image.LANCZOS)

    out = ROOT / "foursets-android/app/src/main/res/drawable-nodpi"
    out.mkdir(parents=True, exist_ok=True)
    preview = Image.new("RGBA", (4 * (SIZE + 24) + 24, 3 * (SIZE + 24) + 24), (255, 255, 255, 255))
    for r, (top, bottom) in enumerate(rows):
        for c, (left, right) in enumerate(columns):
            name = GRID[r][c]
            portrait = sheet.crop((left, top, right + 1, bottom + 1)).resize((SIZE, SIZE), Image.LANCZOS).convert("RGBA")
            portrait.putalpha(mask)
            portrait.save(out / f"avatar_{name}.webp", "WEBP", quality=92, method=6)
            preview.alpha_composite(portrait, (24 + c * (SIZE + 24), 24 + r * (SIZE + 24)))
    preview.convert("RGB").save(ROOT / "docs/avatars-preview.png")
    print("wrote", sum(len(row) for row in GRID), "avatars to", out.relative_to(ROOT))


if __name__ == "__main__":
    main()
