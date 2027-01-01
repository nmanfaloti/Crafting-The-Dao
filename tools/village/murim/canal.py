"""The town on its canal: white walls under black tiles, stepped gables, arched bridges, shops that come by water."""
from halls import CITIES, TOWNS
from city import R, WALL, crenels, stone
from dress import dressed, stocked
from frost import feet
from kit import mirrored

WHITE = {"ochre_plaster": "white_plaster", "framed_ochre_plaster": "white_plaster", "framed_white_plaster": "white_plaster", "red_awning": "green_awning"}
DARK = {f"red_lacquer_{part}": f"murim_{part}" for part in ("pillar", "beam", "planks", "balustrade")}
# The top of the water, under the quays; and how far down the posts go
WATER, BED = -1, -4
# From one quay to the other
WIDE = 7


# --- The five houses

def gables(s, xs, z0, z1, y=5):
    """The walls of the ends go up in steps past the roof, so that a fire stops there."""
    s.tile()
    n = z1 - z0 + 3
    for x in xs:
        rows = {z: min(i, n - 1 - i) for i, z in enumerate(range(z0 - 1, z1 + 2))}
        tops = {z: max((q[1] for q in s.b if q[0] == x and q[2] == z), default=y) for z in rows}
        step = {z: 0 if d < 2 else 1 if d < n // 2 - 1 else 2 for z, d in rows.items()}
        for z in rows:
            top = max(t for q, t in tops.items() if step[q] == step[z])
            s.fill(x, y - 1 if z in (z0 - 1, z1 + 1) else y, z, x, top, z, "white_plaster"), s.put(x, top + 1, z, "gray_roof_slab", type="bottom")


def shell(s, x0, z0, x1, z1, every=4):
    s.base(x0, z0, x1, z1), s.walls(x0, z0, x1, z1, 1, 4, every=every)


def water_small(s):
    """One room, a bench before the door to look at the boats."""
    shell(s, 0, 0, 8, 6), s.door(2, 6, double=False), s.window(5, 7, 6, kind="court"), s.window(2, 4, 0, "W"), s.window(2, 4, 8, "E"), s.window(3, 5, 0, "N"), s.roof(0, 0, 8, 6, 5, side=0, ends=False), gables(s, (0, 8), 0, 6), s.steps(2, 2, 8)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;murim_trunk 4 1 1;brick_stove 7 1 1 W;murim_counter 7 1 2 W;bowls 7 2 2 W;murim_low_table 5 1 4;teapot 5 2 4;blue_cushion 4 1 4 E;blue_cushion 6 1 4 W;murim_bench 6 1 7 S;penjing 4 1 7")
    s.lamp(4, 4, 3), s.arm(1, 4, 7), s.arm(7, 4, 7), s.mark(3, 1, 3, "villager")


def water_shop(s):
    """Fans and paper umbrellas, over a counter on the quay."""
    shell(s, 0, 0, 10, 8, 5), s.fill(1, 1, 8, 9, 3, 8, None), s.fill(5, 1, 8, 5, 3, 8, "murim_pillar", axis="y"), s.fill(1, 1, 4, 9, 3, 4, "white_plaster"), s.door(7, 4, double=False), s.window(2, 4, 4, kind="court"), s.window(3, 7, 0, "N"), s.window(2, 3, 0, "W"), s.window(2, 3, 10, "E"), s.roof(0, 0, 10, 8, 5, side=0, ends=False), gables(s, (0, 10), 0, 8), s.steps(6, 8, 10)
    s.fill(1, 3, 9, 9, 3, 9, "green_awning", facing="south")
    s.items("murim_counter 1 1 7 S;murim_counter 2 1 7 S;murim_counter 3 1 7 S;fabric_rolls 1 2 7;abacus 3 2 7;scroll_rack 1 1 5;scroll_rack 2 1 5;murim_wardrobe 4 1 5;penjing 9 1 7;floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;brick_stove 4 1 1;murim_low_table 5 1 2;bowls 5 2 2;blue_cushion 6 1 2 W;murim_trunk 9 1 1;murim_wardrobe 9 1 3 W")
    s.lamp(3, 4, 6), s.lamp(7, 4, 6), s.lamp(5, 4, 2), s.mark(4, 1, 6, "villager"), s.mark(7, 1, 2, "villager")


def water_twins(s):
    """Two roofs around a yard, seen from the street through a round of flowers."""
    s.fill(-1, 0, 0, 15, 0, 13, "murim_paving"), s.base(0, 0, 14, 6, rim=0), s.base(0, 7, 5, 12, rim=0), s.walls(0, 0, 14, 6, 1, 4, every=7), s.walls(0, 6, 5, 12, 1, 4, every=5), s.fill(1, 1, 6, 4, 4, 6, None), s.fill(1, 4, 6, 4, 4, 6, "murim_beam", axis="x")
    s.door(9, 6), s.window(11, 13, 6, kind="court"), s.window(2, 3, 12, kind="court"), s.window(8, 10, 5, "E", "court"), s.window(8, 10, 0, "W"), s.window(2, 4, 0, "W"), s.window(3, 5, 0, "N"), s.window(9, 11, 0, "N"), s.window(2, 4, 14, "E"), s.roof(0, 0, 14, 6, 5, side=0, ends=False), s.roof(0, 6, 5, 12, 5, "z", over=(2, 1), side=1), gables(s, (14,), 0, 6)
    s.low_wall([(7, 12), (7, 12)]), s.low_wall([(11, 12), (14, 12), (14, 7)]), s.tree(12, 1, 9, "cherry", 4, 2), s.put(12, 0, 9, "grass_block")
    s.items("floor_mattress 13 1 2 S;floor_mattress 12 1 2 S;murim_wardrobe 10 1 1;murim_trunk 8 1 1;brick_stove 1 1 1;murim_counter 2 1 1;bowls 2 2 1;murim_low_table 6 1 3;teapot 6 2 3;blue_cushion 5 1 3 E;blue_cushion 7 1 3 W;loom 1 1 8 E;fabric_rolls 1 1 10 E;murim_bench 3 1 11 N;flowering_azalea 7 1 8;stone_lantern 7 1 10;murim_bench 13 1 11 N")
    s.lamp(3, 4, 3), s.lamp(10, 4, 3), s.lamp(3, 4, 9), s.mark(6, 1, 2, "villager"), s.mark(3, 1, 8, "villager")


def water_loft(s):
    """A shop of tea leaves below; above, a gallery over the water."""
    from town import climb
    shell(s, 0, 0, 9, 8, 9), s.door(4, 8), s.window(1, 2, 8), s.window(7, 8, 8), s.window(4, 6, 9, "E"), s.window(4, 6, 0, "W"), s.steps(4, 5, 10)
    s.fill(0, 5, 0, 9, 5, 10, "murim_planks"), s.walls(0, 0, 9, 7, 6, 9, every=3), s.door(4, 7, y=6), s.window(1, 2, 7, "S", "court", 7, 8), s.window(7, 8, 7, "S", "court", 7, 8), s.window(3, 5, 0, "W", "court", 7, 8), s.window(3, 5, 9, "E", "court", 7, 8), s.window(4, 5, 0, "N", "court", 7, 8)
    for x in (0, 3, 6, 9):
        s.fill(x, 6, 10, x, 8, 10, "murim_pillar", axis="y")
    s.fill(0, 9, 10, 9, 9, 10, "murim_beam", axis="x")
    for x in range(10):
        if x % 3:
            s.put(x, 6, 10, "murim_balustrade")
    for x in (0, 9):
        for z in (8, 9):
            s.put(x, 6, z, "murim_balustrade"), s.put(x, 9, z, "murim_beam", axis="z")
    s.roof(0, 0, 9, 10, 10, side=0, ends=False), gables(s, (0, 9), 0, 10, 10), climb(s, 1, 1, 1, 0, 5)
    for x in range(1, 6):
        s.put(x, 6, 2, "murim_balustrade")
    s.items("rice_sacks 8 1 1 W;barrel 8 1 2;barrel 8 2 2;tea_table 7 1 6;brick_stove 8 1 4 W;murim_counter 2 1 6 S;merchant_scale 2 2 6;murim_low_table 5 1 5;teapot 5 2 5;blue_cushion 4 1 5 E;blue_cushion 6 1 5 W;wine_jar 1 1 7;murim_canopy_bed 8 6 3 S;murim_wardrobe 8 6 5 W;murim_scholar_desk 2 6 4 S;murim_stool 2 6 3 S;scroll_rack 1 6 5 E;murim_trunk 7 6 6 N;tea_table 7 6 9")
    s.lamp(5, 4, 3), s.lamp(3, 4, 6), s.lamp(5, 9, 4), s.arm(2, 4, 9), s.arm(7, 4, 9), s.arm(1, 4, -1, "N"), s.arm(8, 4, -1, "N"), s.mark(4, 1, 4, "villager"), s.mark(5, 6, 5, "villager")


def water_long(s):
    """A long house for two families, one door each."""
    shell(s, 0, 0, 14, 6, 7), s.fill(7, 1, 1, 7, 3, 5, "white_plaster"), s.door(2, 6, double=False), s.door(12, 6, double=False), s.window(4, 5, 6, kind="court"), s.window(9, 10, 6, kind="court"), s.window(2, 4, 0, "W"), s.window(2, 4, 14, "E"), s.window(3, 4, 0, "N"), s.window(10, 11, 0, "N"), s.roof(0, 0, 14, 6, 5, side=0, ends=False), gables(s, (0, 7, 14), 0, 6), s.steps(2, 2, 8), s.steps(12, 12, 8)
    s.items("floor_mattress 1 1 2 S;floor_mattress 2 1 2 S;brick_stove 6 1 1 W;murim_counter 6 1 2 W;murim_low_table 4 1 4;bowls 4 2 4;blue_cushion 5 1 4 W;murim_trunk 4 1 1;floor_mattress 13 1 2 S;floor_mattress 12 1 2 S;brick_stove 8 1 1 E;loom 8 1 3 E;fabric_rolls 8 1 4 E;murim_low_table 10 1 4;teapot 10 2 4;blue_cushion 11 1 4 W;murim_wardrobe 10 1 1;murim_bench 7 1 7 S;wine_jar 5 1 7")
    s.lamp(4, 4, 3), s.lamp(11, 4, 3), s.arm(3, 4, 7), s.arm(11, 4, 7), s.mark(3, 1, 3, "villager"), s.mark(11, 1, 3, "villager")


# --- What only the canal has

def bridge(s, X=4, rail="stone_brick_wall"):
    """One hump of stone, from the quay in front to the one behind: a boat goes under it."""
    far = WIDE - 1
    height = {-2: 1, -1: 2, 0: 3, far: 3, far + 1: 2, far + 2: 1}
    for z in range(-2, far + 3):
        y = height.get(z, 3)
        for x in range(X + 1):
            if z in height:
                s.put(x, y, z, "stone_brick_stairs", facing="south" if z < 1 else "north")
                for low in range(1 if z in (-1, far + 1) else 2, y):
                    s.put(x, low, z, s.r.choice(["stone_bricks"] * 3 + ["mossy_stone_bricks"]))
            else:
                s.put(x, y, z, "polished_andesite" if x in (0, X) else "murim_paving")
        for x in (0, X):
            s.put(x, y, z, "stone_bricks"), s.put(x, y + 1, z, rail)
    for x in range(X + 1):
        for z, facing in ((0, "north"), (far, "south")):
            s.put(x, 1, z, "stone_brick_stairs", facing=facing, half="top")
        for z, facing in ((1, "north"), (far - 1, "south")):
            s.put(x, 2, z, "stone_brick_stairs", facing=facing, half="top")
    for x in (0, X):
        for z in (-2, far + 2):
            s.item(f"stone_lantern {x} 2 {z}")


def covered_bridge(s, wood="red_lacquer"):
    """A roof over the water, benches to wait for the rain to end, and two stalls."""
    X, far = 8, WIDE - 1
    for x in range(X + 1):
        for z, facing in ((-2, "south"), (far + 2, "north")):
            s.put(x, 1, z, "stone_brick_stairs", facing=facing)
        for z, facing in ((-1, "south"), (far + 1, "north")):
            s.put(x, 1, z, "stone_bricks"), s.put(x, 2, z, "stone_brick_stairs", facing=facing)
        s.fill(x, 2, 0, x, 2, far, "murim_planks")
        for z, facing in ((0, "north"), (far, "south")):
            s.put(x, 1, z, "stone_brick_stairs", facing=facing, half="top")
    for x in (0, X):
        for z in range(far + 1):
            s.put(x, 3, z, wood + "_balustrade"), s.put(x, 7, z, "painted_beam", axis="z")
            if z % 3 == 0:
                s.fill(x, 3, z, x, 6, z, wood + "_pillar", axis="y")
        for z in (-2, far + 2):
            s.put(x, 1, z, "stone_bricks"), s.item(f"stone_lantern {x} 2 {z}")
    for z in (0, 3, far):
        s.fill(1, 7, z, X - 1, 7, z, wood + "_beam", axis="x")
    s.roof(0, 0, X, far, 8, "z", over=(2, 2), side=2, hip=3, wood=wood, great=True)
    s.items("murim_bench 1 3 1 E;murim_bench 1 3 2 E;murim_bench 7 3 4 W;murim_bench 7 3 5 W;murim_counter 7 3 1 W;fabric_rolls 7 4 1 W;murim_counter 7 3 2 W;teapot 7 4 2 W;murim_counter 1 3 4 E;bowls 1 4 4 E;murim_counter 1 3 5 E;penjing 1 4 5 E")
    s.lamp(4, 6, 0), s.lamp(4, 6, 3), s.lamp(4, 6, far), s.mark(6, 3, 2, "villager")


def tea_pavilion(s, wood="red_lacquer"):
    """In the middle of the basin. Spirits only go straight: the way to it turns twice."""
    way = [(0, 0, 8, 8), (1, 9, 4, 13), (1, 10, 10, 13), (7, 13, 10, 17)]
    floor = {(x, z) for x0, z0, x1, z1 in way for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)}
    for x, z in floor:
        s.put(x, 0, z, "murim_planks")
        out = [d for d in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (x + d[0], z + d[1]) not in floor and (x + d[0], z + d[1])[1] <= 17]
        if out:
            s.put(x, 1, z, wood + "_balustrade")
        if (out and (x + z) % 4 == 0) or (x in (0, 4, 8) and z in (0, 4, 8)):
            s.fill(x, BED, z, x, WATER, z, "spruce_log", axis="y")
    for x in (0, 8):
        for z in (0, 3, 5, 8):
            s.fill(x, 1, z, x, 4, z, wood + "_pillar", axis="y"), s.fill(z, 1, x, z, 4, x, wood + "_pillar", axis="y")
    for a in range(9):
        for b in (0, 8):
            s.put(a, 5, b, "painted_beam", axis="x"), s.put(b, 5, a, "painted_beam", axis="z")
    s.fill(1, 5, 4, 7, 5, 4, wood + "_beam", axis="x")
    s.put(2, 1, 8, None), s.fill(1, 1, 8, 2, 1, 8, None), s.fill(1, 1, 9, 1, 1, 9, wood + "_balustrade"), s.fill(1, 1, 8, 1, 1, 8, wood + "_balustrade")
    s.roof(0, 0, 8, 8, 6, side=2, hip=6, wood=wood, great=True), s.tile()
    top = max(y for x, y, z in s.b if (x, z) == (4, 4))
    s.put(4, top + 1, 4, "gold_block"), s.put(4, top + 2, 4, "lightning_rod", facing="up")
    s.items("murim_low_table 2 1 2;teapot 2 2 2;blue_cushion 1 1 2 E;blue_cushion 3 1 2 W;murim_low_table 6 1 2;wine_cups 6 2 2;blue_cushion 5 1 2 E;blue_cushion 7 1 2 W;murim_low_table 6 1 6;teapot 6 2 6;blue_cushion 5 1 6 E;blue_cushion 7 1 6 W;murim_counter 1 1 5 E;teapot 1 2 5 E;murim_counter 1 1 6 E;bowls 1 2 6 E;penjing 4 1 1;lantern 10 2 17;lantern 7 2 17;lantern 1 2 13;lantern 10 2 10")
    s.lamp(4, 4, 4), s.lamp(2, 4, 4), s.lamp(6, 4, 4), s.mark(3, 1, 5, "villager"), s.mark(5, 1, 4, "villager")


