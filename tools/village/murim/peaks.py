"""The village on the side of a mountain: high feet of stone, long stairs, white walls and dark wood, tea on every step."""
import math

from halls import TOWNS
from dress import dressed, stocked
from frost import feet, pool, rocks
from kit import mirrored

STONES = ["stone_bricks"] * 3 + ["stone", "andesite", "mossy_stone_bricks", "cobblestone"]


def stone(s, x0, y0, z0, x1, y1, z1):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                s.put(x, y, z, s.r.choice(STONES))


def flight(s, x0, x1, z, high, low=1):
    """Stairs down from this height to that one, towards the street: their top one is at z."""
    for k in range(high - low + 1):
        for x in range(x0, x1 + 1):
            stone(s, x, 0, z + k, x, high - 1 - k, z + k), s.put(x, high - k, z + k, "stone_brick_stairs", facing="north")


def raised(s, high, stairs=None):
    """All that is there goes up on a foot of stone. stairs: x0, x1 and z of the way down."""
    s.tile()
    s.b = {(x, y + high, z): v for (x, y, z), v in s.b.items()}
    for x, z in sorted({(x, z) for x, y, z in s.b if y == high}):
        stone(s, x, 0, z, x, high - 1, z)
    if stairs:
        flight(s, *stairs, high, 0)


def plum(s, x, z, h=4):
    s.put(x, 0, z, "grass_block"), s.tree(x, 1, z, "cherry", h, 2)


# --- The five houses

def crag_small(s):
    """One room over a cellar of stone."""
    s.base(0, 0, 6, 6), s.walls(0, 0, 6, 6, 1, 4, every=6), s.door(3, 6, double=False), s.window(1, 2, 6), s.window(4, 5, 6), s.window(2, 4, 0, "W"), s.window(2, 4, 0, "N")
    s.roof(0, 0, 6, 6, 5, hip=0), s.base(1, 8, 5, 8, rim=0, floor="stone_bricks"), s.arm(1, 4, 7), s.arm(5, 4, 7), s.arm(1, 4, -1, "N")
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 3 1 1;brick_stove 5 1 1 W;murim_counter 5 1 2 W;bowls 5 2 2 W;murim_low_table 3 1 4;teapot 3 2 4;blue_cushion 2 1 4 E;blue_cushion 4 1 4 W;scroll_rack 1 1 5 E;penjing 5 1 5 W")
    s.lamp(3, 4, 3), s.mark(3, 1, 3, "villager"), raised(s, 2, (2, 4, 9))


def crag_balcony(s):
    """A tea merchant: stores of stone, and the home above, with a balcony over the valley."""
    from town import climb
    s.base(0, 0, 8, 7), s.walls(0, 0, 8, 7, 1, 4, wall="stone_bricks", every=8), s.door(2, 7, double=False), s.window(5, 6, 7), s.window(3, 4, 8, "E"), s.window(4, 5, 0, "W")
    s.fill(-1, 5, 0, 9, 5, 10, "murim_planks"), s.walls(0, 0, 8, 7, 6, 9, every=4), s.door(3, 7, y=6), s.window(6, 7, 7, kind="court", y0=7, y1=8), s.window(1, 1, 7, kind="court", y0=7, y1=8), s.window(2, 5, 8, "E", "court", 7, 8), s.window(3, 5, 0, "W", "court", 7, 8), s.window(5, 7, 0, "N", "court", 7, 8)
    for x in (0, 4, 8):
        s.put(x, 0, 10, "stone_bricks"), s.fill(x, 1, 10, x, 4, 10, "murim_pillar", axis="y"), s.fill(x, 6, 10, x, 8, 10, "murim_pillar", axis="y"), s.put(x, 9, 8, "murim_beam", axis="z"), s.put(x, 9, 9, "murim_beam", axis="z")
    s.fill(0, 9, 10, 8, 9, 10, "murim_beam", axis="x"), s.fill(0, 0, 8, 8, 0, 10, "murim_paving")
    for x in range(-1, 10):
        s.put(x, 6, 10, "murim_balustrade") if x not in (0, 4, 8) else None
    for z in (8, 9):
        s.put(-1, 6, z, "murim_balustrade"), s.put(9, 6, z, "murim_balustrade")
    s.put(-1, 5, 11, None), s.roof(0, 0, 8, 10, 10, over=(2, 2), side=2, hip=3), climb(s, 1, 1, 1, 0, 5), s.steps(1, 3, 11)
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    s.items("rice_sacks 7 1 1 W;rice_sacks 7 1 2 W;barrel 7 1 3;barrel 7 2 3;barrel 7 1 4;merchant_scale 5 1 5;drying_rack 3 1 4;drying_rack 4 1 4;wine_jar 1 1 6;floor_mattress 7 6 2 S;floor_mattress 6 6 2 S;murim_wardrobe 7 6 5 W;brick_stove 1 6 5 E;murim_counter 1 6 4 E;bowls 1 7 4 E;murim_low_table 5 6 5;wine_cups 5 7 5;red_cushion 4 6 5 E;red_cushion 6 6 5 W;murim_low_table 6 6 9;teapot 6 7 9;blue_cushion 7 6 9 W;blue_cushion 5 6 9 E")
    s.lamp(4, 4, 5), s.lamp(4, 9, 4), s.lamp(2, 4, 9), s.lamp(6, 4, 9), s.lamp(2, 8, 10), s.lamp(6, 8, 10), s.lamp(-1, 4, 4), s.lamp(9, 4, 4), s.mark(5, 1, 4, "villager"), s.mark(5, 6, 4, "villager")


