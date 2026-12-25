# Concept : la Forge

Statut : **choix principaux faits par Logan le 2026-12-24** (voir 11), style A (bronze et braises)
choisi. Le parcours complet est codé (`forge/`, `client/forge/`) ; tous les chiffres restent à équilibrer. Il manque la
signature de sang, et la formation et la réparation du marteau.

## 1. Objectif

Forger des armes dont la qualité dépend de trois choses : l'adresse du joueur, l'endroit où il forge et sa cultivation.

## 2. Déroulement (en place dans le mod)

Trois postes : **foyer de forge**, puis **enclume spirituelle**, puis **bac de trempe**. Entre deux postes, le joueur porte
le métal avec son Qi, sans le toucher : liquide au sortir du foyer, lame encore rouge au sortir de l'enclume.

1. **Matériaux** : le joueur les pose un par un dans le foyer. Chaque arme a sa recette (`recipe/forging/`) :
   le métal vient du rang, l'ébauche du type d'arme. Immortel et Primordial reforgent l'arme du rang précédent.
2. **Élément** (au choix) : mousse (Bois), poudre de blaze (Feu), spéléothème (Terre), or (Métal), glace bleue (Eau).
3. **Fonte**, au foyer (`Heating.java`) : il faut un feu dessous, ou la flamme du forgeron. Des cercles se referment en
   rythme, on les touche quand ils se ferment. Le dernier de chaque métal se tient : on suit la goutte. Croix rouge : une
   scorie, à laisser passer. Le climat change le rythme. Le foyer rend le **métal en fusion**, qui a déjà sa qualité.
4. **Coulée**, à l'enclume : le métal remplit le moule. Maintenir pour verser plus fort et suivre le tracé ;
   trop de métal déborde. **Maj** tapote le moule quand le métal passe sur une bulle d'air.
5. **Martelage** : des cercles se referment sur la lame, on frappe quand ils se ferment. Un coup baisse le métal de 2 et
   monte ses voisins de 1 : il faut retrouver la silhouette avant que le métal refroidisse. Cercle rouge : un piège.
   La lame a **deux faces**, **Maj** la retourne. Chaque coup la voile : après 3 coups de trop du même côté, elle n'en prend plus.
6. **Replier ou continuer** : replier rend l'arme plus forte, mais le tour suivant est plus rapide et sans pièges signalés.
7. **Veines de Qi**, dès Céleste : suivre le cycle des cinq éléments sur l'arme en 3D ; cycle inversé en Primordial.
   Le Qi s'échappe : trop lent, le dernier point s'éteint. **Maj** change le sens de rotation.
8. **Trempe**, au bac, pour tous les rangs : tranchant et dos refroidissent chacun de leur côté et doivent finir ensemble à la bonne couleur,
   sans trop de vapeur. **Maj** retourne la lame : le côté dans l'eau refroidit bien plus vite.
9. **Révélation** : l'arme s'élève selon son rang et sa qualité, une bannière s'affiche, puis sa fiche.

### Ce que chaque étape donne à l'arme (`Workmanship.java`)

| Étape | Statistique | De raté à parfait |
|---|---|---|
| Fonte et coulée | Garde (armure en main) | 0 à +4 |
| Martelage | Attaque et pouvoir | -20 % à +40 %, puis +5 % par repli et +10 % si le conflit est maîtrisé |
| Trempe | Vitesse d'attaque | -10 % à +15 % |
| Veines de Qi | Recharge du pouvoir | 15 % plus longue à 30 % plus courte |

Qualités : Grossière, Commune (60 %), Fine (70 %), Supérieure (80 %), Parfaite (90 %). Chaque statistique a une note, de D à S, puis SS grâce au niveau.
**Inscriptions** (`Inscription.java`) : 1 en Mortel et Terrestre, 2 en Céleste et Divin, 3 en Immortel et Primordial, aucune
si l'arme est grossière. Tirées au hasard, plus souvent celles de l'élément de l'arme et du biome.

Une qualité sous 60 % fait perdre un rang, sous 33 % deux rangs. L'explosion n'arrive que si l'élément est en conflit avec
le biome, et ce conflit devient un bonus quand la cultivation du joueur suffit. La signature de sang reste à faire.

### Statistiques modifiables

- En place : attaque, garde, vitesse, recharge du pouvoir, effet d'élément, et 10 inscriptions (vol de vie, vigueur, braises,
  fureur, rempart, écrasement, tranchant, perce-armure, courant, flux).
