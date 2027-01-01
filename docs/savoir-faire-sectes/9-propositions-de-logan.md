# Les trois propositions du 26 décembre 2026

Textes d'origine, recopiés mot pour mot.

## 20 h 08 : noyau spirituel et anneaux

~~~text
tien voici des detaille pour le devellopement

Oui. Avec une liste xianxia aussi précise, il faut abandonner le simple « cercle + barycentre » et passer à un **système de noyau spirituel + anneaux dynamiques + graphe de dépendances**. Le centre n’est plus seulement là où il y a le plus de bâtiments : c’est là où se concentrent **l’énergie spirituelle, le pouvoir administratif et les ancrages sacrés**.

Je propose la logique suivante.

---

## 1. Modèle de données : chaque bâtiment devient un nœud dynamique

Pour chaque bâtiment des 38 types, stocke :

```text
Batiment:
  id, nom, categorie
  zone_autorisee: COEUR / ANNEAU_INTERNE / VILLE / FRONTIERE
  tier_max: int
  count_max: int
  poids_aura: float        // influence spirituelle
  poids_pull: float        // capacité à tirer le centre
  dependances: liste<Batiment>
  contraintes_terrain: eau, pente, haute_terre, silence, etc.
  type_chemin: PAVE / PIERRE / TERRE / SENTIER
  statut: ACTIF / AMELIORATION / RUINE
```

### Interprétation des nombres entre parenthèses
Je te conseille de gérer **deux champs séparés** : `tier_max` et `count_max`.

- `(3 niveaux)` = 3 paliers d’amélioration.
- Pour les bâtiments uniques comme **Portail (3)**, **Place (2)**, **Grand Hall (3 niveaux)** : traite le nombre comme un **palier max**.
- Pour les bâtiments répétables comme **Dortoir (3)**, **Puits (2)**, **Cuisine (2)**, **Entrepôt (2)**, **Bibliothèque (2)**, **Pavillon de méditation (2)**, **Forge (2)**, **Salle d’alchimie (2)**, **Terrain d’entraînement (2)**, **Tour de guet (2)**, **Porte de la ville (2)**, **Prunier (3)** : traite le nombre comme **nombre max d’exemplaires**, avec un tier d’amélioration séparé.
- Tu peux ensuite uniformiser : `count_max = n` et `tier_max = n` par défaut, puis ajuster.

---

## 2. Le nouveau centre : noyau spirituel dynamique

Dans un mode cultivation, le centre de la secte doit être calculé à partir de **plusieurs barycentres pondérés** :

### A. Point de veine spirituelle `V`
C’est le point du terrain avec le plus fort taux d’énergie spirituelle, ou la moyenne des veines spirituelles découvertes. Il a un poids très fort.

### B. Ancrages sacrés `C_spirit`
Les bâtiments qui tirent le centre spirituel :

| Bâtiment | Poids de base |
|---|---:|
| Grand Hall | 12 × tier |
| Salle des ancêtres | 10 × tier |
| Portail | 8 × tier |
| Résidence du maître | 6 × tier |
| Pavillon de méditation | 3 × tier |
| Bibliothèque | 2 × tier |
| Pagode d’épreuves | 2 × tier |
| Bassin de lotus | 2 |
| Prunier | 1,5 |
| Maison d’ancien | 3 × tier |

Formule :

\[
C_{spirit} = \frac{\sum (w_i \times P_i) + w_V \times V}{\sum w_i + w_V}
\]

### C. Centre administratif `C_admin`
Calculé sur **Grand Hall + Hall des missions + Place**, avec des poids plus faibles.

### D. Centre final
\[
C_{final} = 0{,}6 \times C_{spirit} + 0{,}25 \times V + 0{,}15 \times C_{admin}
\]

Puis on lisse le déplacement :

\[
C_{new} = lerp(C_{old}, C_{final}, 0{,}05)
\]

Cela évite que le centre « saute » quand un bâtiment est construit.

### E. Rayon du cœur rouge
\[
R_{core} = R_0 + k \times \sqrt{S_{core}}
\]

où `S_core` est la somme des poids des bâtiments du cœur. Si l’énergie spirituelle baisse, `R_core` diminue. Si un bâtiment de vie entre dans le cœur, il subit une **pénalité de feng shui** ou devient « sanctifié » s’il est compatible.

Le **centre vert** de ton schéma devient donc la **courbe d’influence externe**, pas le centre de la secte.

---

## 3. Zonage dynamique en 4 anneaux

| Zone | Bâtiments concernés | Règle dynamique |
|---|---|---|
| **Noyau sacré / cœur rouge** | 1 Grand Hall, 2 Portail, 3 Place, 4 Hall des missions, 5 Résidence du maître, 6 Maison d’ancien, 7 Salle des ancêtres. Annexes possibles : 15 Pavillon de méditation, 25 Prunier, 26 Bassin de lotus si aura élevée. | Le cœur grandit avec le rang de la secte et l’énergie spirituelle. Il ne doit pas être envahi par la forge, la prison ou les maisons de ville. |
| **Anneau interne des disciples** | 8 Dortoir, 9 Puits, 10 Cuisine, 11 Bains, 12 Entrepôt, 13 Prison, 14 Bibliothèque, 15 Pavillon de méditation, 16 Salle des formations, 17 Pagode d’épreuves, 18 Forge, 19 Salle d’alchimie, 20 Jardin d’herbes, 21 Terrain d’entraînement, 22 Arène de duel, 23 Caserne, 24 Tour de guet, 25 Prunier, 26 Bassin de lotus. | Croît avec la population de disciples, le niveau d’étude, les métiers et la menace. Les bâtiments bruyants ou sales sont éloignés du cœur. |
| **Ville / secteur mortel** | 27 Petite maison, 28 Maison, 29 Maison d’artisan, 30 Champs, 31 Marché, 32 Auberge, 33 Puits de la ville, 34 Écurie. | Apparaît hors de l’enceinte interne, le long des routes. Croît avec la population mortelle, le commerce et la richesse. Les champs sont à l’extérieur des murailles. |
| **Frontière et murailles** | 35 Palissade, 36 Mur blanc, 37 Rempart avec tours, 38 Porte de la ville, 24 Tour de guet, chemins externes. | Suit la courbe externe organique. Évolue selon la menace, la richesse et le rang. Les portes sont placées aux sorties des routes principales. |

