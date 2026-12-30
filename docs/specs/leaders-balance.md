# Spec : Équilibrage des chefs de secte

Fichier écrit par `python tools/balance/leaders.py` : ne pas le modifier à la main, relancer l'outil après chaque réglage.

Tous les chiffres viennent des fichiers du jeu. Ils sont en points de vie : 2 points font un cœur.

## Résistance

|  | Mont Hua | Famille Peng | Shaolin |
|---|---|---|---|
| Vie, 1 joueur | 400 | 430 | 430 |
| Vie, 2 joueurs | 600 | 645 | 645 |
| Vie, 3 joueurs | 800 | 860 | 860 |
| Vie, 4 joueurs | 1000 | 1024 (au lieu de 1075) | 1024 (au lieu de 1075) |
| Armure | 0 | 0 | 0 |
| Posture | 100 | 100 | 100 |
| Résistance au recul | 60 % | 75 % | 75 % |
| Dégâts de son arme | 9 | 10 | 12 |

- Leur tenue est seulement visuelle : elle ne leur donne aucune armure.
- Face à un coup, un chef pare 62 % du temps, se met en garde 14 % (il prend alors 30 % des dégâts) et esquive 22 %. Il encaisse donc surtout quand il frappe ou quand il est brisé.
- Après 4 coups reçus d'affilée, il pare le suivant à coup sûr.
- Posture à zéro : brisé 3 s. Une exécution vaut 4 coups lourds.
- Parer un de ses coups lui enlève 22 de posture, 35,2 si le coup est rouge. Le toucher sans garde lui enlève 60 % de la posture du coup.
- Rien ne le blesse pendant une épreuve, ni pendant au moins 3 s à chaque changement de phase.
- Le jeu plafonne la vie à 1024.

## Coups nets pour le vaincre, seul

Coups de base qui passent, sans parade ni exécution. Une fourchette va du chef le plus fragile au plus solide.

| Royaume | Vie du joueur | Bonus de dégâts | Mortelle (7) | Terrestre (10) | Céleste (14) | Divine (20) |
|---|---|---|---|---|---|---|
| 1 | 20 | +0 % | 58 à 62 | 40 à 43 | 29 à 31 | 20 à 22 |
| 4 | 34 | +15 % | 50 à 54 | 35 à 38 | 25 à 27 | 18 à 19 |
| 6 | 46 | +25 % | 46 à 50 | 32 à 35 | 23 à 25 | 16 à 18 |
| 9 | 70 | +40 % | 41 à 44 | 29 à 31 | 21 à 22 | 15 à 16 |
| 12 | 100 | +55 % | 37 à 40 | 26 à 28 | 19 à 20 | 13 à 14 |
| 14 | 120 | +65 % | 35 à 38 | 25 à 27 | 18 à 19 | 13 à 14 |

## Lire les dégâts

- Dégâts : la valeur du fichier. Les arts sont ensuite réduits à 80 % contre un joueur, les coups d'arme non.
- Reçus : pour un joueur de royaume 2 ou plus, dont le corps réduit déjà les dégâts à 80 %.
- Tenue de maître : 20 d'armure, sans enchantement.
- Touches : ce que l'attaque envoie. Toutes ne visent pas le même endroit : un joueur en prend rarement plus d'une ou deux.
- Une exécution laisse toujours 1 point de vie au joueur.
- Sous la moitié de sa vie, son arme s'enflamme : la brûlure s'ajoute aux coups et n'est pas comptée ici.

## Chef : Mont Hua

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (140) | 4 à 6 | 0,7 à 1,4 s | 5,5 s | 30 % |
| 2 | 65 % à 30 % (140) | 5 à 6 | 0,5 à 1 s | 4,5 s | 45 % |
| 3 | 30 % à 0 % (120) | 5 à 6 | 0,3 à 0,7 s | 3,5 s | 60 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 2 | 8 s | toutes les 28 s | 9,5 s | 3 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 10 s | 3 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 4,8 s | 4 s |

