# Modèles 3D (Blender)

Vrais maillages lisses, sculptés par script dans Blender. Chaque modèle existe en deux versions : une détaillée (jusqu'à
200 000 faces), d'où l'on cuit reliefs, reflets et ombres dans une texture, et une légère, la seule que le jeu dessine.

    blender -b -P tools/models3d/run.py -- <modèle>... [--look <dossier>] [--draft]
    python tools/models3d/collision.py          # après un changement de forme d'un chaudron
    python tools/models3d/motifs.py             # après un changement d'ornement

Modèles : `bronze`, `jade`, `dragon` (chaudrons formés, avec une version lointaine), les blocs de `cauldron_blocks.py`,
`vial`, `casket`, `scroll`, et `pill_<famille>`.

| Fichier | Rôle |
|---|---|
| `ctd3d.py` | formes, matières, cuisson, export |
| `creatures.py` | dragons, masques de lion, pattes, phénix, flammes |
| `cauldron_*.py`, `item_*.py` | un modèle par fichier, inscrit dans `MODELS` |
| `PILLS_BRIEF.md` | consignes pour ajouter une pilule |

Côté jeu : `client/mesh` (lecture et dessin des maillages, `assets/ctdmod/models/mesh`), `client/look` (aspect d'un item :
maillage + couches d'aura, `assets/ctdmod/item_looks`), `client/vfx/Aura` et le shader `aura` (effets).
Les blocs passent par le chargeur OBJ de NeoForge (`models/block/sculpted`).
