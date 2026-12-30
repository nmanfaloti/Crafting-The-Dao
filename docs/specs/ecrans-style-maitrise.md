# Specs : invités dans le menu O, et nos écrans dans le style de la page de maîtrise

Statut : **validée le 2026-12-26.** Lot 1 : validé. Lot 2 : validé. Lot 3 : validé. S'appuie sur [l'écran de secte](formations-ecran-secte.md), [les invités](formations-ecran-invites-alertes.md) et [la maîtrise](combat-mastery.md). Les valeurs marquées * sont des choix par défaut.

## 1. Objectif

1. Gérer ses invités depuis le menu O, sans aller cliquer sur une formation.
2. Donner à tous nos écrans l'aspect de la page de maîtrise (touche N).

## 2. Invités dans le menu O

Le menu O a deux onglets en haut : **Formations** (ce qu'il montre aujourd'hui) et **Invités**.

| Partie de l'onglet Invités | Contenu |
|---|---|
| À gauche | Mes invités : tête du joueur, nom, en ligne ou non. Une recherche au-dessus |
| À droite, un invité choisi | Son nom, ses 3 droits en toutes lettres avec leur explication, chacun à activer ou couper, et « Retirer » |
| À droite, personne de choisi | Inviter : les joueurs connectés pas encore invités, à cliquer, ou un nom à écrire |

- **La liste reste la même :** elle vaut pour toutes mes formations. Les 3 droits ne changent pas : Stockage, Téléportation, Commander.
- **Mêmes règles qu'aujourd'hui :** 50 invités au plus, il faut que le joueur soit connecté pour l'inviter, on peut le retirer même hors ligne, et il a alors 10 s pour partir.
- « Retirer » demande un second clic*, comme les autres boutons définitifs du menu O.
- L'onglet marche même sans aucune formation.
- La liste d'invités de l'écran d'une formation **reste**, avec le même dessin : c'est la même liste, vue à deux endroits.

## 3. Le style

Ce qu'on reprend de la page de maîtrise :

| Élément | Aspect |
|---|---|
| Fond | Nuit bleue en dégradé sur tout l'écran, le monde flou derrière. Plus de cadre autour de la page |
| Taille | Celle d'aujourd'hui, à l'échelle d'interface du joueur. Pas d'agrandissement à 92 % |
| Titres | Lettres de Minecraft en gras, dorées, avec un fin trait doré dessous |
| Textes | Lettres de Minecraft, claires ; gris doré pour ce qui est secondaire |
| Ce qui est coupé ou fermé | Signe éteint et petit cadenas |
| Boutons | Fond bleu nuit, bord doré fin qui s'allume au survol |

## 4. Écran par écran

Aucun écran ne perd de fonction ni de touche. La place des choses change peu : c'est surtout l'aspect.

| Écran | Contenu principal | Autour |
|---|---|---|
| Menu O, Formations | À gauche la liste et ses groupes (glisser-déposer gardé) | À droite la formation choisie : état, énergie restante et boutons |
| Menu O, Invités | Voir §2 | |
| Écran d'une formation | À gauche état, énergie, runes et boutons | À droite invités et journal |
| Téléportation : choix de la destination | La liste des destinations | |
| Salles secrètes | La liste des salles | |
| Livre guide | Le texte de la page | À gauche les chapitres, pliables, avec leur barre de défilement |
| Compétences (U) | Les 3 places, avec leur touche | À gauche les compétences apprises, à droite celle choisie |
| Percée d'une formation (mini-jeu) | Le jeu, sans limite de temps ; seules les vraies ouvertures s'allument, avec le cœur | Fond (monde net), titres et textes |
| Stockage | La grille d'objets, inchangée | Fond, titres et boutons |

**Pas touchés :** les écrans de l'équipe, donc la page de maîtrise, le mannequin, l'affinage et la réparation. L'infobulle du lorgnon non plus.

## 5. Règles techniques

- **Une base commune** pour nos pages (fond, titres, textes, boutons), dans des fichiers à nous. Un nouvel écran n'aura qu'à l'utiliser.
- **Fichiers de l'équipe :** on s'en sert (`UiSkin`, `UiTheme`…) sans les modifier. Leurs écrans ne changent donc pas.
- **Invités :** les actions passent par `GuestActions`, qui existe déjà. Le serveur vérifie tout ; un joueur ne peut changer que sa propre liste.
- La liste d'invités n'est envoyée que pendant que l'onglet est ouvert, et seulement quand elle change*.
- Une page doit rester lisible et utilisable à toute échelle d'interface, et en fenêtre étroite.
- Rien de nouveau n'est calculé quand aucun écran n'est ouvert.

## 6. Lots

Chaque lot commence par des **images à valider**, puis le code, les tests et des photos en jeu.

| Lot | Contenu |
|---|---|
| 1 | La base commune, et le menu O avec ses deux onglets |
| 2 | Écran d'une formation, destinations, salles secrètes, stockage |
| 3 | Livre guide, compétences, percée |

## 7. Vérifications

- Inviter, régler un droit et retirer depuis le menu O ; la même chose est visible dans l'écran d'une formation, et l'inverse.
- Un joueur ne peut pas changer la liste d'un autre.
- Refus : joueur hors ligne, soi-même, déjà invité, liste pleine.
- Dans le menu O : recherche, tri, groupes, glisser-déposer et renommage marchent comme avant.
- Photos de chaque écran à deux échelles d'interface et en fenêtre étroite.
