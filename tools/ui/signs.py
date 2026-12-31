#!/usr/bin/env python3
"""Draws the signs of the combat interface and of the book of cultivation: one white picture per Chinese character, tinted by the code.

Usage: python tools/ui/signs.py <font with Chinese characters>
The current ones come from Noto Sans CJK (SIL Open Font License), which Blender ships in datafiles/fonts.
The name of a picture is the one of its style; `_technique` and `_secret` are those of its two techniques.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

SIDE = 96
# Drawn larger, then reduced: smooth edges
OVERSAMPLE = 4
# Thickens the strokes, or they vanish on a small screen
STROKE = 0.018
OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/gui"
SMOOTH = '{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n'

SIGNS = {
    "none": "氣",
    "sabre": "刃", "sabre/tiger": "虎", "sabre/tiger_technique": "躍", "sabre/tiger_secret": "爪",
    "sword": "劍", "sword/plum": "梅", "sword/plum_technique": "枝", "sword/plum_secret": "冬",
    "sword/swallow": "燕", "sword/swallow_technique": "閃", "sword/swallow_secret": "舞",
    "spear": "槍", "spear/dragon": "龍", "spear/dragon_technique": "突", "spear/dragon_secret": "天",
    "spear/family": "楊", "spear/family_technique": "回", "spear/family_secret": "七",
    "gauntlets": "拳", "gauntlets/extremes": "極", "gauntlets/extremes_technique": "震", "gauntlets/extremes_secret": "山",
    "gauntlets/arhat": "掌", "gauntlets/arhat_technique": "還", "gauntlets/arhat_secret": "佛",
    "sword/taiji": "太", "sword/taiji_technique": "黏", "sword/taiji_secret": "圓",
    "katana": "刀", "katana/lightning": "雷", "katana/lightning_technique": "閃", "katana/lightning_secret": "月",
    "scythe": "鐮", "scythe/harvest": "禾", "scythe/harvest_technique": "輪", "scythe/harvest_secret": "終",
    "daggers": "匕", "daggers/claws": "爪", "daggers/claws_technique": "裂", "daggers/claws_secret": "影",
    "daggers/hidden_hands": "藏", "daggers/hidden_hands_technique": "煙", "daggers/hidden_hands_secret": "千",
    "bow": "弓", "bow/moon": "月", "bow/moon_technique": "躍", "bow/moon_secret": "雨",
}
# The way, and one for each realm
REALMS = {
    "dao": "道", "mortal_body": "凡", "body_refining": "體", "qi_gathering": "氣", "foundation_establishment": "基", "golden_core": "丹",
    "nascent_soul": "嬰", "soul_formation": "神", "mahayana": "乘", "grand_ascension": "昇", "tribulation_transcendence": "劫",
    "dao_refinement": "煉", "dao_integration": "合", "dao_fusion": "融", "heavenly_dao": "天",
}


def draw(font, sign):
    side = SIDE * OVERSAMPLE
    mask = Image.new("L", (side, side))
    ImageDraw.Draw(mask).text((side / 2, side / 2), sign, 255, font, "mm", stroke_width=round(side * STROKE), stroke_fill=255)
    # Centred on what is drawn, not on the box of the character
    left, top, right, bottom = mask.getbbox()
    centred = Image.new("L", (side, side))
    centred.paste(mask.crop((left, top, right, bottom)), ((side - right + left) // 2, (side - bottom + top) // 2))
    picture = Image.new("RGBA", (SIDE, SIDE), (255, 255, 255, 0))
    picture.putalpha(centred.resize((SIDE, SIDE), Image.LANCZOS))
    return picture


def main():
    font = ImageFont.truetype(sys.argv[1], round(SIDE * OVERSAMPLE * 0.84))
    signs = {f"combat/sign/{name}": sign for name, sign in SIGNS.items()} | {f"cultivation/sign/{name}": sign for name, sign in REALMS.items()}
    for name, sign in signs.items():
        path = OUTPUT / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        draw(font, sign).save(path)
        path.with_name(path.name + ".mcmeta").write_text(SMOOTH, encoding="utf-8", newline="\n")


main()
