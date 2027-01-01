# Secte du Sang (v2)

Un canyon courbe de 700 × 500, blessure laissée par une faux géante. Au milieu de la rivière, un arbre pâle serre un vrai cœur : c'est le palais du chef. Un ancêtre géant y plante sa faux.

    py -3.12 sang.py [dossier]     -> datapack « sang_v2 »
    /function sang_v2:poser        -> le milieu du plan arrive sous toi, l'entrée est à l'ouest

| Fichier | Contenu |
|---|---|
| `relief.py` | canyon, rivière, placement des quartiers (`Q`), chemins tracés tout seuls, ponts |
| `batis.py` | maisons, meubles par thème (`THEME`), places |
| `arbre.py` | racines, escalier du tronc, ponts-artères, cœur, couronne, passage de l'arène |
| `crane.py`, `porte.py` | crâne de démon en champs de distance ; la porte, sa gueule et ses crocs |
| `prison.py` | puits de cachots sur deux étages sous une cage thoracique |
| `lieux.py` | embarcadère, côtes, sutures, entraînement, bassins, autel, cimetière, arène, formations |
| `ancetre.py` | squelette géant, faux qui entaille le cœur, plaie |
| `artere.py` | artère tranchée qui se vide dans le bassin |
| `vivant.py` | ce qui bouge, et la lumière sous la couronne |
| `nature.py` | veines sur les murs, arbres, herbe, lampes |
| `fin.py` | lumière, contrôles, biome, barques, paquet |

- **Eau et herbe rouges :** biome `ctdmod:blood_valley`, dans le mod. Dans un datapack, il ferait apparaître l'écran « paramètres expérimentaux ».
- **Formations à drapeaux :** elles demandent le niveau avancé (2 700 XP) ; en dessous, il faut des runes.
- **Sacrifice de Sang :** ne nourrit que son propriétaire. Sous l'autel, il s'éteint donc de lui-même au bout de quelques secondes : cœur et drapeaux sont en place, éteints.
- **Monde « Builds des sectes » :** posée en 6000 -60 0 (régions r.11.0 et r.12.0).
- **Mouvement :** le bloc `ctdmod:living_build` porte des morceaux (`beat` gonfle autour d'un point, `wave` gonfle un tronçon de tube, `sway` balance) et des gouttes. Leurs cases sont vides dans le monde, donc sans collision. Il est dessiné par `LivingBuildRenderer` à l'étape du monde, pas comme un bloc ordinaire : le jeu ne prépare jamais une zone enfermée dans la roche. Coût mesuré : environ 0,5 ms par image.
- **Sous une grande couronne, il fait nuit noire :** une trame de blocs `light` éclaire le cœur.
- **Reposer :** partir de `run/backups/Builds des sectes avant sang v1`, jamais du monde où elle est déjà posée.
