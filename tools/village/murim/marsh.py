"""The village over the marsh: decks and stilts, walls of bamboo, brown tiles, lotus between the footbridges."""
from dress import dressed, stocked
from kit import mirrored

DECK = "mangrove_planks"
# Down to the water from the deck
WATER = -2
WALL, MAT = "bamboo_planks", "bamboo_mosaic"
# Nothing of the old ground is left over the water. What burns stays on bricks of mud
BOARDS = {**dict.fromkeys(("stone_bricks", "andesite", "polished_andesite", "gravel", "murim_paving", "dirt_path", "cobblestone", "mossy_stone_bricks", "stone"), DECK),
          "stone_brick_stairs": "mangrove_stairs", "stone_brick_slab": "mangrove_slab", "stone_brick_wall": "murim_fence",
          "white_plaster": WALL, "ochre_plaster": WALL, "framed_white_plaster": MAT, "framed_ochre_plaster": MAT}
MUD = {**BOARDS, **dict.fromkeys(("stone_bricks", "andesite", "polished_andesite", "gravel", "murim_paving", "cobblestone", "stone"), "mud_bricks"), "stone_brick_stairs": "mud_brick_stairs", "stone_brick_slab": "mud_brick_slab"}


def decked(draw, swap=BOARDS):
    """What grows there keeps its bed of moss."""
    def drawn(s):
        dressed(draw, swap, tiles="brown")(s)
        for (x, y, z), (name, *_) in list(s.b.items()):
            if name.endswith(":grass_block"):
                s.put(x, y, z, "moss_block" if (x, y + 1, z) in s.b else DECK)
    return drawn


def house(s, x0, z0, x1, z1, every=3, y=0):
    s.base(x0, z0, x1, z1, y, floor="bamboo_mosaic", rim=0), s.walls(x0, z0, x1, z1, y + 1, y + 4, wall=WALL, every=every)


