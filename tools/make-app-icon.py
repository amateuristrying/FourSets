"""Generate the FourSets app icon for iOS and Android from one design.

The angular "FS" mark in lime on black. The mark lives in tools/brand/fs-mark.png
(lime on transparent, cut from the supplied artwork).

    python3 tools/make-app-icon.py

Needs Pillow. Writes:
  foursets-ios/FourSets/Assets.xcassets/AppIcon.appiconset/AppIcon.png   (1024², full bleed)
  foursets-android/app/src/main/res/mipmap-*/ic_launcher_foreground.png  (adaptive, safe zone)
  foursets-android/app/src/main/res/mipmap-*/ic_launcher_monochrome.png  (themed icons)
  docs/app-icon-preview.png                                             (rounded preview)
The Android background colour is @color/icon_background (#000000).
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
BLACK = (0, 0, 0)


def place(art, size, content_width, background):
    art = art.resize((round(content_width), round(art.height * content_width / art.width)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), background)
    canvas.alpha_composite(art, ((size - art.width) // 2, (size - art.height) // 2))
    return canvas


def main():
    mark = Image.open(ROOT / "tools/brand/fs-mark.png").convert("RGBA")

    # iOS: full-bleed square; the system applies its own corner mask.
    ios = place(mark, 1024, 1024 * 0.60, BLACK + (255,)).convert("RGB")
    ios_path = ROOT / "foursets-ios/FourSets/Assets.xcassets/AppIcon.appiconset/AppIcon.png"
    ios.save(ios_path)

    # Android adaptive: 108dp canvas; the wide mark's corners stay inside the 66dp safe circle.
    densities = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    res = ROOT / "foursets-android/app/src/main/res"
    for name, factor in densities.items():
        size = round(108 * factor)
        foreground = place(mark, size, size * 0.52, (0, 0, 0, 0))
        folder = res / f"mipmap-{name}"
        folder.mkdir(parents=True, exist_ok=True)
        foreground.save(folder / "ic_launcher_foreground.png")
        mono = Image.new("RGBA", foreground.size, (255, 255, 255, 0))
        mono.putalpha(foreground.getchannel("A"))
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
