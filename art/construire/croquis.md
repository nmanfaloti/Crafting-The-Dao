# Suivre un croquis accepté

![Namgung : le croquis à gauche, le jeu à droite](images/croquis-jeu.png)

Un croquis accepté est un **plan**, pas une inspiration. Namgung v1 avait la bonne idée mais pas les bonnes formes : lame beige, toits verts, anneau oublié, montagne en boule. Refusée.

## Méthode

1. **Mesurer en pixels** chaque élément : largeur de la lame, longueur, garde, sommets, maisons.
2. **Choisir un seul étalon**, l'élément principal. Tout le reste est un multiple de lui. Namgung : lame de 37 blocs ; garde 5,3 fois plus large ; sommets aux trois quarts de la lame.
3. **Lister tout ce qu'on voit**, même petit : balcons, sceaux, gland, sapins. Un oubli se remarque tout de suite.
4. **Relever les couleurs**, puis chercher le bloc le plus proche **à l'écran**, pas par son nom.
5. **Donner une profondeur** : le croquis est une face. On place les terrasses en avant ou en arrière pour que, de face, elles tombent au même endroit.
6. **Comparer** : même point de vue, côte à côte, avant de poser un bloc.

## Couleurs trompeuses

| On veut | À éviter | À prendre |
|---|---|---|
| Bleu nuit (toit) | `dark_prismarine` : vert | `lapis_block`, rayé de `blue_concrete` |
| Acier clair | `light_gray_concrete` : beige | `white_concrete` d'un côté, `clay` de l'autre |
| Creux de la lame | | `cyan_terracotta` |
| Ligne sombre sur de l'or | cuivre oxydé : vert et rose | `yellow_terracotta` |

Une grande surface à l'ombre vire au brun : des blocs `light` de niveau 15, tous les 4 blocs, au ras de la surface.

## Relief à partir de points

`interpole()` dans [namgung.py](../../tools/sectes/familles/namgung.py) : on donne la hauteur voulue à une cinquantaine de points (terrasses, sommets, bords), et le terrain passe par tous. Plus fidèle qu'une montagne au hasard que l'on aplanit ensuite.
