"""
Writes what the heads of the sects are worth, from the files of the game: docs/specs/leaders-balance.md.

    python tools/balance/leaders.py [blocks.json]

Run it again after any change: no number is written here but the names. With a path, the same content is also given as blocks, for another document.
"""
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../..")
DATA = f"{ROOT}/src/main/resources/data/ctdmod/ctdmod"
JAVA = f"{ROOT}/src/main/java/net/ctd/ctdmod"
OUT = f"{ROOT}/docs/specs/leaders-balance.md"
TICKS = 20
CAP = 1024                                                 # the game gives no one more life than that
PLAYER = 20
WARDS = {"weapon": "Arme (garde ou parade)", "guard": "Garde : moitié", "dodge": "Esquive seulement"}


def read(path):
    with open(path, encoding="utf8") as file:
        return file.read()


def load(path):
    return json.loads(read(f"{DATA}/{path}.json"))


NAMES = json.loads(read(f"{ROOT}/src/main/resources/assets/ctdmod/lang/fr_fr.json"))


def constant(path, name):
    return float(re.search(rf"\b{name} = ([\d.]+)", read(f"{JAVA}/{path}.java"))[1])


def enum(path, name):
    return [part.strip().rstrip("f") for part in re.search(rf"\b{name}\(([^)]*)\)", read(f"{JAVA}/{path}.java"))[1].split(",")]


def number(value):
    return f"{value:.1f}".rstrip("0").rstrip(".").replace(".", ",") if value % 1 else str(int(value))


def seconds(ticks):
    return number(round(ticks / TICKS, 1)) + " s"


def percent(share):
    return f"{number(round(share * 100, 1))} %"


# ------------------------------------------------------------------ what a player takes

def armoured(damage, armour, toughness):
    """What the armour of the game lets through."""
    return damage * (1 - min(20, max(armour / 5, armour - damage / (2 + toughness / 4))) / 25)


OUTFIT = load("outfit/mont_hua_master")
REFINED = constant("pouvoir/Pouvoirs", "DEGATS_SUBIS")


def taken(damage):
    """Without armour, then in the outfit of a master, for someone whose body is refined."""
    bare = damage * REFINED
    return number(round(bare, 1)), number(round(armoured(bare, sum(OUTFIT["protection"].values()), OUTFIT["toughness"] * len(OUTFIT["protection"])), 1))


# ------------------------------------------------------------------ the arts

def shapes(shape):
    return [one for step in shape["steps"] for one in shapes(step["shape"])] if shape["kind"] == "chain" else [shape]


def reaches(shape):
    """What it sends, in a few words: how many times, and how strong the last one is."""
    kind, count = shape["kind"], shape.get("count", 1)
    if kind in ("cage", "field", "closing", "bell"):
        return f"{ {'cage': 'Mur', 'field': 'Zone', 'closing': 'Bord', 'bell': 'Renvoi'}[kind]} : toutes les {seconds(shape['again'])}"
    if kind == "palms":
        return f"{shape['rows']} rangées"
    if kind == "grate":
        return f"{shape['rows']} fois {count} rayons"
    if kind == "wheel":
        return f"{shape['blades']} lames qui tournent"
    text = f"{count}, une seule touche" if shape.get("once") else str(count)
    return text + (f", le dernier ×{number(shape['finale'])}" if shape.get("finale", 1) != 1 else "")


def row(name, phase, art):
    damage = art["damage"] * art["against_players"]
    return [name, phase, number(art["damage"]), *taken(damage), number(art["posture"]), " + ".join(reaches(one) for one in shapes(art["shape"])), WARDS[art["ward"]]]


LOOKS = {"low_blades": "Épreuve : lames basses", "petal_noose": "Épreuve : nœud de pétales", "crossed_rays": "Épreuve : rayons croisés", "closing_petals": "Terrain : pétales qui se referment",
         "cutting_petals": "Terrain : pétales tranchants", "eyes_in_the_dark": "Épreuve : yeux dans le noir", "split_mountain": "Épreuve : sol fendu en étoile", "falling_bamboo": "Terrain : bambous qui tombent",
         "wall_of_hands": "Épreuve : murs de mains", "rising_hand": "Terrain : mains du sol", "petal_burst": "Changement de phase", "tiger_roar": "Changement de phase", "opening_hands": "Changement de phase"}


