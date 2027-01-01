# Les maisons : murs couleur d'os au nord, bois et métal au sud ; plus on approche du coeur, plus les veines les prennent.
PANNEAUX, MAIS = {}, {}
def panneau(x, y, z, turn, *t):
    if w.get(x, y, z) is not None or w.get(x, y - 1, z) is None: return
    w.put(x, y, z, "mangrove_sign", rotation=str([8, 12, 0, 4][turn]), waterlogged="false")
    v_ = {"messages": ['""'] * 4, "color": "black", "has_glowing_text": False}
    PANNEAUX[x, y, z] = {"id": "minecraft:sign", "is_waxed": True, "back_text": v_, "front_text": {"messages": ['"' + q + '"' for q in ([""] + list(t) + ["", "", ""])[:4]], "color": "white", "has_glowing_text": True}}
NORD_ = {"serviteurs": "packed_mud", "disciples": "calcite", "soins": "white_terracotta", "élite": "calcite", "anciens": "bone_block"}
SUD_ = {"forges": "mud_bricks", "combat": "polished_granite", "prisons": "red_nether_bricks", "savoirs": "crimson_planks", "gardiens": "bone_block"}
def mursec(b): return {**NORD_, **SUD_}[b["q"]]
def raccord(s, cases, y):
    """Monte les murs jusqu'aux tuiles, sinon le toit ne tient à rien."""
    for u, v in cases:
        h = next((c for c in range(y, y + 16) if s.get(u, c, v)), None)
        if h and h > y: s.box(u, y, v, u, h - 1, v, "mangrove_planks")
