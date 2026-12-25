# Specs : formations à runes et durée des formations

Validées le 2026-12-23. Remplacent, dans [la base des formations](formations-base-et-accumulation-qi.md), ce qui touche
aux niveaux permis, aux zones et à la durée.

> La consommation des cristaux a changé : les formations à runes consomment aussi, et aucune n'est plus sans durée.
> Voir [Cristaux, Source Spirituelle et aperçu](formations-cristaux-collecte-apercu.md).

## 1. Objectif

Les runes servent aux débuts, avec des formations simples et fragiles. Les drapeaux deviennent l'étape supérieure, avec
une durée, puis sans durée au plus haut niveau.

## 2. Comportement attendu

### Progression

| Maîtrise | Support | Zone max | Bonus au centre | Durée |
|---|---|---|---|---|
| Débutant | Runes au pinceau | 7×7 | ×1,5 | Tant que les runes sont intactes |
| Intermédiaire | Runes, aussi avec son Qi | 11×11 | ×2 | Tant que les runes sont intactes |
| Avancé | Drapeaux et cœur | 17×17 | ×3 | Avec durée : le cristal brûle |
| Grand Maître | Drapeaux et cœur | 25×25 | ×4 | Avec ou sans durée, selon le cristal |

Au-delà d'Intermédiaire, les runes restent possibles et gardent la zone et le bonus d'Intermédiaire.

### Runes

- 4 runes de coin et 1 rune centrale, tracées au sol. Elles ne demandent aucune énergie.
- Clic droit main vide sur la rune centrale : activer ou éteindre.
- Une rune s'efface si on la frappe, si l'eau coule dessus, si une explosion la touche ou si le bloc dessous disparaît.
  Marcher dessus ne l'abîme pas.
- Rune effacée : extinction en 1 s au plus. Il faut la retracer, puis réactiver.

### Tracer les runes

| | Pinceau runique | Avec son Qi |
|---|---|---|
| Accès | Dès le début | Maîtrise Intermédiaire |
| Coût | Le pinceau s'use | 10 Qi par rune |
| Rune centrale | Pinceau en main, plan dans l'autre main | Plan en main, clic droit au sol |
| Rune de coin | Pinceau en main, sans plan | Plan en main, accroupi + clic droit au sol |

- Les deux méthodes donnent les mêmes runes. Le plan choisit la formation et n'est pas consommé.
- Pas assez de Qi ou maîtrise trop basse : refus avec un message, sans coût.
- Dépenser du Qi ne fait jamais perdre de niveau de cultivation.

### Durée des formations à drapeaux

- Avec durée : 10, 20, 40 ou 80 min par cristal selon sa qualité.
- Sans durée : Grand Maître et cristal Divin dans le cœur. Le cristal n'est jamais consommé. Avec une autre qualité, la
  formation garde une durée.
- Elle s'arrête si on l'éteint, si on reprend le cristal, ou si un drapeau ou le cœur est cassé.
- L'infobulle affiche « Permanente » à la place du temps restant.

### Apparence

- Rune éteinte : encre rouge, 靈 aux coins et 陣 au centre. Allumée : or et jade, avec de la lumière.
- Le tracé se dessine en tournant : 0,5 s pour un coin, 1 s pour le centre.
- Formation active : un grand cercle lumineux relie les runes. De l'extérieur vers l'intérieur :
  1. un anneau de caractères, fixe, qui passe par les 4 runes de coin, avec de la lumière qui s'en élève ;
  2. une étoile à 8 branches et un carré, tracés de rune en rune ;
  3. l'anneau des 8 trigrammes, qui tourne lentement ;
  4. une étoile fine à 12 branches, qui tourne dans l'autre sens autour de la rune centrale.
- Ouverture en 2 s : runes, étoile, anneaux, lumière. Fermeture en sens inverse, les runes s'éteignent en dernier.
- Le cercle s'adapte à la zone, les runes gardent leur taille. La zone réelle reste le carré.
- Avec des drapeaux, le grand cercle s'affiche aussi, à la place de l'anneau autour du cœur.

### Cas limites

- Joueur sous le niveau Avancé avec un cœur : refus, avec un message.
- Cœur déjà actif d'un joueur trop bas niveau : il s'éteint, le contenu reste récupérable.
- Propriétaire, XP, Lien Mental et zones superposées : mêmes règles que la base.

## 3. Découpage

| Élément | Rôle |
|---|---|
| `FormationRuneBlock`, `FormationCenterRuneBlock` et leurs entités | Runes, et logique de la rune centrale |
| `RuneDrawing`, `RuneCost` | Règles communes du tracé, et coût de chaque façon de tracer |
| `RuneBrushItem`, `FormationPlanItem` | Tracent, chacun avec son coût |
| `FormationSupport` | Runes ou drapeaux : blocs des coins et niveaux permis |
| `FormationRunner` | Partie commune (propriétaire, activation, zone), sortie de `FormationCoreEntity` |
| `FormationHost` | Ce que le centre fournit à `FormationRunner` : plan et énergie |
| `FormationInsight` | Infobulle commune au cœur et à la rune centrale, remplace `FormationCoreInsight` |
| `FormationCircle`, `RunePicture` | Dessin du grand cercle et des runes |
| `FormationFuel` (modifié) | Durée par qualité, et condition du « sans durée », dans les données |
| `FormationShape`, `FormationCoreEntity`, infobulle, textes, recettes | Adaptés |

## 4. Extensibilité

- Un futur support s'ajoute dans `FormationSupport`, une autre façon de tracer utilise `RuneDrawing`.
- Chaque formation marche avec les deux supports, sans nouveau code.

## 5. Hors périmètre

Les autres formations et l'obtention des cristaux.

## 6. Critères de validation

1. Les vérifications actuelles passent, adaptées aux nouvelles règles.
2. Chaque façon d'effacer une rune éteint la formation.
3. Les deux façons de tracer donnent la même formation ; un refus ne coûte ni Qi ni usure.
4. Grand Maître avec un cristal Divin : rien n'est consommé, même après un redémarrage.
5. Avancé avec un cristal Divin : 80 min. Grand Maître avec un cristal Ciel : 40 min.
6. L'apparence des runes et du pinceau est validée sur maquette avant d'être intégrée.
