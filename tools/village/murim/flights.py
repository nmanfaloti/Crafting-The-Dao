"""Every flight of stairs in a house can be climbed without a jump."""
WAYS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
# shorter ones are steps before a door, or eaves
SHORTEST = 3
GROUND = 1


def way(b, p):
    """The way up of a stair, if this is one."""
    block, props, *_ = b.get(p, ("", {}))
    return props.get("facing", "north") if block.endswith("_stairs") and props.get("half", "bottom") == "bottom" else None


def flights(b, is_open):
    """Those that start from the ground, or from a floor with something over them, as the list of their stairs."""
    top = max(y for _, y, _ in b)
    for (x, y, z) in list(b):
        up = way(b, (x, y, z))
        if not up:
            continue
        dx, dz = WAYS[up]
        if way(b, (x - dx, y - 1, z - dz)) == up:
            continue
        run = [(x, y, z)]
        while way(b, (x + dx * len(run), y + len(run), z + dz * len(run))) == up:
            run.append((x + dx * len(run), y + len(run), z + dz * len(run)))
        inside = not is_open(b, (x - dx, y - 1, z - dz)) and not all(is_open(b, (x, h, z)) for h in range(y + 3, top + 1))
        if len(run) >= SHORTEST and is_open(b, (x, y + 1, z)) and is_open(b, (x, y + 2, z)) and (inside or y == GROUND):
            yield up, run


def ease(b, is_open):
    """Turns the first stair to where one can come from when something is right before it, and adds a last one when the floor is higher. Answers what is still wrong."""
    wrong = []
    walks = lambda x, y, z: is_open(b, (x, y, z)) and is_open(b, (x, y + 1, z)) and (y == GROUND or not is_open(b, (x, y - 1, z)))
    for up, run in list(flights(b, is_open)):
        (x, y, z), (dx, dz) = run[0], WAYS[up]
        a, h, c = run[-1]
        if not any(is_open(b, (p, h + 1, q)) and not is_open(b, (p, h, q)) for p, q in ((a + dx, c + dz), (a + dz, c + dx), (a - dz, c - dx)) if way(b, (p, h, q)) != up):
            last = (a + dx, h + 1, c + dz)
            if is_open(b, (a + dx, h + 2, c + dz)):
                b[last] = b[run[-1]]
            else:
                wrong.append(f"no landing {a} {h} {c}")
        if way(b, (x + dz, y, z + dx)) == up or way(b, (x - dz, y, z - dx)) == up:
            continue  # a wide one: another stair may be free
        if not walks(x - dx, y, z - dz):
            sides = [side for side, (ax, az) in WAYS.items() if ax * dx + az * dz == 0 and walks(x - ax, y, z - az)]
            if sides:
                b[run[0]] = (b[run[0]][0], {**b[run[0]][1], "facing": sides[0]}, *b[run[0]][2:])
            else:
                wrong.append(f"no foot {x} {y} {z}")
        wrong += [f"head {a} {h} {c}" for a, h, c in run if not (is_open(b, (a, h + 1, c)) and is_open(b, (a, h + 2, c)))]
    return wrong