def mill(s):
    """The wheel is on the river, behind; it turns the stone inside."""
    s.base(0, 0, 10, 8, rim=0), s.walls(0, 0, 10, 8, 1, 4, every=5), s.door(3, 8), s.window(6, 8, 8, kind="court"), s.window(3, 5, 0, "W"), s.window(3, 5, 10, "E"), s.window(1, 2, 0, "N"), s.window(8, 9, 0, "N"), s.roof(0, 0, 10, 8, 5, over=(1, 1), side=0, ends=False), gables(s, (0, 10), 0, 8), s.steps(3, 4, 9)
    for x in range(-1, 11):
        for y in range(BED, 0):
            s.put(x, y, 0, s.r.choice(["stone_bricks"] * 2 + ["mossy_stone_bricks", "cobblestone"]))
    X, Y = 5, 2
    for dx in range(-5, 6):
        for dy in range(-5, 6):
            d = (dx * dx + dy * dy) ** .5
            for z in (-2, -3):
                if 3.5 <= d < 4.5:
                    s.put(X + dx, Y + dy, z, "spruce_planks")
                elif d < 3.5 and (dx == 0 or dy == 0):
                    s.put(X + dx, Y + dy, z, "stripped_spruce_log", axis="z" if d == 0 else "x" if dy == 0 else "y")
                elif d < 3.5 and abs(dx) == abs(dy):
                    s.put(X + dx, Y + dy, z, "stripped_dark_oak_wood")
                elif 4.5 <= d < 5.2 and (dx == 0 or dy == 0):
                    s.put(X + dx, Y + dy, z, "spruce_slab", type="bottom")
    for z in (-4, -1, 0, 1, 2):
        s.put(X, Y, z, "stripped_spruce_log", axis="z")
    s.fill(X, BED, -4, X, Y - 1, -4, "spruce_log", axis="y")
    for dx in (-1, 0, 1):
        for z in (2, 3, 4):
            s.put(X + dx, 1, z, "smooth_stone_slab", type="bottom")
    s.put(X, 1, 3, "smooth_stone"), s.put(X, 2, 3, "grindstone", face="floor", facing="north"), s.put(X, 1, 1, "stripped_spruce_log", axis="y")
    s.items("rice_sacks 9 1 1 W;rice_sacks 9 1 2 W;rice_sacks 8 1 1;hay_block 1 1 1;hay_block 2 1 1;hay_block 1 2 1;barrel 9 1 7;barrel 9 1 6;merchant_scale 9 2 7 W;murim_counter 8 1 7;floor_mattress 1 1 4 S;murim_trunk 1 1 6 E;murim_bench 6 1 9 S")
    s.lamp(3, 4, 5), s.lamp(7, 4, 5), s.arm(2, 4, 9), s.arm(9, 4, 9), s.arm(1, 4, -1, "N"), s.arm(9, 4, -1, "N"), s.mark(4, 1, 6, "villager")


