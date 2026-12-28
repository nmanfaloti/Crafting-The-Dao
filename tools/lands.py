"""
The lands of cultivation: their biomes, what grows and stands there, and the pictures of the maples and of the hot spring stone.

    python tools/lands.py           (plain Python: Pillow)

In a step, the features of all biomes must come in one same order, or the game does not start: those of the game first, in its own
order, then ours, in the order of OURS.
"""
import json
import pathlib
import random

from PIL import Image

from orchard_art import blank, model, put, rgb, save, state

DATA = pathlib.Path(__file__).parent.parent / "src/main/resources/data"
ASSETS = pathlib.Path(__file__).parent.parent / "src/main/resources/assets/ctdmod"

ORES = ("ore_dirt ore_gravel ore_granite_upper ore_granite_lower ore_diorite_upper ore_diorite_lower ore_andesite_upper ore_andesite_lower "
        "ore_tuff ore_coal_upper ore_coal_lower ore_iron_upper ore_iron_middle ore_iron_small ore_gold ore_gold_lower ore_redstone "
        "ore_redstone_lower ore_diamond ore_diamond_medium ore_diamond_large ore_diamond_buried ore_lapis ore_lapis_buried ore_copper "
        "underwater_magma disk_sand disk_clay disk_gravel").split()
OURS = ("plum_trees", "plum_peaches", "plum_petals", "jade_groves", "bamboo_ferns", "sky_pines", "sky_meadows", "maples", "maple_grass", "dead_trees", "demon_growth", "bones")


def write(path, content):
    path = DATA / f"{path}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2, ensure_ascii=False) + "\n")


def vanilla(names):
    return [f"minecraft:{name}" for name in names]


def color(text):
    return int(text[1:], 16)


# THE BIOMES

def mob(kind, weight, low, high):
    return {"type": f"minecraft:{kind}", "weight": weight, "minCount": low, "maxCount": high}


MONSTERS = [mob("spider", 100, 4, 4), mob("zombie", 95, 4, 4), mob("zombie_villager", 5, 1, 1), mob("skeleton", 100, 4, 4), mob("creeper", 100, 4, 4),
            mob("slime", 100, 4, 4), mob("enderman", 10, 1, 4), mob("witch", 5, 1, 1)]


def biome(name, temperature, downfall, sky, fog, water, grass, leaves, music, particle, chance, plants, ours, creatures,
          rain=True, monsters=None, high=False, stands=(), sound=None):
    """@param plants of the game @param ours from OURS @param stands what stands there before plants"""
    effects = {"sky_color": color(sky), "fog_color": color(fog), "water_color": color(water), "water_fog_color": color(water),
               "grass_color": color(grass), "foliage_color": color(leaves), "particle": {"options": particle, "probability": chance},
               "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
               "music": {"sound": f"minecraft:{music}", "min_delay": 12000, "max_delay": 24000, "replace_current_music": False}}
    if sound:
        effects["ambient_sound"] = f"minecraft:{sound}"
    write(f"ctdmod/worldgen/biome/{name}", {
        "has_precipitation": rain, "temperature": temperature, "downfall": downfall, "effects": effects,
        "spawners": {"ambient": [mob("bat", 10, 8, 8)], "creature": creatures, "monster": monsters or MONSTERS, "misc": [], "axolotls": [],
                     "underground_water_creature": [mob("glow_squid", 10, 4, 6)], "water_ambient": [], "water_creature": []},
        "spawn_costs": {}, "carvers": {"air": vanilla(("cave", "cave_extra_underground", "canyon"))},
        "features": [[f"ctdmod:land/{name}_ground"], vanilla(("lake_lava_underground", "lake_lava_surface")),
                     ["minecraft:amethyst_geode"] + [f"ctdmod:land/{one}" for one in stands], vanilla(("monster_room", "monster_room_deep")), [], [],
                     vanilla(ORES + (["ore_emerald"] if high else [])), ["minecraft:ore_infested"] if high else [], vanilla(("spring_water", "spring_lava")),
                     vanilla(plants) + [f"ctdmod:land/{one}" for one in sorted(ours, key=OURS.index)], ["minecraft:freeze_top_layer"]]})


