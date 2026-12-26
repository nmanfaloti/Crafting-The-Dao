# Specs : écran « Mes formations » (touche O)

Statut : validé le 25 décembre 2026, codé et testé. Complète « Écran de secte » de `formations-douze-ameliorations.md`.

## 1. Objectif

L'écran est une simple liste. Avec beaucoup de formations, on s'y perd. Il doit permettre de **chercher, ranger en
groupes, renommer**, et voir le détail d'une formation sans aller sur place.

## 2. Disposition

| Zone | Contenu |
|---|---|
| Haut | Barre de recherche, filtre, tri, bouton « Nouveau groupe » |
| Gauche | Les groupes, à plier et déplier, avec leurs formations. Une ligne courte : nom, état, énergie |
| Droite | Le détail de la formation ou du groupe choisi |
| Bas | Le message quand une action est refusée, comme aujourd'hui |

## 3. Chercher, filtrer, trier

- **Recherche :** nom donné, type de formation, nom du groupe ou dimension. Accents et majuscules ne comptent pas. Les
  groupes qui contiennent un résultat s'ouvrent. Champ vidé : la liste revient comme avant.
- **Filtre :** Toutes, Problèmes, Allumées, Éteintes.
- **Tri dans chaque groupe :** Urgence (par défaut), Nom, Distance. Les autres dimensions viennent après.

## 4. Groupes

- On crée un groupe et on lui donne un nom, par exemple « Base principale ». Une formation est dans un seul groupe.
- Les autres sont dans « Sans groupe », toujours en bas. Il ne peut être ni renommé ni supprimé.
- **Ranger une formation :** on la glisse avec la souris et on la dépose sur un groupe, ouvert ou plié. Le bouton
  « Groupe » de son détail fait la même chose sans glisser.
- **Ranger les groupes :** on glisse le titre d'un groupe entre deux autres pour changer l'ordre.
- **Détail d'un groupe :** renommer, supprimer, « Tout allumer » et « Tout éteindre ».
- Supprimer un groupe demande deux clics. Ses formations retournent dans « Sans groupe », elles ne sont pas touchées.
- « Tout éteindre » demande aussi deux clics. Les deux boutons n'agissent que sur les formations chargées, et un message
  dit combien ont changé et combien n'ont pas pu.
- Le titre du groupe montre le nombre de formations, et une marque rouge si l'une a un problème, même plié.
- Une formation protégée par une Grande Protection reste en retrait sous elle si elles sont dans le même groupe. Sinon,
  le détail dit par laquelle elle est protégée.
- Limites : 20 groupes par joueur, noms de 24 caractères.
- Les groupes sont personnels et ne changent rien au jeu : ni énergie, ni lien, ni droits.

### Glisser-déposer

- Un simple clic choisit la ligne. Elle ne se met à glisser que si la souris bouge de quelques pixels, bouton enfoncé.
- La ligne suit la souris, à moitié transparente. Le groupe visé s'éclaire ; pour un groupe déplacé, un trait montre
  où il ira.
- Près du haut ou du bas de la liste, elle défile toute seule. Rester une demi-seconde sur un groupe plié l'ouvre.
- Lâcher ailleurs ou appuyer sur Échap annule, sans fermer l'écran.
- Déposer une formation sur « Sans groupe » la retire de son groupe.
- Une Grande Protection se déplace seule : les formations qu'elle protège restent dans leur groupe.
- Dans un groupe, l'ordre des formations vient du tri choisi : on ne le change pas à la main.
- Marche aussi pendant une recherche. L'ordre des groupes, lui, ne se change que sans recherche ni filtre.

## 5. Détail d'une formation

- **Renommer** : un champ, 24 caractères. Vide, elle reprend son nom normal. Marche même si elle est loin.
- Nom, type, niveau, état, énergie, lieu, distance et direction si elle est dans la même dimension.
- Ses runes, son groupe, et les 5 derniers événements de son journal.
- Boutons d'aujourd'hui : Allumer ou Éteindre, Alertes, et Ordre pour celles qui en ont un.
- Le nom donné s'affiche aussi dans l'écran de la formation, dans l'infobulle et dans les alertes. Seuls le propriétaire
  et ses invités le voient : un étranger voit le nom normal.
