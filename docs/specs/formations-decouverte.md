# Découvrir les formations

**Statut : validé le 2026-12-30, codé et validé en jeu.** Les valeurs marquées * se règlent dans `data/ctdmod/ctdmod/formation_discovery/default.json`.

## Objectif
Aujourd'hui, les 22 formations sont toutes dans le livre dès le début, et tout le monde peut fabriquer leur plan. On veut qu'un joueur doive les **découvrir**.

## 1. Découvrir une formation

### Au départ
On connaît seulement l'**Accumulation de Qi***, pour apprendre à poser une formation.

### Comment en découvrir
| Moyen | Détail |
|---|---|
| **Manuscrit de formation** (nouvel objet) | On le trouve et on le lit, comme un manuel de compétence. Il apprend une formation puis tombe en poussière |
| **Percer** la formation d'un autre joueur | Réussir la percée apprend cette formation, si on ne la connaît pas |
| **Copie** d'un ami | Il recopie une formation qu'il connaît et donne le manuscrit |
| **Marchand** | Un bibliothécaire ou le marchand ambulant peut en vendre un |

### Où sont les manuscrits
| Niveau de la formation | Lieux* | Chance* |
|---|---|---|
| Débutant (18) | Donjons, temples de la jungle et du désert, épaves, mines, bibliothèques de forteresse | 25 % par coffre |
| Intermédiaire : Sacrifice de Sang | Forteresses du Nether, bastions | 15 % par coffre |
| Avancé : Grande Protection de Secte | Cités antiques | 15 % par coffre |
| Grand maître : Extermination des Immortels | Wither | à chaque fois |
| Grand maître : Source Spirituelle | Dragon de l'End | à chaque fois |

- Un coffre donne d'abord une formation que celui qui l'ouvre **ne connaît pas encore**.
- Lire un manuscrit déjà connu ne le consomme pas : on peut le donner à un ami.
- On peut lire le manuscrit d'une formation d'un niveau trop haut. On la connaît, mais on la posera une fois le niveau atteint.

### Recopier un manuscrit
- Dans le livre, la page d'une formation connue a un bouton **« Recopier »**. Il donne un manuscrit de cette formation, à lire par quelqu'un d'autre.
- Il faut avoir atteint le **niveau de la formation**.
- Coût : 1 papier*, 1 poche d'encre* et des cristaux spirituels, de n'importe quel grade* : 1 débutant, 2 intermédiaire, 4 avancé, 8 grand maître.
- Toutes les formations se recopient, même celles des boss.
- S'il manque quelque chose, le bouton est gris et dit quoi. Le serveur revérifie avant de prendre les objets.

### Acheter à un marchand
| Marchand | Formation | Prix* |
|---|---|---|
| Bibliothécaire, niveau 3 | Débutant | 24 émeraudes |
| Bibliothécaire, niveau 5 | Intermédiaire | 48 émeraudes |
| Marchand ambulant, offre rare | Débutant | 32 émeraudes |

- C'est une offre possible, pas certaine. Chaque marchand n'en vend qu'un, choisi une fois pour toutes : il peut être déjà connu de l'acheteur.
- Les formations avancées et de grand maître ne se vendent pas.
- Aucun marchand n'achète de manuscrit.

### Le livre dit où chercher
- Une page **« À découvrir »** montre ce qui manque, par niveau : le nombre de formations et tous les moyens de les trouver (lieux, boss, marchands, percée, copie).
- Le nom des formations inconnues reste caché : « ??? ».
- Les lieux viennent des mêmes données que les coffres : si on les change, le livre suit.

### Ce que ça change quand on ne la connaît pas
- **Livre (Traité)** : sa page n'apparaît pas, ni sa recette. L'accueil dit combien on en a découvert (« 5 / 22 ») et mène à la page « À découvrir ».
- **Plan** : le poser dans un cœur ou tracer sa rune est refusé, avec le message « Tu ne connais pas cette formation ». La recette de l'établi reste, car le jeu ne sait pas l'interdire joueur par joueur.
- **Formation instantanée** : elle n'est pas dans le choix.
- Être invité dans une formation, la traverser ou la subir marche comme avant.

### Cas limites
| Cas | Résultat |
|---|---|
| Formation posée avant cette mise à jour | Elle continue de marcher, et son propriétaire l'apprend |
| Mode créatif | Aucun refus |
| Mort, déconnexion, changement de dimension | On garde ce qu'on a découvert |
| Formation ajoutée plus tard | Elle est à découvrir sans toucher au code ; ses lieux se règlent dans les données |
| Formation retirée des données | Son manuscrit est « effacé » et ne s'utilise pas |
| Combinaisons et fusions secrètes | Rien ne change |

Une commande de test apprend ou oublie une formation, ou toutes : `/ctd formation learn|forget <formation|all>`.

## 2. Compétences
L'écran (U) ne montre que les compétences apprises. Les trois sets de trois places de l'équipe restent (décidé le 2026-12-30).

## Découpage
| Où | Rôle |
|---|---|
| `Discoveries` (existe) | Garde les formations connues, comme les combinaisons et les fusions |
| `formation/FormationKnowledge` | Seul endroit qui dit si un joueur connaît une formation |
| `items/formation/FormationManuscriptItem` | Le manuscrit : lecture et refus |
| `formation/ManuscriptCopy` | Le coût d'une copie, et la copie elle-même |
| `village/FormationTrades` | Les offres des marchands |
| `formation/DiscoveryRules` | Les lieux, les marchands et les coûts, lus par les coffres, les marchands et le livre |
| `formation/ManuscriptLoot` | Met les manuscrits dans les coffres et sur les boss, inconnus d'abord |

Le livre, le cœur, la rune et la percée demandent tous à `FormationKnowledge`.

## Tests (sans hasard)
Lecture, refus et manuscrit gardé ; percée qui apprend une seule fois ; cœur et rune refusés puis acceptés ; ancienne formation apprise à son propriétaire ; connaissances gardées après la mort ; tirage qui préfère une formation inconnue ; copie payée une fois, refusée sans le niveau ou les objets ; offres des marchands du bon niveau.

## Hors périmètre
- Un marchand réservé aux formations, ou la vente par les sectes.
- La touche J : elle reste comme elle est, les formations des inconnus restent affichées (décidé le 2026-12-30).
