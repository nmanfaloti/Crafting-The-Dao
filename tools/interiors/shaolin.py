"""Interiors of the Shaolin temple, as a data pack of its own, laid over the shell of the buildings.

    py tools/interiors/shaolin.py "run/saves/Builds des sectes" 2890 -60 0

The three numbers are the block where the temple was laid; a new version of the temple only needs new numbers.
Each room is furnished once, the first time a player comes near it, and only if its building is really there.
/function interieurs:refaire furnishes everything again.

Every room follows the same rules: the axis of the door leads to one focal point on the back wall, the sides mirror each
other in weight, tall furniture stays on the walls and the way through stays two blocks wide.
Nothing here touches walls, floors or ceilings: they belong to the generator of the temple.
"""
import json, shutil, sys
from pathlib import Path

CTD = "ctdmod:"
RED = "stripped_mangrove_log"
EAST_WEST = {"east": "west", "west": "east"}


class Room:
    def __init__(self, name, proof, mirror=False):
        """`proof`: a block of the shell, (x, y, z, id), that shows the building stands there."""
        self.name, self.proof, self.mirror, self.blocks, self.instead = name, proof, mirror, {}, {}
        self.works = {}                                                # masonry and digging: laid before the furniture

    def put(self, x, y, z, block, **state):
        if self.mirror:
            x = -x
            if "facing" in state:
                state["facing"] = EAST_WEST.get(state["facing"], state["facing"])
        block = block if ":" in block else "minecraft:" + block
        self.blocks[x, y, z] = block + ("[" + ",".join(f"{k}={v}" for k, v in state.items()) + "]" if state else "")

    def swap(self, x, y, z, old, block, **state):
        """Only takes the place of `old`, so nothing a player has put there since is lost."""
        self.put(x, y, z, block, **state)
        self.instead[-x if self.mirror else x, y, z] = old

    def stack(self, x, y, z, block, facing, n=2):
        for i in range(n):
            self.put(x, y + i, z, CTD + block, facing=facing)

    def lantern(self, x, ceiling, z, chain=1):
        for i in range(chain):
            self.put(x, ceiling - i, z, "chain", axis="y")
        self.put(x, ceiling - chain, z, CTD + "palace_lantern", facing="south")


def beams(r, x0, x1, y, *rows):
    """Beams from column to column: they cut a long ceiling in bays."""
    for z in rows:
        for x in range(x0, x1 + 1):
            r.put(x, y, z, RED, axis="x")


def side_hall(name, mirror):
    """The two halls of the court: 9 deep, 19 long, 6 high, in three bays; the door faces the court. Drawn for the west one."""
    r = Room(name, (53 if mirror else -53, 15, 156, "yellow_terracotta"), mirror)
    beams(r, -52, -44, 18, 153, 159)
    for z in (150, 154, 158, 162):
        r.lantern(-48, 18, z)
    return r


def alchemy_hall():
    r = side_hall("alchimie", False)
    # middle bay: the way in, the cushion on its rug, the incense, the shelves of pills
    for z in range(154, 159):
        for x in range(-50, -45):
            if max(abs(x + 48), abs(z - 156)) == 2:
                r.put(x, 13, z, "red_carpet")
    r.put(-48, 13, 156, CTD + "meditation_cushion", facing="east")
    r.put(-51, 13, 156, CTD + "incense_burner", facing="east")
    for z in (155, 156, 157):
        r.stack(-52, 15, z, "pill_shelf", "east")
    for z in (154, 158):
        r.put(-52, 13, z, "chiseled_stone_bricks")
        r.put(-52, 14, z, CTD + "crystal_lamp_qi", facing="east")
    # north bay, the simples: cabinets on the wall, herbs drying under the window, a counter, the cauldron in the middle
    for z in (148, 149, 150, 151):
        r.stack(-52, 13, z, "apothecary_cabinet", "east", 3)
    r.put(-52, 16, 148, CTD + "crystal_lamp_wood", facing="east")
    for x in (-50, -48, -46):
        r.put(x, 13, 147, CTD + "herb_rack", facing="south")
    r.put(-48, 13, 150, CTD + "flame_hearth")
    r.put(-48, 14, 150, CTD + "alchemy_cauldron")
    for z in (149, 150, 151):
        r.put(-44, 13, z, CTD + "apothecary_cabinet", facing="west")
    # south bay, the study: recipes on the wall, the formation table in the middle
    for z in (161, 162, 163, 164):
        r.stack(-52, 13, z, "scroll_rack", "east", 3)
    r.put(-52, 16, 164, CTD + "crystal_lamp_fire", facing="east")
    r.put(-48, 13, 162, CTD + "formation_table", facing="east")
    for x in (-49, -47):
        r.put(x, 13, 165, CTD + "scroll_rack", facing="north")
    r.put(-48, 13, 165, CTD + "crystal_lamp_qi", facing="north")
    for z in (161, 162, 163):
        r.put(-44, 13, z, CTD + "scroll_rack", facing="west")
    return r


