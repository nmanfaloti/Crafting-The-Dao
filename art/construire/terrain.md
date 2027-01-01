# Terrain, falaises et murs

Code : `peng()` dans [sectes.py](../../tools/sectes/familles/sectes.py), `talus()` dans [batir.py](../../tools/sectes/familles/batir.py).

Le terrain est une carte `h[x, z]` : la hauteur où l'on pose le pied. On la règle **entièrement** avant de poser un bloc.

## Montagne habitée

- 3 à 5 terrasses, avec 14 blocs entre deux. Chacune est une ellipse déformée par du bruit (amplitude 14 et 5 blocs).
- Bord d'une terrasse : pente de 2,6 blocs par bloc.
- 4 à 6 pitons étroits autour, hauts de 70 à 140, pour fermer le paysage.

- **Tout le tour est bâti**, pas seulement la face de l'entrée. Namgung : 16 terrasses devant, 16 derrière, façades vers la vallée, une porte de chaque côté.
- Derrière la crête, prévoir autant de profondeur que devant (ici 130 blocs de plus) : sur une pente raide, aucune terrasse ne tient.

## Falaise qui n'est pas lisse

1. **Faire serpenter la ligne** : on lit la hauteur à un point décalé, `h'[x, z] = h[x + b1, z + b2]`, où b1 et b2 sont du bruit (amplitude 7 à période 9, plus 3 à période 4). Cela crée des contreforts et des couloirs.
2. **Ne rien décaler** à moins de 7 blocs d'un chemin, de 6 d'un bâtiment, de 2 de l'eau.
3. **Bosses** : environ 1 500 rochers de rayon 1,6 à 3,6, à moitié dans la paroi.
4. **Matières par taches** : une dominante (pierre, 52 %), une seconde (andésite, tuf, 26 %), une claire (diorite, 22 %). Jamais un damier, jamais des bandes régulières.
5. Mousse sur les **replats**, pas en boules collées à la paroi.

## Mur de soutènement au bord d'une place

- Plan droit : c'est un mur bâti, pas une falaise.
- Soubassement de 2 rangs sombres, pilastre tous les 6 blocs en saillie de 1, corniche noire en haut, murette au-dessus.
- Il porte quelque chose : une grande bannière au milieu de chaque pan.

## Rivière et douve

- Le tracé est une ligne brisée ; la largeur varie de 5 à 13 blocs, selon du bruit.
- Fond en cuvette : 1 bloc au bord, 5 au milieu.
- Même niveau d'eau partout. Rive au moins 1,6 bloc au-dessus.
- Un bloc de fond sur trois est du sable ou de l'andésite.

## Végétation

- Bambous en **bosquets** (bruit à période 15), jamais semés partout.
- Herbes sur 20 % des blocs d'herbe. Aucun arbre à moins de 3 blocs d'un chemin.
- Un seul arbre géant par secte ([fiche](arbre-geant.md)).

## Source

[minecraft.net](https://www.minecraft.net/en-us/article/tutorial--tips-for-landscaping-and-terraforming) : 7 blocs alignés au plus dans la nature.
