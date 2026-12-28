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
OURS = ("giant_plums", "plum_trees", "red_plums", "plum_peaches", "plum_petals", "giant_bamboos", "jade_groves", "bamboo_ferns", "sky_pines", "sky_meadows", "giant_maples", "maples", "golden_maples", "maple_grass", "giant_dead_trees", "dead_trees", "demon_growth", "bones")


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
          rain=True, monsters=None, high=False, lava=False, stands=(), sound=None):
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
        "features": [[f"ctdmod:land/{name}_ground"], vanilla(("lake_lava_underground", "lake_lava_surface") if lava else ("lake_lava_underground",)),
                     ["minecraft:amethyst_geode"] + [f"ctdmod:land/{one}" for one in stands], vanilla(("monster_room", "monster_room_deep")), [], [],
                     vanilla(ORES + (["ore_emerald"] if high else [])), ["minecraft:ore_infested"] if high else [], vanilla(("spring_water", "spring_lava") if lava else ("spring_water",)),
                     vanilla(plants) + [f"ctdmod:land/{one}" for one in sorted(ours, key=OURS.index)], ["minecraft:freeze_top_layer"]]})


def mist(text, thick):
    r, g, b = (int(text[i:i + 2], 16) / 255 for i in (1, 3, 5))
    return {"type": "ctdmod:mist", "color": [round(r, 3), round(g, 3), round(b, 3), thick]}


def biomes():
    biome("plum_mountains", 0.5, 0.8, "#8fb4ff", "#f7d3e0", "#5db7ef", "#a9d47e", "#a9d47e", "music.overworld.cherry_grove", {"type": "minecraft:cherry_leaves"}, 0.0012,
          ("glow_lichen", "patch_tall_grass_2", "patch_grass_plain"), ("giant_plums", "plum_trees", "red_plums", "plum_peaches", "plum_petals"),
          [mob("rabbit", 6, 2, 4), mob("sheep", 6, 2, 4), mob("pig", 2, 1, 2), mob("fox", 4, 1, 2)], high=True, stands=("plum_cliffs", "plum_pools"))
    biome("bamboo_sea", 0.8, 0.9, "#7fc8c4", "#b9e6d2", "#2fae92", "#4fae5c", "#3f9f5a", "music.overworld.bamboo_jungle", mist("#a8f0d0", 0.16), 0.0009,
          ("glow_lichen", "patch_grass_jungle", "brown_mushroom_normal", "red_mushroom_normal", "patch_sugar_cane"), ("giant_bamboos", "jade_groves", "bamboo_ferns"),
          [mob("panda", 40, 1, 2), mob("parrot", 20, 1, 2), mob("chicken", 10, 2, 4), mob("ocelot", 4, 1, 2)], stands=("bamboo_cliffs", "bamboo_pools"))
    biome("celestial_peaks", 0.7, 0.8, "#5aa0ff", "#dcefff", "#5fb6ff", "#7ccf7a", "#5fb878", "music.overworld.jagged_peaks", mist("#ffffff", 0.2), 0.0016,
          ("glow_lichen", "patch_grass_plain"), ("sky_pines", "sky_meadows"), [mob("goat", 10, 1, 3), mob("llama", 4, 2, 3)], high=True, stands=("sky_cliffs", "boulders", "floating_rocks"))
    biome("ember_valley", 0.95, 0.3, "#f0b27c", "#f6c08c", "#58b4c4", "#c9963c", "#c8602c", "music.overworld.badlands", {"type": "minecraft:white_ash"}, 0.0016,
          ("glow_lichen", "patch_tall_grass", "patch_grass_savanna", "brown_mushroom_normal", "red_mushroom_normal"), ("giant_maples", "maples", "golden_maples", "maple_grass"),
          [mob("horse", 4, 2, 5), mob("sheep", 8, 2, 4), mob("cow", 6, 2, 4), mob("fox", 6, 1, 2)], rain=False, stands=("ember_cliffs", "red_pillars", "spring_terraces", "hot_springs"))
    biome("demonic_wastes", 1.2, 0.1, "#4a1018", "#5c1a20", "#5a0f1c", "#4c3a34", "#5a2a2a", "music.nether.crimson_forest", {"type": "minecraft:crimson_spore"}, 0.012,
          ("glow_lichen", "brown_mushroom_normal", "red_mushroom_normal"), ("giant_dead_trees", "dead_trees", "demon_growth", "bones"), [], rain=False, lava=True, stands=("fangs", "skeletons"), sound="ambient.soul_sand_valley.loop",
          monsters=[mob("zombie", 120, 2, 4), mob("skeleton", 120, 2, 4), mob("spider", 60, 2, 3), mob("witch", 30, 1, 1), mob("enderman", 25, 1, 2), mob("creeper", 40, 1, 2)])


