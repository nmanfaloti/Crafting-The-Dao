# Transitions vers le monde des chefs

Validé en QCM le 01/01/2027.

## Objectif
Chaque secte a sa propre transition : une idée à elle, un dessin à elle. Changer la couleur ne suffit pas.

## Comportement attendu
| Secte | Arrivée | Pendant le chargement | Départ |
|---|---|---|---|
| Mont Hua, Wudang, Démon Céleste | inchangés (pétales, encre, éclipse) | | |
| Peng | trois griffes déchirent l'écran une par une, il tombe en lambeaux | le soleil couchant | trois griffes déchirent le couchant |
| Shaolin | une cloche de bronze tombe, la nuit se fait | elle sonne, des ondes dorées | elle se fissure et se brise en lumière |
| Yang | un étendard rouge déchiré balaie l'écran | le tissu ondule, lance d'or brodée | il s'envole |
| Tang | une brume violette et verte monte, la vue se tord | la brume tourne | elle se dissipe par trous |
| Taoïstes | un talisman géant se colle à l'écran | ses signes rouges brillent | il brûle depuis les bords |
| Namgung | les nuages se ferment, une épée géante tombe | l'épée dans les nuages | l'écran s'ouvre en deux le long de la lame |
| Dongying | une vague d'estampe se dresse et s'abat | sous l'eau, la lune au-dessus | l'eau descend |

- Écran entièrement couvert quand `Cover` vaut 1, sans saut entre l'arrivée, l'attente et le départ.
- Durées inchangées. Tous les formats d'écran, du carré à l'ultra-large.

## Découpage
- `client/boss/PetalVeil.java` : le déroulement et l'affichage.
- `client/boss/VeilLook.java` : quel dessin et quels sons pour quel monde.
- `client/boss/SkySwordVeil.java` : l'épée géante des Namgung, le vrai modèle 3D de leurs attaques (l'épée peinte par le shader a été refusée).
- `shaders/core/veil_<idée>.fsh` : un dessin par fichier ; `shaders/include/veil.glsl` : ce qu'ils partagent.
- `client/vfx/SceneCopy.java` : l'image du jeu, que le dessin peut déformer.

## Extensibilité
Une nouvelle transition = un shader et une ligne dans `VeilLook.ALL`.

## Hors périmètre
Les mondes eux-mêmes, le gel au premier chargement d'un monde.

## Critères de validation
Chaque transition se reconnaît sans explication ; rien du chargement ne se voit ; aucune erreur de shader.
