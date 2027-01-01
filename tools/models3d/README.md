# Modèles 3D (Blender)

Les **chaudrons** sont en pixels de Minecraft (16 par bloc) : `pixel_pots.py` les dessine couche par couche, et ne prend dans les
modèles lisses que les pièces sculptées (dragons, pattes, phénix), découpées par `voxel.py`. Pour les refaire :

    blender -b -P tools/models3d/run.py -- bronze jade dragon bronze_cauldron_leg jade_cauldron_leg   # modèles lisses
    (copier les .obj et .png obtenus dans build/models3d/cauldron et build/models3d/block)
    python tools/models3d/pixel_pots.py

**La fiole, le coffret, le parchemin et le brasero à flamme** sont aussi en pixels : `python tools/models3d/pixel_items.py`, sans Blender.
Un habillage de brasero = une ligne dans `CASINGS`. Les scripts `item_vial.py`, `item_casket.py` et `item_scroll.py` font les anciennes
versions lisses : les relancer écraserait celles en pixels.

**Les objets des formations** : pareil, avec `python tools/models3d/formation_items.py` (Traité et Livre de Cultivation) et `formation_plans.py` (plans : un
symbole et une couleur par formation, une entrée dans `PLANS`). La Pierre du Vide est un cristal lisse, fait par `void_crystal.py` ;
le shader `void_crystal` dessine le vide à l'intérieur.
Le guerrier de l'Armée de Marionnettes, avec sa statue : `python tools/models3d/formation_puppet.py`.

**Le Souverain** de la percée vers Dao Refinement : `python tools/models3d/sovereign.py`, en grandes pièces (`boxes.py`) ; `SovereignPainter` les assemble et les anime.

**L'œil du ciel** (la même percée, et la Tribulation en violet) : `python tools/models3d/celestial_eye.py` ; `EyePainter` l'ouvre et le fait regarder.

**Le juge de la Tribulation** (percée 9→10) : `python tools/models3d/thunder_judge.py` ; `JudgePainter` éveille ses tambours et abat son marteau.

**La figure céleste de Mahayana** (sans visage, huit bras) : `python tools/models3d/celestial.py` ; `CelestialPainter` l'assemble et l'anime.

**Les ailes de Mahayana** : `python tools/models3d/mahayana_wings.py`, trois os et cinq sortes de plumes ; `WingsPainter` les ouvre, les fait battre et les disperse.

**Le reste** (monture de la Percée) : vrais maillages lisses, sculptés par script dans Blender. Chaque modèle existe en deux versions : une détaillée (jusqu'à
200 000 faces), d'où l'on cuit reliefs, reflets et ombres dans une texture, et une légère, la seule que le jeu dessine.

    blender -b -P tools/models3d/run.py -- <modèle>... [--look <dossier>] [--draft]
    python tools/models3d/motifs.py             # après un changement d'ornement

Modèles : `bronze`, `jade`, `dragon` (chaudrons formés, avec une version lointaine), les blocs de `cauldron_blocks.py`,
`vial`, `casket`, `scroll`, et `pill_<famille>`.

| Fichier | Rôle |
|---|---|
| `ctd3d.py` | formes, matières, cuisson, export |
| `spirits.py` | formes dessinées par le shader `spirit` : dragon, arbre, cristaux, pétale de lotus, tigre des Peng |
| `creatures.py` | dragons, masques de lion, pattes, phénix, flammes |
| `cauldron_*.py`, `item_*.py` | un modèle par fichier, inscrit dans `MODELS` |
| `PILLS_BRIEF.md` | consignes pour ajouter une pilule |

Collisions : `pixel_pots.py` écrit aussi, au pixel près, celles des chaudrons formés (`cauldron_tier`, couvercle ouvert ou fermé)
et celles des blocs seuls (`data/ctdmod/block_shape`).

Côté jeu : une texture dont le `.mcmeta` dit `"blur": false` garde ses pixels nets et son maillage est ombré comme un bloc. `client/mesh` (lecture et dessin des maillages, `assets/ctdmod/models/mesh`), `client/look` (aspect d'un item :
maillage + couches d'aura, `assets/ctdmod/item_looks`), `client/vfx/Aura` et le shader `aura` (effets).
Les blocs passent par le chargeur OBJ de NeoForge (`models/block/sculpted`).
