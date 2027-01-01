# Construire, poser, photographier

Tout est dans [tools/sectes/familles](../../tools/sectes/familles). Python : `py -3.12`, avec numpy.

| Fichier | Rôle |
|---|---|
| `maquette.py` | Le volume `v[x, y, z]` et les formes de base : `b` (boîte), `ell` (ellipsoïde), `palais`, `toit`, `arbre`, `bambou` |
| `pieces.py` | Les pièces fortes de ces fiches |
| `chemins.py` | L'algorithme des chemins |
| `sectes.py` | Une fonction par secte ; `peng()` est **le modèle à copier** |
| `batir.py` | Matières en vrais blocs (`MIX`), intérieurs, lumière, contrôles, datapack |
| `controle.py` | Essaie chaque accès secret |
| `essais/` | Pose sur une copie du monde, comparaison, photos |

Repère : x vers l'est, y vers le haut, z vers le sud. L'entrée est au sud. Le `y` d'un sol est la hauteur où l'on pose le pied.

## Une matière

Dans la maquette, un bloc est un **nom de matière** (`"roche"`, `"dalle"`, `"tigre"`). Pour en ajouter une : une couleur dans `COUL` (`maquette.py`), un mélange dans `MIX` (`batir.py`). Exemple : `"dalle": "stone_bricks 9 polished_andesite 1"`.

## Construire une secte (environ 2 min)

```
cd tools/sectes/familles
py -3.12 batir.py peng D:/travail/fam/peng_v1
py -3.12 controle.py D:/travail/fam/peng_v1
```

Lire le journal : voir les contrôles dans [LISEZMOI](LISEZMOI.md). En jeu : `/function peng_v1:poser`.

## Essayer sans risque

1. Une fois : `bash essais/preparer.sh D:/travail`, puis définir la variable `SECTE_ESSAIS=D:/travail`. Lancer la suite **depuis** `D:/travail`.
2. Poser sur une copie du monde : `python <essais>/pose_f.py posef 25611 peng`.
3. Comparer : `py -3.12 <essais>/compare_f.py posef/world peng`. Attendu : « eau hors du plan » proche de 0, et des différences seulement sur les clôtures et l'eau.
4. Écrire les vues, une par ligne, `nom x y z cible_x cible_y cible_z` en repère de la maquette : `py -3.12 <essais>/vues.py peng fam < vues.txt > angles.txt`.
5. Photographier, fenêtre cachée : `python <essais>/photo_f.py posef/world angles.txt`. Les images sont dans `jeu_f/screenshots`.

Mettre six vues « chauffe » au début : le jeu charge encore, les premières photos sont vides.

## Interdits

- `gradlew clean` : il efface des modèles qui n'existent que sur ce PC.
- Écrire dans le vrai monde sans sauvegarde, ou pendant que le jeu est ouvert.
- Ouvrir un jeu caché pendant une partie de quelqu'un.
- Commiter ou pousser sans l'accord de logan.

## Photos noires

Un grand build sauvegardé trop vite garde une lumière fausse : tout est noir, de jour. On remet `isLightOn` à 0 dans les chunks, on les recharge avec un serveur, puis on sauvegarde (`essais/lumiere_f.py`, puis `essais/lum_ctrl.py` qui compte les colonnes noires sans ouvrir le jeu). À faire **avant** d'installer dans le vrai monde.
