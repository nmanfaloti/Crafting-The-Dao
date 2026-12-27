# Spec : Mont Hua, deuxième version (style, arts, chef, monde)

Statut : **validée le 2026-12-27. Les 6 lots sont codés, à essayer en jeu.** Fait suite à l'essai en jeu du 2026-12-27. Remplace les arts et le combat du chef de `sect-arts-mont-hua.md` et `sect-leaders.md`. Le Mont Hua sert de modèle aux neuf autres sectes.

## Retours de l'essai
- Attaques sans intérêt ou recyclées d'une secte à l'autre ; tigres laids.
- Les zones tombent au hasard, sans viser personne.
- Trop d'attente entre l'annonce et le coup.
- Combat du chef plat : ni grosse attaque, ni moment où il faut reculer et esquiver.
- Il manque des styles d'épée propres aux sectes.

## Lot 1 : visée et rythme, pour toutes les sectes
- Chaque frappe d'une zone vise un joueur là où il est au moment de son annonce, puis se fige. Rester = touché, bouger = évité. Avec plusieurs joueurs, les frappes se partagent entre eux.
- Annonce : 0,5 s en général, 0,8 s pour une grosse attaque, 1,2 s pour un ultime. Les frappes d'une série se suivent toutes les 0,15 à 0,3 s.
- Une cible qui bouge sans arrêt n'est pas touchée : à vérifier par un test.

## Lot 2 : le style des Vingt-quatre épées du prunier
Pour les membres et pour les joueurs (manuel de style). Coups nouveaux, traînées de lame en pétales.
- **Enchaînement, 5 coups :** deux coupes rapides croisées, une piquée, un tour sur soi, une taille montante qui ouvre une fleur.
- **Coup chargé :** estoc avec un pas de 5 blocs ; la fleur éclate au bout de la lame.
- **V, « La branche ploie » :** pas de côté, l'épée dévie, puis trois piqûres au même endroit.
- **V maintenu, « Le prunier fleurit en hiver » :** disparaît en pétales et frappe cinq fois depuis cinq côtés.

## Lot 3 : ses arts de Qi, refaits et liés à l'épée
| Art | Rang | Ce qui change |
|---|---|---|
| Croissant de pétales | disciple | Gardé, réservé au Mont Hua |
| Traversée des pétales (remplace la Bourrasque) | expert | Il devient un courant de pétales, traverse la cible et réapparaît derrière elle ; la coupe éclate juste après |
| Vingt-quatre floraisons | maître | Vingt-quatre coups d'épée à distance : chaque fleur s'ouvre sous le joueur visé, la dernière est géante |

## Lot 4 : le combat du chef
- **Phase 1, monde normal, 100 à 65 % :** duel à l'épée. Enchaînements de 4 à 6 coups aux rythmes variés, à parer ou à esquiver ; il fonce, disparaît, réapparaît dans le dos.
- **Passage, à 65 % :** il plante son épée, les pétales couvrent l'écran, tout le monde dans l'arène se retrouve dans son monde.
- **Phase 2, 65 à 30 % :** duel, coupé de phases d'esquive de 8 à 10 s où il est intouchable. Il s'élève et enchaîne lames qui balaient au ras du sol (sauter), cercles qui se ferment (sortir), rayons croisés (passer entre). Il retombe essoufflé 3 s : c'est le moment de frapper.
- **Phase 3, sous 30 % :** le ciel devient rouge, la zone sûre rétrécit, des pétales tranchants couvrent des parts du sol. Il se dédouble en deux images qui frappent en décalé. Ultime : l'Immortel abaisse son épée trois fois de suite, sur des bandes différentes.
- **Contre-attaques :** boire ou manger déclenche une pique immédiate ; fuir loin, une traversée ; frapper sans arrêt, une déviation suivie d'une riposte.
- Jamais deux fois la même attaque de suite, jamais plus de 2 s sans rien faire.

## Lot 5 : son monde
- Sommet d'une montagne au-dessus d'une mer de nuages, ciel bleu et rose, pétales dans le vent, cerisier géant. Ciel et nuages en shader ; sol et arbre réels, pour s'y battre.
- Dimension à part, une place par combat, barrière invisible au bord. On ne peut ni casser ni poser de blocs.
- Mort normale : les objets apparaissent là où le combat a commencé. Fin du combat, déconnexion ou plus personne en vie : chacun revient à sa place de départ.
- Fait de façon générale : chaque chef de secte pourra avoir son monde.

## Lot 6 : le tigre des Peng
Vrai modèle 3D sculpté et animé, qui court et bondit, dessiné par shader comme le dragon.

## Attaques recyclées, à remplacer secte par secte ensuite
- **Croissant volant :** Mont Hua, Wudang, Peng, Démon Céleste. Seul le Mont Hua le garde.
- **Onde en cercle :** cloche des Shaolin, soleil noir, glas.
- **Géant à l'épée :** Namgung et chef du Mont Hua. Seul le chef le garde.
- **Cercles au sol puis explosion :** Taoïstes, Namgung, Tang, Démon Céleste.

Règle : une forme d'attaque appartient à une seule secte. Experts et maîtres sont tous à revoir.

## Critères d'acceptation
- Un joueur immobile est touché par chaque zone ; un joueur qui bouge peut toutes les éviter.
- Chaque attaque du chef peut être évitée ou parée.
- Personne ne reste coincé dans le monde du chef, même après une déconnexion ou un arrêt du serveur ; aucun objet perdu.

## Retour du 2026-12-27 : pas de figure humaine dessinée
Aucune silhouette d'homme peinte dans une attaque. Tout géant ou double est un hologramme de celui qui lance l'art : son skin, sa tenue, son arme et une pose de son style (`client/vfx/Hologram`). Appliqué à l'Immortel et aux doubles du Mont Hua, à l'Empereur des Namgung et au général des Taoïstes.
