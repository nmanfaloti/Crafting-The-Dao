# Outils de contrôle

Programmes faits vite pour mesurer une secte. Ils lisent une **copie** du dossier `region` d'un monde, jamais le monde ouvert. Les coordonnées de la zone étudiée sont écrites en dur au début : à adapter.

| Outil | À quoi il sert |
|---|---|
| `compare.py` | Compare l'exposition du catalogue au monde, et sert de lecteur de fichiers aux autres |
| `relief.py`, `plaine.py` | Sortent les hauteurs et l'eau d'un monde vers un fichier de terrain |
| `volume.py`, `grand.py` | Sortent les blocs simplifiés d'une zone (400 ou 736 blocs) |
| `Volume.java` | Compte les morceaux flottants et les sols sombres dans un vrai monde |
| `Essai.java` | Fait pousser une secte hors du jeu et liste ses bâtiments et ses alertes |
| `Rendu.java` | Même chose avec les blocs : lumière, morceaux flottants, eau, tours, portes, îles |
| `Mesure.java` | Donne la part de terrain constructible selon la taille cherchée |
| `eau.py`, `eau2.py` | Comparent l'eau avant et après une secte |
| `portes.py` | Cherche les trous à côté des portes dans `pieces.bin` |
| `quickplay.init.gradle` | Ouvre directement un monde : `gradlew runClient -I quickplay.init.gradle` |

Les fichiers Java se compilent à part, avec les classes `sect` du mod (sauf `SectPayload`, `SectSetup` et `SectTimelapse`), Gson et fastutil. Ils ne vont pas dans `src/`.
