# Mont Hua v1, une secte qui se développe

Testé hors du jeu seulement : relecture du paquet, chemins, supports, eau.

Avant de poser : sauvegarder le monde. La secte prend 249 blocs de large et 277 de long, vers le sud.
Il faut le mod (meubles `ctdmod`) et les commandes autorisées.

| Commande | Effet |
|---|---|
| `/function mont_hua_v1:poser` | pose les ruines, l'entrée est 2 blocs devant toi vers le sud |
| `/function mont_hua_v1:etape_suivante` | construit tout de suite l'étape suivante, en quelques minutes au plus |
| `/function mont_hua_v1:etat` | étape et avancement |
| `/function mont_hua_v1:pause` puis `reprendre` | arrête et relance les chantiers |

- Une étape dure 20 jours de jeu, nuits dormies comprises. La secte avance aussi quand personne n'est à côté.
- Coffre de dons à l'entrée : bois, planches, pierre, briques, fer. 32 matériaux font gagner un jour.
- Le contenu d'un coffre déplacé par un chantier tombe au sol et ne disparaît pas.
- Limite : un bloc posé par un joueur sur une parcelle prévue est remplacé. Le reconnaître demande du Java dans le mod.
- Une seule secte Mont Hua par monde.

Refaire le paquet : `python3 hua.py --etats --paquet` (numpy et scipy), puis `python3 verif.py` et `python3 check.py 4`.
