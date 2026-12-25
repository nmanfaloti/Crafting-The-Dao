# Specs : vue en direct à travers la faille

Validées le 2026-12-23, avec la vue à 32 blocs après la maquette. Complètent [la formation de Téléportation](formations-teleportation.md) et remplacent sa partie « Voir l'autre
côté ». Le lien, l'ouverture, les coûts et la traversée ne changent pas.

## 1. Objectif

À travers la faille, on voit ce qui se passe vraiment de l'autre côté : les joueurs, les créatures et les blocs qu'on
pose ou casse, en direct.

## 2. Comportement attendu

### Ce qu'on voit

| Élément | Aujourd'hui | Avec cette vue |
|---|---|---|
| Bloc posé, cassé ou changé | 2 à 3 s de retard | Au plus 0,25 s de retard, sans compter la connexion |
| Lumière (torche posée) | 2 à 3 s de retard | Au plus 1 s de retard |
| Joueurs | Invisibles | Skin, armure, objets en main, pseudo, gestes et déplacements |
| Créatures, objets au sol, flèches, bateaux | Invisibles | Visibles et animés |
| Coffres, panneaux, bannières, lits, cœurs et drapeaux de formation | Pas dessinés | Dessinés, avec leur contenu visible (texte, motif) |

- La vue va jusqu'à 32 blocs autour de l'arrivée, de 12 blocs en dessous à 27 blocs au-dessus. La brume cache le reste.
- Un joueur ou une créature qui entre dans cette zone apparaît, et disparaît en la quittant.
- Tout marche dans les deux sens : ceux de l'autre côté nous voient aussi.
- Si les deux failles sont proches, on peut se voir soi-même de dos ou de face, comme dans Portal.
- Ce qui se trouve entre la faille d'arrivée et nous, derrière son ouverture, reste caché.

### Performances

On reprend l'idée d'Immersive Portals : un second monde côté joueur, tenu à jour par les messages normaux du jeu. Mais
ce monde est tout petit (la zone de 32 blocs) et n'existe que le temps de la faille.

- Rien n'est envoyé ni calculé si aucun joueur n'est à moins de 24 blocs d'une faille ouverte.
- La copie complète est envoyée une fois. Ensuite, seuls les blocs et la lumière qui ont changé sont envoyés, et seul le
  morceau de décor touché est préparé à nouveau, hors de l'affichage.
- Le serveur ne recalcule pas les créatures : il transmet au joueur les messages qu'il produit déjà pour elles.
- Au plus 32 créatures et objets sont montrés, les plus proches de la faille d'abord. Les joueurs sont toujours montrés
  et ne comptent pas dans cette limite.
- Ce qui est hors de l'ouverture de la faille n'est pas dessiné.
- Une seule vue est dessinée à la fois. Une faille vue dans une faille reste un tourbillon.
- Le réglage du joueur coupe toujours toute la vue, et elle se coupe aussi avec un pack de shaders.

| Limite à respecter, mesurée en jeu | Valeur |
|---|---|
| Affichage, sans créature | 0,5 ms par image en moyenne |
| Affichage, avec 32 créatures et 5 joueurs | 1,5 ms par image en moyenne |
| Serveur | 1 ms par tick en moyenne |
| Envoi à l'ouverture, après la compression du jeu | 100 Ko par joueur |
| Envoi ensuite, avec 32 créatures et 5 joueurs | 20 Ko par seconde et par joueur |

Si la maquette dépasse une limite, je m'arrête et je préviens : on baisse le nombre de créatures ou on revoit les specs.

### Cas limites

| Situation | Résultat |
|---|---|
| Joueur en spectateur | Pas montré, comme dans le jeu |
| Joueur ou créature invisible | Même règle que dans le jeu |
| Joueur de l'autre côté qui se déconnecte, meurt ou change de dimension | Il disparaît de la vue |
| Cavalier et monture, animal en laisse | Montrés ensemble |
| Beaucoup de blocs changés d'un coup (explosion) | Envoyés groupés. Au-delà de 512 blocs dans le même tick, la copie complète est renvoyée |
| On s'éloigne puis on revient | La vue se coupe, puis revient complète et à jour |
| On traverse la faille | Les copies disparaissent et les vrais joueurs prennent leur place. Jamais les deux à la fois au même endroit |
| La même créature est visible à travers la faille et en vrai | Les deux sont affichées, chacune à sa place |
| Créature d'un autre mod dont l'affichage échoue | Elle n'est plus montrée dans la faille. Le jeu ne plante pas |
| La faille se ferme | Tout est effacé de la mémoire, et le serveur arrête d'envoyer |

