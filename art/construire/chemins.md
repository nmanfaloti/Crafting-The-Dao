# Chemins et grands escaliers

![Les chemins, en rose, relient chaque porte au hall](images/chemins.png)

Code : [chemins.py](../../tools/sectes/familles/chemins.py).

## L'algorithme

1. L'axe jusqu'au hall est le premier chemin.
2. **Un point par bâtiment** : le pied de sa porte.
3. De la plus proche à la plus lointaine, chaque porte cherche le trajet le moins cher vers le réseau (A*). Les chemins déjà faits servent aux suivants, comme dans un vrai village.
4. Coût : 1 par pas, 0,9 par marche, 0,22 par bloc à tailler ou à remblayer. On monte d'un bloc par pas au plus, on taille 18 blocs au plus, on remblaie 12 au plus.
5. Interdit : traverser un bâtiment, coller un lacet à un autre, passer à plus de 3 blocs au-dessus d'un voisin.
6. **Un seul sol par colonne** : aucun chemin ne flotte ni n'en recouvre un autre.
7. **On ne tourne que sur du plat** : 3 cases plates avant et après un virage. Les marches sont toujours tout droit, sinon elles se tordent.
8. Les angles droits sont arrondis, sur leur partie plate seulement, puis le terrain est taillé.

Une porte « sans issue » dans le journal = plan refusé : on déplace le bâtiment.

## Largeurs

| Chemin | Largeur | Sol |
|---|---|---|
| Axe | 11 à 15 | Pierre taillée |
| Rue | 5 | Pierre taillée, parapet au-dessus du vide, lanterne tous les 16 pas |
| Sentier | 3 | Terre et mousse, **sans lampe** |

## Grand escalier

- Volées de 7 marches, paliers de 3, même largeur du bas en haut.
- Marches droites. Jamais en arcs de cercle.
- Un palier donne sur une rue.
- Un escalier qui ne mène nulle part est supprimé.

## Pont

Il touche la terre des deux côtés, avec une arche au-dessus de l'eau. Aucun pont ne traverse un toit ni une falaise.

## Source

[AgentCraft, concours GDMC](https://ceur-ws.org/Vol-3217/paper3.pdf) : un point non relié est réessayé quand le réseau a grandi.
