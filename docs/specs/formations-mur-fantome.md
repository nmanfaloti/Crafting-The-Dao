# Specs : Mur Fantôme (幻壁陣)

Statut : validé le 25 décembre 2026, codé et testé le même jour. Le dessin du cercle reste à valider sur image.

## 1. Objectif

Une nouvelle formation où l'on pose soi-même des **blocs fantômes**. De dehors, ils ont l'air vrais. En réalité il n'y a
rien : on les traverse. Exemple : un pan de mur qui cache l'entrée d'une base.

Différence avec la Dissimulation : elle remplace toute la zone par le terrain naturel. Ici, seuls les blocs choisis par
le joueur changent, le reste se voit normalement.

## 2. Ce que chacun voit

| Où est le joueur | Ce qu'il voit |
|---|---|
| Loin d'un bloc fantôme, dans la zone ou dehors | Le bloc, comme un vrai. Pareil pour un étranger, un ami ou le propriétaire |
| Tout près d'un bloc fantôme | Ce bloc s'efface pour lui seul : il voit le passage à travers |
| En mode pose | Tous les blocs fantômes à moitié transparents (§ 4) |

- **Où les poser :** n'importe où dans la zone.
- **Distance d'effacement**, réglable par le propriétaire dans l'écran : **1, 2, 3 ou 5 blocs**. 1 par défaut, le plus
  discret. Elle se compte entre le corps du joueur et le bloc, en hauteur aussi.
- Chaque bloc s'efface séparément : un trou s'ouvre autour du joueur, le reste du mur reste visible.
- L'effacement et le retour sont un fondu très court. Les autres joueurs voient toujours le mur entier.

## 3. Comportement d'un bloc fantôme

- **Joueurs, monstres et animaux** le traversent. Un joueur n'est ni ralenti ni repoussé.
- **Flèches et projectiles** le traversent, dans les deux sens.
- **Casser :** un étranger peut le viser et taper dessus, mais il ne se casse jamais. C'est un indice pour un joueur
  attentif.
- **Clic droit ou pose d'un bloc contre lui :** rien ne se passe pour un étranger.
- Il ne tombe pas, ne donne aucun objet, et ne bloque ni l'eau ni la vraie lumière. Son ombre ou sa lueur (torche) ne se
  voit qu'à l'écran : un monstre peut apparaître comme s'il n'y avait rien.
- Il n'existe pas pour la redstone, les pistons et les entonnoirs. Un vrai bloc posé à sa place l'efface.
- Il cache aussi à la vue les joueurs et les coffres qui sont derrière. Le nom des joueurs reste visible à travers,
  comme à travers un vrai mur, sauf s'ils sont accroupis.

## 4. Poser et retirer

- Un bouton **« Pose : non / oui »** dans l'écran de la formation, réservé au propriétaire.
- **Clic droit** avec un bloc : le bloc posé dans la zone est fantôme. **Il n'est pas consommé.** Hors de la zone, il se
  pose normalement.
- **Clic gauche** sur un bloc fantôme : il est retiré tout de suite. Les vrais blocs ne peuvent pas être cassés pendant
  la pose, pour éviter les erreurs.
- On peut poser un bloc fantôme contre un autre, et il garde son sens (escalier, bûche…).
- Le nombre posé et le maximum s'affichent à l'écran pendant la pose.
- La pose s'arrête avec le bouton, en s'éloignant de plus de 8 blocs de la zone, à la déconnexion, ou si la formation
  s'éteint.
- Un bouton **« Tout retirer »**, visible pendant la pose, à cliquer deux fois.

**Blocs permis :** tous ceux qui se posent en un seul bloc et n'ont pas de contenu : pierre, bois, verre, feuilles,
escaliers, dalles, torches, fleurs. **Refusés :** portes, lits, coffres, fourneaux, panneaux, liquides, et les blocs des
formations. Une liste (tag) permet d'en refuser d'autres.

**Emplacement :** seulement là où il y a de l'air ou de l'herbe. Pour cacher une porte ou un coffre, on pose le mur devant.

## 5. Niveaux

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Blocs fantômes | 16 | 48 | 128 | 256 |
| Distance max du cœur aux drapeaux | 3 | 5 | 8 | 12 |
| Hauteur | comme les autres formations | | | |

- Zone **carrée**, plus facile à aligner sur une base.
- Cristaux ×1. Une même personne peut en avoir plusieurs, une par passage.
- Se fait avec des runes ou avec un cœur et des drapeaux. Reliable à la Grande Protection et au Collecteur de Qi.
- Expérience de formation : quand un étranger s'approche à moins de 8 blocs, au plus une fois par minute.

## 6. Éteinte ou percée

- Éteinte, sans énergie ou percée : les blocs fantômes disparaissent pour tous. Ils sont gardés, et reviennent quand la
  formation se rallume.
- Cœur détruit : ils sont perdus.
- Zone ou niveau plus petit qu'avant : ceux qui dépassent sont cachés, pas effacés.
- **Cercle au sol :** caché de base pour tout le monde. Le propriétaire et ses amis peuvent l'afficher pour eux avec le
  bouton « Afficher » habituel. Un étranger ne le voit jamais.
- **Cœur, drapeaux et runes au sol :** complètement invisibles pour ceux qui ne sont ni propriétaire ni amis, tant que la
  formation tourne. Pas de contour ni d'infobulle en les visant, pas de lumières qui partent des drapeaux.
- Ils restent solides : on peut s'y cogner, les casser lentement et y chercher le point faible, comme avant. Ils
  redeviennent visibles quand la formation est éteinte ou percée.
- **La même règle s'applique à la Dissimulation**, pour un étranger entré dans la zone. C'est un réglage dans les données
  (`look.hides_parts`), utilisable par une autre formation.

