# Le fond : étang, pont en arc, tour des Quatre Sceaux, formations, et trois grandes salles creusées dans la paroi.
lq = random.Random(12)
POISONS = [MOD + n for n in ("viper_lily", "widow_bell", "ghost_poppy")]
def fleur(x, y, z, f): w.put(x, y, z, f, facing=lq.choice(["north", "south", "east", "west"]))
def vide(x, y, z, n=1): return all(w.get(x, y + c, z) is None for c in range(n))
y3, RP, RI = L[3], 24, 11                                                 # sol, rayon de l'étang, rayon de l'île
def rive(a): return RP + 1.3 * math.sin(math.radians(a) * 3) + .8 * math.sin(math.radians(a) * 7 + 1)
for x, z, r, a in CEL:
    if r >= rive(a): continue
    if r < RI: w.fill(x, y3 - 5, z, x, y3, z, "polished_blackstone_bricks" if r > RI - 1.3 else "deepslate_tiles" if rn(x, z) < .6 else "polished_deepslate"); continue
    w.fill(x, y3 + 1, z, x, y3 + 4, z, None); w.fill(x, y3 - 3, z, x, y3 - 1, z, "water", level="0"); w.put(x, y3, z, None)
    w.put(x, y3 - 4, z, ("lime_stained_glass" if rn(x, z) < .25 else "cyan_stained_glass" if rn(z, x) < .4 else "glass") if r < 21.5 else "deepslate_tiles")
for x, z, r, a in CEL:
    if RP - 3 < r < RP + 4 and w.get(x, y3, z) is None:
        for p, q in N4:
            if w.name(x + p, y3 - 1, z + q) not in ("water", None) and w.get(x + p, y3, z + q): w.put(x + p, y3, z + q, "polished_blackstone_bricks" if rn(x + p, z + q) < .7 else "mossy_cobblestone")
# ---- pont de la lune : un arc de bois sombre sur deux piles, garde-corps suivis, lanternes aux bouts
ZA, ZB = CZ - 27, CZ - 9
for z in range(ZA, ZB + 1):
    s_ = (z - ZA) / (ZB - ZA); h2 = round(2 * 4.2 * math.sin(math.pi * s_)); y = y3 + h2 // 2; demi = h2 % 2
    for x in range(-3, 4):
        w.fill(x, y + 1, z, x, y + 6, z, None)
        n = "polished_blackstone_bricks" if abs(x) == 3 else "dark_oak_planks"
        if h2 > 1: w.put(x, y - 1, z, "dark_oak_planks" if abs(x) == 3 else None) if y - 1 > y3 - 1 else None
        w.put(x, y, z, n)
        if abs(x) == 3:
            if demi: w.put(x, y + 1, z, "polished_blackstone_bricks"); w.put(x, y + 2, z, "dark_oak_fence", waterlogged="false")
            else: w.put(x, y + 1, z, "dark_oak_fence", waterlogged="false")
        elif demi: w.put(x, y + 1, z, "dark_oak_slab", **SL)
    if z in (ZA, ZA + 6, ZB - 6, ZB):
        for x in (-3, 3): w.fill(x, y + 1, z, x, y + 2, z, RED, axis="y"); w.put(x, y + 3, z, MOD + "crystal_lamp_wood", facing="north")
    if z in (ZA + 7, ZB - 7):
        for x in (-2, 2): w.fill(x, y3 - 3, z, x, y - 1, z, "polished_blackstone_bricks")
for i in range(44):                                                       # lotus et nénuphars, par groupes
    a, r = lq.choice([(48, 18), (110, 17), (150, 19), (215, 18), (262, 17), (300, 19)]); x, z = pol(r + lq.uniform(-3, 3), a + lq.uniform(-13, 13))
    if w.name(x, y3 - 1, z) == "water" and vide(x, y3, z): fleur(x, y3, z, MOD + "ink_lotus") if lq.random() < .6 else w.put(x, y3, z, "lily_pad")