def mist(text, thick):
    r, g, b = (int(text[i:i + 2], 16) / 255 for i in (1, 3, 5))
    return {"type": "ctdmod:mist", "color": [round(r, 3), round(g, 3), round(b, 3), thick]}


def biomes():
    biome("plum_mountains", 0.5, 0.8, "#8fb4ff", "#f7d3e0", "#5db7ef", "#a9d47e", "#a9d47e", "music.overworld.cherry_grove", {"type": "minecraft:cherry_leaves"}, 0.0012,
          ("glow_lichen", "patch_tall_grass_2", "patch_grass_plain"), ("plum_trees", "plum_peaches", "plum_petals"),
          [mob("rabbit", 6, 2, 4), mob("sheep", 6, 2, 4), mob("pig", 2, 1, 2), mob("fox", 4, 1, 2)], high=True)
    biome("bamboo_sea", 0.8, 0.9, "#7fc8c4", "#b9e6d2", "#2fae92", "#4fae5c", "#3f9f5a", "music.overworld.bamboo_jungle", mist("#a8f0d0", 0.16), 0.0009,
          ("glow_lichen", "patch_grass_jungle", "brown_mushroom_normal", "red_mushroom_normal", "patch_sugar_cane"), ("jade_groves", "bamboo_ferns"),
          [mob("panda", 40, 1, 2), mob("parrot", 20, 1, 2), mob("chicken", 10, 2, 4), mob("ocelot", 4, 1, 2)])
    biome("celestial_peaks", 0.7, 0.8, "#5aa0ff", "#dcefff", "#5fb6ff", "#7ccf7a", "#5fb878", "music.overworld.jagged_peaks", mist("#ffffff", 0.2), 0.0016,
          ("glow_lichen", "patch_grass_plain"), ("sky_pines", "sky_meadows"), [mob("goat", 10, 1, 3), mob("llama", 4, 2, 3)], high=True, stands=("stone_pillars", "stone_teeth", "boulders", "floating_rocks"))
    biome("ember_valley", 0.95, 0.3, "#f0b27c", "#f6c08c", "#58b4c4", "#c9963c", "#c8602c", "music.overworld.badlands", {"type": "minecraft:white_ash"}, 0.0016,
          ("glow_lichen", "patch_tall_grass", "patch_grass_savanna", "brown_mushroom_normal", "red_mushroom_normal"), ("maples", "maple_grass"),
          [mob("horse", 4, 2, 5), mob("sheep", 8, 2, 4), mob("cow", 6, 2, 4), mob("fox", 6, 1, 2)], rain=False, stands=("hot_springs",))
    biome("demonic_wastes", 1.2, 0.1, "#4a1018", "#5c1a20", "#5a0f1c", "#4c3a34", "#5a2a2a", "music.nether.crimson_forest", {"type": "minecraft:crimson_spore"}, 0.012,
          ("glow_lichen", "brown_mushroom_normal", "red_mushroom_normal"), ("dead_trees", "demon_growth", "bones"), [], rain=False, sound="ambient.soul_sand_valley.loop",
          monsters=[mob("zombie", 120, 2, 4), mob("skeleton", 120, 2, 4), mob("spider", 60, 2, 3), mob("witch", 30, 1, 1), mob("enderman", 25, 1, 2), mob("creeper", 40, 1, 2)])


# THEIR GROUND

def block(name, **properties):
    return {"Name": name if ":" in name else f"minecraft:{name}", **({"Properties": properties} if properties else {})}


def patches(low, high, scale=0.06):
    """In stains, by the noise."""
    return {"type": "minecraft:noise_provider", "seed": 2417, "scale": scale, "noise": {"firstOctave": 0, "amplitudes": [1.0, 0.6]}, "states": [*low, *high]}


def ground(name, top, under, depth):
    write(f"ctdmod/worldgen/configured_feature/land/{name}_ground", {"type": "ctdmod:ground", "config": {
        "biome": f"ctdmod:{name}", "top": top, "under": under, "depth": depth}})
    write(f"ctdmod/worldgen/placed_feature/land/{name}_ground", {"feature": f"ctdmod:land/{name}_ground", "placement": []})


