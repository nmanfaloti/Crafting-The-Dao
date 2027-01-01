# Bannière

![Bannières du tigre](images/banniere.png)

Code : `banniere()`, `potence()`, `fanion()` et les dessins `TIGRE`, `SABRE` dans [pieces.py](../../tools/sectes/familles/pieces.py).

## Pourquoi une bannière est laide

- Elle est collée au mur comme une affiche.
- Elle n'a que deux bandes de couleur et aucun dessin.
- Rien ne la tient.
- Plusieurs petites côte à côte, à des hauteurs différentes.

## Anatomie

Du haut vers le bas :

1. **Support** : deux poteaux, une poutre, une lanterne à chaque bout. L'étoffe pend **devant** le mur, avec 1 à 2 blocs de vide derrière.
2. **Liseré noir** : 1 bloc, tout autour.
3. **Filet or** : 1 ligne en haut, 1 ligne sous le dessin.
4. **Champ** de la couleur du clan.
5. **Emblème** : les deux tiers de la hauteur.
6. **Queue** : pointe, festons ou deux pans, sur 3 à 4 lignes.

## Mesures

| Usage | Largeur | Hauteur | Où |
|---|---|---|---|
| Grande bannière | 11 | 22 | Une de chaque côté d'un grand escalier |
| Fanion sur mât | 5 | 18 | Par deux, à une entrée |
| Petite | bloc `temple_banner` du mod | 2 | Intérieurs |

- Largeur **impaire** : l'emblème a un axe.
- Hauteur = 2 fois la largeur pour une grande, 3,5 fois pour un fanion.
- Deux grandes valent mieux que quatre moyennes.
- Cinq couleurs au plus : noir, couleur du clan, or, couleur de l'animal, blanc.

## Dessiner : une lettre = un bloc de laine

`N` noir, `R` rouge, `O` or, `T` orange, `B` blanc, `.` vide.

```
NNNNNNNNNNN   liseré
NOOOOOOOOON   filet or
NRTNRRRNTRN   oreilles
NRTTTNTTTRN
NTTNNNNNTTN   王 : la marque au front du tigre
NTTTTNTTTTN
NNTTNNNTTNN   rayures qui entrent par les bords
NTTTTNTTTTN
NNNTTTTTNNN   sourcils
NTOONTNOOTN   yeux or, pupille noire
NNTTTTTTTNN
NTTBBNBBTTN   museau
NTBBNNNBBTN
NRBNNNNNBRN   gueule et crocs
NRBNRRRNBRN   langue
NRTBNNNBTRN
NRRTTTTTRRN
NOOOOOOOOON   filet or
NRRRRRRRRRN   queue
NNRRRRRRRNN
..NNRRRNN..
....NNN....
```

Méthode pour un autre clan :

1. Choisir **un seul** signe (animal, arme, caractère).
2. Tracer l'axe, puis une moitié, puis la copier en miroir.
3. Plisser les yeux : si l'on ne reconnaît rien à 40 blocs, enlever des détails.
4. Regarder **de face** en jeu. Vue d'en bas, une bannière s'allonge.

## Mouvement

Les grandes bannières sont des blocs animés (`bouge(...)`, mouvement `sway`) : pivot sur la poutre, axe horizontal, force 0,035, retard différent pour chacune. Elles n'ont pas de collision. L'ancre est un bloc plein caché dans le mur.

## Sources

- [Met Museum, bannière de temple](https://www.metmuseum.org/ko/art/collection/search/70637) : des plaques de soie, puis des bandes libres en bas.
- [NameHero](https://www.namehero.com/gaming-blog/minecraft-banners-101/) et [Sportskeeda](https://sportskeeda.com/minecraft/how-use-banners-signs-decorations-minecraft) : bases des bannières du jeu.

Nous n'avons trouvé aucun guide pour les bannières géantes en laine : mesures et dessin viennent de nos essais.
