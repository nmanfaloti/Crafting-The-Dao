# Spec : Profondeur du combat

Statut : les dix idées validées le 2026-12-26 (« fait de 1 à 10 dans l'ordre »). Les détails marqués *(choix par défaut)* n'ont pas fait l'objet d'un QCM. Complète `combat.md` et `combat-styles.md`.

## Objectif
Récompenser la lecture du combat, donner plus de choix au joueur et rendre chaque adversaire différent. Les coups de base, la garde et le mannequin ne changent pas. Les dégâts non plus : un coup vaut toujours les dégâts de l'arme.

## Groupe 1 : sensations

### 1. Contre
- Après une déviation, le clic gauche donne pendant 0,7 s le **contre** du style, au lieu du premier coup de l'enchaînement.
- Très rapide, il pèse 30 sur la posture et coupe le geste d'un ennemi du mod touché.
- Un geste par style : épée, Hirondelle, lance, Dragon errant, gantelets, Huit Extrêmes.
- Un ennemi brisé par la déviation s'exécute : l'exécution passe avant le contre.

### 2. Esquive parfaite
- Un coup qui aurait touché dans les 4 premiers ticks de l'esquive, là où elle a commencé.
- Les ennemis à 8 blocs ralentissent trois fois pendant 0,9 s : ceux du mod dans leurs gestes, ceux de Minecraft dans leur marche. Le temps du monde ne change pas, pour ne pas gêner les autres joueurs.
- Une image du joueur reste sur place et s'efface. Le prochain coup pèse 1,5 fois plus sur la posture, pendant 2 s.
- Entre joueurs : l'image et le bonus, sans ralenti *(choix par défaut)*.

### 3. Impact
- Coup lourd, contre, posture brisée, exécution : le geste des deux corps s'arrête un court instant, la vue tremble un peu, un son grave.
- Seulement à l'image : rien ne s'arrête sur le serveur. Réglable, et le tremblement suit l'option d'accessibilité du jeu.

## Groupe 2 : choix

### 4. Deux techniques
- V appuyé : la première. V maintenu 0,3 s : la **technique secrète**, plus forte. Repos à part (20 s), 8 % du Qi. Le repos est aussi à part pour chaque style.
- La première sert à attaquer ; la secrète change la façon de se battre pendant un moment.

| Style | Technique secrète | Effet |
|---|---|---|
| Hirondelle | Nuée d'Hirondelles | Double tour d'épée autour de soi, puis 8 hirondelles pendant 6 s : chaque esquive parfaite en envoie 3 sur l'attaquant (0,8 fois l'arme chacune). À la fin, les 8 plongent sur les ennemis à moins de 14 blocs (0,6 fois) |
| Dragon errant | Le Dragon s'envole | Saut de 15 blocs, intouchable, puis chute sur la cible avec un dragon de Qi. 3 fois l'arme au centre, 1,5 fois jusqu'à 7 blocs ; projette en l'air |
| Huit Extrêmes | Corps de Montagne | 5 s : ni recul ni perte de posture, dégâts reçus divisés par 2. Chaque coup reçu charge les poings (6 au plus, +25 % chacun). À la fin, ou en rappuyant V maintenu, une paume rend tout : 2 fois l'arme et trois séismes, jusqu'à 5 fois |

- Un ennemi Maître s'en sert aussi, après la moitié de sa vie.
- Une technique dit dans ses données ce qu'elle laisse (`boon`) et si elle passe par le ciel (`leap`) : une nouvelle s'ajoute sans toucher au reste.
- Les chiffres sont des *(choix par défaut)*.

### 5. Finir un enchaînement
- Maintenir le clic après des coups légers donne une fin au lieu du coup lourd.

| Après | Fin | Effet sur qui la reçoit sans garde |
|---|---|---|
| 1 coup | coup lourd habituel | — |
| 2 coups | Envol | projeté en l'air |
| 3 coups | Rejet | repoussé loin |
| 4 coups et plus | Balayage | tous ceux autour, renversés |

- Se charge comme le coup lourd. La résistance au recul compte : le mannequin ne bouge pas.
- Projeté en l'air, on ne peut ni frapper, ni se garder, ni esquiver : un ennemi du mod jusqu'au sol, un joueur jusqu'au sol aussi mais 1,5 s au plus. Un joueur ne l'est que par un vrai Envol, pas par les petits soulèvements.