def crag_court(s):
    """Two wings around a small court with its plum tree."""
    s.fill(-1, 0, -1, 13, 0, 12, "stone_bricks"), s.fill(6, 0, 6, 12, 0, 11, "murim_paving"), s.base(0, 0, 12, 5, rim=0), s.base(0, 6, 5, 11, rim=0)
    s.walls(0, 0, 12, 5, 1, 4, every=4), s.walls(0, 5, 5, 11, 1, 4, every=5), s.fill(1, 1, 5, 4, 4, 5, None), s.fill(1, 4, 5, 4, 4, 5, "murim_beam", axis="x")
    s.door(8, 5), s.window(10, 11, 5, kind="court"), s.window(6, 6, 5, kind="court"), s.window(7, 9, 5, "E", "court"), s.window(2, 3, 11, kind="court"), s.window(2, 4, 0, "W", "court"), s.window(2, 3, 12, "E", "court"), s.window(5, 7, 0, "N", "court")
    s.roof(0, 0, 12, 5, 5, over=(2, 1)), s.roof(0, 5, 5, 11, 5, "z", over=(2, 1), side=1), s.low_wall([(12, 6), (12, 11), (6, 11)]), s.fill(8, 1, 11, 9, 2, 11, None), s.fill(8, 0, 11, 9, 0, 12, "murim_paving"), plum(s, 11, 7)
    s.items("floor_mattress 11 1 2 S;floor_mattress 10 1 2 S;murim_wardrobe 8 1 1;murim_trunk 9 1 1;brick_stove 1 1 1;murim_counter 2 1 1;steamer_baskets 2 2 1;murim_counter 3 1 1;hanging_food 1 4 2 S;murim_low_table 6 1 3;teapot 6 2 3;red_cushion 5 1 3 E;red_cushion 7 1 3 W;murim_scholar_desk 2 1 9 S;murim_stool 2 1 8 S;scroll_rack 1 1 7 E;books 4 1 10 N;guqin_table 4 1 7 W;stone_lantern 7 1 10;stone_lantern 10 1 10;wine_jar 1 1 4;murim_bench 7 1 6")
    s.lamp(3, 4, 3), s.lamp(9, 4, 3), s.lamp(3, 4, 8), s.mark(7, 1, 2, "villager"), s.mark(3, 1, 7, "villager")


