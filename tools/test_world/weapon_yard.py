"""Writes the data pack of the weapon yard of the test world. Run it, then in the world: /reload and /function ctd_yard:build.

    python tools/test_world/weapon_yard.py "run/saves/Test Forge"
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/net/ctd/ctdmod/forge"
KINDS = {"sword": "Épée", "spear": "Lance", "sabre": "Sabre", "axe": "Hache", "bow": "Arc", "gauntlets": "Gants",
         "dagger": "Dague", "fan": "Éventail", "scythe": "Faux"}
RANKS = ["Mortel", "Terrestre", "Céleste", "Divin", "Immortel", "Primordial"]
COLOURS = {m[0]: "#" + m[1] for m in re.findall(r'\("(\w+)", \d+, \d+, 0x(\w{6})\)', (JAVA / "weapon/WeaponRank.java").read_text("utf8"))}
ELEMENTS = {"wood": "moss_block", "fire": "blaze_powder", "earth": "pointed_dripstone", "metal": "gold_ingot", "water": "blue_ice"}
WORKSHOPS = (-22, 0, 22)
FLOOR = -61
Y = FLOOR + 1
assert len(COLOURS) == 6, COLOURS


def text(content, colour="white", bold=False):
    return json.dumps({"text": content, "color": colour, "bold": bold}, ensure_ascii=False).replace("'", "\\'")


def label(x, y, z, content, colour="white", size=1.0, turn=180, billboard="fixed"):
    return (f"summon minecraft:text_display {x} {y} {z} {{Tags:[\"ctd_yard\"],billboard:\"{billboard}\",Rotation:[{turn}f,0f],"
            f"transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[{size}f,{size}f,{size}f]}},"
            f"text:'{text(content, colour, True)}'}}")


def sign(*lines):
    rows = ",".join("'" + text(line) + "'" for line in (*lines, "", "", "", "")[:4])
    return f"{{front_text:{{color:\"white\",has_glowing_text:1b,messages:[{rows}]}}}}"


def button(x, z, facing, command, *lines):
    """A command block in a wall, its button in front of it and its sign above."""
    front = z + (1 if facing == "south" else -1)
    return [f"setblock {x} {Y + 1} {z} minecraft:command_block{{Command:\"{command}\",TrackOutput:0b}}",
            f"setblock {x} {Y + 1} {front} minecraft:polished_blackstone_button[face=wall,facing={facing}]",
            f"setblock {x} {Y + 2} {front} minecraft:dark_oak_wall_sign[facing={facing}]{sign(*lines)}"]


def items(entries):
    return "[" + ",".join(f'{{Slot:{slot}b,id:"{item}",count:{count}{extra}}}' for slot, item, count, extra in entries) + "]"


def recipe(rank, kind):
    file = ROOT / f"src/main/resources/data/ctdmod/recipe/forging/{rank}_{kind}.json"
    for material in json.loads(file.read_text("utf8"))["materials"]:
        item = next(iter(material["ingredient"].values()))
        item = "minecraft:oak_log" if item == "minecraft:logs" else item
        weapon = item.startswith("ctdmod:") and item.split("_")[-1] in KINDS
        yield item, 1 if weapon else min(64, 4 * material.get("count", 1))


def workshop_chests():
    """One double chest per kind of weapon, one row per rank, along both sides of each workshop."""
    place, fill = [], []
    boxes = [(kind, name, [(9 * r + i, item, count, "") for r, rank in enumerate(COLOURS) for i, (item, count) in enumerate(recipe(rank, kind))])
             for kind, name in KINDS.items()]
    tools = [(i, "minecraft:" + item, 64, "") for i, item in enumerate(ELEMENTS.values())]
    tools += [(9 + i, "ctdmod:" + item, 1, "") for i, item in enumerate(("spirit_hammer", "discerning_lorgnette", "forge_hearth", "spirit_anvil", "quenching_trough", "flame_hearth"))]
    boxes.append(("elements", "Éléments et outils", tools))
    for middle in WORKSHOPS:
        for n, (_, name, content) in enumerate(boxes):
            left = n < 5
            x, z = middle + (-8 if left else 8), -5 + 2 * (n % 5)
            for half in (0, 1):
                first = half == (1 if left else 0)                             # the half with the three upper rows
                facing, kind = ("east" if left else "west"), ("right" if first else "left")
                place.append(f"execute if block {x} {Y} {z + half} minecraft:air run setblock {x} {Y} {z + half} minecraft:chest[facing={facing},type={kind}]")
                low = 0 if first else 27
                part = items((slot - low, *rest) for slot, *rest in content if low <= slot < low + 27)
                fill.append(f"execute if block {x} {Y} {z + half} minecraft:chest run data modify block {x} {Y} {z + half} Items set value {part}")
            place.append(label(x + (0.9 if left else 0.1), Y + 1.15, z + 1, name, "gold", 0.7, -90 if left else 90))
        place.append(label(middle, Y + 5, -4.9, "Coffres : une ligne par rang, Mortel en haut, Primordial en bas", "white", 1.4, 0))
        place += button(middle - 6, -6, "south", "function ctd_yard:refill", "Remplir", "les coffres")
        place += button(middle + 6, -6, "south", "execute as @p run cultivation realm 10", "Royaume 10", "À l'aise jusqu'à", "Primordial")
        for x, realm, rank in ((-4, 1, "Mortel"), (-2, 3, "Terrestre"), (0, 5, "Céleste")):   # the rules have changed since these signs
            place.append(f"data merge block {middle + x} {Y + 2} -5 {sign(f'Royaume {realm}', 'À l’aise jusqu’à', rank)}")
    place.append(f"data merge block -5 {Y} 4 {sign('1. Matériaux,', 'un par un', '2. Élément', '3. Marteau')}")
    return place, fill


def gallery():
    out = [f"fill -20 {FLOOR} 14 20 {FLOOR} 46 minecraft:polished_blackstone_bricks", f"fill -19 {FLOOR} 15 19 {FLOOR} 45 minecraft:deepslate_tiles",
           f"fill -2 {FLOOR} 10 2 {FLOOR} 14 minecraft:polished_andesite",
           label(0.5, Y + 3.6, 14.5, "Armes : prends-les dans les tonneaux", "gold", 1.6)]
    for x in (-20, 20):
        for z in (14, 30, 46):
            out += [f"fill {x} {Y} {z} {x} {Y + 3} {z} minecraft:stripped_mangrove_log", f"setblock {x} {Y + 4} {z} minecraft:lantern"]
    fill = []
    for r, (rank, colour) in enumerate(COLOURS.items()):
        z = 22 + 4 * r
        out.append(f"fill -18 {FLOOR} {z} 18 {FLOOR} {z} minecraft:dark_prismarine")
        for k, (kind, name) in enumerate(KINDS.items()):
            x, weapon = -16 + 4 * k, f"ctdmod:{rank}_{kind}"
            out.append(f"setblock {x} {Y} {z} minecraft:barrel[facing=up]")
            fill.append(f"data modify block {x} {Y} {z} Items set value " + items([(0, weapon, 1, "")] + [
                (2 + i, weapon, 1, f',components:{{"ctdmod:forge_element":"{element}"}}') for i, element in enumerate(ELEMENTS)]))
            out.append(f"summon minecraft:item_display {x}.5 {Y + 2.2} {z}.5 {{Tags:[\"ctd_yard\"],Rotation:[180f,0f],item_display:\"fixed\","
                       "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.7f,1.7f,1.7f]},"
                       f"item:{{id:\"{weapon}\",count:1}}}}")
            out.append(label(x + 0.5, Y + 0.35, z - 0.02, f"{name} {RANKS[r]}", colour, 0.55))
    return out, fill


def target(x, z, health, name=None, tags=(), still=True):
    tag = ",".join(f'"{t}"' for t in ("ctd_target", *tags))
    shown = f",CustomName:'{text(name, 'yellow')}',CustomNameVisible:1b" if name else ""
    return (f"summon minecraft:husk {x}.5 {Y} {z}.5 {{Tags:[{tag}],NoAI:{int(still)}b,PersistenceRequired:1b,Silent:1b,IsBaby:0b,Rotation:[180f,0f],"
            f"DeathLootTable:\"minecraft:empty\",attributes:[{{id:\"minecraft:generic.max_health\",base:{health}}}],Health:{health}f{shown}}}")


LINE = 49


def shooting_range():
    out = [f"fill -20 {FLOOR} 47 20 {FLOOR} 95 minecraft:polished_blackstone_bricks", f"fill -19 {FLOOR} 48 19 {FLOOR} 94 minecraft:smooth_stone",
           f"fill -20 {Y} 95 20 {Y + 4} 95 minecraft:polished_blackstone_bricks"]
    for distance in (5, 10, 20, 30, 40):
        out += [f"fill -19 {FLOOR} {LINE + distance} 19 {FLOOR} {LINE + distance} minecraft:dark_prismarine",
                label(17.5, Y + 1.2, LINE + distance + 0.5, f"{distance} blocs", "aqua", 1.6)]
    for low in (-18, 8):
        out += [f"fill {low} {Y} {LINE} {low + 10} {Y + 2} {LINE} minecraft:polished_blackstone_bricks",
                f"fill {low} {Y + 3} {LINE} {low + 10} {Y + 3} {LINE} minecraft:dark_prismarine"]
    walls = [(-17, "function ctd_yard:targets/one", "Cible seule", "1000 PV,", "affichés"),
             (-15, "function ctd_yard:targets/group", "Groupe", "12 cibles", "de près"),
             (-13, "function ctd_yard:targets/far", "Loin", "10, 20, 30", "et 40 blocs"),
             (-11, "function ctd_yard:targets/fighters", "Ennemis", "qui attaquent", "(en survie)"),
             (-9, "function ctd_yard:targets/clear", "Tout enlever"),
             (9, "execute as @p run cultivation add_qi 50", "+50 Qi"),
             (11, "function ctd_yard:heal", "Soin complet"),
             (13, "gamemode creative @p", "Créatif", "Pouvoirs", "presque sans", "attente"),
             (15, "gamemode survival @p", "Survie", "Vraie attente", "des pouvoirs"),
             (17, "function ctd_yard:refill", "Remplir", "les tonneaux", "et les coffres")]
    for x, command, *lines in walls:
        out += button(x, LINE, "north", command, *lines)
    return out


def main(world):
    pack = Path(world) / "datapacks/ctd_yard"
    place, chests = workshop_chests()
    for hearth, trough in ((-24, -20), (-2, 3), (20, 24)):                     # a fire under each hearth, and its trough past the anvil
        place += [f"execute if block {hearth} {Y} 0 ctdmod:forge_hearth run setblock {hearth} {FLOOR} 0 minecraft:campfire",
                  f"execute if block {trough} {Y} 0 minecraft:air run setblock {trough} {Y} 0 ctdmod:quenching_trough[facing=south]"]
    show, barrels = gallery()
    clear = "kill @e[tag=ctd_target]"
    functions = {
        "build": ["forceload add -32 -16 32 96", "schedule function ctd_yard:build_now 3s"],          # its entities must be loaded to be replaced
        "build_now": ["kill @e[tag=ctd_yard]", clear, *place, *show, *shooting_range(), "function ctd_yard:refill", "function ctd_yard:targets/one",
                      "forceload remove -32 -16 32 96"],
        "refill": chests + barrels,
        "heal": ["effect give @p minecraft:instant_health 1 9 true", "effect give @p minecraft:saturation 1 9 true", "effect clear @p minecraft:poison"],
        "targets/one": [clear, target(0, LINE + 5, 1000, "1000 PV", ("ctd_dummy",))],
        "targets/group": [clear] + [target(x, z, 100) for x, z in ((0, 54), (-2, 55), (2, 55), (-4, 57), (0, 57), (4, 57), (-2, 59), (2, 59), (-5, 60), (0, 61), (5, 60), (0, 64))],
        "targets/far": [clear] + [target(x, LINE + d, 100, f"{d} blocs") for x, d in ((-3, 10), (3, 20), (-3, 30), (3, 40))],
        "targets/fighters": [clear] + [target(x, z, 60, still=False) for x, z in ((-6, 66), (-2, 68), (2, 68), (6, 66), (0, 71))],
        "targets/clear": [clear],
        "health": ["execute store result storage ctd_yard:dummy health int 1 run data get entity @s Health", "function ctd_yard:show_health with storage ctd_yard:dummy"],
        "show_health": ["$data modify entity @s CustomName set value '{\"text\":\"$(health) PV\",\"color\":\"yellow\"}'"],
        "tick": ["execute as @e[type=minecraft:husk,tag=ctd_dummy,limit=1,nbt={HurtTime:9s}] run function ctd_yard:health"],
    }
    for name, lines in functions.items():
        file = pack / f"data/ctd_yard/function/{name}.mcfunction"
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text("\n".join(lines) + "\n", "utf8")
    (pack / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": "Weapon yard of the test world"}}), "utf8")
    tags = pack / "data/minecraft/tags/function"
    tags.mkdir(parents=True, exist_ok=True)
    (tags / "tick.json").write_text(json.dumps({"values": ["ctd_yard:tick"]}), "utf8")
    print({name: len(lines) for name, lines in functions.items()})


if __name__ == "__main__":
    main(sys.argv[1])
