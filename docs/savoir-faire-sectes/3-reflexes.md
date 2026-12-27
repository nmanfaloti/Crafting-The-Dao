# Réflexes

## Les défauts déjà rencontrés

| Défaut vu en jeu | Cause | Correction |
|---|---|---|
| Mur en travers de la porte | Mur tracé sans ouverture | Porte d'abord, mur arrêté aux piliers |
| Vide entre le mur et la porte | Largeur mesurée sur le toit et les lanternes | Mesurer les vrais piliers, épais de 3 blocs |
| Chemin arrêté devant la porte | Point d'arrivée placé à 2 blocs du bâtiment | Partir de la vraie marche |
| Grands trous d'herbe | Terrain réservé, bâtiments posés un par un | Cours fermées et sol partagé entre elles |
| Un seul bâtiment en montagne | Recherche d'un terrain presque plat pour une cour entière | Relief adouci, terrasses, petites cours |
| Bouts d'arbres en l'air | Arbres coupés colonne par colonne | Couper l'arbre entier |
| Monstres dans les bâtiments | La moitié des sols dans le noir complet | Éclairage calculé pour chaque pièce |
| Eau qui coule sur les chemins | Terrain creusé à côté d'une source | Berge posée au moment de creuser |
| Deux tours collées | Rien n'éloignait deux bâtiments du même type | Placer la deuxième à l'opposé |
| Trou de 2 blocs à côté d'une porte | Un seul battant dans une ouverture double | Deuxième battant |
| Lac volant artificiel | Ovale régulier, liseré de briques, canal droit | Contour irrégulier, rocaille, ruisseau |
| Île au rôle incompréhensible | Petit autel sur une grande place vide | Une fonction claire : l'épreuve céleste |
| « /ctd ne marche plus » | Monde créé sans les commandes | Les activer à la création du monde |

## Avant de poser

1. Rien n'en recouvre un autre, toits compris.
2. Les portes sont libres.
3. On marche du dehors jusqu'à chaque bâtiment.
4. Pas de case sans rôle, pas d'impasse.
5. L'ancienne version a disparu. En cas d'échec, on annule toute l'étape.

## Avant de dire « c'est corrigé »

- Rejouer le **même terrain** avec l'ancienne et la nouvelle version, et comparer les chiffres.
- Tester un terrain plat et une montagne.
- Regarder en jeu : le calcul ne voit ni la laideur, ni l'eau qui coule plus tard.
- Séparer ce qui est vérifié de ce qui est supposé. Recompter les totaux avant de les annoncer.

## Résultats mesurés le 26 et le 27 décembre 2026

| Mesure | Avant | Après |
|---|---|---|
| Éléments posés en montagne | 4 | 43 à 72 selon l'endroit |
| Sols couverts dans le noir | 23 537 | 133 (157 avec les îles) |
| Bouts d'arbres en l'air | 201 | 80 (97 avec les îles) |
| Écart entre les deux tours | 30 blocs | 369 blocs |
| Eau qui coule près de la secte | 569 blocs | 74 blocs |

## Ce qui reste

- Un gros rocher détaché vers x -176, z -288, sur la carte de test.
- Quelques filets d'eau, et environ 1 300 cases dehors dans le noir.
- `v3/catalogue.py` écrit encore l'ancienne fonction `attendre`, qui plante : utiliser `catalogue_batiments_corrige.zip`.
- Un avis en jeu sur le lac et l'île de l'épreuve céleste.
- Jamais essayé : le multijoueur, et une secte qui survit quand on quitte le monde.

## Méthode de travail

- Une seule personne écrit le moteur à la fois.
- Sauvegarder dans `run/backups/` avant chaque installation.
- Travailler sur une copie des mondes, et faire les essais dans un monde neuf.
- Ne pas compiler pendant qu'un jeu lancé depuis ce dossier est ouvert.