# THEIR GROUND

def block(name, **properties):
    return {"Name": name if ":" in name else f"minecraft:{name}", **({"Properties": properties} if properties else {})}


def patches(low, high, scale=0.06):
    """In stains, by the noise."""
    return {"type": "minecraft:noise_provider", "seed": 2417, "scale": scale, "noise": {"firstOctave": 0, "amplitudes": [1.0, 0.6]}, "states": [*low, *high]}


def ground(name, top, under, depth, **more):
    write(f"ctdmod/worldgen/configured_feature/land/{name}_ground", {"type": "ctdmod:ground", "config": {
        "biome": f"ctdmod:{name}", "top": top, "under": under, "depth": depth, **more}})
    write(f"ctdmod/worldgen/placed_feature/land/{name}_ground", {"feature": f"ctdmod:land/{name}_ground", "placement": []})


def simple(name, **properties):
    return {"type": "minecraft:simple_state_provider", "state": block(name, **properties)}


def bands(*layers):
    """Rock in broad bands: how many blocks of each, from the lowest."""
    return [block(name) for name, thick in layers for _ in range(thick)]


STRATA = bands(("red_terracotta", 4), ("terracotta", 5), ("brown_terracotta", 1), ("orange_terracotta", 5), ("red_sandstone", 4), ("white_terracotta", 1), ("terracotta", 4),
               ("red_terracotta", 3), ("orange_terracotta", 6), ("yellow_terracotta", 1), ("red_sandstone", 5), ("white_terracotta", 2), ("orange_terracotta", 2))


def grounds():
    grass, moss = block("grass_block", snowy="false"), block("moss_block")
    ground("plum_mountains", patches([grass] * 6, [moss, grass, grass]), weighted((block("stone"), 6), (block("mossy_cobblestone"), 2), (block("andesite"), 1)), 4, cliffs=True, alpine=186)
    ground("bamboo_sea", patches([moss, block("podzol", snowy="false"), grass], [grass, moss, block("podzol", snowy="false")]), simple("dirt"), 3, cliffs=True,
           path=weighted((block("dirt_path"), 5), (block("gravel"), 2), (block("moss_block"), 1), (block("cobblestone"), 1)))
    ground("celestial_peaks", patches([block("stone"), moss, moss], [moss, moss, block("stone"), block("andesite")]), simple("stone"), 5, cliffs=True)
    ground("ember_valley", patches([grass, grass, grass], [grass, block("coarse_dirt"), block("red_sandstone")]), simple("terracotta"), 5, cliffs=True, strata=STRATA)
    ground("demonic_wastes", patches([block("soul_soil"), block("blackstone"), block("mud")], [block("blackstone"), block("soul_soil"), block("coarse_dirt"), block("mud")]),
           simple("blackstone"), 6, gorge=14, strata=[block(one) for one in ("blackstone", "blackstone", "smooth_basalt", "blackstone", "deepslate", "smooth_basalt")],
            bottom=weighted((block("magma_block"), 5), (block("lava"), 6), (block("blackstone"), 2)))


# WHAT GROWS

"""So wide that they must start far from a building, or it would cut them in two."""
WIDE = ("fangs", "skeletons", "red_pillars", "spring_terraces", "floating_rocks")
ON_GROUND = [{"type": "minecraft:in_square"}, {"type": "ctdmod:away_from_buildings"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING_NO_LEAVES"}, {"type": "minecraft:biome"}]


def placed(name, feature, *how, more=()):
    away = {**ON_GROUND[1], "distance": 16} if name.startswith("giant_") and name != "giant_bamboos" or name in WIDE else ON_GROUND[1]
    write(f"ctdmod/worldgen/placed_feature/land/{name}", {"feature": feature, "placement": [*how, ON_GROUND[0], away, *ON_GROUND[2:], *more]})


def count(n):
    return {"type": "minecraft:count", "count": n}


def groves(most, more=0.05):
    """In groves that thin out towards clearings, by the noise of the game. Less than 0: where the others are not."""
    return {"type": "minecraft:noise_based_count", "noise_to_count_ratio": most, "noise_factor": 70.0, "noise_offset": more}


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


def leaf(name):
    return block(name, distance="7", persistent="false", waterlogged="false")


def tree_of(wood, leaves, bends, low=4, high=8, crown=3):
    return {"wood": block(wood, axis="y"), "lowest": low, "highest": high, "bends": bends, "crown": crown, **({"leaves": leaf(leaves)} if leaves else {})}


def giant(name, wood, leaves, low, high, wide):
    write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "ctdmod:giant_tree", "config": {
        "wood": block(wood, axis="y"), "leaves": [leaf(one) for one in leaves], "lowest": low, "highest": high, "wide": wide}})


