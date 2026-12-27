"""Monde plat d'exposition : chaque bâtiment, à chaque niveau, avec son numéro, le long d'une avenue.

    python catalogue.py          -> catalogue/ (monde) et liste.md
    python catalogue.py --mesh   -> out_cat (aperçu)
"""
import json, pickle, shutil, struct, sys, zipfile, gzip
import numpy as np
from pathlib import Path
import mesh
from lib import World, is_full, write_nbt
P, PAL = pickle.load(open("pieces.pkl", "rb")); REG = json.loads(Path("regles.json").read_text()); M = REG["modules"]; NS = "catalogue"; Z = 92; AV = 13                                    # Z : demi-largeur du monde, AV : recul des façades
# titre, module, rôle
LISTE = [("Cœur de la secte", [("Grand hall", "hall", "le centre, il fixe la limite de tout le reste"), ("Portail", "portail", "l'entrée de la secte"), ("Place", "place", "la cour de rassemblement"), ("Hall des missions", "missions", "tableau et comptoir des missions"), ("Résidence du maître", "maitre", "la maison du chef"), ("Maison d'ancien", "ancien", "un ancien par maison"), ("Salle des ancêtres", "ancetres", "tablettes et prières")]),
    ("Vie des disciples", [("Dortoir", "dortoir", "huttes, puis maison, puis deux étages"), ("Puits", "puits", "l'eau de la secte"), ("Cuisine", "cuisine", "abri, puis vraie salle"), ("Bains", "bains", "bassin de bain"), ("Entrepôt", "entrepot", "les réserves"), ("Prison", "prison", "deux cellules")]),
    ("Étude et cultivation", [("Bibliothèque", "bibliotheque", "techniques et parchemins"), ("Pavillon de méditation", "meditation", "coussins et encens"), ("Salle des formations", "formations", "table des formations"), ("Pagode d'épreuves", "pagode", "cinq étages")]),
    ("Métiers", [("Forge", "forge", "foyer, enclume, trempe"), ("Salle d'alchimie", "alchimie", "chaudron, herbes, pilules"), ("Jardin d'herbes", "jardin", "herbes pour l'alchimie")]),
    ("Combat et défense", [("Terrain d'entraînement", "entrainement", "mannequins et épées"), ("Arène de duel", "arene", "gradins et mâts"), ("Caserne", "caserne", "les gardes"), ("Tour de guet", "tour", "bois, puis pierre")]),
    ("Décor de secte", [("Prunier", "prunier", "grandit avec la secte, pour le Mont Hua"), ("Bassin de lotus", "bassin", "remplace le prunier chez le Lotus d'Eau")]),
    ("Ville", [("Petite maison", "maison_a", "une famille"), ("Maison", "maison_b", "plus longue, avec cheminée"), ("Maison d'artisan", "maison_c", "carrée, avec cheminée"), ("Champs", "ferme", "blé, carottes, pommes de terre"), ("Marché", "marche", "trois étals"), ("Auberge", "auberge", "salle en bas, chambres en haut"), ("Puits de la ville", "puits_ville", "le même que celui de la secte, en bois du biome"), ("Écurie", "ecurie", "quatre boxes")]),
    ("Murailles", [("Palissade", "mur:1", "premier mur, en bois"), ("Mur blanc", "mur:2", "mur final de la secte"), ("Rempart", "mur:3", "mur final de la ville, avec chemin de ronde, angle et tour"), ("Porte de la ville", "porte_ville", "bois, puis pierre avec étage")])]
VILLE = {"stripped_mangrove_log": "stripped_oak_log", "stripped_spruce": "stripped_oak", "spruce": "oak", "mangrove": "oak"}


def ren(n, bl):
    for a, b in bl.items():
        if n.startswith(a): return b + n[len(a):]
    return n


