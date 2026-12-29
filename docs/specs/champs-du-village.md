# Champs du village

Première version : un herboriste, son champ et son étal dans les villages de Minecraft. Paquet `village`, nombres dans `StallSettings`, tests dans `HerbalistGameTests`.

## Le champ

- Une construction par style de village (`tools/village/herb_field.py`) : 24 carrés de terre autour d'un canal, un abri avec un lit, l'étal devant. Un village sur deux environ en a un, moins dans le désert.
- Le villageois qui prend l'étal devient herboriste. Pendant ses heures de travail (`TendField`), il coupe ce qui a cent ans, sème ce qui est nu, puis arrose. L'outil se voit dans sa main.
- Arroser donne à la plante une chance de plus de pousser.
- Il ne touche qu'aux herbes de l'étal : celles qu'il a semées, et celles du champ à la naissance du village (`Claim`). Les herbes d'un joueur, même voisines, restent. Il sème par contre toute terre labourée nue à 8 blocs ou moins.
- Sa récolte remplit son stock. Il n'y a pas de champignons au printemps : ils ne vivent pas au soleil.
- Les villageois ne s'empoisonnent pas aux herbes.

## L'étal

- Toile et herbes changent avec la saison. Il se fabrique aussi : laine, bâtons, planches.
- On y pose une herbe ou un plat pour le vendre. Il faut un herboriste, à 24 blocs ou moins.
- La bourse est de 32 cristaux par jour. La dernière vente du jour est payée en entier.

| Ce qu'on vend | Cristaux |
|---|---|
| Herbe jeune | 1 les quatre |
| Herbe mature | 2 |
| Herbe ancestrale | 6 |
| Plat fade, bon, raffiné, céleste | 1 les deux, 1, 2, 6 |

Hors saison : double. Herbe croisée : double. Herbe rare : quadruple. Plat de légende : triple. Herbe souillée : moitié.

## Ce qu'il vend

Tout se paie en cristaux spirituels, ceux que donnent les pierres. L'étalage est refait chaque matin : l'herbe de la saison, le ginseng, et l'herbe de la saison suivante au double. Aucune marchandise ne se revend plus cher qu'elle n'a coûté, quelle que soit la saison (un test le vérifie). Les herbes croisées et les graines rares ne sont pas en vente : on les découvre.

L'échange refuse un cristal de rang supérieur, qui vaut bien plus que le prix demandé (`ItemCostMixin`).
