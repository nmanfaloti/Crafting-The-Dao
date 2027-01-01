# Lieu secret caché par une formation

![Vu de loin : un mur griffé](images/voile-ferme.png)
![Vu de près : le passage](images/voile-ouvert.png)

Code : `salle_voilee()`, `tunnel()`, `gouffre()` dans [pieces.py](../../tools/sectes/familles/pieces.py) ; `voile()` et `puits()` dans [batir.py](../../tools/sectes/familles/batir.py).

## Le parcours en sept temps

Un secret n'est pas un couloir vers une salle. Chaque étape change de taille, de lumière ou de matière.

1. **Sentier** : 3 de large, terre et mousse, sans lampe. Il quitte une vraie rue et longe l'eau.
2. **Grotte** derrière le dernier rideau de la cascade. Elle a l'air vide.
3. **Indice** : un objet, jamais une marque sur le mur. Chez les Namgung, un coussin de méditation tourné vers la paroi. (Les griffures des Peng se voient trop.)
4. **Voile** : le mur est une illusion de la formation. On marche dedans.
5. **Salle du cœur** : ronde, rayon 8, quatre stèles à feu, le cœur de formation gravé au sol.
6. **Gouffre** : lac noir, pont de 5 de large, pendentifs de pierre, feux.
7. **Porte aux crocs**, puis l'arène.

Le chef a son propre accès depuis le hall (voir « Escalier d'honneur »).

## Voiler un passage avec la formation du mod

La formation est la **Dissimulation**, en version « ancienne » : sans propriétaire, sans énergie. De loin, tout le monde voit un faux mur, même en créatif. À moins d'un bloc, le vrai passage apparaît.

| Élément | Valeur |
|---|---|
| Cœur | `ctdmod:formation_core[lit=true]`, au ras du sol de la salle ronde |
| Drapeaux | 4 × `ctdmod:formation_flag[lit=true]` à (±R, 0, ±R) du cœur, même hauteur, **noyés dans la roche** |
| Rayon R | 10 |
| Distance du cœur au mur | **R × 1,41 + 0,5**, soit 14 blocs pour R = 10 |
| Niveau | `OwnerXp` **2700 au moins** : avec des drapeaux, il faut le niveau avancé |
| Faux mur | Une structure `.nbt` du datapack, posée nulle part : juste les blocs qui bouchent l'ouverture |

Données du cœur :

```
{Ancient:1b, OwnerName:"", OwnerXp:2700, Radius:10, Height:32, Zone:"round", CornerLost:-1L, Breached:0,
 EffectData:{Disguise:{Template:"peng_v1:voile", X:-3, Y:1, Z:12}},
 Inventory:{Size:2, Items:[{Slot:0, id:"ctdmod:formation_plan", count:1, components:{"ctdmod:formation":"ctdmod:concealment"}}]}}
```

`X, Y, Z` : coin du faux mur **par rapport au cœur**.

### Un faux mur qui ne se voit pas

Le joueur compare le mur avec **tout le reste** de la grotte. Un seul mur travaillé dans une salle lisse, c'est une flèche « c'est ici ».

1. **Une seule roche partout** : mêmes taches sur le fond, les côtés, la voûte et le sol (`grotte()` dans [pieces.py](../../tools/sectes/familles/pieces.py)).
2. **Du relief partout** : une quarantaine de bosses sur les parois, stalactites, racines, mousse, une flaque.
3. **Deux fausses niches** de la taille du vrai creux, une de chaque côté.
4. **Au ras de la paroi** : le faux mur ne dépasse pas d'un bloc. Vérifier où commence vraiment le vide de la grotte.
5. Chaque bloc est copié de la paroi voisine, en miroir. Environ un sur trois de la face avant est vide, par petites taches.
6. **Aucune marque sur le mur** : ni fissure, ni griffure, ni pavé au sol devant.
7. **La grotte a une autre raison d'exister.** Ici, un coussin de méditation et un encensoir. Le coussin regarde le mur : c'est le seul indice, et il faut réfléchir.

### Pièges déjà payés

- `OwnerXp:0` : la formation s'éteint en une seconde, sans message.
- Distance calculée avec R au lieu de R × 1,41 : le mur disparaît 6 blocs trop tôt.
- Cœur posé avant ses drapeaux : il s'éteint. On le pose **en dernier**, dans une structure à part.
- Structure tournée : le faux mur ne suit pas.
- Le datapack doit **rester** dans le monde : sans lui, plus de faux mur.

## Escalier d'honneur

![Le puits](images/puits.png)

Pour descendre de haut (ici 85 blocs), jamais un colimaçon étroit.

- Puits rond de 19 de large, mur rayé d'une bande noire tous les 15 blocs.
- Marches en **demi-blocs**, larges de 5, autour d'un vide de 7 où pend une chaîne avec des lanternes.
- Un demi-tour monte de 7,5 blocs : un palier plat sur 26°, puis les marches.
- 15 blocs entre deux tours : on ne se cogne jamais.
- Muret côté vide. Une lanterne sous les marches tous les 120°.
- En haut, une volée droite de 4 de large sort dans un coin du hall, derrière des paravents.
- En bas, tapis rouge, puis un arc de crocs qui donne sur l'arène.

## Salle secrète

- Ellipse de 92 × 68, haute d'environ 38. Voûte de roche brute.
- Le décor **est** le symbole du clan : ici, des crocs montent du sol et descendent du plafond.
- Cinq lustres. Pas de dalle lumineuse au centre, pas de gradins ronds vides.
- Sol de sable, griffures sombres du clan.

## Contrôle

`py -3.12 controle.py <datapack>` ferme chaque accès à son tour. Il doit écrire trois fois « ouverte ».
En jeu, photo à 9 blocs (mur plein) puis au contact (passage).

## Sources

- [PC Gamer](https://www.pcgamer.com/history-of-90s-fps-secret-rooms) : chaque secret a un indice.
- [Yacht Club Games](https://www.yachtclubgames.com/blog/specter-of-torment-level-design-deep-dive-4-5) : une cascade suggère une salle.
- La formation : code du mod, `formation/concealment/Disguise.java`.
