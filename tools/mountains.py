"""
The shape of four lands, in the very function that gives the game its height: a range of ridges and valleys for the Plum Mountains, a
forest of pillars for the Celestial Peaks, waves of hills for the Bamboo Sea, a canyon in three steps for the Ember Valley. Each goes back to the game's own height at the edge of its climate, see Lands.java.

    python tools/mountains.py        (plain Python)

Heights are told in blocks here; the game counts 1 for 128 blocks, from y = 128.
tools/vanilla holds the functions of Minecraft 1.21.1, as they are.
"""
import json
import pathlib

DATA = pathlib.Path(__file__).parent.parent / "src/main/resources/data"
RIDGES = "minecraft:overworld/ridges_folded"
"""Of the game: -1 at the bottom of a valley, 1 on a crest."""


def write(path, content):
    path = DATA / f"{path}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2) + "\n")


def add(*parts):
    return parts[0] if len(parts) == 1 else {"type": "minecraft:add", "argument1": parts[0], "argument2": add(*parts[1:])}


def mul(*parts):
    return parts[0] if len(parts) == 1 else {"type": "minecraft:mul", "argument1": parts[0], "argument2": mul(*parts[1:])}


def noise(name, scale):
    return {"type": "minecraft:noise", "noise": f"ctdmod:{name}", "xz_scale": scale, "y_scale": 0.0}


def curve(over, points):
    """Smooth, through each point."""
    out = []
    for i, (x, y) in enumerate(points):
        slope = 0.0
        if 0 < i < len(points) - 1:
            before, after = ((points[i + k + 1][1] - points[i + k][1]) / (points[i + k + 1][0] - points[i + k][0]) for k in (-1, 0))
            slope = 0.0 if before * after <= 0 else 2 * before * after / (before + after)
        out.append({"location": x, "value": round(y, 4), "derivative": round(slope, 4)})
    return {"type": "minecraft:spline", "spline": {"coordinate": over, "points": out}}


def heights(over, points):
    return curve(over, [(x, (y - 128) / 128) for x, y in points])


def blocks(over, points):
    return curve(over, [(x, y / 128) for x, y in points])


def where(temperature, humidity, worn=(-0.12, 0.05), inland=(-0.13, 0.0)):
    """1 in the heart of the climate, 0 at its edges: the numbers are those of the cells in Lands.java."""
    (cold, hot), (dry, wet) = temperature, humidity
    dryness = [(wet - 0.09, 1), (wet, 0)] if dry <= -1 else [(dry, 0), (dry + 0.07, 1), (wet - 0.07, 1), (wet, 0)]
    return mul(curve("ctdmod:land/temperature", [(cold, 0), (cold + 0.07, 1), (hot - 0.07, 1), (hot, 0)]), curve("ctdmod:land/humidity", dryness),
               curve("minecraft:overworld/erosion", [(worn[0], 1), (worn[1], 0)]), curve("minecraft:overworld/continents", [(inland[0], 0), (inland[1], 1)]))


def cached(function):
    return {"type": "minecraft:flat_cache", "argument": {"type": "minecraft:cache_2d", "argument": function}}


def vanilla(name):
    return json.loads((pathlib.Path(__file__).parent / f"vanilla/overworld_{name}.json").read_text())["argument"]["argument"]