---

## 4. Règles dynamiques par catégorie

### Cœur de la secte (1 à 7)
- **1 Grand Hall** : racine de tout. Sans lui, aucun autre bâtiment du cœur ne peut être construit. Son tier débloque le rang de la secte.
- **2 Portail** : nécessite `Grand Hall tier >= Portail tier - 1` et un seuil d’énergie spirituelle.  
  - Tier 1 : 1 lien externe.  
  - Tier 2 : 3 liens.  
  - Tier 3 : réseau de téléportation de groupe.  
  Si l’énergie baisse, le portail perd un tier effectif.
- **3 Place** : doit être entre le Grand Hall et les portes. Tier 2 = grande place avec formation d’assemblée.
- **4 Hall des missions** : près de la Place, pas forcément collé au Grand Hall.
- **5 Résidence du maître** : dans le cœur, mais dans une zone calme, loin de la forge et de la prison.
- **6 Maison d’ancien** : près de la bibliothèque et du pavillon de méditation.
- **7 Salle des ancêtres** : derrière ou à côté du Grand Hall, zone très protégée, poids d’aura maximal. Sa destruction ou dégradation fait chuter le centre spirituel.

### Vie des disciples (8 à 13)
- **8 Dortoir** : le nombre dépend de la population : `count = ceil(pop_disciples / capacité)`. Chaque dortoir ajoute un pull vers la zone de vie, pas vers le cœur sacré.
- **9 Puits** : 1 puits pour 2 dortoirs ou 1 cuisine. Doit être près de l’eau ou d’une nappe.
- **10 Cuisine** : près du puits et de l’entrepôt. Nécessite nourriture.
- **11 Bains** : près de l’eau ou d’un puits. Améliore l’hygiène et la morale.
- **12 Entrepôt** : près de la cuisine, de la forge, du marché et des portes. Buffer de ressources.
- **13 Prison** : à l’opposé du cœur, près de la caserne. Nécessite une garde active. Si le taux de criminalité est nul, elle peut rester tier 1.

### Étude (14 à 17)
- **14 Bibliothèque** : zone silencieuse, près de la maison d’ancien. Augmente le niveau d’étude.
- **15 Pavillon de méditation** : doit être sur une veine spirituelle ou près du bassin de lotus / prunier. C’est un bâtiment qui tire fortement le centre spirituel.
- **16 Salle des formations** : près de la bibliothèque et de la place. Débloque les formations de masse.
- **17 Pagode d’épreuves** : en bord d’anneau interne, près de l’arène et du terrain d’entraînement. Nécessite un rang de secte et un niveau de combat. Elle génère réputation et épreuves.

### Métiers (18 à 20)
- **18 Forge** : loin de la bibliothèque et du pavillon de méditation (bruit, feu, fumée). Près de l’entrepôt, du marché et des ressources minières.
- **19 Salle d’alchimie** : près du jardin d’herbes et de l’eau, mais pas collée à la forge. Chaîne : jardin → alchimie → entrepôt.
- **20 Jardin d’herbes** : terre arable, eau, aura spirituelle, pas en zone dense. Si l’énergie spirituelle baisse, le rendement chute.

### Combat (21 à 24)
- **21 Terrain d’entraînement** : près de la caserne et de l’arène.
- **22 Arène de duel** : publique, près de la place ou du terrain, mais pas dans le noyau sacré.
- **23 Caserne** : près des portes et des tours de guet.
- **24 Tour de guet** : sur les points hauts ou sur la muraille. Le nombre augmente avec la menace.

### Décor (25 à 26)
- **25 Prunier** : cours calmes, près de la résidence du maître, du pavillon de méditation ou du bassin. Bonus d’aura et de morale.
- **26 Bassin de lotus** : près de l’eau, du pavillon de méditation ou du jardin du cœur. Bonus d’aura.
- Ces deux bâtiments ont un **poids de pull faible mais un poids d’aura élevé**. Ils peuvent déplacer légèrement le centre spirituel et améliorer le feng shui.

### Ville (27 à 34)
- **27 Petite maison → 28 Maison → 29 Maison d’artisan** : croissance le long des routes hors de l’enceinte interne. La maison d’artisan apparaît près du marché ou de la forge.
- **30 Champs** : à l’extérieur des murailles, près de l’eau et sur terre arable.
- **31 Marché** : au carrefour principal ou près de la porte principale.
- **32 Auberge** : près de la porte et du marché.
- **33 Puits de la ville** : près des maisons et du marché.
- **34 Écurie** : près de la porte et de la route externe.
- La ville ne doit pas traverser le cœur. Si la population mortelle baisse, les maisons passent en `RUINE` et le marché perd un tier.

### Murailles (35 à 38)
- **35 Palissade** : tier 1, début de secte.
- **36 Mur blanc** : tier 2, nécessite richesse + rang 2.
- **37 Rempart avec tours** : tier 3, nécessite menace élevée ou rang 3.
- **38 Porte de la ville (2)** : 2 portes max : une principale sur la route principale, une secondaire. Les portes sont placées là où les routes croisent la courbe externe.
- La muraille suit la **courbe externe organique**. Quand la frontière s’étend de plus de 20 blocs, on construit d’abord une palissade provisoire, puis on upgrade.
- Les **tours de guet (24)** sont placées aux angles, aux points hauts et près des portes.