### 6. Combat aérien
- Après un Envol qui touche, **Espace** suit la cible en l'air (0,8 s pour appuyer).
- En l'air, trois coups légers au plus : ils retiennent les deux corps en hauteur. Le clic maintenu écrase la cible au sol.
- Pas de dégâts de chute pour qui a suivi. Un ennemi du mod en l'air ne peut rien faire.

### 7. Duel de lames
- Deux coups lourds (ou fins) qui se rencontrent de face : les armes se bloquent 2 s au plus.
- Un anneau se referme sur un cercle : cliquer au bon moment pousse, cliquer à côté fait céder. Trois d'avance gagnent aussitôt.
- Le perdant perd 45 de posture et recule. À égalité, les deux reculent.
- Le second coup doit être en train de tomber, ou armé depuis 4 ticks au plus : on ne bloque pas en gardant un coup chargé d'avance.
- Quatre temps, un tous les 10 ticks. Un ennemi clique juste selon son niveau : 35 %, 60 % ou 80 % des temps. Le mannequin ne pousse jamais.
- Pendant le blocage, personne d'autre ne peut toucher les deux.
- Un coup lourd doré d'un ennemi peut donc aussi se bloquer par un coup lourd.

## Groupe 3 : adversaires

### 8. Caractères
Tirés au sort, écrits dans le nom.

| Caractère | Façon de se battre |
|---|---|
| Agressif | souffle court, longs enchaînements, préfère frapper que se défendre |
| Patient | attend en garde, dévie et riposte, punit un coup dans le vide |
| Fourbe | feint : arme un coup **sans éclat**, l'arrête et en donne un autre |

- Un éclat ne ment jamais : une feinte n'en a pas.
- Le caractère module le niveau, il ne le remplace pas. Les Cultivateurs d'avant et ceux de la commande sans précision n'en ont aucun.

### 9. Groupe
- Contre une même cible, un seul Cultivateur attaque à la fois, deux à partir de quatre. Les autres tournent autour, plus loin, répartis de tous côtés.
- Le tour passe après chaque attaque. Se défendre et riposter restent toujours permis.
- Qui n'arrive pas à frapper en 4 s laisse son tour.

### 10. Maître en deux phases
- À la moitié de sa vie, une seule fois : il s'arrête 1,5 s, repousse ceux qui sont près et trempe son arme dans une flamme jusqu'à la fin du combat. Rien ne le touche pendant.
- La flamme est une flamme céleste ou terrestre, toujours la même pour un même Maître, à la moitié de sa force. Elle s'éteint quand le combat cesse.
- Ensuite : souffle divisé par deux, plus de coups annoncés, et la technique secrète de son style.

## Découpage

| Élément | Rôle |
|---|---|
| `combat/Opening`, `Openings` | Ce qu'un joueur a gagné pour un instant : contre, élan, poursuite |
| `combat/Evasion` | L'esquive parfaite |
| `combat/Impact`, `client/combat/ImpactFelt` | Le poids des grands coups |
| `client/combat/anim/Pace` | Le temps d'un geste : arrêté, ralenti, rattrapé |
| `client/combat/Afterimage` | L'image qui reste |
| `combat/style/Ender`, `AerialProfile` | Fins d'enchaînement et coups en l'air, dans le JSON du style |
| `combat/Aftermath`, `action/TossedAction` | Ce qu'un coup fait au corps de qui le reçoit |
| `combat/Flight`, `action/ChaseAction` | Suivre quelqu'un en l'air et y rester |
| `combat/Clash`, `action/ClashAction`, `client/combat/ClashHud` | Le duel de lames |
| `combat/foe/Temperament`, `DuelTraits` | Caractère, et ce qu'il fait du niveau |
| `combat/foe/DuelTurns` | À qui le tour d'attaquer |
| `action/FeintAction`, `action/RouseAction` | La feinte, et le Maître qui allume son arme |

## Hors périmètre
- Équilibrage des dégâts, apparition naturelle, maîtrise d'un style et exécutions selon la flamme (idées 11 et 12).

## Critères de validation
- Un test automatique par règle ci-dessus ; les temps des JSON suivent ceux des animations.
- En jeu : `/ctd dev bag [vie]` pose un ennemi qui n'attaque, ne se garde et ne se déplace jamais de lui-même, mais qui subit tout : recul, projection en l'air, posture brisée, exécution (1000 PV sans nombre, 1024 au plus).
- En jeu : `/ctd dev foe <niveau> <style> [caractère] [voie]` (`aggressive`, `patient`, `cunning` ; `orthodox`, `unorthodox`, `demonic`, `hermit`), `/difficulty easy`, `/gamemode survival`.
