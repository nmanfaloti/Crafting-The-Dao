# Spec : Flammes par rang

Statut : **validée par QCM le 2026-12-24.** Livraison rang par rang : Mortal, puis Earthly, Heavenly et Divine.

## Objectif
Des flammes à dompter, de quatre rangs (Mortal, Earthly, Heavenly, Divine), chacune avec son apparence et son pouvoir. Plus le rang est haut, plus la flamme est puissante, spectaculaire et chère en Qi ; un cultivateur trop faible n'en libère qu'une partie.

Source : wiki de *Battle Through the Heavens*, « Heavenly Flames » (classement de 23 flammes). Rien trouvé de comparable pour les autres références du doc.

## Les flammes
Noms du wiki, traduits. Entre parenthèses, la place de la flamme d'origine. Les pouvoirs marqués * viennent du wiki ou du Google Doc, les autres sont proposés. Les valeurs sont celles à 100 % de puissance.

### Mortal (livré en premier)
| Flamme | Couleur et forme | Dans le chaudron | Bonus permanent | Attaque |
|---|---|---|---|---|
| Flamme Jaune Mystérieuse (23) | jaune sombre, braises lourdes | la zone verte bouge 15 % moins vite | aucun | éruption : le sol se fend, des geysers jaillissent sous les ennemis, les soulèvent, les brûlent et les ralentissent |
| Flamme des Dix Mille Bêtes (22) | rose rouge, gueules de bêtes | +15 % d'XP d'alchimiste | aucun | meute : 6 animaux de feu (loup, tigre, bête à cornes) chassent, bondissent et repoussent |
| Flamme du Poison Spectral (20) | violette à verte, papillon* | raffinage 15 % plus rapide | 100 % de chances d'ignorer un poison* | nuée : 12 petits papillons de feu brûlent et empoisonnent* |

### Rangs suivants
| Rang | Flamme | Couleur et forme | Pouvoir |
|---|---|---|---|
| Earthly | Flamme du Cœur du Lotus Vert (19) | turquoise, lotus à huit feuilles* | raffinage 2 fois plus rapide* (doc) |
| Earthly | Flamme du Cœur de la Mer (15) | bleu océan, vagues liquides* | ingrédients rendus dans 30 % des échecs |
| Earthly | Flamme du Cœur Déchu (14) | presque invisible, air qui ondule, serpent* | méditation 25 % plus rapide* |
| Heavenly | Flamme du Froid des Os (11) | blanche, givre et vapeur* | température plus lente* (doc) |
| Heavenly | Flamme de Foudre des Neuf Dragons (12) | argent et violet, éclairs en dragons* | +25 % de protection contre la foudre* (doc) |
| Heavenly | Flamme Ardente des Trois Mille (9) | violet noir, ciel étoilé* | régénération de la vie* |
| Divine | Flamme de l'Esprit de Vie (5) | vert tendre, pousses et pétales* | fait pousser les plantes autour* |
| Divine | Flamme du Lotus Démoniaque Purificateur (3) | blanc laiteux, cœur rose, lotus* | pilules sans toxicité* |
| Divine | Flamme Dévoreuse du Néant (2) | noire, aspire la lumière* | 25 % de chance de doubler les pilules* (doc) |

La Flamme de Qi reste celle de départ, sans rang ni pouvoir, avec une petite attaque : une onde de feu qui part du joueur. La Flamme de l'Empereur (1), fusion de toutes les autres, est gardée pour plus tard.

## Comportement attendu

### Puissance libérée
Une flamme a une puissance de 10 à 100 %, le plus petit de deux nombres :
- **Maîtrise** : 100 % au royaume conseillé, 20 points de moins par royaume manquant.
- **Réserve de Qi** : 100 % tant qu'il reste au moins un quart de la réserve de Qi, puis baisse avec lui.

| Rang | Royaume conseillé | Coût à 100 % (Flamme de Qi = 1) |
|---|---|---|
| Mortal | 3 | 1,5 |
| Earthly | 5 | 2,5 |
| Heavenly | 8 | 4 |
| Divine | 11 | 6 |

Exemple : au royaume 8, une flamme Divine libère 40 % ; le Vide Dévorant double alors dans 10 % des cas au lieu de 25 %.

