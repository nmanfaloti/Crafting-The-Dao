# Specs : Armée de Marionnettes (傀儡陣)

Statut : validée et codée le 24 décembre 2026, avec le design et la taille réglable (§ 2.1), après
[l'écran](formations-ecran-invites-alertes.md) et [percer une formation](formations-percer.md).

## 1. Objectif

Une 21e formation qui anime des guerriers de pierre. Ils patrouillent dans la secte et attaquent les ennemis.

## 2. Comportement

- Quand la formation s'allume, les marionnettes sortent du sol autour du cœur. Éteinte, elles y rentrent.
- Elles patrouillent dans la zone. Si la formation est reliée à une **Grande Protection**, elles défendent aussi les
  zones des autres formations reliées, dans les 64 blocs autour de leur cœur.
- Elles attaquent les monstres et les joueurs ennemis, avec les mêmes règles que les autres formations. Elles ne
  touchent jamais le propriétaire, son équipe, ses invités, leurs animaux ni les villageois.
- Elles poursuivent un ennemi jusqu'à 8 blocs hors de la zone, puis reviennent. Bloquées, elles rentrent dans le sol et
  ressortent près du cœur.

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Marionnettes | 1 | 2 | 4 | 6 |
| Vie | 40 | 60 | 90 | 130 |
| Dégâts par coup, un coup par seconde | 5 | 7 | 10 | 14 |

- **Hors combat :** elles se réparent de 1 point de vie par seconde.
- **Détruite :** elle se reforme seule après 60 s. Le propriétaire peut la reformer tout de suite depuis l'écran, pour
  10 % de son Qi maximum.
- Elles ne laissent rien tomber, ne cassent rien, ne piétinent pas les cultures et passent les portes sans les casser
  (à la taille de 2 blocs).
- **Énergie :** cristaux ×2, comme la Dissimulation.
- **Tailles et hauteur :** celles de la plupart des formations. Zone ronde.
- **Percée :** elles restent figées en statue pendant toute la durée, et ne prennent pas de dégâts.

### 2.1 Taille

- Le propriétaire choisit la taille dans l'écran de la formation : **2, 2,5, 3, 3,5 ou 4 blocs**. 2 par défaut.
- Elle vaut pour toutes les marionnettes de la formation, tout de suite.
- La vie, les dégâts et l'énergie ne changent pas. La portée des coups grandit avec la taille.
- Pas assez de place à l'endroit où se trouve une marionnette : elle garde sa taille, l'écran le dit, et elle prend la
  nouvelle dès qu'elle a la place.

## 3. Runes

| Rune | Effet | Rune | Effet |
|---|---|---|---|
| Bois | Réparation ×2, même en combat | Foudre | 1 coup sur 4 frappe aussi un ennemi proche, à 50 % |
| Feu | Les coups enflamment 3 s | Vent | Vitesse +25 % |
| Terre | Vie +30 % | Ombre | Invisibles pour un étranger à plus de 8 blocs |
| Métal | Dégâts +25 % | Temps | Se reforment en 30 s au lieu de 60 s |
| Eau | Les coups ralentissent de 30 % pendant 2 s | Âme | Chaque ennemi tué leur rend 20 % de vie |

## 4. Apparence

- Un guerrier de terre cuite et de pierre, haut de 2 à 4 blocs, avec des liserés d'or et une hallebarde. Ses yeux et ses
  fissures brillent de la couleur de la formation.
- Même style « sculpté en pixels » que les objets de l'équipe, avec des animations de marche, d'attaque, de sortie du
  sol et de statue.
- La formation a son cercle, sa rune centrale, sa page dans le livre et son plan (papier, cristal,
  pierre taillée sculptée).
- Images du guerrier, de ses poses et du cercle validées le 24 décembre 2026.

## 5. Cas limites

| Cas | Résultat |
|---|---|
| Chunk déchargé ou redémarrage | Les marionnettes reviennent avec leur vie ; jamais en double |
| Une marionnette hors des chunks chargés | Elle revient près du cœur |
| Pas de place autour du cœur | Elle attend une place libre et le dit dans l'écran |
| Rune ou niveau changé | La vie garde la même proportion |
| Plus d'énergie ou cœur détruit | Elles rentrent dans le sol tout de suite |
| Redémarrage pendant une percée | Les statues sont absentes jusqu'à la fin de la percée, puis les marionnettes reviennent |
| Deux Armées reliées à la même Protection | Permis ; au plus 12 marionnettes pour la secte |
| Ennemi tué par une marionnette | Comme avec un golem : pas d'expérience ni de butin réservé aux joueurs |

## 6. Découpage

| Fichier | Rôle |
|---|---|
| `formation/puppet/PuppetArmyEffect` (nouveau) | L'effet et son tableau de niveaux |
| `formation/puppet/PuppetArmy` (nouveau) | Suit les marionnettes : apparition, retour, reformation |
| `formation/puppet/StonePuppet` (nouveau) | L'entité : vie, coups, animations |
| `formation/puppet/PuppetGuardGoal` (nouveau) | Patrouille, poursuite et retour |
| `formation/puppet/PuppetPlaces` (nouveau) | Où elles peuvent sortir du sol ou marcher |
| `formation/puppet/PuppetData`, `PuppetState` (nouveaux) | Ce qui est sauvegardé : vie, retour, taille |
| `formation/rune/effect/StrikeNearbyEffect`, `HidePuppetsEffect` (nouveaux) | Runes Foudre et Ombre |
| `client/render/formation/puppet/StonePuppetRenderer`, `PuppetPose` (nouveaux) | Dessin du guerrier et ses poses |
| `client/render/formation/PuppetCircle` (nouveau) | Le cercle |
| `FormationTicker.freeze`, `FormationEffect.setting`, `FormationAction.SETTING` | Attendre pendant une percée ; bouton de réglage |
| `CTDEntities`, `FormationEffectTypes`, `RuneEffectTypes`, `RuneValues` | Enregistrement et nouvelles valeurs de runes |
| `data/…/formation/puppet_army.json`, plan, textes, livre | Données, sans code en plus |

## 7. Extensibilité

- Nombre, vie, dégâts, portée, tailles et runes dans le JSON de la formation.
- L'apparence est un modèle à part : d'autres guerriers pourront s'ajouter.

## 8. Hors périmètre

- Donner des armes ou une armure aux marionnettes. Les ordres sont dans les
  [douze améliorations](formations-douze-ameliorations.md), § 6.
- Des marionnettes à distance (arc, sorts).

## 9. Critères de validation

1. Nombre, vie et dégâts exacts aux 4 niveaux ; chaque rune a son effet.
2. Un ennemi est attaqué ; un ami, un invité, un animal ou un villageois ne l'est jamais.
3. Elles défendent une autre formation reliée, reviennent toujours, et ne sont jamais en double après un redémarrage.
4. Le temps de calcul est mesuré avec 12 marionnettes et 40 monstres.
5. Les cinq tailles changent la zone de collision et la portée, sans changer la vie ni les dégâts.
6. Guerrier, animations et cercle vérifiés en images. Les tests existants passent.