def attacks(leader):
    rows, seen = [], {}
    for i, phase in enumerate(leader["phases"], 1):
        rows += [row(NAMES[f"skill.{art.replace(':', '.')}"], str(i), load(f"skill/{art.split(':')[1]}")["effect"]) for art in phase["arts"]]
    for i, phase in enumerate(leader["phases"], 1):
        for art in [wave["art"] for wave in phase.get("trial", {}).get("waves", [])] + [ground["art"] for ground in phase.get("grounds", [])]:
            one = row(LOOKS[art["look"]], str(i), art)
            key = (one[0], one[2], one[5])
            if key not in seen:
                seen[key] = one
                rows.append(one)
            else:
                if str(i) not in seen[key][1]:
                    seen[key][1] += f", {i}"
                if one[6] not in seen[key][6]:
                    seen[key][6] += f" ou {one[6]}"
    final = leader["ultimate"]
    rows.append(row("Ultime : " + NAMES[f"skill.{final['art'].replace(':', '.')}"], "3", load(f"skill/{final['art'].split(':')[1]}")["effect"]))
    rows.append(row(LOOKS[leader["turn"]["look"]], "2, 3", leader["turn"]))
    return rows


# ------------------------------------------------------------------ their weapon

def called(sect):
    """Its name alone: the game has it after "of"."""
    name = re.sub(r"^(de la|du|des|de) ", "", NAMES[f"sect.ctdmod.{sect}"])
    return name[0].upper() + name[1:]


def weapon(member):
    rank, kind = member["weapon"]["item"].rsplit("_", 2)[1:]
    master = float(re.search(rf"{rank.upper()} = (\d+)", read(f"{JAVA}/sect/weapon/SectWeapons.java"))[1])
    return round(master * float(enum("forge/weapon/WeaponKind", kind.upper())[1]))


def spread(values):
    low, high = min(values), max(values)
    return number(round(low, 1)) if low == high else f"{number(round(low, 1))} à {number(round(high, 1))}"


def hits(technique):
    """All the blows of a technique that touch by themselves: some only set something loose."""
    boon = technique.get("boon", {})
    own = [technique["blow"], *technique.get("then", []), *(boon[part] for part in ("cut", "last") if part in boon)]
    replies = [hit for part in ("finale", "lesser") if part in boon for hit in hits(boon[part])]
    return [one for one in own if "sweep" in one and "leap" not in technique and one["posture"] > 1] + technique.get("tremors", []) + replies


def blows(member):
    base, style = weapon(member), load(f"combat_style/{member['style']}")
    kinds = [("Coups de l'enchaînement", style["strikes"]), ("Coup lourd", [style["heavy"]]), ("Riposte", [style["counter"]]),
             ("Technique, chaque coup", hits(style["technique"])), (f"Technique secrète (sous {percent(constant('combat/foe/WanderingCultivator', 'ROUSES'))} de vie), chaque coup", hits(style["secret"])),
             ("Exécution d'un joueur brisé", [{"force": style["execution"]["damage"] * style["heavy"].get("force", 1), "posture": 0}])]
    rows = []
    for name, strikes in kinds:
        hurts = [base * one.get("force", 1) for one in strikes]
        bare, dressed = zip(*(taken(hurt) for hurt in hurts))
        value = lambda texts: [float(text.replace(",", ".")) for text in texts]
        rows.append([name, spread(hurts), spread(value(bare)), spread(value(dressed)), spread([one["posture"] for one in strikes])])
    return rows


# ------------------------------------------------------------------ the document

SECTS = [sect for sect in ("mont_hua", "peng", "shaolin", "yang", "wudang", "tang", "taoistes", "namgung", "dongying", "demon_celeste") if "leader" in load(f"sect/{sect}")["members"]]
MEMBERS = {sect: load(f"sect/{sect}")["members"]["leader"] for sect in SECTS}
SKILL = enum("combat/foe/DuelSkill", "MASTER")


def life(leader, players):
    vigor = leader["vigor"]
    full = vigor["health"] * (1 + vigor["each_player_more"] * (players - 1))
    return number(full) if full <= CAP else f"{CAP} (au lieu de {number(full)})"