- Ce coût est celui du raffinage. Une **attaque** à pleine puissance prend une part de la réserve de Qi *(provisoire)* : Flamme de Qi 1,5 %, Mortal 3 %, Earthly 5,5 %, Heavenly 9 %, Divine 14 % (`qi_cost`).
- Le pouvoir, le coût en Qi et les effets visuels suivent tous la puissance.
- Si un raffinage prend le dernier Qi, la flamme s'éteint, comme la Flamme de Qi aujourd'hui.
- Une flamme posée dans un brasero y reste, même si son propriétaire s'éloigne ou se déconnecte : on peut l'exposer. De loin elle n'est plus dessinée (64 blocs), et au-delà de 14 blocs ses formes 3D sont allégées ; au retour elle est là, déjà ouverte. Sans son propriétaire à moins de 32 blocs, elle ne raffine pas.
- Il faut le royaume 3 pour porter une flamme.
- Le grade Divine des pilules demande une flamme de rang Heavenly ou Divine (doc : « Flamme Céleste ») et un raffinage réussi à 97 % ou plus.

### Obtenir et choisir
- Une graine de flamme s'absorbe d'un clic droit (royaume 3). On garde toutes ses flammes, même à la mort. Une seule est active.
- En attendant les gardiens : inventaire créatif et `/ctd flame`.
- **Monde intérieur** (touche G) : le monde disparaît derrière un vide étoilé posé sur un lac. Les flammes possédées brûlent en cercle autour du joueur, rangées par rang (Qi, Mortal, Earthly, Heavenly, Divine). Il arrive face à la flamme active, tourne la tête pour en viser une, clic gauche pour la choisir. G, Échap ou un coup reçu : retour au monde.
- Pendant ce temps, les autres joueurs voient son corps assis en position de méditation, sans aura ; lui ne voit rien de changé. Ce n'est qu'une pose : aucun gain de Qi. En l'air, dans l'eau ou sur une monture, il ne s'assoit pas.
- Un seul vide pour l'instant ; il y en aura un par palier de cultivation plus tard.

### Attaque
- Les flammes faibles attaquent **en zone autour du joueur**, pas en projectile. Chaque attaque met en scène ce qu'est la flamme (QCM du 2026-12-24).
- Touche R maintenue : la flamme grossit devant le joueur et un cercle au sol montre la zone (1,5 s pour la charge complète). Relâchée : l'attaque part. Un appui court donne 30 % de la force.
- La force change les dégâts, la durée des effets, la taille de la zone (de 60 à 100 %) et le nombre de créatures.
- Les papillons suivent le joueur ; la meute, l'éruption et l'onde restent là où elles ont été lancées.

| Flamme | Zone | Durée | Dégâts par coup |
|---|---|---|---|
| Qi | 4 blocs | 0,5 s | 2 ❤, un seul coup |
| Jaune Mystérieuse | 5 blocs | 3,5 s | 2 ❤, un coup par seconde au plus |
| Dix Mille Bêtes | 8 blocs | 5,5 s | 1,5 ❤ par morsure |
| Poison Spectral | 5 blocs | 7 s | 0,5 ❤, feu et poison |
| Cœur du Lotus Vert | 7 blocs | 2,4 s | 2,5 ❤ à l'ouverture, 6 ❤ à l'explosion |
| Cœur de la Mer | 10 blocs | 3 s | 2,5 ❤ par vague, trois vagues |
| Cœur Déchu | 8 blocs | 8,5 s | 2,5 ❤ par passage, un toutes les 1,3 s au plus par ennemi |
| Froid des Os | 14 blocs | 4 s | 2,5 ❤ pour le givre, 9 ❤ pour les cristaux |
| Neuf Dragons | 16 blocs | 8 s | 7 ❤ par dragon, neuf dragons |
| Trois Mille | 16 blocs | 6,5 s | 3,5 ❤ par étoile |
| Esprit de Vie | 22 blocs | 11 s | 4 ❤ par seconde |
| Lotus Démoniaque | 24 blocs | 7 s | 3 ❤ par rayon (5 fois), 20 ❤ à l'explosion |
| Dévoreuse du Néant | 24 blocs | 7 s | 2,5 ❤ près du trou, 22,5 ❤ à l'explosion |

