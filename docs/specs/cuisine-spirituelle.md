# Cuisine spirituelle

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.cuisine`, nombres dans `CookingSettings`, tests dans `CuisineGameTests`.

## Cuisiner
1. **Marmite Spirituelle** (chaudron et trois lingots de cuivre) sur un feu : tag de blocs `ctdmod:cooking_fires`, allumé s'il peut s'éteindre.
2. Un seau d'eau, puis les ingrédients un par un. Elle refuse ce qui ne mène à aucun plat. Accroupi à main nue, on reprend le dernier tant que rien n'a cuit.
3. Dès que rien ne manque, le plat cuit : mangeable à 28 s, **à point de 40 à 52 s** (note claire, vapeur dorée), trop cuit ensuite, brûlé à 82 s. Sans feu, la cuisson s'arrête et reprend.
4. Quatre bols. Le premier fixe la qualité des quatre.

5. Pendant ce temps, le cuisinier tient le feu et remue (voir plus bas).

Qualité : un point par stade de l'herbe la plus jeune après Jeune (une herbe souillée perd un stade), un point si c'est à point,
un point si 60 % de la cuisson s'est faite sur le bon feu, un point de moins chaque fois que ça a accroché.
0 Fade, 1 Savoureux, 2 ou 3 Raffiné, 4 Céleste. Un plat Céleste demande donc tout. Brûlé ne fait rien.

## La main du cuisinier
- **Feu** (`Heat`) : doux, moyen ou vif. Chaque plat en aime un. L'**Éventail** ravive (+0,35), le charbon et les bûches aussi (+1) ; un niveau se perd en 15 s.
- **Louche** : sans remuer, le plat accroche en 35 / 22 / 13 s selon le feu.
- Tout se voit dans la marmite : flammes, bulles et vapeur selon le feu, fine vapeur dorée quand c'est le bon, fumée noire avant d'accrocher, bouillon qui fonce après.
- On peut reprendre le dernier ingrédient pendant les 3 premières secondes.

## Découvrir
- Congee de Jade et Soupe de Gingembre sont connus de tous. Les autres s'écrivent dans le manuel quand le joueur les sert sans les brûler (`KnownDishes`) ; avant, ce sont des ombres.
- Trois ingrédients qui ne vont pas ensemble font un **Ragoût Douteux** : un effet au hasard, 45 s. Un bouillon trouble prévient.
- **Assaisonnement** (`Seasoning`), un seul, une fois le plat complet : miel (+30 % de durée), rosée (−3 toxicité), thé (+10 % de réserve), poudre de blaze (le froid ne prend plus).

## Plats de légende
Chaque bête gardienne laisse sa viande. Servi Céleste, le plat fait apparaître l'esprit de la bête dans la vapeur (`HeavenlyDish`, visible à 128 blocs) ; les autres plats Célestes n'ont que la colonne de vapeur. L'esprit se forme de bas en haut derrière la marmite, rugit avec son élément (griffes, anneaux de jade, lune, foudre, brasier), bondit vers le ciel et retombe en pluie dorée. La vapeur, le souffle de l'éventail et l'éclat du plat à point sont dessinés par `KitchenLight`.

| Plat | Ingrédients | Feu | Effet (Fade / Savoureux / Raffiné / Céleste) |
|---|---|---|---|
| Rôti du Tigre Blanc | viande, ginseng, gingembre, miel | vif | dégâts +6 / 10 / 15 / 20 % |
| Bouillon du Serpent de Jade | chair, champignon, rosée, gingembre | doux | aucun venin, et le soin de la compote |
| Fondue du Loup de Givre | viande, Fleur d'Âme de Glace, champignon, gingembre | moyen | dégâts reçus −5 / 8 / 12 / 16 % |
| Nouilles du Qilin | viande, Fruit d'Essence de Foudre, œuf, blé | moyen | 5 / 8 / 11 / 15 % de la réserve par minute |
| Braisé du Lion de Braise | viande, Gingembre de Sang, miel, blé | vif | le feu ne brûle plus, +2 / 4 / 4 / 6 cœurs |

## Selon le royaume
Soins et purification : +10 % par royaume après le premier. Vie : un niveau (2 cœurs) de plus tous les 5 royaumes. Le reste est déjà en pourcentage.

## Plats
Durée 6 / 10 / 15 / 20 minutes. Un corps ne garde que l'effet du dernier plat ; celui d'une pilule n'est pas ôté.

| Plat | Ingrédients | Effet (Fade / Savoureux / Raffiné / Céleste) |
|---|---|---|
| Congee de Jade | 2 Blés de Jade, ginseng | 2 / 3 / 4 / 6 % de la réserve de Qi par minute |
| Soupe de Gingembre | gingembre, viande crue, Blé de Jade | le froid ne prend plus, dégâts reçus −0 / 0 / 4 / 8 % |
| Œufs au Thé | feuilles de thé, œuf, rosée | méditation +6 / 10 / 15 / 20 % |
| Gâteaux Vapeur au Miel | miel spirituel, Blé de Jade, rosée | toxicité −0,4 / 0,7 / 1,1 / 1,5 par minute |
| Compote de Pêches | Pêche Spirituelle, miel spirituel, ginseng | 0,04 / 0,07 / 0,11 / 0,15 vie par seconde |
| Nouilles aux Champignons | Blé de Jade, œuf, Champignon de l'Ombre | Célérité I, II si Céleste |
| Pousses de Bambou Sautées | 2 Bambous de Jade, gingembre | vitesse +5 / 7 / 9 / 12 % |
| Ragoût du Chasseur | viande crue, Champignon de l'Ombre, ginseng, Blé de Jade | +2 / 2 / 4 / 6 cœurs |

Pour ajouter un plat : `Dish`, son feu, son effet dans `Meal.goods`, son bol dans `tools/kitchen_art.py`, ses deux textes. Aucun ne doit être le début d'un autre (`eachDishIsItsOwn`).

## Banquet
Une **Table de Banquet** vide touche une marmite cuite et encore pleine : huit parts, une par convive.
Chaque convive déjà servi ajoute 25 % de durée, jusqu'à quatre, et ceux restés à moins de 16 blocs en profitent aussi. Cassée, la table garde ses parts et la liste des convives.

## Images
`tools/kitchen_art.py` dessine tout, dont le bol brûlé de chaque plat (propriété d'objet `ctdmod:burnt`). La fumée d'un feu de camp s'arrête à la marmite (`CampfireBlockEntityMixin`). Pages 25 à 32 du Manuel de l'Herboriste.
