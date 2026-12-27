# Sectes en modules : prototype de croissance

Ce prototype tourne hors du jeu. Il sert à régler les règles avant de les écrire en Java dans le mod.

- `regles.json` : priorité (`poids`), dépendances (`demande` par niveau), nombre maximum selon le grand hall, pente acceptée, endroits aimés, types de secte. C'est le fichier à modifier pour changer le comportement.
- `pieces.py` : tous les bâtiments en modules, 1 à 3 niveaux, 4 orientations.
- `moteur.py` : choix de l'emplacement, routes, ordre de construction. `python moteur.py montagne mont_hua 5`
- `monde.py` : construit les blocs, contrôle les accès, prépare l'aperçu. `python monde.py montagne 100 --mesh`
- `tout.sh` puis `vue.sh` : les trois terrains et les images.
