# Specs : Disque de formation (陣盤)

Statut : validé le 25 décembre 2026. Le dessin du disque reste à valider sur image.

## 1. Objectif

Un objet qui garde une petite formation déjà prête. On le lance au sol en voyage : elle s'allume tout de suite, sans
drapeaux ni runes à poser. En échange, elle est plus petite, moins forte et dure peu de temps.

## 2. Préparer un disque

1. **Fabriquer** un disque vierge (recette avec du cuivre, de l'améthyste et une perle de l'Ender).
2. **Graver :** clic droit avec le disque sur le centre d'une de vos formations, allumée ou éteinte. Le disque retient
   laquelle. La formation du centre n'est ni usée ni changée. On peut regraver un disque.
3. **Charger :** clic droit en l'air, le disque dans une main et des cristaux spirituels dans l'autre. Un cristal donne
   une charge, 3 au plus. La qualité du cristal ne change que la durée (§ 4).

L'infobulle montre la formation gravée, les charges et la durée. Un disque ne s'empile pas.

## 3. Utiliser un disque

- **Clic droit sur le sol :** le disque se pose, s'ouvre en 1 s et la formation s'allume. Une charge est dépensée.
- Le joueur qui le pose en devient le propriétaire. Ses amis et ses invités comptent comme d'habitude.
- **Clic droit accroupi, main vide, sur le disque :** le propriétaire le reprend. Le temps restant est perdu.
- **À la fin du temps :** la formation s'éteint et le disque reste au sol, fermé. Le propriétaire le reprend, ou le
  relance d'un clic droit s'il a encore une charge.
- **Un seul disque ouvert par joueur.** Aucune attente entre deux utilisations.
- Il se casse à la main en 3 s environ. Il tombe alors au sol avec sa gravure et ses charges : un ennemi peut le voler.

## 4. Niveaux

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Rayon de la zone | 3 | 4 | 5 | 6 |
| Durée, avec un cristal Mortel | 1 min | 1 min 30 | 2 min | 3 min |
| Force de la formation | Débutant | Intermédiaire | Intermédiaire | Intermédiaire |

- Chaque qualité de cristal au-dessus de Mortel ajoute 30 s. Avec des charges de qualités différentes, la plus ancienne
  part en premier.
- Le rayon ne dépasse jamais celui que la formation peut avoir normalement.
- Une vraie formation garde donc toujours l'avantage : plus grande, plus forte, avec des runes, et sans limite de temps
  tant qu'elle a de l'énergie.

## 5. Quelles formations

| Permises | Refusées |
|---|---|
| Accumulation de Qi, Cœur Serein, Bouclier Céleste, Œil Céleste, Dix Mille Épées, Neuf Foudres, Domaine de Pesanteur, Brume d'Illusion, Labyrinthe, Prison, Nirvana du Phénix, Sacrifice de Sang, Armée de Marionnettes | Téléportation, Stockage, Mur Fantôme, Dissimulation, Grande Protection, Source Spirituelle, Printemps Éternel, Rivière du Temps, Extermination des Immortels |

Les refusées servent à une base, ou demandent plus que le niveau Intermédiaire. C'est un réglage de chaque formation
dans les données.

Un disque n'accepte pas de runes élémentaires, ne se relie pas avec une Pierre de Vide et ne fusionne pas.

## 6. Apparence

- **L'objet :** un disque de bronze à 8 côtés, gravé des trigrammes, avec un cristal au centre. Un point s'allume pour
  chaque charge. Modèle 3D.
- **Au sol :** il se pose à plat, ses anneaux s'écartent et tournent, puis le cercle habituel de la formation s'étend.
- **Fin du temps :** le cercle clignote les 10 dernières secondes, puis les anneaux se referment.
- Dessin à valider sur image avant le code.

## 7. Cas limites

| Cas | Résultat |
|---|---|
| Disque vierge ou sans charge | Un message dit ce qu'il manque, rien n'est dépensé |
| Pas la place de le poser | Refus, rien n'est dépensé |
| Gravure sur le centre d'un autre joueur, sans plan ou d'une formation refusée | Refus avec un message |
| Niveau trop bas pour la formation gravée | Refus avec un message |
| Second disque posé par le même joueur | Refus tant que le premier est ouvert |
| Propriétaire à plus de 64 blocs, déconnecté ou dans une autre dimension | La formation s'éteint, le disque reste au sol |
| Mort du propriétaire | Elle continue jusqu'à la fin de son temps |
| Nirvana du Phénix qui sauve quelqu'un | Le disque se ferme et perd sa gravure |
| Explosion ou piston | Le piston ne le déplace pas. L'explosion le casse, et il tombe au sol |
| Posé dans la zone d'une vraie formation du même genre | La plus forte compte, comme aujourd'hui |
| Redémarrage du serveur | Le disque et son temps restant sont gardés |

Une formation de disque ne se perce pas : il suffit de casser le disque. Elle apparaît dans l'écran O tant qu'elle est
ouverte.

## 8. Découpage

| Fichier | Rôle |
|---|---|
| `items/formation/FormationDiscItem` (nouveau) | Graver, charger, poser, infobulle |
| `formation/disc/DiscContent` (nouveau) | La formation gravée et les charges, gardées sur l'objet |
| `formation/disc/DiscSettings` (nouveau) | Rayons, durées et distance, lus dans les données |
| `block/formation/FormationDiscBlock`, `blockentity/formation/FormationDiscEntity` (nouveaux) | Le disque au sol, et son temps restant |
| `formation/disc/OpenDiscs` (nouveau) | Quel joueur a déjà un disque ouvert |
| `client/render/formation/…` | Ouverture et fermeture des anneaux |
| `FormationSupport` | Une troisième sorte, sans coins à poser |
| `Formation` | Le réglage qui permet le disque |
| Recette, modèle, page du livre, textes | Données |

- `FormationRunner` fait marcher la formation, comme pour un cœur ou une rune centrale. Les effets ne changent pas.
- Le disque n'est qu'un nouveau centre : écran, amis, journal, cercle et infobulle sont réutilisés.

### Performances

- Un disque fermé ne calcule rien. Ouvert, il coûte autant qu'une formation normale de la même taille.
- La distance du propriétaire est regardée une fois par seconde, le temps restant est une date de fin et non un compteur
  envoyé à chaque instant.

## 9. Hors périmètre

- Lancer le disque à distance, ou le faire suivre le joueur.
- Trouver des disques déjà gravés dans le monde.

## 10. Critères de validation

1. Graver, charger, poser, reprendre et relancer marchent, en survie et à plusieurs.
2. Chaque formation permise marche avec un disque, chaque refusée donne un message.
3. Un disque n'est jamais perdu ni dupliqué : reprise, casse, explosion, redémarrage.
4. Les vraies formations se comportent comme avant.