stands = []; num = 0; sides = {1: 14, -1: 14}; cats = []                    # côté 1 : sud, côté -1 : nord
for cat, L in LISTE:
    x0 = max(sides.values()) + 4; sides = {1: x0, -1: x0}; cats.append((cat, x0))
    for titre, nom, role in L:
        num += 1; mur = nom.startswith("mur:"); niv = 1 if mur else len(P[nom]["lv"]) // 4; k = min(sides, key=lambda q: (sides[q], -q)); x = sides[k]
        a, b, c, d = (0, 40 if nom[-1] == "3" else 26, -5, 5) if mur else P[nom]["ext"]; larg = b - a + (9 if mur else 15); first = x
        for i in range(niv): stands.append(dict(n=num, titre=titre, nom=nom, role=role, niv=i + 1, tot=niv, x=x + larg // 2, k=k, front=c if not mur else -5, larg=larg, cat=cat)); x += larg
        sides[k] = x + 5
LONG = max(sides.values()) + 12; LONG += -LONG % 16; w = World(0, -4, -Z, LONG, 90, Z); w.fill(0, -4, -Z, LONG, -4, Z, "bedrock"); w.fill(0, -3, -Z, LONG, -1, Z, "dirt"); w.fill(0, 0, -Z, LONG, 0, Z, "grass_block", snowy="false"); nu = w.a.copy()
rng = np.random.default_rng(3)
for x in range(2, LONG - 2):
    for z in range(-5, 6): w.put(x, 0, z, "polished_andesite" if abs(z) == 5 or x % 8 == 0 else "smooth_stone" if rng.random() > .3 else "stone_bricks")
IDS = {}
def pose(nom, l, t, x, z, bl=None):
    key = "v" if bl else "s"
    if key not in IDS: IDS[key] = np.array([0] + [w.id(ren(q[0], bl or {}), q[1]) for q in PAL[1:]], np.uint16)
    p, v = P[nom]["lv"][l, t]; q = p + np.array([x, 4, z + Z]); m = ((q >= 0) & (q < np.array(w.a.shape))).all(1); w.a[tuple(q[m].T)] = IDS[key][v[m]]
for s in stands:
    t = 0 if s["k"] == 1 else 2; z = s["k"] * (AV - s["front"]); s["z"] = z; bl = VILLE if s["nom"] in M and M[s["nom"]]["zone"] == "ville" and s["nom"] != "porte_ville" or s["nom"] == "puits_ville" else None
    if s["nom"].startswith("mur:"):
        j = s["nom"][-1]; n = 4 if j == "3" else 3; x0 = s["x"] - n * 4
        for i in range(n): pose(f"mur_{j}", 0, t, x0 + 4 + i * 8, z)
        for i in range(n + 1): pose(f"pilier_{j}" if j != "3" or i in (1, 3) else "tour_3" if i == 0 else "angle_3" if i == 4 else "pilier_3", 0, t, x0 + i * 8, z)
    else: pose(s["nom"], s["niv"] - 1, t, s["x"], z, bl)
    for q in range(6, AV + 1): w.put(s["x"], 0, s["k"] * q, "polished_andesite") if w.get(s["x"], 1, s["k"] * q) is None and (s["nom"].startswith("mur:") or q < AV) else None
g = w.id("grass_block", [("snowy", "false")]); full = np.array([bool(q) and is_full(q[0], dict(q[1])) for q in w.palette]); m = (w.a[:, :-1] == g) & full[w.a[:, 1:]]; w.a[:, :-1][m] = w.id("dirt"); w.connect()

if "--mesh" in sys.argv: w.o = (0, 0, 0); mesh.build(w, "out_cat"); json.dump([(s["n"], s["titre"], s["niv"], s["x"], s["z"] + Z, s["k"], s["larg"]) for s in stands], open("stands.json", "w")); sys.exit()
# --- paquet de données
D = Path("catalogue"); shutil.rmtree(D, ignore_errors=True); pk = D / "pack"; f = pk / f"data/{NS}/function"; st = pk / f"data/{NS}/structure"; f.mkdir(parents=True); st.mkdir(parents=True); full = w.a.copy(); full[nu == w.a] = 0
AIRID = len(w.palette); PL = list(w.palette) + [("air", ())]; vide = (w.a == 0) & (nu != 0)
HANG = ("lantern", "chain", "ladder", "short_grass", "fern", "pink_petals", "_carpet", "_door", "_bed", "_button", "bell", "carrots", "potatoes", "beetroots", "wheat", "ink_scroll", "cushion", "lily_pad", "campfire"); hang = np.isin(w.a, [i for i, q in enumerate(w.palette) if q and (q[0].endswith(HANG) or q[0] == "water")])
steps = []
for pas, sel in enumerate((np.where(hang, 0, full) + np.where(vide, AIRID, 0), np.where(hang, full, 0))):
    for i in range(0, w.a.shape[0], 48):
        s_ = ""
        for k in range(0, 2 * Z + 1, 48):
            for j in range(1, w.a.shape[1], 48):
                c = sel[i:i + 48, j:j + 48, k:k + 48].astype(np.uint16)
                if c.any(): n = f"p{pas}_{i // 48}_{j // 48}_{k // 48}"; write_nbt(st / f"{n}.nbt", c, PL); s_ += f"place template {NS}:{n} {i} {j - 4 - 61} {k - Z}\n"
        if s_: steps.append(s_)
esc = lambda s: json.dumps(s, ensure_ascii=False).replace("\\", "\\\\").replace("'", "\\'")
txt = ""
for s in stands:
    lab = {"text": "", "extra": [{"text": f"N°{s['n']}", "color": "gold", "bold": True}, {"text": f"\n{s['titre']}", "color": "white"}] + ([{"text": f"\nniveau {s['niv']} sur {s['tot']}", "color": "aqua"}] if s["tot"] > 1 else [])}
    txt += f"summon text_display {s['x']}.5 -57.2 {s['k'] * 7}.5 {{Tags:[\"{NS}\"],billboard:\"vertical\",alignment:\"center\",background:-1442840576,transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f]}},text:'{esc(lab)}'}}\n"
for c, x in cats: txt += f"summon text_display {x}.5 -54 0.5 {{Tags:[\"{NS}\"],billboard:\"vertical\",alignment:\"center\",background:-1442840576,transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[3f,3f,3f]}},text:'{esc(dict(text=c, color='light_purple', bold=True))}'}}\n"
ecrit = lambda n, s: (f / f"{n}.mcfunction").write_text(s, encoding="utf-8"); zones = [(x, min(LONG, x + 159)) for x in range(0, LONG + 1, 160)]; say = lambda s, c="yellow": "tellraw @a " + json.dumps(dict(text=s, color=c), ensure_ascii=False) + "\n"
ecrit("debut", f"execute if data storage {NS}:s {{v3:1b}} run return 0\nschedule function {NS}:poser 60t\n")
ecrit("poser", "# Pose toute l'exposition. À relancer pour remettre les bâtiments à neuf.\n" + say("L'exposition arrive, moins d'une minute.") + "".join(f"forceload add {a} {-Z} {b} {Z}\n" for a, b in zones) + f"schedule function {NS}:attendre 40t\n")
ecrit("attendre", f"schedule function {NS}:attendre 20t\n" + "".join(f"execute unless loaded {x} -60 {z} run return 0\n" for x in [*range(0, LONG, 16), LONG] for z in range(-Z, Z + 1, 16)) + f"function {NS}:suite\n")
ecrit("suite", f"schedule clear {NS}:attendre\n" + "".join(f"schedule function {NS}:e{i} {2 + 5 * i}t\n" for i in range(len(steps) + 1)))
for i, s in enumerate(steps): ecrit(f"e{i}", s)
ecrit(f"e{len(steps)}", f"kill @e[type=text_display,tag={NS}]\nkill @e[type=item]\n" + txt + "".join(f"forceload remove {a} {-Z} {b} {Z}\n" for a, b in zones) + f"data modify storage {NS}:s v3 set value 1b\n" + say("Exposition prête. Donne-moi le numéro de chaque bâtiment à corriger.", "green"))
for n in range(1, num + 1): s = next(q for q in stands if q["n"] == n); ecrit(f"n{n}", f"tp @s {s['x']}.5 -60 {-s['k'] * 1}.5 {0 if s['k'] == 1 else 180} -10\n")
(pk / "data/minecraft/tags/function").mkdir(parents=True); (pk / "data/minecraft/tags/function/load.json").write_text(json.dumps({"values": [f"{NS}:debut"]})); (pk / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": "Exposition des batiments de secte"}}))
with zipfile.ZipFile(D / "catalogue_batiments.zip", "w", zipfile.ZIP_DEFLATED) as z:
    for q in sorted(pk.rglob("*")): q.is_file() and z.write(q, q.relative_to(pk))
md = "# Liste des bâtiments\n\nDans le monde « Catalogue des bâtiments », `/function catalogue:n12` t'emmène devant le numéro 12.\n"
for c, _ in cats:
    md += f"\n## {c}\n\n| N° | Bâtiment | Niveaux | Rôle |\n|---|---|---|---|\n"
    for n in sorted({s["n"] for s in stands if s["cat"] == c}): s = next(q for q in stands if q["n"] == n); md += f"| {n} | {s['titre']} | {s['tot']} | {s['role']} |\n"
Path("liste.md").write_text(md, encoding="utf-8"); print("types", num, "exemplaires", len(stands), "longueur", LONG, "pas", len(steps), "commande la plus longue", max(len(l) for p in f.glob("*") for l in p.read_text().splitlines()))
