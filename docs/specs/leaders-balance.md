# Spec : Équilibrage des chefs de secte

Fichier écrit par `python tools/balance/leaders.py` : ne pas le modifier à la main, relancer l'outil après chaque réglage.

Tous les chiffres viennent des fichiers du jeu. Ils sont en points de vie : 2 points font un cœur.

## Résistance

|  | Mont Hua | Famille Peng | Shaolin | Famille Yang | Wudang | Clan Tang | Taoïstes | Famille Namgung | Dongying | Démon Céleste |
|---|---|---|---|---|---|---|---|---|---|---|
| Vie, 1 joueur | 400 | 430 | 430 | 420 | 420 | 400 | 400 | 400 | 400 | 480 |
| Vie, 2 joueurs | 600 | 645 | 645 | 630 | 630 | 600 | 600 | 600 | 600 | 720 |
| Vie, 3 joueurs | 800 | 860 | 860 | 840 | 840 | 800 | 800 | 800 | 800 | 960 |
| Vie, 4 joueurs | 1000 | 1024 (au lieu de 1075) | 1024 (au lieu de 1075) | 1024 (au lieu de 1050) | 1024 (au lieu de 1050) | 1000 | 1000 | 1000 | 1000 | 1024 (au lieu de 1200) |
| Armure | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| Posture | 100 | 100 | 100 | 100 | 100 | 100 | 100 | 100 | 100 | 100 |
| Résistance au recul | 60 % | 75 % | 75 % | 75 % | 75 % | 75 % | 75 % | 75 % | 75 % | 75 % |
| Dégâts de son arme | 9 | 10 | 12 | 9 | 9 | 7 | 9 | 9 | 9 | 9 |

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
| 1 | 20 | +0 % | 58 à 69 | 40 à 48 | 29 à 35 | 20 à 24 |
| 4 | 34 | +15 % | 50 à 60 | 35 à 42 | 25 à 30 | 18 à 21 |
| 6 | 46 | +25 % | 46 à 55 | 32 à 39 | 23 à 28 | 16 à 20 |
| 9 | 70 | +40 % | 41 à 49 | 29 à 35 | 21 à 25 | 15 à 18 |
| 12 | 100 | +55 % | 37 à 45 | 26 à 31 | 19 à 23 | 13 à 16 |
| 14 | 120 | +65 % | 35 à 42 | 25 à 30 | 18 à 21 | 13 à 15 |

## Comparer les styles

À arme égale : une arme mortelle de chaque sorte, sans bonus de royaume. Dégâts et posture de tout l'enchaînement, si chaque coup et chaque effet touche une fois.

