# Saisons et ciel

Première version : quatre saisons et un évènement du ciel, la pluie d'étoiles. Paquet `season`, rendu dans `client/season`.

## Le calendrier

- Une saison dure **8 jours** (`SeasonSettings.DAYS`) : printemps, été, automne, hiver. Surface seulement.
- Il suit l'âge du monde, pas l'heure du jour : `/time set` et `doDaylightCycle` n'y changent rien, une nuit dormie compte.
- `Seasons` le garde avec le monde (`SkyCalendar`) et l'envoie aux joueurs (`CalendarPayload`).

## Ce qui se voit

- Couleurs de l'herbe et des feuilles (`SeasonColors`) : chaque arbre a son or, son orange ou son rouge en automne ; givre en hiver ; les sapins restent verts. Les terres chaudes ne changent pas.
- Le dernier quart d'une saison glisse vers la suivante en quatre pas ; la couleur gagne le pays à partir du joueur (`SeasonClient`).
- Dans l'air (`SeasonAir`) : pétales, lucioles les nuits d'été (particule `firefly`), feuilles mortes, flocons.
- En hiver, la pluie des terres douces tombe en neige (`WinterSkyMixin`). C'est une image : rien ne se pose, le monde n'est jamais modifié.

## Les herbes

| Saison | Élément favorisé (× 1,5) | Les autres |
|---|---|---|
| Printemps | Bois | × 1 |
| Été | Feu | × 1 |
| Automne | Métal | × 1 |
| Hiver | Eau | × 0,6 |

La Terre, au centre, n'a pas de saison à elle. Sous un toit, même de verre, une herbe ne sent rien. Les cultures ordinaires de Minecraft ne changent pas.

## Pluie d'étoiles

- Une nuit claire sur huit, pendant 5 minutes ; la pluie ou l'aube l'arrête.
- Méditer à ciel ouvert donne deux fois plus de Qi.
- Une étoile tombe près de chaque joueur toutes les 50 s environ, à 12-36 blocs, et laisse un **Éclat d'Étoile** marqué par un pilier de lumière. Elle ne casse rien.
- Un éclat donne cent ans à une herbe.

## Essayer

`/ctd season spring|summer|autumn|winter`, `/ctd stars`, `/ctd stars fall`.