def crag_gallery(s):
    """Long, with a gallery all along that looks down."""
    s.base(0, 0, 12, 8), s.walls(0, 0, 12, 6, 1, 4, every=4), s.door(6, 6, double=False), s.window(1, 3, 6), s.window(9, 11, 6), s.window(2, 4, 0, "W"), s.window(2, 4, 12, "E"), s.window(5, 7, 0, "N"), s.fill(8, 1, 1, 8, 4, 5, "white_plaster"), s.fill(8, 1, 3, 8, 2, 3, None)
    for x in (0, 4, 8, 12):
        s.fill(x, 1, 8, x, 3, 8, "murim_pillar", axis="y"), s.put(x, 4, 7, "murim_beam", axis="z")
    s.fill(0, 4, 8, 12, 4, 8, "murim_beam", axis="x"), s.roof(0, 0, 12, 8, 5, side=2, hip=3)
    for x in (1, 2, 3, 9, 10, 11):
        s.put(x, 1, 8, "murim_balustrade")
    for x in (0, 12):
        s.put(x, 1, 7, "murim_balustrade")
    s.items("floor_mattress 11 1 2 S;floor_mattress 10 1 2 S;murim_wardrobe 9 1 5 N;murim_trunk 9 1 1;brick_stove 1 1 1;murim_counter 2 1 1;bowls 2 2 1;murim_counter 3 1 1;rice_sacks 1 1 5 E;loom 6 1 1;murim_low_table 4 1 4;teapot 4 2 4;red_cushion 3 1 4 E;red_cushion 5 1 4 W;go_board 2 1 7;blue_cushion 1 1 7 E;blue_cushion 3 1 7 W;herb_rack 10 1 7")
    s.lamp(4, 4, 3), s.lamp(10, 4, 3), s.lamp(2, 3, 8), s.lamp(6, 3, 8), s.lamp(10, 3, 8), s.mark(6, 1, 4, "villager"), s.mark(9, 1, 3, "villager"), raised(s, 1, (5, 7, 10))


def crag_scholar(s):
    """The study of a hermit, open on three sides, and the room behind it."""
    s.base(0, 0, 8, 10), s.walls(0, 0, 8, 5, 1, 4, every=4), s.door(3, 5), s.window(6, 7, 5, kind="court"), s.window(1, 1, 5, kind="court"), s.window(2, 3, 0, "W", "court"), s.window(2, 3, 8, "E", "court"), s.window(3, 5, 0, "N", "court")
    for x in (0, 4, 8):
        s.fill(x, 1, 10, x, 3, 10, "murim_pillar", axis="y") if x != 4 else None
    s.fill(0, 4, 10, 8, 4, 10, "murim_beam", axis="x"), s.fill(0, 4, 6, 0, 4, 9, "murim_beam", axis="z"), s.fill(8, 4, 6, 8, 4, 9, "murim_beam", axis="z")
    for z in range(6, 10):
        s.put(0, 1, z, "murim_balustrade"), s.put(8, 1, z, "murim_balustrade")
    s.roof(0, 0, 8, 10, 5, side=2, hip=4)
    s.items("floor_mattress 7 1 2 S;murim_wardrobe 1 1 1;brick_stove 1 1 4 E;murim_counter 1 1 3 E;bowls 1 2 3 E;scroll_rack 3 1 1;scroll_rack 4 1 1;books 5 1 1;murim_trunk 6 1 1;murim_scholar_desk 2 1 7;blue_cushion 2 1 6;guqin_table 6 1 7;red_cushion 6 1 6;penjing 1 1 9 E;incense_burner 7 1 9")
    s.lamp(4, 4, 3), s.lamp(4, 4, 8), s.arm(4, 4, -1, "N"), s.mark(5, 1, 3, "villager"), raised(s, 1, (3, 5, 12))


# --- What only the mountain has