- Possibles plus tard : portée, dégâts critiques, durée et taille du pouvoir ou du domaine, coût en Qi, solidité.

### Niveau de forgeron (`ForgeSkill.java`)

20 niveaux, +2 % par niveau sur les meilleures statistiques possibles, soit +38 % au plus. L'expérience dépend du rang et de
la qualité de l'arme. Pour essayer : `/ctd smith level <n>`.

### Pentagramme (`ForgeElement.java`)

Feu > Eau > Terre > Bois > Métal > Feu, au choix de Logan. +25 % de dégâts contre l'élément battu, −15 % contre celui qui
bat le sien. Une cible a l'élément de l'arme qu'elle tient ; sinon, Feu si elle ne brûle pas, Eau si elle est aquatique.
Pour inverser le sens : `WAY = 2` au lieu de 3.

### Tags et styles de combat

`ctdmod:weapons` regroupe les 54 armes, `ctdmod:weapons/<type>` les 6 rangs d'un type. `ctdmod:combat_styles/<style>`
associe les types à un style, affiché sur l'arme (`CombatStyle.java`). Les styles ne donnent encore aucun bonus.

| Style | Tag | Armes |
|---|---|---|
| Lame | `blade` | Épée, sabre |
| Allonge | `reach` | Lance, faux |
| Force | `might` | Hache, faux |
| Poings | `fists` | Gantelets |
| Ombre | `shadow` | Dague |
| Distance | `ranged` | Arc, éventail |

### Apparence

Un shader par qualité et un par élément sur l'arme finie (`Finish.java`) ; métal liquide en main (`MoltenMetal.java`,
lumière `LIQUID` de `forge_light`).

## 3. Flamme et environnement

### Flamme

La vraie flamme sous le foyer, ou celle du forgeron, brûle à la place de la boule. Ses dons sont dans
`data_maps/ctdmod/alchemy_flame/forging.json` et grandissent avec sa puissance. Forger ne coûte pas encore de Qi.

| Flamme | Zones | Don |
|---|---|---|
| Ordinaire | +8 % | Aucun |
| Qi | +10 % | Aucun |
| Jaune Mystérieux | +10 % | Garde +1 |
| Dix Mille Bêtes | +10 % | Dégâts +6 % |
| Poison Spectral | +10 % | Inscription perce-armure |
| Lotus Vert | +12 % | Fonte deux fois plus courte |
| Cœur de la Mer | +12 % | Une chance sur deux de garder les matériaux |
| Cœur Déchu | +12 % | Recharge −8 % |
| Froid des Os | +14 % | Deux fois moins de vapeur, inscription flux |
| Neuf Dragons | +14 % | Vitesse +8 %, inscription tranchant |
| Trois Mille | +14 % | Une inscription de plus |
| Esprit de Vie | +18 % | Garde +2, inscription vol de vie |
| Lotus Purificateur | +18 % | Aucune scorie, dégâts +8 % |
| Dévoreur du Vide | +18 % | Dégâts +12 %, inscription fureur |

### Lieu

Il est lu une seule fois, au début de la forge.

| Lieu | Énergie | Effet |
|---|---|---|
| Biome chaud (désert, badlands, Nether) | Feu | Zones verte et bleue +10 % |
| Biome tempéré | Aucune | Rien |
| Biome froid ou humide (neige, océan, marais) | Eau | Zones −10 %, sauf pour un matériau d'Eau : +10 % |

Les bonus du lieu, de la flamme et du marteau se cumulent, jusqu'à +30 %.

### Nouveaux biomes (plus tard)

| Biome | Élément | Intérêt |
|---|---|---|
| Vallée du Feu Terrestre | Feu | Meilleur lieu de forge, matériaux de Feu |
| Lac du Froid Profond | Eau | Matériaux d'Eau, trempe renforcée |
| Pic des Orages | Foudre | Cristal de Tempête |

Le projet n'a pas d'outil pour ajouter des biomes à l'Overworld. Il faudrait une bibliothèque en plus, donc l'accord de
l'équipe. Choix de Logan : commencer avec les biomes de Minecraft, choisis par une liste modifiable, puis ajouter les nouveaux.

## 4. Conflit des éléments

Certains matériaux ont un élément. Les autres n'en ont pas et ne créent jamais de conflit. Les oppositions sont celles
des runes élémentaires des formations : **l'Eau s'oppose au Feu**, donc un matériau d'Eau dans un biome chaud, ou un
matériau de Feu dans un biome froid ou humide, crée un conflit. Deux matériaux opposés sur la même enclume aussi.

