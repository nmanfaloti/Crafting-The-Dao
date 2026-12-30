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
- **Un monstre ne rend jamais plus de 5 %*** du Qi du lanceur par lancer. Au-delà, il est encore attiré et blessé, mais ne donne plus rien.
- Sur un joueur, pas de cette limite : son Qi est vraiment pris dans le sien.
- **Les Cultivateurs et artistes martiaux** sont bus comme des joueurs : ils ne perdent pas de vie, et la limite de 5 % ne vaut pas pour eux. Ils n'avaient pas de réserve ; elle contient 100* pour un disciple, 175* pour un expert, 250* pour un maître. Elle se remplit comme celle d'un joueur. Vide, elle ne donne plus rien.
- Leurs arts restent gratuits, même la réserve vide.
- Rien d'autre ne change : 3 % par seconde, excès au-delà de 6 %, arrêt si un mur passe entre les deux, si l'ennemi sort de la portée ou si le lanceur est blessé.
- Vu : les filets de lumière coulent de l'ennemi jusqu'à la main dès le début.

Conséquence : la limite de 6 % arrive après 2 s de touche maintenue, au lieu de 2 s collé à l'ennemi.

## 3. Doigt qui scelle : viser les ronds

- **Premier doigt** : comme aujourd'hui, il suffit de toucher l'ennemi. Il allume le premier point.
- Un **rond** apparaît alors sur le corps, là où sera le point suivant. Il faut le viser avec le viseur.
- La visée est tolérante : à 0,3 bloc* du centre du rond, ça compte. Sur une grande créature, le rond et la tolérance grandissent avec elle.
- **Rond touché** : le point s'allume et le rond passe à la place suivante. Au troisième point, l'ennemi est scellé.
- **Rond manqué, mais ennemi touché** : les dégâts et la posture comptent, aucun point ne s'allume. Les points déjà là restent, et leurs 6 s ne repartent pas.
- Ordre fixe, sans hasard : épaule, autre épaule, ventre.
- Le rond est toujours **tourné vers le lanceur** : on peut donc sceller un ennemi de dos.
- Lui seul voit le rond. Les points allumés restent vus de tous.
- Chaque lanceur a son propre rond, mais les points d'un ennemi restent communs, comme aujourd'hui.
- Le rond est un anneau fin et vide au milieu : il ne cache ni l'ennemi ni le viseur.

## Découpage

| Élément | Changement |
|---|---|
| `CicadaMoult` | Un coup facultatif `blow` : délai, portée, force, part contre les joueurs |
| `StarDrain` | La distance `near` disparaît, et un champ `from_monsters` limite ce que rend un monstre |
| `SealingFinger` | Les places des points et la tolérance passent dans le JSON |
| `Seals` | N'ajoute un point que si le rond est visé |
| `SealMarks` | Lit les places du serveur au lieu des siennes, et dessine le rond |

- Le serveur décide seul si le rond est touché, avec les mêmes places que celles dessinées.
- Le nombre de points à allumer est le nombre de places écrites dans le JSON.
- Réutilisé : `Defence`, `InnerBlast.hurt`, `Relocation`, `StarInk`. Aucun fichier de combat des coéquipiers modifié.

## Optimisation
Le rond visé n'est calculé qu'au moment du doigt, pour la seule cible touchée. Le coup de la mue n'est suivi que pendant ses 0,25 s. Rien de plus à chaque tick.

## Tests
Sans hasard : coup donné derrière et à côté, aucun coup sur un archer lointain, derrière un mur ou une fois scellé ; moitié contre un joueur ; Qi bu de loin, réserve d'un Cultivateur qui se vide puis se remplit, 5 % au plus d'un monstre, excès inchangé à 6 % ; rond visé, manqué, vu de dos et sur une grande créature ; troisième point qui scelle.

## Hors périmètre
Le coût des trois compétences.

## Images
Le geste de paume et le rond te sont montrés avant d'être codés.