def pillars(name, most, low, high, wide, on, how, top="moss_block", strata=(), plants=True):
    write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "ctdmod:stone_pillars", "config": {
        "most": most, "lowest": low, "highest": high, "wide": wide, "strata": list(strata), "top": block(top), "tree": on, "plants": plants}})
    placed(name, f"ctdmod:land/{name}", how)


def pool(name, floor, rim, how, lilies):
    write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "ctdmod:hot_spring", "config": {"floor": floor, "rim": rim, "lilies": lilies}})
    placed(name, f"ctdmod:land/{name}", how)


def crooked(name, wood, leaves, low, high, bends, crown=3):
    config = tree_of(wood, leaves, bends, low, high, crown)
    write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "ctdmod:crooked_tree", "config": config})


def flora():
    cherry = survives("cherry_sapling", stage="0")
    placed("plum_trees", "minecraft:cherry", groves(5), more=[cherry])
    crooked("red_plum", "cherry_log", "ctdmod:plum_blossoms", 4, 8, 0.5, 4)
    placed("red_plums", "ctdmod:land/red_plum", groves(8), more=[cherry])
    giant("giant_plum", "cherry_wood", ("ctdmod:plum_blossoms", "ctdmod:plum_blossoms", "cherry_leaves"), 24, 32, 2.6)
    placed("giant_plums", "ctdmod:land/giant_plum", rare(14), more=[cherry])
    for name, falls, trees, vines, on in (("plum_cliffs", 0.12, 2, True, tree_of("cherry_log", "ctdmod:plum_blossoms", 0.5)), ("sky_cliffs", 0.16, 4, True, tree_of("spruce_log", "ctdmod:cloud_pine_needles", 0.4)),
                                           ("bamboo_cliffs", 0.12, 2, True, tree_of("jungle_log", "ctdmod:bamboo_canopy", 0.5, 3, 5)), ("ember_cliffs", 0.05, 2, False, tree_of("dark_oak_log", "ctdmod:red_maple_leaves", 0.5, 3, 6))):
        write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": "ctdmod:cliff", "config": {"falls": falls, "trees": trees, "vines": vines, "tree": on}})
        write(f"ctdmod/worldgen/placed_feature/land/{name}", {"feature": f"ctdmod:land/{name}", "placement": [{"type": "minecraft:biome"}]})
    pool("plum_pools", weighted((block("clay"), 1), (block("moss_block"), 2)), weighted((block("moss_block"), 3), (block("mossy_cobblestone"), 1)), rare(2), True)
    pool("bamboo_pools", weighted((block("clay"), 2), (block("mud"), 1)), weighted((block("moss_block"), 4), (block("mossy_cobblestone"), 1)), rare(3), True)
    write("ctdmod/worldgen/configured_feature/land/giant_bamboos", {"type": "ctdmod:giant_bamboo", "config": {}})
    placed("giant_bamboos", "ctdmod:land/giant_bamboos", groves(10, 0.3))
    giant("giant_maple", "dark_oak_wood", ("ctdmod:red_maple_leaves", "ctdmod:red_maple_leaves", "ctdmod:golden_maple_leaves"), 24, 32, 2.6)
    placed("giant_maples", "ctdmod:land/giant_maple", rare(16))
    pillars("red_pillars", 4, 12, 26, 3.4, tree_of("dark_oak_log", "ctdmod:red_maple_leaves", 0.5), rare(18), top="red_sandstone", strata=STRATA, plants=False)
    giant("giant_dead_tree", "dark_oak_wood", (), 20, 30, 2.2)
    placed("giant_dead_trees", "ctdmod:land/giant_dead_tree", rare(10))
    for name, kind, how in (("spring_terraces", "spring_terraces", rare(7)), ("fangs", "fangs", rare(4)), ("skeletons", "skeleton", rare(45))):
        write(f"ctdmod/worldgen/configured_feature/land/{name}", {"type": f"ctdmod:{kind}", "config": {}})
        placed(name, f"ctdmod:land/{name}", how)
    pool("hot_springs", simple("ctdmod:hot_spring_stone"), weighted((block("calcite"), 2), (block("diorite"), 1)), rare(9), False)
    placed("plum_peaches", "ctdmod:immortal_peach_tree", rare(5), more=[cherry])
    petals = [(block("pink_petals", facing=way, flower_amount=str(n)), 1) for way in ("north", "south", "east", "west") for n in (2, 3, 4)]
    patch("plum_petals", 96, 6, weighted(*petals), count(4))
    placed("jade_groves", "ctdmod:wild_jade_bamboo", count(1))
    patch("bamboo_ferns", 64, 7, weighted((block("fern"), 6), (block("short_grass"), 3), (block("azalea"), 1)), count(3))
    crooked("sky_pine", "spruce_log", "ctdmod:cloud_pine_needles", 4, 9, 0.45)
    placed("sky_pines", "ctdmod:land/sky_pine", groves(9))
    patch("sky_meadows", 64, 7, weighted((block("short_grass"), 9), (block("fern"), 6), (block("azalea"), 2), (block("flowering_azalea"), 2), (block("oxeye_daisy"), 2),
                                         (block("cornflower"), 1), (block("lily_of_the_valley"), 1), (block("moss_carpet"), 3)), count(7))
    write("ctdmod/worldgen/configured_feature/land/boulders", {"type": "minecraft:forest_rock", "config": {"state": block("mossy_cobblestone")}})
    placed("boulders", "ctdmod:land/boulders", rare(2))
    tree("maple_red", "red_maple_leaves", 6)
    tree("maple_golden", "golden_maple_leaves", 5)
    # Each its own groves, red here and golden there, with clearings between
    placed("maples", "ctdmod:land/maple_red", groves(9, -0.1), more=[survives("oak_sapling", stage="0")])
    placed("golden_maples", "ctdmod:land/maple_golden", groves(-9, 0.25), more=[survives("oak_sapling", stage="0")])
    patch("maple_grass", 48, 7, weighted((block("short_grass"), 5), (block("fern"), 2), (block("dead_bush"), 1)), count(3))
    crooked("dead_tree", "dark_oak_wood", None, 5, 10, 0.55)
    placed("dead_trees", "ctdmod:land/dead_tree", rare(2))
    patch("demon_growth", 40, 7, weighted((block("crimson_roots"), 6), (block("dead_bush"), 3), (block("wither_rose"), 1)), count(3))
    write("ctdmod/worldgen/configured_feature/land/bones", {"type": "ctdmod:crooked_tree", "config": {"wood": block("bone_block", axis="y"), "lowest": 2, "highest": 4, "bends": 1.0}})
    placed("bones", "ctdmod:land/bones", rare(4))
    for name, kind, how in (("floating_rocks", "floating_rock", rare(6)),):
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
    tag("minecraft/tags/block/leaves", "ctdmod:red_maple_leaves", "ctdmod:golden_maple_leaves", "ctdmod:cloud_pine_needles", "ctdmod:plum_blossoms", "ctdmod:bamboo_canopy")
    tag("minecraft/tags/item/leaves", "ctdmod:red_maple_leaves", "ctdmod:golden_maple_leaves", "ctdmod:cloud_pine_needles", "ctdmod:plum_blossoms", "ctdmod:bamboo_canopy")
    tag("minecraft/tags/block/mineable/hoe", "ctdmod:red_maple_leaves", "ctdmod:golden_maple_leaves", "ctdmod:cloud_pine_needles", "ctdmod:plum_blossoms", "ctdmod:bamboo_canopy")
    tag("minecraft/tags/block/saplings", "ctdmod:maple_sapling")
    tag("minecraft/tags/item/saplings", "ctdmod:maple_sapling")
    tag("minecraft/tags/block/mineable/axe", "ctdmod:giant_bamboo")
    tag("minecraft/tags/block/mineable/pickaxe", "ctdmod:hot_spring_stone")


