# Transitions vers le monde des chefs

Validé en QCM le 01/01/2027.

## Objectif
Chaque secte a sa propre transition : une idée à elle, un dessin à elle. Changer la couleur ne suffit pas.

## Comportement attendu
| Secte | Arrivée | Pendant le chargement | Départ |
|---|---|---|---|
| Mont Hua, Wudang, Démon Céleste | inchangés (pétales, encre, éclipse) | | |
| Peng | trois griffes déchirent l'écran une par une, il tombe en lambeaux | le soleil couchant | trois griffes déchirent le couchant |
| Shaolin | des bandes de sutras dorés tournent autour de toi, de plus en plus serrées | le caractère 佛 dans un anneau de lumière | poussière d'or (la cloche a été refusée) |
| Yang | un étendard rouge déchiré balaie l'écran | le tissu ondule, lance d'or brodée | il s'envole |
| Tang | une brume violette et verte monte, la vue se tord | la brume tourne | elle se dissipe par trous |
| Taoïstes | un talisman géant se colle à l'écran | ses signes rouges brillent | il brûle depuis les bords |
| Namgung | une tempête d'azur se referme, un dragon en 3D en sort en ondulant | sa tête face au joueur, éclairs | il vire devant le joueur et s'envole, l'œil de la tempête s'ouvre (refusés : l'épée, les anneaux d'écailles) |
| Dongying | silence, les couleurs partent, un trait de lame, les deux moitiés glissent | nuit de pleine lune, herbes au vent | un second trait tranche la lune (la vague d'estampe a été refusée) |

- Écran entièrement couvert quand `Cover` vaut 1, sans saut entre l'arrivée, l'attente et le départ.
- Aucune barre ni aucun texte par-dessus la transition (demandé le 01/01/2027).
- Durées inchangées. Tous les formats d'écran, du carré à l'ultra-large.

## Découpage
- `client/boss/PetalVeil.java` : le déroulement et l'affichage.
- `client/boss/VeilLook.java` : quel dessin et quels sons pour quel monde.
- `client/boss/DragonVeil.java` : le dragon des Namgung (modèle `Spirit`, matière `AZURE`). L'épée qui fend les nuages a été refusée deux fois.
- `shaders/core/veil_<idée>.fsh` : un dessin par fichier ; `shaders/include/veil.glsl` : ce qu'ils partagent.
- `client/vfx/SceneCopy.java` : l'image du jeu, que le dessin peut déformer.

## Extensibilité
Une nouvelle transition = un shader et une ligne dans `VeilLook.ALL`.

## Hors périmètre
Les mondes eux-mêmes, le gel au premier chargement d'un monde.

## Critères de validation
Chaque transition se reconnaît sans explication ; rien du chargement ne se voit ; aucune erreur de shader.
