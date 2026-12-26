# Specs : douze améliorations des formations

Statut : validée le 25 décembre 2026. S'appuie sur les specs déjà validées des formations. Tout ce qui n'est pas écrit ici ne change pas.

## 1. Objectif

Rendre les formations plus pratiques au quotidien, donner un vrai intérêt aux combinaisons secrètes, et ajouter une
arène de duel.

## 2. Les 5 lots

Chaque lot est testé et montré avant de passer au suivant.

| Lot | Contenu |
|---|---|
| 1. Confort | Pose automatique, recherche dans le livre, écran de secte, droits par invité |
| 2. Stockage et Téléportation | Rangement, entonnoirs, plusieurs destinations de Téléportation |
| 3. Runes | Pouvoirs des 10 combinaisons, carnet de découvertes, runes du Stockage et de la Téléportation |
| 4. Marionnettes | Ordres et archers |
| 5. Arène | La formation de duel |

## 3. Lot 1 : confort

### Pose automatique

- Un bouton « Poser les coins » s'ajoute à l'écran du centre quand il manque des coins. Propriétaire seulement.
- Il pose les drapeaux de l'inventaire là où l'hologramme les montre : à la taille maximale, ou à la distance du premier
  coin s'il y en a déjà un. Pour une petite formation, on pose donc le premier coin soi-même.
- Avec une formation dessinée, il trace les runes au sol. Il faut le pinceau en main ou dans l'inventaire, et le coût est
  le même qu'à la main.
- Il pose ce qu'il peut. Un message dit combien de coins manquent encore et pourquoi : pas assez de drapeaux, place
  prise, ou sol qui ne convient pas.
- Il suit les mêmes règles qu'une pose à la main : une zone protégée contre la construction le reste.
- La formation ne s'allume pas toute seule.

### Recherche dans le livre

- Un champ en haut du sommaire. En tapant, seules restent les pages dont le nom contient le texte, sous leur titre
  déplié. Les accents et les majuscules ne comptent pas.
- Champ vide : le sommaire revient comme avant, avec les titres pliés et dépliés comme le joueur les avait laissés.
- Rien trouvé : « Aucune page ».

### Écran de secte

- S'ouvre avec la touche O, réglable dans les options du jeu, sous « Crafting The Dao ».
- Il liste toutes les formations du joueur, dans toutes les dimensions, même éteintes ou loin de lui.
- Une ligne par formation : nom, niveau, lieu, état (allumée, éteinte, percée, coin perdu) et énergie restante. Celles
  qui ont un problème sont en haut.
- Boutons par ligne : « Allumer » ou « Éteindre », et « Alertes : oui / non ».
- Les formations reliées à une Grande Protection de Secte sont regroupées sous elle.
- L'Armée de Marionnettes a aussi le bouton « Ordre », voir §6.
- Les boutons marchent à distance si l'endroit est chargé, c'est-à-dire si un joueur est autour. Sinon, ils sont gris et
  la ligne montre le dernier état connu.
- L'écran ne permet pas de se téléporter, ni de recharger en cristaux à distance.

### Droits par invité

- Chaque invité a une ligne de 3 droits, que le propriétaire change dans la liste des invités :

| Droit | Permet | Au départ |
|---|---|---|
| Stockage | Ouvrir l'écran du Stockage | Oui |
| Téléportation | Ouvrir une faille et la traverser | Oui |
| Commander | Allumer et éteindre les formations | Non |

- Un invité est toujours un ami : il entre, n'est pas attaqué et profite des effets, quels que soient ses droits.
- Les droits valent pour toutes les formations du propriétaire. Les coéquipiers ont les mêmes droits qu'un nouvel invité.
- Les invités actuels gardent ce qu'ils peuvent faire aujourd'hui.
- **Changement :** aujourd'hui, n'importe qui peut ouvrir un Stockage et prendre une faille. Désormais, les étrangers
  sont refusés avec un message. Les coffres, eux, s'ouvrent toujours normalement.

## 4. Lot 2 : Stockage et Téléportation

### Ranger

- Un bouton « Ranger » dans l'écran du Stockage : il complète les piles, puis réunit les mêmes objets dans le même coffre.
- Il ne crée ni ne perd rien. Un coffre ouvert par un autre joueur est laissé tel quel.

### Entonnoirs

- Un entonnoir dirigé vers le centre range ses objets dans les coffres, avec les règles de rangement actuelles. Il ne
  recharge pas la formation en cristaux : un cristal va dans les coffres comme le reste.
