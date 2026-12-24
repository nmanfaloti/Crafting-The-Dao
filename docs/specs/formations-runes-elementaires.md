# Specs : runes élémentaires (formations modulaires)

Validées le 24 décembre 2026. S'appuient sur [la base des formations](formations-base-et-accumulation-qi.md), sur
[les runes et la durée](formations-runes-et-duree.md) et sur [le Bouclier Céleste](formations-bouclier-celeste.md).
Sans rune élémentaire, une formation reste exactement comme aujourd'hui.

> La consommation des cristaux a changé : les formations à runes consomment aussi, et aucune n'est plus sans durée.
> Voir [Cristaux, Source Spirituelle et aperçu](formations-cristaux-collecte-apercu.md).

## 1. Objectif

Ajouter à une formation des runes en plus de ses 4 coins. Chacune lui donne un effet, et leur mélange change à la fois
sa puissance et son dessin. Première étape : les 5 éléments, sur le Bouclier Céleste et l'Accumulation de Qi.

## 2. Comportement attendu

### Emplacements

- 4 emplacements, au milieu de chaque côté du carré, à la hauteur du centre. En 7×7, ils sont à 3 blocs du centre.
- Le nombre de runes actives dépend du niveau du propriétaire et du support :

| Maîtrise | Support | Runes élémentaires actives |
|---|---|---|
| Débutant | Runes | 1 |
| Intermédiaire | Runes | 2 |
| Avancé | Drapeaux et cœur | 3 |
| Grand Maître | Drapeaux et cœur | 4 |

- Au-delà d'Intermédiaire, une formation à runes garde 2 emplacements, comme elle garde déjà sa zone.
- Le côté choisi ne change rien à l'effet.
- Un même élément ne compte qu'une fois. Avec 4 emplacements pour 5 éléments, il faut toujours en laisser un.
- S'il y a trop de runes, elles comptent dans l'ordre nord, est, sud, ouest. Les autres restent éteintes.

### Tracer une rune élémentaire

- Pinceau runique dans la main principale, ingrédient dans l'autre main, clic droit au sol.
- Coût : 1 usure du pinceau et 1 ingrédient. Un refus ne coûte rien, et rien n'est consommé en créatif.

| Élément | Signe | Ingrédient | Couleur |
|---|---|---|---|
| Bois | 木 | Bambou | Vert |
| Feu | 火 | Charbon de bois | Rouge orangé |
| Terre | 土 | Boule d'argile | Ocre |
| Métal | 金 | Lingot de fer | Or blanc |
| Eau | 水 | Nénuphar | Bleu profond |

- Tous les ingrédients se trouvent dans l'Overworld, car un Débutant doit pouvoir s'en servir.
- Une rune élémentaire s'efface comme les autres runes : coup, eau, explosion, bloc du dessous retiré.
- Elle se trace avant ou après l'activation. La formation la prend en compte en 1 s au plus.
- Effacée, seul son effet s'arrête. La formation continue.

### Effets

Valeurs pour une rune de force 1 (voir « Harmonie et conflit »).

| Élément | Bouclier Céleste | Accumulation de Qi |
|---|---|---|
| Bois | Risque de rupture −50 %, et projectiles repoussés 40 % moins chers en cristal | Les plantes de la zone poussent 25 % plus vite |
| Feu | Le tireur d'un projectile repoussé brûle 4 s, s'il est à 32 blocs ou moins | Bonus de Qi +20 %, mais le cristal brûle 50 % plus vite |
| Terre | +10 points d'absorption, et dégâts d'explosion −30 % pour les joueurs de la zone | Le bord de la zone garde 80 % du bonus au lieu de 50 % |
| Métal | Le projectile repart vers son tireur, avec 80 % de sa vitesse au lieu de 50 % | Bonus de Qi +40 % au centre, mais le bord n'en garde que 30 % |
| Eau | Rend 1 point de vie toutes les 4 s aux joueurs de la zone | Rend 1 point de vie toutes les 4 s aux joueurs qui méditent |

- « Bonus de Qi » : ce que la formation ajoute au gain normal. Au niveau Débutant (×1,5), le bonus est de 0,5. Le Feu le
  porte à 0,6, donc ×1,6. Le Métal donne ×1,7 au centre.
- Plusieurs effets sur la même valeur s'additionnent avant d'être appliqués. Terre et Métal ensemble ont une force de 1,25 :
  le bord garde 50 + 37,5 − 25 = 62,5 % du bonus.
- Le Lien Mental affaiblit les runes comme le reste de la formation.
- Le Stockage et la Téléportation n'ont pas encore d'effets de runes : elles y restent éteintes, et l'infobulle le dit.

### Limites

| Valeur | Limite |
|---|---|
| Absorption de la foudre | 95 % au plus |
| Gain de Qi | ×6 au plus |
| Part du bonus gardée au bord | De 0 à 100 % |
| Vitesse d'un projectile renvoyé | 100 % de sa vitesse d'arrivée au plus |
| Réduction du risque de rupture, du coût des projectiles et des explosions | 80 % au plus |

