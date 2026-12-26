# Spec : Arc

Statut : première version, à valider en jeu. Les détails marqués *(choix par défaut)* n'ont pas fait l'objet d'un QCM. Complète `combat.md`, `combat-styles.md` et `combat-depth.md`.

## Objectif
Une arme de distance qui se bat comme les autres : mêmes touches, même posture, même garde. L'arc tire à chaque clic, et son bois frappe quand l'ennemi est trop près.

## Tenue
- L'arc est dans la main gauche, la droite tire la corde jusqu'à la joue avec une flèche dessus. La corde suit la main, puis tremble après le tir.
- Hors combat, il pend bas sur le côté gauche.
- À la première personne, au moment de tirer, l'arc est **droit**, à peine penché, à droite de la visée ; la flèche part de la joue et pointe vers le viseur. La cible reste dégagée à sa gauche.

## Flèches
- Sans munitions *(choix par défaut)*. Chaque flèche vole vraiment : 64 blocs par seconde, arrêtée par les murs, 24 blocs de portée au plus *(choix par défaut)*.
- Elle part vers le centre de l'écran, donc vers la cible verrouillée s'il y en a une. Un ennemi vise celui qu'il combat.

| Face à une flèche | Effet |
|---|---|
| Rien | dégâts et posture, comme un coup |
| Garde | aucun dégât, posture perdue |
| Déviation | aucun dégât, contre ouvert ; l'archer ne perd pas de posture, car il est loin *(choix par défaut)* |
| Esquive | la flèche passe et continue |

## Sans style

| Coup | Geste | Dégâts (× l'arme) |
|---|---|---|
| 1 | Fente basse, tir vif aux trois quarts de la corde ; le bras droit reste jeté en arrière | 0,8 |
| 2 | Grand pas de côté au ras du sol, buste couché, et tir | 0,85 |
| 3 | Arc à plat, trois flèches en éventail, le corps rejeté en arrière | 0,6 par flèche |
| Lourd | Se charge **2 s** : corde tirée en trois crans, un éclat à chacun ; reste tendue tant qu'on tient (6 s au plus). Relâché trop tôt, il ne vaut que 30 % | 0,33 à 1,75 |
| Contre | Tir à bout portant, un pas en arrière | 0,9 |
| Envol | Le bois remonte sous l'ennemi | 1, projette en l'air |
| Rejet | Coup de bois, puis tir à bout portant | 0,7 puis 1,3, repousse loin |
| Balayage | Tour complet au ras du sol avec l'arc | 1, tous ceux autour |
| En l'air | Trois tirs vers le bas ; clic maintenu : tir au sol | 0,8 / 2 × 0,5 / 0,8 ; 1,2 |
| Exécution | Flèche à bout portant | 4 |

Tous ces chiffres sont des *(choix par défaut)*. La posture va de 10 à 12 pour un coup léger, 40 pour le lourd.

## Lune Tendue
Royaume 2. Les coups du style :

1. Glissade sur un genou, corps renversé, tir à pleine corde.
2. Roue de l'arc qui remonte et touche, puis tir en fin de tour.
3. Bond de côté, couché en l'air, deux flèches.
4. Arc à plat au ras du sol, cinq flèches, les pieds glissent en arrière.
5. Salto arrière : une flèche au départ, une à l'arrivée.
- Coup lourd : sur une jambe, arc vers le ciel, la visée descend. La flèche traverse tout le monde.
- Contre, fins d'enchaînement, coups en l'air et exécution : ceux de l'arc sans style *(choix par défaut)*.

### Technique (V)
- Saut arrière de 6 blocs, intouchable en l'air, six volées de deux flèches vers le sol (0,25 fois l'arme chacune).
- Réception sur un genou, puis une flèche qui traverse tout sur 24 blocs et ouvre un sillon dessous (1,6 fois).
- Repos 6,5 s, 3 % du Qi.

### Technique secrète (V maintenu) : Pluie du Neuvième Ciel
- Une flèche part droit vers le ciel. Le jour s'assombrit, une lune s'ouvre, puis le silence.
- 2 s plus tard, une colonne de lumière tombe sur la cible visée ou sur l'endroit regardé : 3 fois l'arme et 45 de posture à 2,6 blocs, projette en l'air. Elle ne se garde pas, elle s'esquive.
- Puis 1,2 s de pluie de flèches à 7 blocs : quatre passages de 0,27 fois l'arme.
- La lumière suit la cible, puis se fixe au sol 0,6 s avant la chute : c'est le moment de partir. Elle se voit à 160 blocs.
- L'archer est libre bien avant la chute et peut continuer à tirer.
- Repos 20 s, 8 % du Qi.

## Technique
- `ArrowFeat`, `StepFeat` et `SkyfallFeat` se déclarent dans les données d'un coup, liste `feats` : d'autres armes peuvent s'en servir.
- Un coup sans `sweep` ne touche personne par lui-même : seules ses flèches touchent.
- `ahead` négatif dans un saut (`leap`) : il part en arrière.
- `legs` dans un geste : les jambes font le geste même si le corps se déplace (pas, saut), au lieu de marcher.
- Les gestes disent où en est la corde (`pull`) et quand elle est lâchée (`shots`).

## Limites
- Les ennemis errants ne portent pas encore d'arc : leur façon de garder leurs distances reste à écrire.
- L'arc se tient toujours à gauche ; une main principale gauche ne se bat pas, comme pour les autres armes.
- Une flèche plantée dans un mur disparaît après 3,5 s et ne se ramasse pas.
- Seul l'arc mortel existe.
