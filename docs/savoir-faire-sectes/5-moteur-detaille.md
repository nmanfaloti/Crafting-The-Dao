# Le moteur en détail

Le moteur calcule la secte sur un plan de 736 × 736 cases, vérifie le plan, puis pose seulement les blocs qui ont changé. La pose est étalée dans le temps pour ne pas ralentir le jeu.

## Une étape, dans l'ordre

1. Le temps passe : énergie, population, richesse, menace.
2. Le noyau spirituel glisse un peu vers son nouveau centre.
3. La liste des besoins est classée du plus urgent au moins urgent. Le niveau du grand hall limite tout le reste.
4. Une seule action : bâtir, agrandir, déménager, réparer, mettre en ruine, tracer la muraille ou ajouter une annexe. Si la plus urgente est trop chère, la secte attend.
5. Les contrôles passent sur le plan. Un seul raté annule l'étape et tout revient comme avant.
6. Les blocs sont calculés et comparés à l'étape précédente. Seule la différence est posée.

## Réglages importants

| Réglage | Valeur | Où |
|---|---|---|
| Écart minimum entre deux bâtiments | `GAP` = 3 | `SectGrowth` |
| Marge au bord du plan | `EDGE` = 14 | `SectGrowth` |
| Énergie demandée par le portail | 0, 65, 110 | `rules.json` |
| Densité du cœur (mini, cible, maxi) | 0,35 / 0,5 / 0,65 | `DENSITY` |
| Densité de l'anneau interne | 0,4 / 0,6 / 0,75 | `DENSITY` |
| Densité de la ville | 0,3 / 0,55 / 0,7 | `DENSITY` |
| Densité de la frontière | 0,1 / 0,25 / 0,4 | `DENSITY` |
| Cour : bande au bord de la rue, service, demi-rue | 6, 3, 4 | `SectCourts` |
| Muraille : morceau, pan minimum | 8, 24 | `SectWalls` |
| Îles : montée, vide dessous, pente des sentiers | 80, 8, 0,45 | `SectSky` |

## `rules.json`

| Champ | Sens |
|---|---|
| `poids` | Ordre dans une même catégorie |
| `anneau` | `coeur`, `interne`, `ville` ou `frontiere` |
| `max` | Nombre d'exemplaires aux rangs 1, 2 et 3 |
| `niveaux` | Conditions de chaque niveau : un bâtiment (`hall:2`) ou un seuil (`qi`, `disciples`, `richesse`, `menace`, `combat`) |
| `aura` | Énergie donnée |
| `tire` | Force qui attire le centre |
| `ou` | Distance idéale d'un voisin ou de l'eau |
| `fuit` | Distance minimale d'un voisin (feng shui) |

## Les algorithmes et leur raison

| Partie | Méthode | Pourquoi |
|---|---|---|
| Rues | Trajet le moins coûteux (A*), puis courbe Catmull-Rom | Pas de quadrillage, et la pente est évitée |
| Hauteur des rues | Un bloc de différence au plus entre deux cases | On marche partout sans sauter |
| Cours | Le terrain adulte est gardé, la façade ne bouge jamais, le bâtiment grandit derrière | Pas de déménagement en chaîne |
| Muraille | Grand rectangle, puis encoches et coins coupés, pans droits ou à 45° | Pas de dents de scie |
| Portes | La porte d'abord, le mur s'arrête à ses piliers | Aucun mur dans un passage |
| Terrain | Relief adouci par degrés, petites eaux comblées, talus vers le vrai sol | La secte pousse aussi en montagne |
| Arbres | Chaque feuille appartient au tronc le plus proche | Un arbre touché part en entier |
| Vides | Ronde, service ou jardin planté | Aucun sol sans rôle |
| Lumière | Recherche des cases noires, dehors, dedans et sur les toits | Pas de monstres |

## L'eau

- Une source posée ne touche jamais le vide.
- Les blocs solides sont posés avant l'eau.
- Une cascade part d'une grotte ou d'une encoche, tombe entre des rochers, s'élargit en descendant et finit dans un bassin creusé.
- Un lac naturel a une rive irrégulière, une presqu'île, 1 à 4 blocs de fond selon la distance au bord, des rochers en groupes et un ruisseau qui serpente.
- Peu de nénuphars, par groupes de 3 à 5.
- L'eau coule après la pose : attendre plusieurs minutes avant de mesurer les fuites.

## Les îles volantes

- Il y en a cinq. Elles arrivent à la toute fin, une par une, et chacune est reliée à pied.
- Dessous : une roche en pointe irrégulière, jamais un cône lisse.
- Bord : des rochers groupés, jamais une rangée de poteaux.
- Le rôle se comprend au premier regard. L'île de l'épreuve céleste a une plateforme à trois marches, un yin-yang, huit piliers avec paratonnerres, un nuage d'orage et un coussin de méditation.
- Un nuage se fait avec des boules le long de deux bras en spirale. Un disque plein ressemble à une soucoupe.

## Contrôles

- Sur le plan : aucun bâtiment ne se touche, aucun ne couvre un chemin, aucune rue ne coupe une cour, chaque marche touche sa cour, chaque cour est reliée, aucun mur ne bouche une porte ni une rue.
- Sur les blocs calculés : un personnage marche depuis le portail et doit atteindre chaque bâtiment et chaque île (`parcours.py`, `verifie_iles.py`).
- En jeu : aucun bloc inconnu, aucune erreur, eau mesurée après plusieurs minutes.
- Terrains d'essai : plat, collines, montagne raide, bord de l'eau, et deux vrais endroits du jeu.
