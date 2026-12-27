#!/usr/bin/env python3
"""Makes the little films of the book of cultivation: one picture per film, all its frames side by side.

Usage: python tools/ui/book_clips.py <folder of the frames>
The frames are screenshots of the game, one every 2 ticks, without the interface: <folder>/<take>_<number>.png.
The game reads the pictures with client/cultivation/livre/Film.java: copy there the numbers this script prints.
"""
import sys
from pathlib import Path

from PIL import Image, ImageStat

SIZE = (320, 180)
COLUMNS = 5
MOST = 40
QUALITY = 80
OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/gui/cultivation/film"

# name: takes, first and last frame kept, and the part of the screen to show if not all of it
FILMS = {
    "mediter": (["mediter"], 0, 59), "lieux": (["lieux"], 0, 59), "tribulation": (["tribulation"], 0, 108),
    "body_refining": (["t02"], 0, 74), "qi_gathering": (["t03"], 0, 76), "foundation_establishment": (["saut0", "saut1", "saut2", "saut3"], 0, 21, (110, 40, 590, 310)),
    "golden_core": (["minerais"], 0, 49), "royaumes": (["t05"], 0, 124), "nascent_soul": (["ame"], 0, 22), "soul_formation": (["t07"], 0, 145),
    "mahayana": (["t08"], 0, 150), "grand_ascension": (["pas0", "pas1"], 0, 21, (90, 105, 490, 330)), "tribulation_transcendence": (["foudre0", "foudre1"], 0, 24),
    "dao_refinement": (["aura"], 0, 36), "dao_integration": (["t12"], 0, 122), "dao_fusion": (["t13"], 0, 146), "heavenly_dao": (["t14"], 0, 240),
}


def is_flash(frame):
    """A frame of one colour would only blink on a page."""
    return max(ImageStat.Stat(frame).stddev) < 12


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    folder = Path(sys.argv[1])
    for name, (takes, first, last, *part) in FILMS.items():
        paths = [path for take in takes for path in sorted(folder.glob(f"{take}_[0-9][0-9][0-9].png"))][first:last + 1]
        if not paths:
            print("missing:", name)
            continue
        count = min(MOST, len(paths))
        frames = [Image.open(paths[round(i * (len(paths) - 1) / max(1, count - 1))]).convert("RGB").crop(part[0] if part else None).resize(SIZE, Image.LANCZOS) for i in range(count)]
        for i in range(1, count):
            if is_flash(frames[i]):
                frames[i] = frames[i - 1]
        sheet = Image.new("RGB", (SIZE[0] * COLUMNS, SIZE[1] * -(-count // COLUMNS)))
        for i, frame in enumerate(frames):
            sheet.paste(frame, (i % COLUMNS * SIZE[0], i // COLUMNS * SIZE[1]))
        path = OUTPUT / f"{name}.jpg"
        sheet.save(path, quality=QUALITY, optimize=True)
        print(f"{name.upper()}({count}, {len(paths) * 2}),  {path.stat().st_size // 1024} KB")


main()
