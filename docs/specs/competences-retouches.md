# Spec : Retouches de trois compétences

Statut : **validée le 2026-12-30**, avec une limite de 5 % ajoutée à l'Art des étoiles.

Change trois compétences de `competences-douze-suivantes.md`. Ce qui n'est pas écrit ici ne bouge pas : royaume, coût, durée, maîtrise, boss, équipes, résistance de 5 s des joueurs.

Les valeurs marquées * sont des choix par défaut, réglables dans les fichiers de données.

## 1. Mue de la cigale : frapper en ressortant

- Le lanceur réapparaît derrière l'attaquant, puis **frappe tout seul**, 0,25 s* après. Rien à appuyer.
- Coup de paume chargé de Qi : 5 dégâts*, avec ou sans arme en main. +10 % par rang*. Contre un joueur : la moitié*.
- L'attaquant perd toujours 15 de posture*, mais au moment du coup, plus au moment de la mue.
- Le coup vient de derrière : il ne se garde pas, sauf si l'attaquant a eu le temps de se retourner. Il s'esquive.
- Réapparu à côté, faute de place derrière : il frappe aussi.
- Attaquant à plus de 3 blocs* au moment du coup, mur entre les deux, lanceur paralysé ou scellé : pas de coup.
- Attaquant à plus de 12 blocs, comme un archer : le lanceur recule de 3 blocs, sans frapper.
- Vu : un geste de paume net, et une trace courte de la couleur de la peau vide.

## 2. Art qui absorbe les étoiles : boire à distance

- On boit **dès que l'ennemi est saisi**, à toute la portée : 8 blocs, +1 par rang.
- L'ennemi est toujours attiré vers la main, mais ce n'est plus nécessaire pour boire.
- **Un monstre ne rend jamais plus de 5 %*** du Qi du lanceur par lancer, au premier rang. Au-delà, il est encore attiré et blessé, mais ne donne plus rien.
- Sur un joueur, pas de cette limite : son Qi est vraiment pris dans le sien.
- **Les Cultivateurs et artistes martiaux** sont bus comme des joueurs : ils ne perdent pas de vie, et cette limite ne vaut pas pour eux. Ils n'avaient pas de réserve ; elle contient 100* pour un disciple, 175* pour un expert, 250* pour un maître. Elle se remplit comme celle d'un joueur. Vide, elle ne donne plus rien.
- Leurs arts restent gratuits, même la réserve vide.
- **Le Qi monte avec le rang de maîtrise*** :

| Rang | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| Bu par seconde | 3 % | 4 % | 5 % | 6 % | 7 % |
| Rendu par un monstre, au plus | 5 % | 7 % | 9 % | 11 % | 13 % |
| Limite avant de se blesser | 6 % | 8 % | 10 % | 12 % | 14 % |

- La limite arrive donc toujours après 2 s.
- **En 3e personne**, le corps cache le bras qui noircit : un arc sous le viseur montre la limite au lanceur seul. Il se remplit en bleu, devient rouge aux trois quarts et se brise si on boit trop.
- Rien d'autre ne change : arrêt si un mur passe entre les deux, si l'ennemi sort de la portée ou si le lanceur est blessé.
- Vu : les filets de lumière coulent de l'ennemi jusqu'à la main dès le début.

Conséquence : la limite arrive après 2 s de touche maintenue, au lieu de 2 s collé à l'ennemi.

## 3. Doigt qui scelle : toucher suffit

**Revu le 2026-12-30** : les ronds à viser, essayés d'abord, sont abandonnés.

- Chaque doigt qui touche le corps allume un point, où qu'on vise. Au troisième, l'ennemi est scellé.
- Gardé, dévié, esquivé ou arrêté par un bouclier : aucun point.
- Les points s'effacent **10 s*** après le dernier, au lieu de 6.
- Les points s'allument du côté du lanceur : on les voit aussi sur un ennemi touché de dos.

## Découpage

| Élément | Changement |
|---|---|
| `CicadaMoult` | Un coup facultatif `blow` : délai, portée, force, part contre les joueurs |
| `StarDrain` | La distance `near` disparaît, et un champ `from_monsters` limite ce que rend un monstre. Les parts de Qi ont une valeur de départ et une hausse par rang |
| `StarDrainGauge` | Nouveau : l'arc en 3e personne |
| `SealingFinger` | Les places des points passent dans le JSON |
| `SealMarks` | Lit les places du serveur au lieu des siennes |

- Le nombre de points à allumer est le nombre de places écrites dans le JSON.
- Réutilisé : `Defence`, `InnerBlast.hurt`, `Relocation`, `StarInk`. Aucun fichier de combat des coéquipiers modifié.

## Optimisation
Le coup de la mue n'est suivi que pendant ses 0,25 s. Rien de plus à chaque tick.

## Tests
Sans hasard : coup donné derrière et à côté, aucun coup sur un archer lointain, derrière un mur ou une fois scellé ; moitié contre un joueur ; Qi bu de loin, réserve d'un Cultivateur qui se vide puis se remplit, 5 % au plus d'un monstre, excès à la limite de chaque rang ; point allumé où qu'on vise, de dos, et aucun de plus à travers une garde ; troisième point qui scelle ; points effacés après 10 s.

## Hors périmètre
Le coût des trois compétences.

## Images
Le geste de paume t'est montré avant d'être codé.
