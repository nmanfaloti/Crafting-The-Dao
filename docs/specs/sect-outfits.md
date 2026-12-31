# Spec : Les sectes et leurs tenues

Statut : **validée et codée.** Décisions prises par QCM le 2026-12-26. Les 28 tenues sont validées sur images (`tools/outfits/sects`). Complète `wandering-cultivators.md`.

## Objectif
Donner un visage aux dix sectes : leurs membres portent leur tenue en volume, et on peut la gagner en les battant puis la porter soi-même.

## Décisions

| Sujet | Choix |
|---|---|
| Rôle | Une armure en quatre pièces, plus forte selon le rang |
| Butin | Au plus une pièce par combat, rare |
| Où les croiser | Dans l'annexe de leur secte, au village qu'elle protège, et dans sa grande structure. **Pas parmi les errants** |
| En attendant ces bâtiments | Par commande et par œuf seulement |
| Bonus de tenue complète | Plus tard, avec les techniques de secte et l'équilibrage |

## Comportement attendu

### Les membres d'une secte
- Neuf sectes, trois rangs : Disciple, Expert, Maître. Le Démon Céleste a en plus l'ancien à la faux, de rang Maître.
- Ils se battent avec l'arme de leur secte et le style classique de cette arme, en attendant leurs propres techniques.
- Ils suivent la voie de leur secte : Démon Céleste démoniaque, Tang non orthodoxe, les sept autres orthodoxes *(choix par défaut)*. Ils attaquent ou ripostent donc comme les errants de cette voie.
- Leur nom dit leur rang et leur secte, dans la couleur de la secte. Par exemple « Expert du Mont Hua, patient ».

### Les pièces

| Pièce | Ce qu'elle contient |
|---|---|
| Coiffe | Chapeau, casque, couronne, masque, bandeau, épingles |
| Haut | Tunique, manteau, manches, épaulières, brassards, col, bijoux |
| Bas | Ceinture, pans, jupe, pantalon |
| Bottes | Chaussures et mollets |

- Les cheveux, la barbe et le visage appartiennent au PNJ : le joueur garde les siens *(choix par défaut)*.
- Un rang sans rien sur la tête, comme les moines de Shaolin, n'a pas de coiffe *(choix par défaut)*.
- Les pièces se mélangent librement entre sectes et rangs.
- Elles suivent le corps : les manches plient au coude, les pans suivent les jambes, en marche, en combat et en méditation.
- Dans l'inventaire, l'icône est la pièce elle-même, en volume.

### Protection *(choix par défaut)*

| Rang | Protection de la tenue complète | Repère |
|---|---|---|
| Disciple | 12 | Mailles |
| Expert | 15 | Fer |
| Maître | 20, avec un peu de solidité | Diamant |

Elles s'usent, s'enchantent et se réparent entre elles à l'enclume. Aucune ne se fabrique. La tenue d'un chef de secte protège et tombe comme celle d'un maître *(choix par défaut)*.

Certains morceaux d'une tenue peuvent flotter autour de celui qui la porte : ils se balancent doucement, repliés, et s'ouvrent quand il se bat. Les joueurs qui portent la tenue ont le même effet.

### Butin

| Rang battu | Chance d'avoir une pièce |
|---|---|
| Disciple | 15 % |
| Expert | 10 % |
| Maître | 5 % |

La pièce est tirée au hasard parmi celles de sa tenue, et seulement si c'est un joueur qui l'a battu. Le manuel et l'arme tombent comme aujourd'hui.

## Découpage

| Élément | Rôle |
|---|---|
| `data/ctdmod/ctdmod/sect/*.json` | Une secte : couleur, voie, tenue et style par rang |
| `data/ctdmod/ctdmod/outfit/*.json` | Une tenue : pièces, protection, usure, chance de tomber |
| `sect/Sect`, `sect/outfit/Outfit` | Lisent ces registres |
| `sect/outfit/OutfitItem` | Un objet par emplacement ; un composant dit de quelle tenue il vient |
| `combat/foe/WanderingCultivator` | Peut appartenir à une secte ; ses errants n'en ont pas |
| `client/sect/OutfitModel` | Lit les volumes d'une tenue, par partie du corps |
| `client/sect/OutfitLayer` | Les dessine sur le joueur et sur le PNJ, avec la même pose que le corps |
| `tools/outfits/sects/leaders.py` | Les chefs de sept sectes ; `floating(...)` de `tailor.py` y décrit ce qui flotte, et `OutfitFloat` le joue en jeu |
| `tools/outfits/sects/export.py` | Range chaque morceau dans sa pièce et écrit volumes et textures |

## Extensibilité
Une secte ou une tenue de plus : un JSON, une tenue exportée et ses traductions, sans code. Un village ou une structure pourra poser les membres qu'il veut, avec leur secte et leur rang.

## Hors périmètre
Grandes structures, annexes de village, réputation, entrée dans une secte, techniques propres aux sectes, bonus de tenue complète, équilibrage, tenue visible en vue à la première personne.

## Critères de validation
- Tests, sans hasard : chaque secte et chaque rang ont leurs pièces, protection par rang, pièce tombée pour un tirage donné, rien si ce n'est pas un joueur, voie et arme de chaque secte, errants sans secte, sauvegarde et rechargement.
- Images en fenêtre cachée : chaque tenue sur le PNJ et sur un joueur, à l'arrêt, en marche, en garde, en frappe et assis.
- Commandes : `/ctd dev member <secte> <rang>` fait venir un membre, `/ctd dev outfit <secte> <rang>` donne la tenue.
- En jeu : la tenue portée ressemble aux images validées, et rien ne traverse le corps de façon visible.
