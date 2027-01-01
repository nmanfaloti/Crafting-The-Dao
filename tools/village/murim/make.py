"""Builds the murim villages: every building, and what the planner has to know about it.

    python tools/village/murim/make.py

A building that has a room that cannot be reached on foot, or a dark one, is refused.
"""
import json
import sys
from collections import deque
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parents[1]))
import canal
import desert
import fort
import frost
import harbor
import marsh
import peaks
from city import CITY, ON_WALL
from houses import HOUSES
from flights import ease
from halls import HALLS
from kit import Site
from shops import SHOPS
from structure import OUT, save
from town import TOWN

DATA = Path(__file__).parents[3] / "src/main/resources/data/ctdmod/ctdmod/village_building"
# Their first layer takes the place of the ground instead of standing on it
FLAT = {"bent", "bent_garden", "horseshoe", "rich", "inn_court", "smithy_yard", "pagoda", "market_hall", "market_row", "noodles", "noodles_bar", "tea_garden", "escort", "escort_ochre",
        "city_gate", "postern", "watchtower", "music_house", "manor", "manor_garden"}
PLAINS = {**HOUSES, **SHOPS, **TOWN, **CITY, **HALLS}
LANDS = (desert, fort, frost, peaks, marsh, harbor, canal)
FLAT_KINDS = ("temple", "dojo", "paddy", "vegetables", "tea", "herbalist", "well")
# One walks through these, or over them
OPEN = ("_door", "_lantern", "_lantern_string", "_gate", "_cushion", "tatami", "petals", "_sign", "lantern", "_awning", "_eave", "bracket", "wheat", "carrots", "potatoes", "beetroots",
        "structure_block", "ink_scroll", "hanging_food", "_banner", "floor_mattress", "ladder", "key_rack", "smith_rack", "ginseng", "grass", "ginger", "_beam_end", "_canvas", "rail", "sugar_cane", "lily_pad", "fern", "orchid", "carpet", "dead_bush",
        "snow", "_trapdoor", "campfire", "azalea", "allium", "lily_of_the_valley", "poppy", "_mushroom", "cobweb", "chain", "dripleaf")
BARRIERS = ("fence", "_wall", "balustrade")
# Light goes through all but these
OPAQUE = ("_planks", "_plaster", "_bricks", "bricks", "_tiles", "rammed_earth", "_log", "_wood", "andesite", "_paving", "_block", "zen_sand", "zen_gravel", "dirt", "farmland", "_beam", "_slope", "ridge", "_stairs", "sandstone", "terracotta", "sand", "_mud",
          "cobblestone", "stone", "gravel", "podzol", "_ice", "tuff")
LIGHTS = {"red_paper_lantern": 15, "lantern": 15, "stone_lantern": 15, "lantern_string": 14, "floor_lamp": 14}

# Stairs to the walk of the wall, west of a tower
WALK = {(-1 - k, 6 - k, 5): ("minecraft:stone_bricks", {}) for k in range(6)}


def is_flat(name):
    """One of the plains that was only dressed is like it."""
    plain = name.replace("city_postern", "postern").split("_", 1)[-1]
    return any(name in land.FLAT for land in LANDS) or name not in PLAINS and plain in PLAINS and is_flat(plain) or name in FLAT or name in PLAINS and name.startswith(FLAT_KINDS) and name not in TOWN


# A new land comes last: the draws of the others stay what they are
ALL = {**PLAINS, **desert.desert(PLAINS), **fort.fort(PLAINS), **frost.frost(PLAINS, is_flat), **peaks.peaks(PLAINS), **marsh.marsh(PLAINS), **harbor.harbor(PLAINS), **canal.canal(PLAINS)}
ON_WALL = {name: height for part in (ON_WALL, *(land.ON_WALL for land in LANDS)) for name, height in part.items()}
EDGES = {**ON_WALL, **canal.ON_BANK}


def is_open(b, p):
    name = b[p][0] if p in b else "air"
    return name.split(":")[-1] == "air" or name.endswith(OPEN)


def stands(b, p, ground):
    x, y, z = p
    low = (x, y - 1, z)
    if not (is_open(b, p) and is_open(b, (x, y + 1, z))):
        return False
    if low in b:
        return not b[low][0].endswith(BARRIERS + ("water", ":light")) and (not is_open(b, low) or b[low][0].endswith("tatami"))
    return y == ground