def library():
    r = side_hall("bibliotheque", True)
    # middle bay: a red way from the door to the lectern, the incense behind it between two walls of scrolls
    for z in (155, 156, 157):
        for x in range(-48, -43):
            r.put(x, 13, z, "red_carpet")
    r.put(-50, 13, 156, "lectern", facing="east")
    r.put(-52, 13, 156, "chiseled_stone_bricks")
    r.put(-52, 14, 156, CTD + "incense_burner", facing="east")
    for z in (154, 155, 157, 158):
        r.stack(-52, 13, z, "scroll_rack", "east", 4)
    # side bays: scrolls up to the beams, a long low table with its seats, a lamp under the round window
    for shelves, middle, gable, inward in (((148, 149, 150, 151), 150, 147, "south"), ((161, 162, 163, 164), 162, 165, "north")):
        for z in shelves:
            r.stack(-52, 13, z, "scroll_rack", "east", 4)
        for z in (middle - 1, middle, middle + 1):
            r.put(-48, 13, z, "dark_oak_slab", type="top")
            for x in (-49, -47):
                r.put(x, 13, z, CTD + "prayer_cushion", facing="east" if x == -49 else "west")
            r.put(-44, 13, z, CTD + "scroll_rack", facing="west")
        r.put(-48, 14, middle, CTD + "crystal_lamp_fire", facing="east")
        r.put(-48, 14, middle - 1, "candle", candles="2", lit="true")
        for x in (-49, -47):
            r.put(x, 13, gable, CTD + "scroll_rack", facing=inward)
        r.put(-48, 13, gable, CTD + "crystal_lamp_qi", facing=inward)
    return r


def meditation():
    """The pavilion of the high terrace: 15 wide, 9 deep, the door to the north. Kept nearly empty on purpose."""
    r = Room("meditation", (-78, 48, 288, "yellow_terracotta"))
    r.put(-78, 46, 287, "chiseled_stone_bricks")
    r.put(-78, 47, 287, CTD + "incense_burner", facing="north")
    for x in (-80, -76):
        r.put(x, 46, 287, CTD + "crystal_lamp_qi", facing="north")
    r.put(-78, 46, 285, CTD + "meditation_cushion", facing="north")
    for z in (281, 284):
        for x in (-84, -81, -75, -72):
            r.put(x, 46, z, CTD + "meditation_cushion", facing="south")
    for x in (-84, -83, -73, -72):
        r.put(x, 46, 287, CTD + "scroll_rack", facing="north")
    for x in (-85, -71):
        r.put(x, 46, 279, CTD + "crystal_lamp_fire", facing="south")
    r.lantern(-76, 50, 283)
    return r


