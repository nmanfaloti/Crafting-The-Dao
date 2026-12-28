# Poisons et insectes

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.insect`, nombres dans `InsectSettings`, tests dans `InsectGameTests`.

## Herbes vénéneuses
| Herbe | Il lui faut | Sauvage dans |
|---|---|---|
| Herbe Brise-Cœur | de la lumière | jungles, marais, grottes luxuriantes |
| Aconit Noir | l'obscurité | forêts sombres, taïgas |
| Datura de Lune | la nuit, à ciel ouvert | plaines, savanes, déserts |

Marcher dedans ou les cueillir empoisonne 5 s, sauf avec un Sécateur de Jade en main. Tag d'objets : `poison_herbs`.

## Insectes
| Insecte | Biomes (la nuit ou sous terre) | Son venin |
|---|---|---|
| Mille-pattes d'Azur | jungles, forêts, marais | 10, 18 ou 28 % de chances de figer 1 s |
| Scorpion Noir | déserts, badlands, savanes | Poison I, II ou III, 4 à 6 s |
| Ver à Soie de Glace (paisible) | neiges | lenteur et gel, 2 à 4 s |

Trois âges, comme les herbes : Jeune, Mature (14 % des sauvages), Ancestral (1 %). Taille, vie et morsure suivent l'âge.
Biomes : tags `has_<nom>` ; fréquence : `neoforge/biome_modifier/<nom>.json`.

## Élevage
1. Jarre à Insectes vide, clic droit sur l'insecte. La jarre se pose, se casse et se reprend avec lui.
2. Un repas : Boue Toxique (1 point) ou herbe vénéneuse (1 jeune, 3 mature, 8 ancestrale). Mature à 8 points, Ancestral à 32.
3. Cinq minutes plus tard (comptées par date, même chunk déchargé), une fiole en verre recueille une dose de venin.

Accroupi et main vide : l'insecte est relâché, et ne disparaît plus.

## Venin
Clic droit de la fiole sur une arme, dans l'inventaire ou dans l'autre main : 20 coups. Toutes les armes des styles, sauf l'arc.
Le Cœur Pur et la Pilule des Cent Venins protègent de tout venin.