| Style | Arme | Secte | Coups | Durée | Dégâts | Dégâts par seconde | Posture | Coup lourd | Technique | Secrète |
|---|---|---|---|---|---|---|---|---|---|---|
| Sans style | Épée (7) | classique | 4 | 3 s | 28 | 9,5 | 58 | 7 | aucune | aucune |
| Le démon des cieux | Épée (7) | Démon Céleste | 5 | 3,1 s | 44,7 | 14,4 | 93 | 13,2 | 9,4 | 35,3 |
| L'épée de l'Empereur | Épée (7) | Famille Namgung | 4 | 2,8 s | 39,8 | 14,5 | 89 | 14,7 | 2,4 | 38,1 |
| Vingt-quatre épées du prunier | Épée (7) | Mont Hua | 5 | 2,5 s | 35 | 14 | 59 | 7 | 24,5 | 16,8 |
| Épée des sept étoiles | Épée (7) | Taoïstes | 5 | 2,8 s | 37,4 | 13,4 | 70 | 14,7 | 11,2 | 42 |
| Hirondelle | Épée (7) | classique | 5 | 2,6 s | 35 | 13,2 | 60 | 7 | 28 | 26,6 |
| Épée du Faîte suprême | Épée (7) | Wudang | 5 | 3,2 s | 37,1 | 11,6 | 70 | 7 | 11,2 | 7,7 |
| Sans style | Sabre (8) | classique | 4 | 3 s | 32 | 10,8 | 58 | 8 | aucune | aucune |
| Le tigre descend la montagne | Sabre (8) | Famille Peng | 3 | 2,2 s | 38 | 17,3 | 76 | 10,4 | 23 | 82,2 |
| Sans style | Lance (7) | classique | 4 | 2,9 s | 28 | 9,8 | 64 | 7 | aucune | aucune |
| Dragon errant | Lance (7) | classique | 6 | 4 s | 42 | 10,6 | 90 | 7 | 49 | 31,5 |
| La lance de la famille | Lance (7) | Famille Yang | 5 | 3,6 s | 43,7 | 12,1 | 104 | 11,2 | 19 | 51,8 |
| Sans style | Gantelets (9) | classique | 4 | 2,1 s | 36 | 17,1 | 39 | 9 | aucune | aucune |
| Dix-huit mains de l'arhat | Gantelets (9) | Shaolin | 6 | 2,6 s | 63,5 | 24,4 | 79 | 19,9 | 65,4 | 66,2 |
| Huit Extrêmes | Gantelets (9) | classique | 4 | 2,4 s | 36 | 15,3 | 52 | 9 | 36 | 76,5 |
| Sans style | Dagues (5) | classique | 5 | 2,4 s | 20,5 | 8,7 | 56 | 5 | aucune | aucune |
| Cent Griffes | Dagues (5) | classique | 5 | 2,5 s | 23 | 9 | 64 | 8 | 15 | 20 |
| Mille mains cachées | Dagues (5) | Clan Tang | 6 | 2,6 s | 21,5 | 8,3 | 61 | 7 | 6 | 10 |
| Sans style | Katana (7) | classique | 3 | 2,8 s | 21 | 7,6 | 58 | 7 | aucune | aucune |
| Éclair au Fourreau | Katana (7) | classique | 4 | 3,6 s | 28 | 7,7 | 64 | 7 | 7 | 24,5 |
| L'éclair muet | Katana (7) | Dongying | 4 | 2 s | 35,5 | 17,3 | 63 | 17,5 | 13,4 | 8,4 |
| Sans style | Faux (8) | classique | 4 | 3 s | 32 | 10,8 | 64 | 8 | aucune | aucune |
| Moisson | Faux (8) | Démon Céleste | 4 | 3,1 s | 32 | 10,2 | 60 | 8 | 20 | 24 |
| Sans style | Arc (7) | classique | 3 | 2,8 s | 15,8 | 5,6 | 31 | 7,7 | aucune | aucune |
| Lune Tendue | Arc (7) | classique | 5 | 4 s | 38,8 | 9,8 | 89 | 8,4 | 21,7 | 22,9 |

- Un feu, une foudre ou un fil compte pour une seule touche : ce qui reste au sol peut toucher plus souvent.
- Une technique qui attend l'adversaire (renvoi, lame qui colle, cercle) ne vaut ce chiffre que s'il frappe.
- Ne compte pas : les coups sautés, les fins d'enchaînement, le coup chargé à fond, la maîtrise.
- Le tigre compte ses trois fentes, qui partent côte à côte : une cible seule en prend une ou deux. Les fleurs du prunier comptent une coupe et la dernière, pas toutes celles entre les deux.

## Lire les dégâts

- Dégâts : la valeur du fichier. Les arts sont ensuite réduits à 80 % contre un joueur, les coups d'arme non.
- Reçus : pour un joueur de royaume 2 ou plus, dont le corps réduit déjà les dégâts à 80 %.
- Tenue de maître : 20 d'armure, sans enchantement.
- Touches : ce que l'attaque envoie. Toutes ne visent pas le même endroit : ce n'est pas le nombre de coups reçus.
- Une exécution laisse toujours 1 point de vie au joueur.
- Sous la moitié de sa vie, son arme s'enflamme : la brûlure s'ajoute aux coups et n'est pas comptée ici.

