# Spec : Dagues et style Cent Griffes

Statut : première version, à valider en jeu. Les détails et les chiffres marqués *(choix par défaut)* n'ont pas fait l'objet d'un QCM. Complète `combat.md`, `combat-styles.md` et `combat-depth.md`.

## Objectif
Une arme de contact : les deux mains n'arrêtent pas de se relayer, collées à la cible, puis tout s'arrête net quand les deux lames restent plantées. Coups très rapides, portée courte, corps bas.

## La paire
- Un seul objet, une dague dans chaque main : lame vers le haut dans la main droite, lame sous le poing dans la gauche.
- En combat ou non, à la première personne (une dague de chaque côté de l'écran) comme vue de l'extérieur, sur le joueur et sur les cultivateurs.
- Un objet dans la main secondaire (torche, bouclier) prend la place de la dague gauche *(choix par défaut)*.
- Chaque lame laisse quelques fils fins côte à côte, une traînée par main. Pas de pierres ni de séisme.

## Sans style
| Coup | Geste |
|---|---|
| 1 | la droite coupe le ventre, de l'extérieur vers l'intérieur |
| 2 | la gauche part quand la droite finit : un crochet au cou, la pointe devant |
| 3 | les deux ensemble, en croix, bras jetés ouverts |
| 4 | très bas, la droite sous les bras de la cible |
| 5 | un petit saut, les deux lames plantées d'en haut, puis plus rien ne bouge |

- Coup lourd : les bras en ailes derrière soi, un bond au ras du sol, les deux lames se ferment en ciseaux.
- Contre : on passe sous le bras, la gauche ouvre les côtes au passage.
- Fins : Envol (les deux lames du sol au ciel), Rejet (double estoc puis coup de pied), Balayage (un tour au ras du sol).
- En l'air : croix, salto avec les lames, puis chute les deux lames devant.
- Exécution : saut contre la poitrine, lames dans les épaules, long silence, arrachage.

## Cent Griffes (style appris, royaume 2)
Garde presque à quatre pattes, une main au sol, l'autre lame en arrière.

| Coup | Geste |
|---|---|
| 1 | un bond, tout le corps derrière la pointe gauche |
| 2 | la droite part pendant que la gauche revient |
| 3 | deux coupes croisées, d'en haut jusqu'au sol |
| 4 | les deux lames côte à côte, comme une patte, du sol au ciel |
| 5 | lames plantées, 0,4 s sans bouger, puis arrachées en ouvrant les bras : une seconde blessure, et les coupes s'ouvrent toutes ensemble |

- Coup lourd : une **mâchoire**. Une lame levée, l'autre au ras du sol, pointes vers la cible ; on bondit, elles se referment sur elle d'en haut et d'en bas, un souffle sans bouger, puis on les arrache sur les côtés. Deux blessures de 0,8 fois l'arme, les lames toujours devant soi *(choix par défaut)*.

### Technique (V) : Cent Griffes
- Cinq coupes des quatre côtés de la cible, un pied sur elle, un salto par-dessus, et la chute les deux lames devant, en 0,9 s.
- Vu par les autres, le corps tourne autour de la cible ; le joueur, lui, ne quitte pas sa place : il peut être touché là où il est.
- Cinq fois 0,4 fois l'arme, puis 1 fois pour la chute. Repos 6,5 s, 3 % du Qi *(choix par défaut)*.

### Technique secrète (V maintenu) : Sept Ombres
- Pendant 6 s, chaque coup qui touche laisse une ombre de soi, immobile dans la pose de ce coup, à un endroit différent autour de la cible. Sept au plus. Le jour baisse un peu à chacune, reste noir pendant leur ruée, et revient d'un coup quand elles frappent.
- V maintenu de nouveau, ou la fin du temps : les lames se ferment, toutes les ombres traversent la cible en même temps, et toutes les coupes s'ouvrent au même instant.
- Les sept ensemble : 3,5 fois l'arme et 45 de posture ; chacune en fait un septième *(choix par défaut)*. Repos 20 s, 8 % du Qi.
- Une ombre dont la cible est morte prend l'ennemi le plus proche à moins de 12 blocs. S'il n'y a pas d'ombre, V ne fait rien et la fin du temps ne force aucun geste.
- Un cultivateur s'en sert aussi : son geste final est annoncé par l'éclat doré, 0,5 s avant.

## Dans les données
- Un coup peut arracher (`tear`) : c'est un `feat`, réutilisable par une autre arme.
- Les ombres sont un `boon` (`shadows`).

## Limites
- Les coups des ombres ne se gardent pas, ils s'esquivent.
- Un allié qui arrive pendant les 6 s ne voit pas les ombres déjà laissées ; il voit les suivantes et le geste final.
- Dégâts non équilibrés : ce sera fait avec les bonus de royaume.

## Tests
`DaggersGameTests` : deux dagues dans chaque mouvement, arrachage, glissade, technique en six blessures, ombres laissées, plafonnées, envoyées ensemble, fin du temps, cultivateur, et accord entre les chiffres et les mouvements.
