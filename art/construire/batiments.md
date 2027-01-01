# Bâtiments

Code : `palais()` et `toit()` dans [maquette.py](../../tools/sectes/familles/maquette.py), `maison()` et `meubler()` dans [batir.py](../../tools/sectes/familles/batir.py).

## Gabarits (largeur × profondeur, étages)

| Rôle | Taille | Étages |
|---|---|---|
| Grand hall | 41 × 29 | 5 |
| Salle des ancêtres, du conseil | 17 à 19 × 15 à 17 | 2 |
| Tour d'un maître | 13 à 17 | 3 à 5 |
| Dortoir | 15 à 21 × 13 à 19 | 3 |
| Réfectoire, marché | 23 à 27 × 13 | 2 |
| Maison, réserve | 13 à 21 × 11 à 15 | 1 à 2 |

Largeur et profondeur **impaires**. Étage de 6 blocs, 7 pour le hall. Une secte moyenne en compte 25, avec au moins 100 lits.

## Un étage, de bas en haut

1. **Socle** de 2 blocs, 2 de plus que les murs, marches de 7 de large devant la porte.
2. **Galerie** : colonnes tous les 4 blocs, à 1 bloc **devant** le mur. Aucune devant la porte.
3. **Mur** : poteau tous les 4 blocs ; entre deux, panneau clair (lumière) 55 fois sur 100, sinon treillis.
4. **Consoles** de bois sous le toit, une sur deux.
5. **Toit** : il dépasse de 4 blocs. Montée `0,34·u + 0,052·u²` (u = distance au bord) : doux au bord, raide en haut. Coins relevés de 1 à 3 blocs.
6. Étage suivant : 2 blocs de moins de chaque côté.
7. Une lanterne à chaque coin.

## Porte

Elle regarde une rue, une cour ou la place. Devant elle, 5 blocs de sol plat. Son point de départ de chemin est à `demi-profondeur + 5` du centre.

## Intérieur

- Sol d'une autre matière que le mur, plafond de bois, lanternes tous les 5 blocs.
- Meubles contre les murs selon le rôle (table `THEME`), un ensemble au milieu, le passage de la porte libre.
- Escaliers alternés d'un coin à l'autre, pour que l'un ne bouche pas l'autre.
- Panneau avec le nom du lieu à côté de la porte.

## Couleurs d'une secte

Une matière de toit, une de mur, une de bois, une d'accent. Proportion 60 / 30 / 10. L'or reste sous 2 % : bord du toit du hall, enseigne, bouts de mât.
