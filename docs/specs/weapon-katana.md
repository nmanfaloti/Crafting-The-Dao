# Spec : Le katana

Statut : codé, à juger en jeu. Les détails marqués *(choix par défaut)* n'ont pas fait l'objet d'un QCM. Complète `combat.md`, `combat-styles.md` et `combat-depth.md`.

## Objectif
Un combat différent de celui de l'épée. L'épée enchaîne ; le katana **attend, puis coupe une fois** : immobilité, un éclair, une pose longue tenue. Ses coups ne laissent qu'un fil de lumière, jamais une large bande. Ni pierres ni secousses au sol.

## Le fourreau
- Laque noire, laiton et cordon, dans le style de la lame. Porté à la hanche gauche, dans le dos avec le katana quand on ne se bat pas.
- Chaque geste dit où en est la lame : dégainée, ou plus ou moins rentrée. La main gauche tient alors le fourreau.
- Il se voit à la troisième personne, et à la première quand la lame y est.

## Sans style
Deux mains sur la longue poignée.

| Coup | Geste |
|---|---|
| Garde au repos | Lame dressée près de l'épaule droite, corps bas |
| 1 | Grande coupe de droite à gauche, corps penché |
| 2 | Le retour, en montant |
| 3 | Coupe à deux mains, du ciel au sol, pose basse tenue |
| Coup lourd | Lame cachée derrière la hanche, puis coupe au ras du sol |
| Contre | Un pas de côté et une coupe |
| Fins | Envol après 1 coup, Rejet après 2, Balayage après 3 : un coup plus tôt que les autres armes *(choix par défaut)* |
| En l'air | Deux coupes et un écrasement |
| Exécution | Une coupe, puis la lame reste immobile |

## Style « Éclair au Fourreau » (`katana/lightning`)
Accroupi, lame au fourreau, main sur la poignée.

| Coup | Geste |
|---|---|
| 1 | Dégaine à l'horizontale, pas glissé |
| 2 | Coupe à deux mains, du haut |
| 3 | Diagonale montante |
| 4 | Rengaine, puis dégaine plus loin avec un grand pas. Une blessure s'ouvre 0,4 s après : 0,6 fois l'arme au passage, 0,4 fois ensuite *(choix par défaut)* |
| Coup lourd | Attend au fourreau, étincelle à la garde, dégaine avec un grand pas |

### Technique (V) : Traversée
- Accroupi 0,6 s, étincelle à la garde, puis 8 blocs en 0,2 s **à travers** les ennemis. Un seul fil de lumière.
- Finit un genou au sol, dos à la cible, le katana rentre lentement.
- Au déclic de la garde, 0,5 s après le passage, les blessures s'ouvrent : c'est là que la cible est touchée.
- Posture 22, repos 130 ticks, 3 % du Qi *(choix par défaut)*.

### Technique secrète (V maintenu) : Lune Immobile
- On garde V enfoncé : la lame rentre, une grande lune pâle monte derrière soi en **1,5 s**. Une étincelle à la garde dit qu'elle est pleine.
- On relâche V : une seule coupe, immense, jusqu'à 8 blocs devant soi. La lune est tranchée en deux, un seul trait de lumière, celui de la lame ; la vue s'assombrit 0,3 s pour ceux qui sont à moins de 12 blocs (suit l'option d'accessibilité sur les effets d'écran).
- La force vient de la charge : 20 % sans attendre, tout à 1,5 s. Au bout de 4 s le coup part seul.
- Ne se garde pas. Pleine : posture 60, 3,5 fois l'arme. Pendant la charge, on peut être touché.
- Repos 400 ticks, 8 % du Qi *(choix par défaut)*, même relâchée trop tôt.

## Pour les autres armes
- **Blessures tardives** : un coup les déclare dans ses données, sans code.

  `"feats": [{ "kind": "wounds", "at": 11, "after": 8, "every": 2, "count": 3, "cut": { un coup } }]`

  `at` : quand on retient ceux que le coup a touchés. `after` : ticks jusqu'à la première. `every`, `count` : les suivantes. `cut` : ce que fait chacune. Elles s'ouvrent même si l'auteur fait déjà autre chose. Marche aussi pour une technique.
- **Un coup à charger** : `"gather": { "full": 30, "most": 80, "least": 0.2 }` dans un coup lourd ou dans celui d'une technique secrète. `full` : ticks pour toute sa force ; `most` : il part seul ; `least` : sa part de force sans attendre.

## Limites
- Un ennemi du mod charge toujours la Lune Immobile jusqu'au bout.
- À la première personne, la lame au fourreau est surtout cachée sous la barre d’objets : on voit le poing et la poignée. Le fourreau reste à sa place quand la lame en sort, quitte l’écran pendant le coup, et revient le long de la lame quand elle rentre.
- À la première personne seulement, la lame est montrée 1,25 fois plus longue hors combat et en blocage, où elle paraissait courte ; la poignée ne change pas. En position de combat et pendant un coup, elle a sa vraie longueur. Fourreau et flamme la suivent.
- Les dégâts ne sont pas équilibrés.
