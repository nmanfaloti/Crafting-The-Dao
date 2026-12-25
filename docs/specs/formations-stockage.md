# Specs : formation de Stockage

Validées le 2026-12-23. S'appuient sur [la base des formations](formations-base-et-accumulation-qi.md) et sur
[les runes et la durée](formations-runes-et-duree.md) : construction, zones, carburant et propriétaire ne changent pas.

## 1. Objectif

Une formation qui réunit tous les coffres de sa zone : depuis le centre, un seul écran donne accès à tous leurs objets
et permet de fabriquer avec.

## 2. Comportement attendu

### Coffres reliés

- Tous les coffres de la zone sont reliés, sans limite de nombre. La maîtrise change seulement la taille de la zone :
  7×7, 11×11, 17×17 ou 25×25, d'un bloc sous le centre à 4 blocs au-dessus.
- Comptent comme coffres : coffres simples et doubles, coffres piégés, tonneaux et boîtes de Shulker.
- Ne comptent pas : coffre de l'Ender (il est personnel), coffre verrouillé, et coffre de donjon jamais ouvert (son
  butin n'existe pas encore).
- Un coffre posé ou cassé est pris en compte en 1 s au plus, sans réactiver la formation.

### Ouvrir

| Action sur le centre | Formation éteinte | Formation active |
|---|---|---|
| Clic droit main vide | Active | Ouvre l'écran |
| Clic droit avec un autre objet | Rien | Ouvre l'écran |
| Clic droit avec un plan ou un cristal (cœur) | Comme avant | Comme avant |
| Accroupi + clic droit main vide (cœur) | Comme avant | Comme avant |

- Pour éteindre, le propriétaire utilise le bouton « Éteindre » de l'écran.
- Le propriétaire, son équipe et ses invités qui en ont le droit peuvent ouvrir l'écran. Activer et éteindre demande le
  droit « Commander » (voir [les douze améliorations](formations-douze-ameliorations.md)).
- Les autres formations gardent leur clic droit actuel.

### Écran

- Une grille de 9 colonnes et 6 lignes, avec défilement, et l'inventaire du joueur en dessous. La table de craft est à droite.
- Les objets identiques sont réunis dans une seule case, avec leur quantité totale. Des objets différents par leur
  usure, leur enchantement ou leur grade restent séparés.
- Une barre de recherche par nom, et un bouton de tri : par quantité ou par nom.
- Le nombre de coffres reliés et de cases libres est affiché.

| Action | Effet |
|---|---|
| Clic gauche sur un objet | Prend une pile |
| Clic droit sur un objet | Prend une demi-pile |
| Maj + clic sur un objet | Envoie une pile dans l'inventaire |
| Clic gauche ou droit dans la grille avec un objet en main | Range tout, ou un seul |
| Maj + clic dans son inventaire | Range la pile |

### Table de craft

- Une grille de 3×3 et sa case de résultat, avec toutes les recettes de l'établi. Elle est là dès le niveau Débutant.
- On y pose les ingrédients à la main, depuis la grille des coffres ou depuis son inventaire.
- Après chaque fabrication, la table se remplit toute seule avec les mêmes objets pris dans les coffres. L'inventaire du
  joueur n'est jamais utilisé pour ça. Si un ingrédient manque, sa case reste vide.

| Action | Effet |
|---|---|
| Clic sur le résultat | Fabrique une fois |
| Maj + clic sur le résultat | Fabrique jusqu'à une pile, vers l'inventaire, tant qu'il y a des ingrédients et de la place |
| Maj + clic sur une case de la table | Range l'objet dans les coffres |
| Bouton « Vider » | Range toute la table dans les coffres |

- Ce qui reste d'un ingrédient, comme un seau vide, reste dans la table, comme sur un établi.
- Chaque joueur a sa propre table : deux joueurs ne se gênent pas.
- À la fermeture de l'écran, la table se vide dans les coffres, sinon dans l'inventaire, sinon au sol.

### Ranger et entonnoirs

- Le bouton « Ranger » complète les piles, puis réunit les mêmes objets dans le même coffre. Un coffre ouvert par un
  joueur est laissé tel quel.
- Un entonnoir dirigé vers le centre range ses objets dans les coffres. Il ne recharge jamais la formation en cristaux.
- Un entonnoir sous un cœur sort les objets de la ligne « À sortir » : 9 modèles choisis par le propriétaire. Ligne
  vide : rien ne sort. Une rune centrale ne peut pas être tracée sur un entonnoir : la sortie demande donc un cœur.
- Formation éteinte, percée ou coffres pleins : les entonnoirs attendent. Ils ne donnent pas d'XP.

### Où vont les objets

- **Ranger :** d'abord compléter les piles du même objet, puis un coffre qui contient déjà cet objet, puis le coffre le
  plus proche du centre qui a une case libre.
- **Prendre :** d'abord dans les plus petites piles, pour libérer des cases.
- Les objets restent toujours dans les coffres : si la formation s'arrête, rien n'est perdu ni déplacé.

### XP et Lien Mental

- Prendre, ranger ou fabriquer un objet donne 1 XP au propriétaire connecté, au plus une fois toutes les 4 s.
- Le Lien Mental n'a pas d'effet ici : réduire l'accès cacherait des objets sans raison visible.

### Apparence

- Un grand cercle propre au Stockage, rouge et de forme carrée : le carré des Neuf Palais (une grille de 3×3 cases avec
  les chiffres du Luo Shu), un anneau de perles qui tourne et la rune centrale 庫 (entrepôt). Pas de dôme.
