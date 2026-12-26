# Jouer à deux depuis le projet

Pas de launcher ni de dossier `mods` : chacun lance le jeu depuis le projet, avec Java 21. Un petit mod, e4mc, donne une adresse publique au monde de l'hôte. Il est téléchargé tout seul au premier lancement et n'est pas dans le mod publié.

Les deux joueurs doivent être sur **la même version** de la branche (`git pull`).

## Celui qui héberge

1. Lancer le jeu : `./gradlew runClient`
2. Ouvrir son monde (les commandes doivent être autorisées) et taper `/ctd dev lan`
3. Envoyer l'adresse affichée dans le chat (elle finit par `.e4mc.link`). Elle change à chaque ouverture.

## Celui qui rejoint

1. Lancer le jeu avec son pseudo : `./gradlew runFriend -Ppseudo=Bob`
2. Multijoueur, « Connexion directe », coller l'adresse

Garder toujours le même pseudo : l'inventaire et la cultivation y sont attachés. Pour ne pas le retaper, écrire `pseudo=Bob` dans `.gradle/gradle.properties` de son dossier utilisateur. À plusieurs, chacun prend un pseudo différent ; « Dev » est celui de l'hôte.

Dans un terminal Windows, écrire `.\gradlew` au lieu de `./gradlew`.

## À savoir

- `/ctd dev lan` coupe la vérification des comptes jusqu'à ce que le monde soit fermé : toute personne qui a l'adresse peut entrer, avec n'importe quel pseudo, et utiliser les commandes. Ne la donner qu'à ses amis.
- Même sans la commande, « Ouvrir au réseau local » donne aussi une adresse publique avec `runClient`, mais les comptes y sont vérifiés.
- `/e4mc stop` retire l'adresse publique.
- Sur le même réseau (ou avec Hamachi) : se connecter à l'adresse de l'hôte suivie de `:25570`. Un autre port : `/ctd dev lan 25571`.
- La commande n'existe pas dans le mod publié.