### Coups d'arme (base 9)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 9 | 7,2 | 2,1 | 9 à 20 |
| Coup lourd | 9 | 7,2 | 2,1 | 40 |
| Riposte | 9 | 7,2 | 2,1 | 30 |
| Technique, chaque coup | 5,4 à 11,7 | 4,3 à 9,4 | 1,1 à 3 | 8 à 16 |
| Technique secrète (sous 50 % de vie), chaque coup | 7,2 à 14,4 | 5,8 à 11,5 | 1,6 à 4,1 | 12 à 26 |
| Exécution d'un joueur brisé | 36 | 28,8 | 16,8 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Croissant de pétales | 1 | 10 | 6,4 | 1,8 | 26 | 1 | Arme (garde ou parade) |
| Traversée des pétales | 1 | 16 | 10,2 | 3,4 | 34 | 1 | Garde : moitié |
| Vingt-quatre floraisons | 2 | 8 | 5,1 | 1,4 | 14 | 24, le dernier ×2,4 | Esquive seulement |
| Lueur pourpre de l'aube | 2 | 18 | 11,5 | 4,1 | 45 | 17, une seule touche | Esquive seulement |
| Forêt des dix mille pruniers | 3 | 8 | 5,1 | 1,4 | 18 | Mur : toutes les 1 s + 34 | Esquive seulement |
| Ombres du prunier | 3 | 12 | 7,7 | 2,3 | 32 | 4 | Arme (garde ou parade) |
| Épreuve : lames basses | 2, 3 | 7 | 4,5 | 1,2 | 22 | 2 lames qui tournent ou 3 lames qui tournent | Esquive seulement |
| Épreuve : nœud de pétales | 2, 3 | 9 | 5,8 | 1,6 | 28 | 3 | Esquive seulement |
| Épreuve : rayons croisés | 2, 3 | 8 | 5,1 | 1,4 | 25 | 2 fois 9 rayons ou 4 fois 9 rayons | Esquive seulement |
| Terrain : pétales qui se referment | 3 | 5 | 3,2 | 0,8 | 10 | Bord : toutes les 1 s | Esquive seulement |
| Terrain : pétales tranchants | 3 | 4 | 2,6 | 0,6 | 8 | Zone : toutes les 0,5 s | Esquive seulement |
| Ultime : L'Immortel au prunier | 3 | 24 | 15,4 | 6,2 | 60 | 3 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Famille Peng

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (150,5) | 4 à 5 | 0,8 à 1,6 s | 5,5 s | 0 % |
| 2 | 65 % à 30 % (150,5) | 4 à 5 | 0,6 à 1,2 s | 4,8 s | 0 % |
| 3 | 30 % à 0 % (129) | 4 à 6 | 0,4 à 0,8 s | 3,8 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 2 | 8 s | toutes les 28 s | 9,5 s | 3 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 10,5 s | 3 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 8 s | 4 s |