def great_hall():
    """49 wide, 17 deep, open to y 43 between z 199 and 212. Three Buddhas already sit at x -12, 0 and 12."""
    r = Room("grand_hall", (-25, 27, 208, "yellow_terracotta"))
    # structure: the four columns now reach the ceiling, tied by beams, and the lanterns hang from it
    for x in (-12, 12):
        for z in (204, 210):
            for y in range(34, 44):
                r.put(x, y, z, RED, axis="y")
        for z in range(199, 213):
            if z not in (204, 210):
                r.put(x, 37, z, RED, axis="z")
    for z in (204, 210):
        beams(r, -20, -13, 37, z), beams(r, -11, 11, 37, z), beams(r, 13, 20, 37, z)
    for x in (-18, -6, 6, 18):
        for y in range(32, 44):
            r.put(x, y, 207, "chain", axis="y")
        r.put(x, 31, 207, CTD + "palace_lantern", facing="north")
    for x in (-16, -8, 8, 16):                                             # a second row under the beam, and the silk between
        r.put(x, 36, 204, CTD + "palace_lantern", facing="north")
        r.put(x + (2 if x < 0 else -2), 36, 203, CTD + "temple_banner", facing="north")
        r.put(x + (4 if x < 0 else -4), 36, 203, CTD + "temple_banner", facing="north")
    for x in range(-18, 19, 6):                                            # the timber above shows, without a visible lamp
        for z in (201, 208):
            r.put(x, 40, z, "light", level="13")
    # the caisson over the middle bay: rings that climb to a sun
    for x in range(-5, 6):
        for z in range(200, 211):
            a, b = abs(x), abs(z - 205)
            ring = max(a, b, (a + b) * 3 // 4)
            if ring == 5:
                for y, block in ((41, "gold_block" if (a + b) % 5 == 0 else "mangrove_planks"), (42, "warped_planks"), (43, "warped_planks")):
                    r.put(x, y, z, block)
            elif ring in (3, 4):
                r.put(x, 43 if ring == 3 else 42, z, "dark_prismarine" if ring == 4 else "gold_block")
                if ring == 4:
                    r.put(x, 43, z, "dark_prismarine")
            elif ring < 3:
                r.put(x, 43, z, "ochre_froglight" if ring < 2 else "mangrove_planks", **({"axis": "y"} if ring < 2 else {}))
    # the altar: a halo behind each Buddha, banners on both sides, the five offerings before him
    for c in (-12, 0, 12):
        for x in range(-3, 4):
            for y in range(-3, 4):
                if 6 <= x * x + y * y <= 10:
                    r.put(c + x, 30 + y, 216, "ochre_froglight" if x == 0 or y == 0 else "gold_block", **({"axis": "y"} if x == 0 or y == 0 else {}))
        for x in (-4, 4):
            r.put(c + x, 32, 213, CTD + "temple_banner", facing="north")
        r.put(c, 28, 211, CTD + "incense_burner", facing="north")
        for x, block in ((1, "fruit_offering"), (2, "lotus_vase")):
            r.put(c - x, 28, 211, CTD + block, facing="north")
            r.put(c + x, 28, 211, CTD + block, facing="north")
    # sutras between the altars, then along the side walls the eighteen arhats
    for x in (-7, -6, -5, 5, 6, 7):
        r.stack(x, 26, 216, "scroll_rack", "north", 4)
    for side, facing in ((-24, "east"), (24, "west")):
        for z in range(200, 217):
            r.put(side, 26, z, "polished_blackstone_bricks")
            if z % 2 == 0:
                r.put(side, 27, z, CTD + "arhat_statue", facing=facing)
            else:
                r.put(side, 27, z, "orange_candle", candles="3", lit="true")
    # the monks: a cushion for each of the mats, and the banners of the hall on the columns
    for x in (-20, -17, -14, -11, -8, 8, 11, 14, 17, 20):
        for z in (203, 206):
            r.put(x, 26, z, CTD + "prayer_cushion", facing="south")
    for x in (-12, 12):
        r.put(x, 32, 203, CTD + "temple_banner", facing="north")
        r.put(x, 32, 209, CTD + "temple_banner", facing="north")
    for x in (-4, 4):
        r.put(x, 26, 200, "chiseled_stone_bricks")
        r.put(x, 27, 200, CTD + "crystal_lamp_fire", facing="south")
    return r


def tower(name, mirror):
    """Bell tower (west) and drum tower (east), drawn for the west one: door to the east, ladder in the corner -45, 127."""
    r = Room(name, (45 if mirror else -45, 14, 129, "yellow_terracotta"), mirror)
    ladder = 121 if mirror else 127                                        # the ladder is on the other side in the east tower
    away = 248 - ladder
    inward = "south" if away < 124 else "north"
    back = 120 if away < 124 else 128
    # an arhat on the axis of the door, between two lamps and two banners
    r.put(-45, 13, 124, "polished_blackstone_bricks"), r.put(-45, 14, 124, CTD + "arhat_statue", facing="east")
    for z in (123, 125):
        r.put(-45, 13, z, "chiseled_stone_bricks"), r.put(-45, 14, z, CTD + "crystal_lamp_fire", facing="east")
    for z in (122, 126):
        r.put(-45, 17, z, CTD + "temple_banner", facing="east")
    r.put(-44, 13, 124, CTD + "incense_burner", facing="east")
    for x in range(-43, -36):
        r.put(x, 13, 124, "red_carpet")
    if mirror:                                                             # the watch: tea around a low table
        for x in (-42, -41):
            r.put(x, 13, 126, "dark_oak_slab", type="top")
        r.put(-42, 14, 126, CTD + "fruit_offering", facing="south"), r.put(-41, 14, 126, "candle", candles="3", lit="true")
        for x in (-43, -40):
            r.put(x, 13, 126, CTD + "prayer_cushion", facing="south")
        for x in (-44, -43, -39, -38):
            r.stack(x, 13, back, "scroll_rack", inward)
    else:                                                                  # the ringers: cushions before the shrine, their sutras
        for z in (122, 126):
            for x in (-42, -40):
                r.put(x, 13, z, CTD + "prayer_cushion", facing="west")
        for x in (-44, -43, -39, -38):
            r.stack(x, 13, back, "scroll_rack", inward)
    for z in (120, 128):
        r.put(-37, 13, z, CTD + "lotus_vase", facing="west")
    r.put(-41, 17, 124, CTD + "palace_lantern", facing="east")
    # upstairs, a lantern in each corner of the bell or the drum
    for x in (-44, -38):
        for z in (121, 127):
            r.put(x, 30, z, CTD + "palace_lantern", facing="east")
    return r


def pagoda():
    """Six floors around (77, 282); the ladders stay in the corner +x +z. The relic is at the foot, each floor climbs one step of the way."""
    r = Room("pagode", (70, 46, 277, "yellow_terracotta"))
    at = lambda u, y, v, block, facing="north": r.put(77 + u, y, 282 + v, CTD + block, facing=facing)
    # foot: the relic on its stepped base, eight arhats watching it, sutras in the corners
    for u in range(-2, 3):
        for v in range(-2, 3):
            m = max(abs(u), abs(v))
            r.put(77 + u, 46, 282 + v, "polished_blackstone_bricks" if m < 2 else "red_carpet")
    r.put(77, 47, 282, "gold_block"), at(0, 48, 0, "arhat_statue")
    for u in (-1, 1):
        for v in (-1, 1):
            at(u, 47, v, "crystal_lamp_fire")
    at(0, 47, -1, "incense_burner"), at(-1, 47, 0, "lotus_vase"), at(1, 47, 0, "lotus_vase"), at(0, 47, 1, "fruit_offering")
    for v in (-2, 0, 2):
        for u, facing in ((-6, "east"), (6, "west")):
            r.put(77 + u, 46, 282 + v, "polished_blackstone_bricks"), at(u, 47, v, "arhat_statue", facing)
    for u in (-6, 6):
        for v in (-6, -5, -4):
            r.stack(77 + u, 46, 282 + v, "scroll_rack", "east" if u < 0 else "west", 4)
    for v in (4, 5, 6):
        r.stack(71, 46, 282 + v, "scroll_rack", "east", 4)
    for u in (-3, 3):
        at(u, 50, -6, "temple_banner", "south")
    for y, reach, wall in ((57, 1, 0), (65, 2, 5), (73, 2, 0), (81, 2, 4), (89, 1, 3)):   # a rug on each floor, silk from floor to ceiling
        for u in range(-reach, reach + 1):
            for v in range(-reach, reach + 1):
                if y != 81 or max(abs(u), abs(v)) == 2:                    # bare floor under the runes of the cushion
                    r.put(77 + u, y, 282 + v, "red_carpet")
        for u in (1 - wall, wall - 1) if wall else ():
            at(u, y + 1, -wall, "temple_banner", "south")
    # 2: the sutras
    for v in (-5, -4, -3, 3, 4, 5):
        r.stack(72, 57, 282 + v, "scroll_rack", "east", 3)
    for v in (-5, -4, -3):
        r.stack(82, 57, 282 + v, "scroll_rack", "west", 3)
    for u in (-1, 0, 1):
        r.put(77 + u, 57, 282, "dark_oak_slab", type="top")
        at(u, 57, -1, "prayer_cushion", "south"), at(u, 57, 1, "prayer_cushion")
    at(-1, 58, 0, "crystal_lamp_fire"), at(1, 58, 0, "lotus_vase")
    # 3: the arhats in council
    for u, v, facing in ((-5, -2, "east"), (-5, 2, "east"), (5, -2, "west"), (-2, -5, "south"), (2, -5, "south"), (-2, 5, "north")):
        r.put(77 + u, 65, 282 + v, "polished_blackstone_bricks"), at(u, 66, v, "arhat_statue", facing)
    at(0, 65, 0, "incense_burner")
    for u, v in ((-5, -5), (5, -5), (-5, 5)):
        at(u, 65, v, "crystal_lamp_fire")
    # 4: the elixirs
    for v in (-4, -3, 3, 4):
        r.stack(73, 73, 282 + v, "apothecary_cabinet", "east")
    for u in (-3, 3):
        at(u, 73, -4, "herb_rack", "south")
    at(0, 73, 0, "formation_table"), at(4, 73, -2, "crystal_lamp_wood", "west"), at(-4, 73, 0, "crystal_lamp_wood", "east")
    # 5: the cushion among the crystals
    at(0, 81, 0, "meditation_cushion")
    for u, v in ((-4, -4), (4, -4), (-4, 4)):
        at(u, 81, v, "qi_geode")
    # 6: the last one, alone under the spire
    r.put(75, 89, 282, "gold_block"), at(-2, 90, 0, "arhat_statue", "east")
    for v in (-2, 2):
        at(-3, 89, v, "crystal_lamp_qi", "east")
    at(-1, 89, 0, "incense_burner", "east"), at(3, 89, -3, "qi_geode"), at(1, 89, 0, "prayer_cushion", "west")
    return r


def pagoda_low_floors():
    """The five floors without windows, three high, between the others. From the arms to the one blade: each is quieter than the one below."""
    r = Room("pagode_etages_bas", (70, 46, 277, "yellow_terracotta"))
    at = lambda u, y, v, block, facing="south", **state: r.put(77 + u, y, 282 + v, block if ":" in block else CTD + block, **({} if ":" in block else {"facing": facing}), **state)
    def rack(u, y, v, facing, *weapons):
        items = ",".join(f'{{Slot:{i}b,id:"{w}",count:1}}' for i, w in enumerate(weapons) if w)
        at(u, y, v, "sword_rack", facing)
        r.blocks[77 + u, y, 282 + v] += f"{{Items:[{items}]}}" if items else ""
    def rug(y, reach, middle, border="minecraft:red_carpet"):
        for u in range(-reach, reach + 1):
            for v in range(-reach, reach + 1):
                at(u, y, v, border if max(abs(u), abs(v)) == reach else middle)
    def lamps(y, c):
        for u in range(-c - 1, c + 2) if y in (53, 69, 85) else ():        # the foot of these walls was left open
            for v in range(-c - 1, c + 2):
                if max(abs(u), abs(v)) == c + 1 and (u, v) != (c, c + 1):  # the post of the ladder stands there
                    r.put(77 + u, y, 282 + v, "dark_oak_planks")
        for u, v in ((-c, -c), (c, -c), (-c, c)):
            at(u, y, v, "floor_lamp")
        for u in (1 - c, 0, c - 1):                                        # no window: the lamps alone would leave the ceiling black
            for v in (1 - c, 0, c - 1):
                r.put(77 + u, y + 2, 282 + v, "light", level="14")
    sword, sabre, iron, gold = CTD + "mortal_sword", CTD + "mortal_sabre", "minecraft:iron_sword", "minecraft:golden_sword"

    # the arms: racks on a red ledge along both walls, a mat to train on, the guardian facing the way in
    rug(53, 3, "minecraft:orange_carpet"), lamps(53, 5)
    for u, facing, places in ((-5, "east", (-4, -2, 0, 2, 4)), (5, "west", (-4, -2, 0))):
        for v in range(min(places), max(places) + 1):
            r.put(77 + u, 53, 282 + v, RED, axis="z")
        for v in places:
            rack(u, 54, v, facing, *((sword, sabre), (iron, ""), (sabre, gold), ("", ""), (sword, iron))[(v + 4) // 2 if u < 0 else (v + 6) // 2])
    r.put(77, 53, 277, "polished_blackstone_bricks"), at(0, 54, -5, "arhat_statue")
    for u in (-3, 3):
        at(u, 54, -5, "temple_banner")
    for u in (-1, 1):
        at(u, 53, -5, "incense_burner" if u < 0 else "lotus_vase")
    at(-2, 53, 0, "prayer_cushion", "east"), at(2, 53, 0, "prayer_cushion", "west")
    at(-2, 54, 5, "ink_scroll", "north"), at(1, 54, 5, "ink_scroll", "north")

    # tea: the table in the middle, a screen behind the host, a landscape and a pine on each side
    rug(61, 2, "minecraft:orange_carpet"), lamps(61, 5)
    at(0, 61, 0, "tea_table")
    for u, v, facing in ((0, -1, "south"), (0, 1, "north"), (-1, 0, "east"), (1, 0, "west")):
        at(u, 61, v, "prayer_cushion", facing)
    for u in (-2, -1, 0, 1, 2):
        at(u, 61, -4, "folding_screen")
    for u, facing in ((-5, "east"), (5, "west")):
        for v in (-2, 0):
            at(u, 62, v, "ink_scroll", facing)
        r.put(77 + u, 61, 281, "dark_oak_slab", type="top"), at(u, 62, -1, "penjing", facing)
    for v in (2, 3):
        at(-5, 61, v, "apothecary_cabinet", "east")
    at(-2, 61, 5, "scroll_rack", "north"), at(0, 61, 5, "scroll_rack", "north"), at(-1, 61, 5, "lotus_vase", "north")

    # music: the qin before the screen, its listeners in an arc, scores on the walls
    rug(69, 2, "minecraft:white_carpet"), lamps(69, 4)
    for u in (-2, -1, 0, 1, 2):
        at(u, 69, -3, "folding_screen")
    at(0, 69, -1, "guqin_table"), at(0, 69, -2, "prayer_cushion")
    for u, v in ((-2, 1), (0, 2), (2, 1)):
        at(u, 69, v, "prayer_cushion", "north")
    at(-2, 69, -2, "incense_burner"), at(2, 69, -2, "penjing")
    for v in (-2, -1, 0, 1, 2):
        r.stack(73, 69, 282 + v, "scroll_rack", "east")
    for v in (-3, -1):
        at(4, 70, v, "ink_scroll", "west")
    at(4, 69, -2, "lotus_vase", "west")
    for u in (-2, 0):
        at(u, 70, 4, "ink_scroll", "north")

    # the dry garden: raked sand, three stones, moss and pines; one place to look at it from
    lamps(77, 4)
    for u in range(-3, 4):
        for v in range(-3, 2):
            island = (u + 2) ** 2 + (v + 2) ** 2 <= 1 or (u - 2) ** 2 + v ** 2 <= 1
            at(u, 77, v, "minecraft:moss_carpet" if island else "minecraft:white_carpet" if (v % 2) else "minecraft:light_gray_carpet")
    at(-2, 77, -2, "qi_geode"), at(2, 77, 0, "penjing"), r.put(77, 77, 280, "mossy_cobblestone_stairs", facing="east"), r.put(78, 77, 280, "mossy_cobblestone")
    at(0, 77, 3, "meditation_cushion", "north")
    for u in (-2, -1, 0, 1, 2):
        at(u, 77, -4, "folding_screen")
    for u, facing in ((-4, "east"), (4, "west")):
        for v in (-2, 0):
            at(u, 78, v, "ink_scroll", facing)

    # the blade of the founder, alone on its steps
    rug(85, 2, "minecraft:orange_carpet"), lamps(85, 3)
    for u in (-1, 0, 1):
        r.put(77 + u, 85, 279, "polished_blackstone_bricks")
    rack(0, 86, -3, "south", "", CTD + "earthly_sword")
    for u in (-1, 1):
        at(u, 86, -3, "crystal_lamp_fire"), at(2 * u, 86, -3, "temple_banner")
    at(0, 85, -1, "incense_burner"), at(0, 85, 1, "meditation_cushion", "north")
    for u, facing in ((-3, "east"), (3, "west")):
        r.put(77 + u, 85, 281, "polished_blackstone_bricks"), at(u, 86, -1, "arhat_statue", facing)
    at(-3, 85, 1, "lotus_vase", "east"), at(3, 85, 1, "lotus_vase", "west")
    return r


def lanterns():
    """Every plain lantern that hangs from the temple becomes a palace lantern, building by building."""
    groups = {
        "porte": ((-23, 16, 117), (-13, 16, 117), (18, 16, 117), (28, 16, 117), (-12, 22, 122), (12, 22, 122)),
        "tours": ((-41, 17, 124), (41, 17, 124)),
        "ouest": ((-69, 18, 138), (-94, 20, 136), (-94, 20, 146)),
        "est": ((69, 18, 138),),
        "alchimie": tuple((-48, 17, z) for z in (150, 154, 158, 162)),
        "bibliotheque": tuple((48, 17, z) for z in (150, 154, 158, 162)),
        "cour": ((-33, 26, 174), (33, 26, 174)),
        "grand_hall": ((-18, 31, 207), (-6, 31, 207), (6, 31, 207), (18, 31, 207)),
        "ailes_ouest": ((-52, 26, 212), (-43, 27, 212)),
        "ailes_est": ((43, 27, 212), (52, 26, 212)),
        "montagne": ((-88, 35, 203), (-85, 40, 192), (-82, 32, 180), (-81, 38, 209), (-77, 35, 192), (-76, 33, 201)),
        "terrasse": ((-80, 49, 283), (-76, 49, 283)),
        "chemin": ((69, 25, 230), (70, 24, 251), (74, 24, 256)),
        "cascade": ((71, 19, 184),),
        "bas": ((-57, 8, 79),), "bas_est": ((53, 8, 74),),
        "pagode": tuple((77, y, 282) for y in range(50, 91, 8))}
    rooms = []
    for name, places in groups.items():
        r = Room("lanternes_" + name, None)
        for x, y, z in places:
            r.swap(x, y, z, "lantern", CTD + "palace_lantern", facing="south")
        rooms.append(r)
    return rooms


def library_seats():
    r = Room("bibliotheque_coussins", None, True)
    for middle in (150, 162):
        for z in (middle - 1, middle, middle + 1):
            for x in (-49, -47):
                r.swap(x, 13, z, "orange_carpet", CTD + "prayer_cushion", facing="east" if x == -49 else "west")
    return r


def cave():
    """The hermitage behind the waterfall: floor at y 20, x 76 to 91, z 256 to 266, the small Buddha against the south rock. Its floor stays dry."""
    r = Room("grotte", (83, 22, 268, "gold_block"))
    at = lambda x, y, z, block, facing="north": r.put(x, y, z, CTD + block, facing=facing)
    # the hermit
    at(83, 21, 263, "meditation_cushion", "south"), at(83, 21, 265, "incense_burner")
    for x in (82, 84):
        at(x, 21, 265, "lotus_vase")
    for x in (80, 86):
        at(x, 21, 265, "crystal_lamp_fire")
    # a lit way from the water to the shrine
    for x, z in ((83, 257), (84, 258), (83, 259), (84, 260), (83, 261)):
        r.put(x, 20, z, "polished_andesite" if z % 2 else "chiseled_stone_bricks")
    for x, z, n in ((79, 265, 3), (79, 266, 4), (87, 266, 4), (81, 262, 2), (86, 262, 3), (88, 264, 1), (78, 263, 2)):
        r.put(x, 21, z, "orange_candle", candles=str(n), lit="true")
    # crystals and green along the foot of the rock
    for x, z in ((77, 262), (89, 264), (90, 259), (78, 257)):
        at(x, 21, z, "qi_geode")
    for x, z in ((77, 264), (90, 262), (88, 256), (76, 260), (89, 257)):
        r.put(x, 20, z, "moss_block"), r.put(x, 21, z, "azalea" if x % 2 else "flowering_azalea")
    for x, z in ((78, 258), (77, 259), (89, 258), (90, 261), (89, 262), (78, 264), (88, 263)):
        r.put(x, 20, z, "moss_block"), r.put(x, 21, z, "moss_carpet" if x % 2 else "fern")
    # ceiling: water beads on the stone, glow berries, two blossoms that shed their spores
    for x, y, z in ((79, 29, 259), (81, 31, 261), (86, 30, 261), (88, 29, 260), (85, 31, 262), (80, 29, 264), (87, 29, 258)):
        r.put(x, y, z, "pointed_dripstone", thickness="frustum", vertical_direction="down")
        r.put(x, y - 1, z, "pointed_dripstone", thickness="tip", vertical_direction="down")
    for x, y, z, n in ((78, 28, 262, 3), (80, 30, 260, 4), (82, 30, 260, 2), (87, 30, 262, 4), (88, 29, 262, 3), (89, 29, 261, 2), (79, 28, 261, 2), (86, 31, 263, 3), (82, 29, 257, 2), (89, 27, 259, 3)):
        for i in range(n):
            last = i == n - 1
            r.put(x, y - i, z, "cave_vines" if last else "cave_vines_plant", berries="true" if (i + x) % 2 or last else "false", **({"age": "25"} if last else {}))
    for x, y, z in ((84, 31, 261), (81, 30, 263)):
        r.put(x, y, z, "spore_blossom")
    return r


def arena():
    """The secret arena of v3.3 in the mountain: an octagon 57 wide around (0, 282), the fight on y 16, a gallery on y 22.
    The 49 blocks between the columns are for the fight and stay bare: arms under the gallery, between the bronze guardians,
    those who watch above, the founder in the niche under the balcony.
    Only the air of the arena is filled: the formation that hides the place knows no other block."""
    r = Room("arene", (0, 15, 282, "red_terracotta"))
    at = lambda x, y, z, block, facing: r.put(x, y, z, CTD + block, facing=facing)
    def rack(x, z, facing, *weapons):
        at(x, 17, z, "sword_rack", facing)
        items = ",".join(f'{{Slot:{i}b,id:"{CTD}{w}",count:1}}' for i, w in enumerate(weapons))
        r.blocks[x, 17, z] += f"{{Items:[{items}]}}"
    # the eighteen arms, nine on each side; a lamp on both sides of each guardian
    arms = {270: ("spear",), 277: ("sword", "sabre"), 279: ("axe", "dagger"), 285: ("scythe", "fan"), 287: ("bow",), 294: ("gauntlets",)}
    for side, facing in ((-1, "east"), (1, "west")):
        for z in (270, 277, 278, 279, 285, 286, 287, 294):
            r.put(28 * side, 16, z, RED, axis="z")
        for z, weapons in arms.items():
            rack(28 * side, z, facing, *("mortal_" + w for w in weapons))
        for z in (272, 276, 280, 284, 288, 292):
            at(28 * side, 16, z, "floor_lamp", facing)
        # the gallery: cushions along the rail, two blocks left to walk behind them, silk on the columns
        for x, z in ((26, 274), (26, 275), (26, 279), (26, 280), (26, 284), (26, 285), (26, 289), (26, 290),
                     (20, 265), (18, 263), (15, 260), (20, 299), (18, 301), (15, 304)):
            at(x * side, 22, z, "prayer_cushion", facing)
        for z in (272, 277, 282, 287, 292):
            at(24 * side, 24, z, "temple_banner", facing)
        for z in (280, 284):
            at(28 * side, 24, z, "temple_banner", facing)
        for z in (262, 302):
            at(20 * side, 22, z, "penjing", facing)
    # under the balcony, seen from the whole arena: the founder
    for x in range(-2, 3):
        r.put(x, 16, 261, "polished_blackstone_bricks")
    at(0, 17, 261, "arhat_statue", "south")
    for x in (-1, 1):
        at(x, 17, 261, "crystal_lamp_fire", "south"), at(2 * x, 17, 261, "incense_burner", "south")
    # across from him, the arms of the masters, on both sides of the middle column
    for x in range(-4, 5):
        r.put(x, 16, 310, "polished_blackstone_bricks")
    rack(-2, 310, "north", "earthly_sabre", "earthly_sword"), rack(2, 310, "north", "earthly_spear")
    for x in (-4, 0, 4):
        at(x, 17, 310, "crystal_lamp_fire", "north")
    for x in (-5, 5):
        at(x, 17, 310, "temple_banner", "north")
    # above them, the abbot and his guest share a tea, two seats on each side for their people
    for x in range(-3, 4):
        at(x, 22, 310, "folding_screen", "north")
    at(0, 22, 309, "tea_table", "north")
    for x in (-1, 1):
        at(2 * x, 22, 309, "meditation_cushion", "north"), at(4 * x, 22, 310, "penjing", "north")
        at(7 * x, 22, 308, "prayer_cushion", "north"), at(8 * x, 22, 308, "prayer_cushion", "north")
        r.put(4 * x, 24, 309, "light", level="14")
    return r


def order(entry):
    """From the floor up, then what hangs from the rock, from the top down: a dripstone laid under nothing falls."""
    (x, y, z), block = entry
    hangs = "dripstone" in block or "vines" in block
    return hangs, -y if hangs else y, x, z


ROOMS = [alchemy_hall(), library(), meditation(), great_hall(), tower("tour_cloche", False), tower("tour_tambour", True), pagoda(), cave(),
         pagoda_low_floors(), arena(), library_seats(), *lanterns()]


def runs(works):
    """The masonry as lines along x, from the floor up: far fewer commands than one per block."""
    line = None
    for (y, z, x), b in sorted(((y, z, x), b) for (x, y, z), b in works.items()):
        if line and line[1:] == [x - 1, y, z, b]:
            line[1] = x
            continue
        if line:
            yield line
        line = [x, x, y, z, b]
    if line:
        yield line


def write(world, ox, oy, oz, rooms=None, name="interieurs_shaolin", space="interieurs", about="Intérieurs du temple Shaolin", marker=(0, 0, 0)):
    """`marker`: where the marker of the building stands while it is laid, seen from (ox, oy, oz)."""
    rooms = rooms or ROOMS
    pack = Path(world) / f"datapacks/{name}"
    if pack.exists():
        shutil.rmtree(pack)
    functions = pack / f"data/{space}/function"
    functions.mkdir(parents=True)
    save = lambda name, lines: (functions / f"{name}.mcfunction").write_text("\n".join(lines) + "\n", "utf8")
    at = lambda x, y, z: f"{ox + x} {oy + y} {oz + z}"
    (pack / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": about}}, ensure_ascii=False), "utf8")
    key = f"p{ox}_{oy}_{oz}".replace("-", "m")
    # the temple comes piece by piece around a marker: a room laid before the last piece would be written over
    visit, again = [f"execute positioned {at(*marker)} if entity @e[type=marker,distance=..2] run return 0"], []
    for r in rooms:
        save(r.name, [f"fill {at(a, y, z)} {at(b, y, z)} {block}" for a, b, y, z, block in runs(r.works)]
             + [(f"execute if block {at(*p)} {r.instead[p] if ':' in r.instead[p] else 'minecraft:' + r.instead[p]} run " if p in r.instead else "") + f"setblock {at(*p)} {b}"
                      for p, b in sorted(r.blocks.items(), key=order)]
             + [f"data modify storage {space}:etat {key}.{r.name} set value 1b"])
        xs, y, zs = zip(*r.blocks, *r.works)
        y, proof = y[0], f"if block {at(*r.proof[:3])} minecraft:{r.proof[3]} " if r.proof else ""
        near = " ".join(f"if loaded {at(a, y, b)}" for a in (min(xs) - 1, max(xs) + 1) for b in (min(zs) - 1, max(zs) + 1))
        visit.append(f"execute unless data storage {space}:etat {key}.{r.name} {near} {proof}run function {space}:{r.name}")
        again.append(f"data remove storage {space}:etat {key}.{r.name}")
    save("visite", visit)
    save("refaire", again)
    tag = pack / "data/minecraft/tags/function/tick.json"
    tag.parent.mkdir(parents=True)
    tag.write_text(json.dumps({"values": [f"{space}:visite"]}), "utf8")
    print(pack, {r.name: len(r.blocks) + len(r.works) for r in rooms})


if __name__ == "__main__":
    write(sys.argv[1], *map(int, sys.argv[2:5]))
