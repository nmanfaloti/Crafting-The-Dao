# Specs : formation de Téléportation

Validées le 2026-12-23. S'appuient sur [la base des formations](formations-base-et-accumulation-qi.md) et sur
[les runes et la durée](formations-runes-et-duree.md) : construction, carburant et propriétaire ne changent pas.

## 1. Objectif

Deux formations liées par une faille dans l'espace : on voit l'autre côté à travers, et on la traverse pour y aller,
même d'une dimension à l'autre.

## 2. Comportement attendu

### Pierre de Vide

- Un objet simple, comme le cristal spirituel : une pierre violet-noir, sans grade, empilable, avec son nom et son image.
- Elle sert à lier deux formations. Pour l'instant, elle s'obtient seulement en créatif.

### Lier deux formations

1. Construire une formation de Téléportation à chaque endroit. Elles peuvent être allumées ou éteintes : il faut
   seulement leur plan.
2. Clic droit sur le premier centre avec une Pierre de Vide : la pierre se grave. Elle brille, et son infobulle donne le
   lieu.
3. Clic droit sur le second centre avec la pierre gravée : les deux formations reçoivent la même « Fréquence de Qi » et
   la pierre est consommée.

- Le lien marche dans les deux sens et reste tant que les deux centres existent, même si on les éteint.
- Il faut être propriétaire de la formation sur laquelle on clique. Deux amis peuvent donc lier les leurs en se passant
  la pierre.
- Nombre de destinations : 1 en Débutant, 2 en Intermédiaire, 4 en Avancé, sans limite en Grand Maître. Chaque lien
  prend une place des deux côtés.
- Avec une seule place, un nouveau lien remplace l'ancien. Sinon, sans place d'un côté, le lien est refusé avec un
  message et la pierre est gardée.
- Si la formation perd un niveau, les liens en trop sont gris et reviennent avec le niveau.

### Choisir la destination

- Avec plusieurs destinations, le clic droit ouvre une liste : nom, lieu, distance, et ce qui empêche de partir. Un
  clic sur « Ouvrir » ouvre la faille. Une seule faille à la fois par formation.
- Le propriétaire peut y renommer une destination, ou supprimer un lien des deux côtés. Il ouvre aussi cette liste par
  le bouton « Destinations » de l'écran de la formation, même avec un seul lien.

### Ouvrir la faille et voyager

- Clic droit main vide sur le centre d'une formation active et liée : une faille s'ouvre en 1 s derrière le centre, et
  une autre à l'arrivée. Le propriétaire, son équipe et ses invités qui en ont le droit peuvent l'ouvrir et la
  traverser (voir [les douze améliorations](formations-douze-ameliorations.md)).
- La faille est debout, large de 4 blocs et haute de 4. Elle fait face au joueur qui a créé le lien, et se tient derrière
  le centre, avec un bloc de libre entre les deux.
- On voyage en marchant dedans, d'un côté comme de l'autre. On ressort devant l'autre faille, avec la même direction.
- Elle se ferme au bout de 15 s, ou dès que le nombre de voyageurs est atteint. Un retour compte comme un voyage.
- On peut la rouvrir tout de suite. Une attente se règle avec `cooldown_ticks`, à 0 par défaut.

### Voir l'autre côté

- À travers la faille, on voit le vrai lieu d'arrivée, avec la bonne perspective : la vue change quand on bouge, comme
  dans Portal.
- Ce qu'on y voit est en direct : voir [la vue en direct](formations-teleportation-vue-en-direct.md), qui complète cette
  partie et la suivante.

### Performances

- Le monde n'est pas affiché deux fois : seuls les alentours de l'arrivée sont copiés, et préparés hors de l'affichage.
- La vue n'existe que si la faille est ouverte et à moins de 16 blocs du joueur. Au-delà : un simple tourbillon.
- Une seule vue est dessinée à la fois : celle de la faille la plus proche. Une faille vue dans une faille est un
  tourbillon.
- Rien n'est dessiné si la faille est hors de l'écran, et rien n'est gardé en mémoire une fois fermée.
- Limites à respecter, mesurées en jeu : moins de 0,5 ms par image, moins de 1 ms sur le serveur à l'ouverture hors
  chargement du lieu, et moins de 100 Ko envoyés par joueur et par ouverture.
- Un réglage du joueur permet de couper la vue et de garder le tourbillon. Il se coupe aussi tout seul avec un pack de
  shaders, qui remplace l'affichage du jeu.

