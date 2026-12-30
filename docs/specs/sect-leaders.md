# Spec : Chefs de secte

Statut : **pilote Mont Hua réalisé le 2026-12-27 sur délégation**, d'après les règles validées dans `sect-arts-mont-hua.md`. Sa tenue et son épée restent à valider : il porte celles d'un maître en attendant.

## Le combat
- Rang `leader` de la secte. Il vient par œuf ou par `/ctd dev member mont_hua leader`, jamais tout seul.
- 400 demi-cœurs, 50 % de plus par joueur supplémentaire présent. Barre de boss pour tous ceux qui sont dans l'arène.
- Trois phases : au départ, à 65 % et à 30 % de sa vie. Il garde les arts des phases passées et se repose moins (7 s, 5,5 s, 4,5 s).
- Entre deux phases : une onde repousse tout le monde, et rien ne le blesse pendant 3 s.
- Dernière phase : son ultime toutes les 40 s. Il ne fait rien d'autre pendant les 3 s d'annonce, puis reste brisé 4 s : c'est le moment de frapper.
- Il ne sort pas d'un rayon de 48 blocs. Sans personne en vie pendant 30 s, il se soigne et reprend du début.
- Il laisse toujours le manuel d'un de ses trois arts (royaume 12).

## Ses arts
| Art | Phase | Effet |
|---|---|---|
| Croissant de pétales, Bourrasque | 1 | Ceux de ses disciples et de ses experts |
| Vingt-quatre floraisons | 2 | Celui de ses maîtres |
| Lueur pourpre de l'aube | 2 | Rayon de 40 blocs qui balaie de gauche à droite, annoncé 1,5 s |
| Forêt des dix mille pruniers | 3 | Quatorze pruniers de lumière ferment un cercle de 11 blocs ; leurs fleurs tombent en lames. Traverser blesse et renvoie au milieu |
| L'Immortel au prunier | 3 | Ultime : un géant de 25 blocs abaisse son épée sur 45 blocs, tranchée |

**Écart avec la spec du Mont Hua** : on ne peut pas encore briser un tronc de la forêt pour ouvrir un passage.

## Extensibilité
Tout est dans `leader` du JSON de la secte : vie, arène, phases, ultime, butin. Un autre chef : ses trois arts, puis ce bloc. `combat/foe/boss/Leadership` lit les règles, `LeaderFight` les joue.

Chiffres de tous les chefs (vie, dégâts, posture) : `leaders-balance.md`, écrit par `tools/balance/leaders.py`.

## Reste à faire
Tenue et épée du Mont Hua (images d'abord), armes propres aux chefs des Peng et de Shaolin (ils portent celles d'un maître), chefs des autres sectes, structures.
