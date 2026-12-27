"""Écrit pieces.bin pour le mod : palette puis blocs de chaque bâtiment.   python export_java.py SORTIE"""
import gzip, pickle, struct, sys
import numpy as np
P, PAL = pickle.load(open("pieces.pkl", "rb")); s = lambda t: struct.pack(">H", len(t.encode())) + t.encode()
def etat(q):
    p = dict(q[1]); n = q[0] if ":" in q[0] else "minecraft:" + q[0]
    if n.endswith("_leaves"): p["persistent"] = "true"
    return n + ("[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]" if p else "")
b = bytearray(struct.pack(">H", len(PAL)) + s("minecraft:air") + b"".join(s(etat(q)) for q in PAL[1:]) + struct.pack(">H", len(P)))
for n, m in P.items():
    b += s(n) + struct.pack(">B", len(m["tailles"])) + b"".join(struct.pack(">4b", *q) for q in m["tailles"])
    for i in range(len(m["lv"]) // 4):
        for t in range(4):
            p, v = m["lv"][i, t]; o = np.lexsort((p[:, 0], p[:, 2], p[:, 1])); p, v = p[o], v[o]; b += struct.pack(">i", len(p)) + b"".join(p[:, a].astype(np.int8).tobytes() for a in range(3)) + v.astype(">u2").tobytes()
open(sys.argv[1], "wb").write(gzip.compress(bytes(b), 9)); print(len(b), "octets")
