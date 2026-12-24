# Spec : Chaudrons d'alchimie par rang

Statut : validée le 2026-12-23.

## Objectif
Quatre chaudrons, Argile, Bronze, Jade et Dragon (rangs 1 à 4), qui limitent le rang des pilules qu'on peut raffiner et donnent chacun un bonus. L'Argile est un seul bloc ; les trois autres sont des structures de plusieurs blocs, de plus en plus grandes et coûteuses, construites sur une source de feu.

## Comportement attendu

### Règles communes
- On peut raffiner une recette si son rang ne dépasse **ni celui du chaudron, ni celui de la flamme**. Sinon, l'infobulle et le message indiquent ce qui bloque.
- La zone verte du mini-jeu est élargie par le bonus du chaudron : Jade +10 %, Dragon +20 %.
- Le reste ne change pas : inventaire, hoppers et tuyaux, aspiration des items lâchés, mini-jeu, grades.

| Chaudron | Rang max | Forme | Bonus | À l'explosion |
|---|---|---|---|---|
| **Argile** (le chaudron actuel, renommé ; même identifiant) | 1 | 1 bloc sur le feu | — | **Se brise** : le contenu tombe au sol |
| **Bronze** | 2 | 3×2×3 | — | **Perd 1 point de solidité** sur 5. À 0, il se brise |
| **Jade** | 3 | 3×3×3 | Zone verte +10 % | Perd 1 point de solidité sur 10 |
| **Dragon** | 4 | 5×4×5 | Zone verte +20 % | Aucun dégât |

### Structures
- **Bronze** : en bas, la flamme au centre et 4 pieds de bronze aux coins. Au-dessus, le cœur du chaudron de bronze au centre.
- **Jade** : la même base, plus 4 parois de jade autour du cœur et un couvercle de jade au sommet.
- **Dragon** : une base 5×5 en or, 4 piliers dragon aux coins (2 de haut), le cœur et ses parois, et un couvercle.

Matériaux provisoires (vanilla, à remplacer plus tard par les matériaux du mod) :
- Bronze : cuivre + lingots d'or ;
- Jade : blocs d'émeraude + prismarine ;
- Dragon : blocs d'or, têtes de dragon pour les piliers.