## 7. Runes

La plupart reprennent des effets qui existent déjà.

| Rune | Effet | Rune | Effet |
|---|---|---|---|
| Bois | Les amis dans la zone récupèrent 1 point de vie toutes les 5 s | Foudre | Éclair de 4 dégâts sur un ennemi qui entre, une fois par minute |
| Feu | Un ennemi qui entre brille 10 s pour vous | Vent | Les amis vont 15 % plus vite dans la zone |
| Terre | Blocs fantômes +50 % | Ombre | Pour un étranger, un bloc ne s'efface qu'une fois dedans |
| Métal | Les blocs fantômes arrêtent les flèches des ennemis | Temps | Le mur reste 60 s quand le cristal est épuisé |
| Eau | Un ami qui sort est invisible 5 s | Âme | Alerte quand un étranger est à moins de 16 blocs |

Harmonies, conflits et combinaisons secrètes : comme pour les autres formations.

## 8. Apparence

- Un cercle propre à la formation : un mur de briques dont une partie s'efface en brume, et la rune centrale 幻
  (illusion). Dessin validé sur image avant le code.
- Une légère ondulation autour du joueur qui traverse un bloc fantôme, visible de lui et de ses amis seulement.
- Plan de formation, page dans le livre, textes français et anglais.

## 9. Cas limites

| Cas | Résultat |
|---|---|
| Joueur juste à la distance d'effacement | Le bloc revient 0,5 bloc plus loin : pas de clignotement |
| Étranger qui tape ou clique vite | Le bloc reste affiché, sans apparaître ni disparaître |
| Deux Murs Fantômes qui se touchent | Chacun suit son propre réglage de distance. Un emplacement appartient à un seul |
| Mur Fantôme dans une Dissimulation | Pour un étranger, la Dissimulation l'emporte : il voit le terrain naturel |
| Vu par un portail de Téléportation | Les blocs fantômes n'apparaissent pas à travers le portail |
| Eau ou sable qui arrive à l'emplacement | Le vrai bloc prend la place, le fantôme est effacé |
| Redémarrage du serveur | Les blocs fantômes sont gardés, la pose est arrêtée |
| Bloc d'un mod retiré depuis | Ignoré, sans bloquer la formation |
| Joueur en spectateur | Voit les blocs s'effacer comme les autres |

## 10. Découpage

| Fichier | Rôle |
|---|---|
| `formation/phantom/PhantomWallEffect` (nouveau) | L'effet et son tableau de niveaux |
| `formation/phantom/PhantomBlocks` (nouveau) | La liste des blocs fantômes, sauvegardée avec la formation |
| `formation/phantom/PhantomPlacing` (nouveau) | Le mode pose : qui pose, poser, retirer |
| `formation/phantom/PhantomWall` (nouveau) | Suit la formation : expérience, règles des runes |
| `formation/phantom/PhantomWalls`, `PhantomHandler` (nouveaux) | Trouver les blocs fantômes, et faire comme s'ils étaient là quand un joueur clique dessus |
| `client/…/phantom/PhantomWorld` (nouveau) | Les blocs dans la copie du monde du joueur, et leur effacement |
| `client/…/phantom/PhantomPlacer` (nouveau) | Les clics et le compteur du mode pose |
| `client/…/phantom/PhantomWallRenderer`, `PhantomRipples`, `PhantomWallCircle` (nouveaux) | Fondu et mode pose, ondulation, cercle |
| `data/…/formation/phantom_wall.json`, plan, tag, textes, livre | Données |

- Le jeu du joueur reçoit la liste et pose ces blocs **dans sa propre copie du monde seulement**. Il les retire lui-même
  selon la distance, avant le contact : le serveur n'y touche pas et rien n'est ajouté dans le vrai monde.
- Essai fait le 25 décembre 2026 : même image qu'un vrai mur de jour et de nuit, traversée en courant sans à-coup,
  +0,02 ms par image avec 1 024 blocs.
- Conséquence : un joueur qui modifie son jeu pour tricher pourrait repérer les blocs fantômes.
- Ils sont donc dessinés avec le reste du monde, sans dessin à part.
- Réutilisés : hologramme des drapeaux, zones, runes, droits, journal, écran de formation.
- Nombre de blocs, distances d'effacement, tailles, énergie, runes et blocs refusés restent modifiables dans les données.

## 11. Hors périmètre

- Changer l'apparence d'un vrai bloc, ou remplacer une vraie porte.
- Fantômes de créatures, blocs animés, copier un mur entier d'un coup.
- Laisser les invités poser des blocs.

## 12. Ordre de travail

1. Essai technique : 256 blocs fantômes ressemblent à des vrais (lumière, ombres) et se traversent sans à-coup.
2. Dessin du cercle et image de l'essai, à valider.
3. Pose, sauvegarde et niveaux, puis runes, livre et plan.

## 13. Critères de validation

1. De dehors, un mur fantôme posé à côté du même vrai mur ne se distingue pas sur une image, de jour et de nuit.
2. On le traverse à pied, en courant et à cheval, sans à-coup. Il s'efface à la distance réglée
   et revient ensuite, sans changer pour les autres joueurs.
3. Poser et retirer ne consomme et ne donne aucun objet. Le maximum de chaque niveau est respecté.
4. Un étranger ne peut ni le casser, ni ouvrir ce qui est derrière en cliquant dessus.
5. Un étranger ne voit jamais le cercle ; le propriétaire ne le voit que s'il l'affiche.
6. Chaque rune a son effet. Tout revient après un redémarrage, une extinction et une percée.
7. Le temps par image est mesuré avec 4 formations de 256 blocs. Les tests existants passent.