## Chef : Mont Hua

Style : Vingt-quatre épées du prunier.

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
| Technique | 5,4 à 11,7 | 4,3 à 9,4 | 1,1 à 3 | 8 à 16 |
| Technique secrète (sous 50 % de vie) | 7,2 à 14,4 | 5,8 à 11,5 | 1,6 à 4,1 | 12 à 26 |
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

Style : Le tigre descend la montagne.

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
| Coups de l'enchaînement : ce que ça déclenche | 9 | 7,2 | 2,1 | 16,8 |
| Coup lourd | 13 | 10,4 | 3,5 | 46 |
| Riposte | 10 | 8 | 2,5 | 30 |
| Technique | 16 | 12,8 | 4,7 | 34 |
| Technique : ce que ça déclenche | 12,8 | 10,2 | 3,4 | 23,8 |
| Technique secrète (sous 50 % de vie) | 14 à 22 | 11,2 à 17,6 | 3,9 à 7,7 | 24 à 40 |
| Technique secrète (sous 50 % de vie) : ce que ça déclenche | 17,6 | 14,1 | 5,5 | 28 |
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

Style : Dix-huit mains de l'arhat.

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
| Coup lourd : ce que ça déclenche | 10,9 | 8,7 | 2,8 | 29,4 |
| Riposte | 12 | 9,6 | 3,1 | 30 |
| Technique | 4,8 à 26,4 | 3,8 à 21,1 | 1 à 10,2 | 14 à 45 |
| Technique : ce que ça déclenche | 14 à 26,4 | 11,2 à 21,1 | 3,9 à 10,2 | 23,4 à 45 |
| Technique secrète (sous 50 % de vie) | 2,4 à 26,4 | 1,9 à 21,1 | 0,4 à 10,2 | 4 à 40 |
| Technique secrète (sous 50 % de vie) : ce que ça déclenche | 21,1 | 16,9 | 7,2 | 32 |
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

## Chef : Famille Yang

Style : La lance de la famille.

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (147) | 4 à 5 | 0,8 à 1,6 s | 5,5 s | 0 % |
| 2 | 65 % à 30 % (147) | 4 à 6 | 0,6 à 1,2 s | 4,8 s | 0 % |
| 3 | 30 % à 0 % (126) | 5 à 6 | 0,4 à 0,8 s | 3,8 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 1 | 13 s | toutes les 31 s | 6,6 s | 3,8 s |
| Épreuve, phase 2 | 8 s | toutes les 28 s | 11,8 s | 3 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 11,3 s | 3 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 7,5 s | 4 s |

