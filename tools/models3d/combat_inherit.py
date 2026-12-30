"""
What a weapon does not tell yet, it takes from another one that it looks like, and a learned style from the plain fight of its weapon:
the moments, and what goes with them (their shocks, holds, stomps...). Told as in combat_anims.py.
"""
from combat_moments import borrow

# what is only for those who have learned a style: nobody takes it from another weapon
OWN = ("martial", "secret", "finale", "combo")


def names(anims, style):
    return [name[len(style) + 1:] for name in anims if name.startswith(style + "/") and "/" not in name[len(style) + 1:]]


def inherit(anims, base, style, tables):
    """@param tables what goes with the movements, by their names; those of `style` are completed in place"""
    stance = anims[(style if style + "/stance" in anims else base) + "/stance"][0]
    lacking = [name for name in names(anims, base) if style + "/" + name not in anims and name not in OWN]
    anims |= borrow(anims, base, style, stance, lacking)
    for table in tables:
        for name in lacking:
            if base + "/" + name in table and isinstance(table, dict):
                table.setdefault(style + "/" + name, table[base + "/" + name])      # unless it says otherwise itself
            elif base + "/" + name in table:
                table.add(style + "/" + name)
