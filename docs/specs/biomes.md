# Terres de cultivation

Cinq biomes du monde ordinaire, chacun avec son ciel, son sol, ses plantes et son Qi.

| Terre | Où elle naît | Qi | Ce qu'on y trouve | Sectes (`sect_home/…`) |
|---|---|---|---|---|
| Monts des Pruniers (`plum_mountains`) | hauteurs tempérées et sèches | pur, × 1,5 | cerisiers, Pêchers d'Immortalité, théiers, ginseng | mont_hua, wudang, taoistes |
| Mer de Bambous (`bamboo_sea`) | forêts chaudes, la moitié la plus chaude | pur, × 1,5 | Bambou de Jade, théiers, herbes à poison, Mille-pattes d'Azur | peng, tang |
| Pics Célestes (`celestial_peaks`) | sommets et pentes tempérés | dense, × 2,5 | piliers de roche géants, cascades, îles flottantes, grands pins, fruit du tonnerre, fleur de glace | namgung, shaolin |
| Vallée de Braise (`ember_valley`) | savanes les plus sèches | ordinaire | érables rouges et dorés, sources chaudes, gingembre, datura | yang, dongying |
| Landes Démoniaques (`demonic_wastes`) | une partie des forêts noires | corrompu, × 3, + 1 de toxicité à chaque gain | arbres morts, ossements, herbes à poison, beaucoup de monstres | demon_celeste |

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

- `GroundFeature` remplace l'herbe et la terre par le sol de la terre.
- `CrookedTreeFeature` : pins tordus, arbres morts, ossements.
- `StonePillarsFeature` : groupes de 1 à 4 piliers, hauts de 38 à 79 blocs, avec corniches, pins, lianes et parfois une cascade.
- `FloatingRockFeature` : île de 1 à 4 lobes, chacun avec sa hauteur et ses racines ; lianes, pins, parfois une source.
- `client/land/ValleyMist` : nappes de brume dans les creux des Pics Célestes, qui s'effacent à moins de 7 blocs du joueur.
- `HotSpringFeature`. La Pierre de Source Chaude fume sous l'eau et soigne qui s'y baigne.