### Coups d'arme (base 9)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 9 à 12,6 | 7,2 à 10,1 | 2,1 à 3,4 | 11 à 30 |
| Coups de l'enchaînement : ce que ça déclenche | 7,6 | 6 | 1,7 | 18 |
| Coup lourd | 9 | 7,2 | 2,1 | 40 |
| Coup lourd : ce que ça déclenche | 5,4 | 4,3 | 1,1 | 28 |
| Riposte | 9 | 7,2 | 2,1 | 30 |
| Technique | 14,4 | 11,5 | 4,1 | 34 |
| Technique : ce que ça déclenche | 10,1 | 8,1 | 2,5 | 23,8 |
| Technique secrète (sous 50 % de vie) | 5,4 à 18 | 4,3 à 14,4 | 1,1 à 5,6 | 9 à 40 |
| Technique secrète (sous 50 % de vie) : ce que ça déclenche | 16,2 | 13 | 4,8 | 32 |
| Exécution d'un joueur brisé | 36 | 28,8 | 16,8 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| La Percée | 1 | 11 | 7 | 2,1 | 28 | 1 | Arme (garde ou parade) |
| Fleurs de poirier | 1 | 14 | 9 | 2,9 | 34 | 1, puis 40 % pour ce qui brûle | Garde : moitié |
| Sept Bannières, une seule famille | 2 | 11 | 7 | 2,1 | 30 | 7 | Esquive seulement |
| Le Rang de fer | 2 | 15 | 9,6 | 3,1 | 40 | 12 | Esquive seulement |
| Le Dragon sort de sa lance | 3 | 20 | 12,8 | 4,7 | 55 | 1 | Esquive seulement |
| Épreuve : tourbillon de feu | 1 | 8 | 5,1 | 1,4 | 26 | 1, puis toutes les 0,6 s dedans | Esquive seulement |
| Épreuve : charge des lances | 2 | 9 | 5,8 | 1,6 | 26 | 2 rangées | Esquive seulement |
| Épreuve : lance tombée du ciel | 2 | 11 | 7 | 2,1 | 26 | 2 | Esquive seulement |
| Épreuve : dragon vivant | 3 | 10 | 6,4 | 1,8 | 26 | 5, puis toutes les 0,6 s dedans, puis 35 % pour ce qui brûle | Esquive seulement |
| Terrain : lances qui tombent | 3 | 6 | 3,8 | 1 | 14 | 3 | Esquive seulement |
| Ultime : Mille lances au couchant | 3 | 24 | 15,4 | 6,2 | 60 | 4 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Wudang

Style : Épée du Faîte suprême.

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (147) | 4 à 5 | 0,8 à 1,6 s | 5,5 s | 0 % |
| 2 | 65 % à 30 % (147) | 4 à 5 | 0,6 à 1,2 s | 4,8 s | 0 % |
| 3 | 30 % à 0 % (126) | 5 | 0,4 à 0,8 s | 3,8 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 2 | 8 s | toutes les 28 s | 11,9 s | 3 s |
| Épreuve, phase 3 | 15 s | toutes les 34 s | 14,5 s | 3 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 9,2 s | 4 s |

### Coups d'arme (base 9)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 9 à 11,7 | 7,2 à 9,4 | 2,1 à 3 | 11 à 24 |
| Coup lourd | 9 | 7,2 | 2,1 | 42 |
| Riposte | 9 | 7,2 | 2,1 | 30 |
| Technique | 14,4 | 11,5 | 4,1 | 26 |
| Technique secrète (sous 50 % de vie) | 9,9 | 7,9 | 2,4 | 22 |
| Exécution d'un joueur brisé | 36 | 28,8 | 16,8 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Fil d'encre | 1 | 7 | 4,5 | 1,2 | 18 | 1 | Arme (garde ou parade) |
| Le Cercle sans fin | 1 | 3,5 | 2,2 | 0,5 | 10 | 1, puis toutes les 0,7 s dedans | Garde : moitié |
| Les Deux Principes | 2 | 13 | 8,3 | 2,6 | 34 | 3 | Esquive seulement |
| La Force rendue | 2 | 12 | 7,7 | 2,3 | 36 | 1 | Esquive seulement |
| Le Tourbillon | 3 | 10 | 6,4 | 1,8 | 28 | 1, puis toutes les 0,6 s dedans + 3 lames qui tournent | Esquive seulement |
| Épreuve : le lac se retourne | 2, 3 | 9 | 5,8 | 1,6 | 26 | 9 ou 13 | Esquive seulement |
| Terrain : jets d'encre | 3 | 6 | 3,8 | 1 | 14 | 5 | Esquive seulement |
| Ultime : Retour au Faîte | 3 | 12 | 7,7 | 2,3 | 40 | 1, puis toutes les 0,5 s dedans | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Clan Tang

Style : Mille mains cachées.

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (140) | 4 à 6 | 0,7 à 1,4 s | 5,5 s | 0 % |
| 2 | 65 % à 30 % (140) | 4 à 6 | 0,5 à 1 s | 4,8 s | 0 % |
| 3 | 30 % à 0 % (120) | 5 à 6 | 0,3 à 0,7 s | 3,8 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 1 | 13 s | toutes les 31 s | 10,3 s | 3 s |
| Épreuve, phase 2 | 8 s | toutes les 31 s | 14,3 s | 3,5 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 12,3 s | 3,5 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 9 s | 4 s |

