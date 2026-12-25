"""The words the movements of the fight are told with: see combat_anims.py."""


def move(seconds, ease="smooth", **changes):
    return seconds, ease, changes


def rest(seconds):
    """Back to where the first movement of the weapon starts from."""
    return seconds, "smooth", None


def borrow(anims, base, style, stance, names, without=("hand_r", "blade")):
    """
    Movements of a style that another one makes too, from its own stance and back to it. A dodge leaves the weapon where that stance holds
    it: it does not tell what is in `without`.
    """
    out = {}
    for name in names:
        first, loops, steps = anims[base + "/" + name]
        if name.startswith("dodge"):
            steps = [(seconds, ease, changes and {k: v for k, v in changes.items() if k not in without}) for seconds, ease, changes in steps]
        out[style + "/" + name] = (first.replace(base + "/", style + "/") if isinstance(first, str) else stance, loops, steps)
    return out
