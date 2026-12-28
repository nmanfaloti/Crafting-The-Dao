# Spec : Cinq compétences libres de défense, soutien et ruse

Statut : **codées le 2026-12-28.** Le principe est validé ; les royaumes et les chiffres sont des choix par défaut, réglables dans `data/ctdmod/ctdmod/skill/`. Suit les règles communes de `competences-cinq-premieres.md`.

| Compétence | Royaume | Qi | Effet au premier rang | Par rang |
|---|---|---|---|---|
| Sortie du corps | 7 | 5 % | L'âme vole 15 s, à 24 blocs au plus | +2 s, +4 blocs |
| Paume de soin | 8 | 12 % | 5 ❤ à qui l'on regarde (5 blocs), 2,5 ❤ à soi ; chasse poison et Wither | +10 % |
| Corps de diamant | 10 | 15 % | Moitié des dégâts pendant 8 s | +1 s |
| Clone d'ombre | 11 | 12 % | Double de 10 ❤ pendant 8 s, attire à 16 blocs, éclate à 4 ❤ sur 3 blocs | +1 s |
| Sceau d'immobilité | 13 | 12 % | Cloue au sol 3 s à 12 blocs, 1,5 s contre un joueur | +0,5 s |

## Règles propres
- **Sortie du corps** : seuls les yeux du joueur partent (`SoulFlight`, côté client). Pour le serveur, le corps ne bouge pas. L'âme ne traverse pas les murs : elle ne sert pas à voir les minerais. La même touche, le temps, un changement de dimension ou la première blessure la ramènent. Il faut avoir les pieds au sol. Aucune autre compétence pendant ce temps.
- **Paume de soin** : entre joueurs, le jeu ne connaît que des rivaux ; elle soigne donc tout joueur visé. Jamais un ennemi du monde. Sans personne à soigner, le Qi est perdu et la maîtrise ne monte pas.
- **Corps de diamant** : même effet `hardened` que les formations. Les deux ne s'ajoutent pas, le plus fort compte. Progresse au premier coup reçu. À l'image, une coque de cristal taillé recouvre le corps (`client/skill/DiamondShell`, shader `diamond_shell`) : elle suit coudes, genoux, armure et méditation, pousse des pieds à la tête et blanchit sous les coups.
- **Clone d'ombre** : un seul par joueur. Il ne trompe que les monstres qui visaient déjà son auteur.
- **Sceau d'immobilité** : la cible peut encore frapper. Une esquive ou une déviation l'en sauve ; la même cible ne peut être scellée à nouveau que 5 s après la fin.

## Code
`skill/effect/` : `SoulDeparture`, `HealingPalm`, `DiamondBody`, `ShadowClone` (qui réutilise `LightningImage`), `StillnessSeal`, et `Aim` pour choisir la cible regardée. Lumières : `client/skill/SkillLight`. Les gestes sont ceux des arts de Qi des sectes.

Tests : `FreeSkillGameTests`.
