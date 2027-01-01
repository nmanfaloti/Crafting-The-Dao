# Wudang v2, grande secte construite

Tient dans 261 blocs de large, 447 de long et 139 de haut. Entrée au nord, on monte vers le sud. 30 lieux, tous accessibles à pied.

| Zone | Ce qu'on y trouve |
|---|---|
| Vallée | Arche de pierre, lac Taiji (lit noir, lit blanc), chaussée en S, deux pavillons |
| Montée | Chemin sinueux entre deux murs rouges |
| Cour des stèles | Portail du Dragon et du Tigre, deux stèles portées par une tortue, cloche et tambour |
| Grande cour | Salle des Dix Directions, place du Taiji et huit trigrammes, grand hall sur trois terrasses, formations, dortoir, réfectoire, hôtes |
| Côtés | Ouest : bibliothèque, alchimie, herbes. Est : cercle d'épée et salle des épées |
| Derrière le grand hall | À l'ouest : étang aux lotus d'encre, pont en zigzag, pavillon. À l'est : jardin sec et table de guqin |
| Hauteurs | Ancêtres, méditation, temple de la falaise, pierre du dragon, Sommet d'Or (cuivre, bois sombre, socle blanc) |
| Caché | Arène de l'épée, 53 × 59 : le mur du fond du temple de la falaise est une illusion, il s'ouvre au contact. Balcon, grand escalier, cercle de combat de 31 blocs, gradins |

- **Poser ailleurs :** mettre le paquet dans `datapacks` du monde, puis `/function wudang_v2:poser`. L'entrée arrive 2 blocs devant, vers le sud. Sauvegarder le monde avant.
- **Refaire le paquet :** `py -3.12 tools/sectes/wudang/wudang.py`, environ une minute. Les contrôles s'affichent : lieux inaccessibles, cases sombres, eau ouverte, blocs flottants.
- **Fichiers :** `terrain.py` (montagne), `sols.py` (cours, lac, murs), `batiments.py`, `jardins.py` (massifs, jardins, cascade), `grotte.py` (pièce secrète), `nature.py`, `fin.py` (lumière, contrôles, paquet). Les couleurs sont dans `wudang.py`. Les outils communs viennent de `../mont_hua`. Les fleurs du mod sont dessinées par `tools/decor/sect_flowers.py`.
- **Dans « Builds des sectes » :** entrée en 4790 -60 0.
- **Limite :** la secte apporte sa propre montagne. Pour la génération dans les Monts des Pruniers de `dev`, il faudra la poser sans ce relief.