- La bordure porte des pièces anciennes et quatre éléments : eau, feu, bois et métal.
- Avec des drapeaux, le grand cercle s'affiche aussi, comme pour le Bouclier.
- L'écran garde les couleurs bois et or du mod.

### Obtenir le plan

Recette : papier, coffre et cristal spirituel.

### Cas limites

| Situation | Résultat |
|---|---|
| Aucun coffre dans la zone | La formation marche, l'écran est vide et dit pourquoi |
| Coffres pleins | Ce qui ne rentre pas reste en main ou dans l'inventaire |
| Inventaire du joueur plein | L'objet reste dans son coffre |
| Coffre cassé écran ouvert | La liste se met à jour, ses objets tombent comme d'habitude |
| Deux joueurs prennent le même objet | Le premier l'obtient, le second reçoit ce qui reste |
| Coffre ouvert normalement par un autre joueur | Les deux accès marchent ensemble |
| Formation éteinte ou rompue, ou joueur à plus de 8 blocs | L'écran se ferme, l'objet en main revient au joueur |
| Double coffre à cheval sur le bord | Relié en entier si une moitié est dans la zone, compté une seule fois |
| Boîte de Shulker à ranger dans une autre | Refusée, comme dans le jeu normal |
| Deux Stockages se chevauchent | Un même coffre est accessible depuis les deux |
| Formation éteinte ou coffres pleins, avec des objets dans la table | Ils vont dans l'inventaire, sinon au sol |
| Dernier ingrédient pris par un autre joueur | La table ne se remplit plus, ce qui est déjà posé reste utilisable |
| Déconnexion ou mort avec des objets dans la table | Rien n'est perdu : coffres, sinon au sol |
| Objet retiré par un entonnoir | La liste se met à jour en 1 s au plus |

## 3. Découpage

| Élément | Rôle |
|---|---|
| `effect/StorageEffect` (nouveau) | Effet sans réglage : ouvre l'écran quand on utilise le centre |
| `effect/FormationEffect` | Ajout d'une méthode « centre utilisé », sans effet par défaut |
| `FormationRunner` | Au clic droit, demande d'abord à l'effet s'il s'en occupe |
| `formation/storage/StorageNetwork` (nouveau) | Trouve les coffres de la zone |
| `formation/storage/StorageContents` (nouveau) | Compte, prend et range les objets dans ces coffres |
| `formation/storage/StorageSorter` (nouveau) | Bouton « Ranger » |
| `formation/storage/StorageHoppers`, `StorageExports` (nouveaux) | Accès des entonnoirs ; objets « À sortir », gardés avec la formation |
| `menu/StorageMenu` (nouveau) | Partie serveur de l'écran ; étend `CTDMenu` |
| `menu/StorageCrafting` (nouveau) | Table de craft : résultat, remplissage depuis les coffres, vidage |
| `client/formation/StorageScreen` (nouveau) | Partie client : grille, recherche, tri, table de craft ; étend `CTDContainerScreen` |
| `network/` : 2 messages (nouveaux) | Contenu vers le client, action du joueur vers le serveur |
| `client/render/formation/StorageCircle` (nouveau) | Dessin du cercle |
| Étiquette de blocs `ctdmod:storage_containers` | Liste des coffres reconnus |
| `storage.json`, recette, textes FR et EN, images | Données |

Le serveur décide de tout : le client demande une action, le serveur la vérifie et renvoie le résultat.

Effets des runes : voir les [douze améliorations](formations-douze-ameliorations.md), §5. Précisions :

- Feu : seulement le charbon, le charbon de bois, et les blocs de charbon ou d'algue séchée. La liste est l'étiquette
  d'objets `storage_fuels`.
- Âme : note les invités et les étrangers, pas le propriétaire, depuis l'écran du centre ou en ouvrant un coffre. Un
  même joueur qui reprend le même objet dans la minute garde une seule ligne.
- Vent : un objet qu'on vient de jeter n'est rangé qu'une fois ramassable.

## 4. Extensibilité

- Un coffre d'un autre mod, ou les futures Boîtes en Bois de Santal : une ligne dans l'étiquette de blocs.
- Une autre formation avec un écran utilise la même méthode « centre utilisé ».

## 5. Hors périmètre

- Un livre de recettes ou le remplissage de la table depuis JEI, et trier les coffres sans qu'on le demande.
- L'accès à distance.
- Une protection contre le vol : une formation tracée près d'une maison relie aussi les coffres derrière ses murs.
- L'obtention des cristaux.

## 6. Critères de validation

1. Chaque type de coffre du tableau est relié ou ignoré comme prévu, aux quatre tailles de zone.
2. Après 10 000 actions au hasard, à deux joueurs, le nombre total de chaque objet n'a pas changé : ni perte, ni copie.
   Les fabrications sont comptées : ingrédients retirés, résultat ajouté.
3. Chaque action de l'écran et de la table de craft, et chaque ligne des cas limites donnent le résultat prévu.
4. Une demande falsifiée par le client (objet absent, quantité trop grande, joueur trop loin) est refusée.
5. Avec 500 coffres pleins, l'écran s'ouvre et se met à jour sans ralentir le serveur.
6. Les vérifications des autres formations passent toujours.
7. Le cercle et l'écran en jeu sont contrôlés sur des captures.