def simple(name, **properties):
    return {"type": "minecraft:simple_state_provider", "state": block(name, **properties)}


def grounds():
    grass, moss = block("grass_block", snowy="false"), block("moss_block")
    ground("plum_mountains", patches([grass] * 6, [block("stone"), grass, grass]), simple("dirt"), 3)
    ground("bamboo_sea", patches([moss, block("podzol", snowy="false"), grass], [grass, moss, block("podzol", snowy="false")]), simple("dirt"), 3)
    ground("celestial_peaks", patches([block("stone"), moss, moss], [moss, moss, block("stone"), block("andesite")]), simple("stone"), 5)
    ground("ember_valley", patches([grass, block("coarse_dirt"), grass], [block("red_sandstone"), block("terracotta"), block("coarse_dirt")]), simple("terracotta"), 4)
    ground("demonic_wastes", patches([block("soul_soil"), block("blackstone"), block("mud")], [block("blackstone"), block("soul_soil"), block("coarse_dirt"), block("mud")]),
           simple("blackstone"), 4)


# WHAT GROWS

ON_GROUND = [{"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]


def placed(name, feature, *how, more=()):
    write(f"ctdmod/worldgen/placed_feature/land/{name}", {"feature": feature, "placement": [*how, *ON_GROUND, *more]})


def count(n):
    return {"type": "minecraft:count", "count": n}


def rare(n):
    return {"type": "minecraft:rarity_filter", "chance": n}


def survives(name, **properties):
    return {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": block(name, **properties)}}


def patch(name, tries, spread, provider, *how):
    """Plants that stand where they can."""
    write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": spread, "y_spread": 3, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": provider}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}}]}}})
    placed(name, f"ctdmod:land/{name}", *how)


def weighted(*entries):
    return {"type": "minecraft:weighted_state_provider", "entries": [{"data": data, "weight": weight} for data, weight in entries]}


def tree(name, leaves, high):
    write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "minecraft:tree", "config": {
        "decorators": [], "dirt_provider": simple("dirt"), "force_dirt": False, "ignore_vines": True,
        "foliage_placer": {"type": "minecraft:fancy_foliage_placer", "height": 4, "offset": 4, "radius": 2},
        "foliage_provider": simple(f"ctdmod:{leaves}", distance="7", persistent="false", waterlogged="false"),
        "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "min_clipped_height": 4, "upper_size": 0},
        "trunk_placer": {"type": "minecraft:fancy_trunk_placer", "base_height": high, "height_rand_a": 5, "height_rand_b": 0},
        "trunk_provider": simple("dark_oak_log", axis="y")}})


def crooked(name, wood, leaves, low, high, bends):
    config = {"wood": block(wood, axis="y"), "lowest": low, "highest": high, "bends": bends}
    if leaves:
        config["leaves"] = block(leaves, distance="7", persistent="false", waterlogged="false")
    write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "ctdmod:crooked_tree", "config": config})