### Coups d'arme (base 7)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 4,2 à 6,3 | 3,4 à 5 | 0,8 à 1,3 | 7 à 14 |
| Coups de l'enchaînement : ce que ça déclenche | 4,9 à 5,6 | 3,9 à 4,5 | 1 à 1,2 | 8 à 16 |
| Coup lourd : ce que ça déclenche | 4,9 | 3,9 | 1 | 20,4 |
| Riposte | 7 | 5,6 | 1,5 | 30 |
| Technique : ce que ça déclenche | 8,4 | 6,7 | 1,9 | 26 |
| Technique secrète (sous 50 % de vie) : ce que ça déclenche | 14 | 11,2 | 3,9 | 45 |
| Exécution d'un joueur brisé | 28 | 22,4 | 11,2 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Éventail d'aiguilles | 1 | 8 | 5,1 | 1,4 | 16 | 5, une seule touche | Arme (garde ou parade) |
| Le Nid s'éveille | 1 | 3,5 | 2,2 | 0,5 | 8 | 1, puis toutes les 0,7 s dedans | Garde : moitié |
| Pluie de Fleurs qui emplit le Ciel | 2 | 9 | 5,8 | 1,6 | 18 | 1 | Esquive seulement |
| Pattes de l'araignée | 2 | 10 | 6,4 | 1,8 | 24 | 6 | Esquive seulement |
| La Toile | 3 | 5 | 3,2 | 0,8 | 12 | 1, puis toutes les 0,6 s dedans | Esquive seulement |
| Épreuve : lanternes qui s'éteignent | 1 | 5 | 3,2 | 0,8 | 10 | 8, puis toutes les 0,5 s dedans | Esquive seulement |
| Épreuve : marée de poison | 2 | 8 | 5,1 | 1,4 | 24 | 3 | Esquive seulement |
| Épreuve : araignée géante | 3 | 9 | 5,8 | 1,6 | 24 | 5 | Esquive seulement |
| Terrain : fleurs de poison | 3 | 6 | 3,8 | 1 | 14 | 3 | Esquive seulement |
| Ultime : Mille mains cachées | 3 | 22 | 14,1 | 5,5 | 55 | 14 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Taoïstes

Style : Épée des sept étoiles.

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (140) | 5 à 6 | 0,7 à 1,4 s | 4,2 s | 0 % |
| 2 | 65 % à 30 % (140) | 4 à 6 | 0,5 à 1 s | 3,5 s | 0 % |
| 3 | 30 % à 0 % (120) | 5 à 6 | 0,3 à 0,7 s | 2,8 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 1 | 13 s | toutes les 31 s | 8,8 s | 3 s |
| Épreuve, phase 2 | 8 s | toutes les 31 s | 10,7 s | 3,5 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 11,3 s | 3,5 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 9,3 s | 4 s |

