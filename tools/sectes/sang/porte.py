# La porte : un crâne de démon ferme la gorge, la rivière entre par sa gueule.
KX, KZ = -258, ZC(-258)
crane(KX, EAU_Y - 4, KZ, 1., "west")
for x in range(KX - 28, KX + 48):                                          # le passage : la barque au milieu, le chemin de halage à gauche entre les dents
    c = ZC(x)
    for z in range(c - 13, c + 14):
        a = abs(z - c)
        if a < float(riv(x)) - .5:
            for y in range(EAU_Y + 1, EAU_Y + 13): w.put(x, y, z, None) if w.name(x, y, z) and a < 7 and y < EAU_Y + 12 - a * .3 else None
            for y in (EAU_Y, EAU_Y - 1): w.put(x, y, z, "water", level="0") if w.name(x, y, z) != "water" else None
for (x, z), y in list(RES.items()):
    if KX - 28 < x < KX + 48 and z < ZC(x):
        for a in range(-2, 3):
            for b in range(-2, 3):
                if abs(a) + abs(b) < 4 and not EAU[x + a + X, z + b]:
                    w.fill(x + a, SOL0 + 1, z + b, x + a, SOL0 + 6, z + b, None); n = pave(x + a, z + b)[0]; w.put(x + a, SOL0, z + b, n); OCC.add((x + a, z + b))
for sg in (-1, 1):                                                        # deux feux dans les narines : il respire
    w.put(KX + 6, EAU_Y - 4 + 42, KZ + sg * 3, "campfire", facing="west", lit="true", signal_fire="false", waterlogged="false"); w.put(KX + 6, EAU_Y - 4 + 41, KZ + sg * 3, "nether_bricks")
    for y in range(EAU_Y + 39, EAU_Y + 47): w.put(KX + 5, y, KZ + sg * 3, None) if False else None
lieu("gueule du démon", KX + 4, SOL0 + 1, next(z for z in range(ZC(KX + 4), 0, -1) if (KX + 4, z) in RES))
CHAINES = []                                                              # cages pendues aux crocs : elles se balanceront
for x, s_, y in ((KX + 14, -5, 34), (KX + 24, 4, 36), (KX + 32, -3, 33)): CHAINES.append((x, y, ZC(x) + s_))
for x, h in ((-232, 25), (-222, 27), (-212, 29)):                          # la gorge derrière les dents : des côtes de plus en plus hautes
    c = ZC(x)
    for sg in (-1, 1): s0 = float(riv(x)) + 13; tube([(x, SOL0 - 3, c + sg * s0), (x - 2, SOL0 + h * .8, c + sg * (s0 + 6)), (x + 2, SOL0 + h * 1.15, c + sg * s0 * .5), (x + 3, SOL0 + h * .85, c + sg * 2.5)], 2.2, .8, os_b)
for x in (-290, -281, -272):                                             # avant la gueule : les faux des ennemis vaincus, croisées au-dessus de l'eau
    c = ZC(x)
    for sg in (-1, 1):
        z = c + sg * 19 if sg < 0 else c + 16
        y = sol_y(x, z)
        if y < SOL0 + 8: w.fill(x, y + 1, z, x, y + 12, z, None); faux(x, y, z, 15, (0, -sg), 9, True); w.put(x - 1, y + 9, z, MOD + "demon_banner", facing="west") if w.get(x, y + 9, z) else None