def flora():
    cherry = survives("cherry_sapling", stage="0")
    placed("plum_trees", "minecraft:cherry", count(4), more=[cherry])
    placed("plum_peaches", "ctdmod:immortal_peach_tree", rare(5), more=[cherry])
    petals = [(block("pink_petals", facing=way, flower_amount=str(n)), 1) for way in ("north", "south", "east", "west") for n in (2, 3, 4)]
    patch("plum_petals", 96, 6, weighted(*petals), count(4))
    placed("jade_groves", "ctdmod:wild_jade_bamboo", count(7))
    patch("bamboo_ferns", 40, 7, weighted((block("fern"), 6), (block("short_grass"), 3), (block("azalea"), 1)), count(3))
    crooked("sky_pine", "spruce_log", "ctdmod:cloud_pine_needles", 4, 9, 0.45)
    placed("sky_pines", "ctdmod:land/sky_pine", count(3))
    patch("sky_meadows", 64, 7, weighted((block("short_grass"), 9), (block("fern"), 6), (block("azalea"), 2), (block("flowering_azalea"), 2), (block("oxeye_daisy"), 2),
                                         (block("cornflower"), 1), (block("lily_of_the_valley"), 1), (block("moss_carpet"), 3)), count(7))
    for name, most, low, high, wide, how in (("stone_pillars", 4, 38, 79, 6.0, rare(5)), ("stone_teeth", 5, 6, 20, 2.6, rare(2))):
        write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "ctdmod:stone_pillars", "config": {"most": most, "lowest": low, "highest": high, "wide": wide}})
        placed(name, f"ctdmod:land/{name}", how)
    write("ctdmod/worldgen/configured_feature/land/boulders", {"type": "minecraft:forest_rock", "config": {"state": block("mossy_cobblestone")}})
    placed("boulders", "ctdmod:land/boulders", rare(2))
    tree("maple_red", "red_maple_leaves", 6)
    tree("maple_golden", "golden_maple_leaves", 5)
    write("ctdmod/worldgen/configured_feature/land/maples", {"type": "minecraft:random_selector", "config": {
        "features": [{"chance": 0.35, "feature": {"feature": "ctdmod:land/maple_golden", "placement": []}}], "default": {"feature": "ctdmod:land/maple_red", "placement": []}}})
    placed("maples", "ctdmod:land/maples", count(4), more=[survives("oak_sapling", stage="0")])
    patch("maple_grass", 48, 7, weighted((block("short_grass"), 5), (block("fern"), 2), (block("dead_bush"), 1)), count(3))
    crooked("dead_tree", "dark_oak_wood", None, 5, 10, 0.55)
    placed("dead_trees", "ctdmod:land/dead_tree", count(2))
    patch("demon_growth", 40, 7, weighted((block("crimson_roots"), 6), (block("dead_bush"), 3), (block("wither_rose"), 1)), count(3))
    write("ctdmod/worldgen/configured_feature/land/bones", {"type": "ctdmod:crooked_tree", "config": {"wood": block("bone_block", axis="y"), "lowest": 2, "highest": 4, "bends": 1.0}})
    placed("bones", "ctdmod:land/bones", rare(4))
    for name, kind, how in (("floating_rocks", "floating_rock", rare(5)), ("hot_springs", "hot_spring", rare(3))):
        write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": f"ctdmod:{kind}", "config": {}})
        placed(name, f"ctdmod:land/{name}", how)


# WHAT BELONGS TO THEM

PLUM, BAMBOO, PEAKS, EMBER, DEMON = LANDS = tuple(f"ctdmod:{name}" for name in ("plum_mountains", "bamboo_sea", "celestial_peaks", "ember_valley", "demonic_wastes"))
SECTS = {"mont_hua": PLUM, "wudang": PLUM, "taoistes": PLUM, "peng": BAMBOO, "tang": BAMBOO, "namgung": PEAKS, "shaolin": PEAKS, "yang": EMBER,
         "dongying": EMBER, "demon_celeste": DEMON}


def tag(path, *values):
    """Adds to a tag what it does not have yet."""
    target = DATA / f"{path}.json"
    content = json.loads(target.read_text()) if target.exists() else {"values": []}
    content["values"] += [value for value in values if value not in content["values"]]
    write(path, content)


