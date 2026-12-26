# Specs : écran de formation, liste d'invités et alertes

Statut : validée le 24 décembre 2026. S'appuie sur [Qi, masquage, tailles et protection](formations-qi-taille-protection.md) et
[cristaux, collecte et aperçu](formations-cristaux-collecte-apercu.md).

## 1. Objectif

1. Gérer une formation depuis un écran, au lieu de clics et de messages.
2. Choisir ses invités dans une liste. Le Jade d'invité est retiré du jeu.
3. Prévenir le propriétaire quand une formation manque d'énergie ou est attaquée, même s'il était absent.

## 2. Écran de formation

Clic droit, main vide, sur le cœur ou la rune centrale. Il **remplace** l'allumage direct : on allume avec le bouton.

| Partie | Contenu |
|---|---|
| En-tête | Nom, niveau de puissance, taille et hauteur de la zone, état (allumée, éteinte, en pause) |
| Énergie | Temps restant, d'où elle vient (Source, Qi donné, cristaux) et nombre de cristaux |
| Runes | Les 4 emplacements, les effets actifs et l'harmonie ou le conflit |
| Problème | Ce qui empêche l'allumage, par exemple « Il manque un drapeau » |
| Invités | La liste, voir §3 |
| Journal | Les derniers événements, voir §4 |

| Bouton | Qui peut | Effet |
|---|---|---|
| Allumer / Éteindre | Propriétaire, et invités qui ont le droit « Commander » | Comme le clic d'aujourd'hui |
| Reprendre les cristaux | Propriétaire | Comme le clic accroupi, le plan reste dans le cœur |
| Reprendre le plan | Propriétaire | Éteint la formation ; les cristaux restent dans le cœur. Absent d'une rune centrale, grisé pendant une percée |
| Voir l'emplacement | Propriétaire | Ferme l'écran et montre l'aperçu, s'il manque des coins |
| Poser les coins | Propriétaire | Pose les coins qui manquent là où l'aperçu les montre, depuis l'inventaire |
| Masquer / Afficher | Propriétaire, équipe, invités | Comme la touche J |
| Rappeler une épée | Propriétaire | Extermination seulement, avec son coût en Qi |
| Alertes : oui / non | Propriétaire | Pour cette formation |

- **Équipe et invités** voient l'écran, sans la partie Invités. Un **étranger** ne peut pas l'ouvrir.
- **Stockage :** le clic ouvre toujours le stockage. Un bouton y mène à l'écran de la formation.
- **Téléportation reliée :** le clic ouvre toujours la faille. Accroupi, il ouvre l'écran, au lieu d'éteindre.
- **Ce qui ne change pas :** poser des cristaux ou un plan à la main, les reprendre accroupi (ou avec le bouton),
  les touches J et K, la Pierre du Vide et le lorgnon.
- L'écran se met à jour tout seul, une fois par seconde. Il se ferme à plus de 8 blocs ou si le cœur est détruit.

## 3. Invités

