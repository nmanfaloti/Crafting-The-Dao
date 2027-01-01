"""
The characters of the Heart Sutra, for the golden sutras of Shaolin (veil_sutra.fsh): how far from its strokes each place is.

    python tools/models3d/sutra_glyphs.py <font with Chinese characters>        (numpy, Pillow and opencv)
"""
import pathlib
import sys

import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont

TEXT = ("觀自在菩薩行深般若波羅蜜多時照見五蘊皆空度一切苦厄舍利子色不異空空不異色色即是空空即是色受想行識亦復如是舍利子是諸法空相不生不滅不垢不淨不增不減"
        "是故空中無色無受想行識無眼耳鼻舌身意無色聲香味觸法無眼界乃至無意識界無無明亦無無明盡乃至無老死亦無老死盡無苦集滅道無智亦無得以無所得故菩提薩埵"
        "依般若波羅蜜多故心無罣礙無罣礙故無有恐怖遠離顛倒夢想究竟涅槃三世諸佛依般若波羅蜜多故得阿耨多羅三藐三菩提")
SEAL = "佛"
CELL, ACROSS, ROWS = 64, 16, 14              # the last two rows hold the seal, twice as large
FINE, REACH = 6, 7                           # drawn this much larger; how far the strokes are felt, in pixels
OUT = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/vfx/sutra.png"


def sign(char, size):
    big = size * FINE
    font = ImageFont.truetype(sys.argv[1], int(big * 0.84))
    page = Image.new("L", (big, big))
    ImageDraw.Draw(page).text((big / 2, big / 2), char, 255, font, anchor="mm", stroke_width=big // 90, stroke_fill=255)
    inked = (np.asarray(page) > 127).astype(np.uint8)
    far = cv2.distanceTransform(inked, cv2.DIST_L2, 5) - cv2.distanceTransform(1 - inked, cv2.DIST_L2, 5)
    far = cv2.resize(far, (size, size), interpolation=cv2.INTER_AREA) / FINE
    return np.clip(127.5 + far / REACH * 127.5, 0, 255).astype(np.uint8)


sheet = np.zeros((CELL * (ROWS + 2), CELL * ACROSS), np.uint8)
for i in range(ACROSS * ROWS):
    y, x = divmod(i, ACROSS)
    sheet[y * CELL:(y + 1) * CELL, x * CELL:(x + 1) * CELL] = sign(TEXT[i % len(TEXT)], CELL)
sheet[ROWS * CELL:, :2 * CELL] = sign(SEAL, 2 * CELL)
OUT.parent.mkdir(parents=True, exist_ok=True)
Image.fromarray(sheet).convert("RGB").save(OUT, optimize=True)
print(OUT, len(TEXT))
