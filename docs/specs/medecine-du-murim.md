# Médecine du murim

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.remedy`, nombres dans `RemedySettings`, tests dans `RemedyGameTests`.

## Préparer
1. **Séchoir à Herbes** (bâtons et ficelle) : quatre herbes, sèches en 3 minutes. Compté par date, même chunk déchargé.
2. **Mortier** (pierres et bâton) : une herbe séchée, quatre tours de pilon à main nue. Accroupi, on reprend l'herbe encore entière.
3. La poudre part avec une fiole d'eau (**une infusion**) ou du papier (**deux cataplasmes**).

Une herbe séchée ne vieillit plus. Une herbe souillée compte pour un stade de moins. Les herbes à constitution ne se sèchent pas.

## Effets (Jeune / Mature / Ancestrale)
| Herbe | Infusion | Cataplasme |
|---|---|---|
| Ginseng | 15 / 30 / 60 % de la réserve de Qi ; méditation +10 / 20 / 30 % pendant 5 min | soigne 4 / 7 / 10 |
| Gingembre | ôte froid et lenteur ; vitesse +10 / 15 / 20 % pendant 2 / 3 / 4 min | ôte froid et lenteur ; soigne 2 / 3 / 4 |
| Rosée | toxicité −10 / −20 / −35 | éteint ; résistance au feu 10 / 20 / 40 s |
| Champignon de l'Ombre | vision nocturne 2 / 4 / 8 min | absorption 4 / 8 / 12 pendant 1 min |
| Les trois vénéneuses | antidote : ôte tout venin, puis immunité 1 / 3 / 6 min | ôte poison, lenteur, froid et paralysie |

- Un cataplasme se pose aussi sur un autre joueur ou un animal, d'un clic droit.
- Attente : 20 s entre deux infusions, 8 s entre deux cataplasmes, toutes herbes confondues.

## Images
Icônes : `tools/remedy_icons.py` (une couche teintée par `RemedyKind.color()`). Modèles : `tools/remedy_models.py`.
Pages 13 à 16 du Manuel de l'Herboriste.