### Coups d'arme (base 9)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 7,6 à 9 | 6,1 à 7,2 | 1,7 à 2,1 | 9 à 16 |
| Coups de l'enchaînement : ce que ça déclenche | 7,2 | 5,8 | 1,6 | 12,8 |
| Coup lourd | 9 | 7,2 | 2,1 | 26 |
| Coup lourd : ce que ça déclenche | 9,9 | 7,9 | 2,4 | 26 |
| Riposte | 9 | 7,2 | 2,1 | 30 |
| Technique : ce que ça déclenche | 14,4 | 11,5 | 4,1 | 26,4 |
| Technique secrète (sous 50 % de vie) : ce que ça déclenche | 5,4 à 21,6 | 4,3 à 17,3 | 1,1 à 7,4 | 7 à 22,4 |
| Exécution d'un joueur brisé | 36 | 28,8 | 16,8 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Les Cinq Tonnerres obéissent | 1 | 8 | 5,1 | 1,4 | 18 | 5 | Garde : moitié |
| La Foudre devance | 1, 3 | 10 | 6,4 | 1,8 | 24 | 6 | Esquive seulement |
| Les Cinq Éléments | 2 | 12 | 7,7 | 2,3 | 28 | 5 | Esquive seulement |
| Autel de la Grande Ourse | 2, 3 | 7 | 4,5 | 1,2 | 16 | 1, puis toutes les 0,6 s dedans | Esquive seulement |
| Sceau du ciel | 2, 3 | 13 | 8,3 | 2,6 | 34 | 1 | Esquive seulement |
| Pas de Yu | 3 | 9 | 5,8 | 1,6 | 20 | 7 | Esquive seulement |
| Épreuve : heptagone de foudre | 1 | 8 | 5,1 | 1,4 | 22 | 7 | Esquive seulement |
| Épreuve : le ciel tourne | 2 | 7 | 4,5 | 1,2 | 18 | 3, puis toutes les 0,6 s dedans | Esquive seulement |
| Épreuve : le ciel tourne | 3 | 8 | 5,1 | 1,4 | 18 | 4, puis toutes les 0,6 s dedans | Esquive seulement |
| Terrain : triangles de talismans | 3 | 6 | 3,8 | 1 | 14 | 3 | Esquive seulement |
| Ultime : L'Étoile du Nord | 3 | 24 | 15,4 | 6,2 | 60 | 7 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Famille Namgung

Style : L'épée de l'Empereur.

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (140) | 4 | 0,7 à 1,4 s | 5,5 s | 0 % |
| 2 | 65 % à 30 % (140) | 4 | 0,5 à 1 s | 4,8 s | 0 % |
| 3 | 30 % à 0 % (120) | 4 | 0,3 à 0,7 s | 3,8 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 1 | 13 s | toutes les 31 s | 6,2 s | 3 s |
| Épreuve, phase 2 | 8 s | toutes les 31 s | 8,3 s | 3,5 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 8,4 s | 3,5 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 9,9 s | 4 s |

### Coups d'arme (base 9)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 9,9 à 11,7 | 7,9 à 9,4 | 2,4 à 3 | 15 à 24 |
| Coups de l'enchaînement : ce que ça déclenche | 9,4 | 7,5 | 2,2 | 19,2 |
| Coup lourd | 9 | 7,2 | 2,1 | 44 |
| Coup lourd : ce que ça déclenche | 9,9 | 7,9 | 2,4 | 44 |
| Riposte | 9 | 7,2 | 2,1 | 30 |
| Technique : ce que ça déclenche | 3,1 | 2,5 | 0,6 | 25,6 |
| Technique secrète (sous 50 % de vie) | 14,4 | 11,5 | 4,1 | 30 |
| Technique secrète (sous 50 % de vie) : ce que ça déclenche | 34,6 | 27,6 | 15,7 | 42 |
| Exécution d'un joueur brisé | 36 | 28,8 | 16,8 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Colonne d'azur | 1 | 10 | 6,4 | 1,8 | 26 | 3 | Garde : moitié |
| Décret du Ciel | 1 | 5 | 3,2 | 0,8 | 12 | 1, puis toutes les 0,5 s dedans | Garde : moitié |
| Le ciel partagé | 2 | 13 | 8,3 | 2,6 | 34 | 5 | Esquive seulement |
| À genoux | 2, 3 | 7 | 4,5 | 1,2 | 70 | 1 | Esquive seulement |
| Allée impériale | 3 | 11 | 7 | 2,1 | 34 | 6 | Esquive seulement |
| Épreuve : épée géante du ciel | 1 | 14 | 9 | 2,9 | 40 | 1 | Esquive seulement |
| Épreuve : épée géante du ciel | 2 | 13 | 8,3 | 2,6 | 36 | 2 | Esquive seulement |
| Épreuve : épées qui se renversent | 3 | 10 | 6,4 | 1,8 | 26 | 8 | Esquive seulement |
| Terrain : épées plantées | 3 | 7 | 4,5 | 1,2 | 16 | 1 | Esquive seulement |
| Ultime : Le ciel appartient à l'Empereur | 3 | 22 | 14,1 | 5,5 | 60 | 3 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Dongying

