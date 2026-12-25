# Specs : la zone dépasse les drapeaux

Statut : validé le 25 décembre 2026.

## 1. Objectif

Aujourd'hui, la zone s'arrête aux drapeaux (ou aux runes des coins). On ne peut donc pas construire un mur autour d'eux :
il serait dehors. La zone ira maintenant **3 blocs plus loin que les drapeaux**, pour **toutes les formations**.

## 2. Règle

- 3 blocs de plus de chaque côté, à tous les niveaux, avec des drapeaux comme avec des runes.
- **Zone carrée :** 3 blocs après la ligne des drapeaux. Entre drapeau et mur, il reste donc 2 blocs pour passer.
- **Zone ronde :** le cercle passait par les quatre coins. Il passe maintenant 3 blocs plus loin.
- La hauteur ne change pas. Les drapeaux, le cœur et les runes se posent aux mêmes endroits qu'avant, et leur distance
  maximale au cœur ne change pas.
- La consommation ne change pas.

| Drapeaux à | Largeur carrée avant | Largeur carrée après | Largeur ronde avant | Largeur ronde après |
|---|---|---|---|---|
| 5 blocs du cœur | 11 | 17 | 15 | 21 |
| 9 blocs | 19 | 25 | 27 | 33 |
| 16 blocs | 33 | 39 | 47 | 53 |
| 24 blocs | 49 | 55 | 69 | 75 |

## 3. Ce que ça change

| Formation | Effet |
|---|---|
| Toutes | Leur effet (soin, dégâts, Qi, protection…) agit jusqu'à la nouvelle limite |
| Bouclier Céleste | Le dôme recule de 3 blocs, les drapeaux sont donc à l'abri dedans |
| Dissimulation | Un mur jusqu'à 3 blocs après les drapeaux est caché, avec le bâtiment |
| Prison, Labyrinthe | Les parois reculent de 3 blocs |
| Mur Fantôme | On peut poser des blocs fantômes jusqu'à 3 blocs après les drapeaux |
| Téléportation | La faille garde sa taille et sa place, seule la zone autour grandit |

## 4. Ce qu'on voit

- Le grand cercle garde son dessin et passe toujours par les drapeaux ou les runes.
- **Une ligne fine de lumière**, de la couleur de la formation, marque la vraie limite 3 blocs plus loin. Elle est cachée
  avec le cercle, pour les mêmes personnes.
- La lumière qui monte du bord, le dôme et les parois passent à cette nouvelle limite.
- L'hologramme des drapeaux à poser montre aussi cette limite, pour savoir où construire.
- L'écran, l'infobulle et le livre donnent la nouvelle largeur.

## 5. Cas limites

| Cas | Résultat |
|---|---|
| Formations déjà posées | Elles s'agrandissent toutes seules, sans rien reposer |
| Deux formations voisines | Elles peuvent maintenant se chevaucher. Mêmes règles que pour un chevauchement actuel |
| Formation proche d'une autre personne | Sa zone peut déborder de 3 blocs chez elle |
| Prisonnier enfermé avant la mise à jour | Il garde les parois d'avant jusqu'à sa sortie |

## 6. Découpage

| Fichier | Rôle |
|---|---|
| `Formation` | Nouveau réglage `zone_margin`, 3 par défaut, modifiable pour chaque formation dans son JSON |
| `FormationShape`, `Zone`, `ZoneForm` | La limite compte la marge ; les coins ne changent pas |
| `DomeShape`, `FormationIndex`, `Confinement`, `HiddenZone` | Suivent la limite au lieu de la distance des drapeaux |
| `FormationAnimation`, `FormationDisplay`, cercles | Ligne de limite et lumière du bord |
| Livre, écran, infobulle | Nouvelles largeurs |

## 7. Hors périmètre

- Agrandir en hauteur.
- Un réglage de la marge par le joueur.

## 8. Critères de validation

1. Pour chaque formation, un bloc ou un joueur à 3 blocs après les drapeaux est dans la zone, à 4 blocs il est dehors
   (zone carrée). Pour une zone ronde, la mesure se fait dans la diagonale des drapeaux.
2. Un mur construit à cette distance est entièrement caché par la Dissimulation.
3. La ligne de limite, le dôme et les parois tombent exactement sur la limite, vérifié en images.
4. Une formation sauvegardée avant la mise à jour s'agrandit au chargement.
5. Le temps de calcul de la Dissimulation est mesuré à la plus grande taille. Les tests existants passent.
