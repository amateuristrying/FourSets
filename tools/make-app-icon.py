"""Generate the FourSets app icon for iOS and Android from one design.

Pixel-art lime dumbbell with black pixel outlines and simple shading, above a bold
outlined "Foursets" wordmark (Archivo Black, OFL), on white.

    python3 tools/make-app-icon.py

Needs Pillow. Writes:
  foursets-ios/FourSets/Assets.xcassets/AppIcon.appiconset/AppIcon.png   (1024², full bleed)
  foursets-android/app/src/main/res/mipmap-*/ic_launcher_foreground.png  (adaptive, safe zone)
  foursets-android/app/src/main/res/mipmap-*/ic_launcher_monochrome.png  (themed icons)
  docs/app-icon-preview.png                                             (rounded preview)
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageChops, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
LIME = (218, 247, 58)
LIME_LIGHT = (236, 252, 140)
LIME_DARK = (184, 214, 26)
BLACK = (12, 12, 12)
WHITE = (255, 255, 255)

# ---- Pixel-art dumbbell on a 31 × 14 grid (lime shapes; outlines are derived) ----
COLS, ROWS = 31, 14

def mirror(c0, c1):
    return COLS - 1 - c1, COLS - 1 - c0

LEFT_SHAPES = [
    # (col0, col1, row0, row1)
    [(1, 1, 6, 7)],                                   # end cap
    [(2, 2, 5, 8), (3, 4, 3, 10)],                    # small plate, stepped edge
    [(6, 8, 1, 12)],                                  # large plate
]
BAR = [(10, 20, 6, 7)]

def shapes():
    result = [BAR]
    for shape in LEFT_SHAPES:
        result.append(shape)
        result.append([(*mirror(c0, c1), r0, r1) for c0, c1, r0, r1 in shape])
    return result

def cells(shape):
    return {(c, r) for c0, c1, r0, r1 in shape for c in range(c0, c1 + 1) for r in range(r0, r1 + 1)}

def dumbbell(unit):
    """RGBA dumbbell; every lime shape gets its own 1-cell black outline."""
    pad = 1
    image = Image.new("RGBA", ((COLS + 2 * pad) * unit, (ROWS + 2 * pad) * unit), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    all_shapes = [cells(s) for s in shapes()]

    def box(c, r):
        x, y = (c + pad) * unit, (r + pad) * unit
        return [x, y, x + unit - 1, y + unit - 1]

    # Outlines: the 8-neighbourhood ring around each shape, drawn first.
    for shape in all_shapes:
        for c, r in shape:
            for dc in (-1, 0, 1):
                for dr in (-1, 0, 1):
                    neighbour = (c + dc, r + dr)
                    if neighbour not in shape:
                        draw.rectangle(box(*neighbour), fill=BLACK)
    # Lime fill with light top/left and darker bottom, per shape.
    for shape in all_shapes:
        rows = [r for _, r in shape]
        top, bottom = min(rows), max(rows)
        cols = [c for c, _ in shape]
        left = min(cols)
        for c, r in shape:
            colour = LIME
            if r <= top + (1 if bottom - top > 3 else 0) or c == left:
                colour = LIME_LIGHT
            if bottom - top > 3 and r >= bottom - 1:
                colour = LIME_DARK
            draw.rectangle(box(c, r), fill=colour)
    return image

def wordmark(height):
    font = ImageFont.truetype(str(ROOT / "foursets-ios/FourSets/Resources/Archivo.ttf"), height)
    font.set_variation_by_axes([900, 112])  # axes are (weight, width): Black, slightly expanded
    text = "Foursets"
    stroke = max(2, height // 9)
    left, top, right, bottom = font.getbbox(text, stroke_width=stroke)
    image = Image.new("RGBA", (right - left + 4, bottom - top + 4), (0, 0, 0, 0))
    ImageDraw.Draw(image).text((2 - left, 2 - top), text, font=font, fill=LIME, stroke_width=stroke, stroke_fill=BLACK)
    return image

def artwork(width):
    """Dumbbell above wordmark, `width` px wide, transparent background."""
    unit = max(2, round(width / (COLS + 2)))
    bell = dumbbell(unit)
    word = wordmark(round(width * 0.20))
    scale = width * 0.92 / word.width
    word = word.resize((round(word.width * scale), round(word.height * scale)), Image.LANCZOS)
    gap = round(width * 0.04)
    canvas = Image.new("RGBA", (max(bell.width, word.width), bell.height + gap + word.height), (0, 0, 0, 0))
    canvas.alpha_composite(bell, ((canvas.width - bell.width) // 2, 0))
    canvas.alpha_composite(word, ((canvas.width - word.width) // 2, bell.height + gap))
    return canvas

def place(art, size, content_width, background):
    art = art.resize((round(content_width), round(art.height * content_width / art.width)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), background)
    canvas.alpha_composite(art, ((size - art.width) // 2, (size - art.height) // 2))
    return canvas

def main():
    master = artwork(2048)

    # iOS: full-bleed square; the system applies its own corner mask.
    ios = place(master, 1024, 1024 * 0.80, WHITE + (255,)).convert("RGB")
    ios_path = ROOT / "foursets-ios/FourSets/Assets.xcassets/AppIcon.appiconset/AppIcon.png"
    ios.save(ios_path)

    # Android adaptive: 108dp canvas, artwork inside the 66dp safe circle.
    densities = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    res = ROOT / "foursets-android/app/src/main/res"
    for name, factor in densities.items():
        size = round(108 * factor)
        foreground = place(master, size, size * 0.56, (0, 0, 0, 0))
        folder = res / f"mipmap-{name}"
        folder.mkdir(parents=True, exist_ok=True)
        foreground.save(folder / "ic_launcher_foreground.png")
        alpha = foreground.getchannel("A")
        mono = Image.new("RGBA", foreground.size, (255, 255, 255, 0))
        mono.putalpha(alpha)
        mono.save(folder / "ic_launcher_monochrome.png")

    # Preview with a rounded mask, for docs and review.
    preview = ios.copy().convert("RGBA")
    mask = Image.new("L", preview.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, 1023, 1023], radius=230, fill=255)
    out = Image.new("RGBA", preview.size, (0, 0, 0, 0))
    out.paste(preview, mask=mask)
    out.save(ROOT / "docs/app-icon-preview.png")
    print("wrote", ios_path.relative_to(ROOT), "and Android mipmaps")

if __name__ == "__main__":
    main()
