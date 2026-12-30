# Specs : base des formations et Accumulation de Qi

Validées le 2026-12-23.

> La consommation des cristaux a changé : les formations à runes consomment aussi, et aucune n'est plus sans durée.
> Voir [Cristaux, Source Spirituelle et aperçu](formations-cristaux-collecte-apercu.md).

## 1. Objectif

Le joueur délimite une zone avec 4 drapeaux autour d'un cœur, y met un plan et des cristaux, puis l'active.
La première formation, l'Accumulation de Qi, augmente le Qi gagné en méditant dans la zone.

## 2. Comportement attendu

### Construire et utiliser

- Les 4 **drapeaux** forment un carré centré sur le **cœur**, à la même hauteur que lui.
- La zone va d'un bloc sous le cœur à 4 blocs au-dessus, ou plus selon le niveau : voir
  [la hauteur des zones](formations-hauteur.md).
- Si plusieurs carrés sont valides, le plus grand autorisé par le niveau est choisi.

| Action sur le cœur | Effet |
|---|---|
| Clic droit avec un plan | Insère le plan |
| Clic droit avec des cristaux | Ajoute du carburant |
| Clic droit main vide | Active ou éteint |
| Accroupi + clic droit main vide | Reprend les cristaux, puis le plan |

- Celui qui pose le cœur en est le **propriétaire**. Lui seul peut l'activer, l'éteindre, y mettre un plan ou
  reprendre son contenu ; tout le monde peut ajouter des cristaux.
- Le carburant brûle tant que la formation est active, même si personne ne médite.
- Des particules marquent les drapeaux et convergent vers le cœur.

### Carburant

| Qualité du cristal | Durée d'un cristal |
|---|---|
| Mortel | 10 min |
| Terre | 20 min |
| Ciel | 40 min |
| Divin | 80 min |

- Un cristal sans grade compte comme Mortel.
- La qualité change seulement la durée, pas la puissance.
- Le cœur accepte une seule qualité à la fois ; un mélange est refusé avec un message.
- Le cristal entamé garde sa durée.

### Accumulation de Qi

| Niveau | Rayon max | Zone max | Gain au centre | Gain au bord |
|---|---|---|---|---|
| Débutant | 3 | 7×7 | ×1,5 | ×1,25 |
| Intermédiaire | 5 | 11×11 | ×2 | ×1,5 |
| Avancé | 8 | 17×17 | ×3 | ×2 |
| Grand Maître | 12 | 25×25 | ×4 | ×2,5 |

- Le bonus baisse progressivement du centre vers le bord. Il reste sous le ×5 des veines spirituelles.
- Tous les joueurs de la zone en profitent. Si des zones se chevauchent, seul le meilleur bonus compte.

### Niveau de formation

- Le propriétaire connecté gagne 1 XP à chaque gain de Qi amélioré, au plus une fois toutes les 4 s par formation.
- Seuils : Intermédiaire 450 XP (30 min), Avancé 2 700 (3 h), Grand Maître 13 500 (15 h).
- L'XP est conservée à la mort. Le cœur retient le dernier niveau connu de son propriétaire.

### Lien Mental

- Jusqu'à 48 blocs du propriétaire, le bonus est entier. Il baisse ensuite jusqu'à 25 % à 128 blocs.
- Si le propriétaire est déconnecté ou dans une autre dimension, il reste à 25 %.
- Un Grand Maître n'a pas cette limite.

### Cas limites et erreurs

| Situation | Résultat |
|---|---|
| Drapeau, plan ou cristal manquant, ou non-propriétaire | Refus, avec un message qui dit pourquoi |
| Drapeau cassé | Extinction en 1 s au plus ; le temps restant est gardé |
| Plus de cristaux | Extinction et son |
| Cœur cassé | Le contenu tombe ; le cristal entamé est perdu |
| Cœur déchargé | Formation en pause, sans consommer |
| Drapeau dans une zone déchargée | Pas considéré comme cassé |
| Redémarrage du serveur | État, temps restant et propriétaire conservés |
| Cœur posé par commande | Le premier joueur qui l'utilise devient propriétaire |
| Formation supprimée du datapack | Extinction, le plan reste récupérable |

