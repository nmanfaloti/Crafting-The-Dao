# Specs : Qi à la place des attentes, masquage, tailles et protection des runes

> Le Jade d'invité a depuis été remplacé par la [liste d'invités](formations-ecran-invites-alertes.md).

Statut : validée le 24 décembre 2026. S'appuie sur [les quinze nouvelles formations](formations-quinze-nouvelles.md) et
[les runes rares](formations-runes-rares.md).

## 1. Objectif

1. Relancer une formation tant qu'on a assez de Qi, sans attendre.
2. Pouvoir masquer le dessin des formations, comme propriétaire et comme invité.
3. Agrandir les tailles maximales.
4. Empêcher un intrus de casser une rune d'un seul coup.

## 2. Du Qi à la place des attentes

Le coût est une part de la **réserve de Qi** (`data/ReserveQi`), pour rester juste à tous les royaumes. Il ne fait pas reculer la
cultivation. Avant Qi Gathering, où il n'y a pas de réserve, c'est une part du Qi de cultivation (`data/SourceQi`).

| Formation | Aujourd'hui | Nouveau coût | Qui paie |
|---|---|---|---|
| Prison des Cinq Éléments | 2 min entre deux fermetures | 20 % par fermeture | Le propriétaire |
| Neuf Foudres | 60, 45, 30 ou 20 s entre deux séries | 10, 8, 6 ou 4 % par série | Le propriétaire |
| Nirvana du Phénix | 20 min avant d'être sauvé de nouveau | 50 % par sauvetage | Le joueur sauvé, ou le maître de l'animal |
| Extermination des Immortels | Une épée géante détruite revient après 60 s | 10 % par épée rappelée d'un clic au centre | Le propriétaire |
| Téléportation | Aucune attente | Ne change pas | |

- **Pas assez de Qi :** la Prison et le rappel d'épée refusent avec un message. Le Nirvana ne sauve pas.
- **Neuf Foudres** se déclenche toute seule. Elle ne fait jamais descendre le propriétaire sous 20 % de son Qi. S'il
  est sous cette limite ou absent, elle continue au rythme d'aujourd'hui, sans Qi : la base reste défendue.
- **Extermination :** sans clic, l'épée revient toujours seule après 60 s. S'il manque une épée, un clic main vide la
  rappelle ; sinon il éteint la formation, comme aujourd'hui.
- **Nirvana :** chaque sauvetage casse toujours un coin, à retracer.
- Le maître d'un animal doit être connecté pour payer ; sinon l'animal meurt normalement.
- Un joueur en créatif ne paie rien.

### Runes et effets liés

Les runes qui réduisaient une attente réduisent maintenant le coût en Qi, avec les mêmes pourcentages et la même limite
de 50 % : Bois (Prison, Neuf Foudres), Métal (Nirvana), Vent de la Grande Protection. L'Âme des Neuf Foudres rend 10 %
du coût de la série par ennemi tué, 50 % au plus. Le Bois de l'Extermination réduit l'attente et le coût du rappel.

### Garde-fou de la Prison

Sans attente, on pourrait enfermer un joueur pour toujours. Un **joueur** ne reste donc pas enfermé plus de 2 min de
suite. Il est ensuite libre pendant 10 s avant de pouvoir être repris. Les monstres n'ont pas cette limite. Un ennemi
déjà tenu par une autre prison n'est pas pris.

### Ce qui reste

Ce ne sont pas des attentes pour relancer, mais le rythme d'un effet : retour des petites épées (3 s), 5 s entre deux
immobilisations d'un même ennemi, effets de runes « une fois par minute » et alertes. Les retirer rendrait un ennemi
immobile pour toujours, ou enverrait des messages sans arrêt.

## 3. Masquer les formations

- Une touche réglable (J par défaut) masque ou affiche **la formation visée** (son centre) ou, à défaut, celle où l'on se trouve.
- La même touche avec Maj masque ou affiche **toutes** les formations dont on est propriétaire ou invité.
- Entre un choix pour une formation et un choix pour toutes, **le plus récent** compte.
- Chacun choisit **pour lui-même** : masquer ne change rien pour les autres, ni pour la puissance.
- Réservé au propriétaire, à son équipe et aux porteurs d'un Jade d'invité. Un étranger voit toujours le dessin, sauf
  avec la rune d'Ombre. S'il devient étranger, il le revoit.
- **Masqué :** grand cercle, anneau, dôme, runes et emblèmes flottants, épées en orbite, liens, particules d'ambiance.
- **Toujours visible :** le cœur, les drapeaux et les runes au sol, les failles et portes, les murs d'une prison, les
  épées géantes et ce qui prévient d'un danger ou montre une attaque.
- Le choix est gardé après une déconnexion ou une mort. Il est oublié quand le centre est détruit.
- Le lorgnon indique « Dessin masqué pour vous ».

