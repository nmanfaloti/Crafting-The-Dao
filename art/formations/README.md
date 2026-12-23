# Design des formations

Tout part de `design.py` (formes), de `textures.py` (images des blocs) et de
`circle_textures.py` (runes et cercle de l'Accumulation de Qi) et de `shield_textures.py` (cercle et dôme du Bouclier
Céleste), de `storage_textures.py` (cercle du Stockage) et de `teleportation_textures.py` (cercle de la Téléportation et
Pierre de Vide). Après une modification :

```
python textures.py
python circle_textures.py
python shield_textures.py
python storage_textures.py
python teleportation_textures.py
python export_models.py
blender -b --factory-startup -P blender_scene.py -- blend
```

`formations.blend` sert à voir et essayer le design animé. Un changement fait à la main dans Blender n'est pas exporté
vers le mod : il faut le reporter dans `design.py`.