Les copies ne sont que des images : on ne peut ni les viser, ni les frapper, ni leur parler, et elles ne bloquent rien.

## 3. Découpage

| Élément | Rôle |
|---|---|
| `formation/teleportation/RiftWatch` (nouveau) | Pour un côté de la faille : la liste des joueurs qui regardent |
| `formation/teleportation/RiftBlockChanges` (nouveau) | Rassemble les blocs changés pendant le tick |
| `formation/teleportation/RiftEntityFeed` (nouveau) | Choisit les créatures montrées et transmet leurs messages |
| `mixin/ServerLevelMixin` (nouveau) | Prévient quand un bloc change |
| `mixin/TrackedEntityAccessor` (nouveau) | Accès à la liste de ceux qui reçoivent les messages d'une créature |
| `RiftSide` | Garde le chargement et la géométrie, et confie la vue aux classes ci-dessus |
| `RiftView`, `RiftViewCapture` | La copie contient aussi les données des coffres, panneaux, etc. La lumière est relue après un changement |
| `network/RiftBlocksPayload`, `network/RiftEntityPayload` (nouveaux) | Blocs et lumière changés ; un message de créature |
| `client/render/formation/rift/RiftWorld` (nouveau) | Le petit monde de l'autre côté. Sans son, sans particules, sans effet sur le vrai monde |
| `client/render/formation/rift/RiftEntities` (nouveau) | Applique les messages aux copies et les fait bouger. Une table associe chaque type de message à son action |
| `client/render/formation/rift/RiftActors` (nouveau) | Dessine les créatures, les joueurs et les blocs animés dans la vue |
| `RiftMesh` | Remplace un seul morceau au lieu de tout refaire |
| `client/render/formation/rift/RiftBuffers` (nouveau) | Rassemble ce que dessine `RiftActors` avec la lumière de l'autre côté |
| `mixin/ChunkMapAccessor` (nouveau) | Accès à la liste des créatures suivies par une dimension |
| `RiftScene` | Reste : photo figée des blocs, pour préparer le décor hors de l'affichage |
| `teleportation.json` | Nombre maximal de créatures montrées |

Point délicat : le petit monde s'appuie sur la classe des mondes du jeu. La maquette doit d'abord prouver qu'il ne gêne
ni le vrai monde ni les autres mods. Sinon, je m'arrête et je propose une autre solution.

### Ordre du travail

1. Une maquette mesurée : une foule, des blocs posés et cassés, et un autre joueur de l'autre côté.
2. Ta validation sur images et sur les mesures.
3. L'intégration complète et les tests.

## 4. Extensibilité

- Montrer un nouveau type de message (un geste ajouté par le mod, par exemple) : une ligne dans la table de
  `RiftEntities`.
- Le nombre de créatures se règle dans les données, sans toucher au code.
- Une autre formation pourra réutiliser cette vue, par exemple pour surveiller un lieu à distance.

## 5. Hors périmètre

- Frapper, tirer, poser un bloc ou ouvrir un coffre à travers la faille.
- Entendre les sons de l'autre côté.
- Les ombres au sol des créatures, les particules, la pluie, les fissures d'un bloc qu'on casse et le couvercle des coffres qui se lève.
- Voir plus loin que 32 blocs, ou à travers plusieurs failles à la suite.
- La vue avec un pack de shaders.
- Copier du code d'Immersive Portals : on reprend seulement l'idée.

## 6. Critères de validation

1. Un bloc posé, cassé ou changé de l'autre côté apparaît dans le délai prévu, dans la même dimension et vers le Nether.
2. Un second joueur est vu avec son armure, son objet en main et ses gestes. Sa position dans la vue est la vraie, sur
   des captures comparées.
3. Un joueur, une créature, un cavalier, un objet au sol et une flèche apparaissent, bougent et disparaissent bien.
4. Coffres, panneaux, bannières et drapeaux de formation sont dessinés au bon endroit et avec la bonne lumière.
5. Chaque ligne des cas limites est vérifiée.
6. Avec 40 créatures présentes, 32 sont montrées, plus tous les joueurs.
7. Les limites de performances sont mesurées sans créature, avec une foule, et pendant une explosion.
8. Dix ouvertures de suite ne laissent rien en mémoire, ni chez le joueur ni sur le serveur.
9. Les vérifications de la Téléportation et des autres formations passent toujours.
