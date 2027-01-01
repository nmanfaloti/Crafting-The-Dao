# Spec : Les armures sans secte

Décidé en QCM le 01/01/2027. Les nouvelles armes sont faites par quelqu'un d'autre : hors de cette spec.

## Objectif
Donner au joueur quatre styles d'armures qui n'appartiennent à aucune secte, et qui montent en rang avec lui.

## Décisions
| Sujet | Choix |
|---|---|
| Styles | Lourde de guerre, légère d'assassin, peaux et os de bête, robe d'immortel |
| Rangs | Terre, Ciel, Divin, Immortel, Primordial (les mêmes que les armes) |
| Nombre | Chaque style dans les cinq rangs, et deux Primordiales pour le style de guerre : 21 armures de quatre pièces |
| Primordiales de guerre | L'Empereur de la Nuit (lune, cape de galaxie) et le Séraphin (six ailes de lames), choisis ensemble sur images le 01/01/2027 |
| Assassin | Le Faucheur des routes : grand chapeau et robe aux cinq rangs, visage du skin toujours visible, aucun masque. Terre bleu ardoise à lanterne, Ciel vert et or à talismans, Divin rouge impérial et or, Immortel blanc au lotus (QCM du 01/01/2027) |
| Primordial d'assassin | Le maître de l'encre : chapeau noir à nervures d'or, robe noire et papier, jade, grande cape peinte d'un paysage (validé en jeu le 01/01/2027). Chapeau et épaules à peine plus larges que le corps. L'encre et la brume de la cape bougent par un shader, seul endroit ; la cape suit le mouvement de celle de Minecraft |
| Refusé pour l'assassin | Ninja, masques, os et faux, animaux, pièces qui flottent, roue dans le dos, cornes, shader sur toute l'armure |
| Bête | Le seigneur des bêtes, noble : belle fourrure, cuir, soie, peu d'os. Un animal par rang : Terre loup, Ciel ours, Divin tigre, Immortel cerf blanc, Primordial dragon. La tête de la bête en capuche, le visage du skin toujours visible, sa peau en cape (QCM du 01/01/2027). Pas de griffes sur les mains |
| Robe | Une seule robe qui évolue avec le rang, en blanc, or et bleu : manches droites près du bras (les larges manches sont refusées), haute ceinture, jupes en couches. Petite couronne discrète avec une fine épingle, comme dans les manhuas, longs cheveux noirs, deux mèches fines devant, attachés bas à la nuque par un anneau d'or, qui vont avec la couronne (demandé le 01/01/2027), visage du skin visible. Pas de cape (QCM du 01/01/2027, le vert changé en bleu). Refusé : un thème du ciel par rang. Les cheveux prennent la couleur de ceux du skin du porteur ; ils restent noirs sur un skin chauve, un présentoir ou dans l’inventaire (01/01/2027). |
| Différence entre styles | Un petit bonus chacun : guerre plus solide, assassin plus rapide, bête plus de vie, robe Qi qui revient plus vite |
| Obtention | Terre et Ciel se fabriquent ; Divin, Immortel et Primordial se trouvent (butin, coffres, boss) |
| Portées par | Des cultivateurs errants (QCM du 01/01/2027) |
| Style selon la voie | Orthodoxe : robe d’immortel. Non orthodoxe : assassin. Démoniaque : guerre. Ermite : bête (sans son chapeau de paille) |
| Combien en portent | Disciple 1 sur 4, Expert 1 sur 2, Maître toujours ; les autres gardent la tenue de leur voie |
| Rang selon le niveau | Disciple : Terre, 1 fois sur 5 Ciel. Expert : Ciel, 1 fois sur 5 Divin. Maître : Divin ou Immortel, 1 sur 20 Primordial |
| Butin | Parfois une seule pièce au hasard : Terre 25 %, Ciel 15 %, Divin 8 %, Immortel 4 %, Primordial 2 % |
| Protection de l’errant | Aucune : l’armure est seulement visuelle sur lui, comme celle des membres de secte *(choix par défaut, pas d’équilibrage avant les royaumes)* |

## Comportement attendu
- Un style se reconnaît à tous ses rangs, et chaque rang a sa propre silhouette : changer la couleur ne suffit pas.
- Les pièces se mélangent librement, comme celles des sectes.
- Les chiffres des bonus se règlent avec l'équilibrage, après les bonus de royaume.
- Aucun modèle n'entre dans le jeu avant l'accord de l'utilisateur sur ses images.

## Découpage
1. Images du style de guerre dans ses cinq rangs, puis accord.
2. Les trois autres styles, un par un, de la même façon.
3. Mise en jeu par le système des tenues (`sect/outfit/`) : données, noms fr et en, onglet Armures.
4. Bonus de style, recettes, butin, errants.

Modèles : `tools/outfits/sects/`, avec les mêmes outils que les tenues des sectes.

## Extensibilité
Un nouveau style ou un nouveau rang = un modèle et un fichier de données.

## Hors périmètre
Armes, équilibrage des chiffres, pouvoirs (réservés aux armes divines).

## Critères de validation
Images acceptées style par style ; tests des tenues verts ; photo en jeu sur un joueur et sur un errant.
