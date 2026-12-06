"""Generate the FourSets app icon for iOS and Android from one design.

"FS" initials in Archivo Black (OFL), lime with a heavy black outline, on white.

    python3 tools/make-app-icon.py

Needs Pillow. Writes:
  foursets-ios/FourSets/Assets.xcassets/AppIcon.appiconset/AppIcon.png   (1024², full bleed)
  foursets-android/app/src/main/res/mipmap-*/ic_launcher_foreground.png  (adaptive, safe zone)
  foursets-android/app/src/main/res/mipmap-*/ic_launcher_monochrome.png  (themed icons)
  docs/app-icon-preview.png                                             (rounded preview)
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
LIME = (218, 247, 58)
BLACK = (12, 12, 12)
WHITE = (255, 255, 255)


def artwork(height):
    """The outlined initials on a transparent canvas, about `height` px tall."""
    font = ImageFont.truetype(str(ROOT / "foursets-ios/FourSets/Resources/Archivo.ttf"), height)
    font.set_variation_by_axes([900, 112])  # axes are (weight, width): Black, slightly expanded
    text = "FS"
    stroke = max(2, height // 12)
    left, top, right, bottom = font.getbbox(text, stroke_width=stroke)
    image = Image.new("RGBA", (right - left + 8, bottom - top + 8), (0, 0, 0, 0))
    ImageDraw.Draw(image).text((4 - left, 4 - top), text, font=font, fill=LIME,
                               stroke_width=stroke, stroke_fill=BLACK)
    return image


def place(art, size, content_width, background):
    art = art.resize((round(content_width), round(art.height * content_width / art.width)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), background)
    canvas.alpha_composite(art, ((size - art.width) // 2, (size - art.height) // 2))
    return canvas

def main():
    master = artwork(1600)

    # iOS: full-bleed square; the system applies its own corner mask.
    ios = place(master, 1024, 1024 * 0.66, WHITE + (255,)).convert("RGB")
    ios_path = ROOT / "foursets-ios/FourSets/Assets.xcassets/AppIcon.appiconset/AppIcon.png"
    ios.save(ios_path)

    # Android adaptive: 108dp canvas, artwork inside the 66dp safe circle.
    densities = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    res = ROOT / "foursets-android/app/src/main/res"
    for name, factor in densities.items():
        size = round(108 * factor)
        foreground = place(master, size, size * 0.50, (0, 0, 0, 0))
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
