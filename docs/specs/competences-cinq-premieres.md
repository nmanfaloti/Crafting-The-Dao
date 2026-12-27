# Spec : Compétences, les cinq premières

Statut : **validée le 2026-12-26.** Lots 1 (base et Poing), 2 (Pas), 3 (Paume), 4 (Épée volante) et 5 (Bannière des âmes) codés le 2026-12-26. Les valeurs marquées * sont des choix par défaut, réglables dans les fichiers de données.

## Objectif
Des compétences de Qi à apprendre, qui ne dépendent pas de l'arme en main. Elles s'ajoutent aux styles d'arme (V), à la trempe (B) et aux flammes (R) sans rien y changer.

| Compétence | Rôle | Inspiration |
|---|---|---|
| Poing à explosion interne | Punir qui garde sans arrêt | *Battle Through the Heavens* |
| Paume dedans-dehors | Rendre une attaque à distance | *I Shall Seal the Heavens* |
| Pas des Trois Mille Éclairs | Se déplacer et tromper | *Battle Through the Heavens* |
| Épée volante guidée | Frapper loin du regard | Classique du genre |
| Bannière des âmes | Voie démoniaque : garder ses morts | Classique du genre |

## Règles communes

### Apprendre
- Un **manuel de compétence** par compétence : clic droit maintenu, consommé, appris pour toujours, gardé à la mort. Comme les manuels de style : il refuse et n'est pas consommé si on connaît déjà ou si le royaume est trop bas.
- Obtention* : les mêmes coffres que les manuels de style, inventaire créatif, `/ctd dev`.

### Lancer
- On équipe **trois compétences** au plus parmi celles apprises. Une touche par place : **C, I et Y** par défaut.
- **Trois sets** de trois places : une même compétence peut être dans plusieurs. **H** prend le set suivant qui n'est pas vide, une fois par seconde au plus (`SkillCaster.SET_DELAY`) ; une demande trop tôt attend son tour. Dans l'écran, **1, 2 et 3** ouvrent un set, qui reste en main à la fermeture. Une ancienne sauvegarde donne le premier set.
- **Touches réglables** : les trois places et l'écran sont dans Options > Contrôles > Commandes, dans la catégorie du mod, avec un nom traduit. Les textes en jeu (infobulles, écran, messages) montrent la touche choisie, jamais une lettre écrite en dur.
- Écran « Compétences » (touche **U** par défaut) : la liste à gauche, les trois places à droite, clic ou glisser-déposer. Les compétences non apprises y sont grisées, avec leur royaume.
- **Pas de repos entre deux lancers** : tant qu'on a assez de Qi, on relance. Le coût est donc la seule limite, avec le temps du geste.
- Impossible en méditation, en mini-jeu, en spectateur, paralysé, brisé, ou pendant un coup d'arme engagé.
- Un lancer raté faute de Qi ne coûte rien et le dit au joueur.

### Coût et maîtrise
- Le coût est une part de la réserve de Qi, comme pour les techniques d'arme. Un royaume sans Qi ne peut pas lancer.
- **Maîtrise** (demandée par le doc) : chaque lancer qui touche ou sert fait progresser. Cinq rangs*. Chaque rang retire 8 %* du coût d'origine et améliore un point propre à la compétence.
- Lancer dans le vide ne fait pas progresser.

### Qui est touché
- Les mêmes ennemis que les flammes : monstres, autres joueurs, et tout ce qui se bat avec le lanceur. Équipes, PvP coupé, familiers et bétail : mêmes règles.
- Un mur protège. Aucun bloc n'est cassé.
- Mahayana ignore les effets nuisibles, comme aujourd'hui ; les dégâts et ce qui propulse restent.

### Avec le combat à posture
- Les joueurs et les ennemis du mod perdent de la posture. Les monstres de Minecraft n'en ont pas : ils ne prennent que les dégâts.
- Un lanceur brisé pendant son geste perd sa compétence et son Qi.