def inspect(name, b, ground, roof=None):
    """What is wrong with it, and where one comes in from. roof: a height that one must be able to go up to."""
    lo, hi = [min(p[k] for p in b) for k in range(3)], [max(p[k] for p in b) for k in range(3)]
    front = hi[2] + 1
    seen = {(x, ground, front) for x in range(lo[0] - 1, hi[0] + 2)}
    todo = deque(sorted(seen, key=lambda p: abs(2 * p[0] - lo[0] - hi[0])))
    way = {p: p[0] for p in seen}
    while todo:
        x, y, z = todo.popleft()
        near = [(x + a, y + h, z + c) for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1)) for h in (0, 1, -1)]
        if b.get((x, y, z), ("",))[0].endswith("ladder") or b.get((x, y + 1, z), ("",))[0].endswith("ladder"):
            near += [(x, y + 1, z)]
        near += [(x + a, y + 1, z + c) for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        for q in near:
            if q in seen or not all(lo[k] - 1 <= q[k] <= hi[k] + 1 for k in (0, 1, 2)):
                continue
            if stands(b, q, ground) or q in b and b[q][0].endswith("ladder"):
                if q[1] == y + 1 and not is_open(b, (x, y + 2, z)):
                    continue
                seen.add(q)
                way[q] = way[x, y, z]
                todo.append(q)
    light, todo = {}, deque()
    for p, (block, *_) in b.items():
        power = LIGHTS.get(block.split(":")[1], 0)
        if power:
            light[p] = power
            todo.append(p)
    while todo:
        x, y, z = todo.popleft()
        for a, h, c in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            q = x + a, y + h, z + c
            if light[x, y, z] - 1 > light.get(q, 0) and all(lo[k] - 1 <= q[k] <= hi[k] + 1 for k in range(3)) and not (q in b and b[q][0].endswith(OPAQUE) and not b[q][0].endswith("structure_block")):
                light[q] = light[x, y, z] - 1
                todo.append(q)
    wrong = [f"nobody comes up to {roof}"] if roof and not any(y >= roof for _, y, _ in seen) else []
    for x, y, z in seen:
        if (x, y - 1, z) in b and any((x, h, z) in b for h in range(y + 2, hi[1] + 1)) and light.get((x, y, z), 0) == 0:
            wrong.append(f"dark {x} {y} {z}")
    for (x, y, z), (block, props, *more) in b.items():
        if block.endswith("lattice_door") and props["half"] == "lower" and (x, y, z) not in seen:
            wrong.append(f"door {x} {y} {z}")
        if block.endswith("structure_block") and (x, y, z) not in seen and not more[0]["metadata"].endswith(":boat"):
            wrong.append(f"{more[0]['metadata']} {x} {y} {z}")
        if block.endswith(("floor_mattress", "_canopy_bed")) and props["part"] == "foot" and not any((x + a, y, z + c) in seen for a, c in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0))):
            wrong.append(f"bed {x} {y} {z}")
    goals = [p for p, (block, *_) in b.items() if block.endswith(("structure_block", "lattice_door")) and p in way] or [p for p in way if p[2] < front - 2] or list(way)
    return wrong, way[max(goals, key=lambda p: (p[2], -abs(2 * p[0] - lo[0] - hi[0])))] - lo[0]


def build():
    DATA.mkdir(parents=True, exist_ok=True)
    total = 0
    for i, (name, draw) in enumerate(ALL.items()):
        s = Site(i)
        draw(s)
        b = s.done()
        climbs = ease(b, is_open)
        flat = is_flat(name)
        # One only comes to a tower from the wall
        wrong, door = inspect(name, {**b, **WALK} if name.endswith("watchtower") else b, 1 if flat else 0, desert.ROOFS.get(name)) if not name.startswith("tree") else ([], 0)
        wrong += climbs + s.clashes
        total += len(wrong)
        if wrong:
            print(name, len(wrong), "; ".join(sorted(wrong)[:12]))
        lo, hi = [min(p[k] for p in b) for k in range(3)], [max(p[k] for p in b) for k in range(3)]
        save(OUT / "murim" / (name + ".nbt"), [hi[k] - lo[k] + 1 for k in range(3)], {tuple(p[k] - lo[k] for k in range(3)): (v[0], v[1], v[2] if len(v) > 2 else None) for p, v in b.items()})
        if name in ON_WALL:
            door = (hi[0] - lo[0]) // 2
        homes = sum(len(v) > 2 and v[2].get("metadata") == "villager" for v in b.values())
        (DATA / (name + ".json")).write_text(json.dumps({"template": f"ctdmod:village/murim/{name}", "sunk": max((1 if flat else 0) - lo[1], 0), "door": max(door, 0), "homes": homes} | ({"wall": EDGES[name]} if name in EDGES else {}), indent=2) + "\n", encoding="utf-8", newline="\n")
    return total


if __name__ == "__main__":
    sys.exit(1 if build() else 0)