def loot():
    whole = [{"condition": "minecraft:survives_explosion"}]
    cut = json.loads((DATA / "ctdmod/loot_table/blocks/immortal_peach_leaves.json").read_text())
    for name in ("red_maple_leaves", "golden_maple_leaves"):
        text = json.dumps(cut).replace("immortal_peach_leaves", name).replace("peach_pit", "maple_sapling").replace("0.02", "0.05")
        write(f"ctdmod/loot_table/blocks/{name}", json.loads(text))
    for name, young in (("cloud_pine_needles", "minecraft:spruce_sapling"), ("plum_blossoms", "minecraft:cherry_sapling"), ("bamboo_canopy", "minecraft:bamboo")):
        write(f"ctdmod/loot_table/blocks/{name}", json.loads(json.dumps(cut).replace("immortal_peach_leaves", name).replace("ctdmod:peach_pit", young)))
    for name in ("maple_sapling", "hot_spring_stone", "giant_bamboo"):
        write(f"ctdmod/loot_table/blocks/{name}", {"type": "minecraft:block", "random_sequence": f"ctdmod:blocks/{name}", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"ctdmod:{name}"}], "conditions": whole}]})


# PICTURES

LOOKS = 4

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


def needles(seed):
    """Tufts of needles, lit from above."""
    chance = random.Random(seed)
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