### Coût

- Avec des drapeaux, chaque rune élémentaire active fait brûler le cristal 10 % plus vite. Le surcoût du Feu s'ajoute.
- Rien de plus avec une formation à runes ou une formation sans durée.

### Harmonie et conflit

Les 5 éléments suivent leur cycle traditionnel :

- **Harmonie** : Bois → Feu → Terre → Métal → Eau → Bois. Chacun nourrit le suivant.
- **Conflit** : Bois contre Terre, Terre contre Eau, Eau contre Feu, Feu contre Métal, Métal contre Bois.
- **Médiateur** : un conflit disparaît si l'élément qui les relie dans le cycle est présent. L'Eau et le Feu s'opposent,
  mais avec du Bois, l'Eau nourrit le Bois, qui nourrit le Feu.

Force d'une rune : 1, plus 0,25 par harmonie dont elle fait partie. Si elle a au moins un conflit, cette force est
ensuite divisée par 2.

| Runes actives | Exemple | Forces |
|---|---|---|
| 1 | Feu | 1 |
| 2, en harmonie | Bois, Feu | 1,25 et 1,25 |
| 2, en conflit | Eau, Feu | 0,5 et 0,5 |
| 3, qui se suivent | Bois, Feu, Terre | 1,25, 1,5 et 1,25 |
| 3, qui ne se suivent pas | Bois, Feu, Métal | 0,625, 0,625 et 0,5 |
| 4 | Bois, Feu, Terre, Métal | 0,625, 1,5, 1,5 et 0,625 |

- 3 runes qui se suivent donnent donc le meilleur équilibre. La 4e apporte un effet de plus, mais affaiblit les deux
  runes des extrémités.
- La force multiplie l'effet, y compris les inconvénients. Le Feu à 1,5 donne +30 % de bonus, et un cristal qui brûle
  75 % plus vite.
- Un conflit n'éteint rien et ne casse rien.

### Trios parfaits

Les 5 trios qui se suivent portent un nom et ont leur propre emblème au centre du cercle. Le jeu ne les annonce pas : le
nom apparaît dans l'infobulle quand le joueur les trouve.

| Trio | Nom |
|---|---|
| Bois, Feu, Terre | Renaissance du Volcan |
| Feu, Terre, Métal | Forge Céleste |
| Terre, Métal, Eau | Source de Jade |
| Métal, Eau, Bois | Pluie d'Automne |
| Eau, Bois, Feu | Aube du Printemps |

Le trio parfait n'ajoute pas de bonus : ses forces élevées suffisent. Avec une 4e rune, l'emblème et le nom
disparaissent.

### Apparence

Les 5 éléments donnent 30 mélanges, tous différents à l'œil. Ils ne sont pas dessinés un par un : chaque rune ajoute ses
couches au grand cercle.

1. **La rune** : son signe dans un médaillon, à l'encre une fois tracée, dans sa couleur une fois active.
2. **Un anneau à son motif**, autour du centre : feuilles, flammes, pierres, lames ou vagues. Chaque élément a sa
   place, dans l'ordre du cycle, et ils tournent un sens sur deux.
3. **Les liens** entre les runes : une lumière qui coule de l'une à l'autre pour une harmonie, un trait rouge brisé qui
   tremble pour un conflit. Un conflit réglé par un médiateur n'est pas dessiné.
4. **Des particules** légères de l'élément autour de la rune.
5. **Le dôme** du Bouclier prend une teinte légère, mélange des couleurs des runes actives. On voit toujours à travers.
6. **L'emblème** des trios parfaits, au centre.

- Une couche apparaît en 1 s quand sa rune s'allume, et disparaît en 1 s.
- Le cercle de base garde sa forme et ses couleurs : on reconnaît toujours la formation.
- L'aspect est validé sur maquette avant d'être intégré, avec les 5 trios et au moins un conflit.

### Infobulle

- Au centre, en détails : les runes actives avec leur force en %, les harmonies, les conflits, le nom du trio et les
  emplacements libres.
- Sur une rune élémentaire : son élément et ce qu'elle fait à cette formation, ou pourquoi elle est éteinte (trop de
  runes pour ce niveau, élément déjà présent, formation éteinte, sans effet sur cette formation).

### Cas limites

| Situation | Résultat |
|---|---|
| Rune élémentaire tracée ailleurs qu'à un emplacement | Elle reste éteinte et sans effet |
| La formation se relance avec une autre taille | Les emplacements suivent la nouvelle taille ; les anciennes runes s'éteignent |
| Rune partagée par deux formations | Elle compte pour les deux |
| Une des deux s'éteint | La rune reste allumée pour l'autre |
| Rupture du Bouclier | Une rune de coin s'efface, jamais une rune élémentaire |
| Emplacement dans un chunk non chargé | La rune garde son dernier état |
| Redémarrage du serveur | Les runes sont conservées, l'effet reprend en 1 s |
| Le propriétaire monte de niveau | Les runes en attente s'allument en 1 s |
| Plusieurs zones avec la même rune d'Eau ou de Bois | Seule la plus forte agit |
| Feu et Métal : tireur inconnu, comme un distributeur | Pas de brûlure ; le projectile rebondit normalement, avec la vitesse du Métal |
| Feu et Métal : tir du propriétaire | Repoussé comme aujourd'hui, sans brûlure ni retour vers lui |
| Feu : tireur joueur sur un serveur sans JcJ | Pas de brûlure |
| Bois sur le Bouclier, niveaux sans risque de rupture | Seule la baisse du coût en cristal agit |
| Terre sur un Bouclier Grand Maître, déjà à 95 % | Seule la baisse des dégâts d'explosion agit |

