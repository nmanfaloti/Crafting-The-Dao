# Spec : Cultivateurs errants dans le monde

Statut : **validée et codée le 2026-12-26.** Décisions prises par QCM le 2026-12-26. Complète `combat.md` et `combat-depth.md`.

## Objectif
Faire vivre le monde : on croise des Cultivateurs dans la nature, et on apprend à qui se fier. Un combat contre eux est un choix, sauf face à ceux qui cherchent le sang.

## Décisions

| Sujet | Choix |
|---|---|
| Voies | Quatre : orthodoxe, non orthodoxe, démoniaque, ermite |
| Agressivité | Démoniaque : toujours. Non orthodoxe : tirée à sa naissance. Orthodoxe et ermite : seulement si on les attaque |
| Les reconnaître | Tenue par voie, couleur du nom, et une brume rouge sombre autour des démoniaques |
| Où et quand | À la surface de l'Overworld. Orthodoxes surtout le jour, démoniaques surtout la nuit |
| Rareté | Une vraie rencontre : un ou deux par journée de jeu et par joueur |
| Force | Selon la meilleure maîtrise de style du joueur |
| Armes | Démoniaques : la faux surtout, parfois les dagues. Non orthodoxes : les gantelets une fois sur deux, sinon n'importe quelle arme. Orthodoxes et ermites : toutes les armes. Pas de technique propre à une voie |
| Groupes | Seuls, parfois un orthodoxe avec son disciple |
| Entre eux | Orthodoxes et démoniaques se battent |
| Camps et villages | Plus tard, dans une autre spec. Le système est prévu pour les recevoir |

## Comportement attendu

### Les voies

| Voie | Envers le joueur | Particularité |
|---|---|---|
| Orthodoxe | Paisible, riposte | Attaque les démoniaques à vue |
| Non orthodoxe | Un sur deux attaque à vue *(choix par défaut)*, pour toujours ; l'autre riposte | Rien ne dit lequel avant de s'approcher |
| Démoniaque | Attaque à vue | Attaque aussi les orthodoxes ; brume rouge sombre |
| Ermite | Paisible, riposte | Un niveau de plus que les autres ; ne se mêle pas des querelles |

### Riposte
- Celui qu'on frappe se bat jusqu'au bout, et son compagnon le défend.
- Il abandonne si on s'éloigne à plus de 32 blocs, ou s'il ne nous voit plus pendant 15 s. Il redevient alors paisible *(choix par défaut)*.
- Il ne s'en prend qu'à celui qui l'a frappé. Ses coups ne blessent pas les autres joueurs autour *(choix par défaut)*.

### Apparition *(choix par défaut)*
- Toutes les 5 minutes, une chance sur trois pour chaque joueur, à 32 à 56 blocs de lui, sur un sol naturel à ciel ouvert.
- Jamais plus de 3 autour d'un joueur, jamais dans une formation, jamais en difficulté Paisible. La règle du jeu `doMobSpawning` les coupe aussi.
- Un orthodoxe Expert ou Maître vient une fois sur quatre avec un Disciple orthodoxe, qui le suit.

| Chances | Orthodoxe | Non orthodoxe | Démoniaque | Ermite |
|---|---|---|---|---|
| Jour | 50 % | 30 % | 10 % | 10 % |
| Nuit | 15 % | 30 % | 45 % | 10 % |

| Meilleure maîtrise du joueur | Disciple | Expert | Maître |
|---|---|---|---|
| Aucune ou Initié | 85 % | 15 % | 0 % |
| Adepte | 60 % | 35 % | 5 % |
| Maître | 35 % | 45 % | 20 % |
| Unité | 20 % | 45 % | 35 % |

### Départ *(choix par défaut)*
Il s'en va s'il reste 5 minutes à plus de 128 blocs de tout joueur, ou après une journée de jeu sans combat, hors de vue. Ceux qui viennent d'un œuf ou d'une commande ne partent jamais, comme aujourd'hui.

### Ce que voit le joueur
- **Tenue** : clair et or pour l'orthodoxe, gris-vert pour le non orthodoxe, noir et rouge pour le démoniaque, toile brune et chapeau de paille pour l'ermite. Le niveau se lit aux ornements. **Des images seront montrées avant d'intégrer.**
- **Armure** *(01/01/2027)* : certains portent une armure sans secte au lieu de la tenue de leur voie, et peuvent en laisser une pièce : voir `armures.md`. Les pillards et ceux qui habitent un village n’en portent pas.
- **Nom** : la voie, le niveau et le caractère, dans la couleur de la voie, visible à moins de 16 blocs. Par exemple « Expert démoniaque, fourbe ».
- Le caractère « agressif » devient « fougueux » : il décrit sa façon de se battre, pas s'il attaque le premier.

## Découpage

| Élément | Rôle |
|---|---|
| `data/ctdmod/ctdmod/cultivator_path/*.json` | Une voie : couleur, tenue, brume, chance d'attaquer à vue, voies ennemies, chances de jour et de nuit, niveaux en plus, armes préférées, armures portées (`armour`) |
| `combat/foe/path/CultivatorPath` | Lit une voie, dans un registre |
| `combat/foe/WanderingCultivator` | Retient sa voie, son agressivité et son compagnon ; ses cibles viennent de sa voie |
| `combat/foe/StrikeBackGoal`, `FollowElderGoal` | Riposter puis abandonner, défendre son compagnon ; suivre son aîné |
| `combat/foe/world/ArrivalRules` | Lit `cultivator_arrivals/default.json` : rythme, distances, plafond, chances de niveau, départ |
| `combat/foe/world/CultivatorArrivals` | Choisit quand, où et qui |
| `combat/foe/world/Visit` | Le temps que reste un Cultivateur venu de lui-même |
| `client/combat/foe/`, `client/particle/MistParticle` | Tenue, chapeau, nom ; brume |
| `tools/outfits/cultivators.py` | Fabrique les tenues |

`CultivatorArrivals` choisit, `WanderingCultivator` ne sait pas d'où il vient. Un camp ou un village pourra donc poser les siens, avec leur voie et leur niveau, sans rien y changer.

## Extensibilité
Une autre voie : un JSON, une tenue et sa traduction, sans code.

## Hors périmètre
Camps, villages, dialogues, commerce, réputation auprès des voies, nouveau butin, équilibrage des dégâts, Cultivateurs à l'arc.

## À savoir
- Le niveau Unité devient accessible en survie, sauf pour la **Moisson (faux)** : son épreuve demande deux autres Cultivateurs dans le combat, ce qui restera très rare avant les camps.
- Vaincre un paisible rapporte autant de maîtrise et de butin qu'un agressif, tant qu'il n'y a pas de réputation.
- Les Cultivateurs des mondes actuels deviennent non orthodoxes et agressifs : ils se comportent comme avant.

## Critères de validation
- Tests, sans hasard : chaque voie face à un joueur, riposte, abandon, compagnon, orthodoxe contre démoniaque, ermite à l'écart, passant jamais blessé, chances de niveau et de voie pour un tirage donné, lieux refusés, plafond, départ, anciennes sauvegardes.
- Commandes : `/ctd dev foe <niveau> <style> [caractère]` accepte aussi une voie ; `/ctd dev arrival` fait venir un Cultivateur tout de suite, selon les vraies règles.
- En jeu : on reconnaît un démoniaque de loin, et on peut passer à côté d'un orthodoxe sans combat.
