"""Who wears what in the villages: one outfit for each trade, in three cuts, with trousers or a skirt."""
from notables import ROLES
from raiders import RAIDERS
from wardrobe import *  # noqa: F403
from wardrobe import Cut, rgb

CUTS = ("plain", "warm", "light")
C = {name: rgb(code) for name, code in dict(
    hemp="#CDBB97", ochre="#BC8A3E", clay="#A2583A", moss="#6C7E45", pine="#3F6A52", jade="#3E8C74", sea="#3F6E8C", sky="#8FB4CC", night="#33456B", plum="#7A4668",
    rose="#CC7F86", red="#A8383A", wine="#6E2C35", ash="#8A8880", stone="#6B6E74", coal="#3B3A40", milk="#E9E2D0", teal="#2F5F66").items()}


def suit(top, bottom, trim, ribbon=None, skirted=None):
    """@param skirted the colour of the skirt, when it is not that of the trousers"""
    def make(cut, woman):
        lower = skirt(cut, C[skirted or bottom], C[trim]) if woman else trousers(cut, C[bottom])
        return lower + jacket(cut, C[top], C[trim], C[ribbon or trim]) + sleeves(cut, C[top], C[trim])
    return make


def gown(colour, trim, sash):
    return lambda cut, woman: robe(cut, C[colour], C[trim], C[sash], 1 if woman else 2.4)


# what is worn, then what goes over it, then the hat
TRADES = {
    "none": (suit("milk", "hemp", "ash", "sea", "sea"), lambda cut: [], None),
    "nitwit": (suit("moss", "hemp", "ochre", "ochre"), lambda cut: belt(tone(STRAW, -1)), None),
    "farmer": (suit("hemp", "ochre", "clay", None, "clay"), lambda cut: vest(cut, C["moss"], C["ochre"]) + basket((C["ochre"], C["moss"], rgb("#E08A3C"), C["ochre"], C["moss"])), straw_hat),
    "fisherman": (suit("sky", "teal", "night", None, "teal"), lambda cut: belt(tone(STRAW, -2)) + fish(), straw_hat),
    "shepherd": (suit("clay", "hemp", "milk"), lambda cut: vest(cut, rgb("#EFE6D2"), C["ash"], True, 12.4) + satchel(LEATHER), lambda: headband(C["clay"])),
    "fletcher": (suit("pine", "ash", "ochre", None, "pine"), lambda cut: belt(LEATHER, GOLD) + quiver(rgb("#E8E2D4")), lambda: headband(C["pine"])),
    "butcher": (suit("milk", "stone", "red", None, "wine"), lambda cut: apron(rgb("#9C4A3C")) + cleaver(), lambda: kerchief(C["red"])),
    "leatherworker": (suit("ochre", "coal", "wine", None, "clay"), lambda cut: apron(LEATHER, False) + satchel(tone(LEATHER, 1)), None),
    "mason": (suit("ash", "stone", "milk", None, "stone"), lambda cut: vest(cut, C["stone"], C["ash"]) + belt(LEATHER) + hammer(), lambda: kerchief(C["milk"])),
    "armorer": (suit("coal", "stone", "ochre", None, "coal"), lambda cut: apron(tone(LEATHER, -3)) + gloves(LEATHER) + hammer(), lambda: headband(C["milk"])),
    "toolsmith": (suit("teal", "coal", "milk", None, "teal"), lambda cut: apron(tone(LEATHER, 0.5)) + hammer(), lambda: headband(C["ochre"])),
    "weaponsmith": (suit("wine", "coal", "ochre", None, "coal"), lambda cut: apron(tone(LEATHER, -2), False) + gloves(tone(LEATHER, -1)) + tube(tone(INK, 1), GOLD, C["red"]), lambda: headband(C["red"])),
    "librarian": (gown("sky", "night", "night"), lambda cut: book(C["night"]), scholar_hat),
    "cartographer": (gown("teal", "milk", "ochre"), lambda cut: tube(tone(STRAW, 1), C["milk"], C["milk"]), horsehair_hat),
    "cleric": (gown("ash", "wine", "wine"), lambda cut: beads(), None),
    "alchemist": (gown("jade", "ochre", "ochre"), lambda cut: gourd(), scholar_hat),
    "herbalist": (suit("jade", "hemp", "milk", None, "pine"), lambda cut: basket((C["jade"], C["rose"], C["moss"], C["jade"], C["plum"], C["moss"])) + belt(LEATHER), straw_hat),
    "child": (suit("rose", "sky", "ochre", "red", "red"), lambda cut: [], None),
}


def clothes(trade, cut="plain", woman=False):
    """Answers what is on the body, and what is on the head."""
    worn, more, hat = {**TRADES, **ROLES, **RAIDERS}[trade]
    cut = Cut(cut)
    colour = {"none": "sea", "leatherworker": "wine", "cleric": "wine", "nitwit": "moss", "child": "red"}.get(trade, "ash")
    on = hat() if hat else []
    if cut.warm and (hat is None or hat.__name__ == "<lambda>"):
        on = fur_cap(C[colour])
    return worn(cut, woman) + more(cut), on