def toughness():
    lines = [["", *(called(sect) for sect in SECTS)]]
    add = lambda name, tell: lines.append([name, *(tell(MEMBERS[sect]["leader"]) for sect in SECTS)])
    for players in (1, 2, 3, 4):
        add(f"Vie, {players} joueur{'s' if players > 1 else ''}", lambda one: life(one, players))
    add("Armure", lambda one: "0")
    add("Posture", lambda one: number(constant("combat/Posture", "MAX")))
    add("Résistance au recul", lambda one: percent(one["vigor"]["steady"]))
    add("Dégâts de son arme", lambda one: str(weapon(next(member for member in MEMBERS.values() if member["leader"] is one))))
    return lines


def phases(leader):
    lines = [["Phase", "Vie", "Coups par enchaînement", "Pause entre deux", "Entre deux arts", "Apparaît dans le dos"]]
    ends = [phase["from"] for phase in leader["phases"][1:]] + [0]
    for i, (phase, end) in enumerate(zip(leader["phases"], ends), 1):
        flow = phase["flow"]
        lines.append([str(i), f"{percent(phase['from'])} à {percent(end)} ({number(round(leader['vigor']['health'] * (phase['from'] - end), 1))})", spread([len(chain) for chain in flow["chains"]]),
                      f"{number(flow['rest'] / TICKS)} à {number(flow['rest'] / TICKS * 2)} s".replace(".", ","), seconds(phase["rest"]), percent(flow["vanishes"])])
    return lines


def openings(leader):
    lines = [["Moment", "Première fois", "Ensuite", "Durée", "Il reste sans défense"]]
    for i, phase in enumerate(leader["phases"], 1):
        if "trial" in phase:
            trial = phase["trial"]
            lines.append([f"Épreuve, phase {i}", seconds(trial["first"]), "toutes les " + seconds(trial["every"]), seconds(trial["lasts"]), seconds(trial["opens"])])
    final = leader["ultimate"]
    lines.append(["Ultime, phase 3", seconds(final["every"] / 2), "toutes les " + seconds(final["every"]), seconds(final["falls"]), seconds(final["opens"])])
    return lines