# ---- la tour : un sceau au niveau de chaque cercle, un étage de garde entre deux
tw = Sub(0, 0, CZ)
def octo(u, v, m, c): return max(abs(u), abs(v)) <= m and abs(u) + abs(v) <= c
TOURNE = [(4, v) for v in range(-4, 4)] + [(u, 4) for u in range(4, -4, -1)] + [(-4, v) for v in range(4, -4, -1)] + [(u, -4) for u in range(-4, 4)]
ETAGES = [L[3] + 10 * k for k in range(7)]                                # du bas vers le haut ; un sur deux est au niveau d'un cercle
for k, y in enumerate(ETAGES):
    sceau = k % 2 == 0; i = 3 - k // 2
    for u in range(-9, 10):
        for v in range(-9, 10):
            if octo(u, v, 9, 13) and k and sceau or octo(u, v, 7, 11): tw.put(u, y, v, "polished_blackstone_bricks" if not octo(u, v, 8, 12) else "dark_oak_planks" if not octo(u, v, 3, 4) or not sceau else "polished_andesite")
            if k and sceau and octo(u, v, 9, 13) and not octo(u, v, 8, 12): tw.put(u, y + 1, v, "dark_oak_fence", waterlogged="false")
            if not octo(u, v, 7, 11): continue
            mur_ = not octo(u, v, 6, 10)
            for c in range(1, 10):
                if not mur_: tw.put(u, y + c, v, None); continue
                if abs(u) + abs(v) == 11 or abs(u) == 7 and abs(v) == 2 or abs(v) == 7 and abs(u) == 2: tw.put(u, y + c, v, RED, axis="y")
                elif sceau and c <= 5: tw.put(u, y + c, v, None)            # étage du sceau ouvert : la formation doit voir dehors
                elif min(abs(u), abs(v)) <= 1:
                    ouvert = False; f_ = c in (6, 7) or not sceau and c in (3, 4, 5)
                    tw.put(u, y + c, v, None if ouvert else "dark_oak_fence" if f_ else "dark_oak_planks" if c in (4, 9) else pise(u, y + c, v + CZ), **({"waterlogged": "false"} if f_ and not ouvert else {}))
                else: tw.put(u, y + c, v, "stone_bricks" if c == 1 else "dark_oak_planks" if c == 9 else pise(u, y + c, v + CZ))
    if k < 6: D.roof(tw, -11, -11, 11, 11, y + 7, 5, hole=(-7, -7, 7, 7), lift=3, reach=5)
    for u in range(-7, 8):
        for v in range(-7, 8):
            if not octo(u, v, 7, 11) and octo(u, v, 7, 13):
                for c in range(7, 10): tw.put(u, y + c, v, "deepslate_tiles") if k < 6 and tw.get(u, y + c, v) is None else None
    if sceau:
        for u in (-3, 3):
            for v in (-2, 2): tw.put(u, y + 1, v, MOD + ["crystal_lamp_wood", "crystal_lamp_qi", "crystal_lamp_fire", "soul_brazier"][i], facing="south")
    else:                                                                 # garde et archives du sceau
        for u, v, n, f in ((-3, 0, "scroll_rack", "east"), (3, 0, "sword_rack", "west"), (0, 1, "tea_table", "north"), (0, -1, "meditation_cushion", "south"), (-3, 1, "scroll_rack", "east")): tw.put(u, y + 1, v, MOD + n, facing=f)
        tw.put(0, y + 9, 0, "dark_oak_planks"); tw.put(0, y + 8, 0, MOD + "palace_lantern", facing="south")
