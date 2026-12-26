# Design des formations

Tout part de `design.py` (formes), de `textures.py` (images des blocs) et de
`circle_textures.py` (runes et cercle de l'Accumulation de Qi) et de `shield_textures.py` (cercle et dôme du Bouclier
Céleste), de `storage_textures.py` (cercle du Stockage) et de `teleportation_textures.py` (cercle de la Téléportation et
Pierre de Vide). `element_textures.py` dessine les runes élémentaires et les runes rares. Chaque autre formation a son script :
`sword_textures.py` (Dix Mille Épées), `gravity_textures.py` (Domaine de Pesanteur), `eye_textures.py` (Œil Céleste
et icônes des effets), `spring_textures.py` (Printemps Éternel), `lotus_textures.py` (Cœur Serein),
`river_textures.py` (Rivière du Temps), `thunder_textures.py` (Neuf Foudres), `phoenix_textures.py` (Nirvana du Phénix),
`blood_textures.py` (Sacrifice de Sang), `labyrinth_textures.py` (Labyrinthe des Huit Trigrammes), `mist_textures.py`
(Brume d'Illusion), `prison_textures.py` (Prison des Cinq Éléments) `veil_textures.py` (Dissimulation),
`extermination_textures.py` (Extermination des Immortels), `protection_textures.py` (Grande Protection de Secte),
`source_textures.py` (Source Spirituelle), `puppet_textures.py` (Armée de Marionnettes), `phantom_textures.py`
(Mur Fantôme) et `fusion_textures.py` (liens et sceaux des fusions, Épée du Jugement, Étoile Noire). Les autres fusions ont
`storm_textures.py` (Tempête d'Épées, Phénix Gardien, Colosse Céleste) et `faces_textures.py` (Mille Visages, Armée de Sang),
`seasons_textures.py` (Lotus du Dao, Quatre Saisons) et `grain_textures.py` (Monde dans un Grain de Sable). Le guerrier est
sculpté par `tools/models3d/formation_puppet.py`. Le livre guide et la Pierre du Vide sont faits par `tools/models3d/formation_items.py`.
Après une modification :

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
