# Conseils de pros pour nos sectes

Ce fichier garde ce que les pros font, et où c'est dans notre code.

| Conseil | Source | Chez nous |
|---|---|---|
| Un temple chinois suit un axe : porte, cour, salle, cour, salle plus grande. | [Temple Zhihua, université de Chicago](https://caea.lib.uchicago.edu/dcadp/en/zhihuasi/architecture) | Portail, esplanade, grand hall et salle des ancêtres sont sur le même axe (`SectGrowth`, module `place`). |
| Chaque salle a sa cour, avec deux bâtiments plus petits face à face. | [Même source](https://caea.lib.uchicago.edu/dcadp/en/zhihuasi/architecture) | Petites cours collées aux bâtiments (`SectGardens`). La symétrie gauche et droite n'est pas encore faite. |
| Sans routes, une ville générée semble décousue. Chaque maison doit être reliée au plus près, en évitant les pentes. | [Étude du concours de villages générés GDMC](https://arxiv.org/pdf/2103.14950) | Une allée par porte, avec réparation automatique (`SectRoads`). |
| Trop espacé, c'est vide. Trop serré, avec des allées d'un bloc, on étouffe. | [Même source](https://arxiv.org/pdf/2103.14950) | 4 blocs entre deux bâtiments, allées de 2 à 5 blocs, densité cible par zone. |
| S'adapter au terrain au lieu de tout aplatir. | [Même source](https://arxiv.org/pdf/2103.14950) | Seule la parcelle est aplanie, avec talus, murs de soutènement et escaliers. |
| Grouper les bâtiments par quartier et poser les plus importants d'abord. | [Même source](https://arxiv.org/pdf/2103.14950) | Coeur, anneau interne, ville, champs. |
| Donner un rôle à chaque quartier et garder les murailles pour la fin. | [Guide de ville médiévale, Planet Minecraft](https://www.planetminecraft.com/blog/tips-for-building-a-medieval-town/) | Les murs se tracent après les bâtiments et avancent avec eux. |
| Un chemin mélange plusieurs blocs, il n'est jamais uni. | [Idées de chemins, minecraft.net](https://www.minecraft.net/en-us/article/five-simple-path-designs) | Pavé mélangé au coeur, pierre et gravier autour, terre en ville. |

## Nos réglages

* Écart entre deux bâtiments : `GAP` dans `SectGrowth`.
* Densité minimale, cible et maximale : `DENSITY` dans `SectGrowth`.
* Quelle annexe va avec quel bâtiment : `ANNEXES` dans `SectGardens`.
* Dessin des annexes : `annexes.py`.