- Si elle n'est pas chargée : dernier état connu, sans runes ni journal, et boutons gris comme aujourd'hui.

## 6. Sauvegarde

- Groupes et noms sont gardés par le serveur avec le monde : on les retrouve depuis un autre ordinateur.
- Groupes pliés, filtre et tri sont gardés jusqu'à la fermeture du jeu.
- Les mondes actuels s'ouvrent sans rien perdre : tout commence dans « Sans groupe ».

## 7. Cas limites

| Cas | Résultat |
|---|---|
| Formation cassée | Elle quitte la liste et son groupe, et perd son nom |
| Plan repris, puis remis dans le même cœur | Elle revient dans « Sans groupe », sans nom |
| Deux groupes ou deux formations du même nom | Permis |
| Nom fait seulement d'espaces | Compte comme vide. Pour un groupe, il est refusé |
| Petit écran | Le détail remplace la liste, avec un bouton « Retour » |
| Liste reçue pendant qu'on écrit ou qu'on glisse | Le texte, la sélection, le défilement et la ligne glissée ne bougent pas |
| Formation cassée ou groupe supprimé pendant qu'on le glisse | Le déplacement est annulé |

## 8. Découpage

| Fichier | Rôle |
|---|---|
| `formation/sect/SectNotes`, `SectGroup` (nouveaux) | Groupes et noms écrits par un joueur |
| `formation/sect/SectEdit` (nouveau) | Tout ce qu'un joueur peut changer, et les limites. Un changement de plus = une ligne |
| `formation/sect/SectDetail` (nouveau) | Runes et derniers événements de la formation choisie |
| `formation/sect/SectViewers` (nouveau) | N'envoie que ce qui a changé |
| `formation/sect/SectRegistry`, `SectLine` | Gardent et montrent aussi les groupes et le nom donné |
| `network/SectEditPayload`, `SectDetailPayload` (nouveaux) | Demande de changement, et envoi du détail |
| `client/formation/sect/SectScreen` (déplacé) | Assemble les parties |
| `client/formation/sect/SectView`, `SectFilter` (nouveaux) | Ce que l'écran sait ; recherche, filtre et tri |
| `client/formation/sect/SectList`, `SectRow`, `SectDrag` (nouveaux) | La liste, une ligne, le glisser-déposer |
| `client/formation/sect/FormationDetail`, `GroupDetail`, `SectName`, `SureButton` (nouveaux) | La partie droite |
| `client/ui/UiSearch`, `client/formation/JournalView` (sortis de leur écran) | Recherche et journal, partagés |

- Réutilisés : champ de texte et recherche du livre, panneaux qui défilent, cases des runes, journal.
- Optimisation : le serveur ne renvoie la liste que si elle a changé, et le détail d'une seule formation à la fois.
  Recherche et tri se font chez le joueur. Écran fermé : aucun échange.
- Nombre de groupes et longueur des noms sont des constantes nommées, à un seul endroit.

## 9. Hors périmètre

- Se téléporter, ou recharger en cristaux à distance.
- Partager ses groupes, voir les formations d'un autre joueur, carte.
- Choisir plusieurs formations à la fois pour les glisser ensemble.

## 10. Critères de validation

1. Recherche, filtres et tris donnent le bon résultat avec 50 formations, dans plusieurs dimensions.
2. Groupes et noms reviennent après un redémarrage, et un ancien monde s'ouvre sans perte.
3. Glisser une formation ou un groupe avec de vrais clics donne le bon résultat, aussi après défilement.
4. Le serveur refuse les changements sur la formation d'un autre joueur, et les noms trop longs.
5. Un étranger ne voit jamais le nom donné.
6. Avec une liste qui ne change pas, rien de lourd n'est renvoyé. Images validées en grand et en petit écran.
