# Les armes : chiffres pour l’équilibrage

Voir aussi : [animations, modèles et effets](animations-modeles-effets.md) · [combat, Qi et clashs](qi-et-clashs.md)

Sept armes de rang mortel existent, chacune avec un style. Les chiffres viennent des fichiers du jeu au 26/12/2026, ce sont tous des réglages provisoires. **20 ticks = 1 seconde.**

## Vue d’ensemble

**Les gantelets font deux fois les dégâts par seconde de l’épée.** Enchaînement léger en boucle, tous les coups touchent :

| Arme | Dégâts par seconde sans style | Avec style |
| --- | --- | --- |
| Gantelets | 22,5 | 19,5 |
| Faux | 12,8 | 12,1 |
| Lance | 11,7 | 12,0 |
| Épée | 11,4 | 15,6 |
| Dagues | 10,8 | 10,7 |
| Katana | 9,5 | 10,2 |
| Arc (une flèche par éventail) | 6,8 | 12,2 |

| Arme | Dégâts | Portée (blocs) | Style | Posture par seconde, sans / avec style | Ce qu’elle fait de mieux |
| --- | --- | --- | --- | --- | --- |
| Épée | 7 | 3,0 à 3,6 | Hirondelle | 23,7 / 26,7 | Polyvalente, entre et sort vite |
| Lance | 7 | 3,6 à 4,4 | Dragon errant | 26,7 / 25,7 | Tient à distance, frappe au sol |
| Gantelets | 9 | 2,4 à 2,8 | Huit Extrêmes | 24,4 / 28,1 | Dégâts au corps à corps |
| Katana | 7 | 3,4 à 4,4 | Éclair au Fourreau | 26,4 / 23,3 | Peu de coups, longs et nets |
| Faux | 8 | 4,0 à 4,4 | Moisson | 25,6 / 22,6 | Balaie large, attire les ennemis |
| Dagues | 5 | 2,9 à 3,1 | Cent Griffes | 29,5 / 29,8 | Brise la posture, très rapide |
| Arc | 7 | 24 (flèche) | Lune Tendue | 13,5 / 25,4 | Seule arme à distance |

- La portée est celle des coups légers. La posture est celle d’un ennemi en garde ; sans garde, il en perd 60 %.
- La vitesse d’attaque affichée sur l’objet ne sert pas en combat : seuls les ticks des coups comptent.
- L’épée démoniaque (rang primordial, 38 dégâts) se bat avec les mêmes coups que l’épée.

## À regarder en premier pour l’équilibrage

1. **Gantelets** : leur avance de dégâts est bien plus grande que ce que coûte leur portée, environ 0,5 bloc de moins que l’épée.
2. **Faux contre lance** : la faux touche plus loin, plus large et plus fort. La lance n’a plus de raison d’être choisie.
3. **Traversée du katana** : 7 dégâts, contre 15 à 36 pour les techniques V des autres armes, au même coût en Qi.
4. **Lune Tendue** : au moins autant de dégâts que l’épée sans style, mais sans jamais s’approcher.
5. **Dagues** : leur coup lourd, leur contre et leur exécution partent d’une arme à 5. Leur vraie force est la posture.
6. **Dernière Moisson** : achève sous 20 % de vie, joueurs compris.
7. **Corps de Montagne** : jusqu’à 79 dégâts, assez pour tuer un Maître (60 de vie) d’un coup. La fiche prévoyait 45 au plus : la secousse du sol touche aussi ceux que la paume vient de frapper. C’est sans doute un oubli à corriger.

## Coup par coup

**Touche** : ticks pendant lesquels l’arme coupe. **Suite** : tick où le coup suivant peut partir. **Posture** : ce que perd un ennemi en garde.

### Épée

| Coup | Touche | Suite | Portée | Posture | Dégâts |
| --- | --- | --- | --- | --- | --- |
| Sans style 1 | 4-6 | 12 | 3,0 | 12 | 7 |
| Sans style 2 | 3-5 | 11 | 3,0 | 12 | 7 |
| Sans style 3 | 3-6 | 12 | 3,0 | 14 | 7 |
| Sans style 4 | 6-9 | 14 | 3,6 | 20 | 7 |
| Lourd | 9-11 | 16 | 3,2 | 40 | 7 |
| Contre | 2-4 | 10 | 3,3 | 30 | 7 |
| Hirondelle 1 | 3-4 | 8 | 3,6 | 10 | 7 |
| Hirondelle 2 | 3-5 | 8 | 3,0 | 10 | 7 |
| Hirondelle 3 | 2-4 | 8 | 3,0 | 10 | 7 |
| Hirondelle 4 (recule) | 2-4 | 7 | 3,2 | 10 | 7 |
| Hirondelle 5 | 3-5 | 14 | 3,8 | 20 | 7 |
| Hirondelle lourd | 10-12 | 19 | 3,2 | 40 | 7 |
| Hirondelle contre | 1-3 | 9 | 3,8 | 30 | 7 |

