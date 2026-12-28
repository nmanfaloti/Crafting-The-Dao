# Jardin vivant

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.garden`, nombres dans `GardenSettings`, tests dans `GardenGameTests`.

## Terre Spirituelle
- Quatre terres autour d'un Cristal spirituel en donnent quatre. Elle porte de 0 à 3 points de Qi : pousse ×1 / ×1,3 / ×1,6 / ×2.
- Un cristal rend autant de points que son rang. À 8 blocs d'une Veine Spirituelle, elle se recharge seule (une chance sur 4 par tick aléatoire).
- Un siècle de croissance a une chance sur deux de boire un point.
- Dans le tag `minecraft:dirt` : toutes les herbes qui vont en terre y poussent.

## Voisines
Chaque herbe a un des cinq éléments de la forge (`ForgeElement`). Parmi les huit blocs autour, à partir du stade Jeune :
- celle dont l'élément nourrit le sien : +20 % ; celle dont l'élément domine le sien : −25 % ; deux comptées au plus de chaque.

| Élément | Herbes |
|---|---|
| Bois | Champignon de l'Ombre, Fruit d'Essence de Foudre, Lingzhi de Sang |
| Feu | Gingembre, Herbe Brise-Cœur, Gingembre de Sang, Ginseng de l'Aube |
| Terre | Ginseng |
| Métal | Datura Lunaire, Lys de Rosée Lunaire |
| Eau | Herbe de Rosée, Aconit Noir, Fleur d'Âme de Glace |

## Abeilles et ruche
- L'abeille est celle de Minecraft (`SpiritBee extends Bee`), avec son modèle et ses images ; une couche de jade qui luit s'y ajoute.
- La ruche est celle du jeu (`SpiritHiveBlock`, `SpiritHiveEntity`). Une abeille ordinaire qui y dort en sort spirituelle.
- Miel Spirituel (fiole vide, ruche pleine) : un quart de la réserve de Qi, −5 de toxicité, ôte le poison.
- Les herbes sont dans le tag `minecraft:flowers` : les abeilles ordinaires les butinent aussi. Les flammes ne les brûlent pas pour autant (`flame_scars`).

## Croisements
Une abeille spirituelle chargée de pollen va à une herbe compatible, à 8 blocs au plus. Les deux doivent être Matures. Une chance de 35 % donne une pousse dans une Terre Spirituelle libre et chargée, à 2 blocs au plus.

| Parents | Variété | Infusion | Cataplasme |
|---|---|---|---|
| Ginseng × Gingembre | Ginseng de l'Aube | force 2 / 4 / 8 min | régénération 10 / 20 / 40 s |
| Rosée × Datura Lunaire | Lys de Rosée Lunaire | méditation +20 / 35 / 50 % pendant 10 min | ôte tous les effets néfastes |
| Champignon × Brise-Cœur | Lingzhi de Sang | vie +4 / 8 / 12 pendant 10 min | soigne 7 / 11 / 16 |

Elles ne poussent que dans la Terre Spirituelle et jamais à l'état sauvage. Le manuel (pages 17 à 22) ne dit pas lesquelles s'unissent ; le Lorgnon signale seulement qu'une herbe proche répond.

## Images
`tools/garden_models.py` (terre, ruche, couche de l'abeille), `tools/models3d/spirit_herbs.py` (herbes), `tools/herb_icons.py` (graines, miel).