PLUM_TONES = ("#6e1238", "#a81f50", "#d83a6c", "#f4709a", "#ffc0d2")
BAMBOO_TONES = ("#24784a", "#36a266", "#58c884", "#8ce2a2", "#cdf8c4")
"""Lighter than they look: BambooColors makes them darker or more golden from place to place."""
CANOPY_TONES = ("#38904a", "#56b45a", "#7ed46c", "#aeea86", "#e2fbb0")


def blossoms(seed):
    """Five petals round a golden heart, crowded together."""
    chance = random.Random(seed)
    image = blank()
    for x in range(16):
        for y in range(16):
            if chance.random() < 0.7:
                put(image, x, y, PLUM_TONES[chance.choice((0, 0, 1))])
    for i in range(13):
        x0, y0, tone = chance.randrange(16), chance.randrange(16), 2 + (i % 3 > 0)
        for dx, dy in ((0, -1), (1, 0), (-1, 0), (1, 1), (-1, 1)):
            put(image, x0 + dx, y0 + dy, PLUM_TONES[min(4, tone + (dy < 0))])
        put(image, x0, y0, "#ffd76a")
    return image


def canopy(seed):
    """Long thin leaves that hang."""
    chance = random.Random(seed)
    image = blank()
    for x in range(16):
        for y in range(16):
            if chance.random() < 0.6:
                put(image, x, y, CANOPY_TONES[chance.choice((0, 0, 1))])
    for i in range(20):
        x, y, tone, way = chance.randrange(16), chance.randrange(16), i % 4 + (i > 14), chance.choice((-1, 1))
        for step in range(chance.randrange(5, 9)):
            put(image, x + way * (step // 2), y + step, CANOPY_TONES[min(4, tone + (step < 2))])
    return image


def bamboo_side(left, right, joint):
    """One side of the stalk. @param left, right if it goes on in the next block: then the light goes on too"""
    image = blank()
    wide = 16 * (1 + left + right)
    start = 16 if left else 0
    for y in range(16):
        for x in range(16):
            across = (start + x + 0.5) / wide
            light = max(0, 1 - abs(across - 0.38) / (0.38 if across < 0.38 else 0.62)) ** 0.8 * 3.6
            fiber = 0.35 if ((start + x) * 7 + 3) % 11 == 0 else 0
            tone = int(light - fiber + (0.5 if (x + y) % 2 else 0))
            if joint and y in (0, 1, 2, 3):
                edge = min(across, 1 - across) * wide < 1
                put(image, x, y, BAMBOO_TONES[0] if y == 3 or edge else ("#e8fbd6", "#cdeeb4", BAMBOO_TONES[max(1, min(4, tone))])[y])
            else:
                put(image, x, y, BAMBOO_TONES[max(0, min(4, tone))])
    return image


def bamboo_end(north, east, south, west):
    """The cut: a thick wall round a hollow, open towards the blocks it goes on in."""
    image = blank()
    for y in range(16):
        for x in range(16):
            far = min(99 if west else x, 99 if east else 15 - x, 99 if north else y, 99 if south else 15 - y)
            put(image, x, y, BAMBOO_TONES[1] if far < 1 else BAMBOO_TONES[3] if far < 3 else "#d9f7c8" if far < 4 else BAMBOO_TONES[0])
    return image


def giant_bamboo():
    """Sides seen from outside: what is on the left of each, and on the right."""
    flags = (False, True)
    for left in flags:
        for right in flags:
            for joint in flags:
                save(bamboo_side(left, right, joint), f"block/land/bamboo/side_{left:d}{right:d}{'_joint' if joint else ''}")
    variants = {}
    for n, e, s, w in ((n, e, s, w) for n in flags for e in flags for s in flags for w in flags):
        end = f"{n:d}{e:d}{s:d}{w:d}"
        save(bamboo_end(n, e, s, w), f"block/land/bamboo/end_{end}")
        for joint in flags:
            path = f"block/giant_bamboo/{end}{'_joint' if joint else ''}"
            side = {"north": (e, w), "south": (w, e), "east": (s, n), "west": (n, s)}
            model(path, {"parent": "ctdmod:block/land/tinted_cube", "textures": {
                "particle": "ctdmod:block/land/bamboo/side_00", "up": f"ctdmod:block/land/bamboo/end_{end}", "down": f"ctdmod:block/land/bamboo/end_{s:d}{e:d}{n:d}{w:d}",
                **{face: f"ctdmod:block/land/bamboo/side_{left:d}{right:d}{'_joint' if joint else ''}" for face, (left, right) in side.items()}}})
            key = ",".join(f"{name}={str(value).lower()}" for name, value in (("east", e), ("joint", joint), ("north", n), ("south", s), ("west", w)))
            variants[key] = {"model": f"ctdmod:{path}"}
    model("block/land/tinted_cube", {"parent": "minecraft:block/block", "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
        face: {"texture": f"#{face}", "cullface": face, "tintindex": 0} for face in ("down", "up", "north", "south", "west", "east")}}]})
    state("giant_bamboo", {"variants": variants})
    model("item/giant_bamboo", {"parent": "ctdmod:block/giant_bamboo/0000_joint"})


