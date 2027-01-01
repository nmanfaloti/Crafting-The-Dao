# L'ancêtre : un squelette de démon sort de la falaise sud et plante sa faux dans l'arbre-coeur ; la pointe perce jusque dans la salle du trône.
def unit(v): return v / np.linalg.norm(v)
AXE = 150; MA, MB = np.array([188., 103, 400]), np.array([112., 147, 340])          # manche : du talon de la main droite à la lame
manche = lambda t: MA + (MB - MA) * t + np.array([0, 5 * math.sin(t * math.pi), 0])
crane(AXE, 133, 406, .62, "north")
os_v = lambda x, y, z: "bone_block" if rn(x + y, z) < .5 else "calcite" if rn(z, x + y) < .7 else "light_gray_terracotta"
tube([(AXE, 168, 418), (AXE, 140, 436), (AXE, 96, 442), (AXE, 50, 434)], 3.4, 4.6, os_v)
for i in range(13): boule(AXE, 134 - 5 * i, 438 + 5 * math.sin(i / 5), 3.2, lambda x, y, z: "calcite" if rn(x, z + y) < .6 else "smooth_quartz")      # vertèbres
for i in range(8):
    y = 124 - 6.5 * i; l = 25 + 3 * math.sin(i / 7 * math.pi)
    for sg in (-1, 1): tube([(AXE, y, 438), (AXE + sg * l * 1.25, y + 5, 434), (AXE + sg * l * 1.15, y - 6, 402), (AXE + sg * 4, y - 9, 402)], 1.9, 1.3, os_v)
tube([(AXE, 120, 402), (AXE, 72, 402)], 2.6, 1.8, os_v)
for sg, coude, m in ((-1, (100, 108, 396), manche(.62)), (1, (208, 114, 418), manche(.17))):
    ep_ = (AXE + sg * 30, 128, 426); tube([(AXE, 124, 408), (AXE + sg * 16, 132, 414), ep_], 2.2, 2.6, os_v); tube([(AXE + sg * 6, 116, 440), (AXE + sg * 24, 116, 440), ep_], 4, 3, os_v); boule(*ep_, 5, os_v)
    tube([ep_, coude], 3.6, 2.6, os_v); boule(*coude, 4, os_v); tube([coude, tuple(m)], 2.4, 2, os_v); tube([tuple(np.array(coude) + (0, -2.5, 0)), tuple(m + (0, -3, 0))], 1.3, 1.1, os_v)
    dm = unit(MB - MA); e1 = unit(np.cross(dm, (0, 1, 0))); e2 = np.cross(dm, e1)
    for j in range(-2, 3):                                                # cinq doigts refermés sur le bois
        c = m + dm * j * 2.7
        for a in range(16): t_ = a / 15 * 4.6 + .4; boule(*(c + 5 * (math.cos(t_) * e1 + math.sin(t_) * e2)), 1.1, os_v)
for i in range(300):
    t = i / 299 * 1.06; boule(*manche(t), 3.1, "bone_block" if i % 50 < 4 else (lambda x, y, z: "stripped_mangrove_log" if rn(x, y + z) < .5 else "dark_oak_wood" if rn(x, y + z) < .8 else "dark_oak_planks"))
for x in range(AXE - 34, AXE + 35):                                       # une cape en lambeaux
    u = (x - AXE) / 34; bas = 74 + 22 * abs(math.sin(x * .33)) * rn(x // 3, 5) + 8 * u * u
    for y in range(int(bas), 129 - round(6 * u * u)):
        z = 442 + 2.4 * math.sin(x * .42 + y * .03) + (128 - y) * .12 - 13 * u * u
        for e in (0, 1): w.put(x, y, round(z) + e, "red_nether_bricks" if y > 124 - 6 * u * u else "red_concrete" if rn(x // 2, y // 5) < .3 else "red_wool" if math.sin(x * .42) > -.2 else "nether_wart_block") if not w.get(x, y, round(z) + e) else None
# ---- la lame : un croissant, large au talon, dont la pointe finit dans le coeur
TIP = np.array([46., 95, AZ + 18]); cor = TIP - MB; dc = unit(cor); haut_v = unit(np.array([0, 1., 0]) - dc[1] * dc); ec_v = np.cross(dc, haut_v); LAME = {}
for i in range(900):
    t = -.05 + 1.05 * i / 899; dos_ = MB + cor * t + haut_v * (10 * (1 - t) + 22 * math.sin(max(0, t) * math.pi)); l = 27 * max(0, 1 - t) ** .75 * min(1, .5 + (t + .05) * 5) + .6
    for j in np.arange(0, l, .6):
        e = j / l; ep_ = 2.2 if e < .15 else 1.5 if e < .4 else .8 if e < .8 else 0
        for g in np.arange(-ep_, ep_ + .1, .7): p = dos_ - haut_v * j + ec_v * g; LAME[tuple(int(round(c)) for c in p)] = "red_concrete" if e > .9 else "polished_deepslate" if e < .1 else "iron_block" if e < .3 else "smooth_quartz" if e > .6 else "light_gray_concrete"
for p, n in LAME.items(): w.put(*p, n)
boule(*MB, 6, lambda x, y, z: "polished_deepslate" if veine(x, y, z) else "bone_block")
GOUTTES = [p for p, n in LAME.items() if n == "red_concrete" and vide(p[0], p[1] - 1, p[2])]
# ---- la plaie : la peau s'ouvre autour de la lame, le sang en coule
_l = np.array([p for p in LAME if sd(*p) < 6]); assert len(_l), "la faux n'atteint pas le coeur"
PLAIE = []
for p in list(PEAU):
    if abs(p[0] - _l[:, 0].mean()) > 44 or abs(p[2] - _l[:, 2].mean()) > 44: continue
    m = np.sqrt(((_l - np.array(p)) ** 2).sum(1).min())
    if m < 2.6 + 1.2 * rn(p[0] + p[1], p[2]): del PEAU[p]; PLAIE.append(p)
    elif m < 5.4: PEAU[p] = "redstone_block" if rn(p[0], p[1] + p[2]) < .35 else "crimson_hyphae"
hr = random.Random(4); _c = [p for p in PLAIE if p[2] > AZ]
for x, y, z in hr.sample(sorted(_c), min(16, len(_c))):                    # des coulées sur la paroi
    for c in range(1, hr.randint(10, 34)):
        q = min((q for q in ((x + a, y - c, z + b) for a in (-1, 0, 1) for b in (-1, 0, 1)) if q in PEAU), key=lambda q: abs(sd(*q)), default=None)
        if q is None: break
        PEAU[q] = "red_concrete"; x, z = q[0], q[2]
for a in range(-3, 4):                                                    # sous la pointe, dans la salle du trône : une vasque recueille le sang
    for b in range(-3, 4):
        r = math.hypot(a, b); x, z = 46 + a, AZ + 18 + b
        if r < 3.4 and w.get(x, FT, z): met(x, FT, z, "red_nether_bricks"); w.put(x, FT, z, "water", level="0") if r < 2.3 else w.put(x, FT + 1, z, "smooth_quartz_slab", **SL) if vide(x, FT + 1, z) else None; w.put(x, FT - 1, z, "red_nether_bricks")
print("lame", len(LAME), "plaie", len(PLAIE))
