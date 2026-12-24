# Specs : Bouclier Céleste

Validées le 2026-12-23. S'appuient sur [la base des formations](formations-base-et-accumulation-qi.md) et sur
[les runes et la durée](formations-runes-et-duree.md) : construction, zones, carburant et propriétaire ne changent pas.

La partie « Projectiles repoussés », avec sa consommation de cristal, a été validée ensuite, le même jour.

## 1. Objectif

Une formation qui couvre sa zone d'un dôme et absorbe une partie des dégâts de foudre, pour survivre à la
Tribulation céleste.

## 2. Comportement attendu

### Effet selon la maîtrise

| Maîtrise | Support | Dégâts absorbés | Risque de rupture par éclair | Foudre changée en Qi |
|---|---|---|---|---|
| Débutant | Runes | 30 % | 10 % | Non |
| Intermédiaire | Runes | 45 % | 5 % | Non |
| Avancé | Drapeaux et cœur | 60 % | Aucun | Oui |
| Grand Maître | Drapeaux et cœur | 95 % | Aucun | Oui |

Le Google Doc donne 30 % (Débutant), 60 % (Expert) et 95 % (Grand Maître). Expert devient ici Avancé, et
Intermédiaire est placé entre les deux.

Dégâts d'une Tribulation entière, avant armure (un joueur a 20 points de vie) :

| Royaume | Sans bouclier | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|---|
| 2 | 14 | 9,8 | 7,7 | 5,6 | 0,7 |
| 8 | 32 | 22,4 | 17,6 | 12,8 | 1,6 |
| 14 | 50 | 35 | 27,5 | 20 | 2,5 |

### Protection

- Tous les joueurs dans la zone sont protégés, pas seulement le propriétaire. Les autres créatures ne le sont pas.
- Le bouclier agit sur la foudre de la Tribulation et sur celle des orages.
- L'armure s'applique ensuite, sur les dégâts restants.
- Il faut rester dans la zone : un éclair reçu dehors fait tous ses dégâts.
- Le Lien Mental réduit la part absorbée si le propriétaire est loin.

### Rupture

- La Tribulation blesse le joueur 7 fois : 6 éclairs, puis le châtiment final, qui fait 40 % des dégâts.
- Après chaque coup absorbé, le bouclier peut se rompre. Le coup en cours est quand même absorbé.
- Rupture : une rune de coin s'efface, la formation s'éteint, le joueur touché reçoit un message.
- Le bouclier tient jusqu'au châtiment final 53 fois sur 100 pour un Débutant, 74 fois sur 100 pour un Intermédiaire.

### Projectiles repoussés

- Un projectile qui arrive de dehors rebondit sur le dôme visible et repart vers l'extérieur, plus lentement.
- Tout ce qui est sous le dôme est protégé : joueurs, animaux et blocs.
- C'est le cas à tous les niveaux et pour tous les tireurs, même le propriétaire, tant que le bouclier est actif.
- Sont repoussés : flèches, tridents, boules de feu, crânes de Wither, charges de vent, balles de Shulker, crachats de
  lama, boules de neige, œufs et potions jetables.
- Traversent : perles de l'Ender, yeux de l'Ender, fioles d'expérience, hameçons et feux d'artifice.
- On peut tirer de l'intérieur vers l'extérieur.
- Un projectile ne peut pas rompre le bouclier et ne donne ni Qi ni XP : un seul squelette suffirait sinon à le rompre,
  ou à gagner de l'XP sans fin.
- Avec des drapeaux, chaque projectile repoussé consume 5 s de cristal en plus du temps normal. Un cristal de meilleure
  qualité dure plus longtemps, donc en repousse plus :

| Qualité du cristal | Durée sans attaque | Projectiles pour l'épuiser d'un coup |
|---|---|---|
| Mortel | 10 min | 120 |
| Terre | 20 min | 240 |
| Ciel | 40 min | 480 |
| Divin | 80 min | 960 |

- Rien n'est consumé avec des runes, qui n'ont pas de cristal, ni avec une formation sans durée (Grand Maître et cristal
  Divin).
- À l'impact : le tintement des coups absorbés et une petite gerbe d'étincelles. L'onde du sommet reste réservée à la
  foudre.