---

## 5. Dépendances et priorités de croissance

Calcule un score de priorité pour chaque bâtiment :

```text
score = besoin_normalise × poids_categorie
      + bonus_rang_secte
      + bonus_aura
      - cout_terrain
      - penalite_feng_shui
```

Poids indicatifs :

- Cœur / survie : 10
- Vie des disciples : 8
- Étude : 6
- Métiers : 6
- Combat : 5 + menace
- Ville : 4 + commerce
- Décor : 3 + morale/aura
- Murailles : 7 + menace

Un bâtiment n’est candidat que si :
1. ses dépendances sont satisfaites ;
2. la zone autorisée a de la place ;
3. le terrain respecte les contraintes ;
4. un chemin accessible existe ou peut être créé ;
5. le coût en ressources est disponible.

---

## 6. Chemins dynamiques hiérarchisés

| Type de chemin | Zone | Style | Règle |
|---|---|---|---|
| **Chemin pavé** | Cœur | Pierre taillée, dalles, lanternes, largeur 3 | Relie Grand Hall, Place, Hall des missions, Salle des ancêtres, Portail. |
| **Chemin de pierre** | Anneau interne | Pierre/gravier, largeur 2 | Relie dortoirs, étude, métiers, combat. |
| **Chemin de terre** | Ville | Terre battue/gravier, largeur 2-3 | Organique, relie maisons, marché, auberge, champs. |
| **Sentier** | Frontière | Terre/sentier, largeur 1-2 | Relie tours, jardin d’herbes, ressources extérieures. |

Règles :
- Un chemin externe **ne traverse jamais le cœur rouge**.
- Un bâtiment sans chemin à moins de `N` blocs déclenche la création d’un sentier.
- Les portes de ville sont les seuls points de passage entre route externe et route interne.
- Si un bâtiment est détruit, on supprime les impasses et on reconnecte le réseau.

---

## 7. Boucle de simulation

```text
TickSecte():
  1. Mettre à jour les ressources :
     énergie_spirituelle, nourriture, eau, richesse, menace, population_disciples, population_mortelle
  2. Calculer les besoins :
     logement, hygiène, étude, métiers, défense, morale, feng_shui
  3. Pour chaque bâtiment :
     si conditions d'amélioration réunies -> upgrade
  4. Choisir le bâtiment le plus prioritaire
  5. Chercher un site dans la zone autorisée :
     contraintes terrain + accès route + aura + éviter conflits feng shui
  6. Construire / améliorer
  7. Mettre à jour le noyau spirituel :
     C_spirit, C_admin, C_final, R_core
  8. Mettre à jour la courbe externe :
     métaballes des bâtiments + contraintes terrain
  9. Mettre à jour murailles et portes
 10. Recalculer les chemins par A* hiérarchique
 11. Gérer dégradation / ruine :
     si pas de route ou ressources négatives pendant N jours -> RUINE
```

---

## 8. Exemple de progression dynamique

**Rang 1 — Secte naissante**
Grand Hall 1, Portail 1, Place 1, Dortoir 1, Puits 1, Cuisine 1, Entrepôt 1, Jardin d’herbes, Terrain d’entraînement, Palissade, Petites maisons, Champs, Marché, Auberge, Écurie.

**Rang 2 — Secte établie**
Place 2, Hall des missions, Résidence du maître, Maison d’ancien, Salle des ancêtres, Bibliothèque, Pavillon de méditation, Salle des formations, Forge 2, Salle d’alchimie, Bains, Prison, Arène de duel, Caserne, Tour de guet, Mur blanc, Maison d’artisan, Puits de la ville, Prunier, Bassin de lotus.

**Rang 3 — Grande secte**
Grand Hall 3, Portail 3, Dortoir 3, Entrepôt 2, Bibliothèque 2, Pavillon 2, Forge 2, Alchimie 2, Terrain 2, Tour de guet 2, Rempart avec tours, Porte de la ville 2, Pagode d’épreuves.

---

En résumé : le centre doit être un **noyau spirituel pondéré** (veine + ancrages sacrés + administration), le cœur rouge doit grandir avec le rang et l’aura, l’anneau interne avec les disciples et les métiers, la ville avec le commerce, et les murailles avec la menace. Chaque bâtiment des 38 types devient un nœud avec **tier, count, dépendances, contraintes de terrain, poids d’aura et poids de pull**. C’est cette combinaison qui rend la secte réellement dynamique.
~~~

## 21 h 26 : placement opportuniste

~~~text
voici la consultation que j'ai vue si tu a besoin de build trouve des referance et des conseil de pro pour build et retien comment il font

Oui, tu as raison : la réservation de terrain à l’avance est ce qui crée les grands trous, et elle fige la ville. Il faut passer à un modèle **opportuniste + résolution de conflits + remplissage par annexes + déménagement**. Voici la version corrigée.

---

## 1. Suppression de la réservation : placement opportuniste

Un bâtiment ne réserve plus son terrain futur. Il se pose à sa taille actuelle, et s’il veut grandir plus tard, il doit **négocier** ou **déménager**.

### Règles de placement
- Chaque bâtiment a une `footprint` réelle (ensemble de cases occupées), pas une empreinte théorique.
- Quand un bâtiment veut être créé ou upgradé, on cherche un site valide dans sa zone autorisée.
- Si le site est libre → il se pose.
- Si le site est occupé → **conflit** à résoudre.

### Résolution de conflit
Deux bâtiments veulent la même case (ou une upgrade veut mordre sur un voisin) :

```text
conflit(A, B):
  scoreA = poids_categorie * tier * facteur_aura * anciennete
  scoreB = idem
  si scoreA > scoreB:
      B doit céder
  sinon:
      A doit céder
```

