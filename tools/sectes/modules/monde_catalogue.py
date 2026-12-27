"""Crée le monde plat « Catalogue des bâtiments » à partir des réglages d'un monde plat existant (seul level.dat est lu)."""
import gzip, struct, sys, shutil, time
from pathlib import Path
src, dst, pack = map(Path, sys.argv[1:4]); b = gzip.open(src / "level.dat").read(); p = [0]
def u(f): v = struct.unpack_from(">" + f, b, p[0]); p[0] += struct.calcsize(">" + f); return v[0]
def raw(): n = u("H"); v = b[p[0]:p[0] + n]; p[0] += n; return v
def r(t):
    if t < 7: return u("bhiqfd"[t - 1])
    if t == 8: return raw()
    if t == 9: k = u("b"); return k, [r(k) for _ in range(u("i"))]
    if t == 10:
        o = {}
        while (k := u("b")): n = raw(); o[n] = (k, r(k))
        return o
    return [u({7: "b", 11: "i", 12: "q"}[t]) for _ in range(u("i"))]
def s(v): return struct.pack(">H", len(v)) + v
def e(t, v):
    if t < 7: return struct.pack(">" + "bhiqfd"[t - 1], v)
    if t == 8: return s(v)
    if t == 9: return struct.pack(">bi", v[0], len(v[1])) + b"".join(e(v[0], x) for x in v[1])
    if t == 10: return b"".join(struct.pack(">b", k) + s(n) + e(k, x) for n, (k, x) in v.items()) + b"\0"
    return struct.pack(">i", len(v)) + b"".join(struct.pack(">" + {7: "b", 11: "i", 12: "q"}[t], x) for x in v)
assert u("b") == 10; raw(); root = r(10); assert b"\x0a\x00\x00" + e(10, root) == b, "relecture différente"
D = root[b"Data"][1]; D.pop(b"Player", None); S = lambda t: t.encode()
D[b"LevelName"] = (8, S("Catalogue des bâtiments")); D[b"GameType"] = (3, 1); D[b"allowCommands"] = (1, 1); D[b"Time"] = (4, 0); D[b"DayTime"] = (4, 6000); D[b"LastPlayed"] = (4, int(time.time() * 1000)); D[b"SpawnX"] = (3, 12); D[b"SpawnY"] = (3, -60); D[b"SpawnZ"] = (3, 0); D[b"SpawnAngle"] = (5, -90.0); D[b"raining"] = (1, 0); D[b"clearWeatherTime"] = (3, 10000000)
D[b"DataPacks"][1][b"Enabled"] = (9, (8, [b"vanilla", b"mod_data", b"file/catalogue_batiments.zip"])); D[b"ScheduledEvents"] = (9, (0, []))
for k, v in ((b"doDaylightCycle", b"false"), (b"doWeatherCycle", b"false"), (b"doMobSpawning", b"false"), (b"doFireTick", b"false"), (b"randomTickSpeed", b"0"), (b"spawnRadius", b"0")): D[b"GameRules"][1][k] = (8, v)
assert not dst.exists(), "ce monde existe déjà"; (dst / "datapacks").mkdir(parents=True); shutil.copy(pack, dst / "datapacks/catalogue_batiments.zip"); (dst / "level.dat").write_bytes(gzip.compress(b"\x0a\x00\x00" + e(10, root))); print("monde créé", dst, list(dst.rglob("*")))