- La liste vaut pour **toutes les formations** du propriétaire, comme le jade aujourd'hui.
- **Ajouter :** choisir parmi les joueurs connectés, ou taper le nom d'un joueur connecté. 50 invités au plus.
- **Retirer :** un bouton par invité, même s'il est hors ligne.
- L'invité reçoit un message dans les deux cas. S'il est retiré, il a 10 s pour partir avant de devenir un ennemi (5 s
  aujourd'hui quand on perd le jade).
- Chaque invité a 3 droits, que le propriétaire règle (voir [les douze améliorations](formations-douze-ameliorations.md)). L'équipe et les animaux des amis restent amis sans être dans la liste.

### Retrait du jade

- L'objet, sa recette, son dessin, ses textes et son code sont supprimés. Le livre guide explique la liste à la place.
- **Ancien monde :** les jades disparaissent des inventaires. Les amis sont à ajouter de nouveau, une seule fois.

## 4. Alertes et journal

| Événement | Message | Fréquence |
|---|---|---|
| Moins de 5 min d'énergie | « (Formation) n'a plus que 5 min d'énergie (position) » | Une fois, jusqu'à la recharge |
| Éteinte faute d'énergie | « (Formation) s'est éteinte (position) » | À chaque fois |
| Coin, rune ou centre attaqué | Existe déjà, ne change pas | Toutes les 10 s au plus |
| Coin détruit | « Un coin de (formation) a été détruit (position) » | À chaque fois |

- Une formation nourrie par une Source n'alerte pas tant que la Source la nourrit.
- **Journal :** chaque formation garde ses 20 derniers événements, avec l'ancienneté. Il est effacé avec le cœur.
- **Absent :** à la connexion, un seul message : « 3 formations ont eu un problème en votre absence », avec leurs noms et
  positions. Le détail est dans leur journal.
- « Alertes : non » coupe les messages, pas le journal.

## 5. Cas limites

| Cas | Résultat |
|---|---|
| Formation sans propriétaire | Le premier joueur qui ouvre l'écran le devient, comme aujourd'hui |
| Nom inconnu ou joueur hors ligne | Refus : « Ce joueur n'est pas connecté » |
| S'ajouter soi-même, ou deux fois le même | Refus avec un message |
| L'invité change de nom | Il reste invité, et son nom est mis à jour quand il se connecte |
| Deux joueurs regardent le même écran | Les deux voient le même état |
| Formation dans un chunk déchargé | En pause : pas d'alerte d'énergie |
| Demande envoyée par un joueur sans droit | Le serveur vérifie chaque action et la refuse |

## 6. Découpage

| Fichier | Rôle |
|---|---|
| `formation/guest/GuestLists` (nouveau) | Garde les invités de chaque propriétaire, dans la sauvegarde du monde |
| `formation/guest/GuestActions` (nouveau) | Ajoute ou retire un invité, avec les vérifications |
| `FormationFriends` | Demande à `Invitations` au lieu de chercher un jade |
| `formation/guest/Invitations` et `InvitationHandler` (nouveaux) | Ce que l'invité sait de ses invitations, avec les 10 s de délai. Remplacent `GuestMemory` |
| `formation/journal/FormationJournal` (nouveau) | Garde les 20 derniers événements d'une formation |
| `formation/journal/FormationEvent` et `FormationEventKind` (nouveaux) | Un événement, et les sortes d'événements avec leurs textes |
| `formation/journal/LowEnergyWatch` et `MissedAlerts` (nouveaux) | L'alerte des 5 min, et les alertes des absents |
| `OwnerAlert` | Écrit dans le journal et envoie les messages |
| `menu/FormationMenu` et `FormationStatus` (nouveaux) | Ce que le serveur envoie à l'écran |
| `formation/FormationAction` (nouveau) | Les boutons : qui a le droit, et ce que cela fait |
| `formation/CenterAction` (nouveau) | Le bouton propre à une formation |
| `client/formation/FormationScreen`, `FormationInfo`, `GuestPanel` (nouveaux) | Dessinent l'écran, avec les éléments d'interface de l'équipe |
| `formation/FormationClick` (nouveau) | Le clic main vide, le même pour le cœur et la rune centrale |
| Supprimés | `GuestJadeItem`, `GuestPass`, sa recette, son modèle, ses textes |

Les invitations sont aussi envoyées au client de l'invité, pour qu'il voie les cercles cachés par la rune d'Ombre.

## 7. Extensibilité

- Une action s'ajoute dans `FormationAction`, un événement dans `FormationEventKind`, sans toucher au reste.
- Une formation peut ajouter son propre bouton, comme l'Extermination, sans toucher à l'écran.

## 8. Hors périmètre

- Une liste d'invités par formation.
- Gérer une formation à distance.
- Inviter un joueur hors ligne.

## 9. Critères de validation

1. Chaque bouton marche avec un cœur et avec une rune centrale ; un étranger ou un invité ne peut pas forcer une action.
2. Un ami ajouté est ami partout tout de suite. Retiré, il devient ennemi après 10 s, même après une reconnexion.
3. La liste, le journal et le choix des alertes sont gardés après un redémarrage.
4. Chaque alerte arrive au bon moment et une seule fois. Un propriétaire absent les retrouve à sa connexion.
5. Un ancien monde avec des jades se charge sans erreur ; il ne reste aucune trace du jade dans le jeu.
6. Écran vérifié en images, en français et en anglais, dans plusieurs tailles d'interface. Les tests existants passent.