Quand un bâtiment cède :
1. **Décalage local** : on cherche la case libre la plus proche dans un rayon croissant (1, 2, 3…).
2. **Report** : si aucun site correct n’est trouvé, le bâtiment reste en attente (`EN_ATTENTE`) et retente au tick suivant.
3. **Déménagement** : si le bâtiment est déjà construit et que le conflit est bloquant (ex: Grand Hall tier 3 veut s’étendre), on déclenche le système de déménagement (section 4).
4. **Arbitrage exceptionnel** : les bâtiments du noyau sacré (1–7) ne cèdent jamais devant un bâtiment de ville ou de frontière. Ils peuvent en revanche céder devant un autre bâtiment du cœur de priorité supérieure (ex: Salle des ancêtres > Maison d’ancien).

### Ce que ça change pour les trous
Comme on ne réserve plus, les bâtiments se collent naturellement aux chemins et aux voisins. Les trous qui restent sont **soit des poumons volontaires, soit des cellules à remplir par annexes**.

---

## 2. Micro-réseau d’allées entre chaque bâtiment + alertes

Il ne faut pas seulement des grands chemins : il faut une **allée par bâtiment**, même courte.

### Règles d’allées
- Chaque bâtiment possède un `point_entree` (une case devant sa porte).
- À la création ou à l’upgrade, on trace une **allée** depuis `point_entree` vers le point le plus proche du réseau existant.
- Largeur de l’allée :
  - Cœur : 2–3 blocs, pavés, lanternes.
  - Anneau interne : 1–2 blocs, pierre/gravier.
  - Ville : 1–2 blocs, terre battue.
  - Frontière : 1 bloc, sentier.
- Si la distance à connecter est < 3 blocs : simple pas de porte / dalle, pas d’allée complète.
- Une allée peut être **temporaire** (terre) puis **améliorée** (pierre, pavés) quand la densité locale augmente.

### Alertes sur le réseau
Le système émet des alertes quand :

| Alerte | Déclencheur | Réaction |
|---|---|---|
| `CHEMIN_BLOQUE` | Un bâtiment, une annexe ou un effondrement coupe une allée | Reroutage A* local ou déplacement de l’obstacle |
| `BATIMENT_ISOLE` | Aucune allée à moins de N blocs | Création forcée d’une allée prioritaire |
| `CHEMIN_TROP_ETROIT` | Un bâtiment de tier élevé n’a pas d’accès assez large | Élargissement ou nouvelle allée |
| `ALLÉE_EN_IMPASSE` | Une allée ne mène plus qu’à un bâtiment ruiné | Suppression et fusion avec une allée voisine |
| `CONFLIT_ALLEE` | Deux allées se croisent mal ou se chevauchent | Fusion en un carrefour ou dévoiement |
| `ACCES_PORTE` | Une Porte de la ville n’est plus reliée à une route externe | Priorité maximale de reconnexion |

Les alertes ont une **priorité** et sont traitées dans la boucle de tick avant les nouvelles constructions.

---

## 3. Remplissage des trous : annexes et dépendances

Quand un bâtiment déménage ou quand il reste de la place non allouée entre deux bâtiments, on ne pose pas forcément un nouveau bâtiment complet : on crée une **annexe** rattachée au voisin.

### Types d’annexes
| Annexe | Attachée à | Effet |
|---|---|---|
| Cour / placette | Maison, Auberge, Résidence | Bonus morale, respiration |
| Remise / appentis | Entrepôt, Forge, Cuisine | +capacité stockage |
| Petit jardin | Maison, Cuisine, Jardin d’herbes | +nourriture, +aura |
| Escalier extérieur | Bâtiment à étage | Accès tier supérieur |
| Lanterne / poteau | Tous | +éclairage, -menace locale |
| Mur d’enceinte local | Muraille, Tour | +défense |
| Autel secondaire | Pavillon, Salle des ancêtres | +aura |
| Stalle de marché | Marché, Maison d’artisan | +commerce |
| Abri pour monture | Écurie, Auberge | +logistique |

### Règles de création d’annexe
1. Après chaque tick, on scanne les cellules libres adjacentes (rayon 1–3) aux bâtiments existants.
2. Si une cellule libre est adjacente à un bâtiment compatible avec une annexe, et que :
   - la densité locale n’est pas au maximum,
   - le bâtiment a un tier ≥ 1,
   - l’annexe ne bloque pas une allée ou une extension future,
   → on pose l’annexe avec une certaine probabilité (pour éviter le remplissage automatique total).
3. Les annexes ont un **poids faible** : elles ne tirent pas le centre, ne comptent pas comme bâtiments pour les dépendances, et peuvent être **retirées** si le bâtiment hôte veut s’étendre.
4. Une annexe ne doit jamais combler plus de X% d’un trou : on garde des **poumons** (espaces verts, bassins, pruniers, ruelles).

### Ordre de priorité pour remplir un trou
Avant de créer un nouveau bâtiment autonome dans un trou, on essaie dans cet ordre :
1. Annexe à un voisin compatible.
2. Décor (prunier, bassin, lanterne) si le trou est petit ou sacré.
3. Allée / placette.
4. Nouveau bâtiment autonome seulement si aucun des trois précédents n’est possible et que le besoin existe.

C’est ce qui évite le mitage et fait « respirer » la ville.

---

## 4. Déménagement des bâtiments

Le déménagement est la soupape du système : il permet à la ville de s’étendre sans casser ce qui existe.

### Déclencheurs de déménagement
- **Upgrade bloquée** : le bâtiment veut monter de tier mais aucun espace adjacent suffisant.
- **Mauvais zonage** : le cœur s’est déplacé ou agrandi et le bâtiment n’est plus dans la bonne zone (ex: Forge devenue trop proche du noyau sacré → pénalité feng shui).
- **Conflit de priorité** : un bâtiment de priorité supérieure veut sa place (ex: Porte de la ville à déplacer pour aligner une route principale).
- **Blocage de croissance** : le bâtiment est sur la trajectoire d’expansion d’un bâtiment majeur ou d’une muraille.
- **Isolement** : le bâtiment n’a plus d’accès correct et ne peut pas être reconnecté.