- Un entonnoir posé sous le centre sort des objets, seulement ceux choisis par le propriétaire : une ligne de 9 cases
  « À sortir » dans l'écran. Ligne vide : rien ne sort.
- Les cases « À sortir » montrent un modèle, l'objet n'est pas pris au joueur.
- Formation éteinte ou coffres pleins : les entonnoirs attendent.
- Les autres mods qui déplacent des objets passent par le même accès.

### Téléportation à plusieurs destinations

Une amélioration de la Téléportation, pas une nouvelle formation : même plan, même centre, même cercle.

- Une Téléportation peut avoir plusieurs destinations : 1 en Débutant, 2 en Intermédiaire, 4 en Avancé, sans limite en
  Grand Maître.
- On les ajoute comme aujourd'hui, avec une Pierre de Vide par lien. Chaque lien prend une place des deux côtés.
- Avec une seule destination, le clic droit ouvre la faille tout de suite, comme aujourd'hui.
- Avec plusieurs, il ouvre une liste : nom, distance, et ce qui empêche de partir. Un clic ouvre la faille.
- Le propriétaire peut renommer une destination et supprimer un lien dans cette liste.
- Une seule faille ouverte à la fois par formation.
- Les liens déjà créés sont gardés.

| Situation | Résultat |
|---|---|
| Plus de place d'un côté | Refus avec un message, la pierre est gardée. En Débutant et Intermédiaire, le nouveau lien remplace l'ancien, comme aujourd'hui |
| La formation perd un niveau | Les liens en trop sont gris, et reviennent avec le niveau |
| Destination détruite | Sa ligne le dit, et le lien peut être supprimé |

## 5. Lot 3 : runes

### Pouvoirs des 10 combinaisons

- Le pouvoir s'ajoute aux effets des runes. Il marche dans toutes les formations qui acceptent des runes, tant qu'elles
  sont allumées, et il touche seulement ce qui est dans la zone.
- Une formation n'a qu'une combinaison à la fois. Deux formations avec la même ne s'additionnent pas.
- Amis et ennemis sont ceux des autres formations : sans JcJ, aucun joueur n'est visé. Les boss ne sont jamais figés.

| Combinaison | Pouvoir |
|---|---|
| Renaissance du Volcan (Bois, Feu, Terre) | Un ami passe sous 30 % de vie : 6 dégâts et 4 s de feu aux ennemis à 5 blocs. Une fois par minute et par ami |
| Forge Céleste (Feu, Terre, Métal) | L'équipement porté ou tenu par les amis regagne 1 point d'usure toutes les 10 s |
| Source de Jade (Terre, Métal, Eau) | Un effet néfaste retiré à chaque ami toutes les 10 s |
| Pluie d'Automne (Métal, Eau, Bois) | Les ennemis font 15 % de dégâts en moins |
| Aube du Printemps (Eau, Bois, Feu) | La faim des amis ne baisse plus |
| Tempête Céleste (Foudre, Vent) | Toutes les 8 s, un éclair frappe un ennemi pour 6 dégâts, puis saute sur 3 autres à 5 blocs, 25 % plus faible à chaque saut |
| Pas du Fantôme (Vent, Ombre) | Un ami touché a 15 % de chances d'esquiver le coup, et devient invisible 2 s |
| Nuit des Esprits (Ombre, Âme) | L'esprit d'un ennemi tué frappe un autre ennemi à 8 blocs : 4 dégâts et ralenti 2 s |
| Roue des Réincarnations (Âme, Temps) | Un ami qui devrait mourir revient avec 30 % de sa vie. Une fois toutes les 20 min par ami. Le Nirvana du Phénix passe avant |
| Éclair Figé (Temps, Foudre) | Toutes les 20 s, l'ennemi le plus proche du centre est figé 2 s |

- Les amis de ces pouvoirs sont des joueurs. « Figé » veut dire immobilisé : plus de marche ni de saut.
- Chaque pouvoir a un effet visuel court aux couleurs de ses runes, et une ligne dans l'infobulle.
- La force est la même en Avancé et en Grand Maître. Toutes les valeurs sont dans les fichiers de données.

### Carnet de découvertes

- La page des combinaisons secrètes du livre liste les 10 combinaisons, avec le nombre trouvé (3 / 10).
- Pas encore trouvée : « ??? ». Trouvée : son nom, son emblème, ses runes et son pouvoir.
- Un joueur trouve une combinaison quand une de **ses** formations l'a active. Un message l'annonce.
- Celles déjà actives comptent dès que leur formation est chargée et que le propriétaire est connecté.
- Le carnet est gardé à la mort. Chaque joueur a le sien.

