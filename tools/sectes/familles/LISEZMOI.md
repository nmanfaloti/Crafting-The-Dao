# Les quatre familles : Peng (v4), Namgung (v4), Yang, Maîtres célestes (v1)

`peng_v4.zip` : la famille Peng prête à poser. Dézipper dans `datapacks/` du monde, `/reload`, puis `/function peng_v1:poser`. Il faut le mod à jour (gueule animée) et garder le paquet dans le monde : il porte le faux mur du passage secret.

`namgung_v4.zip` : la famille Namgung, pareil, avec `/function namgung_v1:poser`. Il faut 620 × 550 blocs libres et les blocs de décor du mod (`CTDMurim`). Attendre une minute avant de quitter le monde, sinon la lumière reste noire.

    py -3.12 sectes.py <dossier> [peng namgung yang taoistes]   -> planche de la maquette
    py -3.12 batir.py peng [dossier]                            -> datapack « peng_v1 » (3 à 5 min)
    /function peng_v1:poser                                     -> l'entrée est au sud

| Fichier | Contenu |
|---|---|
| `maquette.py` | volume de matières, bâtiments, arbres, rendu des planches |
| `namgung.py` | la famille Namgung, d'après son croquis |
| `sectes.py` | la forme de chaque secte ; `bouge()` : ce qui s'anime |
| `batir.py` | matières en vrais blocs, bords du terrain, intérieurs (`SECTE`, `THEME`), chemins, arènes, lumière, contrôles, paquet |

Positions dans « Builds des sectes » : Peng 7000, Namgung 7700, Yang 8400, Maîtres célestes 9100 (tous en -60 0).
Le journal doit finir avec « inaccessibles 0 » et au moins 100 lits.

**Méthode, mesures et contrôles : [art/construire](../../../art/construire/LISEZMOI.md).** `pieces.py` contient les pièces fortes, `chemins.py` les chemins, `controle.py` et `essais/` les vérifications.
