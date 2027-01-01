# Blocs de décor du mod

À regarder **avant** de choisir un bloc vanilla. Ils sont dans `CTDMurim.java` (travail d'iba) ; les meubles ne sont que sur `dev`.

| Besoin | Bloc `ctdmod:` | Attention |
|---|---|---|
| Mur clair | `white_plaster`, `ochre_plaster`, `framed_white_plaster` (à colombages) | Crème, pas blanc |
| Toit, 4 couleurs (`black`, `gray`, `brown`, `snowy`) | `_roof_slope` : pente de 45° ; `_gentle_roof_slope` : pente douce sur 2 blocs (`half=bottom` au bord, puis `top`) | `facing` regarde vers le faîte |
| Faîte, chapeau d'un mur | `_roof_ridge[axis=x ou z]` | Un demi-bloc : finition idéale des murs coupe-feu |
| Bois, 2 sortes (`murim`, `red_lacquer`) | `_planks`, `_stairs`, `_pillar`, `_beam`, `_balustrade`, `_fence` | |
| Fenêtre | `court_lattice`, `square_lattice`, `diamond_lattice` | Se raccorde comme une vitre |
| Lampe de jardin | `stone_lantern[lit=true]` | Posée au sol, jamais sur une barrière |
| Bannière de clan | `namgung_banner`, `peng_banner`, `tang_banner`… | `great=true` : étoffe de 2 × 6 ; `mast=true` : sur son mât de 7 blocs |

Pas de toit bleu : on garde `lapis_block`.

Dans `batir.py`, `SECTE[...]["mix"]` change les matières d'une seule secte, et `nom[a=b]` fixe les propriétés d'un bloc.
Une structure posée ne calcule pas ses raccords : `connect()` dans `lib.py` le fait avant l'export.
