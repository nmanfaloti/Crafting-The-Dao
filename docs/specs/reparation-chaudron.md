# Spec : Réparation du chaudron

Statut : validée le 2026-12-25 (QCM).

## Objectif
Un chaudron de Bronze ou de Jade perd de la solidité à chaque explosion. On peut lui en rendre avec un mini-jeu : faire fondre un lingot dans le pot avec sa flamme, puis sceller les fissures.

## Comportement attendu

### Démarrer
- Le pot ne contient que le matériau de réparation : **lingots de cuivre** pour le Bronze, **émeraudes** pour le Jade. Clic droit, main vide.
- Il faut un chaudron usé, une structure complète, et une **flamme envoyée dans un brasero** sous le chaudron : elle brûle le Qi de son propriétaire, comme pour un raffinage du rang du chaudron. Un simple feu ne suffit pas.
- Si le contenu du pot correspond aussi à une recette, la recette passe avant.
- D'autres joueurs peuvent rejoindre, comme pour un raffinage.
- L'Argile se brise d'un coup et le Dragon ne s'use pas : rien à réparer.

### Mini-jeu, un tour par lingot
1. **Fondre** : garder la température dans la zone verte. Le métal monte dans les fissures.
2. **Sceller** : appuyer quand l'aiguille passe dans la zone dorée.
- Un lingot rend **2 points** avec au moins 70 % de maîtrise en fondant et un appui dans la zone dorée ; sinon **1 point**.
- On enchaîne tant qu'il reste des lingots et des points à rendre. Le lingot est pris au moment de sceller : partir avant ne coûte que le Qi.
- **Trop chaud trop longtemps** : le métal déborde. Le lingot est perdu, le chaudron perd 1 point, et la réparation s'arrête. Il reste toujours au moins 1 point : une réparation ne brise jamais le chaudron.
- Les bonus de zone verte du chaudron et de l'alchimiste comptent, ainsi que l'effet de la flamme sur la chaleur.
- Pas d'XP d'alchimiste.

### Fissures
- Visibles **seulement pendant la réparation**, une par point perdu, au pixel (16 par bloc) sur la panse.
- Elles sont toutes du côté que le joueur regarde en commençant (chacun les voit de son côté), pour qu'aucune ne soit cachée derrière le pot.
- Elles sont sombres avec des braises au fond, se remplissent de métal en fusion pendant la fonte, puis se referment une par une au scellement.
- Le couvercle reste ouvert.

### Lorgnon
- Chaudron usé et vide : ce qu'il faut pour le réparer.
- Matériau dans le pot : prêt à réparer, ou ce qui manque (la flamme).

## Découpage

| Élément | Rôle |
|---|---|
| `alchemy/HeatGauge` | Température, zone verte, surchauffe et maîtrise ; commun au raffinage et à la réparation. |
| `alchemy/repair/RepairProfile` | Matériau, couleur et réglages, dans le JSON du chaudron (`"repair"`). |
| `alchemy/repair/RepairGame` | Les règles : fondre, sceller, recommencer. Ne touche pas au monde. |
| `blockentity/alchemy/CauldronRepair` | Hôte du mini-jeu : conditions, lingots, solidité, sons. |
| `blockentity/alchemy/CrackState` | Côté client : fissures ouvertes et en train de se fermer. |
| `client/alchemy/CrackPattern`, `CrackRenderer` | Tracé des fissures sur la forme du chaudron, et leur dessin. |
| `client/minigame/alchemy/HeatScreen` | Jauges communes ; `RefiningScreen` et `RepairScreen` en héritent. |

## Extensibilité
- Rendre un chaudron réparable : un objet `"repair"` dans son JSON, sans code. Les fissures suivent sa forme toutes seules.
- Un autre moyen de réparer (marteau de forge) passe par `AlchemyCauldronEntity.repair`.

## Critères de validation
- Tests automatiques : 1 ou 2 points par lingot, plusieurs lingots à la suite, surchauffe qui ne brise jamais, refus sans flamme de brasero, rien de perdu en partant, le raffinage inchangé.
- En jeu : `/ctd dev cauldron ctdmod:bronze`, puis `/ctd dev wear 4` pour l'user.
