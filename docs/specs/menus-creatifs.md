# Menus créatifs

Validé en QCM le 01/01/2027.

## Objectif
Trouver un objet du premier coup : un onglet par thème, rangé toujours dans le même ordre (avant, l'onglet Alchimie mélangeait plus de 100 objets au hasard).

## Comportement attendu
| Onglet | Contenu, dans l'ordre |
|---|---|
| Cultivation | livre, cristaux et pierres, épées volantes, bannière, puis les manuels de style et de compétence (ceux de tous, puis secte par secte) |
| Alchimie | chaudrons avec leurs pièces, brasero, flammes, fiole, coffret, pilules, recettes |
| Herbes et jardin | outils, ruche, graines, herbes, pêches et thé, remèdes, arbres et feuillages |
| Cuisine et bêtes | marmite, viandes, plats, œufs des gardiens et insectes, venin, essences des bêtes divines |
| Formations | traité, cœur, drapeau, pinceau, pierre, lorgnon, plans, manuscrits |
| Armes | armes de la forge, mannequin |
| Sectes | tous les œufs, puis toutes les armes, puis toutes les tenues, secte par secte |
| Villages et décor | blocs des villages murim, leurs meubles, puis le mobilier des sectes (ajouté en réunissant `dev`) |

- Chaque objet du mod est dans un onglet, et un seul.
- Supprimés à sa demande : Elbaboss et l'ancien Katana (objet d'essai). Ils disparaissent des mondes où il y en avait.
- Le manuscrit effacé est le même objet que les manuscrits de formation : gardé, il n'apparaît dans aucun onglet.

## Découpage
- `core/CreativeTabs.java` : les onglets et leur ordre.
- `CTDBaseItem.shown()` : les formes d'un même objet (âges, grades).
- `client/alchemy/RecipeScrollTab.java` : une recette par parchemin (connues seulement du client).

## Extensibilité
Un nouvel objet = un mot dans son onglet. Le test `everyItemIsInOneTab` nomme les oubliés.

## Hors périmètre
L'aspect de la fenêtre créative de Minecraft.

## Critères de validation
Le test passe ; images des huit onglets en jeu.