### Coups d'arme (base 10)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 11,5 à 15 | 9,2 à 12 | 3 à 4,3 | 15 à 28 |
| Coup lourd | 13 | 10,4 | 3,5 | 46 |
| Riposte | 10 | 8 | 2,5 | 30 |
| Technique, chaque coup | 16 | 12,8 | 4,7 | 34 |
| Technique secrète (sous 50 % de vie), chaque coup | 14 à 22 | 11,2 à 17,6 | 3,9 à 7,7 | 24 à 40 |
| Exécution d'un joueur brisé | 52 | 41,6 | 31,4 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Griffe du tigre | 1 | 10 | 6,4 | 1,8 | 26 | 1 | Arme (garde ou parade) |
| Le Tigre bondit | 1 | 14 | 9 | 2,9 | 40 | 1 | Garde : moitié |
| Cinq Tigres, une seule proie | 2 | 12 | 7,7 | 2,3 | 30 | 5 | Esquive seulement |
| La montagne se déchire | 2 | 16 | 10,2 | 3,4 | 40 | 5 | Esquive seulement |
| Chasse au clair de lune | 3 | 12 | 7,7 | 2,3 | 30 | 4 | Esquive seulement |
| Épreuve : yeux dans le noir | 2, 3 | 8 | 5,1 | 1,4 | 24 | 4 ou 5 ou 6 | Esquive seulement |
| Épreuve : sol fendu en étoile | 2, 3 | 8 | 5,1 | 1,4 | 24 | 9 ou 7 | Esquive seulement |
| Terrain : bambous qui tombent | 3 | 6 | 3,8 | 1 | 14 | 3 | Esquive seulement |
| Ultime : Le Tigre blanc | 3 | 24 | 15,4 | 6,2 | 60 | 1 + 1 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Shaolin

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (150,5) | 4 à 6 | 0,8 à 1,6 s | 5,5 s | 0 % |
| 2 | 65 % à 30 % (150,5) | 4 à 6 | 0,6 à 1,2 s | 4,8 s | 0 % |
| 3 | 30 % à 0 % (129) | 5 à 6 | 0,4 à 0,8 s | 3,8 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 2 | 8 s | toutes les 28 s | 10 s | 3 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 12,2 s | 3 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 7,5 s | 4 s |

### Coups d'arme (base 12)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 12 à 19,2 | 9,6 à 15,4 | 3,1 à 6,2 | 9 à 24 |
| Coup lourd | 15,6 | 12,5 | 4,6 | 42 |
| Riposte | 12 | 9,6 | 3,1 | 30 |
| Technique, chaque coup | 4,8 à 26,4 | 3,8 à 21,1 | 1 à 10,2 | 14 à 45 |
| Technique secrète (sous 50 % de vie), chaque coup | 2,4 à 26,4 | 1,9 à 21,1 | 0,4 à 10,2 | 4 à 40 |
| Exécution d'un joueur brisé | 62,4 | 49,9 | 41,9 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Paume aux cent pas | 1 | 10 | 6,4 | 1,8 | 34 | 1 | Arme (garde ou parade) |
| La Cloche d'Or résonne | 1 | 7 | 4,5 | 1,2 | 26 | Renvoi : toutes les 0,4 s | Garde : moitié |
| La Paume du Bouddha | 2 | 26 | 16,6 | 7 | 65 | 1 | Esquive seulement |
| Les Mains se rejoignent | 2 | 18 | 11,5 | 4,1 | 50 | 2 rangées | Esquive seulement |
| Le Lotus aux mille mains | 3 | 15 | 9,6 | 3,1 | 40 | 9, le dernier ×1,6 | Esquive seulement |
| Épreuve : murs de mains | 2, 3 | 9 | 5,8 | 1,6 | 26 | 2 rangées ou 3 rangées | Esquive seulement |
| Terrain : mains du sol | 3 | 6 | 3,8 | 1 | 14 | 3 | Esquive seulement |
| Ultime : La Main qui couvre le ciel | 3 | 24 | 15,4 | 6,2 | 60 | 3 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Où changer quoi

| Pour changer | Fichier | Champ |
|---|---|---|
| Vie, vie par joueur, recul | sect/&lt;secte>.json | members.leader.leader.vigor |
| Seuils, pauses, enchaînements | sect/&lt;secte>.json | phases : from, rest, flow |
| Épreuves, terrain, changement de phase | sect/&lt;secte>.json | trial, grounds, turn |
| Fréquence et temps de repos de l'ultime | sect/&lt;secte>.json | ultimate : every, opens |
| Dégâts et posture d'un art | skill/&lt;art>.json | effect : damage, posture. Change aussi l'art des joueurs et des membres |
| Force des coups d'arme | combat_style/&lt;arme>/&lt;style>.json | force, posture. Change aussi le style des joueurs |
| Parade, garde, esquive | DuelSkill.java | MASTER. Change aussi tous les maîtres |