| Action sur le centre | Active, sans lien | Active et liée |
|---|---|---|
| Clic droit main vide | Éteint, comme avant | Ouvre la faille, ou la liste s'il y a plusieurs destinations |
| Accroupi + clic droit main vide (rune) | Éteint | Éteint |
| Accroupi + clic droit main vide (cœur) | Rend les cristaux, puis le plan | Rend les cristaux, puis le plan |

### Effet selon la maîtrise

La formation où l'on ouvre la faille décide de tout. L'autre doit seulement être active.

| Maîtrise | Zone max | Voyageurs par ouverture | Qi dépensé par voyageur | Contrecoup Spatial |
|---|---|---|---|---|
| Débutant | 3×3 | 1 | 20 % de sa jauge | 25 % de risque |
| Intermédiaire | 5×5 | 3 | 15 % de sa jauge | Aucun |
| Avancé | 5×5 | 8 | 10 % de sa jauge | Aucun |
| Grand Maître | 5×5 | Sans limite, animaux compris | 5 % de sa jauge | Aucun |

- Contrecoup Spatial : 2 cœurs perdus à l'arrivée. Il ne tue jamais.
- Un joueur qui n'a pas assez de Qi est arrêté par la faille, avec un message.
- Dépenser du Qi ne fait jamais perdre de niveau de cultivation. Les animaux ne paient rien.

### Distance

| Départ | Distance maximale |
|---|---|
| Runes, Débutant | 500 blocs |
| Runes, Intermédiaire | 2 000 blocs |
| Cristal Mortel | 5 000 blocs |
| Cristal Terre | 20 000 blocs |
| Cristal Ciel | Sans limite dans la même dimension |
| Cristal Divin | Sans limite, et vers une autre dimension |

- Avec des drapeaux, c'est la qualité du cristal en train de brûler qui compte.
- Pour revenir d'une autre dimension, la formation d'arrivée a donc besoin elle aussi d'un cristal Divin.

### XP et Lien Mental

- Une ouverture qui a servi donne 5 XP au propriétaire connecté, quel que soit le nombre de voyageurs. Pas plus
  d'une fois par minute : ouvrir des failles sans arrêt ne rapporte jamais plus que méditer.
- Le Lien Mental n'a pas d'effet : le propriétaire est forcément loin d'une des deux formations.

### Apparence

- Un grand cercle propre à la Téléportation, violet, noir et argent : un tourbillon au centre, les 7 étoiles de la
  Grande Ourse et l'anneau des 28 demeures lunaires. Rune centrale 遁 (se déplacer sans être vu). Pas de dôme.
- Sans lien, le tourbillon est fermé. Une fois liée, il s'ouvre et tourne.
- À l'ouverture, une fente verticale se déchire derrière le centre et s'élargit. Ses bords sont noirs et violets, avec
  des éclats qui flottent. Un éclair violet marque chaque passage.
- L'infobulle du centre donne la destination, sa distance, et ce qui empêche de partir.
- Le cercle, la faille et la Pierre de Vide sont validés sur maquette avant d'être intégrés.

### Obtenir le plan

Recette : papier, perle de l'Ender et cristal spirituel.

### Cas limites

| Situation | Résultat |
|---|---|
| Arrivée éteinte, détruite, ou liée depuis à une autre | La faille ne s'ouvre pas, et un message ou sa ligne dans la liste dit pourquoi |
| Arrivée loin de tout joueur | L'endroit est chargé tant que la faille est ouverte |
| Arrivée entièrement bouchée | La faille ne s'ouvre pas |
| Trop loin pour le cristal ou les runes | La faille ne s'ouvre pas, un message donne la qualité nécessaire |
| Une des deux formations s'éteint | Les deux failles se ferment, personne n'est bloqué entre les deux |
| Pierre gravée utilisée sur la formation où elle a été gravée | Refus, la pierre est gardée |
| Pierre utilisée sur un cœur sans plan | Refus, avec un message |
| Première formation cassée avant la fin du lien | Refus, la pierre redevient vierge |
| Joueur en pleine Tribulation | La faille l'arrête : on ne fuit pas l'épreuve |
| Joueur qui vient d'arriver | Il doit s'éloigner de la faille avant de pouvoir la reprendre |
| Joueur sur un cheval | Grand Maître : ils passent ensemble. Sinon, la faille les arrête |
| Animal seul ou en laisse | Grand Maître : il passe. Sinon, la faille l'arrête |
| Monstres, villageois, objets et projectiles | Ils ne passent pas |
| Joueur en créatif | Il ne dépense pas de Qi |