### Runes du Stockage et de la Téléportation

Mêmes règles que les autres formations : emplacements, harmonies, conflits, combinaisons et +10 % d'énergie par rune.

| Rune | Stockage | Téléportation (celle du départ) |
|---|---|---|
| Bois | Cristal −20 % | Coût en Qi −25 % |
| Feu | Les fours de la zone prennent leur combustible dans les coffres | L'étranger qui se tient près de l'arrivée brûle 4 s à l'ouverture |
| Terre | Coffres reliés 4 blocs plus haut | Portée +25 % |
| Métal | Casser un coffre de la zone prend 3 fois plus de temps aux étrangers | Contrecoup réduit de moitié, et 30 % de dégâts subis en moins pendant 5 s à l'arrivée |
| Eau | Entonnoirs du centre 2 fois plus rapides | Rend 2 cœurs à l'arrivée et éteint le feu |
| Foudre | Un étranger qui ouvre un coffre est foudroyé : 4 dégâts, une fois par minute | Les étrangers près de l'arrivée sont assommés 2 s à l'ouverture |
| Vent | Les objets au sol dans la zone sont rangés | Vitesse +30 % pendant 10 s à l'arrivée |
| Ombre | Cercle invisible pour les étrangers | Invisible 5 s à l'arrivée |
| Âme | Le journal note qui a pris quoi, 10 dernières fois | Les animaux passent à tous les niveaux |
| Temps | Marche encore 60 s sans cristal | Faille ouverte 10 s de plus |

- Le livre reçoit ces 20 effets.

## 6. Lot 4 : marionnettes

### Ordres

Un bouton « Ordre » sur l'écran de l'Armée de Marionnettes, propriétaire seulement. L'ordre vaut pour toute l'armée.
Il est aussi dans l'écran de secte (touche O), pour faire garder un endroit loin du cœur (décidé le 25 décembre 2026).

| Ordre | Effet |
|---|---|
| Patrouiller | Comme aujourd'hui |
| Garder | Elles se tiennent autour du point où était le propriétaire en donnant l'ordre, et y reviennent après un combat |
| Suivre | Elles suivent le propriétaire jusqu'à 48 blocs du centre. Plus loin, ou s'il est absent, elles patrouillent |

- Le point à garder doit être dans une zone qu'elles défendent. Sinon, un message le dit et l'ordre passe à « Suivre ».
- Quel que soit l'ordre, elles attaquent les mêmes ennemis et leur zone de poursuite ne change pas.
- « Suivre » mène plus loin que la zone, mais elles n'attaquent toujours que les ennemis des zones défendues, et ceux
  qui frappent le propriétaire.

### Archers

- Un bouton « Archers : 0 » règle combien de marionnettes sont des archers, de 0 à toutes. Le total ne change pas.
- Un archer tire toutes les 2 s, jusqu'à 16 blocs, avec 70 % des dégâts d'un guerrier. Au contact, il frappe avec son arc
  pour la moitié.
- Il reste à distance et ne tire que s'il voit sa cible. Ses flèches de pierre traversent les amis, n'abîment aucun bloc
  et ne se ramassent pas.
- Les runes de l'Armée s'appliquent aussi aux flèches.
- Une marionnette change de rôle sur place, avec la même vie.
- Le design de l'archer est validé sur image avant d'être intégré.

## 7. Lot 5 : Arène de duel (演武陣)

Un combat sans mourir ni rien perdre. Dès Débutant. Plan : papier, bouclier et cristal spirituel. Zone carrée, aux
mêmes tailles que les autres formations.

### Déroulement

1. Un joueur fait un clic droit sur le centre : il lance un défi, annoncé aux joueurs de la zone pendant 30 s.
2. Un autre joueur fait un clic droit : il accepte. Amis ou étrangers, tout le monde peut se battre.
3. Un compte à rebours de 5 s, pendant lequel personne ne peut frapper.
4. Le premier qui devrait mourir perd. Il ne meurt pas et ne perd ni objet ni XP.
5. Les deux retrouvent la vie, la faim, le Qi et les effets qu'ils avaient avant le duel.

### Règles

- Pendant le duel, les deux combattants ne se blessent qu'entre eux. Ni les spectateurs, ni les monstres, ni les autres
  formations ne peuvent les toucher, et eux non plus ne touchent personne d'autre.