## Les cinq compétences

### 1. Poing à explosion interne
Royaume 3 · 6 % du Qi* · portée 3 blocs

- La paume frappe 0,3 s après l'appui (6 ticks). Elle touche un seul ennemi, le plus proche devant soi.
- Le coup lui-même : 1 ❤* et 10 de posture*. Il se garde et s'esquive ; **dévié, il ne laisse rien**.
- S'il touche, **même à travers une garde**, un noyau de Qi reste dans le corps. Une seconde après, il explose : 4 ❤* et 35 de posture*, sans que la garde ni l'armure y changent quoi que ce soit.
- Un seul noyau par lanceur et par cible : en reposer un remet le délai à zéro sans ajouter de dégâts.
- La cible voit le noyau battre dans sa poitrine et l'entend. Pas de moyen de l'enlever, il faut éviter le coup.
- Si la cible meurt avant, il explose quand même et blesse ses voisins à 2 blocs, pour moitié.
- Maîtrise : dégâts de l'explosion, +10 % par rang*.
- Vu : onde d'air à l'impact, veines de lumière qui montent vers le cœur, puis un choc blanc qui sort par le dos.

### 2. Paume dedans-dehors
Royaume 4 · 5 % du Qi pour ouvrir, puis 3 % par projectile avalé* · portée au contact

- Touche maintenue : un disque noir et blanc s'ouvre devant la main, 1,5 s au plus*. On marche lentement.
- Il avale les projectiles qui arrivent dans un angle de 120° devant soi : flèches, boules de feu, potions lancées, tridents. Cinq au plus*.
- Touche relâchée : tout ressort là où l'on regarde, à la vitesse d'arrivée. Les projectiles appartiennent alors au lanceur.
- **Au bon moment** : un projectile avalé dans les 0,25 premières secondes ne coûte rien et ressort 1,5 fois plus fort*.
- Cinq avalés : le disque déborde, se referme et recrache tout aussitôt.
- Il n'arrête pas les coups au corps à corps, les explosions, la foudre ni les attaques de zone des flammes.
- Un trident ou un objet lancé par un joueur lui revient toujours, il n'est ni volé ni perdu, même si le lanceur se déconnecte.
- Les flèches renvoyées par une formation de bouclier sont avalées comme les autres.
- Maîtrise : +1 projectile avalé tous les deux rangs*.
- Vu : un disque fait de deux moitiés, blanche et noire, entre les deux mains. Les objets avalés y restent visibles, on peut les compter.

### 3. Pas des Trois Mille Éclairs
Royaume 4 · 5 % du Qi* · 9 blocs

- Trois bonds en zigzag, 0,4 s en tout, vers les touches de marche ou vers l'avant.
- Aucun coup ne touche pendant un bond. Entre deux bonds, on est vulnérable 2 ticks : qui vise bien peut toucher.
- Traverse les ennemis, jamais les murs ni les portes fermées. Monte une marche d'un bloc. S'arrête avant un vide de plus de 3 blocs, sauf si on saute.
- **Trois images** restent sur le trajet 2 s*. Les monstres qui visaient le joueur attaquent la plus proche. Une image frappée éclate et paralyse l'attaquant 0,5 s* ; les règles de paralysie des flammes s'appliquent.
- Les autres joueurs voient les images, sans nom au-dessus : à eux de deviner.
- Maîtrise : +1 bloc par rang*, une quatrième image au dernier rang.
- Vu : le corps devient un trait d'éclair violet, le sol noircit d'un trait fin à chaque appui.

### 4. Épée volante guidée
Royaume 4 · 4 % du Qi pour lancer, puis 1,5 % par seconde* · 24 blocs

