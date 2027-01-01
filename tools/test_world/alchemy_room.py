"""Writes the data pack that builds the alchemy room. Run it, then in the world: /reload and /function ctd_salle:build.
The room is built around whoever calls the function, on the floor they stand on, open to the south.

    py tools/test_world/alchemy_room.py "run/saves/Test Forge"
"""
import json, sys
from pathlib import Path

BLOCKS = [
    # shell: floor sunk by one, so that the rug is flush and the rune of the cushion lies on it
    ("fill", -5, -1, -5, 5, 5, 5, "air"),
    ("fill", -5, -1, -5, 5, -1, 5, "dark_oak_planks"), ("fill", -5, 5, -5, 5, 5, 5, "dark_oak_planks"),
    ("fill", -5, 0, -5, 5, 4, -5, "yellow_terracotta"), ("fill", -5, 0, 5, 5, 4, 5, "yellow_terracotta"),
    ("fill", -5, 0, -5, -5, 4, 5, "yellow_terracotta"), ("fill", 5, 0, -5, 5, 4, 5, "yellow_terracotta"),
    ("fill", -4, 0, -5, 4, 0, -5, "stripped_mangrove_log[axis=x]"), ("fill", -4, 1, -5, 4, 1, -5, "stripped_dark_oak_log[axis=x]"),
    ("fill", -4, 4, -5, 4, 4, -5, "mangrove_planks"),
    ("fill", -5, 4, -5, -5, 4, 5, "mangrove_planks"), ("fill", 5, 4, -5, 5, 4, 5, "mangrove_planks"),
    ("fill", -1, 0, 5, 1, 2, 5, "air"),
    ("fill", -4, 4, -2, 4, 4, -2, "stripped_mangrove_log[axis=x]"), ("fill", -4, 4, 2, 4, 4, 2, "stripped_mangrove_log[axis=x]"),
    *[("fill", x, 0, z, x, 4, z, "stripped_mangrove_log") for x in (-5, 5) for z in (-5, -2, 2, 5)],
    *[("set", x, 0, z, "polished_andesite") for x in (-5, 5) for z in (-5, -2, 2, 5)],
    ("fill", -1, -1, -1, 1, -1, 2, "red_wool"),
    # furniture, from the ground up
    *[("set", x, y, -4, "ctdmod:apothecary_cabinet[facing=south]") for y in (0, 1) for x in (-4, -3)],
    *[("set", x, y, -4, "ctdmod:scroll_rack[facing=south]") for y in (0, 1) for x in (3, 4)],
    ("set", -4, 2, -4, "ctdmod:crystal_lamp_qi[facing=south]"),
    ("set", 4, 2, -4, "ctdmod:crystal_lamp_fire[facing=south]"),
    ("set", 0, 2, -4, "ctdmod:pill_shelf[facing=south]"),
    ("set", 0, 0, -3, "ctdmod:incense_burner[facing=south]"),
    ("set", -2, 0, -3, "ctdmod:crystal_lamp_wood[facing=south]"),
    ("set", 3, 0, -1, "ctdmod:formation_table[facing=south]"),
    ("set", -4, 0, 0, "ctdmod:herb_rack[facing=east]"),
    ("set", 0, 0, 0, "ctdmod:meditation_cushion[facing=south]"),
    ("set", 3, 0, 1, "ctdmod:crystal_lamp_fire[facing=south]"),
    ("set", -3, 0, 2, "ctdmod:crystal_lamp_qi[facing=south]"),
]


def main(world):
    pack = Path(world) / "datapacks/ctd_salle"
    (pack / "data/ctd_salle/function").mkdir(parents=True, exist_ok=True)
    (pack / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": "Salle d'alchimie"}}), "utf8")
    lines = []
    for kind, *at, block in BLOCKS:
        lines.append(("fill " if kind == "fill" else "setblock ") + " ".join(f"~{n or ''}" for n in at) + " " + (block if ":" in block else "minecraft:" + block))
    (pack / "data/ctd_salle/function/build.mcfunction").write_text("\n".join(lines) + "\n", "utf8")


if __name__ == "__main__":
    main(sys.argv[1])
