# Règles de construction des sectes

26 déc. 2026

Une secte suit un axe sacré. Ses bâtiments vivent autour de cours fermées, des rues courbes contournent ces cours, et une muraille calme entoure le tout. Rien n’est codé tant que ces règles ne sont pas validées.

![Schéma 1 : plan à l’échelle d’une secte adulte, avec l’axe, huit cours, des rues courbes, la muraille à pans coupés, la ville et les champs](images/image-ad2d2cebad0f0d8c.png)

Ce plan utilise les tailles réelles des bâtiments au niveau maximum. Il place 63 constructions sans chevauchement, et chaque porte est accessible à pied depuis l’extérieur.

| Sol dans les murs de la secte | Version en jeu | Plan ci-dessus | But |
| --- | --- | --- | --- |
| Bâtiments | 51 à 52 % | 39 % | 45 % |
| Chemins, parvis, ronde | 5 % | 14 % | 15 % |
| Cours, jardins, service | 9 à 10 % | 47 % | 40 % |
| Sans rôle | 34 à 35 % | 0 % | 0 % |

Le plan a encore un peu trop de jardin. La cour des ancêtres (61 %) et la cour d’étude (59 %) dépassent la limite de 55 % : il faudra les resserrer.

## Règle 1 : l’axe sacré

L’axe relie la porte de ville, le portail, l’esplanade, le grand hall et la salle des ancêtres.

- Du portail au grand hall, il est droit : c’est la partie solennelle.
- Derrière le hall, la cour des ancêtres peut se décaler de 8 à 16 blocs vers la veine spirituelle.
- En ville, l’axe devient une courbe douce.
- Sur une colline, il monte de terrasse en terrasse. Près d’un lac, il suit la rive ou passe sur un pont.
- Le portail donne la direction de l’axe. Il sert d’entrée et de téléportation, et il compte dans le calcul du centre spirituel.

## Règle 2 : la cour fermée

