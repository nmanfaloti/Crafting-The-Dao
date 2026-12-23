# Design des formations

Tout part de `design.py` (formes) et de `textures.py` (images). Après une modification :

```
python textures.py
python export_models.py
blender -b --factory-startup -P blender_scene.py -- blend
```

`formations.blend` sert à voir et essayer le design animé. Un changement fait à la main dans Blender n'est pas exporté
vers le mod : il faut le reporter dans `design.py`.