- Sortir de la zone plus de 3 s, ou se déconnecter, fait perdre.
- Sans vainqueur après 5 min : égalité.
- Les objets utilisés sont dépensés : flèches, potions, nourriture. L'usure de l'équipement aussi.
- Un seul duel à la fois par arène. Le cristal ne brûle que pendant un duel.
- Le résultat est annoncé aux joueurs de la zone. Le propriétaire gagne 5 XP de formation, une fois par minute au plus.
- En duel, un Totem ou le Nirvana du Phénix ne se déclenche pas : le duel finit avant.
- Si le JcJ est coupé sur le serveur, l'arène refuse les duels avec un message.

### Runes

| Rune | Effet |
|---|---|
| Bois | Régénération 10 s pour les deux après le duel |
| Feu | Dégâts du duel +20 % |
| Terre | Dégâts du duel −20 % |
| Métal | 15 % des dégâts ignorent l'armure |
| Eau | Aucun soin ne marche pendant le duel |
| Foudre | Après 2 min, la foudre frappe les deux toutes les 5 s, 2 dégâts |
| Vent | Les deux sont 15 % plus rapides |
| Ombre | Les combattants ne se voient pas à plus de 8 blocs |
| Âme | Le résultat est annoncé à tout le serveur |
| Temps | Duel en 3 manches : il faut en gagner 2 |

- Le pouvoir d'une combinaison ne touche pas les combattants pendant un duel.
- Grand cercle propre à l'Arène : deux épées croisées et la rune centrale 武 (combat). Validé sur maquette.

### Cas limites

| Situation | Résultat |
|---|---|
| Arène éteinte, cassée ou percée pendant un duel | Égalité, les deux retrouvent leur état d'avant |
| Arrêt du serveur pendant un duel | L'état d'avant est sauvegardé, et rendu à la reconnexion |
| Joueur en pleine Tribulation, en créatif ou spectateur | Il ne peut ni défier ni accepter |
| Combattant tué par autre chose, comme le vide ou `/kill` | Vraie mort, et il perd le duel |
| Familier d'un combattant | Il ne prend pas part au duel |

## 8. Découpage

| Élément | Rôle |
|---|---|
| `formation/build/CornerPlacer` (nouveau) | Pose les coins manquants, avec la zone déjà calculée pour l'hologramme |
| `client/guide/GuideSearch` (nouveau) | Filtre le sommaire |
| `formation/sect/SectRegistry` (nouveau) | Formations de chaque joueur et leur dernier état, sauvegardées avec le monde |
| `client/formation/SectScreen` (nouveau) | Écran de secte, avec les éléments d'interface existants |
| `formation/guest/GuestRight` (nouveau) | Droits, ajoutés à `GuestLists` |
| `formation/storage/StorageSorter`, `StorageHoppers` (nouveaux) | Rangement ; accès des entonnoirs, sur `StorageContents` |
| `formation/teleportation/SpatialLinks` (nouveau) | Plusieurs `SpatialLink` par formation, et lecture des anciens |
| `RuneCombination` | Reçoit une liste d'effets du registre des runes existant : pas de second système |
| `formation/rune/Discoveries` (nouveau) | Combinaisons trouvées par joueur |
| `formation/puppet/PuppetOrder`, `PuppetArcherGoal` (nouveaux) | Ordres et tir |
| `FormationEffect.setting` | Devient une liste : l'Armée a 2 réglages au lieu d'un |
| `FormationEffect.order`, `FormationAction.ORDER` | L'ordre, à part des réglages : il se donne aussi à distance |
| `formation/duel/*` (nouveau) | L'Arène, sans rien savoir des autres formations |

## 9. Extensibilité

- Nouvelle combinaison ou nouveau pouvoir : un fichier de données, avec les effets du registre.
- Nouveau droit d'invité ou nouvel ordre : une entrée de plus dans sa liste.
- Nombre de destinations, archers, durées et dégâts : dans les fichiers de données.

## 10. Hors périmètre

- Paris, classement, duels par équipes, recharge en cristaux à distance.
- Sectes comme groupes de joueurs.
- Ordres différents pour chaque marionnette.

## 11. Critères de validation

1. Chaque valeur des tableaux est exacte.
2. Aucun objet n'est perdu ni copié : pose automatique, rangement, entonnoirs, duel.
3. Les mondes existants gardent leurs invités, leurs liens de Téléportation et leurs formations.
4. Un joueur sans le droit demandé est refusé par le serveur, pas seulement par l'écran.
5. Chaque ligne des cas limites est vérifiée.
6. Les écrans sont lisibles en français et en anglais, à toutes les tailles d'interface.
7. Le coût de chaque lot sur le serveur est mesuré, avec beaucoup de formations allumées.
