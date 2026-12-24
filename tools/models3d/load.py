"""Loads every modelling script in Blender:  exec(open(".../tools/models3d/load.py").read(), globals())"""
import glob
import os
import traceback

_D = "D:/Projets/Crafting-The-Dao/tools/models3d/"
for _f in ["ctd3d.py", "creatures.py", "spirits.py"]:
    exec(compile(open(_D + _f, encoding="utf-8").read(), _f, "exec"), globals())
for _f in sorted((os.path.basename(p) for p in glob.glob(_D + "cauldron_*.py") + glob.glob(_D + "item_*.py")),
                 key=lambda f: (f == "cauldron_blocks.py", f)):
    try:                                       # one broken model must not stop the others
        exec(compile(open(_D + _f, encoding="utf-8").read(), _f, "exec"), globals())
    except Exception:
        print("SKIPPED", _f)
        traceback.print_exc()