## 3. Découpage

| Élément | Rôle |
|---|---|
| `items/formation/VoidStoneItem` (nouveau), `CTDItems` | La pierre, vierge ou gravée |
| `effect/TeleportationEffect` (nouveau) | Réglages par niveau et distances ; réagit au clic sur le centre |
| `formation/teleportation/SpatialLink`, `VoidMark`, `SpatialLinker` (nouveaux) | Le lien gardé par chaque centre, la gravure de la pierre, et la création du lien |
| `formation/teleportation/SpatialLinks`, `Destination` (nouveaux) | Les liens d'une formation ; ce que la liste montre de chacun |
| `menu/DestinationMenu`, `client/formation/DestinationScreen` (nouveaux) | La liste des destinations |
| `formation/teleportation/SpatialRifts`, `SpatialRift` (nouveaux) | Les failles ouvertes sur le serveur et leur délai ; une ouverture : durée, voyageurs, fermeture |
| `formation/teleportation/RiftSide`, `RiftPlane` (nouveaux) | Un des deux côtés : chargement, qui le touche, qui le voit ; sa géométrie |
| `formation/teleportation/RiftPassage`, `RiftArrival` (nouveaux) | Qui passe, à quel coût ; où arriver sans danger |
| `formation/teleportation/RiftView`, `RiftViewCapture` (nouveaux) | Copie des blocs autour de l'arrivée, faite sur plusieurs ticks |
| `formation/teleportation/TeleportationInsight` (nouveau) | Lignes de l'infobulle |
| `formation/FormationCenter` (nouveau) | Trouve la formation d'un centre, à runes ou à drapeaux |
| `network/RiftPayload` (nouveau) | Annonce l'ouverture, la vue, un passage et la fermeture aux joueurs proches |
| `client/render/formation/rift/` (nouveau) | Dessine la faille, et la vue à travers |
| `client/ClientConfig` (nouveau) | Option pour couper la vue à travers la faille |
| `effect/FormationEffect`, `FormationRunner`, `ActiveFormation` | L'effet peut garder des données, dire s'il est prêt et compléter l'infobulle |
| `FormationHost` | Donne la qualité du cristal en train de brûler |
| `client/render/formation/TeleportationCircle` (nouveau) | Dessin du cercle |
| `teleportation.json`, recette, textes FR et EN, images | Données |

Effets des runes : voir les [douze améliorations](formations-douze-ameliorations.md), §5. « Près de l'arrivée » veut dire à 6 blocs, et ne vise que les
joueurs étrangers, si le JcJ est permis.

## 4. Extensibilité

- Voyageurs, Qi, contrecoup, distances et nombre de destinations sont dans `teleportation.json`.
- Quand l'équipe aura décidé comment trouver la Pierre de Vide, il suffira d'ajouter une recette ou un minerai.

## 5. Hors périmètre

- L'obtention de la Pierre de Vide et des cristaux.
- La plateforme en Pierres de Vide du Google Doc : les runes ou les drapeaux la remplacent, comme pour les autres
  formations.
- Voir les joueurs et les créatures de l'autre côté. Possible plus tard, si les performances le permettent.
- Tirer ou frapper à travers la faille.

## 6. Critères de validation

1. À chaque niveau : nombre de voyageurs, Qi dépensé, zone et risque de contrecoup sont ceux du tableau.
2. Chaque distance est acceptée à sa limite et refusée un bloc plus loin.
3. Aller et retour entre l'Overworld et le Nether, avec une arrivée non chargée.
4. Chaque ligne des cas limites est vérifiée. Un voyage refusé ne coûte rien.
5. Le lien et la pierre gravée survivent à un redémarrage.
6. Personne n'arrive dans un bloc ni dans le vide.
7. Les vérifications des autres formations passent toujours.
8. Le cercle, la faille et la pierre en jeu sont conformes à la maquette.
9. La vue correspond au vrai lieu : mêmes blocs et même perspective que si on y était, comparés sur des captures.
10. Les limites de performances sont mesurées, avec et sans faille ouverte, dans un lieu simple et dans un lieu chargé.