Attaques du rang Earthly (QCM du 2026-12-24) :
- **Lotus qui éclôt** : huit pétales de feu s'ouvrent autour du joueur et frappent en s'ouvrant. Ils se referment en attirant les ennemis au centre, puis le lotus explose.
- **Marée de feu** : trois hautes vagues partent du joueur l'une après l'autre. Elles montent et descendent avec le relief, s'arrêtent contre un mur, et emportent les ennemis.
- **Serpent invisible** : un grand serpent d'air brûlant suit le joueur et traverse les ennemis l'un après l'autre. On ne le voit que par l'air qu'il déforme, un liseré et ses yeux.

Attaques des rangs Heavenly et Divine (QCM du 2026-12-24) :
- **Éclosion de glace** : le givre gagne le sol et paralyse les ennemis jusqu'à l'explosion : ils ne peuvent plus rien faire, sauf regarder autour d'eux. L'eau gèle, puis des cristaux de feu blanc jaillissent et se brisent. Le milieu reste dégagé pour que le joueur voie.
- **Neuf dragons du ciel** : des nuages noirs s'amassent, neuf dragons de foudre plongent un par un sur les ennemis. L'éclair saute aux voisins (3 ❤, à 6 blocs).
- **Pluie d'étoiles** : un ciel étoilé s'ouvre au-dessus de la zone, des étoiles de feu violet en tombent et creusent de petits cratères.
- **Arbre de vie** : un arbre géant pousse 5 blocs derrière le joueur. Ses racines tiennent et brûlent les ennemis : ils ne peuvent plus marcher ni sauter d'eux-mêmes tant que l'arbre est là, mais les coups, les explosions et tout ce qui propulse les déplacent toujours. Les racines ne s'enroulent qu'autour de ceux qu'elles tiennent ; à chaque battement il rend 1 ❤ au joueur et à ses alliés et fait pousser les plantes.
- **Lotus tombé du ciel** : un lotus géant descend devant le joueur en tournant, frappe la zone de son rayon, puis s'écrase, explose et creuse un cratère.
- **Trou noir** : une sphère noire s'ouvre 13 blocs devant le joueur, tord l'image, aspire les ennemis et arrache des blocs, puis s'effondre dans une explosion.

### Taille et spectacle
- La zone grandit avec le rang, puis avec la cultivation : +8 % par royaume au-delà du royaume conseillé, au plus × 1,6. Les dégâts, eux, ne montent pas au-delà du royaume conseillé.
- Tout le spectacle suit la taille : hauteur, dragons, étoiles, explosion.
- Le rang règle en plus les secousses, le flash, l'assombrissement du ciel et les lumières dans la zone : à peine sensibles en Mortal, au maximum en Divine. Secousses et flash suivent les réglages d'accessibilité du jeu.
- Décor : seuls la terre, le sable, la pierre brute, la neige, la glace et la végétation sont touchés (tag `ctdmod:flame_scars`), jamais les constructions en blocs travaillés.

