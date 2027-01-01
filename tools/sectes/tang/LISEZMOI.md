# Secte Tang (v4)

Forteresse ronde en puits, pensée pour que 100 personnes y vivent. Quatre niveaux descendent autour d'une tour.

- Dessiner : `py -3.12 tang.py [dossier]` (numpy, environ une minute). Poser : `/function tang_v4:poser` (501 × 501 blocs, l'entrée 2 blocs devant).
- Fichiers : `terrain` (colline, ravin), `anneaux` (façade de l'entrée, escaliers), `quartiers_sol` (relief, hameaux et ruelles des cercles 1 et 2) et `quartiers` (leurs bâtiments et leur décor), `terrasses` et `ilots` (anneau intérieur), `entree`, `centre` (étang, tour, salles creusées), `vie` (lieux de vie), `arene`, `nature`, `fin` (lumière, contrôles, paquet).
- Cercle 1, la vallée : hameaux sur pilotis, vraie maison ronde, rizières en gradins, source, cuisines, réfectoire, bains, infirmerie, entraînement, rempart sur la crête.
- Cercle 2, les Huit Portes : huit épreuves, chacune marquée d'une stèle à trigramme (arts martiaux, aiguilles, pièges, école, méditation, formations, bibliothèque, dédale). Un serpent de cuivre traverse la falaise.
- Déplacer un lieu des cercles 1 et 2 : `POS`, `ZONES`, `GRANDS` et `HAMEAUX` dans `quartiers_sol.py` ; les ruelles se recalculent seules.
- Anneau intérieur : 6 îlots autour de petites cours, sur des terrasses à 46, 41 et 36. Changer un bâtiment : la liste `BATIS` de `terrasses.py`.
- Portes : nord, sud, est, puis descente à l'ouest ; jamais en face l'une de l'autre.
- Formations anciennes (sans propriétaire) : brume (tier 0), labyrinthe (1), épées (2), extermination (3). Un joueur en créatif ne subit rien.
- Leur rayon dépasse la limite normale (`FormationRunner.canGoOn`) et le champ `Depth` les fait descendre sous leur cœur.
- Arène sous l'étang : derrière le faux mur à droite de l'autel des ancêtres, une gueule de serpent, puis un escalier de 5 blocs de large dans sa gorge (`arene.py`).
- Île des aînés au-dessus de la tour, dans un ouroboros (`ile.py`). On y monte par le cercle au fond du Conseil des anciens, main vide.
- Zone interdite : la fonction `ile` du datapack renvoie au Conseil quiconque entre à moins de 50 blocs sans venir du cercle ni être Grand maître des formations (13 500 XP). Créatif et spectateur passent.
- Ne pas mettre de cercle au parvis : l'extermination y interdit les téléportations.
- Essayer le labyrinthe : `/tp` compte comme une sortie permise ; déplacer un monstre avec `data modify entity … Pos`.
- Une structure est coupée tous les 48 blocs : un lit à cheval sur deux morceaux casse à la pose.