def tea_steps(s, wide=14, steps=3):
    """Hedges of tea on dry walls, one step over the other, away from the street."""
    Z = 4 * steps
    middle = wide // 2
    for z in range(Z + 1):
        k = max(0, steps - 1 - max(0, z - 1) // 4)
        for x in range(wide + 1):
            edge = k and (z % 4 == 0 or x in (0, wide))
            if k:
                stone(s, x, 0, z, x, k - 1, z)
            s.put(x, k, z, s.r.choice(STONES) if edge else "grass_block")
            if (z % 4 in (1, 3)) and z and 0 < x < wide and abs(x - middle) > 1:
                s.put(x, k + 1, z, "flowering_azalea_leaves" if s.r.random() < .1 else "azalea_leaves", persistent=True)
        for x in (middle - 1, middle, middle + 1):
            s.put(x, k, z, "gravel" if x == middle else "grass_block")
    for z in range(4, Z, 4):
        k = steps - z // 4
        s.fill(middle - 1, k, z + 1, middle + 1, k + 1, z + 1, None)
        for x in range(middle - 1, middle + 2):
            s.put(x, k, z + 1, "stone_brick_stairs", facing="north"), s.put(x, k - 1, z + 1, "stone")
    top = steps - 1
    s.items(f"stone_lantern {middle + 2} {top + 1} 0;stone_lantern {middle - 2} 1 {Z};rice_sacks {middle + 2} 1 {Z};drying_rack {middle - 2} {top + 1} 0")


def spring(s):
    """Hot water on the side of the mountain, from one basin to the other, and a hut to undress."""
    X, Z = 18, 15
    s.fill(0, 0, 0, X, 0, Z, "grass_block"), s.fill(5, 0, 11, 13, 0, Z, "murim_paving")
    pool(s, 11.5, 7.4, 4.9, 3), pool(s, 14, 2.6, 2.6, 1.8, 0)
    for x, z in ((8, 1), (9, 2), (10, 1), (17, 5), (17, 6), (6, 5)):
        rocks(s, (x, z, s.r.randint(1, 3)))
    # the hut
    s.fill(0, 0, 2, 5, 0, 8, "murim_planks"), s.walls(0, 2, 4, 8, 1, 4, every=6), s.door(4, 5, "E", double=False), s.window(1, 3, 8, kind="court"), s.window(4, 6, 0, "W", "court"), s.roof(0, 2, 4, 8, 5, "z", over=(1, 1), side=1)
    s.items("murim_clothes_rack 1 1 3;murim_trunk 2 1 3;murim_trunk 3 1 3;murim_bench 1 1 7 N;murim_wash_stand 3 1 7 N;murim_mirror 1 1 5 E"), s.lamp(2, 4, 5), s.arm(5, 4, 5, "E"), s.mark(2, 1, 5, "villager")
    s.items(f"stone_lantern 5 1 11;stone_lantern 13 1 11;stone_lantern 17 1 1;stone_lantern 7 1 3;stone_lantern 17 1 9;murim_bench 15 1 11 N;murim_bench 16 1 11 N;wine_jar 14 1 11"), plum(s, 2, 12), s.tree(17, 1, 14, "pine", 5, 2)
    for x, z in ((7, 12), (12, 13), (1, 10), (15, 13)):
        if s.b[x, 0, z][0].endswith("grass_block"):
            s.put(x, 1, z, "azalea")


def sky_pavilion(s, wood="murim", low=4):
    """High over the edge: one comes to look, to play and to meditate."""
    stone(s, 0, 0, 0, 10, low, 10)
    for x in range(11):
        for z in range(11):
            s.put(x, low, z, "murim_paving" if 0 < x < 10 and 0 < z < 10 else "stone_bricks")
    for a in range(11):
        for p in ((a, 0), (a, 10), (0, a), (10, a)):
            s.put(p[0], low + 1, p[1], wood + "_balustrade")
    s.fill(4, low + 1, 10, 6, low + 1, 10, None), flight(s, 4, 6, 11, low)
    for k in range(low):
        for x in (3, 7):
            s.fill(x, 0, 11 + k, x, low - k, 11 + k, "stone_bricks"), s.put(x, low + 1 - k, 11 + k, "stone_brick_wall")
    for x in (2, 8):
        for z in (2, 8):
            s.fill(x, low + 1, z, x, low + 5, z, wood + "_pillar", axis="y")
        s.fill(x, low + 5, 3, x, low + 5, 7, "painted_beam", axis="z")
    for z in (2, 8):
        s.fill(2, low + 5, z, 8, low + 5, z, "painted_beam", axis="x")
    s.fill(3, low + 5, 5, 7, low + 5, 5, wood + "_beam", axis="x"), s.roof(2, 2, 8, 8, low + 6, side=2, hip=9, wood=wood, great=True)
    s.items(f"go_board 5 {low + 1} 5;blue_cushion 4 {low + 1} 5 E;blue_cushion 6 {low + 1} 5 W;meditation_cushion 5 {low + 1} 2;incense_burner 3 {low + 1} 3;penjing 7 {low + 1} 3;stone_lantern 1 {low + 1} 9;stone_lantern 9 {low + 1} 9;murim_bench 1 {low + 1} 5 E"), s.lamp(5, low + 4, 5)


def cave(s, seed=0):
    """A mound of rock, and the room that hermits dug in it."""
    X, Z = 18, 17
    for x in range(X + 1):
        for z in range(Z + 1):
            d = math.hypot((x - 9) / 9.4, (z - 7) / 8.6)
            h = round(8.6 * max(0, 1 - d ** 3) + 1.2 * math.sin(x * .9 + z * .6 + seed) + .8 * math.sin(z * 1.4 - x * .5)) if d < 1 else 0
            s.put(x, 0, z, "grass_block")
            for y in range(1, h + 1):
                s.put(x, y, z, "grass_block" if y == h and d < .7 else s.r.choice(["stone"] * 6 + ["andesite", "mossy_cobblestone", "tuff"]))
    s.fill(5, 1, 13, 13, 9, 17, None)
    for x in range(5, 14):
        for y in range(1, 7 - abs(x - 9) // 2):
            s.put(x, y, 12, s.r.choice(["stone", "stone", "andesite", "mossy_cobblestone"]))
    # the room, under a vault, then the way in
    for x in range(4, 15):
        for z in range(1, 9):
            for y in range(0, 6):
                d = ((x - 9) / 4.4) ** 2 + ((z - 4.5) / 3.4) ** 2 + (max(0, y - 1) / 4.2) ** 2
                if d < 1:
                    s.put(x, y, z, "smooth_stone" if y == 0 else None)
                elif d < 1.9 and y < 6:
                    s.put(x, y, z, "stone")
    s.fill(8, 1, 8, 10, 3, 12, None), s.fill(8, 0, 7, 10, 0, 17, "murim_paving")
    for z in (12, 9):
        for x in (7, 11):
            s.fill(x, 1, z, x, 3, z, "red_lacquer_pillar", axis="y")
        s.fill(7, 4, z, 11, 4, z, "red_lacquer_beam", axis="x")
    for x in (6, 12):
        s.put(x, 0, 14, "stone_bricks"), s.fill(x, 1, 14, x, 3, 14, "red_lacquer_pillar", axis="y"), s.put(x, 4, 13, "red_lacquer_beam", axis="z")
    s.fill(6, 4, 14, 12, 4, 14, "painted_beam", axis="x"), s.roof(6, 12, 12, 14, 5, over=(1, 1), side=1, wood="red_lacquer"), s.lamp(9, 3, 14), s.lamp(9, 3, 10)
    s.items("arhat_statue 9 1 1;incense_burner 9 1 3;fruit_offering 8 1 2;lotus_vase 10 1 2;meditation_cushion 9 1 5 N;prayer_cushion 7 1 5 N;prayer_cushion 11 1 5 N;scroll_rack 6 1 4 E;floor_lamp 12 1 4;floor_lamp 6 1 5;stone_lantern 5 1 15;stone_lantern 13 1 15")
    s.lamp(9, 4, 5), s.mark(9, 1, 7, "disciple")


def mountain_gate(s):
    """At the foot of the great stairs: three roofs, between two high feet of stone."""
    R = "red_lacquer"
    for x0 in (0, 14):
        stone(s, x0, 0, -1, x0 + 4, 3, 3), s.fill(x0, 4, -1, x0 + 4, 4, 3, "stone_bricks")
        for a in range(5):
            for p in ((x0 + a, -1), (x0 + a, 3), (x0, a - 1), (x0 + 4, a - 1)):
                s.put(p[0], 5, p[1], "stone_brick_wall")
        for z in (0, 2):
            for x in (x0 + 1, x0 + 3):
                s.fill(x, 5, z, x, 8, z, R + "_pillar", axis="y")
        for z in (0, 2):
            s.fill(x0 + 1, 8, z, x0 + 3, 8, z, "painted_beam", axis="x")
        s.put(x0 + 1, 8, 1, "painted_beam", axis="z"), s.put(x0 + 3, 8, 1, "painted_beam", axis="z"), s.roof(x0 + 1, 0, x0 + 3, 2, 9, over=(1, 1), side=1, hip=9, wood=R)
        s.items(f"stone_lantern {x0 + 2} 5 1")
    s.fill(4, 1, 0, 4, 10, 2, None), s.fill(14, 1, 0, 14, 10, 2, None)
    for x in (4, 14):
        s.fill(x, 0, 0, x, 1, 2, "stone_bricks"), s.fill(x, 2, 1, x, 10, 1, R + "_pillar", axis="y"), s.put(x, 2, 0, "stone_brick_stairs", facing="south"), s.put(x, 2, 2, "stone_brick_stairs", facing="north")
    s.fill(5, 0, -1, 13, 0, 3, "murim_paving")
    s.fill(5, 7, 1, 13, 7, 1, "painted_beam", axis="x"), s.fill(5, 8, 1, 13, 9, 1, "white_plaster"), s.fill(4, 10, 1, 14, 10, 1, "painted_beam", axis="x"), s.window(5, 7, 1, kind="court", y0=8, y1=9), s.window(11, 13, 1, kind="court", y0=8, y1=9)
    s.roof(4, 1, 14, 1, 11, over=(3, 3), side=2, wood=R, great=True, wall="red_lacquer_planks"), s.tile()
    for x in (4, 14):
        s.fill(x, 2, 1, x, 10, 1, R + "_pillar", axis="y")
    for x in (6, 9, 12):
        for z in (0, 2):
            s.put(x, 7, z, R + "_beam", axis="z"), s.lamp(x, 6, z)


def cloud_pine(s, h):
    """Bent by the wind, its branches flat."""
    at, x, z = [], 0, 0
    dx, dz = s.r.choice([(1, 0), (-1, 0), (0, 1), (0, -1)])
    for y in range(h):
        s.put(x, y, z, "spruce_wood")
        if y in (h // 3, 2 * h // 3):
            at.append((x - dx * 2, y + 1, z - dz * 2, 2)), s.put(x - dx, y + 1, z - dz, "spruce_wood")
            x, z = x + dx, z + dz
            s.put(x, y, z, "spruce_wood")
    at.append((x, h, z, 3 if h > 6 else 2))
    for cx, y, cz, r in at:
        for a in range(-r, r + 1):
            for c in range(-r, r + 1):
                if a * a + c * c <= r * r + .5:
                    for k in ((0, 1) if a * a + c * c <= (r - 1) ** 2 else (0,)):
                        if (cx + a, y + k, cz + c) not in s.b:
                            s.put(cx + a, y + k, cz + c, "spruce_leaves", persistent=True)


SAME = ("dojo", "dojo_pine", *TOWNS, "temple", "pagoda", "well", "well_tree", "inn", "inn_timber", "inn_tall", "inn_tall_timber", "apothecary", "apothecary_house", "smithy", "smithy_yard", "herbalist_wide", "herbalist_left", "stall_food", "stall_cloth", "stall_tea",
        "market_hall", "market_row", "noodles", "noodles_bar", "tea_house", "tea_garden", "escort", "escort_ochre", "town_weaver", "town_balcony", "vegetables")
WHITE = {"ochre_plaster": "white_plaster", "framed_ochre_plaster": "framed_white_plaster", "dirt_path": "gravel"}


def footed(draw):
    def drawn(s):
        draw(s), s.tile(), feet(s)
    return drawn


def peaks(old):
    new = {"crag_small": crag_small, "crag_balcony": crag_balcony, "crag_court": crag_court, "crag_gallery": crag_gallery, "crag_scholar": crag_scholar,
           "tea_steps": tea_steps, "tea_steps_wide": lambda s: tea_steps(s, 20, 2), "spring": spring, "spring_left": mirrored(spring), "sky_pavilion": sky_pavilion, "sky_pavilion_red": lambda s: sky_pavilion(s, "red_lacquer", 3),
           "cave": cave, "cave_left": mirrored(lambda s: cave(s, 2)), "mountain_gate": mountain_gate, "tree_crag_pine": lambda s: cloud_pine(s, 8), "tree_crag_pine_small": lambda s: cloud_pine(s, 6)}
    lands = {**{"peak_" + n: footed(dressed(old[n], WHITE)) for n in SAME}, **new}
    return {n: stocked(d, "mountain", ("house", "market")) for n, d in lands.items()}


FLAT = {"crag_court", "crag_balcony", "tea_steps", "tea_steps_wide", "spring", "spring_left", "cave", "cave_left", "mountain_gate", "sky_pavilion", "sky_pavilion_red"}
ON_WALL = {}
