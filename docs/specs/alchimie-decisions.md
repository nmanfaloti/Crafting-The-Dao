# Alchimie : décisions pour la suite (validées le 2026-12-23)

Réponses du questionnaire de cadrage. Chaque chantier s'appuie sur ces choix.

## Ordre des chantiers
1. Pilules + Fiole de Jade + toxicité
2. Mini-jeu : étapes Fusion et Ouverture
3. Niveau d'alchimiste + recettes / manuels
4. Flammes (Flamme de Qi, Flammes Célestes, réparation Qi + flamme)
5. Effets visuels et sonores

Avant le chantier 1 : une branche séparée corrige les problèmes déjà signalés (recettes au format 1.21.2 dont `elbaboss`, modèles `spirit_*` manquants, synchro de cultivation non protégée, `QiHudOverlay` hors de `client/`).

## 1. Pilules, Fiole, toxicité
- Effet de base × multiplicateur du grade (Mortel 100 %, Terrestre 125 %, Céleste 160 %, Divin 200 %).
- **Soin** : 4 PV tout de suite, puis 4 PV sur 8 s.
- **Récupération de Qi** : 20 % de la réserve de Qi (du Qi de cultivation avant Qi Gathering).
- **Ombre** : invisibilité + les monstres détectent de moins loin, 30 s.
- **Accumulation** : +50 % de Qi gagné en méditant, 5 min.
- **Purifiante** : -40 de toxicité.
- **Cent Venins** : immunité au poison et à la toxicité externe, 2 min.
- **Protection Céleste** (rangs 1-4, doit correspondre au palier) : -30 % de dégâts de la tribulation, pour la prochaine percée.
- **Percée** (rangs 1-4, doit correspondre au palier) : +20 % de chances de réussir la percée.
- Pas de temps de recharge : la toxicité limite les abus.
- Visuel : sphère de la couleur de la pilule + halo selon le grade.
- Empilables par pilule et par grade, 16 maximum.
- **Fiole de Jade** (dans ce chantier) : 16 pilules, fonctionne comme un bundle ; clic droit en main avale la pilule sélectionnée, on change de pilule à la molette ou avec une touche.
- **Toxicité** 0-100 :
  - ajoutée par pilule = base du grade (+25 / +15 / +8 / 0) × facteur de la pilule : Soin ×0,6 ; Qi ×0,8 ; Ombre ×0,6 ; Accumulation ×1,2 ; Purifiante ×0 ; Cent Venins ×1,0 ; Protection ×1,2 ; Percée ×1,5 ;
  - ≥ 50 : effet des pilules -50 % ; ≥ 80 : méditation ÷ 2 ;
  - 100 = Déviation du Qi : -20 % de Qi, pilules bloquées jusqu'à < 50, nausée et 1 PV de dégât toutes les 10 s tant qu'on est au-dessus de 80 ;
  - baisse : -1 / min naturellement, -5 / min en méditant, -20 en dormant ;
  - affichée par une petite pilule et sa jauge dès qu'elle est > 0 (voir `combat-hud.md`).

## 2. Fusion et Ouverture
- **Fusion** : ~~clic droit sur le chaudron avec l'ingrédient suivant en main~~ (voir plus bas : on clique sur les ingrédients qui flottent).
- Un ingrédient dans le mauvais ordre : -10 points de maîtrise.
- L'ordre est affiché (écran du mini-jeu, Lorgnon) seulement si la recette est apprise.
- **Ouverture** : le niveau d'alchimiste donne le maximum de pilules (1 à 3), et une action de timing permet de l'atteindre.