### Lance

| Coup | Touche | Suite | Portée | Posture | Dégâts |
| --- | --- | --- | --- | --- | --- |
| Sans style 1 | 3-6 | 12 | 3,6 | 14 | 7 |
| Sans style 2 | 3-5 | 10 | 3,6 | 12 | 7 |
| Sans style 3 | 3-6 | 12 | 3,7 | 16 | 7 |
| Sans style 4 | 5-7 | 14 | 3,8 | 22 | 7 |
| Lourd | 10-12 | 18 | 4,6 | 40 | 7 |
| Contre | 2-4 | 10 | 3,8 | 30 | 7 |
| Dragon 1 | 3-5 | 10 | 3,6 | 12 | 7 |
| Dragon 2 | 5-8 | 14 | 3,8 | 18 | 7 |
| Dragon 3 | 3-5 | 9 | 3,6 | 10 | 7 |
| Dragon 4 | 3-5 | 10 | 4,4 | 14 | 7 |
| Dragon 5 | 3-7 | 11 | 3,7 | 14 | 7 |
| Dragon 6 | 6-9 | 16 | 3,8 | 22 | 7 |
| Dragon lourd | 8-11 | 17 | 4,2 | 40 | 7 |
| Dragon contre | 2-4 | 9 | 3,7 | 30 | 7 |

### Gantelets

| Coup | Touche | Suite | Portée | Posture | Dégâts |
| --- | --- | --- | --- | --- | --- |
| Sans style 1 | 2-4 | 6 | 2,6 | 7 | 9 |
| Sans style 2 | 2-4 | 7 | 2,7 | 8 | 9 |
| Sans style 3 | 2-4 | 7 | 2,6 | 8 | 9 |
| Sans style 4 | 3-5 | 12 | 2,7 | 16 | 9 |
| Lourd | 8-10 | 17 | 2,8 | 40 | 9 |
| Contre | 1-3 | 9 | 2,9 | 30 | 9 |
| Extrêmes 1 | 3-5 | 10 | 2,7 | 12 | 9 |
| Extrêmes 2 | 3-4 | 8 | 2,6 | 10 | 9 |
| Extrêmes 3 | 1-2 | 6 | 2,4 | 10 | 9 |
| Extrêmes 4 | 4-6 | 13 | 2,8 | 20 | 9 |
| Extrêmes lourd | 8-10 | 16 | 2,8 | 40 | 9 |
| Extrêmes contre | 2-3 | 10 | 2,7 | 30 | 9 |

### Katana

| Coup | Touche | Suite | Portée | Posture | Dégâts |
| --- | --- | --- | --- | --- | --- |
| Sans style 1 | 6-8 | 14 | 3,4 | 18 | 7 |
| Sans style 2 | 5-7 | 14 | 3,4 | 18 | 7 |
| Sans style 3 | 6-8 | 16 | 3,6 | 22 | 7 |
| Lourd | 9-11 | 21 | 4,0 | 40 | 7 |
| Contre | 2-4 | 10 | 3,6 | 30 | 7 |
| Éclair 1 | 4-6 | 12 | 4,0 | 14 | 7 |
| Éclair 2 | 4-6 | 12 | 3,6 | 14 | 7 |
| Éclair 3 | 4-6 | 12 | 3,8 | 14 | 7 |
| Éclair 4 (puis blessure 8 ticks après) | 8-10 | 19 | 4,4 | 16 + 6 | 4,2 + 2,8 |
| Éclair lourd | 9-11 | 21 | 4,4 | 40 | 7 |
| Éclair contre | 2-4 | 10 | 4,0 | 30 | 7 |

### Faux

| Coup | Touche | Suite | Portée | Posture | Dégâts |
| --- | --- | --- | --- | --- | --- |
| Sans style 1 | 3-6 | 12 | 4,0 | 14 | 8 |
| Sans style 2 | 3-6 | 11 | 4,0 | 12 | 8 |
| Sans style 3 | 3-6 | 12 | 4,0 | 16 | 8 |
| Sans style 4 | 5-8 | 15 | 4,2 | 22 | 8 |
| Lourd | 10-13 | 19 | 4,4 | 40 | 8 |
| Contre | 2-4 | 10 | 4,0 | 30 | 8 |
| Moisson 1 | 4-6 | 12 | 4,2 | 12 | 8 |
| Moisson 2 (soulève un peu) | 3-6 | 11 | 4,0 | 14 | 8 |
| Moisson 3 (attire) | 5-8 | 14 | 4,4 | 12 | 8 |
| Moisson 4 | 6-8 | 16 | 4,2 | 22 | 8 |
| Moisson lourd (tour complet) | 9-15 | 21 | 4,4 | 40 | 8 |