def tags():
    at = "ctdmod/tags/worldgen/biome/"
    tag(at + "lands", *LANDS)
    tag(at + "pure_qi", PLUM, BAMBOO)
    tag(at + "dense_qi", PEAKS)
    tag(at + "corrupted_qi", DEMON)
    for sect, land in SECTS.items():
        tag(at + f"sect_home/{sect}", land)
    for name, lands in {"wild_ginseng": (PLUM,), "wild_spirit_dew_grass": (PLUM, BAMBOO), "wild_immortal_peach": (), "wild_spirit_tea": (PLUM, BAMBOO),
                        "wild_heartbreak_grass": (BAMBOO, DEMON), "wild_black_aconite": (BAMBOO, DEMON), "has_azure_centipede": (BAMBOO,), "wild_thunder_essence_fruit": (PEAKS,),
                        "wild_ice_soul_flower": (PEAKS,), "has_ice_silkworm": (PEAKS,), "wild_millennial_ginger": (EMBER,), "wild_moon_datura": (EMBER, DEMON),
                        "has_black_scorpion": (EMBER, DEMON)}.items():
        tag(at + name, *lands)
    game = "minecraft/tags/worldgen/biome/"
    tag(game + "is_overworld", *LANDS)
    tag(game + "is_mountain", PLUM, PEAKS)
    tag(game + "stronghold_biased_to", *LANDS)
    tag(game + "without_wandering_trader_spawns", DEMON)
    for structure in ("mineshaft", "trial_chambers", "ruined_portal_standard"):
        tag(game + f"has_structure/{structure}", *(LANDS if structure != "ruined_portal_standard" else (BAMBOO, EMBER, DEMON)))
    tag("minecraft/tags/block/leaves", "ctdmod:red_maple_leaves", "ctdmod:golden_maple_leaves", "ctdmod:cloud_pine_needles")
    tag("minecraft/tags/item/leaves", "ctdmod:red_maple_leaves", "ctdmod:golden_maple_leaves", "ctdmod:cloud_pine_needles")
    tag("minecraft/tags/block/mineable/hoe", "ctdmod:red_maple_leaves", "ctdmod:golden_maple_leaves", "ctdmod:cloud_pine_needles")
    tag("minecraft/tags/block/saplings", "ctdmod:maple_sapling")
    tag("minecraft/tags/item/saplings", "ctdmod:maple_sapling")
    tag("minecraft/tags/block/mineable/pickaxe", "ctdmod:hot_spring_stone")


def loot():
    whole = [{"condition": "minecraft:survives_explosion"}]
    cut = json.loads((DATA / "ctdmod/loot_table/blocks/immortal_peach_leaves.json").read_text())
    for name in ("red_maple_leaves", "golden_maple_leaves"):
        text = json.dumps(cut).replace("immortal_peach_leaves", name).replace("peach_pit", "maple_sapling").replace("0.02", "0.05")
        write(f"ctdmod/loot_table/blocks/{name}", json.loads(text))
    text = json.dumps(cut).replace("immortal_peach_leaves", "cloud_pine_needles").replace("ctdmod:peach_pit", "minecraft:spruce_sapling")
    write("ctdmod/loot_table/blocks/cloud_pine_needles", json.loads(text))
    for name in ("maple_sapling", "hot_spring_stone"):
        write(f"ctdmod/loot_table/blocks/{name}", {"type": "minecraft:block", "random_sequence": f"ctdmod:blocks/{name}", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"ctdmod:{name}"}], "conditions": whole}]})


# PICTURES

RED = ("#7a1420", "#a8202a", "#cf3a2c", "#e8663a", "#ffa05a")
GOLDEN = ("#8f4a10", "#c06a14", "#e08e22", "#f4b43c", "#ffdc78")
HAND = ("..x..", "x.x.x", "xxxxx", ".xxx.", "..s..")


def leaves(tones, seed):
    """Small hands with five fingers, thrown one over the other."""
    chance = random.Random(seed)
    image = blank()
    for x in range(16):
        for y in range(16):
            if chance.random() < 0.72:
                put(image, x, y, tones[chance.choice((0, 0, 1))])
    for i in range(15):
        x0, y0, tone = chance.randrange(16), chance.randrange(16), 1 + i % 3
        for y, row in enumerate(HAND):
            for x, c in enumerate(row):
                if c == "x":
                    put(image, x0 + x, y0 + y, tones[min(4, tone + ((x, y) == (2, 1)))])
    return image


PINE = ("#27583f", "#3b7a50", "#5f9f63", "#8dc07c", "#c3e2a0")


def needles():
    """Tufts of needles, lit from above."""
    chance = random.Random(11)
    image = blank()
    for x in range(16):
        for y in range(16):
            if chance.random() < 0.7:
                put(image, x, y, PINE[chance.choice((0, 0, 1))])
    for _ in range(20):
        x0, y0 = chance.randrange(16), chance.randrange(16)
        for dx, dy, tone in ((0, 0, 3), (-1, 0, 2), (1, 0, 2), (0, -1, 4), (-2, -1, 3), (2, -1, 3), (-1, 1, 1), (1, 1, 1)):
            put(image, x0 + dx, y0 + dy, PINE[tone])
    return image


