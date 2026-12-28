# Terres de cultivation

Cinq biomes du monde ordinaire, chacun avec son ciel, son sol, ses plantes et son Qi.

| Terre | Où elle naît | Qi | Ce qu'on y trouve | Sectes (`sect_home/…`) |
|---|---|---|---|---|
| Monts des Pruniers (`plum_mountains`) | montagnes tempérées | pur, × 1,5 | chaîne de montagnes aux sommets enneigés, falaises, cascades, pruniers millénaires géants, bassins, Pêchers d'Immortalité, théiers, ginseng | mont_hua, wudang, taoistes |
| Mer de Bambous (`bamboo_sea`) | terres chaudes et humides, loin de la mer | pur, × 1,5 | collines en vagues, pitons de roche ronds, bambous géants (jusqu'à 46 blocs), bassins, sentiers, rayons de soleil, Bambou de Jade, théiers, herbes à poison, Mille-pattes d'Azur | peng, tang |
| Pics Célestes (`celestial_peaks`) | montagnes fraîches | dense, × 2,5 | forêt de piliers de roche enracinés dans la vallée, cascades, îles flottantes, grands pins, fruit du tonnerre, fleur de glace | namgung, shaolin |
| Vallée de Braise (`ember_valley`) | terres chaudes et sèches | ordinaire | canyon à deux étages, buttes, roche en larges bandes, érables géants, sources chaudes en terrasses, gingembre, datura | yang, dongying |
| Landes Démoniaques (`demonic_wastes`) | une partie des forêts noires | corrompu, × 3, + 1 de toxicité à chaque gain | crocs de roche, crevasses de lave, squelettes colossaux, arbres morts géants, herbes à poison, beaucoup de monstres | demon_celeste |

## Où elles sont

`worldgen/land/Lands` : le jeu range ses biomes dans une table de climats (température, humidité, érosion…). Chaque terre prend la
place de quelques biomes dans une case de cette table. `OverworldBiomesMixin` branche cela, car aucun pack de données ne peut
compléter cette table. Rien ne disparaît : chaque biome d'origine garde ses autres cases.

Part mesurée sur trois mondes (`LandGameTests`), océans compris : Monts des Pruniers 6,4 %, Pics Célestes 3,9 %, Mer de Bambous 3,1 %, les deux autres 1,1 %.
Les montagnes ont besoin de place : plus petites, elles n'étaient que des buttes isolées. Le test échoue sous 0,3 %, et au-dessus de 8 %.
Un autre test vérifie que chaque biome du jeu existe encore quelque part.

Un monde déjà commencé ne change pas là où il est déjà créé ; les nouvelles régions reçoivent les terres.

## Le relief de quatre terres

`tools/mountains.py` écrit les fonctions de densité : ce n'est pas un décor posé après coup, c'est le terrain lui-même. Il remplace
`minecraft:overworld/offset` (la hauteur) et `minecraft:overworld/jaggedness` (les pics dentelés, coupés chez nous). `land/…_place`
vaut 1 au cœur de chaque terre et 0 à son bord : ailleurs, la hauteur reste celle du jeu.

- `land/plum_range` : rivières et collines, puis une chaîne de crêtes larges dont les sommets montent et descendent (jusque vers y = 245).
- `land/celestial_pillars` : vallée, puis piliers aux parois raides.
- `land/bamboo_waves` : collines en vagues, et quelques pitons ronds.
- `land/ember_canyon` : rivière, fond large, deux parois avec une corniche entre elles, buttes au sommet plat.
- Une crête de quelques blocs de large devient une rangée de piquets : garder les courbes larges.
- **Conflit possible** avec un autre mod ou pack de données qui remplace ces deux mêmes fonctions (Terralith, par exemple) : un seul des deux gagne.

`GroundFeature` habille ces pentes selon des règles de constructeurs : roche sombre au pied et dans les creux, claire en haut et sur les
crêtes ; éboulis entre l'herbe et la falaise ; mousse par taches ; neige épaisse en altitude ; berges de gravier. Les arbres poussent
en bosquets séparés de clairières.

## Le Qi

`GainQi.duLieu` prend le plus fort des tags `ctdmod:pure_qi`, `ctdmod:dense_qi`, `ctdmod:corrupted_qi`. La toxicité de la méditation
diminue de 5 par minute, et les Landes en ajoutent 15 : on y gagne donc environ 10 par minute.

## Pour les sectes

Les tags `ctdmod:sect_home/<secte>` disent où chaque secte peut s'installer. **Rien ne les lit encore** : la génération des sectes
n'est pas touchée. Il suffit d'y demander `biome.is(...)`.

## Données et images

`tools/lands.py` écrit les biomes, les plantes, les tags, le butin et les images. Dans une étape, les plantes de tous les biomes
doivent se suivre dans un même ordre, sinon le jeu refuse de démarrer : celles du jeu d'abord, puis les nôtres dans l'ordre de `OURS`.

- `GroundFeature` : le sol, avec au choix des terrasses, une gorge, des strates et des sentiers. `LandNoise` trace gorges et sentiers d'un chunk à l'autre.
- `GiantTreeFeature`, `GiantBambooFeature`, `SpringTerracesFeature`, `FangsFeature`, `SkeletonFeature` : les grandes pièces, à 15 blocs au plus de leur centre.
- `Footing` : le vrai sol, quoi qu'il porte déjà. Toute grande pièce s'y pose, jamais sur une autre. Une crevasse ne creuse pas sous ce qu'un chunk voisin a déjà posé.
- `CrookedTreeFeature` : pins tordus, arbres morts, ossements.
- `StonePillarsFeature` : les piliers rouges de la Vallée de Braise, dont les racines descendent jusqu'au sol.
- `CliffFeature` : sur les falaises des deux montagnes, lianes, arbres penchés au bord et cascades.
- `FloatingRockFeature` : île de 2 à 5 lobes, entre y = 175 et 278, chacun avec sa hauteur et ses racines ; lianes, pins, parfois une source.
- `client/land/ValleyMist` : nappes de brume, d'une couleur par terre, qui s'effacent à moins de 7 blocs du joueur.
- `client/land/LightShaft` : rayons de soleil sous les bambous, le jour et sans pluie.
- `HotSpringFeature` : bassin simple, chaud ou à nénuphars. La Pierre de Source Chaude fume sous l'eau et soigne qui s'y baigne.
- `GiantBambooBlock` : textures connectées. Chaque bloc sait quels côtés continuent dans son voisin (`north`, `east`, `south`, `west`) et s'il porte un anneau (`joint`). Deux tiges générées côte à côte restent séparées ; posés à la main, les blocs se raccordent toujours.
- `client/land/BambooColors` : couleur des bambous d'un bosquet à l'autre, des vieux (bleutés) aux jeunes (dorés). `LandNoise.grove` règle aussi leur hauteur.
- Feuillages et Pierre de Source Chaude : quatre textures tirées au hasard et tournées, pour qu'aucun motif ne se répète.
