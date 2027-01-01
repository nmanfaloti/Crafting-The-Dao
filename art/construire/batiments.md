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

## Maison blanche du Huizhou

Code : `blanche()` dans [pieces.py](../../tools/sectes/familles/pieces.py). De 17 à 27 de large, 13 ou 15 de profond, étages de 5. `face="n"` la tourne vers le nord.

1. **Murs** clairs sur un rang de pierre, sablière de bois sous le toit.
2. **Toit visible**, à deux pans, en pente douce (1 bloc tous les 2). Il dépasse de 2 blocs devant et derrière. Faîte noir.
3. **Deux pignons seulement**, un à chaque bout, en trois marches qui suivent la pente. Ils débordent de 2 blocs des façades. Jamais de mur dentelé au milieu : cela fait un château fort.
4. **Galerie de bois** au milieu : poteaux, balcon à balustrade, panneaux clairs et treillis. La porte est dessous, à l'ombre.
5. **Fenêtres en paires**, symétriques, à la même place aux deux étages, encadrées de bois, sous une visière de tuiles.
6. **Les quatre faces sont travaillées** : voir « Côtés et arrière ».
7. Par deux sur une terrasse : une grande et une petite. Devant, 8 blocs d'herbe ; au bout, un sapin.

### Côtés et arrière

![Une maison vue de côté](images/maison-cotes.png)

Un mur nu de plus de 5 × 5 blocs est un défaut, **même derrière**. En montagne, on voit les côtés plus souvent que la façade.

1. **Poteaux sortis d'un bloc** devant le mur, tous les 4 ou 5 blocs, toujours aux coins. C'est l'ombre qui fait le relief, pas la couleur.
2. **Poutre et auvent de tuiles** entre les deux étages : la hauteur est coupée en deux.
3. **Une fenêtre par travée**, encadrée de bois, alignée d'un étage à l'autre.
4. **Soubassement** de pierre et haie basse au pied.
5. **Haut du pignon** : deux poteaux montent jusqu'en haut et tiennent une claire-voie. Jamais de grand triangle vide.
6. L'auvent et les poteaux ne dépassent que d'un bloc : ils ne mordent pas sur les chemins.

Code : `pan()` dans `blanche()`. Pour juger une maison **seule**, sous quatre angles, en vingt secondes : `essais/maisons.py`. On ne reconstruit pas toute la montagne pour ça.

### Plusieurs maisons sur une grande dalle

- Deux ailes **en miroir** autour du bâtiment principal.
- Entre deux maisons : jardin clos de 11 de large, mur blanc, porte ronde de 5.
- Devant : allée de 8, puis parterres bordés de pierre (sapins, rocher, lanterne, épée), puis 3 blocs libres avant le parapet.

## Coins de toit en tuiles du mod

Les tuiles en pente ne se raccordent que sur une ligne droite, à la même hauteur. Avec `q.lisse = True`, `toit()` pose une pente sur le bord droit, et une tuile **pleine** dans les coins relevés et sur les arêtes.

## Porte

Elle regarde une rue, une cour ou la place. Devant elle, 5 blocs de sol plat. Son point de départ de chemin est à `demi-profondeur + 5` du centre.

## Intérieur

- Sol d'une autre matière que le mur, plafond de bois, lanternes tous les 5 blocs.
- Meubles contre les murs selon le rôle (table `THEME`), un ensemble au milieu, le passage de la porte libre.
- Escaliers alternés d'un coin à l'autre, pour que l'un ne bouche pas l'autre.
- Panneau avec le nom du lieu à côté de la porte.

## Couleurs d'une secte

Une matière de toit, une de mur, une de bois, une d'accent. Proportion 60 / 30 / 10. L'or reste sous 2 % : bord du toit du hall, enseigne, bouts de mât.

## Sources

- [CraftDex](https://craftdex.net/fr/articles/the-architecture-of-builds) : ne pas mettre murs et poteaux sur le même plan.
- [Minecraft Wiki](https://minecraft.wiki/w/Tutorial%3ARoof_construction_guidelines), [style Hui](https://en.wikipedia.org/wiki/Hui_Style_architecture).