### Assemblage
- Tant qu'une structure est incomplète, chaque bloc s'affiche normalement et on ne peut **rien raffiner**. Avec le lorgnon, l'infobulle indique le prochain bloc manquant et sa position.
- Une fois complète, la structure **se forme** (pour l'instant automatiquement) : les blocs qui la composent deviennent invisibles et un grand modèle Blender s'affiche à la place.
- Casser n'importe quel bloc de la structure la **défait** : les blocs restants réapparaissent, le contenu reste dans le cœur.
- La solidité est gardée dans le cœur, et conservée si on casse puis repose le cœur.

### Infobulle (lorgnon)
- Titre : le nom du chaudron.
- État : « Rang max : 2 », « Solidité : 4/5 ».
- Problèmes : « Structure incomplète », « Recette de rang 3 : chaudron trop faible ».
- Prochaine étape : le bloc manquant et sa position.
- Accroupi : le bonus de zone verte.

### Cas limites
- Une structure défaite pendant un raffinage arrête le mini-jeu sans rien perdre.
- Un seul cœur peut utiliser un bloc donné : deux structures ne partagent pas de pieds.
- Seuls les blocs du motif sont vérifiés ; le reste autour est libre.

## Découpage

| Élément | Rôle |
|---|---|
| `multiblock/MultiblockPattern` | Système générique (réutilisable pour la forge, les formations) : motif en couches de caractères + correspondance caractère → bloc ou tag ; vérifie une position et liste les blocs manquants. Motifs en JSON de datapack (`data/<ns>/ctdmod/multiblock/`). |
| `multiblock/MultiblockState` | Suivi formé / défait d'une structure, composant du cœur. |
| `alchemy/CauldronTier` | Caractéristiques d'un chaudron : rang max, bonus de zone verte, solidité max, réaction à l'explosion, motif de structure (ou aucun). |
| `alchemy/ExplosionReaction` | Registre des réactions à l'explosion : se briser, perdre de la solidité, ne rien subir. |
| Blocs | 3 cœurs (Bronze, Jade, Dragon) et les pièces de structure ; les pièces ont un état « formé » qui les rend invisibles. |
| `AlchemyCauldronEntity` | Prend un `CauldronTier` ; vérifie structure, rang et solidité ; applique la réaction à l'explosion. |
| `RefiningGame` | Reçoit le bonus de zone verte. |
| `AlchemyCauldronInsight` | Nouvelles lignes : rang max, solidité, structure, bonus. |
| Rendu | Grand modèle du chaudron formé, dessiné par le renderer du cœur. |
| Données | Motifs JSON, recettes, modèles et textures Blender, traductions en/fr. |

## Extensibilité
- Nouveau chaudron : un `CauldronTier`, un motif JSON et des modèles, sans toucher à la logique.
- Nouvelle réaction à l'explosion : une entrée de registre.
- Le système multibloc servira tel quel à la forge, aux formations, etc.
- **Déclenchement de l'assemblage** (prévu, pas codé) : aujourd'hui la structure se forme dès qu'elle est complète. Le déclenchement est un point d'extension, pour pouvoir plus tard exiger un clic droit avec un item (ex. marteau de forge).
- **Réparation** (prévue, pas codée) : la solidité passe par un point d'entrée unique de réparation, pour pouvoir ajouter plusieurs moyens : marteau + matériaux, ou Qi + flamme pour faire fondre et réparer directement.

## Hors périmètre
- Le lien d'âme du chaudron du Dragon.
- L'aperçu fantôme des blocs à poser.
- Les moyens de réparation et l'assemblage au marteau (seulement prévus).
- Les pilules, les étapes Fusion et Ouverture, le niveau d'alchimiste, la Boue Toxique.
- Les vrais matériaux du mod (bronze, jade).

## Critères de validation
- Gametests sur serveur dédié : formation et défaite de chaque structure ; liste des blocs manquants ; raffinage refusé si structure incomplète ou rang trop haut ; zone verte élargie pour Jade et Dragon ; explosion (Argile se brise, Bronze perd 1 point, Dragon rien) ; compatibilité de l'identifiant du chaudron d'Argile.
- En jeu, dans le monde `ctd-test` : construction de chaque structure, modèles formés, infobulles.

## Avenant du 2026-12-23 : modèles, collision et couvercle (validé)

- **Modèles** refaits d'après les références (pot haut et bombé sur des pieds courts, col étroit, couvercle conique à fleuron, anses en dragons) : Bronze sombre gravé de nuages, Jade cerclé d'or, Dragon en laque rouge et or. Le feu reste juste sous le cœur.
- **Bronze** : ajout d'un « Couvercle de bronze » au-dessus du cœur (3×3×3, 5 pièces). Le couvercle du modèle est plus petit qu'un bloc.
- **Dragon** : les piliers et couronnes sont retirés (ils ne font pas partie du chaudron). Structure 5×3×5 : socle 5×5 autour du feu, cœur + 4 parois, couvercle.
- **Collision** : une fois formé, chaque bloc (cœur compris) prend comme collision et contour la partie des boîtes du corps du chaudron qui tombe dans son volume. Les boîtes sont exportées depuis Blender dans le JSON du rang (`collision`). Le couvercle n'a pas de collision (il bouge). Les parties du modèle hors des blocs du motif (anses) n'ont pas de collision.
- **Couvercle** : modèle séparé du corps. Au repos il est posé sur le côté (on voit les ingrédients au fond du pot, la panse est creuse) ; pendant le raffinage il est fermé. Deux positions pour l'instant ; l'animation de l'une à l'autre viendra plus tard.