for k in range(6):                                                        # un seul escalier, le long des murs
    y = ETAGES[k]; d0_ = 2 + 14 * k
    for q in range(1, 11):
        (u, v), (a, b) = TOURNE[(d0_ + q) % 32], TOURNE[(d0_ + q - 1) % 32]; f = {(0, 1): "south", (0, -1): "north", (1, 0): "east", (-1, 0): "west"}[(u - a, v - b)]
        for n in range(1, 4): tw.put(u, y + q + n, v, None) if tw.get(u, y + q + n, v) not in (None,) else None
        if q < 10: tw.put(u, y + 10, v, None) if q >= 7 else None
        tw.put(u, y + q, v, "dark_oak_stairs", facing=f, half="bottom")
        if q > 1: tw.put(u, y + q - 1, v, "dark_oak_planks")
    for q in range(6, 10):
        u, v = TOURNE[(d0_ + q) % 32]
        for a, b in N4:
            if octo(u + a, v + b, 3, 6) and tw.get(u + a, y + 11, v + b) is None: tw.put(u + a, y + 11, v + b, "dark_oak_fence", waterlogged="false")
D.roof(tw, -11, -11, 11, 11, L[0] + 10, 19, lift=6, reach=7); raccord(tw, [(u, v) for u in range(-7, 8) for v in range(-7, 8) if octo(u, v, 7, 11) and not octo(u, v, 6, 10)], L[0] + 10); D.spire(tw, max(k for k in range(L[0] + 10, TOP) if tw.get(0, k, 0)) + 1)
for i in range(4): lieu(f"sceau {i}", 0, L[i] + 1, CZ - 1)

# ---- formations : un coeur au centre et quatre coins sur chaque cercle ; la brume descend jusqu'au fond
FORMATIONS = [("illusion_mist", 107, 0, 26, "rune", L[0] - L[3] + 1), ("labyrinth", 81, 450, 17, "rune", 1), ("ten_thousand_swords", 53, 2700, 17, "flag", 12), ("immortal_extermination", 28, 13500, 17, "flag", 1)]
def coins(i): d = FORMATIONS[i][1]; return [(a * d, L[i] + 1, CZ + b * d) for a in (-1, 1) for b in (-1, 1)]
RESERVE = {(x + a, z + b) for i in range(4) for x, _, z in coins(i) for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2)}
def socle():
    for i in range(4):
        for x, y, z in coins(i):
            for a in range(-2, 3):
                for b in range(-2, 3):
                    if abs(a) + abs(b) < 4:
                        w.fill(x + a, y, z + b, x + a, y + 2, z + b, None)
                        w.put(x + a, y - 1, z + b, "polished_blackstone_bricks" if max(abs(a), abs(b)) == 2 else "chiseled_polished_blackstone" if a or b else "polished_blackstone")

# ---- trois salles creusées dans la paroi du fond
RS = MUR[3]
def salle_creusee(turn, titre, *t):
    """Grande salle de 21 x 15, colonnes et lanternes ; -v = vers le fond de la salle."""
    s = Sub(0, y3, CZ, turn); B, Fv = -(RS + 16), -(RS + 1)
    s.box(-10, 1, B, 10, 9, -(RS - 3), None); s.box(-11, 1, B, 11, 9, B, "stone_bricks")
    for u in range(-11, 12):
        for v in range(B, Fv + 1):
            if abs(u) == 11: s.box(u, 0, v, u, 9, v, "stone_bricks")
            elif v > B: s.put(u, 9, v, "dark_oak_planks"); s.put(u, 0, v, "smooth_stone" if abs(u) < 2 else "polished_blackstone_bricks" if (u + v) % 3 else "deepslate_tiles")
    s.box(-10, 1, B, 10, 8, B, WALL); s.box(-10, 1, B + 1, -10, 8, Fv, WALL); s.box(10, 1, B + 1, 10, 8, Fv, WALL)
    for u in range(-10, 11):
        for c in range(1, 10): p = u in (-10, -5, 5, 10) and c < 7; f_ = abs(u) > 5 and c in (3, 4, 5) and not p; s.put(u, c, Fv, RED if p else "dark_oak_planks" if c >= 7 else None if abs(u) < 5 else "dark_oak_fence" if f_ else WALL, **({"axis": "y"} if p else {"waterlogged": "false"} if f_ else {}))
    for u in (-7, 7):
        k = -1 if u > 0 else 1
        for v in (B + (6 if turn == 2 else 4), B + 9 + (turn == 2), B + 13): s.box(u, 1, v, u, 8, v, RED, axis="y"); s.put(u + k, 5, v, MOD + "palace_lantern", facing="south"); s.put(u + k, 6, v, "dark_oak_planks"); s.box(u + k, 7, v, u + k, 8, v, "chain", axis="y", waterlogged="false")
    for u in range(-4, 5): s.box(u, 1, -(RS), u, 6, -(RS - 4), None)
    x, z = s.xz(6, -(RS - 5)); panneau(x, y3 + 1, CZ + z, (turn + 2) % 4, titre, *t); x, z = s.xz(0, -(RS + 6)); lieu(titre, x, y3 + 1, CZ + z)
    return s, B