def deck(s, x0, z0, x1, z1, sides="", gap=()):
    """A terrace, with a rail on these sides. gap: x where one comes in from the street."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, 0, z) not in s.b:
                s.put(x, 0, z, DECK)
            if ("W" in sides and x == x0 or "E" in sides and x == x1 or "N" in sides and z == z0 or "S" in sides and z == z1) and x not in gap and (x, 1, z) not in s.b:
                s.put(x, 1, z, "murim_balustrade")


def roof(s, *a, **k):
    s.roof(*a, wall=WALL, tiles="brown", **k)


# --- The five houses

def reed_small(s):
    """One room and a terrace to fish from."""
    house(s, 0, 0, 7, 6), s.door(3, 6, double=False), s.window(5, 6, 6, kind="court"), s.window(2, 4, 0, "W", "court"), s.window(2, 4, 7, "E", "court"), s.window(4, 5, 0, "N", "court")
    deck(s, -1, 7, 8, 9, "WES", (2, 3, 4)), roof(s, 0, 0, 7, 8, 5, over=(2, 2), side=1)
    for x in (0, 7):
        s.fill(x, 1, 8, x, 4, 8, "murim_pillar", axis="y")
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 4 1 1;brick_stove 6 1 1 W;murim_counter 6 1 2 W;bowls 6 2 2 W;murim_low_table 4 1 4;teapot 4 2 4;blue_cushion 3 1 4 E;blue_cushion 5 1 4 W;barrel 6 1 8;wine_jar 1 1 8")
    s.lamp(4, 4, 3), s.lamp(2, 4, 7), s.lamp(5, 4, 7), s.mark(3, 1, 3, "villager")


def reed_long(s):
    """A long house open on its gallery."""
    house(s, 0, 0, 12, 5, 4), s.door(5, 5), s.window(1, 3, 5, kind="court"), s.window(9, 11, 5, kind="court"), s.window(2, 3, 0, "W", "court"), s.window(2, 3, 12, "E", "court"), s.window(5, 7, 0, "N", "court")
    deck(s, -1, 6, 13, 8, "WES", (5, 6)), roof(s, 0, 0, 12, 7, 5, over=(2, 1), side=2, hip=3)
    for x in (0, 4, 8, 12):
        s.fill(x, 1, 7, x, 4, 7, "murim_pillar", axis="y")
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;floor_mattress 11 1 2 S;murim_wardrobe 4 1 1;murim_trunk 9 1 1;brick_stove 7 1 1;murim_counter 8 1 1;steamer_baskets 8 2 1;murim_low_table 6 1 3;wine_cups 6 2 3;red_cushion 5 1 3 E;red_cushion 7 1 3 W;drying_rack 10 1 7;wine_jar 1 1 7;hanging_food 11 4 7")
    s.lamp(3, 4, 3), s.lamp(9, 4, 3), s.lamp(2, 4, 7), s.lamp(10, 4, 7), s.mark(4, 1, 3, "villager"), s.mark(9, 1, 3, "villager")


def reed_loft(s):
    """The home above, and under it nets, jars and a workshop open to the wind."""
    from town import climb
    s.fill(0, 0, 0, 8, 0, 8, DECK), s.fill(-1, 5, -1, 9, 5, 9, "murim_planks")
    for x in (0, 4, 8):
        for z in (0, 4, 8):
            if (x, z) != (4, 4):
                s.fill(x, 1, z, x, 4, z, "murim_pillar", axis="y")
    s.walls(0, 0, 8, 6, 6, 9, wall=WALL, every=4), s.door(3, 6, y=6), s.window(6, 7, 6, "S", "court", 7, 8), s.window(2, 4, 8, "E", "court", 7, 8), s.window(3, 4, 0, "W", "court", 7, 8), s.window(3, 5, 0, "N", "court", 7, 8)
    for x in range(-1, 10):
        s.put(x, 6, 9, "murim_balustrade"), s.put(x, 6, -1, "murim_balustrade")
    for z in range(0, 9):
        s.put(-1, 6, z, "murim_balustrade"), s.put(9, 6, z, "murim_balustrade")
    climb(s, 1, 1, 1, 0, 5), roof(s, 0, 0, 8, 7, 10, over=(2, 1), side=2)
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    s.items("loom 7 1 1;barrel 7 1 7 N;barrel 7 2 7 N;barrel 6 1 7 N;drying_rack 1 1 7;drying_rack 1 1 6;wine_jar 7 1 5;murim_bench 4 1 6;floor_mattress 7 6 2 S;floor_mattress 6 6 2 S;murim_wardrobe 7 6 4 W;brick_stove 1 6 5 E;murim_counter 1 6 4 E;bowls 1 7 4 E;murim_low_table 4 6 4;teapot 4 7 4;blue_cushion 3 6 4 E;blue_cushion 5 6 4 W")
    s.lamp(4, 4, 5), s.lamp(4, 4, 2), s.lamp(4, 9, 4), s.lamp(2, 9, 7), s.lamp(6, 9, 7), s.mark(5, 1, 4, "villager"), s.mark(5, 6, 5, "villager")


def reed_twins(s):
    """Two small houses, and a covered way between them."""
    for x in (0, 9):
        house(s, x, 0, x + 5, 6), s.window(x + 2, x + 3, 0, "N", "court"), roof(s, x, 0, x + 5, 6, 5, "z", over=(1, 2) if x else (2, 1), side=1)
    s.window(2, 3, 6, kind="court"), s.window(11, 12, 6, kind="court"), s.door(5, 4, "E", double=False), s.door(9, 4, "W", double=False), s.window(2, 4, 0, "W", "court"), s.window(2, 4, 14, "E", "court")
    deck(s, 6, 0, 8, 6, "N"), deck(s, 0, 7, 14, 8, "WES", (6, 7, 8)), s.fill(5, 4, 3, 9, 4, 3, "murim_beam", axis="x"), s.lamp(7, 3, 3)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 4 1 1;scroll_rack 1 1 5 E;murim_low_table 3 1 4;teapot 3 2 4;blue_cushion 2 1 4 E;brick_stove 13 1 1;murim_counter 12 1 1;bowls 12 2 1;rice_sacks 10 1 1;murim_low_table 11 1 4;bowls 11 2 4;red_cushion 12 1 4 W;murim_wardrobe 13 1 5 W;lotus_vase 7 1 1;wine_jar 1 1 8;barrel 13 1 8")
    s.lamp(3, 4, 3), s.lamp(12, 4, 3), s.mark(3, 1, 3, "villager"), s.mark(11, 1, 3, "villager")


def reed_shop(s):
    """A maker of baskets and hats: the front opens on the footbridge."""
    house(s, 0, 0, 8, 7, 4), s.fill(1, 1, 7, 7, 3, 7, None), s.fill(4, 1, 7, 4, 3, 7, "murim_pillar", axis="y"), s.fill(1, 1, 3, 7, 3, 3, WALL), s.door(6, 3, double=False), s.window(2, 4, 3, kind="court"), s.window(3, 5, 0, "N", "court"), s.window(5, 6, 0, "W", "court"), s.window(5, 6, 8, "E", "court")
    deck(s, -1, 8, 9, 9), roof(s, 0, 0, 8, 7, 5, over=(2, 1), side=2, hip=2), s.fill(1, 3, 8, 7, 3, 8, "ochre_awning", facing="south")
    s.items("murim_counter 1 1 6 S;murim_counter 2 1 6 S;steamer_baskets 1 2 6;merchant_scale 2 2 6;murim_counter 7 1 6 S;steamer_baskets 7 2 6;drying_rack 1 1 4;fabric_rolls 7 1 4;floor_mattress 1 1 1 S;floor_mattress 2 1 1 S;brick_stove 4 1 1;murim_trunk 7 1 1;barrel 9 1 9;red_parasol 0 1 9")
    s.b.pop((1, 1, 0), None), s.b.pop((2, 1, 0), None), s.put(1, 1, 0, WALL), s.put(2, 1, 0, WALL), s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S")
    s.lamp(4, 4, 5), s.lamp(5, 4, 2), s.mark(4, 1, 5, "villager")


# --- What only the marsh has

def lotus(s, X=14, Z=12):
    """Open water between footbridges: pads, lotus, and a bench over the fish."""
    s.fill(0, 0, 0, X, 0, Z, DECK)
    mid = X // 2
    for x0, x1 in ((2, mid - 2), (mid + 2, X - 2)):
        for x in range(x0, x1 + 1):
            for z in range(2, Z - 1):
                s.put(x, 0, z, "air"), s.put(x, -1, z, "air"), s.put(x, WATER, z, "water"), s.put(x, WATER - 1, z, "mud")
                k = s.r.random()
                if k < .34:
                    s.put(x, -1, z, "lily_pad")
                elif k < .5:
                    s.put(x, WATER, z, "moss_block"), s.put(x, -1, z, "flowering_azalea" if k < .43 else "azalea")
                elif k < .62:
                    s.put(x, WATER, z, "big_dripleaf_stem", facing="south", waterlogged=True), s.put(x, -1, z, "big_dripleaf", facing="south")
        for x in range(x0 - 1, x1 + 2):
            for z in (1, Z - 1):
                s.put(x, 1, z, "murim_balustrade")
        for z in range(2, Z - 1):
            s.put(x0 - 1, 1, z, "murim_balustrade"), s.put(x1 + 1, 1, z, "murim_balustrade")
    for z in (1, Z - 1):
        for x in (0, X):
            s.item(f"stone_lantern {x} 1 {z}")
    s.item(f"lotus_vase {mid} 1 1"), s.item(f"stone_lantern {mid - 1} 1 {Z // 2}")


def poisons(s):
    """The herbalist nobody visits: jars that move, a cauldron that never cools, a garden of mushrooms."""
    house(s, 0, 0, 11, 8, 4), s.door(5, 8), s.window(1, 3, 8, kind="court"), s.window(9, 10, 8, kind="court"), s.window(5, 7, 0, "N", "court"), s.window(2, 3, 0, "W", "court"), s.window(5, 6, 11, "E", "court")
    deck(s, -1, 9, 18, 12, "WS", (5, 6)), deck(s, 12, 0, 18, 8, "EN"), roof(s, 0, 0, 11, 8, 5, over=(2, 2), side=2, hip=3)
    for x in range(13, 18):
        for z in (2, 3, 5, 6):
            s.put(x, 0, z, "mycelium" if z < 4 else "podzol"), s.put(x, 1, z, s.r.choice(["red_mushroom", "brown_mushroom", "fern", "red_mushroom", "azalea"]))
    for x, z in ((12, 9), (18, 9)):
        s.fill(x, 1, z, x, 3, z, "murim_pillar", axis="y")
    s.fill(12, 4, 9, 18, 4, 9, "murim_beam", axis="x"), s.lamp(15, 3, 9)
    for x in (13, 14, 16, 17):
        s.item(f"hanging_food {x} 3 9")
    s.items("poison_cauldron 5 1 4;alchemy_cauldron 8 1 4;poison_shelf 1 1 1;poison_shelf 2 1 1;insect_jar 3 1 1;insect_jar 10 1 1;insect_jar 10 1 2 W;apothecary_cabinet 8 1 1;apothecary_cabinet 9 1 1;murim_counter 2 1 6 N;mortar 2 2 6 N;murim_counter 3 1 6 N;insect_jar 3 2 6 N;murim_scholar_desk 9 1 6 N;murim_stool 9 1 7 N;herb_rack 1 1 4 E;soul_jar 1 1 5 E;floor_mattress 10 1 5 S;wine_jar 0 1 11;insect_jar 16 1 11;barrel 17 1 11")
    s.lamp(3, 4, 4), s.lamp(9, 4, 4), s.items("stone_lantern 3 1 11;stone_lantern 9 1 11"), s.mark(6, 1, 6, "villager")


def mangrove(s, x, z, h, r, y=0):
    """Its roots hold it over the deck."""
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s.fill(x + dx, y, z + dz, x + dx, y + 2, z + dz, "mangrove_roots"), s.put(x + 2 * dx, y, z + 2 * dz, "mangrove_roots"), s.put(x + 2 * dx, y + 1, z + 2 * dz, "mangrove_roots")
    s.fill(x, y, z, x, y + h, z, "mangrove_wood")
    tops = [(x, y + h, z, r)]
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))[:4 if r > 3 else 2]:
        k = y + h - s.r.randint(1, 3)
        for i in range(1, r):
            s.put(x + dx * i, k + i // 2, z + dz * i, "mangrove_wood")
        tops.append((x + dx * r, k + r // 2, z + dz * r, r - 1))
    for cx, cy, cz, q in tops:
        for a in range(-q, q + 1):
            for b in range(-q, q + 1):
                for c in range(-1, 3):
                    if (a * a + b * b) / (q * q) + c * c / 6 <= 1.05 - .25 * s.r.random() and (cx + a, cy + c, cz + b) not in s.b:
                        s.put(cx + a, cy + c, cz + b, "mangrove_leaves", persistent=True)


def shrine(s, h=9):
    """An altar between the roots of the oldest tree, where the wishes hang."""
    s.fill(0, 0, 0, 14, 0, 14, DECK), s.fill(4, 0, 2, 10, 0, 8, "moss_block"), mangrove(s, 7, 5, h, 4, 1)
    for a in range(15):
        for x, z in ((a, 0), (0, a), (14, a), (a, 14)):
            if not (z == 14 and 5 <= x <= 9):
                s.put(x, 1, z, "murim_balustrade")
    leaves = sorted(p for p, v in s.b.items() if v[0].endswith("mangrove_leaves") and (p[0], p[1] - 1, p[2]) not in s.b)
    for x, y, z in s.r.sample(leaves, min(16, len(leaves))):
        if y > 5:
            s.put(x, y - 1, z, "chain", axis="y"), s.lamp(x, y - 2, z)
    s.items("ancestor_tablet 7 1 8;fruit_offering 6 1 8;fruit_offering 8 1 8;incense_burner 7 1 10;prayer_cushion 5 1 11 N;prayer_cushion 7 1 12 N;prayer_cushion 9 1 11 N;stone_lantern 4 1 13;stone_lantern 10 1 13;stone_lantern 2 1 2;stone_lantern 12 1 2;stone_lantern 1 1 8;stone_lantern 13 1 8;lotus_vase 4 1 9;lotus_vase 10 1 9")


SAME = ("dojo", "dojo_pine", "temple", "pagoda", "well", "well_wood", "inn", "inn_timber", "inn_tall", "inn_tall_timber", "apothecary", "apothecary_house", "herbalist_wide", "herbalist_left", "stall_food", "stall_cloth", "stall_tea",
        "market_hall", "market_row", "noodles", "noodles_bar", "tea_house", "tea_garden", "town_weaver", "town_balcony", "paifang")
FORGES = ("smithy", "smithy_yard")


def marsh(old):
    new = {"reed_small": reed_small, "reed_long": reed_long, "reed_loft": reed_loft, "reed_twins": reed_twins, "reed_shop": reed_shop,
           "lotus": lotus, "lotus_long": lambda s: lotus(s, 20, 10), "poisons": poisons, "poisons_left": mirrored(poisons), "shrine_tree": shrine, "shrine_tree_tall": mirrored(lambda s: shrine(s, 11)),
           "tree_mangrove": lambda s: mangrove(s, 0, 0, 9, 4), "tree_mangrove_small": lambda s: mangrove(s, 0, 0, 6, 3)}
    lands = {**{"marsh_" + n: decked(old[n]) for n in SAME}, **{"marsh_" + n: decked(old[n], MUD) for n in FORGES}, **new}
    return {n: stocked(d, "swamp", ("house", "market")) for n, d in lands.items()}


FLAT = {"reed_small", "reed_long", "reed_loft", "reed_twins", "reed_shop", "lotus", "lotus_long", "poisons", "poisons_left", "shrine_tree", "shrine_tree_tall"}
ON_WALL = {}