def bank(seed):
    """A flat bank of mist, in big soft steps."""
    chance = random.Random(seed)
    puffs = [(chance.uniform(14, 50), chance.uniform(28, 37), chance.uniform(9, 15)) for _ in range(9)]
    image = Image.new("RGBA", (64, 64))
    for y in range(64):
        for x in range(64):
            thick = sum(max(0, 1 - ((x - px) ** 2 + ((y - py) * 1.7) ** 2) / (r * r)) ** 1.5 for px, py, r in puffs)
            image.putpixel((x, y), (244, 250, 255, min(230, int(thick * 9) * 16)))
    return image


def falling(tones):
    image = Image.new("RGBA", (8, 8))
    for y, row in enumerate(HAND):
        for x, c in enumerate(row):
            if c != ".":
                image.putpixel((x + 1, y + 1), rgb(tones[2 + (x + y) % 2] if c == "x" else tones[0]))
    return image


def sapling():
    image = blank()
    for y in range(7, 16):
        put(image, 7 + (y > 12), y, "#4a3324" if y % 2 else "#6b4a30")
    for x0, y0, tones in ((5, 0, RED), (1, 3, GOLDEN), (9, 3, RED), (4, 5, RED), (8, 7, GOLDEN)):
        for y, row in enumerate(HAND):
            for x, c in enumerate(row):
                if c == "x":
                    put(image, x0 + x, y0 + y, tones[2 + (x == 2)])
    return image


def spring():
    """Pale stone where minerals drew rings."""
    chance = random.Random(4)
    image = blank()
    tones = ("#c9b79c", "#dccdb2", "#ebe0c8", "#f6eedc")
    for x in range(16):
        for y in range(16):
            ring = ((x - 5) ** 2 + (y - 9) ** 2) ** 0.5
            put(image, x, y, "#d98f5a" if int(ring) in (4, 9) and chance.random() < 0.7 else tones[chance.choice((0, 1, 1, 2, 2, 3))])
    return image


def art():
    for name, image in (("red_maple_leaves", leaves(RED, 3)), ("golden_maple_leaves", leaves(GOLDEN, 8)), ("cloud_pine_needles", needles())):
        save(image, f"block/land/{name}")
        model(f"block/{name}", {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped", "textures": {"all": f"ctdmod:block/land/{name}"}})
        state(name, {"variants": {"": {"model": f"ctdmod:block/{name}"}}})
        model(f"item/{name}", {"parent": f"ctdmod:block/{name}"})
    save(sapling(), "block/land/maple_sapling")
    model("block/maple_sapling", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": "ctdmod:block/land/maple_sapling"}})
    model("item/maple_sapling", {"parent": "minecraft:item/generated", "textures": {"layer0": "ctdmod:block/land/maple_sapling"}})
    save(spring(), "block/land/hot_spring_stone")
    model("block/hot_spring_stone", {"parent": "minecraft:block/cube_all", "textures": {"all": "ctdmod:block/land/hot_spring_stone"}})
    model("item/hot_spring_stone", {"parent": "ctdmod:block/hot_spring_stone"})
    for name in ("maple_sapling", "hot_spring_stone"):
        state(name, {"variants": {"": {"model": f"ctdmod:block/{name}"}}})
    for i, tones in enumerate((RED, GOLDEN, RED)):
        image = falling(tones)
        (image if i < 2 else image.transpose(Image.Transpose.ROTATE_90)).save(ASSETS / f"textures/particle/maple_leaf_{i}.png")
    for i in range(3):
        bank(i).save(ASSETS / f"textures/particle/mist_bank_{i}.png")
    (ASSETS / "particles/mist_bank.json").write_text(json.dumps({"textures": [f"ctdmod:mist_bank_{i}" for i in range(3)]}, indent=2) + "\n")
    (ASSETS / "particles/maple_leaf.json").write_text(json.dumps({"textures": [f"ctdmod:maple_leaf_{i}" for i in range(3)]}, indent=2) + "\n")


if __name__ == "__main__":
    biomes()
    grounds()
    flora()
    tags()
    loot()
    art()
