"""
Icons of the remedies, 16x16: a layer as it is, and a grey one that the game tints with the colour of the herb.

    python tools/remedy_icons.py            (needs Pillow)
"""
import pathlib

from PIL import Image

OUT = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod/textures/item"
PLAIN = {
    "k": "#2a1a10", "b": "#5d3d22", "B": "#86602f", "t": "#c9a35a", "T": "#ecd08c",     # stems and twine
    "o": "#3f5560", "g": "#9fc3cf", "G": "#e6f6fa", "c": "#6b4526", "C": "#a8743f",     # glass and cork
    "p": "#8a7550", "P": "#d9c69a", "W": "#f3e8c8", "r": "#8e2b22", "R": "#c4473a",     # paper and cord
}
# Greys: from the shadow to the light
GREY = {"1": 70, "2": 112, "3": 158, "4": 205, "5": 250}

ICONS = {
    # a bunch held head down by its twine
    "dried_herb": [
        "......kBk.......",
        ".....kBbBk......",
        ".....kbBbk......",
        "......TtT.......",
        ".....tTtTt......",
        "....123231......",
        "...12344321.....",
        "...13423431.....",
        "..1243.23421....",
        "..134213.2431...",
        ".124.132412431..",
        ".13..124.21.31..",
        ".2..1341.132.2..",
        "....13...13.....",
        "....2.....2.....",
        "................",
    ],
    # a round flask, a leaf in the tea
    "infusion": [
        "......cCc.......",
        "......cCc.......",
        ".....ogGgo......",
        "......oGo.......",
        "......ogo.......",
        ".....og.go......",
        "....oG...go.....",
        "...oG.....go....",
        "..og4555554go...",
        "..o344444443o...",
        "..o334432333o...",
        "..o233323332o...",
        "..o222222222o...",
        "...o2222222o....",
        "....o11111o.....",
        ".....ooooo......",
    ],
    # a folded paper, stained by the paste, tied with a red cord
    "poultice": [
        "................",
        "................",
        "...pppppppppp...",
        "..pWWWWRWWWWPp..",
        "..pW22PRP332Pp..",
        "..pW243R3443Pp..",
        "..p2344R4543pp..",
        "..prrrRRRrrrrp..",
        "..p2344R4432Pp..",
        "..pW233R3332Pp..",
        "..pW12PRP221Pp..",
        "..pWPPPrPPPPPp..",
        "...pppppppppp...",
        "................",
        "................",
        "................",
    ],
}


def main():
    for name, rows in ICONS.items():
        plain, tint = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
        for y, row in enumerate(rows):
            assert len(row) == 16, (name, y, len(row))
            for x, c in enumerate(row):
                if c in GREY:
                    tint.putpixel((x, y), (GREY[c],) * 3 + (255,))
                elif c != ".":
                    plain.putpixel((x, y), tuple(int(PLAIN[c][i:i + 2], 16) for i in (1, 3, 5)) + (255,))
        plain.save(OUT / f"{name}.png")
        tint.save(OUT / f"{name}_tint.png")


if __name__ == "__main__":
    main()
