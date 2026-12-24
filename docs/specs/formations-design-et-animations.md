# Specs : design et animations des formations

Validées le 2026-12-23. Complètent [la base des formations](formations-base-et-accumulation-qi.md).

## 1. Objectif

Remplacer les modèles provisoires du cœur et du drapeau par un vrai design, avec des animations qui montrent si la
formation est active.

## 2. Comportement attendu

| | Éteint | Actif |
|---|---|---|
| **Cœur** | Autel de pierre, bois rouge, or et jade, avec un taiji gris | Le taiji s'allume et tourne à plat |
| **Anneau** | Caché | Les 8 trigrammes brillent et tournent en sens inverse autour du cœur |
| **Drapeau** | Fanion rouge et or marqué 陣 (« formation »), qui ondule doucement | Il ondule plus fort et le 陣 brille |

- L'anneau ne s'affiche que pour une formation sans grand cercle avec des drapeaux (`circle_with_flags`). Les quatre
  formations actuelles affichent toutes leur grand cercle à la place.
- **Activation** : l'anneau s'agrandit depuis le cœur en 1 s. Il se referme à l'extinction.
- Le cœur devient un peu plus bas qu'un bloc (12 pixels sur 16). On médite assis sur le taiji.
- Le drapeau fait presque 2 blocs de haut, mais n'en occupe qu'un. Tous les fanions pointent vers l'est, quelle que soit
  la direction du joueur à la pose.
- Les particules restent.

### Cas limites

- Un drapeau partagé par deux formations reste allumé tant que l'une des deux marche (il peut s'éteindre 1 s au plus).
- Cœur cassé : ses drapeaux s'éteignent.
- Bloc posé juste au-dessus d'un drapeau : le mât le traverse, sans effet sur la formation.
- Les drapeaux déjà posés restent valides.

## 3. Découpage

| Fichier | Rôle |
|---|---|
| `client/render/formation/FormationCoreRenderer` | Taiji et anneau |
| `client/render/formation/FormationFlagRenderer` | Fanion qui ondule |
| `client/render/formation/FormationVertices` | Écriture des sommets, commune aux deux |
| `blockentity/formation/FormationFlagEntity` | Permet au drapeau d'être animé, sans logique |
| `blockentity/component/Transition` | Passage progressif entre éteint et allumé |
| `FormationFlagBlock` (modifié) | État allumé |
| `FormationCoreBlock` (modifié) | Nouvelle forme, plus basse |
| `FormationCoreEntity` (modifié) | Allume et éteint les drapeaux |
| `CTDBlocks`, `CTDBlockEntities`, `CTDClientMod` (modifiés) | Enregistrements |
| `art/formations/` | Fichier Blender et scripts d'export des modèles et textures |

## 4. Extensibilité

Chaque formation pourra plus tard avoir sa propre couleur ou son propre anneau. Pour l'instant, toutes partagent ce
design.

## 5. Hors périmètre

Les cristaux, l'icône du plan, les sons, les effets Photon et le dôme du Bouclier Céleste.

## 6. Critères de validation

1. Le projet compile, et les vérifications de la base passent toujours.
2. Les drapeaux s'allument et s'éteignent avec la formation, y compris si le cœur est cassé.
3. En jeu : design fidèle à la maquette, animations fluides, aucune texture manquante.
4. L'anneau reste visible quand le cœur sort du bord de l'écran.
