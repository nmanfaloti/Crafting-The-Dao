# Le Sceau des Quatre Saisons

Les quatre essences divines réunies en un seul objet. Paquet `season/seal`, nombres dans `SealSettings`, tests dans `SeasonsSealGameTests`. Modèle : `tools/models3d/seasons_seal.py`.

## Le fabriquer

Jeter les quatre essences au sol, à 3 blocs ou moins l'une de l'autre, à ciel ouvert. Elles montent, tournent de plus en plus vite et, après 8 secondes, le sceau naît (`SealForging`). Une essence de chaque est utilisée. En reprendre une en route arrête tout, sans rien perdre. L'infobulle des essences le laisse deviner.

## S'en servir

| Geste | Effet |
|---|---|
| Accroupi + clic droit | bête suivante : son visage passe devant, la perle prend sa couleur |
| Clic droit bref | appelle la bête |
| Clic droit maintenu 3 s | amène sa saison sur le monde |

Près de la barre d'objets, quatre cases montrent la bête choisie et celles qui se reposent (`SealOverlay`).

| Bête | Ce que fait son esprit | Repos |
|---|---|---|
| Dragon | 10 s, 8 blocs : soigne 1,5 point par seconde, ralentit fort les ennemis, fait pousser les plantes | 60 s |
| Oiseau | emporte 5 s là où l'on regarde ; 5 dégâts et du feu sous lui ; atterrissage en douceur. S'accroupir pour descendre | 40 s |
| Tigre | charge sur 20 blocs : 14 dégâts, ou deux fois l'attaque du joueur si c'est plus, une fois par ennemi | 25 s |
| Tortue | 8 s, dôme de 5 blocs : repousse les ennemis, arrête leurs projectiles, −60 % de dégâts pour les alliés dedans | 60 s |

Dans sa saison, une bête se repose deux fois moins longtemps.

En vue de dos, la caméra recule à 11 blocs quand on vole sur l'oiseau : on le voit en entier et on voit où il va. La tortue descend se coucher sur son dôme (`SealSpiritEffect`).

## Changer la saison

Dans l'Overworld seulement. Un sceau ne peut le faire qu'une fois jusqu'à la fin de la saison amenée, pour tout le monde (`Seasons.turn`) : deux joueurs ne peuvent pas se battre à coups de saisons. `/ctd season` lève cette attente.

## À savoir

- Les autres joueurs sont des alliés, sauf s'ils se sont battus avec le porteur.
- Le sceau reste à son porteur après la mort (`SealKeeping`).
- L'esprit (`SealSpirit`) n'est jamais enregistré et part avec qui l'a appelé.
- Chaque sceau garde ses propres repos : en faire un second demande quatre autres essences.

## Essayer

`/give @s ctdmod:seasons_seal`, ou les quatre essences : `azure_essence`, `vermilion_essence`, `white_essence`, `black_essence`.

L'équilibrage et le jeu à plusieurs n'ont pas encore été essayés.
