# Cuisine spirituelle

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.cuisine`, nombres dans `CookingSettings`, tests dans `CuisineGameTests`.

## Cuisiner
1. **Marmite Spirituelle** (chaudron et trois lingots de cuivre) sur un feu : tag de blocs `ctdmod:cooking_fires`, allumé s'il peut s'éteindre.
2. Un seau d'eau, puis les ingrédients un par un. Elle refuse ce qui ne mène à aucun plat. Accroupi à main nue, on reprend le dernier tant que rien n'a cuit.
3. Dès que rien ne manque, le plat cuit : mangeable à 28 s, **à point de 40 à 52 s** (note claire, vapeur dorée), trop cuit ensuite, brûlé à 82 s. Sans feu, la cuisson s'arrête et reprend.
4. Quatre bols. Le premier fixe la qualité des quatre.

Qualité : un point par stade de l'herbe la plus jeune après Jeune (une herbe souillée perd un stade), un point si c'est à point.
Fade, Savoureux, Raffiné, Céleste. Brûlé ne fait rien.

## Plats
Durée 6 / 10 / 15 / 20 minutes. Un corps ne garde que l'effet du dernier plat ; celui d'une pilule n'est pas ôté.

| Plat | Ingrédients | Effet (Fade / Savoureux / Raffiné / Céleste) |
|---|---|---|
| Congee de Jade | 2 Blés de Jade, ginseng | 2 / 3 / 4 / 6 % de la réserve de Qi par minute |
| Soupe de Gingembre | gingembre, viande crue, Blé de Jade | le froid ne prend plus |
| Œufs au Thé | feuilles de thé, œuf, rosée | méditation +6 / 10 / 15 / 20 % |
| Gâteaux Vapeur au Miel | miel spirituel, Blé de Jade, rosée | toxicité −0,4 / 0,7 / 1,1 / 1,5 par minute |
| Compote de Pêches | Pêche Spirituelle, miel spirituel, ginseng | 0,04 / 0,07 / 0,11 / 0,15 vie par seconde |
| Nouilles aux Champignons | Blé de Jade, œuf, Champignon de l'Ombre | Célérité I, II si Céleste |
| Pousses de Bambou Sautées | 2 Bambous de Jade, gingembre | vitesse +5 / 7 / 9 / 12 % |
| Ragoût du Chasseur | viande crue, Champignon de l'Ombre, ginseng, Blé de Jade | +2 / 2 / 4 / 6 cœurs |

Pour ajouter un plat : `Dish`, son effet dans `Meal.good`, son bol dans `tools/kitchen_art.py`, ses deux textes. Aucun ne doit être le début d'un autre (`eachDishIsItsOwn`).

## Banquet
Une **Table de Banquet** vide touche une marmite cuite et encore pleine : huit parts, une par convive.
Chaque convive déjà servi ajoute 25 % de durée, jusqu'à quatre, et ceux restés à moins de 16 blocs en profitent aussi. Cassée, la table garde ses parts et la liste des convives.

## Images
`tools/kitchen_art.py` dessine tout, dont le bol brûlé de chaque plat (propriété d'objet `ctdmod:burnt`). La fumée d'un feu de camp s'arrête à la marmite (`CampfireBlockEntityMixin`). Pages 25 à 28 du Manuel de l'Herboriste.