### Foudre changée en Qi

- Chaque point de dégât absorbé donne au joueur touché 1 % de sa jauge de Qi maximale. Pour une Tribulation entière au
  royaume 14, cela fait 30 % de la jauge en Avancé et 47,5 % en Grand Maître.
- Seule la Tribulation donne du Qi, sinon un orage et un trident suffiraient à en gagner sans fin.
- En cas de mort, ce Qi est perdu : l'échec de l'épreuve ramène déjà le joueur au royaume précédent.

### XP de formation

- Le propriétaire connecté gagne 20 XP par coup de Tribulation absorbé, donc 140 pour une épreuve entière.
- La foudre des orages n'en donne pas.

### Apparence

- Au sol, un grand cercle propre au Bouclier, bleu azur, blanc et or, différent de celui de l'Accumulation de Qi :
  1. un rempart à 8 côtés, rempli de spirales carrées (motif du tonnerre), qui passe par les 4 runes de coin ;
  2. les 4 gardiens aux points cardinaux : dragon à l'est, tigre à l'ouest, oiseau au sud, tortue au nord ;
  3. deux carrés croisés en lignes doubles, qui relient les runes entre elles et les gardiens entre eux ;
  4. une carapace de tortue à 6 plaques, qui tourne lentement autour de la rune centrale 盾, hexagonale.
- Les runes de coin sont les mêmes pour toutes les formations : on les trace avant de choisir le plan.
- Avec des drapeaux, le Bouclier affiche aussi ce grand cercle, comme l'Accumulation de Qi affiche le sien.
- Un dôme translucide bleu clair couvre le grand cercle et s'adapte à la zone. Sa hauteur ne change pas la zone
  protégée, qui s'arrête à 4 blocs au-dessus du centre.
- Il s'élève à la fin de l'ouverture du cercle et redescend en premier à la fermeture.
- À chaque coup absorbé, une onde part du sommet. À la rupture, il se fissure et disparaît.
- On voit à travers, de dehors comme de dedans, et il ne cache pas les effets de la Tribulation.
- Vu de plus loin que quatre fois son rayon, le dôme est dessiné avec moins de points.

### Obtenir le plan

Recette : papier, paratonnerre et cristal spirituel.

### Cas limites

| Situation | Résultat |
|---|---|
| Plusieurs boucliers se chevauchent | Seul le plus fort agit, et lui seul peut se rompre |
| Bouclier et Accumulation de Qi se chevauchent | Les deux agissent |
| Plusieurs joueurs en épreuve sous le même bouclier | Chaque coup est absorbé, chacun peut causer la rupture |
| Plus de cristal pendant l'épreuve | Le bouclier s'éteint, les coups suivants font tous leurs dégâts |
| Déconnexion pendant l'épreuve | L'épreuve reprend à la connexion, et le bouclier protège s'il est encore actif |
| Joueur en créatif | Aucun dégât, donc ni rupture, ni Qi, ni XP |
| Flèche très rapide, qui franchit le dôme en un tick | Repoussée quand même |
| Tireur à l'intérieur qui vise quelqu'un à l'intérieur | La flèche touche : elle n'a pas franchi le dôme |
| Flèche tirée de l'intérieur, qui retombe sur le dôme | Repoussée |
| Projectile en vol sous le dôme quand le bouclier s'active | Il continue |
| Trident avec Loyauté | Repoussé, puis il revient à son lanceur |
| Trident avec Canalisation | Repoussé, donc aucun éclair |
| Flèche plantée dans un bloc | Ignorée |
| Projectile qui rebondit plusieurs fois sur le dôme | Il ne consume du cristal qu'une fois |
| Projectile qui épuise le cristal entamé | Repoussé ; le cristal suivant prend le relais, sinon le bouclier s'éteint |

## 3. Découpage

