# Sur le PC : mode d’emploi

## Lancer le jeu

Dans PowerShell :

```powershell
cd "$HOME\Documents\projetMinecraft\Crafting-The-Dao"
```

```powershell
.\gradlew.bat runClient
```

Pour un nouveau monde, active « Autoriser les commandes » à la création.

## Faire pousser une secte

| Commande | Effet |
|---|---|
| `/ctd secte centre` | Place le centre ici (`mont_hua` par défaut, ou `lotus_eau`) |
| `/ctd secte timelapse` | Lance la croissance ; un nombre ajouté règle les secondes par étape |
| `/ctd secte pause` | Met en pause, ou reprend |
| `/ctd secte etat` | Jour, rang, densités, alertes |
| `/ctd secte reperes` | Montre ou cache les repères |
| `/ctd secte declin` | Lance le déclin, une fois la croissance finie |
| `/ctd secte effacer` | Rend le terrain d'origine, même après avoir quitté le monde |
| `/ctd secte garder` | Laisse la secte telle quelle et libère la place pour une autre ; elle ne pourra plus être effacée |

- La secte est gardée dans `data/ctdmod_sect.dat`, dans le dossier du monde. Au retour, le moteur refait son calcul depuis le début (environ une minute), puis la croissance reprend à l'étape où elle s'était arrêtée.
- Si le moteur a changé entre-temps, la croissance s'arrête avec un message, sans abîmer la secte posée. `effacer` marche encore.
- Les sectes posées avant cette version ne sont pas retrouvées.
- La secte utilise un carré de 736 blocs : se placer loin de ce qu'on veut garder.
- Les îles volantes arrivent à la toute fin. Une croissance prend 2 à 5 minutes.

## Où est le code

Tout est dans `src/main/java/net/ctd/ctdmod/sect/`.

| Fichier | Rôle |
|---|---|
| `SectGrowth` | Décide quoi construire, où, et qui cède sa place |
| `SectCourts` | Les cours fermées |
| `SectRoads` | Les rues et les allées |
| `SectWalls` | Les murailles et leurs ouvertures |
| `SectRelief` | Le terrain adouci |
| `SectGardens` | Les annexes et les jardins |
| `SectLight` | L'éclairage |
| `SectSky` | Les îles volantes |
| `SectCheck` | Les contrôles avant la pose |
| `SectPainter` | Transforme le plan en blocs |
| `SectTimelapse`, `SectSetup` | La pose en jeu, les commandes |
| `SectSave` | La mémoire de la secte dans le monde |
| `SectData`, `Grid` | Les données et les calculs de grille |

- Règles : `src/main/resources/data/ctdmod/sect/rules.json`. Bâtiments : `pieces.bin`, dans le même dossier.
- Dessin des bâtiments et des annexes : `tools/sectes/modules/v3/`. Les 38 bâtiments numérotés : `tools/sectes/modules/liste.md`.

## Mondes d'essai (`run/saves/`)

| Monde | Contenu |
|---|---|
| Catalogue des batiments | Tous les bâtiments exposés, et plusieurs sectes sur terrain plat |
| Builds des sectes | Les grands temples d'origine et leurs intérieurs |
| test creation dynamique sect | Première montagne |
| test secte finitions, test iles volantes, test iles v2 | La même montagne, une version du moteur à chaque fois |

## Revenir en arrière

Chaque dossier de `run/backups/` contient la version d'avant une installation : `secte_avant_opportuniste`, `secte_avant_cours`, `secte_avant_relief`, `secte_avant_finitions`, `secte_avant_iles`, `secte_avant_iles_v2`, `secte_avant_memoire`. Pour revenir, fermer le jeu et recopier son contenu dans le projet. Un fichier ajouté depuis (`SectSky`, `SectLight`, `SectRelief`…) est à retirer à la main s'il n'existe pas dans la sauvegarde.

## Installer une nouvelle version du moteur

1. Fermer le jeu, puis vérifier le nom, la taille et le md5 du zip.
2. Comparer le zip à la version installée : aucun fichier modifié ici ne doit être écrasé sans le savoir.
3. Copier la version actuelle dans `run/backups/`.
4. Copier `src/` et `tools/` du zip dans le projet.
5. Compiler avec `.\gradlew.bat compileJava`.
6. Lancer le jeu tout de suite, dans un monde neuf, et contrôler pendant l'essai.

## Contrôler

- **Pendant l'essai :** lire `run/logs/latest.log` et chercher `ERROR`, `Exception`, `Bloc de secte inconnu`, `Can't keep up`.
- **Après l'essai :** copier le dossier `region` du monde fermé, puis utiliser les programmes de [outils_pc](outils_pc/LISEZMOI.md).
- **Eau :** attendre quelques minutes en jeu avant de mesurer, car elle coule après la pose.

## Pièges rencontrés

| Piège | Ce qu'il faut faire |
|---|---|
| Compiler pendant qu'un jeu lancé d'ici est ouvert | Attendre sa fermeture, sinon le chargement peut échouer |
| Une fonction Minecraft avec 1 260 conditions `if loaded` dans une seule commande | Elle plante (`StackOverflowError`) : une ligne par condition |
| Une secte lancée à côté d'une ancienne | Les vieux bâtiments sont pris pour du terrain : se placer loin ou prendre un monde neuf |
| `/ctd` refusé | Le monde a été créé sans les commandes |
| Une simulation lourde pendant une partie | Elle ralentit aussi le jeu : la limiter |
| Python 3.13 sans numpy sur ce PC | Écrire les gros calculs en Java |
| Une source naturelle qui se met à couler | Comparer avec le terrain d'origine avant d'accuser la secte |
