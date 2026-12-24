# Specs : zone ronde des formations

Statut : validée le 24 décembre 2026. S'appuie sur [la hauteur des zones](formations-hauteur.md).

## 1. Objectif

Une formation agit dans tout ce que son dessin entoure. Aujourd'hui, elle agit dans le carré des 4 coins, alors que le
cercle dessiné passe par ces coins et dépasse de chaque côté.

## 2. Comportement

- **Dessin rond, zone ronde :** la zone est le cercle qui passe par les 4 coins. Tout l'ancien carré reste couvert.
- **Dessin carré, zone carrée :** le Domaine de Pesanteur, la Prison des Cinq Éléments et le Stockage ne changent pas.
- **Téléportation :** ne change pas, son dessin ne montre pas une zone.
- Un bloc compte si son centre est dans le cercle. Un joueur ou un monstre compte selon le centre de ses pieds.
- Les coins se posent comme aujourd'hui, et la hauteur ne change pas.

| Distance entre le centre et un côté | Largeur du carré | Largeur du cercle |
|---|---|---|
| 3 blocs | 7 | 9 |
| 8 blocs | 17 | 25 |
| 12 blocs | 25 | 35 |
| 24 blocs | 49 | 69 |

### Ce que cela change

| Formation | Effet |
|---|---|
| Dissimulation | Cache les blocs, joueurs et sons dans tout le cercle. On la découvre en entrant dans le cercle |
| Accumulation de Qi | Le bonus baisse du centre jusqu'au bord du cercle, au lieu du bord du carré |
| Printemps Éternel | Fait pousser tout le cercle, chaque plante à la même vitesse qu'aujourd'hui |
| Bouclier Céleste | Protège tout l'intérieur du dôme au sol. Le dôme lui-même ne change pas |
| Labyrinthe, Brume, Neuf Foudres, Épées, Extermination, Sacrifice de Sang | Touchent les ennemis dans tout le cercle |
| Œil Céleste, Cœur Serein, Nirvana, Rivière du Temps, Grande Protection | Agissent dans tout le cercle |
| Source Spirituelle | Deux Sources se gênent quand leurs cercles se touchent |

- Les runes ajoutées agissent dans la même zone que leur formation.
- L'aperçu montre un cercle pour une zone ronde, et le carré pour les autres.
- Le message d'allumage, le lorgnon et le guide disent « zone ronde de 35 blocs » ou « zone 25×25 ».

## 3. Cas limites

| Cas | Résultat |
|---|---|
| Formation déjà allumée dans un ancien monde | Sa zone devient ronde sans rien refaire |
| Deux zones se croisent à cause du cercle | Mêmes règles qu'aujourd'hui pour deux zones qui se croisent |
| Partie du cercle dans un chunk non chargé | Elle est ignorée, comme aujourd'hui |

## 4. Découpage

- `FormationShape` : connaît sa forme, ronde ou carrée. Elle seule dit si une position est dans la zone, et parcourt les
  blocs de la zone.
- `ZoneForm` (nouveau) : les formes possibles, avec leur calcul de distance.
- `Zone` (nouveau) : ce que la zone d'une formation et la zone cachée ont en commun.
- `Formation` : champ JSON `zone`, `round` par défaut, `square` pour les trois formations carrées et la Téléportation.
- `HiddenZone` et ce qui en dépend (faux terrain, lumière, plantes, sons) : suivent la même forme.
- Recherches de blocs (Printemps, Rivière du Temps, Source) et d'animaux : ne gardent que ce qui est dans la forme.
- `FormationPreview`, messages, lorgnon et guide : affichent la bonne forme.

## 5. Extensibilité

- Un datapack choisit la forme de sa formation avec `zone`.
- Une nouvelle forme s'ajoute dans `ZoneForm`, sans toucher aux effets.

## 6. Hors périmètre

- Changer les dessins, les tailles maximales, le prix en cristaux ou la hauteur.

## 7. Critères de validation

1. Pour chaque formation ronde, un bloc ou un ennemi entre le carré et le cercle est touché, et pas un autre juste dehors.
2. Avec la Dissimulation, les blocs rouges de la capture sont cachés.
3. Les formations carrées et la Téléportation agissent exactement comme avant.
4. La zone est plus grande de moitié environ : les temps de calcul sont mesurés à la taille maximale.
5. Un ancien monde se charge sans erreur.
