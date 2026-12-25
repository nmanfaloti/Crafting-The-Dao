# Spec : Styles de combat

Statut : décisions validées le 2026-12-25 (QCM). Complète `combat.md`.

## Objectif
Des façons de se battre plus dynamiques, à apprendre. Le combat de `combat.md` reste la base **sans style** et ne change pas.

## Décisions

| Sujet | Choix |
|---|---|
| Premier style | Hirondelle (épée) |
| Apprentissage | Un manuel à lire (clic droit maintenu), consommé, appris pour toujours. Chaque style demande un royaume minimum |
| Obtenir un manuel | Coffres de structures (rare)  ; parfois lâché par un cultivateur errant qui suit le style |
| Technique | Touche V. Coûte un repos et un peu de Qi ; un Mortel peut la faire sans Qi |
| Changement | X maintenue (modifiable ; G est déjà le monde intérieur) ouvre une roue des styles appris pour l'arme en main, même en combat, entre deux coups |
| Parade réussie | Un éclat bien à elle, là où les lames se touchent |
| Autres styles | Lance : base sobre puis Dragon errant. Gantelets : base sobre puis Huit Extrêmes |
| Dégâts | Inchangés : un coup vaut toujours les dégâts de l'arme |

## Comportement attendu
- Un style appartient à un type d'arme. Sans style choisi, ou avec une arme d'un autre type, on se bat comme dans la base.
- Les mouvements qu'un style n'a pas (déviations, brisé, victime d'une exécution…) viennent de la base de son arme.
- Changer de style ne coupe pas un coup en cours : il prend effet au suivant.
- **Technique (V)** : un coup propre au style, qu'on ne peut ni garder ni dévier, seulement esquiver. Sans style, V invite à en apprendre un. Accroupi + V est réservé au pouvoir des futures armes divines ; aucune arme actuelle n'en a.
- **Manuel** : inutile à qui connaît déjà le style ou n'a pas le royaume ; il le dit et n'est pas consommé. Un seul objet pour tous les styles, le style est écrit dedans.
- **Roue** : une part par style appris pour l'arme en main, plus « Sans style ». On vise avec la souris, on relâche la touche pour choisir. Le jeu continue derrière.
- **Éclat de parade** : une étoile claire à branches, différente de la croix et de l'anneau des signaux, moins d'un tiers de seconde, taille limitée à l'écran.
- Le choix est gardé à la mort et à la déconnexion.

### Hirondelle (épée)
Vif et aérien, on entre et on sort. Épée à une main au-dessus de la tête, la main gauche vise l'ennemi.

| Coup | Geste | Déplacement |
|---|---|---|
| 1. Piqué | Pointe droite, longue fente | en avant |
| 2. Rase-herbe | Accroupi, coupe à plat aux genoux | un peu en avant |
| 3. Envol | Coupe remontante, finit debout sur une jambe | un peu en avant |
| 4. Repli | Bond en arrière en coupant | en arrière |
| 5. Plongeon | Saut, pointe, réception très basse | loin en avant |
| Lourd | Saut, coupe de haut en bas, réception sur un genou | en avant |
| Technique : Traversée | Quatre coups : coupe à plat en entrant, coupe remontante qui l'emporte en l'air, tour complet lame tendue, puis il traverse la cible et finit derrière elle ; les entailles s'ouvrent juste après, seulement sur ceux qu'il a touchés | 4,5 blocs |

### Lance, sans style
Spectaculaire plutôt que réaliste (démonstration, manhwa) : grand balayage, retour du sol vers le ciel, tour complet sur soi-même, saut et hampe qui s'abat au sol. Lourd : bond, une seule main au bout de la hampe. Garde avec la hampe en travers. À deux mains, la main gauche glisse sur la hampe mais ne la quitte jamais : c'est le bras droit qui ramène la lance si elle est trop loin.

### Dragon errant (lance)
Six coups : montée sur une jambe, salto et hampe au sol, balayage à ras de terre, estoc d'une main en vol, tour complet en l'air, plongeon de très haut. Coup lourd : dos tourné, puis volte-face d'une main. Technique : quatre coups : ruée à plat qui s'arrête sur la première cible, montée du sol au ciel, tour complet en l'air, salto très haut et hampe qui s'abat ; le sol se fend loin devant, jusqu'à 8,7 blocs. Chaque secousse blesse ceux qui sont dessus au moment où elle arrive, comme un coup de l'arme ; elle ne se pare pas, elle s'esquive. Une personne n'est touchée qu'une fois par le coup final et les secousses. Alliés, animaux et gens derrière un mur sont épargnés.

### Gantelets, sans style
Un gant à chaque main. Direct gauche au visage, droit au ventre, remontant gauche, saut et poing droit de tout le corps. Lourd : les deux poings depuis la hanche. Garde : les deux avant-bras debout devant le visage.

### Huit Extrêmes (gantelets)
Très bas et très près ; la force vient du pied qui frappe le sol.

| Coup | Geste | Déplacement |
|---|---|---|
| 1. Le ciel tombe | Le bras monte et s'abat avec le pied | en avant |
| 2. Paume | Bond au ras du sol, la paume gauche monte sous le menton | loin en avant |
| 3. Épaule | Collé à l'ennemi, sans élan | en avant |
| 4. Les bras s'ouvrent | Un poing devant, l'autre derrière | presque sur place |
| Lourd | Une jambe levée, le pied fend la terre et le poing suit | en avant |
| Technique : Séisme | Un grand bond et tout le corps s'abat, poing et pied ; la paume monte du sol au ciel ; l'épaule percute ; un tour en l'air et les deux bras s'ouvrent d'un coup | 2,5 blocs |

Les poings ne laissent que deux traits fins, et un choc blanc sur l'ennemi au lieu d'une entaille.

Séisme se voit de loin : le sol se fend et projette ses morceaux au premier et au dernier coup, une onde d'air part devant la paume, l'épaule et les bras. Aucun bloc ne change. Les fentes sont sèches avec une arme sans lumière, sinon elles brillent de la couleur du rang. Ces effets sont écrits dans le mouvement (`shocks`, `swings`), donc réutilisables par les autres styles.

## Découpage

| Élément | Rôle |
|---|---|
| `data/ctdmod/ctdmod/combat_style/<arme>/<style>.json` | Un style. Son dossier dit de quelle arme il est |
| `assets/ctdmod/combat_anim/<arme>/<style>/` | Ses mouvements ; ceux qui manquent sont pris dans `<arme>/` |
| `combat/style/CombatStyles` | Style de base d'un objet, styles d'une arme |
| `combat/style/PlayerStyles` | Styles appris et choisis d'un joueur |
| `combat/action/TechniqueAction` | La technique d'un style |

Champs d'une technique : `through` (traverse ou s'arrête sur la première cible) et `then` (coups qui partent d'eux-mêmes, avant ou après la ruée). Effets d'un mouvement (`shocks`) : `quake` (sol fendu), `wave` (onde d'air), `crescent` (grand arc). `slashes` : taille des entailles qui se croisent sur ceux que le coup touche. `tremors` : sol qui blesse à la fin d'une technique, aux mêmes moments et places que ses `quake`. `draw` : déplacement pendant l'élan d'un coup. Dans un mouvement, `fists` dit quelles mains frappent (`r`, `l`, `rl`).

Manuels : 8 % de chance dans les coffres de donjon, temple de la jungle, pyramide du désert, cité antique, bibliothèque de forteresse et récompense rare des salles d'épreuves.

## Extensibilité
Un autre style : un JSON, ses mouvements, sa traduction. Pas de code.

## Hors périmètre
Niveaux de maîtrise, équilibrage.

## Étapes
1. Hirondelle jouable, choisi par `/ctd dev style`.
2. Manuel, roue, éclat de parade.
3. Styles de la lance et des gantelets.

## Critères de validation
- Tests : temps des mouvements égaux à ceux du JSON, mouvements absents pris dans la base, bond en arrière, technique qui traverse sans passer un mur, repos de la technique, choix gardé à la mort, base inchangée.
- En jeu : la position se reconnaît d'un coup d'œil, en 1re et en 3e personne.
