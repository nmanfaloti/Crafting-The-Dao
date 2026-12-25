# Specs : livre guide des formations

Statut : validée le 24 décembre 2026. S'appuie sur [les quinze nouvelles formations](formations-quinze-nouvelles.md),
[les runes élémentaires](formations-runes-elementaires.md) et [les runes rares](formations-runes-rares.md).

## 1. Objectif

Un livre à ouvrir en jeu, qui explique les 20 formations et ce que fait chacune des 10 runes dans chacune d'elles.
Aujourd'hui, un joueur doit tracer une rune puis la regarder avec le lorgnon pour connaître son effet.

## 2. Comportement

### L'objet

- « Traité des Formations » (`ctdmod:formation_treatise`), non empilable.
- Recette sans forme : 1 livre + 1 colorant rouge. Il s'obtient dès le début, pour guider un Débutant.
- Clic droit : il s'ouvre, sans mettre le jeu en pause. Il ne s'use pas.
- Il se rouvre à la dernière page lue, jusqu'à ce que le joueur quitte le monde.

### L'écran

- À gauche, le sommaire défilant. À droite, la page choisie, défilante aussi. Style bois et or du mod.
- Le sommaire a trois parties : **Bien débuter**, **Formations**, **Runes**. Leurs titres sont plus grands que les pages.
- Un clic sur un titre plie ou déplie sa partie ; une flèche montre son état. Tout est déplié au départ, et le livre
  retient ce qui est plié jusqu'à ce que le joueur quitte le monde. Ouvrir une page déplie sa partie.
- Un clic sur le nom d'une rune ou d'une formation ouvre sa page. Un bouton « Retour » revient à la page précédente.
- Échap ou la touche d'inventaire ferme le livre.

### Bien débuter (5 pages)

| Page | Contenu |
|---|---|
| Première formation | Les étapes avec des runes au pinceau ou son Qi, puis avec un cœur et des drapeaux |
| Énergie et maîtrise | Cristaux, durée, don de Qi, les 4 niveaux, distance du propriétaire |
| Protection et affichage | Ce qui est protégé, le temps de casse par niveau, la touche pour masquer le dessin |
| Tracer les 10 runes | Où et comment les tracer, combien à la fois, combien de rares |
| Harmonie et conflit | Les deux cycles, le médiateur, la force des runes |

### Page d'une formation (19 pages)

Dans cet ordre :

1. Son nom et une ou deux phrases sur son utilité.
2. La recette de son plan, avec les objets dessinés.
3. Ses conditions : maîtrise minimale, consommation, « une seule par joueur ».
4. Sa taille maximale, son nombre de runes et ses effets chiffrés : ceux de tous les niveaux d'abord, puis
   niveau par niveau. Le niveau du joueur est mis en avant. Les niveaux sous la maîtrise minimale ne sont
   pas affichés.
5. Les 10 runes, avec leur couleur et leur effet dans cette formation. Le Stockage et la Téléportation affichent
   « N'accepte pas de rune ».

### Page d'une rune (10 pages)

1. Son nom, son signe et sa couleur.
2. Son ingrédient, avec la quantité, et la maîtrise demandée.
3. Avec quelles runes elle est en harmonie ou en conflit.
4. Son effet dans chacune des 17 formations qui acceptent des runes.

### Règles

- Les effets des runes sont donnés pour une rune de force 1. Une phrase le rappelle.
- Les valeurs viennent des données du jeu : si un datapack change une formation, le livre suit.
- Une formation ou une rune ajoutée par un datapack apparaît seule, même sans texte de présentation.
- Les 10 combinaisons nommées restent secrètes : le livre dit qu'elles existent, sans donner leur nom ni leurs runes.
- Tout est lisible dès le début, même ce que la maîtrise du joueur ne permet pas encore.
- Textes en français et en anglais.

## 3. Cas limites

| Cas | Résultat |
|---|---|
| Recette d'un plan retirée ou refusée par le jeu | « Aucune recette connue » à la place |
| Petite fenêtre ou grande échelle d'interface | L'écran rétrécit et défile, rien ne sort du cadre |
| Datapack rechargé pendant la lecture | La page se met à jour à la prochaine ouverture |
| Deux joueurs lisent en même temps | Chacun a sa page |

## 4. Découpage

| Fichier | Rôle |
|---|---|
| `items/formation/FormationTreatiseItem` (nouveau) | L'objet, qui demande l'ouverture de l'écran |
| `client/guide/GuideScreen` (nouveau) | L'écran : sommaire, page, retour. Hérite de `CTDScreen` |
| `client/guide/GuidePage` (nouveau) | Interface d'une page : son titre et son contenu |
| `client/guide/GuideContents` (nouveau) | Dresse le sommaire, à partir des registres pour les formations et les runes |
| `client/guide/TextPage`, `FormationPage`, `RunePage` (nouveaux) | Les trois sortes de pages |
| `client/guide/BasicsPages` (nouveau) | Les 4 pages d'aide, avec les nombres pris dans les règles du jeu |
| `client/guide/GuideWriter` (nouveau) | Met en page : titres, lignes, liens |
| `client/guide/PlanRecipes`, `GuideBookmark` (nouveaux) | La recette d'un plan ; la dernière page lue |
| `client/ui/widget/UiLink` (nouveau) | Texte cliquable |
| `formation/effect/FormationEffect` et ses 19 effets | Nouvelle méthode `describe(level)` : ses valeurs à un niveau, en une ou plusieurs lignes |
| Données | Recette, modèle et texture de l'objet, traductions |

- Le livre réutilise `RuneEffect.describe`, déjà utilisé par le lorgnon : les deux disent toujours la même chose.
- Aucun nouveau message réseau : le client connaît déjà les formations, les runes et les recettes.
- Le client ne connaissait pas la maîtrise de formation du joueur. NeoForge la lui envoie maintenant, à lui seul, avec
  l'attachement `FORMATION`.
- L'écran ne calcule rien quand il est fermé.
- Ajouter une page plus tard : une classe `GuidePage` et une ligne dans `GuideContents`.

## 5. Hors périmètre

- Les autres sujets du mod : alchimie, royaumes, méditation.
- La recherche par mot et les marque-pages.
- Donner le livre à la première connexion.
- Dévoiler les combinaisons au fur et à mesure de leur découverte.

## 6. Critères d'acceptation

1. La recette donne le livre, et un clic droit l'ouvre en solo comme sur un serveur.
2. Le sommaire liste 4 pages d'aide, 20 formations et 10 runes, et chacune s'ouvre.
3. Les 170 effets de rune (17 formations × 10 runes) sont affichés, sans texte manquant, en français et en anglais.
4. Les valeurs affichées aux 4 niveaux sont celles des fichiers de données.
5. Une formation ajoutée par un datapack de test apparaît dans le livre.
6. Les liens et le bouton « Retour » fonctionnent, et le livre se rouvre à la dernière page.
7. L'écran est vérifié en images, de l'échelle d'interface 1 à 4.
8. Tous les tests existants passent encore.