- Demande une épée en main (tag `ctdmod:swords`). Elle quitte la main et flotte. **L'objet ne quitte jamais l'inventaire** : sa place est seulement verrouillée, donc rien ne peut être perdu ou copié.
- Elle vole vers le point regardé, vite en ligne droite et plus lentement dans les virages. Elle passe à travers les ennemis et peut les retoucher après 0,7 s*.
- Un passage fait 0,7 fois les dégâts de l'arme* et 8 de posture*. Il se garde et se dévie ; **déviée, l'épée tombe** et revient, compétence finie.
- Elle garde les enchantements, le rang et la trempe de flamme de l'arme.
- Pendant ce temps on se bat à mains nues, ou avec une autre arme prise dans la barre.
- Touche une deuxième fois : elle revient en ligne droite et frappe ce qu'elle traverse.
- Elle revient aussi : Qi vide, à plus de 24 blocs, changement de dimension, mort, déconnexion.
- Elle ne traverse pas les blocs : elle glisse contre.
- Maîtrise : une deuxième épée de Qi au rang 3, une troisième au rang 5, à la moitié des dégâts*.
- Vu : la vraie épée, une traînée fine qui épouse la lame, deux doigts tendus qui la dirigent.
- Hors périmètre : voler debout dessus.

### 5. Bannière des âmes
Royaume 5 · 10 % du Qi pour relâcher* · 16 blocs

- La **bannière** est un objet, lié à qui l'a plantée la première fois. Obtention* : fabriquée ; recette à décider.
- Tant qu'elle est dans l'inventaire, chaque monstre tué par son porteur y laisse son âme. 32 au plus*. Un boss en vaut 8*. Ni animaux, ni villageois, **ni joueurs**.
- Compétence lancée : la bannière se plante et les âmes sortent, 8 au plus par lancer*. Chacune fond sur un ennemi, le traverse et le blesse : 1,5 ❤*, l'armure ne compte pas.
- Les âmes se répartissent entre les ennemis. Trois au plus sur la même cible en même temps*.
- Elles vivent 6 s*. Celles qui n'ont pas touché rentrent dans la bannière ; les autres sont consommées.
- Une âme passe à travers les murs mais ne vise que ce que le porteur ou elle-même voit.
- La mort du porteur vide la moitié de la bannière*. Posée dans un coffre, elle garde ses âmes.
- L'infobulle dit combien d'âmes, et de quels monstres.
- Maîtrise : +2 âmes relâchées par rang*.
- Vu : une hampe noire, une étoffe déchirée où passent des visages, des traînées pâles. Pas de rouge : le rouge est le signal « à dévier ».

## Gestes et effets
Règles de l'équipe : `docs/combat/animations-modeles-effets.md`. Sa liste à cocher sert à livrer chaque lot.

**Les gestes** s'écrivent comme les autres, par moments clés, dans `tools/models3d/combat_skills.py`, et sortent dans `combat_anim/skill/<nom>.json`. Le squelette calcule coudes et genoux.

| Compétence | Élan | Coupe | Pose de fin |
|---|---|---|---|
| Poing à explosion interne | 0,22 s : bas, paume droite à la hanche, main gauche qui vise | 0,08 s : le pied tombe, les hanches tournent, la paume part en dernier | 0,35 s : bras tendu, immobile |
| Trois Mille Éclairs | 0,1 s : ramassé, une jambe derrière | trois bonds, une pose différente à chaque appui | genou bas, une main au sol |
| Paume dedans-dehors | 0,12 s : les deux paumes s'écartent, une haute, une basse | tenue : les mains tournent lentement l'une autour de l'autre | relâchée : les deux paumes poussent devant |
| Épée volante guidée | 0,2 s : la lame est lâchée vers le haut | deux doigts tendus montrent la cible | tenue : ces doigts suivent le regard, main gauche au dos |
| Bannière des âmes | 0,3 s : la hampe est levée à deux mains | plantée au sol avec le pied | main gauche sur la hampe, droite qui désigne |