def vat(s, x, z, colour):
    for a in range(-1, 2):
        for b in range(-1, 2):
            s.put(x + a, 1, z + b, colour + "_concrete" if a == b == 0 else "stripped_spruce_wood")
    s.put(x + 1, 2, z - 1, "murim_fence"), s.put(x + 1, 3, z - 1, "murim_fence")


def dyer(s, colours=("light_blue", "red", "yellow")):
    """The silk comes out of the vats and dries over the whole yard."""
    X = 18
    s.fill(-1, 0, -1, X + 1, 0, 16, "murim_paving"), s.base(0, 0, X, 6, rim=0), s.walls(0, 0, X, 6, 1, 4, every=6), s.door(8, 6), s.window(1, 5, 6, kind="court"), s.window(13, 17, 6, kind="court"), s.window(2, 4, 0, "W"), s.window(2, 4, X, "E"), s.window(7, 11, 0, "N"), s.roof(0, 0, X, 6, 5, side=0, ends=False), gables(s, (0, X), 0, 6), feet(s)
    for x, colour in zip((2, 6, 13), colours):
        vat(s, x, 9, colour)
    vat(s, 16, 9, colours[0])
    for z in (12, 14):
        for x0, x1 in ((0, 7), (11, X)):
            for x in (x0, x1):
                s.fill(x, 1, z, x, 6, z, "murim_fence")
            s.fill(x0, 7, z, x1, 7, z, "murim_beam", axis="x")
            for x in range(x0 + 1, x1):
                if (x - x0) % 3:
                    s.fill(x, 3 if (x + z) % 2 else 2, z, x, 6, z, colours[((x - x0) // 3 + z // 2) % 3] + "_wool")
    s.items("loom 1 1 1;loom 2 1 1;fabric_rolls 4 1 1;fabric_rolls 5 1 1;murim_counter 14 1 1;fabric_rolls 14 2 1;murim_wardrobe 16 1 1;floor_mattress 17 1 3 S;floor_mattress 16 1 3 S;murim_low_table 11 1 3;teapot 11 2 3;blue_cushion 10 1 3 E;blue_cushion 12 1 3 W;murim_trunk 13 1 1;barrel 1 1 5;stone_lantern 9 1 15;stone_lantern 0 1 15;stone_lantern 18 1 15;stone_lantern 10 1 8")
    s.lamp(4, 4, 3), s.lamp(9, 4, 3), s.lamp(14, 4, 3), s.arm(7, 4, 7), s.arm(11, 4, 7), s.mark(7, 1, 3, "villager"), s.mark(9, 1, 11, "villager")


GOODS = {"fruit": ("melon", "pumpkin", "hay_block", "bamboo_mosaic_slab"), "cloth": ("red_wool", "light_blue_wool", "yellow_wool", "dark_oak_slab"), "jars": ("decorated_pot", "wine_jar", "decorated_pot", "bamboo_mosaic_slab")}


def sampan(s, goods):
    """A shop that floats: what it sells is in front, who sells it sleeps under the mat."""
    *sold, mat = GOODS[goods]
    for x in range(9):
        for z in range(3):
            tip = x in (0, 8)
            if not tip or z == 1:
                s.put(x, WATER, z, "dark_oak_planks" if z != 1 else "spruce_planks")
            if tip and z == 1 or not tip and z != 1:
                s.put(x, 0, z, "dark_oak_slab", type="bottom")
    for x in (4, 7):
        for z in (0, 2):
            s.fill(x, 0, z, x, 1, z, "murim_fence")
    s.fill(4, 2, 0, 7, 2, 2, mat, type="bottom")
    for x, name in zip((1, 2, 3), sold):
        s.item(f"{name} {x} 0 1") if name == "wine_jar" else s.put(x, 0, 1, name)
    s.put(2, 1, 1, sold[0]) if goods != "jars" else None
    s.put(5, 1, 1, "lantern", hanging=True), s.put(7, 0, 1, "barrel", facing="up")


def willow(s, h=6, r=4):
    """Its branches come down to the water."""
    s.fill(0, 0, 0, 0, h, 0, "oak_wood")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        s.put(dx, h - 1, dz, "oak_wood"), s.put(2 * dx, h, 2 * dz, "oak_wood")
    for x in range(-r, r + 1):
        for z in range(-r, r + 1):
            d = (x * x + z * z) ** .5
            if d > r + .3:
                continue
            for y in range(h, h + 3):
                if d <= r - (y - h) * 1.2 + .3 and (x, y, z) not in s.b:
                    s.put(x, y, z, "oak_leaves", persistent=True)
            if d > r - 1.2 and s.r.random() < .72:
                for y in range(s.r.randint(2, h - 2), h):
                    s.put(x, y, z, "oak_leaves", persistent=True)


def water_gate(s):
    """Three arches in the wall: the canal goes under the great one, people under the two others."""
    top, m = WALL + 1, 17
    stone(s, 0, 0, 2, 34, WALL, 6), stone(s, 1, 0, 0, 33, top, 8)
    s.fill(m - 3, 0, 0, m + 3, 5, 8, None), s.fill(m - 3, 0, 0, m + 3, 4, 8, None)
    for x0 in (9, 23):
        s.fill(x0, 1, 0, x0 + 2, 4, 8, None), s.fill(x0, 0, -2, x0 + 2, 0, 10, "murim_paving")
        for z in range(9):
            s.put(x0, 4, z, "stone_brick_stairs", facing="west", half="top"), s.put(x0 + 2, 4, z, "stone_brick_stairs", facing="east", half="top")
        s.lamp(x0 + 1, 4, 2), s.lamp(x0 + 1, 4, 6)
    for z in range(9):
        s.put(m - 3, 5, z, "stone_brick_stairs", facing="west", half="top"), s.put(m + 3, 5, z, "stone_brick_stairs", facing="east", half="top")
        for x in (m - 4, m + 4):
            for y in range(BED, 0):
                s.put(x, y, z, s.r.choice(["stone_bricks", "mossy_stone_bricks", "mossy_cobblestone"]))
    # the grille stays up
    for x in range(m - 2, m + 3):
        s.fill(x, 4, 4, x, 5, 4, "iron_bars")
    s.fill(8, 6, 9, 26, 6, 9, "painted_beam", axis="x")
    for x in (8, 12, 22, 26):
        s.fill(x, 0, 9, x, 5, 9, R + "_pillar", axis="y")
    s.lamp(13, 5, 9), s.lamp(21, 5, 9)
    for x in range(8, 27):
        s.put(x, 7, 9, "gray_gentle_roof_slope", facing="north", half="bottom"), s.put(x, 6, 10, "gray_roof_eave", facing="north", half="top")
    crenels(s, 1, 7, 8, top + 1), crenels(s, 27, 33, 8, top + 1), crenels(s, 8, 26, 8, top + 1, False), crenels(s, 3, 31, 0, top + 1, False)
    for x, f in ((0, "east"), (34, "west")):
        for z in (3, 4, 5):
            s.put(x, top, z, "stone_brick_stairs", facing=f)
        s.put(x, top, 6, "stone_bricks"), s.put(x, top, 2, "stone_brick_wall")
    # up from the street
    for k in range(top):
        for x, f in ((8 - k, "west"), (26 + k, "east")):
            for z in (-1, -2):
                stone(s, x, 0, z, x, k, z), s.put(x, k + 1, z, "stone_brick_stairs", facing=f)
    for x, near in ((1, 2), (33, 32)):
        for z in (-1, -2):
            stone(s, x, 0, z, x, top, z), s.put(near, top, z, "stone_bricks")
        s.put(x, top + 1, -2, "stone_brick_wall")
    # the hall of the guards, over the water
    s.fill(9, top, 1, 25, top, 7, R + "_planks"), s.walls(9, 1, 25, 7, 8, 12, R, every=4, beam="painted_beam")
    for a in (9, 13, 17, 21):
        s.window(a + 1, a + 3, 7, kind="court", y0=9, y1=11), s.window(a + 1, a + 3, 1, "N", "court", 9, 11)
    s.door(9, 4, "W", False, 8), s.door(25, 4, "E", False, 8)
    s.roof(9, 1, 25, 7, 13, over=(2, 2), side=2, hip=6, wood=R, great=True)
    s.items("war_drum 17 8 6 N;sword_rack 12 8 6 N;sword_rack 13 8 6 N;sword_rack 21 8 6 N;murim_trunk 23 8 6 N;murim_low_table 13 8 3;bowls 13 9 3;blue_cushion 12 8 3 E;blue_cushion 14 8 3 W;floor_mattress 21 8 2 E;floor_mattress 23 8 2 E;murim_low_table 17 8 2;books 17 9 2;barrel 11 8 2")
    s.fill(10, 12, 4, 24, 12, 4, R + "_beam", axis="x")
    for x in (13, 17, 21):
        s.lamp(x, 11, 4)


SAME = ("dojo", "dojo_pine", *TOWNS, *CITIES, "temple", "pagoda", "well", "well_tree", "inn", "inn_timber", "inn_tall", "inn_tall_timber", "inn_great", "apothecary", "apothecary_house", "smithy", "smithy_yard", "herbalist_wide", "herbalist_left", "stall_food", "stall_cloth", "stall_tea",
        "noodles", "noodles_bar", "tea_house", "tea_garden", "market_hall", "market_row", "escort", "escort_ochre", "town_weaver", "town_balcony", "town_jut", "paddy", "vegetables", "paifang", "treasure_pavilion", "music_house", "manor", "manor_garden", "postern", "watchtower")
# Rows from the front to the edge of the water
ON_BANK = {"mill": 9, "mill_left": 9}
ON_WALL = {"river_water_gate": 6, "river_postern": 5, "river_watchtower": 6}


def footed(draw):
    def drawn(s):
        draw(s), s.tile(), feet(s)
    return drawn


def canal(old):
    houses = {"water_small": water_small, "water_shop": water_shop, "water_twins": water_twins, "water_loft": water_loft, "water_long": water_long}
    new = {**{n: footed(d) for n, d in houses.items()}, "bridge": bridge, "bridge_wide": lambda s: bridge(s, 6, "murim_balustrade"), "covered_bridge": covered_bridge, "covered_bridge_dark": mirrored(lambda s: covered_bridge(s, "murim")),
           "tea_pavilion": tea_pavilion, "tea_pavilion_dark": mirrored(lambda s: tea_pavilion(s, "murim")), "mill": footed(mill), "mill_left": mirrored(footed(mill)), "dyer": dyer, "dyer_green": mirrored(lambda s: dyer(s, ("green", "orange", "purple"))), "river_water_gate": water_gate}
    lands = {"river_" + n: dressed(old[n], {**WHITE, **(DARK if n.startswith(("town", "noodles", "tea", "market")) else {})}, tiles="black") for n in SAME}
    lands = {n: d if n in ON_WALL else footed(d) for n, d in lands.items()} | {n: dressed(d, {}, tiles="black") for n, d in new.items()}
    lands |= {"sampan_" + g: (lambda s, g=g: sampan(s, g)) for g in GOODS} | {"tree_willow": willow, "tree_willow_small": lambda s: willow(s, 5, 3)}
    return {n: stocked(d, "river", ("house", "market")) for n, d in lands.items()}


FLAT = {"water_twins", "bridge", "bridge_wide", "covered_bridge", "covered_bridge_dark", "tea_pavilion", "tea_pavilion_dark", "dyer", "dyer_green", "river_water_gate", *("sampan_" + g for g in GOODS)}
