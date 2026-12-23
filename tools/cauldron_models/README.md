# Modèles des chaudrons formés

- `cauldrons.py` (à lancer dans Blender, via `formed_lib.py`) : construit les modèles Bronze, Jade et Dragon (corps + couvercle), les exporte dans `models/block/formed/` et écrit les boîtes de collision dans `data/ctdmod/ctdmod/cauldron_tier/`.
- `bake_bronze.py` (Python + Pillow) : peint la texture du Bronze et réécrit les UV de ses modèles. À relancer après chaque export du Bronze.
- `motifs.py` : motifs pixel art (spirale, méandre, écailles).