def shaft():
    """Soft at its edges and at both ends."""
    image = Image.new("RGBA", (16, 64))
    for y in range(64):
        for x in range(16):
            across = 1 - abs(x - 7.5) / 8
            streak = 0.75 + 0.25 * ((x * 7) % 5) / 4
            along = min(1, y / 12) * min(1, (63 - y) / 26)
            image.putpixel((x, y), (255, 255, 255, int(255 * across * streak * along)))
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


def spring(seed):
    """Pale stone where minerals drew rings."""
    chance = random.Random(seed)
    image = blank()
    middle = (chance.randrange(16), chance.randrange(16))
    tones = ("#c9b79c", "#dccdb2", "#ebe0c8", "#f6eedc")
    for x in range(16):
        for y in range(16):
            ring = ((x - middle[0]) ** 2 + (y - middle[1]) ** 2) ** 0.5
            put(image, x, y, "#d98f5a" if int(ring) in (4, 9) and chance.random() < 0.7 else tones[chance.choice((0, 1, 1, 2, 2, 3))])
    return image


def art():
    several = {"red_maple_leaves": lambda seed: leaves(RED, seed), "golden_maple_leaves": lambda seed: leaves(GOLDEN, seed), "cloud_pine_needles": needles,
               "plum_blossoms": blossoms, "bamboo_canopy": canopy, "hot_spring_stone": spring}
    for name, draw in several.items():
        # The game picks one of them, turned one way or another, for each place: no pattern comes back
        shape = {"parent": "minecraft:block/cube_all"} if name == "hot_spring_stone" else {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped"}
        for i in range(LOOKS):
            save(draw(3 + 5 * i), f"block/land/{name}{f'_{i}' if i else ''}")
            model(f"block/{name}{f'_{i}' if i else ''}", {**shape, "textures": {"all": f"ctdmod:block/land/{name}{f'_{i}' if i else ''}"}})
        state(name, {"variants": {"": [{"model": f"ctdmod:block/{name}{f'_{i}' if i else ''}", **({"y": turn} if turn else {})} for i in range(LOOKS) for turn in (0, 90, 180, 270)]}})
        model(f"item/{name}", {"parent": f"ctdmod:block/{name}"})
    save(sapling(), "block/land/maple_sapling")
    model("block/maple_sapling", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": "ctdmod:block/land/maple_sapling"}})
    model("item/maple_sapling", {"parent": "minecraft:item/generated", "textures": {"layer0": "ctdmod:block/land/maple_sapling"}})
    giant_bamboo()
    shaft().save(ASSETS / "textures/particle/light_shaft.png")
    (ASSETS / "particles/light_shaft.json").write_text(json.dumps({"textures": ["ctdmod:light_shaft"]}, indent=2) + "\n")
    for name in ("maple_sapling",):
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