## 4. Tailles maximales

Côté de la zone en blocs, pour Débutant / Intermédiaire / Avancé / Grand Maître :

| Formation | Aujourd'hui | Nouveau |
|---|---|---|
| La plupart (16 formations) | 7 / 11 / 17 / 25 | 11 / 19 / 33 / 49 |
| Œil Céleste | 17 / 33 / 49 / 65 | 25 / 49 / 73 / 97 |
| Nirvana du Phénix | 5 à tous les niveaux | 7 / 11 / 17 / 25 |
| Téléportation | 3 / 5 / 5 / 5 | Ne change pas : la faille a une taille fixe |

- On peut toujours construire plus petit. Les formations déjà posées gardent leur taille.
- Une formation à runes reste limitée à la taille Intermédiaire.
- La hauteur de la zone est traitée à part, dans [ces specs](formations-hauteur.md). Le dôme suit la taille, comme aujourd'hui.
- Le dessin se voit jusqu'à 64 blocs du bord de la zone, et non plus du centre : une grande formation ne disparaît pas
  devant quelqu'un qui se tient près de son bord.
- La limite pour les datapacks passe de 32 à 48 blocs du centre.
- **Vitesse du jeu :** la zone est presque 4 fois plus grande. La Dissimulation, la Brume, le Printemps, la Rivière du
  Temps, le Stockage et le dôme sont mesurés à la taille maximale. Si l'un ralentit le jeu, je l'optimise. Si cela ne
  suffit pas, je propose une taille plus petite pour lui.

## 5. Protection des runes

Tant que la formation est **active**, ses coins, ses runes ajoutées et son centre sont protégés, qu'ils soient en
runes ou en drapeaux. Sans les drapeaux, une formation de haut niveau serait plus fragile qu'une formation à runes.

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Temps pour casser un élément | 5 s | 10 s | 20 s | 40 s |

- Le temps suit la puissance de la formation. L'outil, ses enchantements et la Célérité ne changent rien.
- S'arrêter de frapper remet à zéro, comme pour un bloc normal.
- **Propriétaire :** il casse comme aujourd'hui, tout de suite.
- **Invités et équipe :** même temps qu'un étranger, pour éviter les accidents.
- **Eau, explosions, pistons et monstres :** sans effet sur ces éléments.
- **Bloc sous l'élément :** protégé de la même façon, sinon il suffirait de creuser dessous. S'il est cassé par un
  joueur, la rune part avec. S'il disparaît autrement (feu, autre mod), la rune active reste.
- **Alerte :** le propriétaire connecté reçoit « (Joueur) attaque votre formation (nom, position) », au plus une fois
  toutes les 10 s. L'élément attaqué clignote.
- **Formation éteinte :** tout se casse comme aujourd'hui.
- Un Bouclier qui craque ou un Nirvana qui sauve perd toujours un coin : c'est le prix de leur effet.
- En créatif, on casse tout de suite.

## 6. Cas limites

| Cas | Résultat |
|---|---|
| Deux propriétaires partagent un coin | Le temps le plus long compte ; chaque propriétaire casse tout de suite |
| Formation en pause ou à court de cristal | En pause : protégée. Éteinte : non |
| Le propriétaire est hors ligne | La protection reste, sans alerte |
| La formation s'éteint pendant qu'on casse | L'élément redevient fragile |
| Mourir dans le Nirvana sans assez de Qi | Mort normale, aucun coin perdu |
| Ancien monde avec une attente en cours | L'attente est oubliée |

## 7. Extensibilité

- Coûts en Qi, limite de la Prison et tailles : dans le JSON de chaque formation.
- Temps de casse par niveau : une seule table, commune à toutes les formations.
- Un seul composant paie le Qi pour toutes les formations. Un seul décide si un bloc est protégé.
- Le Traité des Formations affiche les nouveaux coûts et tailles.

## 8. Hors périmètre

- Augmenter la hauteur des zones.
- Protéger les autres blocs de la base.
- Les machines d'autres mods qui cassent des blocs.
- Changer les attentes des pilules, flammes et pouvoirs de l'équipe.

## 9. Critères de validation

1. Prison, Neuf Foudres et Nirvana se relancent sans attendre, avec le coût exact aux 4 niveaux et avec chaque rune.
2. Sans assez de Qi, rien ne se lance et rien n'est perdu.
3. Un propriétaire et un invité masquent chacun leur affichage sans changer celui de l'autre ; un étranger ne peut pas.
4. Chaque taille maximale fonctionne ; les temps de calcul sont mesurés avant et après.
5. Un étranger met le temps prévu, main nue ou avec une pioche en Netherite. Eau, TNT, piston et bloc du dessous
   n'y changent rien.
6. Vérifié en jeu avec deux joueurs. Tous les tests existants passent.
