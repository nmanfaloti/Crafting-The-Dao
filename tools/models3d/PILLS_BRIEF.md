# Modéliser une pilule (consignes communes)

> La plupart des pilules sont des boules faites par le shader `aura` (effets `cosmos`, `nectar`, `whirlpool`, `lotus`, `venom`,
> `dragon`), sans maillage : c'est le style préféré. Ce qui suit ne sert que pour une pilule qui a un vrai volume
> (Récupération de Qi, monture de la Percée).

Vraie 3D lisse, faite par script dans Blender, **aucun style voxel / cubique / Minecraft**. Niveau visé : les pilules
des séries d'animation xianxia (matière précieuse, gravures en relief, lumière intérieure). Modèles originaux, inspirés de
l'ambiance des références, pas des copies.

## Fichiers
- `ctd3d.py` : outils (à lire en entier ; NE PAS modifier). `cauldron_bronze.py`, `cauldron_jade.py`, `creatures.py` :
  exemples de matières (`metal`, `jade_material`), de `Part`, de `fuse`, `sweep`, `lathe`, `ball`.
- `motifs/*.png` : reliefs (blanc = relief) : scrolls, goldclouds, meander, clouds, ripples, scales. Pour un autre motif,
  dessiner le sien dans SON script Python à part (Pillow, sur le modèle de `motifs.py`) et l'écrire dans `motifs/`.
- À créer, par pilule : `item_pill_<famille>.py` et les « looks » JSON (voir plus bas). Noms globaux préfixés par la famille
  (tous les scripts partagent le même espace de noms). Ne toucher à aucun autre fichier, ni au Java, ni à Git.

## Modèle
- Centre de la pilule à l'origine, rayon 0.20 à 0.23 bloc ; ce qui dépasse reste à moins de 0.34 du centre.
- Une fonction `<famille>()` qui appelle `clear()` puis `scene()`, et rend une liste de groupes de `Part` (un seul ici) : `return [parts]`.
- Fin de script : `MODELS["pill_<famille>"] = (<famille>, [("pill/<famille>", 512, 0.008, (0, 0, 0), None)])`
  (chemin, taille de texture, extrusion de la cuisson, origine, version lointaine).
- Maillage détaillé (`high`) : aussi fin qu'il faut (jusqu'à ~150 000 faces). Maillage du jeu (`low`) : **350 à 700 faces en tout**,
  silhouette bien ronde (une sphère : `ball(..., detail=3)` = 1280 triangles est trop ; préférer un `lathe` de 24 segments × 12 rangs, soit ~290 quads).
  Tout détail fin va dans la texture (relief par `bump`, gravures par motif) ; seuls les vrais volumes sont en géométrie.
- Motif sur une sphère : u = `m.around(repeat)`, v = latitude (`asin(z/r)/π + 0.5` avec `m.math("ARCSINE", ...)`). Éviter le pincement
  aux pôles (fondu du motif près des pôles, ou projection différente).
- Lumière intérieure : `m.glow(couleur, force)` ; `couleur` peut être un socket (motif × couleur). Seul ce qui doit briller doit
  être non noir : cette émission est cuite à part dans `<chemin>_glow.png` et ajoutée en jeu, plus fort avec le grade. Force 0.5 à 1.5.
- L'image cuite inclut la lumière du studio : contraste net, reflets, creux sombres. Elle doit rester lisible à 48 px.

## Lancer (Blender sans fenêtre, ne pas utiliser la fenêtre Blender ouverte ni la fermer)
    "D:/Blender/blender.exe" -b -P D:/Projets/Crafting-The-Dao/tools/models3d/run.py -- pill_<famille> --look <dossier absolu> [--draft]
`--draft` : seulement l'image du modèle détaillé (rapide). Sans : exporte obj + textures et rend aussi `<nom>_game.png`
(modèle léger avec sa texture cuite, comme en jeu). Lire les images avec l'outil Read, critiquer sans complaisance face aux
références, et recommencer jusqu'à ce que ce soit beau. Filtrer la sortie : `2>&1 | grep -E "EXPORTED|DONE|SKIPPED|Error|line"`.

## Look (aura en jeu)
`src/main/resources/assets/ctdmod/item_looks/<id item>.json` (un fichier par item ; les items à 4 rangs ont 4 fichiers identiques
sauf d'éventuelles nuances de force) :
```json
{ "mesh": "ctdmod:pill/<famille>", "glow": 0.9,
  "layers": [
    {"effect": "glow",  "size": 0.42, "front": -0.05, "color": "#FFB040", "strength": 0.6},
    {"effect": "swirl", "size": 0.40, "front": 0.24, "strength": 0.7, "min_grade": 2} ] }
```
- `size` : demi-côté du carré (bloc) ; max 0.55. `y` : décalage vers le haut. `front` : > 0 = dessiné devant l'objet, avancé vers
  l'œil (≥ rayon de la pilule pour ne pas être coupé) ; ≤ 0 = derrière.
- Sans `color`, la couche prend la couleur du grade (gris, vert, bleu, or). Au moins une couche sans couleur, pour lire le grade.
- `min_grade` 1 à 4 (Mortel, Terrestre, Céleste, Divin) : l'aura doit nettement monter : discrète au grade 1, spectaculaire au 4.
- Effets (voir `src/main/resources/assets/ctdmod/shaders/core/aura.fsh`) : `glow` halo doux, `rays` rayons tournants, `swirl` courants
  d'énergie en spirale, `mist` brume, `flame` flamme d'esprit montante, `threads` filaments d'éclair, `sparks` étincelles,
  `fireball` boule de feu (pour l'intérieur d'une bille de verre), `glass` reflet de bille de verre (size = rayon exact).
- 3 à 6 couches ; la pilule doit rester lisible.

## Rendu final attendu de ta part
Une phrase par pilule (ce qui est modelé, faces du modèle léger, chemins des images `_game.png`), et tout défaut restant.