Précisions prises en codant (2026-12-23) :
- On dépose tous les ingrédients avant de commencer, comme avant : c'est ainsi que le chaudron reconnaît la recette.
- **Fusion** (revue le même jour, remplace « clic droit avec l'ingrédient en main ») : à la fin de l'Extraction le couvercle s'ouvre, les ingrédients sortent du pot et **flottent en cercle au-dessus**, mélangés. On vise et on clique dessus, dans l'ordre de la liste `ingredients` de la recette ; ils retombent dans le pot. Rien ne passe par l'inventaire.
- Chaque unité flotte séparément, et un même ingrédient peut revenir dans l'ordre (pomme, pastèque, pomme) : il suffit de le répéter dans la liste `ingredients`. Deux exemplaires du même objet se valent, peu importe lequel on clique. Au-delà de 9 unités, les ingrédients flottent par paquets.
- Pendant la Fusion, l'écran laisse la place à un panneau : on joue dans le monde. Le feu se repose (ni progrès, ni perte de maîtrise, ni limite de temps). Accroupi + clic droit sur le chaudron : abandonner, sans rien perdre.
- Une erreur par ingrédient envoyé avant son tour ; il retombe quand même dans le pot. Le chaudron refuse tout autre objet pendant le raffinage.
- Une recette d'un seul ingrédient saute la Fusion ; une recette qui ne fait pas de pilule, ou un raffinage raté, saute l'Ouverture.
- **Ouverture** : aiguille qui va et vient, un appui dans la zone dorée = maximum ; juste à côté = une de moins ; ailleurs ou après 10 s = une seule.
- Maximum de pilules : 1, puis 2 au palier 8, 3 au palier 15.
- Réussir une recette l'apprend (à tous les participants). Le niveau d'alchimiste existe mais ne monte pas encore (chantier 3) ; `/ctd alchemist level|learn|forget` pour tester.
- Réglable par recette dans `refining` : `fusion_penalty`, `opening_width`, `opening_speed`.

## 3. Niveau d'alchimiste, recettes
- XP = 10 × rang de la recette × (1 + grade) ; un échec donne 25 % de cette XP.
- Palier n : 100 × n^1,5 XP.
- Les paliers débloquent :
  - le rang de recette (1-5 → rang 1, 6-10 → 2, 11-15 → 3, 16-20 → 4) ;
  - le nombre de pilules à l'Ouverture ;
  - +1 % de zone verte par palier ;
  - -1 % de toxicité des pilules fabriquées par palier.
- Indépendant de la cultivation, mais un haut palier de cultivation donne un petit bonus d'XP.
- **Manuels** : un rouleau par recette, consommé quand on l'apprend. Sources : marchands, boss, structure ajoutée aux villages (maison supplémentaire ou autre), et plus tard les sectes.
- **Par essais** : on peut raffiner une recette inconnue ; une réussite l'apprend.
- Ingrédients : les herbes spirituelles, voir `agriculture-spirituelle.md`.

### Réalisé (chantier 3)

- Nombres des paliers dans `AlchemistSettings`. Bonus d'XP de la cultivation : +2 % par royaume après le premier. Les bonus de zone verte et de toxicité partent du palier 2 (palier 1 = 0).
- L'XP d'une réussite est annoncée avec le grade, à la fin de la naissance de la pilule, pour garder le suspens.
- Rang de recette au-dessus du palier : le chaudron refuse, et le lorgnon dit le palier demandé.
- Parchemin : composant `recipe_manual`, un par recette de pilule dans l'onglet alchimie, gardé si la recette est déjà connue.
- Marchands : villageois alchimiste (poste : un chaudron d'alchimie), recettes de rang 1, 1, 2, 2, 3 selon son niveau ; marchand ambulant, rarement, rang 1 à 3.
- Boss : gardien ancien (rang 2-3, une fois sur deux), warden et wither (3-4), dragon (4, donné à chaque joueur présent). Une table par boss dans `loot_table/bosses`.
- Villages : maison de l'alchimiste dans les 5 styles, faite par `tools/village/alchemist_house.py`, présente dans un peu plus d'un village sur deux ; coffre avec un parchemin de rang 1.
- Une nouvelle recette de pilule entre toute seule dans les marchands, butins et parchemins, selon son rang.

## 4. Flammes
- **Flamme de Qi** (palier 3 et plus) : sans feu sous le chaudron, le joueur la canalise pendant le mini-jeu, son Qi baisse en continu ; tous rangs.
- **Flammes Célestes** : une graine de flamme, absorbée par le joueur, remplace sa Flamme de Qi ; une seule active, on change en en absorbant une autre. Commande de dev pour les obtenir ; les boss gardiens viendront plus tard.
- **Réparation Qi + flamme** : mini-jeu avec un lingot du matériau dans le pot ; rester en zone verte répare, contre du Qi.

### Réalisé (chantier 4, première partie, 2026-12-24)
- **Brasero à flamme** (`flame_hearth`) : brasero chinois à trois pieds, assez bas (8 px) pour tenir sous le ventre des chaudrons formés ; trois supports apparaissent sous un pot d'un seul bloc. À poser sous le chaudron (dans le trou du socle pour les grands). Clic droit main vide : y envoyer sa flamme, ou la reprendre. Il remplace l'idée de canaliser sans bloc.
- **Flamme de Qi** (`alchemy_flame/qi.json`) : royaume 3 et plus, tous les rangs, sans bonus. Elle ne coûte rien tant qu'elle attend ; pendant le raffinage (sauf la Fusion) elle brûle le Qi de son propriétaire, d'autant plus que le rang est haut. Elle meurt si un raffinage lui prend son dernier Qi. Si son propriétaire est à plus de 32 blocs, dans une autre dimension ou déconnecté, elle dort : elle reste visible, mais ne raffine plus jusqu'à son retour.
- **Habillages** (`HearthCasing`) : clic droit avec un bloc, qui n'est pas consommé ; encore une fois pour le retirer. Pour l'instant : de base (cuivre et pierre) et Socle du Chaudron du Dragon.
- **Coffret à pilules** : s'ouvre et se ferme au clic droit, garde une pilule, visible sur son coussin.
- Réparation du chaudron : voir `reparation-chaudron.md`.

## 5. Effets (fait avant le chantier 3)

- **Raffinage** : le chaudron rougeoie selon sa température et attire le Qi alentour en rubans, de plus en plus nombreux,
  qui prennent peu à peu la couleur de la pilule. Une onde de choc part à chaque changement d'étape. Près de la zone rouge,
  il siffle et tremble ; à l'Ouverture, le couvercle vibre et la lumière filtre.
- **Fusion** : chaque ingrédient est porté par un petit nuage de Qi, qui se dissout quand il tombe dans le chaudron. Rien
  ne doit donner l'impression qu'il est aspiré ; le tourbillon de Qi est réservé aux pilules.
- **Couvercle** : il se soulève, passe sur le côté et se pose ; il est projeté lors d'une explosion. Chaudron vide : accroupi + clic droit, main vide,
  pour l'ouvrir ou le fermer. Y mettre quoi que ce soit le rouvre.
- **Naissance d'une pilule** : elle jaillit énorme, se raffine sur place (elle rapetisse par à-coups et rejette ses
  impuretés), s'enveloppe de couleur, puis retourne dans le chaudron.
- **Suspense** : toutes les pilules commencent pareil, au même rythme. Tous les deux rétrécissements vient un palier, après
  une pause : soit la pilule s'arrête et s'enveloppe, soit elle continue et montre un meilleur grade. Rien ne doit trahir
  le grade avant (aura, message, onde, sons).
  - Mortelle, 4 rétrécissements : lueur, petite onde, quelques jets de lumière ;
  - Terrestre, 6 : pilier de lumière, anneaux ; léger grondement aux rangs 3 et 4 ;
  - Céleste, 8 : nuages, éclairs, apparition géante de la pilule (dragon, lotus, galaxie…) ;
  - Divine, 10 : tribulation visible et audible jusqu'à 128 blocs, dernier éclair absorbé par la pilule.
- **Tribulation** : spectacle seulement. Aucun dégât, aucun bloc cassé ; l'onde repousse légèrement à moins de 7 blocs dès
  le grade Céleste. Secousse et flash suivent les réglages d'accessibilité du jeu.
- **Échecs** : boue = le Qi s'éteint et une fumée noire retombe ; explosion = le Qi s'effondre 12 ticks, puis tout éclate.
- **Le grade Divin** demande une flamme Heavenly ou Divine et un raffinage à 97 % ou plus. Pour voir les effets :
  `/ctd dev birth <pilule> <grade 1-4> [rang 1-4]` et `/ctd dev fail sludge|explosion`.

## Plus tard (hors de ces chantiers)
- ~~Âge des herbes et Sécateur de Jade~~ : fait, voir `agriculture-spirituelle.md`.
- Marteau de forge (assemblage, réparation au marteau) : pilier Forge.
- Chaudron du Dragon lié à l'âme.
- Matériaux du mod pour les chaudrons (vanilla pour l'instant).
- Raffinage en groupe : avec les sectes.
- Formation d'accumulation (-30 % de Qi) : pilier Formations (prévoir le point d'accroche dans le coût en Qi).
- Boss gardiens des Flammes Célestes.