## 3. Découpage

### Logique (`formation/`)

| Fichier | Rôle |
|---|---|
| `Formation` | Une formation lue en JSON : effet et réglages par niveau |
| `FormationLevel` | Les 4 niveaux et leurs seuils d'XP |
| `FormationData` | XP de formation du joueur |
| `FormationProgress` | Donne l'XP et calcule le niveau |
| `FormationShape` | Cherche les 4 drapeaux et décrit la zone |
| `FormationFuel` | Durée d'un carburant selon sa qualité |
| `MentalLink` | Calcule l'efficacité selon la distance |
| `ActiveFormation` | Ce que les effets voient d'une formation en marche |
| `FormationManager` | Liste les formations actives par dimension |
| `FormationParticles` | Particules des drapeaux vers le cœur |
| `effect/FormationEffect` | Contrat commun des effets |
| `effect/FormationEffectTypes` | Types d'effets du mod |
| `effect/QiGatheringEffect` | Calcule le bonus selon la position |
| `effect/QiGatheringHandler` | Applique ce bonus à la méditation |

### Blocs, objets et commande

| Fichier | Rôle |
|---|---|
| `block/formation/FormationCoreBlock` | Interactions ; étend `CTDMultiBlockControllerBlock` |
| `block/formation/FormationFlagBlock` | Drapeau |
| `blockentity/formation/FormationCoreEntity` | État, carburant, sauvegarde |
| `blockentity/formation/FormationCoreInventory` | Emplacements plan et cristaux, avec filtre |
| `items/formation/FormationPlanItem` | Plan : un seul objet, qui porte l'identifiant de sa formation |
| `core/FormationTabContents` | Ajoute un plan par formation à l'onglet principal |
| `core/definition/CTDDataMaps` | Déclare la table des carburants |
| `command/FormationCommands` | `/ctd formation level <1-4>` pour tester (opérateurs) |

### Fichiers existants modifiés

- Enregistrements : `CTDMod`, `CTDBlocks`, `CTDItems`, `CTDBlockEntities`, `CTDRegistries`, `CTDDataComponents`,
  `CTDAttachments`.
- `MeditationServerHandler` envoie `MeditationGainEvent` avant de donner le Qi. La méditation ne connaît pas les
  formations.

### Données

- `data/ctdmod/ctdmod/formation/qi_gathering.json` : les valeurs par niveau.
- `data/ctdmod/data_maps/item/formation_fuel.json` : durée de chaque carburant par qualité.
- Recettes, butins, textes FR et EN, modèles provisoires avec des textures vanilla.

## 4. Extensibilité

- **Variante d'une formation** : un fichier JSON.
- **Nouvelle formation** : une classe d'effet, son enregistrement et un JSON.
- **Autre pierre ou autre durée** : une ligne dans `formation_fuel.json`.
- **Veines, biomes purs, pilules** : ils peuvent utiliser `MeditationGainEvent`.

## 5. Hors périmètre

- Les autres formations et les runes au sol.
- La façon d'obtenir des cristaux de meilleure qualité, le minerai spirituel et ses recettes.
- Un écran dédié et des effets visuels Photon.
- Les −30 % de Qi du chaudron, car le raffinage n'en consomme pas encore.

## 6. Critères de validation

1. Le projet compile et démarre, en solo et sur serveur dédié.
2. Débutant, au centre : 7,5 Qi toutes les 4 s au lieu de 5. Hors de la zone : 5.
3. Au bord d'une zone 7×7 : 6,25 Qi.
4. Un carré de rayon 5 est refusé à un Débutant et accepté à un Intermédiaire.
5. Chaque ligne du tableau des cas limites est vérifiée.
6. Deux zones qui se chevauchent ne se cumulent pas.
7. Une formation ajoutée par datapack avec l'effet existant marche sans toucher au Java.
8. Chaque qualité de cristal dure le temps prévu, un cristal sans grade dure 10 min, un mélange est refusé.
