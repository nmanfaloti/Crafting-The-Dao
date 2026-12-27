if "--etats" in sys.argv:
    import pickle; pickle.dump((ETATS, w.palette, w.o, CIBLES, ETG, VOLEES, H, kindof, P), open("etats.pkl", "wb"), 4); print("chantiers", len(CH), "changements par étape", [int((a != b).sum()) for a, b in zip(ETATS, ETATS[1:])])


# --- Paquet de données : la ruine d'abord, puis un petit bout de chantier à la fois
AIR = len(w.palette); PAL = list(w.palette) + [("air", ())]; TICKS = 20 * 24000                   # 20 jours de jeu par étape
NAMES = [p[0] if p else "" for p in PAL]; isin = lambda ids: np.isin(np.arange(len(PAL) + 40), ids)
POSE = ("lantern", "chain", "ladder", "short_grass", "fern", "pink_petals", "azure_bluet", "oxeye_daisy", "allium", "_carpet", "_door", "_bed", "_button", "campfire", "bell", "vine", "carrots", "potatoes", "beetroots", "ink_scroll", "cushion", "torch", "_pressure_plate", "lily_pad")
HANG = isin([i for i, n in enumerate(NAMES) if n.endswith(POSE) or n in ("water", "lava")])
BOX = isin([i for i, n in enumerate(NAMES) if n in ("chest", "barrel", "furnace", "smoker", "blast_furnace", "brewing_stand", "chiseled_bookshelf", "lectern", "decorated_pot") or n.startswith("ctdmod:")])
FULLP = np.array([bool(p) and p[0] != "air" and is_full(p[0], dict(p[1])) for p in PAL] + [False] * 40)
SC = {}; MID = {}; VUES = sys.argv[sys.argv.index("--vues") + 1].split(",") if "--vues" in sys.argv else []


def scaf(d, bottom):
    k = ("scaffolding", (("bottom", bottom), ("distance", str(d)), ("waterlogged", "false")))
    if k not in SC: SC[k] = len(PAL); PAL.append(k)
    return SC[k]


def echafaudage(c, cur, nxt, busy):
    """Poteaux autour de la parcelle et planches tous les 5 blocs, seulement là où il n'y a rien avant ni après."""
    x0, x1, z0, z1 = c["box"]; new = c["cells"][nxt[tuple(c["cells"].T)] > 0]; free = (cur == 0) & (nxt == 0) & ~busy
    inb = new[(new[:, 0] >= x0 + X) & (new[:, 0] <= x1 + X) & (new[:, 2] >= z0 - Z0) & (new[:, 2] <= z1 - Z0)]
    if len(inb) < 40: return {}
    top = min(int(np.percentile(inb[:, 1], 97)) + 1, int(inb[:, 1].min()) + 40); out = {}
    ring = [(x, z0) for x in range(x0, x1 + 1)] + [(x1, z) for z in range(z0 + 1, z1 + 1)] + [(x, z1) for x in range(x1 - 1, x0 - 1, -1)] + [(x0, z) for z in range(z1 - 1, z0, -1)]
    cols = {}
    for i, (x, z) in enumerate(ring):
        if i % 4: continue
        a, b = x + X, z - Z0; g = next((y for y in range(top, 0, -1) if cur[a, y, b]), 0)
        if g >= top - 2 or not FULLP[cur[a, g, b]]: continue
        h = g + 1
        while h <= top and free[a, h, b]: h += 1
        if h - g < 4: continue
        cols[i] = (g + 1, h - 1)
        for y in range(g + 1, h): out[a, y, b] = scaf(0, "false")
    for i in cols:
        j = i + 4 if i + 4 < len(ring) else 0
        if j not in cols or (j == 0 and len(ring) - i != 4): continue
        for y in range(top, max(cols[i][0], cols[j][0]) + 1, -5):
            cells = [(ring[(i + q) % len(ring)][0] + X, y, ring[(i + q) % len(ring)][1] - Z0) for q in (1, 2, 3)]
            if y <= min(cols[i][1], cols[j][1]) and all(free[p] for p in cells):
                for p, d in zip(cells, (1, 2, 1)): out[p] = scaf(d, "true")
    return out