Le résultat dépend de l'écart entre le royaume du joueur et celui que demande le matériau :

| Royaume du joueur | Ce qui se passe |
|---|---|
| Trop bas | Instabilité rapide : 2 coups rouges font tout exploser. Sinon, un grade de moins |
| Égal, ou 1 au-dessus | Instabilité lente : 4 coups rouges font tout exploser. Sinon, un grade de moins |
| 2 au-dessus ou plus | **Conflit maîtrisé** : pas d'explosion, et un grade de plus (Céleste au maximum) |

- **Pas de hasard** : l'explosion vient des erreurs du joueur. Un parfait fait redescendre l'instabilité d'un coup.
- **Explosion**, seul cas où l'on perd tout : matériaux perdus et dégâts autour, mais aucun bloc cassé.
- **Animation** : l'enclume tremble, la lueur passe de l'orange au bleu et la vapeur monte, puis tout éclate.
- **Prévenir le joueur** : le conflit est annoncé avant le premier coup, et le lorgnon l'affiche.

## 5. Matériaux

| Matériau | Lieu | Élément proposé | Apport |
|---|---|---|---|
| Fer des Profondeurs | Près de la bedrock | Terre | Recul |
| Cristal de Tempête | Sommets | Foudre, sans opposé | Vitesse d'attaque |
| Essence de Mithril Murim | À définir | Aucun | Demandé pour le grade Céleste |

Il manque un matériau de Feu et un matériau d'Eau pour que les conflits existent. Pour commencer : poudre de Blaze (Feu)
et glace bleue (Eau), déjà dans Minecraft.

## 6. Marteaux

Le marteau est un **bonus** : on peut forger sans lui. Il s'use et se répare. Il ne se fabrique pas à l'établi : **il naît
dans une formation**.

1. Le joueur construit une formation (cœur et 4 drapeaux) avec un plan de marteau.
2. Il y dépose le minerai et une ébauche de marteau.
3. La formation consomme ses cristaux et le marteau apparaît au centre.

| Marteau | Minerai, déjà créé par les autres | Effet proposé |
|---|---|---|
| Marteau d'Esprit | Cristal d'Esprit | Zones +5 % |
| Marteau du Vide | Pierre de Vide (branche `iba`) | Pardonne un coup rouge par palier |

- Le grade du Cristal d'Esprit donnerait le grade du marteau.
- Usure : un point par coup. Réparation avec le même minerai, moyen à définir.
- Plus tard, un marteau pourrait se lier à son forgeron et progresser avec lui.
- **Dépendance** : les formations sont sur la branche `iba`, pas encore dans `dev`. Il faut un accord avec leur auteur.

## 7. Découpage

| Partie | Contenu | Existe déjà |
|---|---|---|
| 1. Concept | Ce document | |
| 2. Blocs | Foyer, enclume spirituelle, bac de trempe | Fait |
| 3. Mini-jeu | Aiguille, zones, vitesse, raffinements | `MiniGame`, `UiTimingBar` |
| 4. Environnement | Biome, éléments, conflits, instabilité | Royaumes (`CultivationTier`) |
| 5. Processus | Purification, trempe, signature de sang | |
| 6. Armes | Bonus des grades, Qi stocké, arme liée | `ItemGrade` |
| 7. Minerais | Les trois matériaux et leur génération | |
| 8. Marteaux | Marteaux de formation, usure, réparation | Formations (`iba`) |
| 9. Biomes | Liste des biomes, puis nouveaux biomes | |
| 10. Effets | Marteau, étincelles, explosion, sons | Scripts Blender, `client/fx` |

## 8. Séparé et léger

- Le code va dans des dossiers `forge`. Dans les fichiers communs, seulement les lignes d'enregistrement.
- L'enclume ne calcule rien quand personne ne forge.
- Le biome et les conflits sont calculés une fois, au début.
- Effets spectaculaires mais courts, dessinés seulement de près et réglables, comme ceux de l'alchimie.

## 9. Inspirations