### Qui peut déménager ?
| Classe | Mobilité |
|---|---|
| Cœur sacré (1–7) | `CORE_FIXED` : ne déménage jamais, sauf relocalisation exceptionnelle de tout le noyau (événement rare) |
| Anneau interne (8–24) | `MOVABLE` : déménage si déclencheur, avec coût et délai |
| Ville (27–34) | `MOVABLE` : déménage facilement, coût faible |
| Murailles (35–38) | `REBUILDABLE` : on ne déplace pas, on reconstruit le segment |
| Décor (25–26) | `MOVABLE` : déplacement libre, coût quasi nul |

### Procédure de déménagement
```text
demenager(B):
  1. Choisir un nouveau site :
     - dans la zone autorisée de B
     - score = acces_chemin + aura + compatibilite_voisins - distance_dependances
     - éviter les sites qui bloquent une allée ou une extension
  2. Marquer B comme EN_TRANSITION (N ticks)
  3. Libérer l'ancienne footprint
  4. Construire au nouveau site (tier conservé, ou tier -1 si coût élevé)
  5. Mettre à jour les allées :
     - supprimer l'ancienne allée si elle devient une impasse
     - créer la nouvelle allée
  6. L'ancien site devient :
     - priorité annexe pour un voisin
     - ou décor / poumon
     - ou site pour un nouveau bâtiment si besoin
  7. Recalculer les conflits et le centre
```

### Coût et délai
- Coût en ressources proportionnel au tier.
- Délai `N ticks` pendant lequel le bâtiment est inactif (pénalité temporaire sur les besoins qu’il couvre).
- Cooldown par bâtiment pour éviter les déménagements en boucle.
- Si le déménagement échoue (aucun site valide), le bâtiment reste et l’upgrade est simplement reportée.

### Déménagement en chaîne
Quand un bâtiment majeur doit s’étendre, il peut déclencher une **réaction en chaîne** : les bâtiments de faible priorité sur sa trajectoire déménagent d’abord, libérant la place, puis le majeur s’étend. On traite la chaîne par ordre croissant de priorité, avec un budget de déménagements par tick pour éviter les cascades infinies.

---

## 5. Respiration de la ville

Pour que la ville ne soit ni trop dense ni trouée, on introduit une **densité cible par zone**.

```text
densite(zone) = footprint_occupee / footprint_disponible
```

| Zone | Densité min | Densité cible | Densité max |
|---|---:|---:|---:|
| Cœur | 0,35 | 0,50 | 0,65 |
| Anneau interne | 0,40 | 0,60 | 0,75 |
| Ville | 0,30 | 0,55 | 0,70 |
| Frontière | 0,10 | 0,25 | 0,40 |

Règles :
- Si `densite > max` → plus de nouveaux bâtiments autonomes, seulement upgrades, annexes limitées, et **expansion de la frontière** ou **déménagement** vers une zone moins dense.
- Si `densite < min` → on encourage la croissance dans cette zone (nouveaux bâtiments, allées, annexes).
- Les **poumons** (pruniers, bassins, placettes, jardins) comptent comme occupation non-bâtie mais sont protégés : on ne les remplace pas par du bâti tant que la densité n’est pas critique.
- Les allées comptent dans la densité : trop d’allées tue la respiration, donc on fusionne les allées parallèles proches.

---

## 6. Modèle de données corrigé

```text
Batiment:
  id, nom, categorie
  zone_autorisee
  tier, tier_max
  count_max
  footprint: set<Vector3>        // réel, pas réservé
  point_entree: Vector3
  annexes: list<Annexe>
  poids_aura, poids_pull
  dependances
  contraintes_terrain
  type_allee: PAVE / PIERRE / TERRE / SENTIER
  mobilite: CORE_FIXED / MOVABLE / REBUILDABLE
  statut: ACTIF / EN_ATTENTE / EN_TRANSITION / RUINE
  cooldown_demenagement

Annexe:
  type, hote_id, footprint, effet, retirable: bool

ReseauChemins:
  allees: list<Allee>
  carrefours: list<Vector3>
  alertes: list<Alerte>

Alerte:
  type, priorite, cible, tick_creation

Secte:
  centre_spirituel, centre_admin, centre_final
  rayon_coeur
  frontiere: polygone organique
  densite_par_zone
  cellules_libres
  file_demenagement
```

---

## 7. Boucle de tick corrigée

```text
TickSecte():
  1. Mettre à jour ressources et besoins
  2. Traiter les alertes de chemins (priorité décroissante)
  3. Pour chaque bâtiment :
       - vérifier upgrade possible
       - vérifier zonage / feng shui
       - si upgrade bloquée ou mauvais zonage -> candidat déménagement
  4. Résoudre les conflits de placement en attente
  5. Scanner les cellules libres adjacentes aux bâtiments :
       - créer annexes selon priorité et densité
       - sinon décor / poumon
  6. Choisir le bâtiment le plus prioritaire à créer (si besoin)
       - chercher site
       - si occupé -> conflit -> résolution
       - sinon poser + créer allée
  7. Exécuter la file de déménagement (budget par tick)
       - libérer ancien site
       - construire nouveau site
       - mettre à jour allées
       - l'ancien site devient annexe/poumon/nouveau site
  8. Mettre à jour le noyau spirituel (C_spirit, C_admin, C_final, R_core)
  9. Mettre à jour la frontière organique
 10. Mettre à jour murailles et portes
 11. Recalculer les allées (A* local, fusion, suppression impasses)
 12. Gérer dégradation / ruine
```

---

## 8. Ce que ça corrige concrètement