def main():
    for name, of in (("temperature", "temperature"), ("humidity", "vegetation")):
        write(f"ctdmod/worldgen/density_function/land/{name}", cached({
            "type": "minecraft:shifted_noise", "noise": f"minecraft:{of}", "shift_x": "minecraft:shift_x", "shift_y": 0.0, "shift_z": "minecraft:shift_z", "xz_scale": 0.25, "y_scale": 0.0}))
    write("ctdmod/worldgen/noise/spurs", {"firstOctave": -7, "amplitudes": [1.0, 0.6, 0.35]})
    write("ctdmod/worldgen/noise/pillars", {"firstOctave": -5, "amplitudes": [1.0, 0.3]})

    # Hills on both sides of a river, and on them a chain: sharp crests, that go up and down from summit to summit, and spurs on their sides
    def crest(name, scale, points):
        return blocks({"type": "minecraft:abs", "argument": noise(name, scale)}, points)

    summits = curve(noise("pillars", 0.2), [(-0.4, 0.74), (0.0, 0.92), (0.4, 1.1)])
    chain = add(mul(crest("spurs", 0.36, [(0, 110), (0.08, 96), (0.2, 62), (0.4, 22), (0.65, 0)]), summits), crest("spurs", 1.1, [(0, 15), (0.12, 11), (0.35, 0), (0.7, -5)]))
    write("ctdmod/worldgen/density_function/land/plum_range", {"type": "minecraft:clamp", "min": -1.0, "max": 0.94, "input": add(
        heights(RIDGES, [(-1, 57), (-0.93, 61), (-0.8, 76), (-0.3, 92), (0.5, 108), (1, 116)]), mul(curve(RIDGES, [(-0.93, 0), (-0.6, 1)]), chain))})
    # A valley, then pillars whose walls rise at once; their height goes by groups
    pillars = mul(blocks(noise("pillars", 0.75), [(0.10, 0), (0.17, 14), (0.30, 82), (0.55, 98)]), curve(noise("spurs", 0.6), [(-0.4, 0.5), (0.0, 0.85), (0.4, 1.1)]))
    write("ctdmod/worldgen/density_function/land/celestial_pillars", {"type": "minecraft:clamp", "min": -1.0, "max": 0.88, "input": add(
        heights(RIDGES, [(-1, 57), (-0.9, 64), (-0.7, 92), (0, 116), (1, 140)]), pillars)})
    write("ctdmod/worldgen/density_function/land/plum_place", where((-0.15, 0.2), (-0.35, 0.1)))
    write("ctdmod/worldgen/density_function/land/celestial_place", where((-0.45, -0.15), (-0.35, 0.1)))

    # Waves of hills, and here and there a round peak of stone that stands out of the bamboos
    waves = blocks(noise("spurs", 0.9), [(-0.6, -6), (-0.1, 4), (0.25, 20), (0.6, 34)])
    domes = blocks(noise("pillars", 0.42), [(0.34, 0), (0.42, 16), (0.52, 50), (0.75, 66)])
    write("ctdmod/worldgen/density_function/land/bamboo_waves", add(
        heights(RIDGES, [(-1, 57), (-0.93, 61), (-0.75, 68), (0, 76), (1, 90)]), mul(curve(RIDGES, [(-0.9, 0), (-0.55, 1)]), add(waves, domes))))
    # The river, a wide floor, then two walls with a shelf between; gullies bite into the walls, and flat-topped buttes stay on the floor
    bitten = add(RIDGES, mul(curve(RIDGES, [(-0.9, 0), (-0.6, 0.32)]), noise("pillars", 0.45)))
    walls = heights(bitten, [(-1, 57), (-0.93, 61), (-0.85, 66), (-0.3, 71), (-0.22, 98), (0.02, 103), (0.1, 131), (0.5, 136), (1, 142)])
    buttes = mul(blocks(noise("spurs", 1.3), [(0.3, 0), (0.38, 44), (0.8, 50)]), curve(bitten, [(-0.88, 0), (-0.75, 1), (-0.36, 1), (-0.26, 0)]))
    write("ctdmod/worldgen/density_function/land/ember_canyon", add(walls, buttes))
    low = (0.33, 0.45)
    write("ctdmod/worldgen/density_function/land/bamboo_place", where((0.2, 0.55), (-0.1, 0.3), low, (0.03, 0.1)))
    write("ctdmod/worldgen/density_function/land/ember_place", where((0.2, 0.55), (-1, -0.35), low))

    shapes = {"plum_place": "plum_range", "celestial_place": "celestial_pillars", "bamboo_place": "bamboo_waves", "ember_place": "ember_canyon"}
    places = add(*(f"ctdmod:land/{place}" for place in shapes))
    elsewhere = add(1.0, mul(-1.0, places))
    write("minecraft/worldgen/density_function/overworld/offset", cached(add(
        mul(elsewhere, vanilla("offset")),
        *(mul(f"ctdmod:land/{place}", f"ctdmod:land/{shape}") for place, shape in shapes.items()))))
    # The game puts needles of stone on its own peaks: ours have their shape already, up to their very edge
    write("minecraft/worldgen/density_function/overworld/jaggedness", cached(mul(
        {"type": "minecraft:clamp", "min": 0.0, "max": 1.0, "input": add(1.0, mul(-6.0, places))}, vanilla("jaggedness"))))


if __name__ == "__main__":
    main()