an, B_ = salle_creusee(2, "Salle des", "ancêtres")
for k in range(3): an.box(-5 + k, 1 + k, B_ + 1, 4 - k, 1 + k, B_ + 3 - k, "polished_blackstone_bricks" if k < 2 else "dark_oak_planks")
for u in range(-3, 3): an.put(u, 4, B_ + 1, MOD + "ancestor_tablet", facing="south")
for u in (-4, 3): an.put(u, 3, B_ + 2, MOD + "crystal_lamp_wood", facing="south")
an.put(-1, 1, B_ + 5, MOD + "incense_burner", facing="south")
for u in (-3, 2): an.put(u, 1, B_ + 5, MOD + "fruit_offering", facing="south")
for u in (-4, -2, 1, 3): [an.put(u, 1, v, MOD + "prayer_cushion", facing="north") for v in (B_ + 8, B_ + 11)]
for u in (-9, 9): [an.put(u, 1, v, MOD + n, facing="east" if u < 0 else "west") for v, n in ((B_ + 6, "sword_rack"), (B_ + 11, "scroll_rack"))]
ch, B_ = salle_creusee(0, "Demeure", "du patriarche")                     # chambre derrière les paravents, bureau, réception
D.lit(ch, -5, 1, B_ + 3, "north", "purple"); D.lit(ch, -4, 1, B_ + 3, "north", "purple")
for u in (-9, -8, -3, -2): ch.put(u, 1, B_ + 6, MOD + "folding_screen", facing="south")
for u, v, n, f in ((-9, B_ + 1, "lotus_vase", "south"), (8, B_ + 1, "scroll_rack", "south"), (6, B_ + 1, "scroll_rack", "south"), (5, B_ + 3, "tea_table", "south"), (5, B_ + 2, "meditation_cushion", "south"), (9, B_ + 5, "guqin_table", "west"), (0, B_ + 1, "ink_scroll", "south"), (0, B_ + 9, "tea_table", "south"), (-1, B_ + 9, "meditation_cushion", "east"), (1, B_ + 9, "meditation_cushion", "west"), (-9, B_ + 11, "penjing", "east"), (9, B_ + 11, "penjing", "west"), (9, B_ + 8, "sword_rack", "west")): ch.put(u, 1, v, MOD + n, facing=f)
co, B_ = salle_creusee(1, "Conseil", "des anciens")                       # une carte, six sièges, les archives
co.put(0, 1, B_ + 12, MOD + "war_table", facing="south"); co.put(0, 1, B_ + 1, MOD + "ink_scroll", facing="south")                       # au fond, le cercle vers l'île (ile.py)
for v in (B_ + 10, B_ + 12, B_ + 14):
    for u in (-3, 3): co.put(u, 1, v, MOD + "meditation_cushion", facing="east" if u < 0 else "west")
for v in range(B_ + 2, B_ + 13, 2):
    for u in (-9, 9): co.put(u, 1, v, MOD + ("scroll_rack" if v % 4 else "apothecary_cabinet") if False else MOD + "scroll_rack", facing="east" if u < 0 else "west")