Une cour réunit 2 à 4 bâtiments en U, en L ou en carré. C’est le modèle des temples chinois : au [temple Zhihua](https://caea.lib.uchicago.edu/dcadp/en/zhihuasi/architecture), une salle a sa cour, avec deux bâtiments plus petits face à face.

![Schéma 2 : la cour d’étude vue de dessus, avec le bâtiment principal, les ailes, la galerie, le porche, le service et la rue](images/image-d4e97ee05c57c040.png)

1. La cour est posée en premier, à côté d’une rue.
2. Le bâtiment principal se met au fond, porte vers la cour.
3. Les ailes se mettent à gauche et à droite, portes vers la cour.
4. Une galerie couverte ferme le côté de la rue. Un porche est la seule entrée.
5. Le service se met derrière les bâtiments, sur 2 à 4 blocs : bois, remises, potagers, cuves.

Ces bâtiments ouvrent sur la rue ou sur un sentier : marché, auberge, écurie, maisons, arène, hall des missions, tours, prison.

### Partager le sol sans laisser de trou

![Schéma 3 : à gauche, chaque case est donnée à la cour la plus proche ; à droite, chaque cour remplit son terrain](images/image-ece809c95b6be7bb.png)

1. **Partage** (Voronoï pondéré) : chaque case libre va à la cour la plus proche. Une cour de haut rang prend un peu plus.
2. **Remplissage** (flood-fill) : devant une porte, parvis ; entre les bâtiments, cour pavée ; derrière, service ; le reste, jardin.
3. **Petits vides** : 2 ou 3 blocs entre deux bâtiments deviennent une galerie ou une remise.
4. **Grands vides** : un jardin de plus de 6 cases reçoit un arbre, un rocher ou un bassin. L’herbe nue ne dépasse jamais 4 blocs de large.

### Faire grandir une cour

![Schéma 4 : une cour jeune, en croissance puis adulte ; la ligne de façade ne bouge pas](images/image-9095b7ba1c9793b7.png)

- La façade et la porte restent à leur place. Le bâtiment grandit vers l’arrière et sur les côtés, sur le service et le jardin.
- Une place d’aile encore vide est un jardin. Elle ne reste jamais en herbe nue.
- Quand la cour est pleine, une nouvelle cour s’ouvre au bord de la secte, reliée par une rue. La muraille l’entoure quand elle compte au moins 2 bâtiments.

## Règle 3 : des rues courbes, des cours droites

L’angle droit reste dans les cours. Dehors, les rues contournent les cours et suivent le terrain.

![Schéma 5 : grande allée, rue, allée de porte et sentier vus de dessus](images/image-f6b860258f879c07.png)

| Chemin | Largeur | Où | Matière et lampes | Rayon minimum d’un virage |
| --- | --- | --- | --- | --- |
| Grande allée | 9 blocs | Sur l’axe seulement | Andésite polie et pierre lisse, ligne claire au milieu ; lampes face à face tous les 8 blocs | 24 blocs |
| Rue | 5 blocs | En boucle autour des cours | Pierre taillée mélangée, ou terre tassée et gravier en ville ; lampes en quinconce tous les 10 blocs | 8 blocs |
| Allée de porte | 3 blocs ou plus | Du porche ou du parvis à la rue | Comme la rue ; une lampe de chaque côté | Angle droit permis |
| Sentier | 2 blocs | Jardins, champs, tours | Terre et gravier, sans lampe | Libre |

![Schéma 6 : le damier et les dents de scie sont interdits, la courbe douce est la règle ; trois façons de se rencontrer](images/image-0441746892407e7a.png)

1. Chercher le trajet le moins coûteux : la pente coûte cher, l’eau profonde et la lave sont interdites, la veine spirituelle attire.
2. Lisser ce trajet en courbe (Catmull-Rom), avec au moins 16 blocs entre deux virages.
3. Vérifier que la courbe ne touche aucun bâtiment. Sinon, reprendre le trajet à cet endroit.
4. Poser le pavage, puis les bordures, puis les lampes.

- Deux grandes rues se croisent sur une place, plus large de 2 blocs, avec un motif au centre. Les autres rencontres sont des T ou des porches.
- Deux rues parallèles à moins de 6 blocs deviennent une seule rue.
- Une impasse devient une placette, ou elle est supprimée.

## Règle 4 : le chemin touche la marche

Chaque bâtiment indique sa vraie marche : sa position, sa hauteur, sa largeur et sa direction. Le chemin part de là, et plus du bord du toit.

![Schéma 7 : le chemin s’arrête trop tôt aujourd’hui ; la règle relie marche, parvis, allée et rue](images/image-5e74587048178756.png)

1. La marche du bâtiment, sans trou ni saut.
2. Un parvis de 3 blocs de profondeur, plus large que la marche de 1 bloc de chaque côté.
3. Une allée jusqu’à la cour ou la rue.
4. Un essai : un personnage doit aller de la porte de ville jusqu’à la porte du bâtiment sans sauter. Si l’essai échoue, le bâtiment n’est pas posé là.

## Règle 5 : la porte d’abord, le mur ensuite

Le mur commence et finit aux piliers de la porte, donc il ne peut plus la traverser. Dans la version en jeu, le mur est tracé sans ouverture et 19 morceaux se retrouvent dans le portail.

![Schéma 8 : la muraille s’arrête aux piliers, et les quatre temps pour agrandir une porte](images/image-62b4c59e19fdd8f7.png)

- L’ancienne porte et 8 blocs de mur de chaque côté sont enlevés avant de poser la nouvelle.
- Le passage reste libre sur toute la largeur du chemin et sur 6 blocs de haut.
- Le mur de la ville s’appuie sur celui de la secte. Il n’y a pas de couloir vide entre les deux.

### Tracer une muraille calme

![Schéma 9 : contour brut, puis pans droits ou en biais, puis portes et mur](images/image-592f3cd60c0036c7.png)

1. **Contour brut** : entourer toutes les cours, avec un chemin de ronde de 6 blocs.
2. **Simplifier** (Douglas-Peucker) : garder les grands angles, puis fusionner chaque pan de moins de 24 blocs avec son voisin.
3. **Redresser** : chaque pan est droit ou en biais à 45°. Il s’écarte toujours vers l’extérieur, jamais vers un bâtiment.
4. **Ouvrir** : poser chaque porte au milieu d’un pan droit, jamais sur un biais ni sur un angle.
5. **Fermer** : rattacher le mur aux piliers et mettre une tour à chaque angle.

Une enceinte a 4 à 12 pans. Elle bouge pour une nouvelle cour, jamais pour un seul bâtiment.

## Règle 6 : le terrain commande la hauteur

![Schéma 10 : une colline vue de côté, avec une terrasse par cour et des escaliers entre elles](images/image-ebf8a59c0d4409c5.png)

- Chaque cour occupe une terrasse. Le terrain y est corrigé de 4 blocs au plus ; au-delà, la cour est coupée en deux terrasses.
- Un escalier aussi large que le chemin relie deux terrasses, avec un palier toutes les 5 marches. Un sentier prend une rampe douce.
- La muraille suit les courbes de niveau. Elle change de hauteur dans une tour, jamais par petits crans.
- Les ancêtres, l’étude et les anciens vont en haut. Les métiers, l’entraînement et la ville vont en bas.

## Règle 7 : régler les conflits avant de construire

Tout se prépare sur une copie du plan. Le monde ne change que si le plan entier est bon.

![Schéma 11 : déroulé d’une étape, de la demande à la pose ou à l’annulation](images/image-18780847fcebbb8d.png)

Quand deux éléments veulent la même case, celui du haut gagne. À rang égal, le plus haut niveau gagne, puis le plus ancien.

| Rang | Élément | Que fait le perdant ? |
| --- | --- | --- |
| 1 | Portail et porte de ville | Ils ne bougent jamais |
| 2 | Grand hall, esplanade, grande allée | L’esplanade glisse sur l’axe, le reste ne bouge pas |
| 3 | Bâtiments du cœur | Ils se décalent dans leur cour |
| 4 | Muraille | Elle est retracée autour |
| 5 | Autres bâtiments de la secte et de la ville | Ils se décalent, sinon ils déménagent |
| 6 | Rues et allées | Elles sont retracées avant la pose |
| 7 | Annexes, jardins, décor | Ils disparaissent puis sont refaits |

- Un bâtiment qui cède a sa nouvelle place avant qu’on enlève l’ancien. Sans place, le demandeur se décale ou attend 10 jours.
- Trois bâtiments au plus bougent dans la même étape, sept pour le grand hall. On libère le rang 7 en premier, puis on remonte.
- Le calcul et la pose sont répartis dans le temps, pour ne pas ralentir le jeu.

### Les bons et les mauvais voisins

| Bâtiment | Reste loin de | Distance minimum |
| --- | --- | --- |
| Forge | Bibliothèque, méditation | 76 blocs |
| Forge | Maître, ancêtres | 85 blocs |
| Arène, entraînement | Bibliothèque, méditation | 54 blocs |
| Prison | Grand hall | 128 blocs |
| Prison | Maître, ancêtres | 102 blocs |

Les distances vont de centre à centre. Le jardin d’herbes et la méditation cherchent l’eau et la veine spirituelle.

### Les 10 contrôles avant chaque pose

Un seul contrôle raté annule l’étape.

1. Aucune construction n’en recouvre une autre, toits compris.
2. Aucun morceau de mur ne se trouve dans une porte.
3. Chaque passage de porte est libre.
4. Chaque marche touche un parvis.
5. On peut marcher du dehors jusqu’à chaque bâtiment.
6. Aucune case dans les murs n’est sans rôle.
7. Aucun chemin ne finit dans le vide.
8. Il ne reste aucun bloc de l’ancienne version.
9. Aucune herbe nue ne dépasse 4 blocs de large.
10. Dans chaque cour, 25 à 55 % du terrain est en cour, jardin ou service.

## Où va chaque bâtiment

| Cour | Au fond | Ailes et voisins | Sol et ambiance |
| --- | --- | --- | --- |
| Axe | Grand hall | Esplanade, portail | Grande allée, lanternes |
| Ancêtres | Salle des ancêtres | Autel, arbre de la secte | Pierre claire, encens, deux grands arbres |
| Étude | Bibliothèque | Formations, méditation, pagode en bordure | Bassin, rocaille, calme |
| Anciens | Résidence du maître | Maisons d’anciens, méditation privée | Jardin privé, muret bas |
| Vie | Dortoir | Trois autres dortoirs, puits au centre | Potagers, linge, bois |
| Intendance | Cuisine | Entrepôt, bains, puits au centre | Caisses, bois, cuves |
| Métiers | Alchimie | Forge, jardin d’herbes | Gravier, charbon, eau |
| Martiale | Arène | Entraînement, caserne, prison près du mur | Sable tassé, bannières, mannequins |
| Accueil | Hall des missions | Bancs, panneaux, chemin vers la porte secondaire | Pavé |
| Ville | Marché, auberge | Écurie, maisons, puits | Terre tassée, étals, clôtures |
| Hors des murs | Champs | Sentiers | Terre labourée, canaux |

Les tours de guet se posent aux angles de la muraille.

## Ce que j’ai ajusté dans la proposition

| Proposition | Règle retenue | Raison |
| --- | --- | --- |
| Rayon de virage de 8 blocs partout | 8 pour une rue, 24 pour la grande allée | Avec 9 blocs de large, le bord intérieur se casserait |
| Rues à 22,5° | Courbe continue, dessinée bloc par bloc | Le sol accepte toutes les courbes, donc aucun angle fixe n’est nécessaire |
| Muraille lissée librement | Pans droits ou à 45° seulement | Les autres angles font des marches irrégulières |
| Morceaux de mur actuels | Mur en biais tracé bloc par bloc | Les morceaux de 8 blocs n’ont que 4 orientations |
| Enceinte de 4 à 8 pans | 4 à 12 pans | Le plan à l’échelle en demande 10 |
| Voronoï refait à chaque étape | Une case construite garde sa cour | Sinon les jardins changeraient de propriétaire à chaque nouvelle cour |
| Bains et entrepôt dans deux cours à la fois | Cour d’intendance | Chacun n’existe qu’une fois, et ils servent la cuisine et les dortoirs |
| Prison dans la cour de vie | Près du mur, côté martial | Elle doit rester à 128 blocs du grand hall |
| Forge sous le vent | Distances entre voisins | Minecraft n’a pas de vent |
| 35 à 40 %, et 25 à 55 % | 40 % pour toute la secte, 25 à 55 % pour chaque cour | Le premier est le but, le second est la tolérance |
