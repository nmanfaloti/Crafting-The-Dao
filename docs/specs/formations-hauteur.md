# Specs : hauteur des zones

Statut : validée le 24 décembre 2026. S'appuie sur [Qi, masquage, tailles et protection](formations-qi-taille-protection.md).

## 1. Objectif

Une formation posée au sous-sol doit couvrir les étages au-dessus.

## 2. Hauteur

Blocs couverts au-dessus du centre, selon la puissance de la formation :

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Aujourd'hui | 4 | 4 | 4 | 4 |
| Nouveau | 4 | 10 | 15 | 20 |

- **En dessous :** toujours 1 bloc. On pose donc la formation à l'étage le plus bas.
- **Largeur :** elle ne compte pas. Une petite formation de Grand Maître monte aussi à 20 blocs.
- **Murs et plafonds :** ils ne bloquent pas la zone, comme aujourd'hui.
- La hauteur est fixée à l'allumage, comme la largeur.
- Une formation à runes reste limitée à la hauteur Intermédiaire.

## 3. Ce que cela change

| Formation | Effet de la hauteur |
|---|---|
| Accumulation de Qi, Cœur Serein, Nirvana, Rivière du Temps, Stockage | Agissent à tous les étages couverts |
| Printemps Éternel | Les cultures de chaque étage poussent à la même vitesse qu'aujourd'hui |
| Gravité, Neuf Foudres, Brume, Sacrifice de Sang, Labyrinthe, Extermination | Touchent aussi les ennemis des étages couverts |
| Prison | Ses murs, dessin compris, montent jusqu'en haut de la zone |
| Dix Mille Épées | Il faut toujours une ligne de vue : un plafond plein protège l'ennemi |
| Bouclier Céleste | Protège les joueurs sur toute la hauteur. Le dôme qui arrête les flèches ne change pas |
| Œil Céleste, Grande Protection | Suivent la même hauteur |
| Dissimulation | La hauteur cachée ne change pas : 8, 16, 32 ou 64 blocs, et jusqu'au fond du monde |
| Téléportation | Ne change pas |

- Les runes ajoutées agissent dans la même zone que leur formation.
- Le dessin reste au niveau du centre, sauf les murs de la Prison.
- Le message d'allumage, le lorgnon et le Traité des Formations indiquent la hauteur.

## 4. Cas limites

| Cas | Résultat |
|---|---|
| Formation déjà allumée dans un ancien monde | Garde 4 blocs ; éteindre et rallumer donne la nouvelle hauteur |
| Zone qui dépasse le haut du monde | Elle s'arrête au haut du monde |
| Deux formations à des étages différents se superposent | Mêmes règles qu'aujourd'hui pour deux zones qui se croisent |
| Joueur prisonnier à l'étage | Il reste où il est ; les murs le retiennent sur toute la hauteur |

## 5. Extensibilité

- Une seule table donne la hauteur par niveau, commune à toutes les formations.
- Un datapack peut donner une autre hauteur à une formation dans son JSON.

## 6. Hors périmètre

- Couvrir plus de 1 bloc sous le centre.
- Changer la hauteur du dôme ou de la Dissimulation.

## 7. Critères de validation

1. Aux 4 niveaux, chaque formation agit jusqu'au dernier bloc prévu et pas au-dessus.
2. Une formation Intermédiaire au sous-sol agit au rez-de-chaussée et au premier étage, à travers les plafonds.
3. Les murs de la Prison se voient et retiennent sur toute la hauteur.
4. Les temps de calcul sont mesurés à la taille et à la hauteur maximales, avec cultures, fours et coffres à chaque étage.
5. Un ancien monde se charge sans erreur. Tous les tests existants passent.