Style : L'éclair muet.

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (140) | 4 | 0,7 à 1,4 s | 5,5 s | 15 % |
| 2 | 65 % à 30 % (140) | 4 | 0,5 à 1 s | 4,8 s | 15 % |
| 3 | 30 % à 0 % (120) | 4 | 0,3 à 0,7 s | 3,8 s | 15 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 1 | 13 s | toutes les 31 s | 4,5 s | 3 s |
| Épreuve, phase 2 | 8 s | toutes les 31 s | 10,3 s | 3,5 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 7,5 s | 3,5 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 5 s | 4 s |

### Coups d'arme (base 9)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 6,3 à 8,1 | 5 à 6,5 | 1,3 à 1,9 | 10 à 16 |
| Coups de l'enchaînement : ce que ça déclenche | 3,8 à 7,3 | 3 à 5,8 | 0,7 à 1,6 | 3 à 8 |
| Coup lourd | 9 | 7,2 | 2,1 | 34 |
| Coup lourd : ce que ça déclenche | 13,5 | 10,8 | 3,7 | 30,6 |
| Riposte | 9 | 7,2 | 2,1 | 30 |
| Technique | 7,2 | 5,8 | 1,6 | 18 |
| Technique : ce que ça déclenche | 10,1 | 8,1 | 2,5 | 18 |
| Technique secrète (sous 50 % de vie) | 10,8 | 8,6 | 2,7 | 20 |
| Exécution d'un joueur brisé | 36 | 28,8 | 16,8 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Iai : l'éclair muet | 1 | 11 | 7 | 2,1 | 28 | 1 | Arme (garde ou parade) |
| Cent coupes sous la pluie | 1 | 14 | 9 | 2,9 | 30 | 9 | Garde : moitié |
| La mer fendue | 2 | 20 | 12,8 | 4,7 | 52 | 1 | Esquive seulement |
| Reflet | 2, 3 | 12 | 7,7 | 2,3 | 30 | 4 | Garde : moitié |
| Rengaine | 3 | 17 | 10,9 | 3,8 | 46 | 5 | Esquive seulement |
| Épreuve : rengaine | 1 | 12 | 7,7 | 2,3 | 34 | 4 | Esquive seulement |
| Épreuve : marée haute | 2 | 11 | 7 | 2,1 | 30 | 5 | Esquive seulement |
| Épreuve : lune coupée | 3 | 12 | 7,7 | 2,3 | 34 | 4 | Esquive seulement |
| Terrain : coupes sous la pluie | 3 | 8 | 5,1 | 1,4 | 18 | 7 | Esquive seulement |
| Ultime : La lune coupée en deux | 3 | 30 | 19,2 | 8,8 | 70 | 1 | Esquive seulement |
| Changement de phase | 2, 3 | 6 | 3,8 | 1 | 20 | 1 | Esquive seulement |

## Chef : Démon Céleste

Style : Le démon des cieux. Nom : Cheonma, le Démon Céleste.

### Rythme

| Phase | Vie | Coups par enchaînement | Pause entre deux | Entre deux arts | Apparaît dans le dos |
|---|---|---|---|---|---|
| 1 | 100 % à 65 % (168) | 4 à 5 | 0,7 à 1,4 s | 4,8 s | 0 % |
| 2 | 65 % à 30 % (168) | 4 à 5 | 0,5 à 1 s | 4 s | 0 % |
| 3 | 30 % à 0 % (144) | 5 | 0,3 à 0,7 s | 3,2 s | 0 % |

