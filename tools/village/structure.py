"""Writes structure files: shared by what is built for villages."""
import gzip
import struct
from pathlib import Path

OUT = Path(__file__).parents[2] / "src/main/resources/data/ctdmod/structure/village"
DATA_VERSION = 3955  # 1.21.1


def jigsaw(name, pool, final_state, joint):
    return {"id": "minecraft:jigsaw", "name": f"minecraft:{name}", "target": f"minecraft:{name}", "pool": pool,
            "final_state": final_state, "joint": joint}


# NBT

def text(s):
    b = s.encode()
    return struct.pack(">H", len(b)) + b


def tag(value):
    """(type id, payload)"""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, text(value)
    if isinstance(value, dict):
        out = b""
        for k, v in value.items():
            t, p = tag(v)
            out += bytes([t]) + text(k) + p
        return 10, out + b"\0"
    items = [tag(v) for v in value]
    return 9, bytes([items[0][0] if items else 0]) + struct.pack(">i", len(items)) + b"".join(p for _, p in items)


def save(path, size, blocks):
    palette, entries = [], []
    for pos, (name, props, nbt) in sorted(blocks.items(), key=lambda b: (b[0][1], b[0])):
        state = {"Name": name, **({"Properties": props} if props else {})}
        if state not in palette:
            palette.append(state)
        entries.append({"pos": list(pos), "state": palette.index(state), **({"nbt": nbt} if nbt else {})})
    root = {"DataVersion": DATA_VERSION, "size": list(size), "palette": palette, "blocks": entries, "entities": []}
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(b"\x0a" + text("") + tag(root)[1], mtime=0))
