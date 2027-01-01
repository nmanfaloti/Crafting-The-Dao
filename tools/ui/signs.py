#!/usr/bin/env python3
"""Draws the signs of the combat interface and of the book of cultivation: one white picture per Chinese character, tinted by the code.

Usage: python tools/ui/signs.py <unifont .hex file>
They come from GNU Unifont (SIL Open Font License), the font Minecraft itself writes these characters with: each is drawn by hand on 16 pixels,
where a smooth font reduced to that size only leaves a blot. The game has the file in minecraft/font/unifont.zip.
The name of a picture is the one of its style; `_technique` and `_secret` are those of its two techniques.
"""
import sys
from pathlib import Path

from PIL import Image

SIDE = 16
OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/gui"

SIGNS = {
    "none": "氣",
    "sabre": "刃", "sabre/tiger": "虎", "sabre/tiger_technique": "躍", "sabre/tiger_secret": "爪",
    "sword": "劍", "sword/plum": "梅", "sword/plum_technique": "枝", "sword/plum_secret": "冬",
    "sword/swallow": "燕", "sword/swallow_technique": "閃", "sword/swallow_secret": "舞",
    "spear": "槍", "spear/dragon": "龍", "spear/dragon_technique": "突", "spear/dragon_secret": "天",
    "spear/family": "楊", "spear/family_technique": "回", "spear/family_secret": "七",
    "gauntlets": "拳", "gauntlets/extremes": "極", "gauntlets/extremes_technique": "震", "gauntlets/extremes_secret": "山",
    "gauntlets/arhat": "掌", "gauntlets/arhat_technique": "還", "gauntlets/arhat_secret": "佛",
    "sword/seven_stars": "星", "sword/seven_stars_technique": "符", "sword/seven_stars_secret": "斗",
    "sword/emperor": "帝", "sword/emperor_technique": "壓", "sword/emperor_secret": "天",
    "katana/silent": "默", "katana/silent_technique": "無", "katana/silent_secret": "納",
    "sword/demon": "魔", "sword/demon_technique": "炎", "sword/demon_secret": "歸",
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


def draw(rows):
    picture = Image.new("RGBA", (SIDE, SIDE), (255, 255, 255, 0))
    for y in range(SIDE):
        row = int(rows[4 * y:4 * y + 4], 16)
        for x in range(SIDE):
            if row >> (SIDE - 1 - x) & 1:
                picture.putpixel((x, y), (255, 255, 255, 255))
    return picture


def main():
    font = dict(line.strip().split(":") for line in Path(sys.argv[1]).read_text(encoding="ascii").splitlines())
    signs = {f"combat/sign/{name}": sign for name, sign in SIGNS.items()} | {f"cultivation/sign/{name}": sign for name, sign in REALMS.items()}
    for name, sign in signs.items():
        path = OUTPUT / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        draw(font[f"{ord(sign):04X}"]).save(path)
        # Its pixels stay square
        path.with_name(path.name + ".mcmeta").unlink(missing_ok=True)


main()
