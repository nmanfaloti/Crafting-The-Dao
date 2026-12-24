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
| Flamme Jaune Mystérieuse (23) | jaune sombre, braises lourdes | la zone verte bouge 15 % moins vite | aucun | boule lourde qui retombe et explose, ralentit |
| Flamme des Dix Mille Bêtes (22) | rose rouge, gueules de bêtes | +15 % d'XP d'alchimiste | aucun | tête de bête qui traverse les cibles et les repousse |
| Flamme du Poison Spectral (20) | violette à verte, papillon* | raffinage 15 % plus rapide | 100 % de chances d'ignorer un poison* | papillon qui poursuit sa cible et l'empoisonne* |

### Rangs suivants (attaques à préciser à chaque livraison)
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

La Flamme de Qi reste celle de départ, sans rang ni pouvoir, avec une petite attaque. La Flamme de l'Empereur (1), fusion de toutes les autres, est gardée pour plus tard.

## Comportement attendu

### Puissance libérée
Une flamme a une puissance de 10 à 100 %, le plus petit de deux nombres :
- **Maîtrise** : 100 % au royaume conseillé, 20 points de moins par royaume manquant.
- **Réserve de Qi** : 100 % tant qu'il reste au moins un quart du Qi, puis baisse avec lui.

| Rang | Royaume conseillé | Coût à 100 % (Flamme de Qi = 1) |
|---|---|---|
| Mortal | 3 | 1,5 |
| Earthly | 5 | 2,5 |
| Heavenly | 8 | 4 |
| Divine | 11 | 6 |

Exemple : au royaume 8, une flamme Divine libère 40 % ; le Vide Dévorant double alors dans 10 % des cas au lieu de 25 %.

- Le pouvoir, le coût en Qi et les effets visuels suivent tous la puissance.
- À 0 Qi, la flamme s'éteint, comme la Flamme de Qi aujourd'hui.
- Il faut le royaume 3 pour porter une flamme.
- Le grade Divine des pilules demandera une flamme de rang Heavenly ou Divine (doc : « Flamme Céleste »). Règle ajoutée avec le rang Heavenly, sinon ce grade serait impossible en attendant.

### Obtenir et choisir
- Une graine de flamme s'absorbe d'un clic droit (royaume 3). On garde toutes ses flammes, même à la mort. Une seule est active.
- En attendant les gardiens : inventaire créatif et `/ctd flame`.
- **Monde intérieur** (touche G) : le monde disparaît derrière un vide étoilé posé sur un lac. Les flammes possédées brûlent en cercle autour du joueur. Il arrive face à la flamme active, tourne la tête pour en viser une, clic gauche pour la choisir. G, Échap ou un coup reçu : retour au monde.
- Un seul vide pour l'instant ; il y en aura un par palier de cultivation plus tard.

### Attaque
- Touche R maintenue : la flamme grossit devant le joueur (1,5 s pour la charge complète). Relâchée : elle part. Un appui court donne 30 % de la force.
- Force = puissance libérée × charge. Le coût en Qi suit la force ; s'il manque du Qi, la force baisse d'autant.
- Seules les flammes Heavenly et Divine abîment le décor (règle `mobGriefing`).
- Impossible en méditation, pendant un mini-jeu ou en spectateur.

### Effets visuels par rang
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
- `FlameAttack` (nombres), `FlameCaster` (charge et tir), `FlameProjectile` (vol et impact).
- `PlayerFlames` (donnée du joueur) : flammes possédées et flamme active.
- `FlameSeedItem` : graine à absorber.
- Client : `FlamePainter` dessine une flamme partout (brasero, graine, attaque, monde intérieur), `InnerWorld` pour le choix.
- Commande `/ctd flame`, tests, textes en français et en anglais.

## Extensibilité
Nouvelle flamme : un fichier JSON et ses textes. Nouveau bonus permanent : une classe et une ligne de registre. Nouvelle forme : une valeur de `FlameForm` et son effet dans le shader.

## Hors périmètre
Boss gardiens, fusion de flammes, Flamme de l'Empereur, réparation du chaudron.

## Critères de validation
- Chaque flamme se reconnaît d'un coup d'œil et a un pouvoir qui se mesure.
- Même flamme, deux royaumes : pouvoir, coût et effets différents.
- Les tests automatiques couvrent la puissance et chaque pouvoir.