- **Plus de grands trous** : le placement opportuniste colle les bâtiments aux chemins et aux voisins ; les trous restants sont remplis par annexes ou protégés comme poumons.
- **Plus de réservation figée** : un bâtiment tier 1 ne bloque plus un tier 3 futur ; il grandit s’il peut, sinon il cède ou déménage.
- **Chaque bâtiment est relié** : allées systématiques + alertes si isolement, blocage ou étroitesse.
- **La ville respire** : densité cible par zone, poumons protégés, annexes limitées, fusion des allées.
- **La ville s’étend** : déménagement des bâtiments mobiles pour libérer la place aux bâtiments majeurs, en chaîne contrôlée.
- **Le centre reste stable** : seuls les bâtiments du cœur sacré tirent fortement le centre ; les annexes et la ville ne le déplacent quasiment pas.

Si tu veux, je peux te détailler la **résolution de conflit pas à pas avec un exemple concret** (ex: Forge tier 2 veut s’étendre mais Cuisine et une allée gênent → qui cède, où, et comment le trou est comblé), ou passer au **pseudo-code d’implémentation** du tick avec les structures de données.
~~~

## 22 h 26 : axe sacré et cours

~~~text
tiens une proposition :

Le document actuel a une très bonne base (zéro case sans rôle, marche réelle, porte avant le mur, résolution avant pose), mais il souffre d’un paradoxe géométrique :

- **Trop « américain / tout droit »** : le Schéma 7 est un damier régulier de rectangles alignés, les rues tournent à angle droit tous les 12 blocs, la muraille est un grand rectangle.
- **Trop « dents de scie » quand on veut l’adapter** : le tracé de mur suit une grille de 8 blocs (Schéma 5 gauche), ce qui produit des crans au lieu d’une courbe ou de longs pans.

Pour obtenir une **vraie secte xianxia organique mais lisible** (axialité sacrée + cours fermées + terrasses + galeries + rues sinueuses maîtrisées), il faut remplacer la grille rigide par **5 algorithmes de composition** et affiner les règles existantes.

---

## 1. Diagnostic des défauts structurels du document actuel

| Ce que dit le doc | Effet pervers | Correction à apporter |
|---|---|---|
| « Un chemin va droit, tourne à angle droit tous les 12 blocs » | Quadrillage américain, campus moderne | **Orthogonal uniquement dans les cours** ; à l’extérieur, courbes douces/contours de terrain avec contrainte de courbure |
| Schéma 7 : 7 îlots rectangulaires dans une boîte | Damier rigide, pas de hiérarchie montante | **Axe sacré en progression + cours en U/L/H orientées vers l’intérieur** |
| Muraille : pan ≥ 24 blocs sur grille de 8 | Dents de scie (Schéma 5 X) ou rectangle parfait | **Douglas-Peucker + longueur minimale de pan + suivi des terrasses** |
| Îlot = 2 à 4 bâtiments autour d’une cour | Ça marche, mais le doc ne dit pas comment orienter les portes | **Les portes regardent la cour, la rue ne fait qu’entrer par un porche** |
| 34–35 % d’herbe nue / annexes 9–10 % | Remplissage au hasard | **Voronoi sur les cours + flood-fill résiduel + bandes de service arrière** |
| Portail « entrée + téléportation » | Décoratif | **Le Portail et la veine spirituelle dictent l’axe, la pente et le centre dynamique** |

---

## 2. Nouvelle grammaire spatiale : « Axe sacré + Cours fermées + Terrasses »

### A. L’axe n’est pas une ligne droite américaine
L’axe de la secte est une **polyligne sacrée à faible courbure** :
`Porte de ville → Portail → Esplanade → Grand Hall → Salle des ancêtres`

- Sur terrain plat ou légère pente : axe quasi rectiligne, mais **la cour des ancêtres peut se décaler d’un cran (dogleg doux)** pour suivre la veine spirituelle.
- Sur colline : l’axe monte par **terrasses successives** (escaliers + paliers), chaque palier portant une cour.
- Sur lac/rivière : l’axe suit la rive ou enjambe par un pont-portail.

### B. Les îlots deviennent des « cours xianxia » (Siheyuan)
Au lieu de 4 boîtes posées aux coins d’un carré :
- **1 bâtiment principal** (ex : Bibliothèque, Grand Hall, Salle des ancêtres) au fond / sur l’axe.
- **1 à 3 bâtiments secondaires** en ailes Est/Ouest/Sud, formant un **U, L ou H**.
- **Les portes (rouges) donnent sur la cour**, jamais directement sur la rue.
- **La rue n’entre dans l’îlot que par un porche / porte d’îlot (men)**.
- **Bande de service à l’arrière** (Nord/opposé à la cour) : remises, bois, potagers, cuves.
- **Galeries couvertes (lang / 廊)** ou auvents relient les bâtiments à la cour : elles absorbent les petits vides sans créer de blocs massifs.
- **Jardin planté** en périphérie de cour (rocher, bassin, prunier, buissons) — herbe nue ≤ 4 blocs.

---

## 3. Algorithmes concrets pour corriger chaque défaut

### Algo 1 — Tracé des chemins : « Courbe maîtrisée + orthogonalité locale »

Objectif : éviter à la fois le zigzag tous les 8 blocs et l’autoroute rectiligne.

1. **Réseau macro (entre îlots)** :
   - Tracer une **spline Catmull-Rom / Bézier** entre les nœuds d’îlots et les portes, contrainte par :
     - pente du terrain (`coût = |Δy|`),
     - proximité veine spirituelle (bonus),
     - pénalité de courbure (`κ > κ_max` interdit),
     - éviter eau profonde/lave.
   - Convertir la spline en **polyligne sur grille** (pas de 1 bloc) puis lisser par **Chaikin** ou **suivi de contour** pour les sentiers.
   - Pour les **Rues (5 blocs)** et **Grande allée (9 blocs)** : autoriser un **angle doux de 22,5°/45° via diagonal double** ou **une courbe en L adouci** à condition que :
     - le rayon de courbure ≥ 8 blocs,
     - deux virages soient espacés de ≥ 16 blocs (au lieu de 12 fixes).
