# Agriculture spirituelle

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.herb`, nombres dans `HerbSettings`, tests dans `HerbGameTests`.

## Les herbes
| Herbe | Il lui faut | Sert à |
|---|---|---|
| Ginseng, Gingembre Millénaire | de la lumière | pilules |
| Herbe de Rosée Spirituelle | de l'eau à 4 blocs ou moins | pilules |
| Champignon de l'Ombre | l'obscurité | pilules |
| Fruit de l'Essence de Foudre | le ciel ouvert (5 fois plus vite sous l'orage) | Constitution de l'Éclair |
| Gingembre de Sang Primordial | un sol du Nether | Corps Indestructible |
| Fleur d'Âme de Glace | la neige ou la glace | Cœur Pur |

- Sols de chacune : tags de blocs `herb_soil/<nom>`.
- Stades : Pousse, Jeune (100 ans), Mature (500), Ancestrale (1000). **Le jeu n'affiche jamais les années**, seulement le stade.
- La poudre d'os n'agit pas. La formation Printemps Éternel accélère la pousse.
- Une herbe commune rend parfois deux graines, une rare une seule.

## Cueillir et garder
- Sécateur de Jade : l'herbe reste pure. Tout autre outil la souille : pilules deux fois plus faibles, et plus de constitution.
- Cueillie, elle perd un siècle par jour, jusqu'à 100 ans. La perte est comptée par date : rien ne tourne dans les coffres.
- Boîte en Bois de Santal : 64 herbes, qui n'y vieillissent plus.

## Recettes
Ingrédient `{"type": "ctdmod:aged_herb", "herb": "ctdmod:ginseng", "min_years": 500}`.

## Constitutions
Une herbe rare, Ancestrale et pure, se mange : le don est définitif, survit à la mort, et les trois se cumulent.
La page de cultivation les montre. La foudre des Tribulations blesse toujours.

## Blé de Jade
Du blé qui mûrit dans un Printemps Éternel a 5 % de chances de devenir du jade.

## Plantes sauvages
Réglages dans `worldgen/*/wild_<nom>.json`, biomes dans les tags `wild_<nom>`. Comptées dans un monde généré
(graine 7) après réglage :
- Rosée : 42 plantes pour 216 chunks de ses biomes ;
- Fruit de Foudre : 3 pour 69 ;
- Fleur d'Âme de Glace : 1 pour 35.