| Élément | Rôle |
|---|---|
| `effect/CelestialShieldEffect` (nouveau) | Réglages par niveau : absorption, risque de rupture, Qi par point absorbé |
| `effect/CelestialShieldHandler` (nouveau) | Applique l'effet quand un joueur reçoit un dégât de foudre |
| `effect/FormationEffectTypes` | Enregistre l'effet |
| `effect/ShieldProjectileHandler` (nouveau) | Repousse les projectiles qui franchissent le dôme, sur le serveur |
| `FormationIndex` (nouveau) | Range les formations actives par chunk : un projectile ne regarde que les boucliers proches |
| `formation/DomeShape` (nouveau) | Forme du dôme, partagée par le dessin et le rebond |
| `mixin/ShulkerBulletAccessor` (nouveau) | Fait perdre sa cible à une balle de Shulker repoussée, sinon elle reviendrait |
| Étiquette d'entités `ctdmod:repelled_by_shield` | Liste des projectiles repoussés |
| `ActiveFormation`, `FormationRunner` | Ajout de la rupture et d'un gain d'XP au montant choisi |
| `FormationRunner`, `FormationCoreEntity` | Ajout d'une consommation de cristal en plus du temps normal |
| `FormationLook` (nouveau), `Formation` | Apparence d'une formation, lue dans son JSON : cercle, dôme, cercle avec drapeaux |
| `blockentity/formation/FormationAnimation` (nouveau) | Ouverture du cercle et du dôme, onde, rupture ; commune au cœur et à la rune centrale |
| `client/render/formation/FormationCircle` | Devient le contrat commun des cercles |
| `QiGatheringCircle`, `CelestialShieldCircle` (nouveaux) | Dessin de chaque cercle ; outils communs dans `CirclePainter` |
| `FormationCircles`, `FormationDisplay` (nouveaux) | Liste des cercles, et dessin du cercle et du dôme d'une formation |
| `client/render/formation/FormationDome` (nouveau) | Dessine le dôme, l'onde et la rupture |
| `art/formations/shield_textures.py` (nouveau) | Peint les images du Bouclier |
| `celestial_shield.json`, recette, textes FR et EN | Données |

La Tribulation n'est pas modifiée. Le bouclier écoute l'événement de dégâts de NeoForge et reconnaît la foudre à
l'étiquette `minecraft:is_lightning`, que la Tribulation porte déjà.

## 4. Extensibilité

- Toutes les valeurs par niveau sont dans le JSON : on règle l'équilibre sans toucher au code.
- Un nouveau cercle : une classe, une ligne dans `FormationCircles`, et son nom dans le JSON de la formation.
- Le temps de cristal consumé par projectile est dans `celestial_shield.json`.
- Une autre source de foudre est absorbée dès qu'elle porte l'étiquette.
- Un projectile d'un autre mod, ou une future technique à distance : une ligne dans `ctdmod:repelled_by_shield`.

## 5. Hors périmètre

- Les coups au corps à corps, les explosions et les attaques sans projectile (rayon du Gardien, cri du Warden).
- Empêcher les joueurs ou les créatures d'entrer.
- La Pilule de Protection Céleste (−30 %). Le Google Doc prévoit un cumul limité à 95 % : cette limite se codera avec la
  pilule.
- Les dégâts et les effets visuels de la Tribulation, qui appartiennent à un autre membre de l'équipe.
- L'obtention des cristaux.

## 6. Critères de validation

1. Chaque niveau absorbe la part prévue, pour la Tribulation et pour un orage. Les autres dégâts ne changent pas.
2. Une Tribulation entière au royaume 14 fait les dégâts du tableau, sous le bouclier de chaque niveau.
3. Hors de la zone, ou bouclier éteint : dégâts entiers.
4. Risque réglé à 100 % : le premier coup est absorbé, puis une rune s'efface et la formation s'éteint. À 0 % : jamais.
5. Le Qi et l'XP gagnés sont exacts, et nuls pour un orage.
6. Chaque ligne du tableau des cas limites est vérifiée.
7. Les vérifications des autres formations passent toujours.
8. Le dôme en jeu est conforme à la maquette, en 7×7 comme en 25×25.
9. Chaque projectile de la liste est repoussé ou traverse comme prévu, à tous les niveaux.
10. Des flèches tirées de tous les côtés et d'en haut, en 7×7 comme en 25×25, rebondissent sur le dôme visible.
11. Bouclier éteint : aucun projectile n'est repoussé.
12. Avec 200 projectiles en vol, le serveur ne ralentit pas.
13. Chaque projectile repoussé consume 5 s de cristal, une seule fois, et rien avec des runes ou une formation sans durée.
