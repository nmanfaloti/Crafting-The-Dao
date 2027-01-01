# Cascade

![Cascade en trois paliers](images/cascade.png)

Code : `cascade()` dans [pieces.py](../../tools/sectes/familles/pieces.py).

## Pourquoi une cascade est laide

| Défaut | Ce qu'on voit | Remède |
|---|---|---|
| Un seul plan d'eau vertical | « On a juste posé des blocs d'eau » | Trois paliers qui avancent |
| Bords droits | Un rectangle bleu dans un mur gris | Bord du rideau qui ondule, rochers qui dépassent |
| Même largeur en haut et en bas | Un ruban | 7, puis 11, puis 15 blocs |
| Deux boules de roche en haut | Des cornes | Rochers de tailles différentes, à chaque palier |
| Bassin plat | Une piscine | Bassin rond, profond sous la chute, rochers, rive cassée |

## Comment la nature fait

La roche dure du bord résiste. La roche tendre dessous se creuse. Le bord finit par tomber, et ses blocs restent au pied. Il faut donc montrer : **un bord qui avance, un creux dessous, des rochers en bas**.

## Mesures (chute de 42 blocs)

| Palier | Hauteur sous le sommet | Demi-largeur | Avancée depuis la falaise | Décalage de côté |
|---|---|---|---|---|
| 1, haut | 0 | 3 | 1 | 0 |
| 2, milieu | 10 | 5 | 5 | 1 |
| 3, bas | 24 | 7 | 10 | −1 |

- Chaque chute est plus haute que celle du dessus : 10, 14, 18.
- Chaque palier est plus large que celui du dessus d'au moins 2 blocs de chaque côté : l'eau tombe toujours dans le bassin suivant.
- Pour une seconde cascade proche, changer les nombres. Deux cascades jumelles se remarquent. Exemple : `(0, 2, 0, 1), (15, 5, 2, 5), (28, 7, 0, 9)`.
- Bassin du bas : rayon = demi-largeur + 6, profondeur de 5 sous la chute et de 1 au bord.
- Le bâtiment le plus proche est à 10 blocs au moins du bord du haut.

## Étapes

1. **Ligne du bord** de chaque palier : `avancée + 1,3·sin(0,55x) + 0,8·sin(1,3x)`, arrondie. Entre deux colonnes voisines, 1 bloc d'écart au plus, sinon l'eau fuit.
2. **Massif de roche** derrière cette ligne, sur 17 blocs de chaque côté, qui s'amincit en s'éloignant.
3. **Creux** sous chaque bord : on retire `2,2·sin(π·t)`, t allant de 0 (palier du dessous) à 1 (bord).
4. **Bassins** : fond de roche, une couche de sources (`level=0`), fermée à l'arrière et sur les côtés.
5. **Rochers qui fendent l'eau** : une ou deux colonnes du bord remplacées par de la roche. L'eau tombe en plusieurs rideaux.
6. **Rideau** : une seule épaisseur d'eau tombante (`water[level=8]`), un bloc devant le bord, jusqu'au bassin suivant.
7. **Pied** : sable des âmes, puis `bubble_column[drag=false]` jusqu'à la surface. L'eau bouillonne vraiment.
8. **Rochers au pied** : cinq, de rayons 1,5 à 2,7, jamais alignés.
9. **Mousse** sur les replats seulement, environ 4 sur 10.

## Où va l'eau ?

Une cascade sans suite est un défaut, même belle. Après le bassin :

- un **étang** : ellipse de 18 × 15 déformée par du bruit, 1 bloc de fond au bord et 4 au milieu, au même niveau que le bassin ;
- joncs sur 3 blocs de rive sur 10, nénuphars sur 7 cases d'eau sur 100, rochers de tailles différentes ;
- deux étangs séparés par un escalier communiquent par une **arche** de 5 de large sous les marches.

## Eau : trois règles

- Une source (`level=0`) coule vers tout voisin vide. Il lui faut un fond et des bords.
- L'eau tombante (`level=8`) ne s'étale pas tant qu'elle a de l'eau sous elle.
- Jamais de source dans un rideau.

## Contrôle

- Le journal dit `eau ouverte 0` et `rebords ajoutés 0`.
- La comparaison avec le monde dit `eau hors du plan` proche de 0.
- Photo du pied, à hauteur de joueur : on voit les trois paliers et au moins deux rideaux séparés.

## Sources

- [WARP Graphics](https://warp-graphics.com/how-to-build-the-perfect-minecraft-waterfall-a-complete-design-building-guide/) : 3 à 5 plateformes, bassin plus profond sous la chute.
- [Oreate](https://archive.oreate.ai/column/master-your-minecraft-waterfall-build-secrets-to-natural-cascades) : falaise en escalier irrégulier, palette de 4 à 5 blocs.
- [Wikipédia, Waterfall](https://en.wikipedia.org/wiki/Waterfall) : roche dure, creux, chute à paliers, chute fendue.

Les mesures du tableau et la colonne de bulles viennent de nos essais.
