# Spec : Lorgnon du Discernement et infobulle des blocs visés

Statut : validée le 2026-12-23.

## Objectif
Un lorgnon, tenu en main ou porté sur la tête, affiche près du viseur une infobulle sur le bloc visé : son état, ses problèmes, la prochaine étape et ce qui manque, comme les lunettes d'ingénieur de Create. Le système doit permettre plus tard d'obtenir cette vision autrement (formation incrustée, niveau de Qi).

## Comportement attendu

### Le lorgnon
- Item « Lorgnon du Discernement » (`ctdmod:discerning_lorgnette`), non empilable.
- Il donne la vision en **main principale, en seconde main ou sur la tête**. Un clic droit le porte sur la tête, comme un casque, et il apparaît alors sur le visage du joueur.
- Recette d'établi : 3 lingots d'or + 2 vitres.

### L'infobulle
- Elle s'affiche à droite du viseur quand on vise un bloc qui fournit des infos, aux couleurs du thème du mod.
- **Sans lorgnon**, seuls les **problèmes** s'affichent, comme « Overstressed » dans Create.
- **Avec le lorgnon**, tout s'affiche : titre, état, problèmes, prochaine étape et ce qui manque.
- **Accroupi avec le lorgnon**, des détails en plus s'ajoutent.
- Les lignes ont un type, chacun avec sa couleur, son icône et sa règle d'affichage : état, problème, prochaine étape, manque, détail.
- Rien ne s'affiche si le bloc ne fournit pas d'infos, si on vise une entité ou le vide, si l'interface est masquée (F1) ou si un écran est ouvert.

### Premier bloc branché : le chaudron d'alchimie

| Situation | Ce qui s'affiche |
|---|---|
| Vide | État « Vide » ; prochaine étape « Ajoutez des ingrédients » |
| Ingrédients sans recette complète | Problème « Aucune recette complète ». Pour 2 recettes possibles au plus, le nom du résultat et ce qui manque (ex. « 1 × Lingot d'or ») |
| Recette prête, pas de feu | Problème « Aucune flamme sous le chaudron » |
| Recette prête, flamme trop faible | Problème « Flamme trop faible (rang X requis) » |
| Recette prête, feu OK | État « Prêt : Diamant » ; prochaine étape « Clic droit main vide pour raffiner » |
| Raffinage en cours | État « Raffinage : 45 % » |
| Résultat présent | Prochaine étape « Accroupi + clic droit pour récupérer » |
| Accroupi | Détails : rang de la recette, flamme détectée et son rang, liste du contenu |

### Cas limites et erreurs
- Une recette retirée par un datapack signifie simplement « aucune recette ».
- Une flamme inconnue côté client signifie simplement « pas de flamme ».
- Toutes les données de l'infobulle sont lues côté client, sans nouveau paquet réseau. Le contenu, la recette et l'état du raffinage sont déjà synchronisés. Le registre des flammes est désormais envoyé aux clients (changement dans `CTDRegistries`).

## Découpage

| Fichier | Rôle |
|---|---|
| `insight/InsightSource.java` | Interface « ce joueur a-t-il la vision ? » |
| `insight/InsightSources.java` | Liste des sources enregistrées ; `hasInsight(player)` vaut vrai si une source l'accorde |
| `insight/EquippedItemSource.java` | Source : un item du tag `ctdmod:grants_insight` en main, en seconde main ou sur la tête |
| `insight/InsightProvider.java` | Interface qu'un block entity implémente pour remplir son infobulle |
| `insight/InsightTooltip.java` | Construit les lignes (`status`, `problem`, `nextStep`, `missing`, `detail`) |
| `insight/InsightLineKind.java` | Table des types de ligne : couleur, icône, visible sans vision ou non, accroupi seulement ou non |
| `insight/InsightContext.java` | Contexte : joueur, monde, position, vision, accroupi |
| `items/LorgnetteItem.java` | L'item, qui se porte sur la tête |
| `blockentity/alchemy/AlchemyCauldronInsight.java` | Calcul des infos du chaudron (le block entity délègue) |
| `client/insight/InsightOverlay.java` | Couche d'interface : trouve le bloc visé et dessine l'infobulle avec l'UI du mod (`UiPanel`, `UiLabel`, `UiTheme`) |
| Modifiés | `CTDItems` (enregistrement), `CTDClientMod` (couche d'interface), `AlchemyCauldronEntity` (implémente `InsightProvider`), `CTDRegistries` (synchro des flammes), traductions en/fr |
| Données | tag `ctdmod:grants_insight`, recette, modèle et texture du lorgnon |

**Modèle du lorgnon** : conçu dans Blender, dans un style murim (or gravé, verres ronds, manche décoré) mais « Minecraft » : quelques cubes, texture basse résolution aux pixels nets. Exporté en modèle JSON Minecraft (cubes) avec sa texture, avec l'affichage réglé en main, sur la tête (sur les yeux) et dans l'inventaire.

## Extensibilité
- **Nouvelle façon d'avoir la vision** (formation incrustée, niveau de Qi) : écrire une classe `InsightSource` et l'enregistrer, sans toucher au reste. Exemple prévu en commentaire : une source qui lit le niveau dans `CultivationData`.
- **Nouvel item de vision** : l'ajouter au tag `ctdmod:grants_insight`, sans code.
- **Nouveau bloc** (forge, formation…) : son block entity implémente `InsightProvider`.
- **Nouveau type de ligne** : ajouter une entrée à `InsightLineKind`.

## Hors périmètre
- La refonte des infobulles d'items (le grade) : tâche séparée.
- Les sources de vision par formation ou par Qi : seulement prévues, pas codées.
- Les infos sur les blocs vanilla et les entités.
- Un emplacement d'accessoire (Curios) et la compatibilité Jade/WTHIT.

## Critères de validation
- Compilation OK, et gametest sur serveur dédié : le mod démarre (aucune classe client chargée) et la source « item équipé » marche en main, en seconde main et sur la tête.
- Gametest du calcul des infos du chaudron pour chaque situation du tableau.
- En jeu :
  - lorgnon en main, en seconde main, puis sur la tête : infobulle complète ;
  - sans lorgnon, seuls les problèmes s'affichent ;
  - accroupi, les détails s'ajoutent ;
  - le lorgnon apparaît bien sur le visage ;
  - pas d'infobulle sur un bloc sans infos, ni avec F1.