2. **Réseau micro (dans l’îlot / cour)** :
   - Strictement **orthogonal** : parvis → cour pavée → marches. C’est là que l’angle droit est naturel (architecture chinoise).
3. **Hiérarchie anti-grille** :
   - **Grande allée (9)** : uniquement sur l’axe sacré et jusqu’au Grand Hall. Interdit de la multiplier.
   - **Rue (5)** : forme des **boucles + branches** autour des cours, pas un quadrillage 3×3.
   - **Allée de porte (3)** : uniquement à l’intérieur des cours/parvis.
   - **Sentier (2)** : jardins, champs, tours, quartier ville.
4. **Carrefours** :
   - Un croisement de deux rues devient un **carrefour octogonal ou place à motif central (bagua/pierre)** de +2 blocs, et non un simple +.
   - Les petites intersections deviennent des **T ou des porches d’îlot**, pas des carrefours partout.
5. **Fusion** : deux chemins parallèles < 6 blocs → fusion ; impasse → transformée en placette ou supprimée.

---

### Algo 2 — Composition d’îlot sans trous : « Cour d’abord + Voronoi + Flood-fill »

Pour garantir **0 % de sol sans rôle** sans faire un tapis uniforme :

1. **Semer les cours** (centres d’îlots) le long de l’axe / des rues, avec un rayon cible selon le rang de la cour.
2. **Placer le bâtiment principal** :
   - sa `marche` (vraie marche) est orientée vers le centre de la cour ;
   - le parvis (3 blocs de profondeur, +1 de large de chaque côté) est posé immédiatement devant la marche.
3. **Accoler 1 à 3 bâtiments secondaires** :
   - recherche par spirale autour de la cour en imposant :
     - porte vers la cour,
     - pas de recouvrement toit/parvis,
     - service à l’arrière.
4. **Partition de Voronoi / Power Diagram sur les cours** :
   - chaque case de l’enceinte appartient à la cour la plus proche (pondérée par le rang).
   - Cela définit automatiquement la frontière de chaque îlot sans laisser de vide.
5. **Flood-fill résiduel** à l’intérieur de chaque cellule Voronoï :
   - cases entre cour et bâtiments → `cour pavée` ou `parvis` ;
   - cases derrière bâtiments → `service` (bande de 2–4 blocs) ;
   - cases restantes → `jardin planté` (avec arbre/rocher/bassin obligatoire si surface > 6 cases) ;
   - si une poche d’herbe > 4 blocs de large subsiste → absorber dans la cour ou le jardin voisin.
6. **Galeries / annexes légères** :
   - si un vide de 2–3 blocs entre deux bâtiments : galerie couverte, remise, escalier extérieur ;
   - si vide sacré devant l’axe : bassin de lotus, prunier, placette.

Résultat : on garde 40 % de cours/jardins/service, mais **structurés autour des bâtiments**, pas en gazon résiduel.

---

### Algo 3 — Muraille calme et adaptée au relief : « Douglas-Peucker + pans ≥ 24 + terrasses »

Correction directe du Schéma 5 (fini les crans de 8 blocs et le rectangle américain) :

1. **Calculer l’enveloppe cible** :
   - prendre l’union des îlots + `chemin de ronde` de 6 blocs + marge de sécurité.
2. **Regrouper en amas (clusters)** : un nouvel îlot ne fait pas bouger le mur ; il faut un groupe d’au moins 2–4 bâtiments ou un nouvel îlot complet (règle déjà présente, à conserver).
3. **Lisser par Douglas-Peucker avec contrainte de longueur minimale** :
   - sur terrain plat : polygone ortho-aligné sur l’axe, **4 à 8 pans maximum**, chaque pan ≥ 24 blocs ;
   - sur colline : au lieu de suivre une grille de 8, le mur suit **une courbe de niveau (contour)** lissée par Douglas-Peucker ; les changements d’altitude se font par **tours-paliers** (tours d’angle + escaliers de muraille), pas par des dents de 1 bloc.
4. **Coupe « Porte d’abord »** :
   - identifier les intersections Grande allée / Rue avec le polygone ;
   - ouvrir une brèche de `largeur_chemin + 2*marge_piliers + 4` de chaque côté ;
   - poser Porte + piliers (dans l’emprise libre) ;
   - raccorder les pans de mur aux piliers par segments tangents.
5. **Remplacement transactionnel (Schéma 4)** :
   - 1. Supprimer ancienne porte + 8 blocs de mur de chaque côté ;
   - 2. Vérifier zéro ancien bloc dans l’emprise ;
   - 3. Poser nouvelle porte + passage libre (largeur chemin, 6 blocs de haut) ;
   - 4. Rattacher le mur aux nouveaux piliers.
6. **Alignement ville / secte** : le mur de la ville s’appuie sur celui de la secte via une **porte commune ou un mur mitoyen**, sans couloir vide.

---

### Algo 4 — Terrassement et adaptation organique (Anti « tout plat / tout droit »)

Pour que la secte ne soit pas posée comme un campus américain sur un terrain nivelé :

1. **Découper le terrain en terrasses** (clusters de hauteur par K-means 1D sur Y ou courbes de niveau simplifiées).
2. **Chaque cour/îlot occupe une terrasse** (dénivelé max ±3–4 blocs à l’intérieur).
3. **Liaison entre terrasses** :
   - escalier de la largeur du chemin avec **palier tous les 5 marches** ;
   - ou rampe douce pour les sentiers.