def maison(b):
    x, z, y, t, B, Dv, n = (b[k] for k in ("x", "z", "y", "t", "B", "Dv", "n")); s = Sub(x, y, z, t); mur = mursec(b); ax = {"axis": "y"} if mur == "bone_block" else {}
    os_ = x > -30; toit = (D if not os_ else DOS if z > zc(x) or b['q'] == 'anciens' else DCH).roof; sol = "crimson_planks" if x > 20 else "mangrove_planks" if x > -110 else "spruce_planks"; haut = 5 if n > 1 or b["th"] in ("dortoir", "elite", "ancien") else 6
    soub = "red_nether_bricks" if x > -30 else "mud_bricks" if x > -130 else "granite"
    for u in range(-B - 1, B + 2):
        for v in range(-Dv - 1, Dv + 2):
            p, q = s.xz(u, v); OCC.add((x + p, z + q)); s.box(u, 1, v, u, haut * n + 7, v, None)
            if abs(u) <= B and abs(v) <= Dv: s.put(u, 0, v, soub); s.put(u, 1, v, sol)
            else: s.put(u, 1, v, ("smooth_quartz" if os_ else "mud_brick") + "_slab", **SL)
    for k in range(n):
        r_ = min(k, 1); b_, d_, f = B - r_, Dv - r_, 1 + haut * k
        for u in range(-b_, b_ + 1):
            for v in range(-d_, d_ + 1):
                if max(abs(u) - b_, abs(v) - d_) < 0:
                    if k < n - 1: s.put(u, f + haut, v, sol)
                    elif (u + b_) % 4 == 0: s.put(u, f + haut, v, "mangrove_planks")
                    continue
                e, m_ = (u, b_) if abs(v) == d_ else (v, d_); coin = abs(u) == b_ and abs(v) == d_; pot = coin or (e + m_) % 4 == 0 and m_ - abs(e) >= 2
                for c in range(1, haut + 1):
                    p = f + c
                    if c == haut: s.put(u, p, v, "mangrove_planks"); continue
                    if k == 0 and v == -d_ and abs(u) <= 1 and c <= 3: continue
                    if pot: s.put(u, p, v, RED, axis="y"); continue
                    fen = c in (2, 3) and m_ - abs(e) >= 1 and ((e + m_) % 4 == 2 or v == -d_) and b["th"] not in ("prison", "morgue")
                    s.put(u, p, v, "red_stained_glass_pane" if fen and os_ else "mangrove_fence" if fen else soub if c == 1 and k == 0 else mur, **({"waterlogged": "false"} if fen else ax if not (c == 1 and k == 0) else {}))
        top = f + haut
        if k < n - 1: toit(s, -b_ - 2, -d_ - 2, b_ + 2, d_ + 2, top, 3, hole=(-B + 1, -Dv + 1, B - 1, Dv - 1), lift=2, reach=4); s.box(-B + 1, top + 1, -Dv + 1, B - 1, top + haut, Dv - 1, None)
        else:
            toit(s, -b_ - 2, -d_ - 2, b_ + 2, d_ + 2, top, min(b_, d_) + (5 if n < 3 else 7), 3 if max(b_, d_) > min(b_, d_) + 1 else None, lift=4 if os_ else 2, reach=5)
            raccord(s, [(u, v) for u in range(-b_, b_ + 1) for v in range(-d_, d_ + 1) if max(abs(u) - b_, abs(v) - d_) == 0], top + 1)
        for u in {b_ // 2, -(b_ // 2)} if b_ > 4 else {0}: s.put(u, f + haut, -1, "mangrove_planks"); s.put(u, f + haut - 1, -1, MOD + "palace_lantern", facing="south")
    for k in range(n - 1): D.spirale(s, B - 3 if k % 2 == 0 else 3 - B, Dv - 3, 2 + haut * k, 1 + haut * (k + 1))
    for u in (-1, 0, 1): s.put(u, 1, -Dv - 1, "red_nether_brick_stairs" if os_ else "mud_brick_stairs", facing="south", half="bottom")
    for u in (-3, 3):                                                      # la porte : deux lanternes et une bannière
        if B >= 5: s.put(u, 4, -Dv - 1, MOD + ("demon_mask" if os_ else "temple_banner"), facing="north") if s.get(u, 4, -Dv) else None
    p, q = s.xz(3, -Dv - 2); panneau(x + p, y + 1, z + q, t, *b["nom"].capitalize().rsplit(" ", 1) if len(b["nom"]) > 15 else (b["nom"].capitalize(),))
    p, q = s.xz(0, -Dv + 1); lieu(b["nom"], x + p, y + 2, z + q)
    for k in range(1, n): p, q = s.xz(0, 1 - Dv + 1); lieu(f"{b['nom']}, étage {k}", x + p, y + 2 + haut * k, z + q)
    b["haut"] = haut; s.esc = [(B - 3, Dv - 3), (3 - B, Dv - 3)][:n - 1]; MAIS[b["nom"]] = (s, B, Dv, haut); return s
part("prison.py")
for b in sorted(BATIS, key=lambda b: b["n"]): prison(b) if b["th"] == "prison" else maison(b)

# ---- meubles : contre les murs du fond et des côtés, puis au milieu ; les lits d'abord
br = random.Random(9); LITS = 0
THEME = {  # (contre les murs, au milieu, lits par étage)
 "dortoir": (["chest", "scroll_rack", "barrel", "folding_screen", "chest"], ["tea_table"], 8), "elite": (["bone_weapon_rack", "ink_scroll", "chest", "blood_candles", "folding_screen", "pill_shelf"], ["tea_table"], 3),
 "ancien": (["bone_weapon_rack", "scroll_rack", "blood_candles", "chest", "forbidden_tome", "demon_mask"], ["blood_cushion"], 1), "cuisine": (["barrel", ":smoker", "herb_rack", "barrel", ":smoker", "barrel", ":furnace", "barrel", "herb_rack"], ["table"], 0),
 "reserve": (["barrel"] * 5 + ["chest"] + ["barrel"] * 5, [":hay_block"], 0), "refectoire": (["barrel", "lotus_vase", "barrel", "demon_banner"], ["tables"], 0), "etude": (["scroll_rack", ":bookshelf", "scroll_rack", "forbidden_tome", ":bookshelf"], ["tea_table"], 0),
 "the": (["lotus_vase", "tea_table", "guqin_table", "penjing", "barrel"], ["tables"], 0), "soins": (["apothecary_cabinet", "pill_shelf", "herb_rack", "barrel"], ["folding_screen"], 5), "bains": (["barrel", "folding_screen", "lotus_vase", "folding_screen"], ["bassin"], 0),
 "sang": (["soul_jar", "poison_shelf", "soul_jar", "apothecary_cabinet", "blood_candles"], ["poison_cauldron", "blood_altar"], 0), "pilules": (["pill_shelf", "apothecary_cabinet", "herb_rack", "pill_shelf", "barrel"], ["alchemy_cauldron", "poison_cauldron"], 0),
 "conseil": (["demon_banner", "blood_candles", "scroll_rack", "demon_banner", "bone_weapon_rack"], ["conseil"], 0), "forge": (["smith_rack", "quenching_trough", "bone_weapon_rack", "barrel", "smith_rack"], ["spirit_anvil", "forge_hearth"], 0),
 "armes": (["bone_weapon_rack", "bone_weapon_rack", "war_drum", "smith_rack"], ["cercle"], 0), "garde": (["bone_weapon_rack", "barrel", "war_drum", "chest"], ["war_table"], 2),
 "raffinerie": (["pill_shelf", "chained_skeleton", "poison_shelf", "chained_skeleton", "apothecary_cabinet", "chained_skeleton"], ["corps"], 0), "morgue": (["soul_jar", "chained_skeleton", "blood_candles"], ["dalles"], 0), "chapelle": (["ancestor_tablet", "blood_candles", "skull", "ancestor_tablet"], ["autel"], 0)}
for th in THEME: assert all(n[0] == ":" or n in ("chest", "barrel", "skull") or True for n in THEME[th][0])
def objet(s, u, y, v, n, f):
    if s.get(u, y, v) is not None or s.get(u, y - 1, v) is None or any(abs(u - a) < 3 and abs(v - c) < 3 for a, c in s.esc): return False
    if n == "barrel": s.put(u, y, v, n, facing="up", open="false")
    elif n == "chest": s.put(u, y, v, n, facing=f, type="single", waterlogged="false")
    elif n == "skull": s.put(u, y, v, "skeleton_skull", rotation="0", powered="false")
    elif n in (":smoker", ":furnace"): s.put(u, y, v, n[1:], facing=f, lit="true")
    elif n == ":hay_block": s.put(u, y, v, "hay_block", axis="y")
    elif n[0] == ":": s.put(u, y, v, n[1:])
    else: s.put(u, y, v, MOD + n, facing=f, **({"lit": "true"} if n in ("blood_candles", "blood_brazier", "soul_brazier", "skull_lantern") else {}))
    return True
def tables(s, y, B, D_):
    for v in range(-D_ + 4, D_ - 2, 4):
        for u in range(-B + 3, B - 2):
            if abs(u) < 2 or s.get(u, y, v): continue
            s.put(u, y, v, "mangrove_slab", **ST); [s.put(u, y, v + e, MOD + "meditation_cushion", facing="north" if e > 0 else "south") for e in (-1, 1) if u % 2 and s.get(u, y, v + e) is None]
            if u % 4 == 1: s.put(u, y + 1, v, MOD + "fruit_offering", facing="north")
def garnir(b):
    global LITS
    s, B, Dv, haut = MAIS[b["nom"]]; murs_, mil, nl = THEME[b["th"]]; Dv, B = Dv - 1, B - 1
    for k in range(b["n"]):
        y, i, j = 2 + haut * k, B - min(k, 1), Dv - min(k, 1); pose = 0
        if nl:
            for u, v, f in [(sg * (i - e), j - 2 * r_ - (1 if e else 1), "south") for e in (0, 2, 4) for sg in (-1, 1) for r_ in range(0, j)]:
                if pose >= nl or v < -j + 2 or abs(u) < 2 and k < b['n'] - 1: continue
                cs = [(u, v), (u, v + 1)]; mo = [s.xz(*c_) for c_ in cs]
                if any(abs(a - e_) < 3 and abs(c_ - f_) < 3 for a, c_ in cs for e_, f_ in s.esc) or any(s.get(a, y, c_) or s.get(a, y - 1, c_) is None or s.get(a, y + 1, c_) for a, c_ in cs) or any((s.p[a_] + o_ + m0[ax_]) // 48 != (s.p[a_] + o_ + m1[ax_]) // 48 for (a_, o_, ax_) in ((0, X, 0), (2, 0, 1)) for m0, m1 in [mo]): continue
                D.lit(s, u, y, v, "south", "red" if b["x"] > -110 else "brown"); pose += 1; LITS += 1
        place_ = [(u, j, "north") for u in range(-i + 1, i, 2)] + [(-i, v, "west" if False else "east") for v in range(-j + 1, j, 2)] + [(i, v, "west") for v in range(-j + 1, j, 2)]; ix = br.randrange(5)
        if murs_:
            for u, v, f in place_:
                if br.random() < .82 and objet(s, u, y, v, murs_[ix % len(murs_)], f): ix += 1
        if k and b["th"] in ("cuisine",): continue
        for m in mil:
            if m in ("table", "tables"): tables(s, y, B + 1, Dv + 1)
            elif m == "bassin":
                for u in range(-B + 3, B - 2):
                    for v in range(-Dv + 4, Dv): s.put(u, 1, v, "water", level="0"); s.put(u, 0, v, "red_nether_bricks"); s.put(u, y, v, None)
            elif m == "cercle":
                for u in range(-5, 6):
                    for v in range(-4, 5):
                        r = math.hypot(u, v)
                        if r < 4.4 and s.get(u, y, v) is None: s.put(u, 1, v, "nether_wart_block" if 3.2 < r or r < 1 else "smooth_quartz")
                objet(s, 0, y, 1, "war_drum", "north") if B > 6 else None
            elif m == "conseil":
                if k: objet(s, 0, y, 0, "tea_table", "north"); continue
                for u in range(-3, 4): s.put(u, y, 0, "crimson_slab", **ST); [objet(s, u, y, e, "blood_cushion", "south" if e < 0 else "north") for e in (-1, 1) if u % 2 == 0]
                objet(s, 0, y + 1, 0, "forbidden_tome", "north") or s.put(0, y + 1, 0, MOD + "forbidden_tome", facing="north"); objet(s, 0, y, Dv - 1, "demon_throne", "north")
            elif m == "corps":
                if k: objet(s, 0, y, 0, "alchemy_cauldron", "north"); objet(s, -3, y, 0, "tea_table", "north"); continue
                for u in (-5, -2, 2, 5):                                   # quatre cuves et leur dalle
                    objet(s, u, y, -1, "poison_cauldron" if u % 2 else "alchemy_cauldron", "north")
                    for v in (2, 3): s.put(u, y, v, "smooth_quartz_slab", **SL) if s.get(u, y, v) is None else None
                    s.put(u, y + 1, 3, "skeleton_skull", rotation="0", powered="false") if (s.get(u, y, 3) or "").endswith("quartz_slab") and s.get(u, y + 1, 3) is None and False else None
            elif m == "dalles":
                for u in (-3, 0, 3): [s.put(u, y, v, "smooth_quartz_slab", **SL) for v in (0, 1) if s.get(u, y, v) is None]
            elif m == "autel": objet(s, 0, y, Dv - 1, "blood_altar", "north"); [objet(s, u, y, v, "blood_cushion", "south") for u in (-2, 2) for v in (-1, 1)]; [objet(s, sg * 2, y, Dv - 1, "blood_brazier", "north") for sg in (-1, 1)]
            else: objet(s, (0 if len(mil) == 1 else -2 if m == mil[0] else 2), y, 0, m, "north")
for b in BATIS: garnir(b) if b["th"] != "prison" else None
s, B, Dv, _ = MAIS["forge des faux"]                                      # une vraie cheminée au-dessus du foyer
s.box(-1, 1, Dv + 1, 1, 16, Dv + 2, "nether_bricks"); s.put(0, 17, Dv + 1, "campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")

# ---- les places : une fontaine, un arbre ou un brasier selon le quartier
def rouge(x, y, z, h, r, q, bois="dark_oak_log", feuille="mangrove_leaves"):
    """Arbre à feuilles de sang (le biome les teinte), tronc penché."""
    a = q.uniform(0, 6.28); k = q.uniform(.5, 2.5)
    for c in range(1, h + 1): px, pz = x + math.cos(a) * k * (c / h) ** 2, z + math.sin(a) * k * (c / h) ** 2; w.put(round(px), y + c, round(pz), bois, axis="y")
    for _ in range(4):
        e = q.uniform(0, 6.28); l = q.uniform(0, r * .7); ox, oy, oz = px + math.cos(e) * l, y + h + q.uniform(-1, 1.5), pz + math.sin(e) * l; R = q.uniform(.55, .8) * r
        for i in range(-int(R) - 1, int(R) + 2):
            for j in range(-int(R) - 1, int(R) + 2):
                for c in range(-2, 4):
                    if (i * i + j * j) / R ** 2 + (c / (R * .55)) ** 2 < .8 + .4 * q.random(): leaf(round(ox) + i, round(oy) + c, round(oz) + j, feuille)
pq = random.Random(5)
for i, (nom, (x, y, z)) in enumerate(PLACES.items()):
    lieu("place " + nom, x + 4, y + 1, z)
    if nom in ("disciples", "élite", "serviteurs", "savoirs"):
        for a in range(-2, 3):
            for b in range(-2, 3):
                if abs(a) + abs(b) < 4: w.put(x + a, y + 1, z + b, "smooth_quartz_slab" if max(abs(a), abs(b)) == 2 else "moss_block", **(SL if max(abs(a), abs(b)) == 2 else {}))
        rouge(x, y + 1, z, 8, 5, pq)
    else:
        for a in range(-3, 4):
            for b in range(-3, 4):
                r = math.hypot(a, b)
                if r < 3.4: w.put(x + a, y + (1 if r > 2.4 else 0), z + b, "red_nether_bricks" if r > 2.4 else "water", **({} if r > 2.4 else {"level": "0"})); w.put(x + a, y - 1, z + b, "red_nether_bricks")
        w.fill(x, y, z, x, y + 3, z, "bone_block", axis="y"); w.put(x, y + 4, z, MOD + "blood_brazier", facing="north", lit="true")
    for a, b in ((-5, 3), (3, -5)): w.put(x + a, y + 1, z + b, MOD + ("floor_lamp" if x < 0 else "skull_lantern"), facing="south", **({} if x < 0 else {"lit": "true"})) if vide(x + a, y + 1, z + b) else None
print("lits", LITS)
