# Spec : La faux

Statut : modèle validé (version A). Les gestes et les chiffres marqués *(choix par défaut)* n'ont pas fait l'objet d'un QCM. Complète `combat.md`, `combat-styles.md` et `combat-depth.md`.

## Objectif
Une arme lourde qui emporte celui qui la tient : très grands arcs, lame qui finit dans le sol, corps plié sur le manche. La lame sort sur le côté du manche : c'est toujours sa pointe et son tranchant intérieur qui mènent le coup.

## Combat sans style
- Deux mains sur le manche. Au repos, la lame est basse, à droite, et ne cache pas la vue.
- Portée de 4 à 4,4 blocs, contre 3,6 à 4,2 pour la lance. Les coups touchent large, mais ils sont un peu plus longs à finir.

| Coup | Geste |
|---|---|
| 1 | grande fauche de droite à gauche, avec un pas |
| 2 | la lame remonte de gauche à droite, jusqu'au-dessus de l'épaule |
| 3 | diagonale du haut à droite vers le bas à gauche |
| 4 | grand pas, la pointe se plante au sol, la terre se brise |
| Lourd | une seule immense fauche, sans tour sur soi |
| Contre | le manche écarte l'arme, la pointe redescend aussitôt |
| Fins | Envol : la pointe remonte sous le menton ; Rejet : poussée du dos de la lame ; Balayage : presque un tour, les pieds en place |
| En l'air | deux fauches, puis la pointe plantée |
| Exécution | crochet du haut, long arrêt, lame arrachée |

## Style « Moisson »
Royaume 2, comme les autres styles appris.

| Coup | Geste | Effet |
|---|---|---|
| 1 | fauche au ras de l'herbe, un genou près du sol | |
| 2 | diagonale montante, la pointe accroche | soulève un peu |
| 3 | la lame passe derrière la cible et la ramène, avec un pas en arrière | attire à moins de 2 blocs |
| 4 | très grand pas, la pointe plantée, corps plié sur le manche | 22 de posture |
| Lourd | un tour complet au ras du sol, le seul tour sur soi | touche tout autour, 40 de posture |

### Technique (V)
- La faux part en roue devant soi, laboure le sol, va à 7 blocs et revient en 0,7 s. Un mur l'arrête plus tôt.
- Elle touche une fois à l'aller et une fois au retour, sur 1,5 bloc de chaque côté.
- Les mains sont vides pendant ce temps, mais seulement à l'image : l'objet ne quitte jamais l'inventaire.
- Rattrapée bras tendu, elle repart en un bond et se plante devant.
- Repos 6,5 s, 3 % du Qi *(choix par défaut)*.

### Technique secrète (V maintenu) : Dernière Moisson
- Un croissant de lune se lève. Pendant 1,3 s, les ennemis à moins de 9 blocs du centre sont attirés vers lui, 3,5 blocs devant.
- Une faux de lumière de 9 blocs se dresse au-delà du champ, lame au-dessus des ennemis, puis balaie tout le champ une seule fois, de droite à gauche : 3 fois l'arme, 45 de posture.
- Ceux que ce coup laisse à 20 % de leur vie ou moins meurent. Pas les boss.
- La résistance au recul compte : qui ne recule pas n'est pas attiré. Le coup s'esquive.
- Repos 20 s, 8 % du Qi *(choix par défaut)*.

## Ce qui peut resservir
- `throw` : une arme lancée qui revient. `pull` : attirer vers un point. `reap` : achever ceux qui sont presque morts. Ces trois effets se posent sur n'importe quel coup, dans ses données (`feats`).
- Tous marchent aussi pour un Cultivateur ennemi.

## Limites
- Les dégâts ne sont pas équilibrés.
- La pierre soulevée et l'herbe coupée ne sont que des images : aucun bloc ne change.
- L'achèvement vaut aussi entre joueurs, avec le même seuil *(choix par défaut)*.
- Esquives, poursuite et duel de lames reprennent les gestes de la lance.