### Épreuves et ultime

| Moment | Première fois | Ensuite | Durée | Il reste sans défense |
|---|---|---|---|---|
| Épreuve, phase 1 | 13 s | toutes les 31 s | 5,5 s | 3 s |
| Épreuve, phase 2 | 8 s | toutes les 31 s | 13,3 s | 3,5 s |
| Épreuve, phase 3 | 13 s | toutes les 32 s | 9,3 s | 3,5 s |
| Ultime, phase 3 | 20 s | toutes les 40 s | 7,5 s | 4 s |

### Coups d'arme (base 9)

| Coup | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture |
|---|---|---|---|---|
| Coups de l'enchaînement | 9 à 12,2 | 7,2 à 9,7 | 2,1 à 3,2 | 13 à 26 |
| Coups de l'enchaînement : ce que ça déclenche | 2,1 à 2,7 | 1,7 à 2,1 | 0,4 à 0,5 | 1,5 à 2,6 |
| Coup lourd | 9 | 7,2 | 2,1 | 42 |
| Coup lourd : ce que ça déclenche | 2 | 1,6 | 0,4 | 4,2 |
| Riposte | 9 | 7,2 | 2,1 | 30 |
| Technique | 9,9 | 7,9 | 2,4 | 20 |
| Technique : ce que ça déclenche | 2,2 | 1,7 | 0,4 | 2 |
| Technique secrète (sous 50 % de vie) | 12,6 | 10,1 | 3,4 | 30 |
| Technique secrète (sous 50 % de vie) : ce que ça déclenche | 16,4 | 13,1 | 4,9 | 36 |
| Exécution d'un joueur brisé | 36 | 28,8 | 16,8 | 0 |

### Arts et épreuves

| Attaque | Phase | Dégâts | Reçus sans armure | Reçus en tenue de maître | Posture | Touches | Ce qui protège |
|---|---|---|---|---|---|---|---|
| Suie | 1 | 9 | 5,8 | 1,6 | 24 | 1, puis 35 % pour ce qui brûle | Garde : moitié |
| La Piste noire | 1 | 11 | 7 | 2,1 | 26 | 14, puis toutes les 0,5 s dedans, puis 35 % pour ce qui brûle | Esquive seulement |
| Les Mâchoires du Fléau | 1 | 8 | 5,1 | 1,4 | 20 | 10, le dernier ×1,2 | Garde : moitié |
| Soleil noir | 2 | 9 | 5,8 | 1,6 | 26 | 1, puis toutes les 0,5 s dedans | Esquive seulement |
| Le Cœur noir | 2, 3 | 22 | 14,1 | 5,5 | 55 | 1 | Esquive seulement |
| Le Trône réclame | 2, 3 | 18 | 11,5 | 4,1 | 48 | 6 | Esquive seulement |
| Pas du Démon Céleste | 3 | 14 | 9 | 2,9 | 40 | 5 | Esquive seulement |
| Les Neuf Enfers | 3 | 15 | 9,6 | 3,1 | 36 | 6, puis toutes les 0,2 s dedans, puis 35 % pour ce qui brûle | Esquive seulement |
| Épreuve : étoile de suie | 1 | 10 | 6,4 | 1,8 | 28 | 1, puis 35 % pour ce qui brûle | Esquive seulement |
| Épreuve : dernière lumière | 2 | 9 | 5,8 | 1,6 | 22 | 5, puis toutes les 0,5 s dedans | Esquive seulement |
| Épreuve : soleil noir | 3 | 9 | 5,8 | 1,6 | 24 | 1, puis toutes les 0,5 s dedans | Esquive seulement |
| Terrain : traînée de suie | 3 | 9 | 5,8 | 1,6 | 18 | 1, puis 35 % pour ce qui brûle | Esquive seulement |
| Ultime : Éclipse totale | 3 | 34 | 21,8 | 10,7 | 80 | 1 | Esquive seulement |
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