- **Cibles** : les monstres, tous les autres joueurs, et tout ce qui se bat avec le joueur (il vient de le frapper, ou l'inverse). Animaux, villageois et familiers sont épargnés. Un mur protège.
- **Entre joueurs**, la règle est celle de Minecraft : les membres d'une même équipe (`/team`) sont épargnés si elle interdit le tir allié (`/team modify <équipe> friendlyFire false`). Il est permis par défaut. Si le PvP du serveur est coupé, aucun joueur n'est touché.
- Force = puissance libérée × charge. Le coût en Qi suit la force ; s'il manque du Qi, la force baisse d'autant.
- **Contre les joueurs** (QCM du 2026-12-25), en plus des dégâts, inchangés jusqu'aux bonus de royaume :
  - Paralysé : ni bouger, ni sauter, ni frapper, ni utiliser un objet ou sa flamme. Ce qui propulse déplace toujours. En combat, cela vaut aussi pour les coups, la garde, l'esquive et les techniques. Pris dans les racines, on frappe et on se garde encore, mais sans esquive, bond ni pas en avant. Après une paralysie par un coup, 1,5 s sans pouvoir être paralysé de nouveau.
  - Trou noir : il tire de plus en plus fort. Au bord on s'échappe en courant, dans le trou on reste collé jusqu'à l'explosion.
  - Neuf Dragons : un dragon paralyse 0,5 s. Trois Mille : les étoiles visent là où le joueur sera s'il continue tout droit.
  - Lotus Vert : ses pétales ralentissent en s'ouvrant, puis ramènent au centre avant l'explosion. Lotus Démoniaque : son rayon ralentit fort et ne repousse plus.
  - Cœur Déchu projette en l'air, Dix Mille Bêtes ralentit à chaque morsure, Poison Spectral trouble la vue, Jaune Mystérieuse projette plus haut, Qi repousse plus fort. Cœur de la Mer jette le joueur sur la crête, dans le sens de la vague.
  - À partir de Mahayana, un joueur ignore tout effet nuisible (pouvoir du royaume), donc aussi la paralysie, les racines et les ralentissements. Il reste aspiré, emporté et projeté.
  - Ces effets touchent aussi les monstres, sauf la nausée et la visée des étoiles.
- Seules les flammes Heavenly et Divine abîment le décor (règle `mobGriefing`).
- Impossible en méditation, pendant un mini-jeu ou en spectateur.

### Effets visuels par rang
- Les effets en shader sont lisses, jamais pixelisés. Seuls les créatures, blocs et objets gardent le style pixel.
- Éruption : le sol paraît fendu en profondeur (parois de roche, magma au fond) et suit le relief ; des mottes du vrai sol se soulèvent. Aucun bloc n'est modifié.
- Une flamme qui a un symbole n'est jamais une colonne de feu avec une image devant : soit le symbole est son cœur et le feu monte en s'écartant autour (papillon, lotus), soit le feu prend sa forme, autour d'une silhouette sombre sans détail (bête). Dans les deux cas on doit d'abord voir une flamme : langues qui montent, cœur plus chaud que les pointes.
- **Mortal** : flamme colorée et étincelles.
- **Earthly** : une forme propre apparaît dedans (lotus, vague, serpent).
- **Heavenly** : la forme sort du brasero, avec halo et lumière au sol.
- **Divine** : grande manifestation autour du chaudron et éclosion à l'allumage. Tout reste hors de la cuve.

### Cas limites
- Flamme retirée par un datapack : le joueur retrouve sa Flamme de Qi.
- La puissance baisse pendant un raffinage : le pouvoir baisse aussitôt, le raffinage continue.
- Plusieurs participants : seule compte la flamme posée dans le brasero.

## Découpage
- `AlchemyFlame` (données) : rang, forme, bonus permanents, attaque.
- `FlameInfluence` : ce que la flamme change au raffinage, réduit selon la puissance.
- `FlameMastery` : calcul de la puissance, seul endroit de la formule.
- `FlamePassive` et son registre : un type par bonus permanent.
- `FlameAttack` et son registre (`FlameAttacks` : onde, éruption, esprits, lotus, marée), `FlameHit` (un coup), `FlameTargets` (qui est visé), `FlameCaster` (charge et coût).
- `Relief` (sol autour d'un point), `Surf` (vague), `GiantLotus` (pétales en volume) et `HazeSerpent` (corps qui dévie l'image derrière lui) : dessin des attaques Earthly.
- `FlameField` (attaque posée au sol) et `FlameSpirit` (créature de feu, `SpiritKind` pour sa façon de bouger).
- `PlayerFlames` (donnée du joueur) : flammes possédées et flamme active.
- `FlameSeedItem` : graine à absorber.
- Client : `FlamePainter` dessine une flamme partout (brasero, graine, attaque, monde intérieur), `InnerWorld` pour le choix ; `InnerWorldPresence` dit aux autres qui y est.
- Commande `/ctd flame`, tests, textes en français et en anglais.

## Extensibilité
Nouvelle flamme : un fichier JSON et ses textes. Nouveau bonus permanent ou nouvelle sorte d'attaque : une classe et une ligne de registre. Nouvelle forme : une valeur de `FlameForm` et son effet dans le shader.

## Hors périmètre
Boss gardiens, fusion de flammes, Flamme de l'Empereur, réparation du chaudron.

## Critères de validation
- Chaque flamme se reconnaît d'un coup d'œil et a un pouvoir qui se mesure.
- Même flamme, deux royaumes : pouvoir, coût et effets différents.
- Les tests automatiques couvrent la puissance et chaque pouvoir.
