"""Contrôle d'une secte construite : on va à chaque porte par un passage d'au moins 3 de large, et chaque accès secret marche seul. py -3.12 controle.py <dossier du datapack>"""
import json, sys
from pathlib import Path
import numpy as np
from batir import Chantier
d = Path(sys.argv[1]); I = json.loads((d / "infos.json").read_text(encoding="utf8")); A = np.load(d / "plan.npz")["A"]
s = Chantier.__new__(Chantier); s.A = A; s.w = type("W", (), dict(palette=[p and (p[0], [tuple(q) for q in p[1]]) for p in I["palette"]])); s.marchable()
n = I["palette"].index([p for p in I["palette"] if p and p[0] == "ctdmod:formation_core"][0]); cx, cy, cz = np.argwhere(A == n)[0]; but = next(l[1:] for l in I["lieux"] if l[0].startswith("Arène")); S = s.S.copy()
for nom, coupe in (("les deux accès", None),) if "peng" not in d.name else (("les deux accès", None), ("par la cascade seule", (slice(I["dx"] + 158, I["dx"] + 183), slice(8, 92), slice(I["dz"] + 48, I["dz"] + 72))), ("par le puits du chef seul", (slice(cx - 4, cx + 5), slice(7, 16), slice(cz + 11, cz + 15)))):
    s.S = S.copy()
    if coupe: s.S[coupe] = False
    print("arène", nom, ":", "ouverte" if s.pres(s.parcourt([I["depart"]]), *but) else "FERMÉE")
# passage de 3 : une case ne compte que si ses quatre voisines se marchent aussi, à un bloc près
L = S | np.roll(S, 1, 1) | np.roll(S, -1, 1); s.S = S & np.roll(L, 1, 0) & np.roll(L, -1, 0) & np.roll(L, 1, 2) & np.roll(L, -1, 2); x, y, z = I["depart"]
dep = next([a, y, c] for r in range(8) for a in range(x - r, x + r + 1) for c in range(z - r, z + 1) if s.S[a, y, c]); vu = s.parcourt([dep])
etroit = [n for n, x, y, z in I["lieux"] if ", étage" not in n and not vu[x - 2:x + 3, y - 1:y + 2, z - 2:z + 3].any()]; print("portes sans passage de 3 de large :", len(etroit), etroit)