def to_kill():
    gains = load("cultivation_gains/default")["gains"]
    more = lambda name, realm: next(gain for gain in gains if gain["attribute"].endswith(name))["realms"][realm - 1]
    lines = [["Royaume", "Vie du joueur", "Bonus de dégâts", *(f"{name} ({power})" for name, power in WEAPONS)]]
    for realm in (1, 4, 6, 9, 12, 14):
        cells = []
        for _, power in WEAPONS:
            lives = [MEMBERS[sect]["leader"]["vigor"]["health"] for sect in SECTS]
            cells.append(spread([-(-one // (power * (1 + more("attack_damage", realm)))) for one in lives]))
        lines.append([str(realm), number(PLAYER + more("max_health", realm)), "+" + percent(more("attack_damage", realm)), *cells])
    return lines


WEAPONS = [(name, int(enum("forge/weapon/WeaponRank", rank)[1])) for name, rank in (("Mortelle", "MORTAL"), ("Terrestre", "EARTHLY"), ("Céleste", "HEAVENLY"), ("Divine", "DIVINE"))]
ARTS = ["Attaque", "Phase", "Dégâts", "Reçus sans armure", "Reçus en tenue de maître", "Posture", "Touches", "Ce qui protège"]


def blocks():
    deflects, guards, dodges = (float(SKILL[i]) for i in (4, 5, 6))
    guard = load(f"combat_style/{MEMBERS[SECTS[0]]['style']}")["guard"]["damage"]
    broken = constant("combat/Fighter", "BROKEN_FOE")
    pressed = MEMBERS[SECTS[0]]["leader"]["phases"][0]["flow"]["answers"]["pressed"]
    out = [("title", "Équilibrage des chefs de secte"),
           ("text", "Tous les chiffres viennent des fichiers du jeu. Ils sont en points de vie : 2 points font un cœur."),
           ("h2", "Résistance"), ("table", toughness()),
           ("list", ["Leur tenue est seulement visuelle : elle ne leur donne aucune armure.",
                     f"Face à un coup, un chef pare {percent(deflects)} du temps, se met en garde {percent(guards)} (il prend alors {percent(guard)} des dégâts) et esquive {percent(dodges)}. Il encaisse donc surtout quand il frappe ou quand il est brisé.",
                     f"Après {pressed} coups reçus d'affilée, il pare le suivant à coup sûr.",
                     f"Posture à zéro : brisé {seconds(broken)}. Une exécution vaut {number(load('combat_style/' + MEMBERS[SECTS[0]]['style'])['execution']['damage'])} coups lourds.",
                     f"Parer un de ses coups lui enlève {number(constant('combat/Defence', 'DEFLECTION'))} de posture, {number(round(constant('combat/Defence', 'DEFLECTION') * constant('combat/Defence', 'RED'), 1))} si le coup est rouge. Le toucher sans garde lui enlève {percent(constant('combat/Defence', 'OPEN'))} de la posture du coup.",
                     f"Rien ne le blesse pendant une épreuve, ni pendant au moins {seconds(MEMBERS[SECTS[0]]['leader']['held'])} à chaque changement de phase.",
                     f"Le jeu plafonne la vie à {CAP}."]),
           ("h2", "Coups nets pour le vaincre, seul"),
           ("text", "Coups de base qui passent, sans parade ni exécution. Une fourchette va du chef le plus fragile au plus solide."), ("table", to_kill()),
           ("h2", "Lire les dégâts"),
           ("list", ["Dégâts : la valeur du fichier. Les arts sont ensuite réduits à 80 % contre un joueur, les coups d'arme non.",
                     f"Reçus : pour un joueur de royaume 2 ou plus, dont le corps réduit déjà les dégâts à {percent(REFINED)}.",
                     f"Tenue de maître : {sum(OUTFIT['protection'].values())} d'armure, sans enchantement.",
                     "Touches : ce que l'attaque envoie. Toutes ne visent pas le même endroit : ce n'est pas le nombre de coups reçus.",
                     f"Une exécution laisse toujours {number(constant('combat/Executions', 'LEFT'))} point de vie au joueur.",
                     "Sous la moitié de sa vie, son arme s'enflamme : la brûlure s'ajoute aux coups et n'est pas comptée ici."])]
    for sect in SECTS:
        member = MEMBERS[sect]
        leader = member["leader"]
        out += [("h2", "Chef : " + called(sect)), ("h3", "Rythme"), ("table", phases(leader)), ("h3", "Épreuves et ultime"), ("table", openings(leader)),
                ("h3", f"Coups d'arme (base {weapon(member)})"), ("table", [["Coup", "Dégâts", *ARTS[3:6]]] + blows(member)), ("h3", "Arts et épreuves"), ("table", [ARTS] + attacks(leader))]
    out += [("h2", "Où changer quoi"), ("table", [["Pour changer", "Fichier", "Champ"],
            ["Vie, vie par joueur, recul", "sect/<secte>.json", "members.leader.leader.vigor"],
            ["Seuils, pauses, enchaînements", "sect/<secte>.json", "phases : from, rest, flow"],
            ["Épreuves, terrain, changement de phase", "sect/<secte>.json", "trial, grounds, turn"],
            ["Fréquence et temps de repos de l'ultime", "sect/<secte>.json", "ultimate : every, opens"],
            ["Dégâts et posture d'un art", "skill/<art>.json", "effect : damage, posture. Change aussi l'art des joueurs et des membres"],
            ["Force des coups d'arme", "combat_style/<arme>/<style>.json", "force, posture. Change aussi le style des joueurs"],
            ["Parade, garde, esquive", "DuelSkill.java", "MASTER. Change aussi tous les maîtres"]])]
    return out


def markdown(content):
    out = []
    for kind, what in content:
        if kind == "table":
            safe = lambda cells: "| " + " | ".join(cell.replace("|", "\\|") for cell in cells) + " |"
            out += [safe(what[0]), "|" + "---|" * len(what[0]), *(safe(cells) for cells in what[1:]), ""]
        elif kind == "list":
            out += [f"- {line}" for line in what] + [""]
        else:
            out += [{"title": "# Spec : ", "h2": "## ", "h3": "### ", "text": ""}[kind] + what, ""]
        if kind == "title":
            out += ["Fichier écrit par `python tools/balance/leaders.py` : ne pas le modifier à la main, relancer l'outil après chaque réglage.", ""]
    return "\n".join(out).replace("<", "&lt;")


if __name__ == "__main__":
    content = blocks()
    with open(OUT, "w", encoding="utf8", newline="\n") as file:
        file.write(markdown(content))
    if len(sys.argv) > 1:
        with open(sys.argv[1], "w", encoding="utf8") as file:
            json.dump(content, file, ensure_ascii=False)
