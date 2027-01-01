# Arbre géant en parasol

![Acacia géant au-dessus du donjon](images/arbre.png)

Code : `parasol()` dans [pieces.py](../../tools/sectes/familles/pieces.py).

**Un arbre immense vaut mieux que quatre petits.** Il coiffe le hall, il donne une silhouette à la secte et il se voit de l'entrée.

## Mesures (hall de 41 × 29, haut de 75)

| Partie | Mesure |
|---|---|
| Hauteur | 95 blocs : la couronne passe 10 blocs au-dessus du faîte |
| Couronne | environ 110 blocs de large, **plus large que l'arbre n'est haut** |
| Tronc | rayon 7,6 en bas, 4 à la fourche |
| Racines | 8, longues de 4 à 11 blocs après le tronc, toutes différentes |
| Charpentières | 10, elles partent entre 66 % et 98 % du tronc |
| Plateaux de feuilles | 10, rayons 16 à 27, hauteurs étagées sur 23 blocs |
| Épaisseur d'un plateau | 2 à 4 blocs |

## Étapes

1. **Place du tronc** : à côté du hall, à 3 blocs au moins des avant-toits. Il penche vers le hall.
2. **Tronc** : 5 points reliés par une courbe (Catmull-Rom), en S léger. Il s'affine de moitié et s'évase sur les 6 premiers blocs.
3. **Racines** : elles partent à 4–7 blocs de haut et plongent dans le sol. Une longue, des moyennes, des moignons.
4. **Charpentières** : raides d'abord (la moitié de la montée dans le premier quart), puis couchées. C'est ce qui fait l'acacia.
5. **Branchettes** : 5 en étoile sous chaque plateau. On les voit d'en dessous.
6. **Plateaux** : dessous **plat**, dessus légèrement bombé, bord grignoté par du bruit.
7. **Trous** : au bord seulement (16 % des blocs). Le cœur reste plein. Le ciel passe **entre** les plateaux.

Matières : `acacia_wood` (gris, écorce sur les six faces), feuilles `acacia_leaves` 6 pour `oak_leaves` 1, toujours `persistent=true`.

## Erreurs

- Une boule de feuilles sur un poteau.
- Des plateaux tous à la même hauteur : on dirait un toit.
- Un tronc droit, ou un tronc qui traverse un avant-toit.
- D'autres petits arbres autour : ils cassent l'échelle. Rien à moins de 22 blocs.

## Sources

- [Minespecs](https://minespecs.com/blog/custom-trees-guide/) : tronc qui s'affine, branches à 50–60 % de la hauteur, jamais symétriques, amas décalés de 2 à 4 blocs, acacia en plateau fin.
- [MC Build Grid](https://mcbuildgrid.com/builds/fantasy-tree) : tronc qui tourne, quatre grosses branches.
