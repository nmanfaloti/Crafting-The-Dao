"""
The scythe, and the harvest, a style of it. Told as in combat_anims.py. What is not told here comes from the weapon in BASES: see combat_inherit.py.
"""
PLAIN = "scythe"
STYLE = "scythe/harvest"

ANIMS = {}
# from which style another one takes what it does not tell, in this order
BASES = [("spear", PLAIN)]
# what goes with the movements, by their full names: see combat_anims.py
HOLDS, STOMPS, CUTS, SHOCKS, SWINGS, FISTS, GRIPS, IMPACTS, SLASHES = {}, {}, {}, {}, {}, {}, {}, {}, {}
PIERCES = set()