| Idée | Source |
|---|---|
| Raffinements Dix, Cent, Mille ; trop marteler gâche la pièce | [Desolate Devouring Art, ch. 10](https://www.wuxiaworld.com/novel/desolate-devouring-art/dda-chapter-10) |
| Marteau lié par le sang, qui évolue avec son forgeron | [Soul Land 3, marteaux de Tang Wulin](https://soulland.fandom.com/wiki/Heavy_Silver_Hammers) |
| Four nourri de cristaux de feu, matériaux ajoutés au bon moment | [Spirit Realm, ch. 68](https://www.wuxiaworld.com/novel/spirit-realm/sr-chapter-68) |
| Flamme trop forte qui ruine aussi le métal | [Heaven Is Just Another Resource, ch. 8](https://fatgoosenovel.com/novel/heaven-is-just-another-resource/c-9Ne8bveGyGFwc5zXjv9q) |
| Énergies de matériaux qui s'opposent : explosion, matériaux perdus | [Cultivation Begins with Marrying..., ch. 762](https://kaynscans.com/series/novel/cultivation-begins-with-marrying-into-an-immortal-family/chapter/762) |
| Trésor lié, nourri dans le corps de son maître | [A Record of a Mortal's Journey](https://baike.baidu.com/en/item/A%20Record%20of%20a%20Mortal's%20Journey%20to%20Immortality/987259) |
| Stabilité qui tombe à zéro : échec | [Ascend From Nine Mountains, artisanat](https://lyeeedar.github.io/AfnmExampleMod/crafting) |

Lu en extraits ou en résumés, pas les œuvres entières. La page de Soul Land n'a été lue que par un résultat de recherche.
L'effet du biome vient de l'idée de Logan : aucune source trouvée ne le décrit exactement ainsi.

Gardé pour plus tard : graver des runes sur l'arme, esprit de l'arme, tribulation à la naissance d'une arme Divine.

## 10. Armes : attaques de base et domaines

- **Attaques de base** (`client/forge/weapon/Strike.java`) : seulement dessinées, à partir du coup de bras que chaque client connaît déjà. Dégâts, portée et vitesse restent ceux du jeu. Chaque arme a son enchaînement (deux à quatre gestes). L'éventail pousse une rafale, seulement visuelle. L'arc a son tir à part (`Shot.java`) : lumière en bandant, onde au tir, traînée derrière la flèche.
- **Domaine** (`forge/weapon/Domains.java`, `DomainClient.java`, shader `forge_domain`) : ouvert à la fin du pouvoir Primordial, rayon 24 blocs, 15 secondes. Aucun bloc ne change : le shader repeint l'image du monde dans la sphère.
- **Commun à tous** : barrière noire à l'ouverture, Force II et Vitesse II pour le porteur, ennemis ralentis et repoussés du bord, coup garanti toutes les 1,5 s (4 dégâts, 8 ennemis au plus). Décor dans `DomainScene.java`, effets des coups dans `DomainStrike.java`.
- **Épée, Tombe des Dix Mille Épées** : une lame suit chaque coup (35 % des dégâts).
- **Lance, Mer de Nuages du Dragon** : grands sauts, aucune chute, 2 blocs de portée en plus.
- **Sabre, Forge du Premier Feu** : résistance au feu, les coups brûlent 5 s.
- **Hache, Mont du Chaos** : Résistance II, aucun recul, 40 % des dégâts autour de la cible.
- **Arc, Ciel Sans Distance** : les flèches sortent à 3 blocs de la cible visée, tir bandé deux fois plus vite.
- **Gantelets, Paume du Premier Dieu** : +12 % par coup d'une série, 10 coups au plus.
- **Dague, Ventre du Néant** : invisible jusqu'au coup, dégâts doublés dans le dos.
- **Éventail, Monde à l'Envers** : flotte, renvoie les projectiles.
- **Faux, Lac du Dernier Jour** : 15 % des dégâts rendus en vie, mort des cibles sous 15 % de vie (sauf boss).
- **Sculptures** (`tools/models3d/forge_sculpt.py`) : crâne, faucheuse, dragon et météorite, lus par `Sculpture.java`.

## 11. Décisions

Choix de Logan, le 2026-12-24 :

- **Raffinements** : un échec coûte de la qualité, jamais les matériaux.
- **Marteau** : simple bonus, qui s'use et se répare.
- **Biomes** : ceux de Minecraft d'abord.
- **Objets forgés** : épées d'abord.
- **Style** : cultivation, tout en restant dans Minecraft. Propositions faites dans Blender, validées sur images.
- **Effets** : spectaculaires, inspirés de ceux des autres, sans faire lagger le jeu.

Reste à décider :

- La formation du marteau (dédiée ou existante), avec isapiev.
- La façon de réparer le marteau.