### Dagues

| Coup | Touche | Suite | Portée | Posture | Dégâts |
| --- | --- | --- | --- | --- | --- |
| Sans style 1 | 2-3 | 6 | 2,9 | 8 | 3,5 |
| Sans style 2 | 2-3 | 6 | 2,9 | 8 | 3,5 |
| Sans style 3 | 2-4 | 7 | 2,9 | 11 | 4 |
| Sans style 4 | 2-4 | 6 | 3,0 | 9 | 3,5 |
| Sans style 5 | 4-5 | 13 | 3,1 | 20 | 6 |
| Lourd | 8-10 | 17 | 3,2 | 40 | 5 |
| Contre | 2-3 | 9 | 3,0 | 30 | 5 |
| Griffes 1 | 2-3 | 5 | 3,1 | 8 | 3,5 |
| Griffes 2 | 2-3 | 5 | 2,9 | 8 | 3,5 |
| Griffes 3 | 2-4 | 7 | 2,9 | 12 | 4 |
| Griffes 4 | 2-4 | 7 | 3,0 | 12 | 4 |
| Griffes 5 (plante, puis arrache) | 5-6, 14 | 19 | 3,1 | 10 + 14 | 3,5 + 4,5 |
| Griffes lourd (mâchoire) | 8-10, 15 | 21 | 3,4 | 40 + 14 | 4 + 4 |

### Arc

Ici **Touche** est le tick où la flèche part. Une flèche va à 64 blocs par seconde.

| Coup | Touche | Suite | Posture | Dégâts |
| --- | --- | --- | --- | --- |
| Sans style 1 | 6 | 14 | 10 | 5,6 |
| Sans style 2 | 7 | 15 | 11 | 6 |
| Sans style 3 (trois flèches) | 8 | 17 | 10 par flèche | 4,2 par flèche |
| Lourd, de lâché aussitôt à 2 s | 8 | 18 | 12 à 60 | 2,3 à 12,3 |
| Contre | 3 | 9 | 30 | 6,3 |
| Lune 1 | 5 | 10 | 12 | 6 |
| Lune 2 (bois, puis flèche) | 3-5, 10 | 15 | 8 + 11 | 4,2 + 5,9 |
| Lune 3 (deux flèches) | 5, 9 | 14 | 9 + 9 | 4,2 + 4,2 |
| Lune 4 (cinq flèches) | 6 | 14 | 11 par flèche | 3,9 par flèche |
| Lune 5 (deux flèches) | 4, 11 | 17 | 12 + 17 | 4,2 + 6,3 |
| Lune lourd (traverse), jusqu’à 2 s | 8 | 16 | 12 à 60 | 2,5 à 13,4 |

La Moisson, les Cent Griffes et la Lune Tendue gardent le contre de leur arme sans style.

### Fins d’enchaînement et coups en l’air

Ces valeurs sont presque les mêmes pour toutes les armes. Les fins font les dégâts de l’arme (× 1), sauf le Rejet de l’arc : bois × 0,7, puis flèche × 1,3.

| Fin | Après | Posture | Effet |
| --- | --- | --- | --- |
| Envol | 2 coups (katana sans style : 1) | 34 | Projette en l’air, Espace pour suivre |
| Rejet | 3 coups (katana sans style : 2) | 34 | Repousse loin |
| Balayage | 4 coups (katana sans style : 3) | 34 | Touche tout autour et renverse |
| Coup en l’air, 3 au plus | Envol réussi | 8 | Garde les deux en l’air |
| Écrasement | Envol réussi | 30 | Rabat la cible au sol |

Exceptions : l’Envol de l’arc pèse 30 sur la posture et son Balayage 32. Ses tirs en l’air font × 0,8, × 0,5 par flèche (deux) et × 0,8, et son écrasement × 1,2.

## Techniques

Les totaux supposent que tout touche une seule cible, sans armure. Aucune technique ne se garde : il faut l’esquiver.

### V : 3 % du Qi

