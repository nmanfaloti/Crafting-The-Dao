# Specs : voir les places des runes

Statut : validé le 25 décembre 2026, codé et testé.

## 1. Objectif

Une formation a 4 places pour les runes ajoutées (feu, eau, ombre…), au milieu de chaque côté. Aujourd'hui rien ne les
montre : il faut compter les blocs. Le joueur peut désormais les afficher **en surbrillance, s'il le souhaite**.

## 2. Comportement

- Un bouton « Places des runes » dans l'écran de la formation les affiche ou les cache. Cachées par défaut.
- Il est là pour le propriétaire et ses invités, si la formation accepte des runes.
- Seul le joueur qui a cliqué voit la surbrillance. Une seule formation à la fois.
- Elle reste jusqu'à ce qu'on la cache, qu'on s'éloigne à plus de 64 blocs de la zone ou qu'on quitte le monde.
- Elle marche formation allumée ou éteinte. S'il manque des coins, elle montre les places à la taille de l'hologramme
  « Emplacement », et elles bougent avec lui dès qu'un coin est posé.

### Ce qu'on voit

Un carré lumineux au sol à chaque place, avec un trait vertical fin pour le repérer de loin.

| Couleur | Sens |
|---|---|
| Bleu clair, qui pulse doucement | Libre : on peut tracer une rune ici |
| Vert | Une rune y est et fonctionne |
| Orange | Une rune y est mais ne sert à rien (en double, de trop, ou refusée par cette formation) |
| Rouge | Impossible de tracer : place prise par un bloc, ou pas de sol plein dessous |
| Gris | Place libre, mais le maximum de runes de ton niveau est déjà atteint |

- En visant une place, un petit texte dit laquelle c'est et pourquoi : « Place nord, libre (1 rune sur 2) ».
- Formation éteinte : les runes ne sont pas encore comptées. Une place occupée est alors blanche : « Rune posée ».

## 3. Cas limites

| Cas | Résultat |
|---|---|
| La formation change de taille | Les places suivent |
| Cœur cassé, plan repris ou formation qui n'accepte pas de rune | La surbrillance disparaît |
| Le joueur n'est plus invité | Elle disparaît |
| Place dans un endroit non chargé | Pas dessinée |

## 4. Découpage

| Fichier | Rôle |
|---|---|
| `client/render/formation/RuneSlotHighlight` (nouveau) | Quelle formation est montrée, et le dessin |
| `client/formation/FormationScreen` | Le bouton |
| `FormationShape.runeSlots`, `ActiveRunes`, `FormationRunner.missingShape`, `GhostBlocks` | Réutilisés |

- Tout se passe chez le joueur : rien de plus sur le réseau ni sur le serveur.
- L'état des 4 places est regardé une fois par tick, pas à chaque image. Rien n'est calculé quand c'est caché.

## 5. Hors périmètre

- Tracer les runes automatiquement, ou conseiller quelle rune choisir.

## 6. Critères de validation

1. Les 4 places montrées sont exactement celles où une rune fonctionne, dans toutes les tailles.
2. Chaque couleur est vérifiée en image, de jour et de nuit.
3. Un autre joueur ne voit rien, et un étranger n'a pas le bouton.
4. Aucun coût mesurable quand c'est caché.
