# Construire une secte

Objectif : en suivant seulement ce dossier, on refait une secte aussi belle que celles déjà posées.

À lire **avant** de dessiner. Tout savoir nouveau s'écrit ici. Si une réponse manque, on cherche comment font les pros, puis on l'ajoute avec le lien.

## Les fiches

| Je veux faire | Fiche |
|---|---|
| Partir d'un croquis accepté | [croquis.md](croquis.md) |
| Objet géant habité, pont suspendu, île | [objet-geant.md](objet-geant.md) |
| Montagne, falaise, mur, rivière | [terrain.md](terrain.md) |
| Chemins et grands escaliers | [chemins.md](chemins.md) |
| Maison, tour, hall, intérieur | [batiments.md](batiments.md) |
| Entrée, portique, gardiens | [entree.md](entree.md) |
| Cascade | [cascade.md](cascade.md) |
| Bannière, fanion | [banniere.md](banniere.md) |
| Arbre géant | [arbre-geant.md](arbre-geant.md) |
| Terrain d'entraînement | [terrain-entrainement.md](terrain-entrainement.md) |
| Passage caché, puits, arène | [lieu-secret.md](lieu-secret.md) |
| **Éviter les défauts déjà vus** (à relire à chaque fois) | [defauts.md](defauts.md) |
| Choisir un bloc de décor du mod | [blocs-du-mod.md](blocs-du-mod.md) |
| Construire, poser, photographier | [outils.md](outils.md) |

Pour aller plus loin : [règles chiffrées](../../docs/savoir-faire-sectes/regles/regles.md), [goûts de logan](../../docs/savoir-faire-sectes/4-gouts-de-logan.md), [réflexes](../../docs/savoir-faire-sectes/3-reflexes.md), [factions](../../docs/savoir-faire-sectes/7-factions-et-historique.md).

## Trouver l'idée

1. **Qui** : le clan, sa spécialité, orthodoxe ou non.
2. **Un geste** : une seule idée géante, lisible de loin (Peng : on entre par la gueule du tigre). Aucune autre secte ne l'a.
3. **Un signe** : animal, arme ou caractère. Il revient partout : bannière, enseigne, gardiens, arène.
4. **Quatre matières** : toit, mur, bois, accent.
5. **Une chose qui bouge** : gueule qui claque, bannières, cloche, roue.

## L'ordre de travail

1. **La vie** : 100 personnes. Où elles dorment, mangent, travaillent, se battent, et par où elles passent.
2. **L'axe** : arrivée, passage fort, place, grand escalier, hall. Chaque élément fait face au suivant.
3. **Les terrasses** : chef et calme en haut, métiers et familles en bas.
4. **Les bâtiments**, portes vers une rue ou une cour.
5. **Les chemins** : un point par porte, relié au hall par l'algorithme.
6. **Le terrain** s'adapte aux chemins et aux sols.
7. **Les pièces fortes** : entrée, cascades, arbre, cour d'armes, lieu secret.
8. **Les bâtiments en blocs**, puis les plantes, puis la lumière.
9. **Les contrôles**, puis les photos, puis on recommence.

Creuser les chemins après les bâtiments donne des tunnels, des planches flottantes et des escaliers coupés.

## Dix règles pour toute pièce

1. Chaque objet a **un usage**. Si on ne sait pas le dire en trois mots, on l'enlève.
2. Chaque ligne droite de plus de 7 blocs dans la nature est cassée.
3. Jamais un seul plan : un avant, un milieu, un fond.
4. Un grand objet plutôt que quatre petits.
5. Largeurs impaires, pour avoir un axe.
6. Ce qui pend est tenu, ce qui est posé est porté.
7. Une matière dominante, une seconde, un accent : 60 / 30 / 10.
8. La lumière vient d'un objet : lanterne, vasque, braise. Jamais d'un cube posé dans l'herbe.
9. On regarde à **hauteur de joueur**, pas seulement du ciel.
10. Un « presque bien » refait en entier coûte moins cher que trois retouches.

## Ce que logan a refusé, et la réponse

| Refus | Cause | Fiche |
|---|---|---|
| « On dirait que tu as posé des blocs d'eau » | Un seul plan d'eau | [cascade](cascade.md) |
| « Secret pas secret » | Entrée visible du chemin principal | [lieu secret](lieu-secret.md) |
| « Les griffes n'ont aucun sens » | Décor sans usage | [entraînement](terrain-entrainement.md) |
| « Pont qui débouche sur rien » | Passerelle posée à la main | [chemins](chemins.md) |
| « C'est quoi ce pilier flottant ? » | Cheminée loin de sa forge | Règle 6 |
| « Entrée trop rectangulaire » | Couloir en boîte | [entrée](entree.md) |
| « 4 arbres moches » | Petits arbres semés au hasard | [arbre géant](arbre-geant.md) |
| « Comment je passe pour aller aux 2 bâtiments d'à côté ? » | Le décor bouche le parvis | [entrée](entree.md) |
| « Plutôt pas trop fidèle » | Croquis pris comme idée, pas mesuré | [croquis](croquis.md) |
| « Un mur comme ça, pas joli » | Falaise lisse | [terrain](terrain.md) |

## Contrôles avant de montrer

1. Journal : 0 porte sans issue, 0 chemin ajouté, 0 lieu inaccessible, 0 eau ouverte, aucun objet gêné.
2. `controle.py` : trois fois « ouverte », et « portes sans passage de 3 de large : 0 ».
3. Vue de dessus avec les chemins en couleur : aucun bâtiment isolé, aucun alignement de plus de trois.
4. Photos à hauteur de joueur : arrivée, gorge, place, ruelle, pied de cascade, entrée du hall, secret fermé, secret ouvert.
5. Aucune photo ne montre un mur nu, un trou ou un escalier sans but.