def exporte(NS="mont_hua_v1", out=Path("datapack")):
    from lib import write_nbt
    shutil.rmtree(out, ignore_errors=True); st = out / f"data/{NS}/structure"; f = out / f"data/{NS}/function"
    for d in ("pas", "bloc", "etape", "zone"): (f / d).mkdir(parents=True)
    st.mkdir(parents=True); dz = 2 - Z0; t = lambda n: f"~{n or ''}"; ecrit = lambda n, s: (f / f"{n}.mcfunction").write_text(s, encoding="utf-8")
    rel = lambda i, j, k: (i - X, j - 1, k + Z0 + dz)                    # indice du tableau -> décalage depuis l'entrée
    # Coffre de dons : premier endroit libre à toutes les étapes, à droite de l'entrée
    dx, dk = next((x, z) for z in range(-12, 4) for x in (5, 6, 7, 8, 9) if all(E_[x + X, 1:4, z - Z0].max() == 0 and FULLP[E_[x + X, 0, z - Z0]] for E_ in ETATS)); don = " ".join(map(t, rel(dx + X, 1, dk - Z0)))
    # Base
    e0 = ETATS[0].copy(); e0[:, 0, :] = 0; h = HANG[e0]; full = w.a
    w.a = np.where(h, 0, e0); parts = w.save(st, NS, "ruine"); w.a = np.where(h, e0, 0); small = w.save(st, NS, "accroche"); w.a = full; small.sort(key=lambda p: -p[1][1])
    line = lambda n, x, y, z: f"place template {n} {t(x)} {t(y - 1)} {t(z + dz)}\n"
    base = [line(n, *p) for n, p in parts] + ["".join(line(n, *p) for n, p in small[i:i + 6]) for i in range(0, len(small), 6)]
    # Chantiers
    cur = ETATS[0].copy(); pas, couts, fins = [], [], []; ident = 0

    def ajoute(cells, vals, **k):
        """Un pas de chantier : quelques modèles de 48 blocs au plus, posés d'un coup."""
        nonlocal ident
        cells = np.asarray(cells); vals = np.asarray(vals); lo, hi = cells.min(0), cells.max(0); mod = []
        for key in {tuple(q) for q in ((cells - lo) // 48).tolist()}:
            m = ((cells - lo) // 48 == key).all(1); c = cells[m]; l = c.min(0); a = np.zeros(c.max(0) - l + 1, np.uint16); a[tuple((c - l).T)] = np.where(vals[m] == 0, AIR, vals[m])
            write_nbt(st / f"c{ident}.nbt", a, PAL); mod.append((f"{NS}:c{ident}", rel(*(int(v) for v in l)))); ident += 1
        pas.append(dict(mod=mod, lo=rel(*map(int, lo)), hi=rel(*map(int, hi)), **k)); cur[tuple(cells.T)] = vals
        if str(len(pas)) in VUES: MID[str(len(pas))] = cur.copy()

    for e in range(1, 5):
        nxt = ETATS[e]; n0 = len(pas); todo = sorted([c for c in CH if c["etape"] == e and len(c["cells"])], key=lambda c: c["rang"])
        for num, c in enumerate(todo):
            cells = c["cells"].astype(int); val = nxt[tuple(cells.T)]; old = cur[tuple(cells.T)]; busy = np.zeros(cur.shape, bool); busy[tuple(cells.T)] = True
            sc = echafaudage(c, cur, nxt, busy) if c["box"] else {}
            info = dict(titre=c["titre"], num=num + 1, tot=len(todo)); deb = len(pas)
            for q in (BOX[old], HANG[old] & ~BOX[old]):                  # d'abord les coffres (leur contenu est gardé), puis ce qui est accroché
                if q.any() and not (np.ptp(cells[q], 0) >= 48).any(): ajoute(cells[q], np.zeros(q.sum(), int), garde=bool(BOX[old][q].any()), **info)
            if sc: ajoute(list(sc), list(sc.values()), **info)
            hv = HANG[val]; ext = np.ptp(cells, 0)
            groups = (cells[:, 1] - cells[:, 1].min()) // (4 if ext[1] > 14 else 3) if max(ext[0], ext[2]) < 48 else (cells[:, 0] // 48) * 100 + cells[:, 2] // 48
            large = max(ext[0], ext[2]) >= 48
            for g in np.unique(groups):
                m = (groups == g) & ~hv
                if m.any(): ajoute(cells[m], val[m], **info)
                if large and ((groups == g) & hv).any(): m = (groups == g) & hv; ajoute(cells[m], val[m], **info)
            if hv.any() and not large: ajoute(cells[hv], val[hv], **info)
            if sc: ajoute(list(sc), [0] * len(sc), **info)
            pas[deb]["debut"] = True; pas[-1]["fin"] = True
        assert (cur == nxt).all(), f"étape {e} : {int((cur != nxt).sum())} blocs différents"
        pas[-1]["etape"] = e; fins.append(len(pas)); couts.append(TICKS // (len(pas) - n0))
    NOMS = ["les ruines", "le campement", "la petite secte", "la secte", "la grande secte"]; S = "ctd_hua"; O = "@a[distance=..400]"
    msg = lambda s, col="gold": json.dumps([{"text": "[Mont Hua] ", "color": "light_purple"}, {"text": s, "color": col}], ensure_ascii=False)
    for i, p in enumerate(pas):
        (x0, y0, z0), (x1, y1, z1) = p["lo"], p["hi"]; zone = f"{t(x0)} {t(z0)} {t(x1)} {t(z1)}"; vol = f"dx={x1 - x0 + 2},dy={y1 - y0 + 3},dz={z1 - z0 + 2}"; at = f"positioned {t(x0 - 1)} {t(y0 - 1)} {t(z0 - 1)}"
        ch = "".join(f" if loaded {t(x)} ~ {t(z)}" for x in sorted({*range(x0, x1, 16), x1}) for z in sorted({*range(z0, z1, 16), z1}))
        ecrit(f"pas/{i}", f"forceload add {zone}\nexecute{ch} run function {NS}:bloc/{i}\n")
        s = ""
        if p.get("debut"): s += f"tellraw {O} {msg('Chantier ' + str(p['num']) + '/' + str(p['tot']) + ' : ' + p['titre'] + '.')}\n"
        s += "".join(f"place template {n} {t(a)} {t(b)} {t(c)}\n" for n, (a, b, c) in p["mod"])
        if not p.get("garde"): s += f"execute {at} as @e[type=item,{vol},nbt={{Age:0s}},tag=!garde] if items entity @s contents #{NS}:pose run kill @s\n"
        s += f"execute {at} as @e[type=item,{vol},nbt={{Age:0s}}] run function {NS}:garde\n"
        s += f"execute {at} as @a[{vol},gamemode=!spectator] at @s run function {NS}:sortir\n"
        s += f"playsound {'minecraft:block.wood.place' if i % 2 else 'minecraft:block.stone.place'} block @a {t((x0 + x1) // 2)} {t(y0)} {t((z0 + z1) // 2)} 2 0.8\n"
        s += f"forceload remove {zone}\nscoreboard players add #pas {S} 1\nexecute if score #rapide {S} matches 0 run scoreboard players operation #pts {S} -= #cout {S}\n"
        if "etape" in p: s += f"function {NS}:etape/fin_{p['etape']}\n"
        ecrit(f"bloc/{i}", s)
    for e in range(1, 5):
        ecrit(f"etape/fin_{e}", f"scoreboard players set #etape {S} {e}\nscoreboard players set #rapide {S} 0\nscoreboard players set #pts {S} 0\n" + (f"scoreboard players set #cout {S} {couts[e]}\n" if e < 4 else "")
              + f"tellraw @a {msg('Étape ' + str(e) + ' terminée : ' + NOMS[e] + '.', 'yellow')}\nplaysound minecraft:ui.toast.challenge_complete master {O} ~ ~ ~ 1 1\n")
    total = len(pas)
    ecrit("garde", "# Ce qu'un joueur avait rangé dans un coffre déplacé ne disparaît jamais tout seul.\ntag @s add garde\ndata merge entity @s {Age:-32768s,Invulnerable:1b}\n")
    ecrit("sortir", f"# Remonte un joueur pris dans un mur tout neuf.\nexecute if block ~ ~ ~ #{NS}:libre if block ~ ~1 ~ #{NS}:libre run return 0\ntp @s ~ ~1 ~\nexecute at @s if entity @s[y=-64,dy=383] run function {NS}:sortir\n")
    ecrit("temps", f"# Temps écoulé, nuits dormies comprises.\nexecute store result score #heure {S} run time query daytime\nscoreboard players operation #d {S} = #heure {S}\nscoreboard players operation #d {S} -= #avant {S}\nscoreboard players operation #avant {S} = #heure {S}\nexecute if score #d {S} matches ..-1 run scoreboard players add #d {S} 24000\nexecute if score #d {S} matches 0 run scoreboard players set #d {S} 20\nscoreboard players operation #pts {S} += #d {S}\n")
    ecrit("tour", f"execute unless score #actif {S} matches 1 run return 0\nschedule function {NS}:tour 20t\nexecute if score #rapide {S} matches 1 run schedule function {NS}:tour 4t\nfunction {NS}:temps\nfunction {NS}:ici with storage {NS}:s\n")
    ecrit("ici", f"$execute in $(dim) positioned $(x) $(y) $(z) run function {NS}:$(f)\n")
    ecrit("travail", f"execute if score #pas {S} matches {total}.. run return run scoreboard players set #actif {S} 0\nexecute if loaded {don} if items block {don} container.* #{NS}:materiaux run function {NS}:dons\n"
          f"execute store result storage {NS}:s n int 1 run scoreboard players get #pas {S}\nexecute if score #rapide {S} matches 1 run return run function {NS}:avance with storage {NS}:s\nexecute if score #pts {S} >= #cout {S} run function {NS}:avance with storage {NS}:s\n")
    ecrit("avance", f"$function {NS}:pas/$(n)\n")
    ecrit("dons", f"# 32 matériaux font gagner un jour.\nexecute store result score #n {S} if items block {don} container.* #{NS}:materiaux\n" + "".join(f"execute if items block {don} container.{i} #{NS}:materiaux run item replace block {don} container.{i} with air\n" for i in range(27))
          + f"scoreboard players set #k {S} 750\nscoreboard players operation #k {S} *= #n {S}\nscoreboard players operation #pts {S} += #k {S}\ntellraw @a[distance=..60] " + json.dumps([{"text": "[Mont Hua] ", "color": "light_purple"}, {"text": "Merci ! Matériaux reçus : ", "color": "green"}, {"score": {"name": "#n", "objective": S}}, {"text": ". Le chantier avance plus vite.", "color": "green"}], ensure_ascii=False) + "\n")
    ecrit("etape_suivante", f"# Montre tout de suite l'étape suivante, chantier par chantier.\nexecute if score #pas {S} matches {total}.. run return run tellraw @s {msg('La secte est déjà complète.')}\nexecute unless score #pret {S} matches 1 run return run tellraw @s {msg('Pose d’abord la secte, avec poser.')}\nscoreboard players set #actif {S} 1\nscoreboard players set #rapide {S} 1\nschedule function {NS}:tour 1t\n")
    ecrit("pause", f"scoreboard players set #actif {S} 0\nscoreboard players set #rapide {S} 0\ntellraw @s {msg('Chantiers arrêtés.')}\n")
    ecrit("reprendre", f"execute unless score #pret {S} matches 1 run return 0\nexecute store result score #avant {S} run time query daytime\nscoreboard players set #actif {S} 1\nschedule function {NS}:tour 20t\ntellraw @s {msg('Chantiers repris.')}\n")
    ecrit("etat", f"scoreboard players set #k {S} 100\nscoreboard players operation #n {S} = #pas {S}\nscoreboard players operation #n {S} *= #k {S}\nscoreboard players set #k {S} {total}\nscoreboard players operation #n {S} /= #k {S}\ntellraw @s " + json.dumps(["", {"text": "[Mont Hua] ", "color": "light_purple"}, "Étape ", {"score": {"name": "#etape", "objective": S}}, "/4, chantiers finis à ", {"score": {"name": "#n", "objective": S}}, " %."], ensure_ascii=False) + "\n")
    # Pose de la ruine, comme les autres sectes
    cuts = [2 + (Z1 - Z0) * i // 8 for i in range(9)]; zones = [f"~{-X} ~{p} ~{X} ~{q}" for p, q in zip(cuts, cuts[1:])]
    corners = "".join(f" if loaded {x} ~ ~{q}" for q in range(cuts[0], cuts[-1] + 1, 16) for x in (f"~{-X}", f"~{-X // 2}", "~", f"~{X // 2}", f"~{X}")); va = lambda n: f"data modify storage {NS}:s f set value \"{n}\"\nfunction {NS}:ici with storage {NS}:s\n"
    ecrit("poser", f"# L'entrée est 2 blocs devant toi, vers le sud. La ruine arrive morceau par morceau.\nscoreboard objectives add {S} dummy\nscoreboard players set #actif {S} 0\nscoreboard players set #pret {S} 0\nscoreboard players set #rapide {S} 0\nscoreboard players set #pas {S} 0\nscoreboard players set #pts {S} 0\nscoreboard players set #etape {S} 0\nscoreboard players set #cout {S} {couts[0]}\n"
          f'data modify storage {NS}:s dim set value "minecraft:overworld"\ndata modify storage {NS}:s dim set from entity @s Dimension\nexecute align xyz run summon marker ~ ~ ~ {{Tags:["{NS}"]}}\n'
          + "".join(f"data modify storage {NS}:s {a} set from entity @e[type=marker,tag={NS},limit=1,sort=nearest] Pos[{i}]\n" for i, a in enumerate("xyz")) + f"kill @e[type=marker,tag={NS}]\ntellraw @a {msg('Les ruines arrivent, moins d’une minute.')}\n"
          + "".join(f"schedule function {NS}:zone/{i} {5 + 15 * i}t\n" for i in range(8)) + f"schedule function {NS}:attendre {20 + 15 * 8}t\n")
    for i, z in enumerate(zones): ecrit(f"zone/{i}", va(f"zone/{i}_ici")); ecrit(f"zone/{i}_ici", f"forceload add {z}\n")
    ecrit("attendre", f"schedule function {NS}:attendre 20t\n" + va("attendre_ici")); ecrit("attendre_ici", f"execute{corners} run function {NS}:suite\n")
    ecrit("suite", f"schedule clear {NS}:attendre\n" + "".join(f"schedule function {NS}:etape/{i} {1 + 6 * i}t\n" for i in range(len(base) + 1)))
    last = "".join(f"forceload remove {z}\n" for z in zones) + f'setblock {don} minecraft:barrel[facing=up]{{CustomName:\'"Dons pour le Mont Hua"\'}}\nkill @e[type=text_display,tag={NS}]\n' + f"execute positioned {don} run summon text_display ~0.5 ~1.6 ~0.5 " + "{billboard:\"center\",Tags:[\"" + NS + "\"],text:'\"Dons pour le Mont Hua\\\\nbois, pierre, fer\"'}\n" \
        + f"data modify storage {NS}:s f set value \"travail\"\nscoreboard players set #pret {S} 1\nscoreboard players set #actif {S} 1\nexecute store result score #avant {S} run time query daytime\nschedule function {NS}:tour 20t\ntellraw @a {msg('Les ruines sont posées. Les disciples arrivent bientôt.')}\n"
    for i, s in enumerate(base + [last]): ecrit(f"etape/{i}", va(f"etape/{i}_ici") if i < len(base) else va(f"etape/{i}_ici").rsplit("function", 1)[0] + f"function {NS}:ici with storage {NS}:s\n"); ecrit(f"etape/{i}_ici", s)
    ecrit("charge", f"execute if score #actif {S} matches 1 run schedule function {NS}:tour 40t\n")
    tg = lambda kind, n, v, ns=NS: ((out / f"data/{ns}/tags/{kind}").mkdir(parents=True, exist_ok=True), (out / f"data/{ns}/tags/{kind}/{n}.json").write_text(json.dumps({"values": v}, indent=1)))
    tg("function", "load", [f"{NS}:charge"], "minecraft")
    tg("item", "materiaux", ["#minecraft:logs", "#minecraft:planks", "#minecraft:stone_bricks", "#minecraft:stone_crafting_materials", "minecraft:stone", "minecraft:iron_ingot", "minecraft:brick", "minecraft:deepslate_tiles", "minecraft:calcite"])
    obj = sorted({n for i, n in enumerate(NAMES) if HANG[i] and not n.startswith("ctdmod:") and n not in ("water", "lava", "carrots", "potatoes", "beetroots")} | {"scaffolding", "carrot", "potato", "beetroot", "beetroot_seeds", "wheat_seeds"})
    tg("item", "pose", [{"id": "minecraft:" + n, "required": False} for n in obj] + [{"id": n, "required": False} for i, n in enumerate(NAMES) if HANG[i] and n.startswith("ctdmod:")])
    tg("block", "libre", ["#minecraft:air", "#minecraft:doors", "#minecraft:trapdoors", "#minecraft:wool_carpets", "#minecraft:slabs", "#minecraft:stairs", "#minecraft:beds", "#minecraft:flowers", "#minecraft:fence_gates", "#minecraft:crops"] + ["minecraft:" + n for n in ("water", "light", "scaffolding", "ladder", "short_grass", "tall_grass", "fern", "pink_petals", "lantern", "chain", "vine", "snow", "torch", "farmland", "dirt_path", "campfire")])
    (out / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": "Mont Hua, secte qui se développe, version 1"}}, ensure_ascii=False), encoding="utf-8")
    print("ruine", len(parts), "+", len(small), "| pas de chantier", total, "fins", fins, "| coût en ticks", couts, "| modèles", ident, "| échafaudages", sum(1 for p in pas if p.get("debut")), "| dons", don)


if "--paquet" in sys.argv:
    exporte()
    if MID: import pickle; pickle.dump((MID, PAL, w.o), open("vues.pkl", "wb"), 4)