## 3. Découpage

| Élément | Rôle |
|---|---|
| Registre de données `ctdmod:formation_rune` (nouveau) | Une rune par JSON : signe, ingrédient, couleur, motif, élément nourri, élément opposé |
| `formation/rune/FormationRune` (nouveau) | Contenu de ce JSON |
| `formation/rune/RuneSet` (nouveau) | Runes actives d'une formation : ordre, doublons, harmonies, conflits, forces. Calcul pur, sans monde |
| `formation/rune/RuneCombination` (nouveau) | Trios parfaits, eux aussi en données : runes, nom, emblème |
| `formation/rune/ActiveRunes` (nouveau) | Cherche les runes dans les emplacements, les allume et donne leurs effets |
| `formation/rune/effect/RuneEffect` et `RuneEffectTypes` (nouveaux) | Contrat d'un effet de rune et liste des types, comme `FormationEffect` |
| Types d'effets (nouveaux) | Changer une valeur, soigner, faire pousser, brûler le tireur, renvoyer vers le tireur |
| `Formation` | Champ facultatif `runes` : pour chaque rune, ses effets sur cette formation |
| `FormationShape` | Donne les 4 emplacements |
| `FormationRunner`, `ActiveFormation` | Relit les runes chaque seconde et donne les `ActiveRunes` aux effets |
| `CelestialShieldEffect`, `QiGatheringEffect` et leurs gestionnaires | Demandent leurs valeurs aux `ActiveRunes` |
| `ElementalRuneBlock` et son entité (nouveaux) | La rune au sol ; reprend le comportement de `FormationRuneBlock` |
| `RuneDrawing`, `RuneBrushItem` | Tracé d'une rune avec un ingrédient |
| `client/render/formation/RuneLayers` (nouveau) | Couches ajoutées à n'importe quel grand cercle |
| `FormationDome` | Teinte |
| `art/formations/element_textures.py` (nouveau) | Peint les signes, anneaux, liens et emblèmes |

- Les cercles existants ne sont pas modifiés : `RuneLayers` dessine par-dessus.
- Les effets de soin et de pousse ne cherchent les joueurs et les blocs que dans la zone, et pas à chaque tick.
- `RuneSet` n'est recalculé que lorsqu'une rune, le niveau ou la zone change.

## 4. Extensibilité

- Nouvelle rune (Foudre, Vent, Ombre, Temps, Âme) : un JSON, et ses effets dans le JSON de chaque formation. Une rune
  sans élément nourri ni opposé n'a ni harmonie ni conflit.
- Nouvel effet : une classe et une ligne dans `RuneEffectTypes`, utilisable par toutes les formations.
- Nouveau trio ou combinaison nommée : un JSON et une image.
- Forces, limites, surcoût et nombre d'emplacements par niveau sont dans les données.
- Une nouvelle formation choisit ses effets de runes dans son JSON.

## 5. Hors périmètre

- Les runes Foudre, Vent, Ombre, Temps et Âme, chacune avec ses propres specs.
- Les effets sur le Stockage et la Téléportation.
- Tracer une rune élémentaire avec son Qi.
- La formation du Printemps Éternel : la rune de Bois reste volontairement bien plus faible, et n'agit que sur les
  plantes du jeu de base.
- Les nouvelles formations, comme Dix Mille Épées.

## 6. Critères de validation

1. Sans rune élémentaire, toutes les vérifications actuelles des formations passent sans changement.
2. Les 30 mélanges donnent les forces calculées par la règle, quel que soit l'ordre ou le côté des runes.
3. Chaque niveau active le bon nombre de runes, avec des runes comme avec des drapeaux.
4. Chaque effet du tableau est exact à force 1, puis à une force plus haute et plus basse. Chaque limite est respectée.
5. Le surcoût en cristal est exact, et nul sans cristal ou sans durée.
6. Tracer coûte 1 usure et 1 ingrédient ; un refus ne coûte rien.
7. Ajouter ou effacer une rune change l'effet en 1 s au plus, sans éteindre la formation.
8. Chaque ligne du tableau des cas limites est vérifiée.
9. Les 30 mélanges sont comparés en image, et tous se distinguent. Les 5 trios affichent leur emblème et leur nom.
10. Avec 4 runes, le dessin ajoute au plus 0,05 ms par image. Avec 100 formations à 4 runes, le serveur utilise au plus
    0,2 ms de plus par tick.
11. Un serveur dédié démarre, et un joueur qui arrive voit le bon mélange.