| Technique | Arme | Dégâts | Posture | Repos (s) | Zone |
| --- | --- | --- | --- | --- | --- |
| Traversée | Épée | 28 (4 coups) | 44 | 6 | Ruée de 4,5 blocs |
| Ruée du dragon | Lance | 28 (4 coups) | 58 | 7 | Ruée de 5,5 blocs, sol fendu jusqu’à 8,7 |
| Séisme | Gantelets | 36 (4 coups) | 50 | 7 | Bond de 2,5 blocs, contact |
| Traversée | Katana | 7 (1 coup) | 22 | 6,5 | 8 blocs à travers les ennemis |
| Faux lancée | Faux | 28 (aller, retour, coup, secousse) | 52 | 6,5 | 7 blocs, 1,5 de chaque côté |
| Cent Griffes | Dagues | 15 (6 coups) | 52 | 6,5 | Au contact, approche de 4 blocs |
| Saut de la lune | Arc | 32 au plus (12 flèches, puis 1) | 66 au plus | 6,5 | Dernière flèche : 24 blocs, traverse |

### V maintenu : 8 % du Qi, 20 s de repos

| Technique | Arme | Dégâts | Posture | Zone et effet |
| --- | --- | --- | --- | --- |
| Nuée d’Hirondelles | Épée | 44, + 17 par esquive parfaite | 94, + 42 par esquive parfaite | 4,2 blocs, puis 8 oiseaux à 14 blocs pendant 6 s |
| Le Dragon s’envole | Lance | 21 au centre, 10,5 autour | 45 / 28 | 3 blocs au centre, 7 autour, saut de 15 |
| Corps de Montagne | Gantelets | 9, puis 31 à 79 selon les coups reçus | 16, puis 65 à 162 | 5 s à moitié dégâts, sans recul |
| Lune Immobile | Katana | 5 à 24,5 selon la charge (1,5 s) | 12 à 60 | Coupe de 8 blocs devant |
| Dernière Moisson | Faux | 24 | 45 | Attire à 9 blocs, achève sous 20 % de vie (pas les boss) |
| Sept Ombres | Dagues | 17,5 pour sept ombres | 45 | 6 s, chaque coup laisse une ombre |
| Pluie du Neuvième Ciel | Arc | 21, puis 7,5 | 45, puis 32 | Vise à 24 blocs, colonne de 2,6, pluie de 7 |

Un Mortel ne paie pas de Qi, il n’attend que le repos.

## Règles communes chiffrées

| Règle | Valeur |
| --- | --- |
| Posture maximum | 100 |
| Retour de la posture | après 2 s sans rien perdre, 18 par seconde à pleine vie, moitié moins en garde |
| Coup reçu sans garde | 60 % de sa posture, 100 % de ses dégâts |
| Coup gardé | 100 % de sa posture, 30 % de ses dégâts |
| Coup rouge gardé ou dévié | posture × 1,6 |
| Fenêtre de parade parfaite | 5 ticks (0,25 s), 2 de moins à chaque appui martelé |
| Parade parfaite | l’attaquant perd 22 de posture ; le défenseur gagne 10 de posture et 2 % du Qi |
| Angle de garde | 170° ; dagues 160°, gantelets 150° |
| Esquive | 10 ticks, intouchable 7, parfaite dans les 4 premiers ; deux de suite puis 1,3 s |
| Après une esquive parfaite | prochain coup × 1,5 sur la posture, pendant 2 s |
| Coup lourd chargé 1 s | posture × 1,5, dégâts inchangés, 4 % du Qi (arc : 2 s, dégâts aussi) |
| Brisé | joueur 1,5 s, ennemi 3 s |
| Exécution | × 4 les dégâts de l’arme ; un joueur garde un demi-cœur |
| Duel de lames | 4 temps de 0,5 s, le perdant perd 45 de posture |
| Trempe de flamme | 8 % du Qi, 10 s, + 30 à 60 % de posture selon la flamme |
| Surchauffe | sous 10 % du Qi : posture perdue × 1,5, retour moitié moins vite |

### Rangs et adversaires

| Rang | Dégâts de base (épée) |
| --- | --- |
| Mortel | 7 |
| Terrestre | 10 |
| Céleste | 14 |
| Divin | 20 |
| Immortel | 28 |
| Primordial | 38 |

Chaque arme multiplie ce nombre : épée et arc × 1, lance et katana × 1,05, faux × 1,2, gantelets × 1,3, dagues × 0,75. Le résultat est arrondi, donc la lance et le katana mortels restent à 7.

| Adversaire | Vie | Coups de suite | Dévie / garde / esquive |
| --- | --- | --- | --- |
| Disciple | 30 | 1 à 4 | 30 / 35 / 20 % |
| Expert | 40 | 1 à 6 | 50 / 25 / 20 % |
| Maître | 60 | 4 à 8 | 62 / 14 / 22 % |

Pour changer un chiffre : `data/ctdmod/ctdmod/combat_style/<arme>.json` et `<arme>/<style>.json` pour les coups, `WeaponKind` et `WeaponRank` pour les dégâts de base. Si on touche aux ticks, l’animation doit suivre : un test compare les deux.
