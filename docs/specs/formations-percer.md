# Specs : percer une formation

Statut : validée le 24 décembre 2026. S'appuie sur [la protection des runes](formations-qi-taille-protection.md) et
[l'écran et les alertes](formations-ecran-invites-alertes.md), à faire avant.

## 1. Objectif

Un ennemi peut ouvrir une formation par l'adresse : il cherche son point faible, l'**Œil de la formation** (陣眼), puis
réussit un mini-jeu. Casser les runes à la main reste possible, mais plus lent et sans risque.

## 2. Déroulement

### Trouver l'Œil

- L'Œil est caché dans **un des 4 coins** d'une formation active, choisi au hasard.
- Clic droit, main vide, sur un coin : l'ennemi le sonde, pour 5 % de son Qi maximum.
- **Mauvais coin :** un message donne la direction de l'Œil, par exemple « Le Qi s'écoule vers le nord ».
- **Bon coin :** le mini-jeu commence.
- L'Œil change de coin après chaque tentative, réussie ou non.

### Mini-jeu : le Sceau aux anneaux

Le sceau est fait d'anneaux qui tournent les uns dans les autres. L'ennemi guide une étincelle de Qi du bord jusqu'au
centre, un anneau à la fois.

- Chaque anneau a **une vraie ouverture** et des **fausses**. Les fausses se ressemblent, mais leur lueur bat à
  contretemps du cœur du sceau : il faut observer avant d'agir.
- Chaque anneau a sa vitesse et son sens, et **change de sens** sans prévenir.
- **Touche principale :** l'étincelle saute vers l'anneau suivant. **Touche secondaire :** elle change de sens sur son
  cercle.
- **Saut dans un mur :** une erreur, et l'étincelle recule d'un anneau. **Fausse ouverture :** une erreur, et elle
  revient au bord.
- **Au centre**, le sceau montre une suite d'éléments, une seule fois. Il faut la refaire en choisissant chaque élément
  quand il passe devant l'étincelle. Une faute compte comme une erreur et montre une nouvelle suite.
- **3 erreurs**, ou le temps écoulé : échec.

| Puissance de la formation | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Anneaux | 3 | 4 | 5 | 6 |
| Ouverture, en part du cercle | 16 % | 14 % | 12 % | 10 % |
| Fausses ouvertures par anneau | 1 | 1 | 2 | 3 |
| Changement de sens, au plus tôt | 6 s | 5 s | 4 s | 3 s |
| Éléments à retenir | 3 | 4 | 5 | 6 |
| Temps total | 60 s | 70 s | 80 s | 90 s |
| Dégâts en cas d'échec | 4 | 6 | 8 | 10 |

- **Maîtrise des formations de l'ennemi :** ouverture +25 % par niveau au-dessus de la formation, −25 % par niveau en
  dessous. Un maître perce mieux qu'un débutant.
- **Grande Protection active :** un anneau de plus pour 2 formations reliées, 3 de plus au maximum, et 10 s par anneau.
- Le mini-jeu ne met rien en pause : la formation continue d'attaquer.
- Le serveur juge chaque saut, avec une petite marge pour le délai du réseau.

### Résultat

- **Réussite :** la formation est **percée** pendant 2 min. Son effet s'arrête, et ses éléments se cassent comme des
  blocs normaux. Elle repart ensuite seule, si ses coins sont encore là.
- **Le propriétaire** peut la rétablir tout de suite depuis son écran, pour 20 % de son Qi maximum.
- **Échec :** le contrecoup inflige les dégâts du tableau et prend 10 % du Qi maximum. On peut réessayer aussitôt.
- Le propriétaire est prévenu au premier sondage, puis à la réussite. Les deux sont notés dans le journal.

## 3. Qui peut percer

- Les étrangers seulement, là où le combat entre joueurs est permis. Ni l'équipe, ni les invités, ni le propriétaire.
- Avec le propriétaire absent aussi, comme pour casser les runes aujourd'hui.
- Un prisonnier peut percer sa Prison s'il atteint un coin.
- Un seul joueur à la fois par formation.

## 4. Cas limites

| Cas | Résultat |
|---|---|
| Pas assez de Qi pour sonder | Refus avec un message |
| L'ennemi s'éloigne de plus de 6 blocs, meurt ou quitte le jeu | Compté comme un échec |
| La formation s'éteint, ou le coin est cassé, pendant le mini-jeu | Annulé, sans contrecoup |
| Percer une Grande Protection | Les formations reliées perdent son aide pendant 2 min, sans s'éteindre |
| Percer une Source ou une Téléportation | Les formations reliées passent à leurs cristaux ; la faille se ferme |
| Percer une Dissimulation | La base devient visible pour tous pendant 2 min |
| Chunk déchargé ou redémarrage pendant qu'elle est percée | Le temps restant est gardé |
| Le propriétaire veut reprendre le plan pendant qu'elle est percée | Refus avec un message ; il peut reprendre les cristaux |
| Énergie pendant qu'elle est percée | Rien n'est consommé |
| Coin partagé par deux formations | La plus puissante est sondée |

## 5. Découpage

| Fichier | Rôle |
|---|---|
| `formation/breach/FormationEye` (nouveau) | Choisit le coin de l'Œil et donne sa direction |
| `formation/breach/FormationBreach` (nouveau) | Sonde, lance le mini-jeu, applique la réussite ou l'échec |
| `formation/breach/BreachGame` (nouveau) | Les règles du mini-jeu, avec le système de mini-jeux de l'équipe |
| `formation/breach/BreachDifficulty` (nouveau) | Le tableau des niveaux et le calcul de l'ouverture |
| `formation/breach/BreachRules` et `data/ctdmod/ctdmod/formation_breach/default.json` (nouveaux) | Tous les chiffres : difficulté, coûts, durées |
| `formation/breach/BreachAttempt` (nouveau) | Une tentative en cours : distance, annulation, réussite ou contrecoup |
| `formation/breach/{SealRing,SealMemory,Orbit,SealView}` (nouveaux) | Un anneau, la suite d'éléments, ce qui tourne, et l'état envoyé au client |
| `client/minigame/formation/{BreachScreen,UiSeal,SealPainter}` (nouveaux) | L'écran, le sceau et le tracé des arcs de lumière |
| `client/render/formation/CrackLayer` (nouveau) | Les fissures d'une formation percée |
| `FormationRunner` | Nouvel état « percée », avec son temps restant |
| `FormationGuard` | Ne protège plus les éléments d'une formation percée |
| `QiPrice` | Fait payer le sondage et le rétablissement |
| `FormationAction`, `FormationEvent` | Bouton « Rétablir » et nouveaux événements |

**Visuel :** le coin sondé pulse. Une formation percée garde son cercle, fissuré, terni et immobile.

## 6. Extensibilité

- Difficulté, coûts et durées dans un fichier de données.
- Une formation ajoutée ensuite peut être percée sans code en plus.

## 7. Hors périmètre

- Percer à plusieurs, ou avec un objet spécial.
- Donner de l'expérience de formation à celui qui perce : deux amis pourraient en gagner sans fin.
- Faire percer les formations par des monstres.

## 8. Critères de validation

1. L'Œil est dans le bon coin, l'indication est juste, et il change après chaque tentative.
2. Chaque case du tableau est respectée ; le mini-jeu se gagne et se perd aux 4 niveaux. Appuyer au hasard ne suffit
   pas : moins de 1 réussite sur 100, mesuré sur des parties simulées.
3. Une fois percée, chacune des formations n'a plus aucun effet, puis repart seule après 2 min.
4. Le propriétaire la rétablit avec 20 % de Qi, et pas sans.
5. Propriétaire, équipe et invités ne peuvent pas percer, ni un étranger là où le combat est interdit.
6. Mini-jeu vérifié en images. Les tests existants passent.
