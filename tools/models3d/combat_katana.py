"""
The katana, and the sheathed lightning, a style of it. Told as in combat_anims.py. What is not told here comes from the weapon in BASES: see combat_inherit.py.
"""
PLAIN = "katana"
STYLE = "katana/lightning"

ANIMS = {}
# from which style another one takes what it does not tell, in this order
BASES = [("sword", PLAIN)]
# what goes with the movements, by their full names: see combat_anims.py
HOLDS, STOMPS, CUTS, SHOCKS, SWINGS, FISTS, GRIPS, IMPACTS, SLASHES = {}, {}, {}, {}, {}, {}, {}, {}, {}
PIERCES = set()
