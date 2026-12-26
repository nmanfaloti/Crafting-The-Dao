# Spec : Tests automatiques et protection de main

Statut : **validée par QCM le 2026-12-24.**

## Objectif
Rien n'arrive dans `main` sans compiler et sans passer les tests en jeu.

## Comportement attendu
- À chaque push et à chaque PR, GitHub lance deux vérifications : `build` (le mod compile) et `gametest` (les tests en jeu, sur un serveur sans écran).
- `main` est protégée : modification par PR seulement, avec ces deux vérifications au vert ; ni push forcé, ni suppression. Aucune approbation demandée, aucune exception pour les admins.
- Sur `dev`, les tests tournent mais ne bloquent pas la fusion.
- Un serveur qui s'arrête sans avoir lancé les tests compte comme un échec.
- En cas d'échec, le résumé de l'exécution liste les tests ratés, et les journaux sont téléchargeables.

## Ajouter un test
- Une méthode `@GameTest(template = "empty")` dans une classe `@GameTestHolder` de `src/gametest/java`. `empty` est une zone vide de 9 × 8 × 9 blocs.
- Les données propres aux tests vont dans `src/gametest/resources`. Rien de ce dossier n'entre dans le `.jar` du mod.
- En local : `./gradlew runGameTestServer`.

## Aucun hasard
Un test donne toujours le même résultat pour le même code : ni tirage libre, ni relance en espérant que ça passe.
- `FixedDraws` donne une graine fixe à chaque créature qui apparaît, et place toujours les tests au même endroit du monde.
- Un test qui fait tirer le monde au sort (butin, cultures, apparition…) appelle `FixedDraws.fix(h)` juste avant, dans le même tick.
- Une créature dont on teste les décisions se crée avec `FixedDraws.inStep` : sinon elle réfléchit un tick plus tôt ou plus tard selon son numéro.

## Limites
Les effets visuels (shaders, modèles, écrans) ne sont pas testés : il n'y a pas d'écran sur GitHub.
