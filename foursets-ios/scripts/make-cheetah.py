"""Sample the user's cheetah video; no generated or third-party motion.

Usage: python3 foursets-ios/scripts/make-cheetah.py /path/to/cheetah-running.mp4
Requires ffmpeg and Pillow. The source holds each of nine poses for five frames
at 30 fps; frame 45 repeats frame 0. Keep exactly one 1.5-second cycle, without
duplicating its first pose at the seam. A fixed crop preserves body/tail motion.
"""

import hashlib
import json
from pathlib import Path
import subprocess
import sys
import tempfile

from PIL import Image, ImageChops


def pack_zero_runs(data):
    result = bytearray()
    start = 0
    while start < len(data):
        is_zero = data[start] == 0
        end = start + 1
        while end < min(start + 128, len(data)) and (data[end] == 0) == is_zero:
            end += 1
        count = end - start
        result.append(count - 1 if is_zero else count + 127)
        if not is_zero:
            result.extend(data[start:end])
        start = end
    return result


def main():
    source = Path(sys.argv[1]).resolve()
    resources = Path(__file__).resolve().parents[1] / 'FourSets' / 'Resources'
    width, height = 224, 134
    crop = (68, 184, 652, 534)
    pixels = bytearray()
    with tempfile.TemporaryDirectory(prefix='foursets-cheetah-') as temp:
        subprocess.run([
            'ffmpeg', '-v', 'error', '-i', str(source), '-frames:v', '45',
            str(Path(temp) / '%03d.png')
        ], check=True)
        for frame in range(0, 45, 5):
            rgb = Image.open(Path(temp) / f'{frame + 1:03d}.png').convert('RGB')
            # The reference is a black silhouette on a pure red background.
            # Key red BEFORE resampling, preserving the thin feet and tail.
            mask = ImageChops.invert(rgb.getchannel('R')).point(
                lambda value: 255 if value > 150 else 0
            )
            mask = mask.crop(crop).resize((width, height), Image.Resampling.LANCZOS)
            pixels.extend(value if value >= 35 else 0 for value in mask.tobytes())
    metadata = {
        'size': width,
        'height': height,
        'durations': [167, 166, 167] * 3,
        'posterFrame': 0,
        'source': source.name,
        'sourceSHA256': hashlib.sha256(source.read_bytes()).hexdigest(),
        'sourceFrames': list(range(0, 45, 5)),
        'sourceFPS': 30,
        'crop': list(crop),
        'encoding': 'zero-run: 0..127 skip n+1; 128..255 copy n-127',
    }
    packed = pack_zero_runs(pixels)
    (resources / 'cheetah.bin').write_bytes(packed)
    (resources / 'cheetah.json').write_text(json.dumps(metadata, indent=2) + '\n')
    print(f'{width} × {height}, 9 poses, 1500 ms; {len(packed):,} bytes')


if __name__ == '__main__':
    main()
