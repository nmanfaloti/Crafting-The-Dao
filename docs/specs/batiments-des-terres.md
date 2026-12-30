# Bâtiments des terres de cultivation

Onze bâtiments, hors sectes. Le joueur les découvre : aucun guide ne les annonce.

| Terre | Bâtiment | Où il se pose |
|---|---|---|
| Monts des Pruniers | `tea_pavilion` : pavillon de thé à deux toits | bord de falaise, la moitié au-dessus du vide |
| | `hill_stairway` : portique, escalier, sanctuaire | pente qui monte de 13 à 28 blocs |
| Mer de Bambous | `herbalist_hut` : cabane d'herboriste sur pilotis | terrain plat |
| | `rope_bridge` : pont suspendu en bambou | creux d'au moins 9 blocs |
| Pics Célestes | `meditation_platform` : disque du Taiji | sommet de pilier |
| | `sky_temple` : temple en ruine | dans le ciel, avec sa propre île |
| | `chain_bridge` : pont de chaînes, planches manquantes | vide d'au moins 18 blocs |
| Vallée de Braise | `hot_spring_inn` : auberge et bassin chaud | terrain plat |
| | `old_forge` : forge abandonnée | terrain plat |
| Landes Démoniaques | `blood_altar` : autel de sang | terrain plat |
| | `battlefield` : épées géantes, bannières, ossements | dispersé, chaque pièce sur son propre sol |

## Comment c'est fait

- `tools/builds.py` dessine les bâtiments et écrit les modèles (`structure/land/*.nbt`), les règles de placement et le butin. On peut aussi
  poser un modèle en jeu (`/place template ctdmod:land/tea_pavilion`), le retoucher et le réenregistrer avec un bloc de structure ;
  dans ce cas, ne plus relancer l'outil pour lui, il écraserait la retouche.
- `worldgen/landmark/Terrain` cherche le site : lecture rapide de la hauteur théorique, puis mesure réelle de ce qui est retenu.
- `LandmarkPiece` pose un modèle et prolonge ses poteaux et ses murs jusqu'au sol. `BridgePiece` et `StairwayPiece` sont calculés, car leur longueur dépend du terrain.
- `ctdmod:away_from_buildings` : rien ne pousse sur un bâtiment ni à moins de 5 blocs ; 16 blocs pour les grandes pièces (crocs, squelettes, arbres géants), que le bâtiment couperait en deux.
- Fréquence : `worldgen/structure_set/<terre>`, un essai tous les 13 chunks environ, un seul bâtiment par essai.
- `/locate structure ctdmod:<nom>` donne le chunk de départ : le bâtiment peut être jusqu'à 56 blocs plus loin.

`LandmarkGameTests` vérifie que chacun trouve un site dans un vrai monde, au moins une fois sur cinq.

## Coût

Chercher un site se fait sur un seul fil, et tout le monde attend. Mesurer une hauteur réelle prend environ 2 ms, lire la hauteur théorique presque rien :
filtrer d'abord avec `rough`, mesurer le moins possible, et ne rien chercher hors de sa terre (`Terrain.isHome`).
Mesuré le 28-12-2026, en moyenne dans les cinq terres : 25,7 ms par chunk sans les terres, 44,0 avec, 30,5 après ces filtres.