4. **Orientation Feng Shui** :
   - le **Portail / veine spirituelle** donne la direction de l’axe ;
   - les cours d’étude et des ancêtres vont vers le point haut / calme / veine ;
   - les métiers (forge) et la caserne vont sous le vent / en pente basse / près des portes secondaires.
5. **Croissance par bourgeonnement** :
   - au lieu d’ouvrir un damier, la pression de croissance (population, ressources, veine) désigne un bord de l’enceinte ;
   - on construit d’abord un **nouvel îlot satellite** relié par une rue/sentier ;
   - quand il atteint 2–4 bâtiments, on l’intègre en repoussant le mur par un nouveau pan ≥ 24 blocs.

---

### Algo 5 — Résolution de conflits et planification transactionnelle (Schéma 6 affiné)

Le doc a déjà une bonne base (rangs 1–7, 8 contrôles, rollback). On l’améliore ainsi :

1. **Planification en mémoire (Copy-on-Write)** :
   - toute demande (bâtir, agrandir, déplacer, percer une porte) s’applique sur une grille virtuelle.
2. **Recherche de place AVANT retrait** :
   - si l’emprise est occupée par un rang inférieur, on cherche d’abord un site valide pour le cédant (spirale / score : accès chemin + aura + compatibilité voisins + pente).
   - s’il n’y a pas de site → **attendre 10 jours** ou décaler le demandeur (comme dans le schéma 6).
3. **Chaîne de déplacement bornée** :
   - max 3 bâtiments par étape, 7 pour le Grand Hall ;
   - ordre : rangs 7 → 6 → 5 → 4 → 3 → 2 → 1 (on libère le bas avant de toucher le sacré) ;
   - budget de déménagement par tick pour éviter les boucles.
4. **Contraintes de compatibilité (à ajouter aux 8 contrôles)** :
   - **Aura / Feng Shui** : Forge et Prison interdites dans le rayon d’aura du cœur ou face à la résidence du maître ; Jardin d’herbes et Pavillon de méditation favorisés près de l’eau/veine.
   - **Vent / fumée** : Forge/Alchimie en aval du vent par rapport à Bibliothèque/Ancêtres.
   - **Bruit / foule** : Arène/Marché loin des salles de méditation.
5. **9e et 10e contrôles avant pose** :
   - 9. **Aucune herbe nue > 4 blocs de large** dans l’enceinte.
   - 10. **Ratio de cour Respiration** : entre 25 % et 55 % d’emprise non-bâtie structurée (cour/jardin/service) dans l’îlot.

---

## 4. Intégration des 38 bâtiments dans la nouvelle trame

| Cour / Zone | Bâtiments principaux (au fond / axe) | Ailes / secondaires | Ambiance sol |
|---|---|---|---|
| **Cour des ancêtres** (sommet de l’axe) | Salle des ancêtres, autel | Prunier, bassin de lotus, mur bas | Pierre claire, encens, 2 grands arbres |
| **Cœur axial** | Grand Hall (3 niveaux), Portail, Esplanade, Place | — | Grande allée 9, pavés, lanternes |
| **Cour des anciens** | Résidence du maître | Maison d’ancien(s), pavillon de méditation privé | Jardin privé, rocaille, muret |
| **Cour d’étude** | Bibliothèque, Salle des formations | Pavillon de méditation, Pagode d’épreuves en bordure | Calme, bassin, pierre, arbres |
| **Cour de vie** | Dortoirs, Cuisine | Puits, Bains, Entrepôt, Prison en retrait | Puits central, potagers, bois, service |
| **Cour des métiers** | Forge, Salle d’alchimie | Entrepôt, Jardin d’herbes | Gravier, caisses, charbon, eau |
| **Cour martiale** | Caserne, Arène de duel | Terrain d’entraînement, Tour de guet | Sable tassé, bannières, mannequins |
| **Cour d’accueil** | Hall des missions, Bains | Porte secondaire, auberge de disciple | Pavé, bancs, panneaux |
| **Ville (hors enceinte, accolée)** | Marché près de la porte, Auberge/Écurie le long de la route | Maisons, Maison d’artisan, Puits de ville, Petites maisons | Terre tassée, ruelles, clôtures |
| **Champs** | Champs (extérieur) | Sentiers, moulins éventuels | Terre labourée, canaux |
| **Murailles** | Porte principale (axe), Porte secondaire (ville) | Palissade → Mur blanc → Rempart + Tours de guet | Chemin de ronde 6 blocs |

---

## 5. Réponses affinées aux 4 choix du document

1. **Groupement** : Cours de 2 à 4 bâtiments **orientées vers l’intérieur** (U/L/H), avec porche d’îlot sur rue, service à l’arrière et galeries couvertes. Pas de bâtiments isolés dans l’herbe.
2. **Forme de la muraille** : **Pans droits ≥ 24 blocs sur terrain plat**, polygone à 4–8 pans aligné sur l’axe ; sur relief, **suivi de courbes de niveau lissées** avec tours-paliers. Pas de rectangle parfait systématique, pas de crans de 8 blocs.
3. **Jardins** : **35 à 40 %** de cours/jardins/service, mais **structurés** (cour pavée + jardin planté + bande service), herbe nue ≤ 4 blocs, aucun sol sans rôle.
4. **Portail** : **Entrée sacrée + téléportation**, et **ancre de l’axe / du centre dynamique** (poids spirituel fort). Il oriente la croissance vers la veine spirituelle.

En résumé : on garde la rigueur du document (rôles du sol, marches réelles, porte avant mur, transaction atomique), mais on remplace le damier américain par **un axe sacré à courbure douce, des cours fermées orientées vers l’intérieur, des rues en boucles/splines suivant le relief, une muraille lissée par pans ≥ 24 ou contours, et un remplissage par Voronoi + flood-fill**. C’est ce qui rend la secte à la fois **organique et lisible**.
~~~
