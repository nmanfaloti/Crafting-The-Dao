# Terres de cultivation

Cinq biomes du monde ordinaire, chacun avec son ciel, son sol, ses plantes et son Qi.

| Terre | Où elle naît | Qi | Ce qu'on y trouve | Sectes (`sect_home/…`) |
|---|---|---|---|---|
| Monts des Pruniers (`plum_mountains`) | hauteurs tempérées et sèches | pur, × 1,5 | pruniers millénaires géants, rochers, terrasses, bassins, Pêchers d'Immortalité, théiers, ginseng | mont_hua, wudang, taoistes |
| Mer de Bambous (`bamboo_sea`) | forêts chaudes, la moitié la plus chaude | pur, × 1,5 | bambous géants (jusqu'à 41 blocs), sentiers, rayons de soleil, Bambou de Jade, théiers, herbes à poison, Mille-pattes d'Azur | peng, tang |
| Pics Célestes (`celestial_peaks`) | sommets et pentes tempérés | dense, × 2,5 | piliers de roche géants, cascades, îles flottantes, grands pins, fruit du tonnerre, fleur de glace | namgung, shaolin |
| Vallée de Braise (`ember_valley`) | savanes les plus sèches | ordinaire | canyon et piliers à strates, érables géants, sources chaudes en terrasses, gingembre, datura | yang, dongying |
| Landes Démoniaques (`demonic_wastes`) | une partie des forêts noires | corrompu, × 3, + 1 de toxicité à chaque gain | crocs de roche, crevasses de lave, squelettes colossaux, arbres morts géants, herbes à poison, beaucoup de monstres | demon_celeste |

## Où elles sont

`worldgen/land/Lands` : le jeu range ses biomes dans une table de climats (température, humidité, érosion…). Chaque terre prend la
place de quelques biomes dans une case de cette table. `OverworldBiomesMixin` branche cela, car aucun pack de données ne peut
compléter cette table. Rien ne disparaît : chaque biome d'origine garde ses autres cases.

Part mesurée sur trois mondes (`LandGameTests`), océans compris : de 0,5 % à 1,2 % chacune. Le test échoue hors de 0,3 % à 2 %.

Un monde déjà commencé ne change pas là où il est déjà créé ; les nouvelles régions reçoivent les terres.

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
- `CrookedTreeFeature` : pins tordus, arbres morts, ossements.
- `StonePillarsFeature` : groupes de 1 à 4 piliers, hauts de 38 à 79 blocs, avec corniches, pins, lianes et parfois une cascade.
- `FloatingRockFeature` : île de 1 à 4 lobes, chacun avec sa hauteur et ses racines ; lianes, pins, parfois une source.
- `client/land/ValleyMist` : nappes de brume, d'une couleur par terre, qui s'effacent à moins de 7 blocs du joueur.
- `client/land/LightShaft` : rayons de soleil sous les bambous, le jour et sans pluie.
- `HotSpringFeature` : bassin simple, chaud ou à nénuphars. La Pierre de Source Chaude fume sous l'eau et soigne qui s'y baigne.
- `GiantBambooBlock` : textures connectées. Chaque bloc sait quels côtés continuent dans son voisin (`north`, `east`, `south`, `west`) et s'il porte un anneau (`joint`). Deux tiges générées côte à côte restent séparées ; posés à la main, les blocs se raccordent toujours.
- Feuillages et Pierre de Source Chaude : quatre textures tirées au hasard et tournées, pour qu'aucun motif ne se répète.
