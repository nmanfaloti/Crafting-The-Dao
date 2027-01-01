# Lumière, contrôles et paquet : ceux de Wudang, avec les zones d'ici ; en plus, le biome qui teinte l'eau et l'herbe.
_f = (WUDANG / "fin.py").read_text(encoding="utf8")
def _remplace(a, b):
    global _f
    assert a in _f, a; _f = _f.replace(a, b)
_remplace(next(l for l in _f.splitlines() if l.startswith("zone = ")), "zone = (VD < 2) | bloc | (FIXE > 0) | (RA < 34) | (RO < 34) | (np.hypot(gx - BX, gz - BZ) < 34) | (np.abs(gx - AX) < 16) & (gz > AZ) & (gz < BZ)")
_remplace("d0 = at(0, 1, 3)", "d0 = DEPART"); _remplace("vu[d0] = True; q = deque([d0])", "q = deque([d0, at(AX, 6, AZ + 21)]); [vu.__setitem__(p, True) for p in q if S[p]]")
_remplace("(np.roll(lie, 1, 1) | np.roll(lie, 1, 0) | np.roll(lie, -1, 0) | np.roll(lie, 1, 2) | np.roll(lie, -1, 2))", "voisin(lie)")
def voisin(m):
    """Une case plus loin dans tous les sens, diagonales comprises."""
    for ax in range(3): m = m | np.roll(m, 1, ax) | np.roll(m, -1, ax)
    return m
_remplace("    L = emis[A]; op = opaque[A] & (L == 0)", "    B_ = A[:, :146, 110:480]; L = emis[B_]; op = opaque[B_] & (L == 0)")      # la vallée seulement : trois fois moins de cases
_remplace("        n[op] = 0; L = n\n    return L", "        n[op] = 0; L = n\n    T_ = np.full(A.shape, 15, np.uint8); T_[:, :146, 110:480] = L; return T_")
_remplace("SRC = {", "SRC = {'shroomlight': 15, ")
_a, _b = _f.index("bouche = 0"), _f.index('print("lampes sans appui"'); _f = _f[:_a] + _f[_b:]
_remplace("TEINTES = [", 'TEINTES = [("nether_wart", 114, 3, 3), ("red_nether", 80, 20, 24), ("nether_brick", 50, 26, 30), ("red_concrete", 160, 32, 32), ("redstone", 190, 20, 10), ("shroomlight", 250, 160, 90), ("bone_block", 226, 222, 200), ("smooth_quartz", 236, 230, 223), ("water", 190, 12, 30), ("grass", 120, 40, 34), ("fern", 120, 40, 34), ("mangrove_leaves", 160, 22, 30), ("white_terra", 209, 178, 161), ("brown_terra", 77, 51, 35), ("red_sand", 190, 102, 33), ("terracotta", 152, 94, 67), ("nylium", 130, 31, 31), ("crimson_hyphae", 92, 25, 29), ("crimson", 101, 48, 70), ("mud", 142, 106, 79), ("granite", 149, 103, 85), ("iron_block", 220, 220, 220), ("light_gray", 142, 142, 134), ("red_stained", 200, 40, 40), ')
_remplace('NS="wudang_v2"', "NS=NOM"); _remplace("Secte Wudang v2", "Secte du Sang v2"); _remplace("Wudang", "La secte du Sang"); _remplace("CENTRE.save", "CENTRES.save")
_remplace('FERME.save(d / "structure", NS, "x"); (d / "structure" / "x_0_0_0.nbt").rename(d / "structure" / "secret_ferme.nbt"); ', "")
_remplace("Il faut {2 * X + 1} blocs de large et {Z1 + 1} de long.", "Le milieu du plan est sous toi : {2 * X + 1} blocs de large et {Z1 + 1} de long. L'entrée est à l'ouest.")
_f = _f.replace("193", "49").replace("a + 192", "a + 48")
_remplace('parts = w.save(d / "structure", NS, "p")', 'parts = w.save(d / "structure", NS, "p", data={**PANNEAUX, **VIVANTS})')
# ---- le biome ctdmod:blood_valley (dans le mod : un datapack ferait apparaître l'écran « paramètres expérimentaux ») : eau rouge, herbe et feuilles de sang, brume rose sombre ; posé seulement là où il y a du relief
def cases_biome():
    for a in range(-X, X + 1, 16):
        for b in range(Z0, Z1 + 1, 16):
            if H[a + X:a + X + 16, b:b + 16].max() > 5: yield a, b, min(a + 15, X), min(b + 15, Z1)
_v = " ~{} ~{} ~{} ~{} ~{} ~{} "
CASES = list(cases_biome())
def ajoute(out, d, ec, NS, M):
    n = 60; paq = [CASES[i:i + n] for i in range(0, len(CASES), n)]
    for i, p in enumerate(paq): ec(f"biome/{i}", "".join(f"execute at {M} run fillbiome ~{a} ~{y} ~{b_ + 2} ~{c} ~{y + 63} ~{e + 2} ctdmod:blood_valley\n" for a, b_, c, e in p for y in (-1, 63, 127, 191)))
    ec("vie", f"kill @e[tag={NS}_vie]\n" + "".join(f"execute align xyz run summon boat ~{x}.5 ~{EAU_Y} ~{z + 2}.5 {{Type:\"mangrove\",Rotation:[-90f,0f],Tags:[\"{NS}_vie\"]}}\n" for x, z in ((ex + 6, ez - 7), (ex + 6, ez - 3), (ex + 6, ez + 1), (ex - 6, ez - 6))))
    return len(paq)
_remplace('fn = d / "function"; fn.mkdir(parents=True)', 'fn = d / "function"; (fn / "biome").mkdir(parents=True)')
_remplace('    ec("suite", ', '    nb_ = ajoute(out, d, ec, NS, M); ec("suite", ')
_remplace('f"schedule function {NS}:fin {4 * len(parts) + 20}t\\n")', '"".join(f"schedule function {NS}:biome/{i} {4 * len(parts) + 10 + 5 * i}t\\n" for i in range(nb_)) + f"schedule function {NS}:fin {4 * len(parts) + 5 * nb_ + 30}t\\n")')
_remplace('ec("nettoyer", f"kill', 'ec("nettoyer", f"function {NS}:vie\\nkill')
_dx, _dz = CHEMINS[0][0][3]; _y = next(y for y in range(-1, 40) if w.get(_dx, y, _dz) is not None and w.get(_dx, y + 1, _dz) is None and w.get(_dx, y + 2, _dz) is None); DEPART = (_dx + X, _y + 1 - Y0, _dz)
exec(compile(_f, "fin", "exec"))

_jar = HERE.parents[2] / "src/main/resources/assets/ctdmod/blockstates"
assert not (abs_ := [n for n in {p[0] for p in w.palette if p} if n.startswith(MOD) and not (_jar / (n[len(MOD):] + ".json")).exists() or n.endswith("s_slab") and n[:-5] in ("bricks",) or n in ("mangroves", "crimsons")]), abs_