- Première personne : mains remontées (`seen`) et cible toujours visible.
- Une seule trace par coup, posée sur la main ou l'arme. Lisse, jamais pixelisée, finie en 0,25 à 0,35 s.
- La taille suit l'importance : la Bannière est la seule des cinq à assombrir le jour.
- Pas de tourbillon : la Paume montre deux moitiés, blanche et noire, qui glissent l'une dans l'autre. C'est ce signe qu'on doit reconnaître.
- Rouge et doré restent réservés aux signaux des ennemis.
- Les ticks du code et ceux du geste sont comparés par un test.

**Branchement à prévoir avec l'équipe :** le corps articulé ne s'affiche aujourd'hui que si une arme de combat est en main (`CombatAnimator.fights`, `Fighter.canFight`), et pas pour les gauchers. Il faut un point d'entrée pour jouer un geste de compétence les mains vides ou avec un autre objet. Le geste d'arme en cours passe toujours avant.

## Cas limites
- Compétence retirée par un datapack : sa place se vide, elle reste apprise si elle revient.
- Changement de dimension pendant un effet : l'effet s'arrête, rien n'est perdu.
- Deux joueurs avec la Paume face à face : un projectile s'échange au plus trois fois*, puis tombe.
- Épée volante et inventaire : la place verrouillée ne peut être ni vidée ni jetée ; à la mort l'épée revient d'abord, puis suit la règle normale.
- Formations : une compétence ne perce pas une formation. L'Épée volante et les âmes comptent comme des attaques du joueur.

## Découpage

| Élément | Rôle |
|---|---|
| `data/ctdmod/ctdmod/skill/<nom>.json` | Une compétence : royaume, coût, maîtrise, nombres propres |
| `skill/SkillEffect` et son registre | Un type de code par compétence, comme `FlameAttack` |
| `skill/PlayerSkills` | Apprises, équipées, maîtrise d'un joueur |
| `skill/SkillCaster` | Vérifie, fait payer, lance. Seul endroit de la formule du coût |
| Manuel | Un seul objet, la compétence est écrite dedans |

Dépendances : le combat et les flammes sont le travail d'un coéquipier. On s'en sert sans les modifier ; si un branchement manque, on le lui demande. La branche `iba` a reçu `dev` le 2026-12-26.

Réutilisé : le Qi du combat (`CombatQi`), la posture (`Fighter`, `Incoming`), le choix des cibles des flammes (`FlameTargets`) et leur paralysie (`Grip`).

Une nouvelle compétence qui ressemble à une autre n'est qu'un JSON ; un effet vraiment nouveau est une classe et une ligne de registre.

## Optimisation
- Rien ne tourne pour un joueur qui n'a pas d'effet en cours.
- Les noyaux, images et âmes sont simulés sur le serveur sans être des créatures complètes : pas d'IA ni de recherche de chemin.
- L'épée n'envoie sa position qu'aux joueurs proches ; le client lisse entre deux.
- Les monstres qui cherchent une image ne sont listés qu'une fois, au moment du bond.

## Tests
Sans hasard, une horloge fixe : coût et refus sans Qi, noyau posé à travers une garde mais pas une déviation, projectile avalé puis rendu, trident jamais perdu, bond arrêté par un mur, épée jamais copiée ni perdue, âmes comptées, maîtrise, sauvegarde à la mort.

## Lots
1. Le socle (manuel, touches, écran, Qi, maîtrise) et le Poing à explosion interne.
2. Pas des Trois Mille Éclairs.
3. Paume dedans-dehors.
4. Épée volante guidée.
5. Bannière des âmes.

Pour chaque lot : images des effets et des gestes d'abord, validation, puis code.

## Hors périmètre
Les 27 autres idées, l'usage par les ennemis du mod, l'équilibrage final, les clashs entre attaques.

## À trancher
1. **Entre joueurs.** Le Poing ignore garde et armure : je propose la moitié des dégâts d'explosion contre un joueur.
2. **Sans repos.** Je reprends la règle demandée pour les formations. Les techniques d'arme (V), elles, gardent leur repos.
3. **Recette de la bannière.**
