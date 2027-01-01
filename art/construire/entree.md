# Entrée d'un grand hall

![Entrée du donjon](images/entree.png)

Code : `portique()` et `tigre_assis()` dans [pieces.py](../../tools/sectes/familles/pieces.py), `special_peng()` dans [batir.py](../../tools/sectes/familles/batir.py).

**Règle** : la porte est l'endroit le plus détaillé du bâtiment. Si une fenêtre est plus belle que la porte, c'est raté.

## Les sept couches, de la place vers la salle

1. **Escalier** de 11 de large, entre deux murets, une vasque allumée de chaque côté en haut.
2. **Esplanade** pavée, large de 53 et profonde de 12, bordée d'une murette.
3. **Gardiens** : deux animaux du clan, 5 × 10 × 8, sur un socle, à 14 blocs de l'axe. Ils regardent celui qui arrive. Ils sont **devant** le passage, sur une avancée de la terrasse, jamais contre le portique.
4. **Tambours de pierre** au pied des marches, à 6 blocs de l'axe.
5. **Portique** : il avance de 3 blocs quand la place manque, 6 sinon. Quatre colonnes, à 4 et 8 blocs de l'axe, sur des bases noires ; des consoles en haut ; son propre toit, **au-dessus** de l'avant-toit du hall.
6. **Enseigne** : 9 × 5, fond noir, un seul caractère doré de 5 × 5, lisible depuis la place.
7. **Porte** : 7 de large, 6 de haut, battants ouverts cloutés, tapis rouge qui entre dans la salle et finit au trône.

## Mesures qui comptent

- Porte : largeur impaire, 1,2 fois la hauteur. Jamais un trou de 3 de large dans un hall de 41.
- Portique : 17 de large pour une façade de 41, soit 40 %.
- Hauteur sous la poutre : 11 blocs, contre 7 pour l'étage. C'est ce saut qui fait « grand ».
- **Jamais de colonne sur l'axe**. Avec un pas de 4, il en tombe souvent une devant la porte : on retire celles à moins de 3 blocs de l'axe.
- L'enseigne ne descend pas à moins de 5 blocs du sol.

## Le passage de côté

Un hall a presque toujours deux salles à ses côtés. Entre le haut de l'escalier et les marches du portique, on garde une **bande libre de 5 blocs**, d'un bord à l'autre de la terrasse. Gardiens, tambours, vasques, murettes : rien n'y pose un bloc.

Erreur de Peng v3 : chaque objet était beau, mais ensemble ils formaient un mur, et on ne pouvait plus aller aux salles voisines. Dessiner les passages **d'abord**, le décor ensuite.

## Types d'entrées

| Type | Forme | Pour qui |
|---|---|---|
| Portique (`baosha`) | Petit toit qui avance devant la porte | Grand hall, temple |
| Portail libre (`paifang`) | 2, 4 ou 6 colonnes, 1 à 5 travées, petits toits, aucune porte | Début d'un axe, entrée de rue |
| Porte-bâtiment (`shanmen`) | Un pavillon que l'on traverse, gardiens à l'intérieur | Entrée d'un temple, d'une secte orthodoxe |
| Sculpture | Gueule, crâne, main, statue | Secte non orthodoxe, famille à animal |
| Cachée | Cascade, mur, arbre creux | Lieu secret |

Une secte en utilise deux ou trois **différents** le long de l'axe, du plus ouvert au plus fermé.

## Entrée sculptée

- On voit la sculpture de face, au bout d'un pont droit.
- La gorge est ronde (largeur 17 à 21, hauteur 12 à 14), avec des côtes tous les 8 blocs et une langue au sol.
- Le fond montre la suite : lumière, escalier, hall.

## Sources

- [Craftdex](https://craftdex.net/fr/articles/the-architecture-of-builds) : élément principal 25 % plus grand, piliers décalés d'au moins 1 bloc du mur, largeurs impaires, palette 60/30/10.
- [China Daily, baosha](https://www.chinadaily.com.cn/a/202311/28/WS65652f02a31090682a5f04d7_3.html) : avancée devant le bâtiment principal.
- [Wikipédia, Paifang](https://en.wikipedia.org/wiki/Paifang) et [Shanmen](https://en.wikipedia.org/wiki/Shanmen) : colonnes, travées, gardiens.

La place exacte des gardiens et les mesures du portique viennent de nos essais.
