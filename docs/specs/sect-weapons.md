# Spec : Les armes des sectes

Statut : **modèles validés sur images, codés.** Décisions prises le 2026-12-27. Complète `sect-outfits.md`.

## Objectif
Chaque membre d'une secte se bat avec l'arme de sa secte et de son rang, et peut la laisser à celui qui le bat.

## Décisions

| Sujet | Choix |
|---|---|
| Nombre | 41 : dix sectes, trois rangs, la faux de l'ancien du Démon Céleste, et une arme pour chacun des dix chefs |
| Aspect | Réaliste, sculpté, pierres serties ; les pierres des maîtres vivent un peu |
| Dégâts | Un peu plus par rang : 7, 8, 9 pour une épée (une arme Mortelle fait 7) |
| Armes des chefs | Mêmes dégâts et même chance de tomber qu'une arme de maître *(choix par défaut)* ; les dégâts se règlent à part, `LEADER` dans `SectWeapons` |
| Butin | Comme les tenues : 15 % disciple, 10 % expert, 5 % maître |
| Pouvoirs | Aucun : réservés aux armes divines |
| Sabre des Peng | Une sorte d'arme à part, pas un katana. Tant que ses propres coups ne sont pas faits, il se manie comme une épée |

## Armes

| Secte | Arme |
|---|---|
| Mont Hua, Wudang, Taoïstes, Namgung, Démon Céleste | Épée |
| Peng | Sabre |
| Yang | Lance |
| Tang | Dagues |
| Shaolin | Gantelets |
| Dongying | Katana, avec un fourreau par rang |
| Ancien du Démon Céleste | Faux |

### Armes des chefs (validées sur images le 2026-12-31)

| Chef | Arme |
|---|---|
| Mont Hua | Lame claire où court une branche de prunier en fleurs, garde en fleur d'argent et d'encre, deux rameaux fleuris, poignée de jade blanc |
| Peng | Acier noir rayé d'or comme le tigre, trois crochets sur le dos, 王 (« roi ») sur la garde |
| Shaolin | Or et rouge, roue de la loi sur le dos de la main, lotus ouvert au poignet, pointes sur les phalanges |
| Yang | Laque noire filetée d'or, longue feuille au filet de rubis, un croissant d'acier de chaque côté |
| Wudang | Lame moitié nuit, moitié jour ; yin-yang et nuages dans la garde, anneau de jade |
| Tang | Huit pattes d'araignée en acier autour d'une améthyste, poison vert dans la gorge de la lame |
| Taoïstes | Lame bleu nuit où passent la rivière d'étoiles et les sept étoiles, garde en étoile d'or |
| Namgung | Large et droite, veine d'azur jusqu'à la pointe, garde en couronne |
| Dongying | Acier bleu profond au tranchant d'écume, garde en vagues qui se brisent, fourreau bleu couvert d'écume |
| Démon Céleste | Lame noire ondulée au tranchant rouge, veine de rubis, garde en ailes de feu |

## Découpage

| Élément | Rôle |
|---|---|
| `sect/weapon/SectWeapons` | Les objets : secte, rang, sorte d'arme, dégâts |
| `sect/weapon/SectWeaponItem` | Une arme Mortelle qui dit à qui elle est |
| `data/ctdmod/ctdmod/sect/*.json` | `weapon` : l'arme d'un rang et sa chance de tomber |
| `client/forge/weapon/SectLooks` | Quel modèle pour quelle arme |
| `client/forge/weapon/*` (`MountHuaSword`, `PengSabre`…) | Les modèles |

## Commandes
`/ctd dev weapon <secte> <rang>` donne l'arme ; elle est aussi dans l'onglet créatif des sectes.

## Hors périmètre
Techniques propres aux sectes, coups du sabre, équilibrage, fabrication.

## Critères de validation
- Test : chaque rang a son arme, ses dégâts, sa chance de tomber et un style qui va avec ; aucune ne se confond avec une autre.
- Images en fenêtre cachée : portée, en garde, en frappe.
