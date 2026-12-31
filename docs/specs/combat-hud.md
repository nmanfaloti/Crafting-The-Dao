# Spec : Interface de combat

Statut : **validée le 2026-12-26 ; interfaces de combat et hors combat unifiées le 2026-12-31, à valider en jeu.** V maintenu est encore ouvert à tous : le cadenas vient avec la maîtrise.

## Objectif
Lire un combat d'un coup d'œil : sa vie, son Qi, sa posture, ses techniques et l'état de l'adversaire. À haut royaume, les cœurs s'empilent sur dix rangées et cachent le Qi : l'interface les remplace.

## Décisions

| Sujet | Choix |
|---|---|
| Disposition | Mes barres en bas, de chaque côté du signe du style |
| Barres de Minecraft | Cœurs, armure et faim remplacés en permanence ; expérience cachée en combat |
| Apparition | Coup donné ou reçu, ou ennemi verrouillé. S'efface 8 s après |
| Vie d'un ennemi | Au-dessus de sa tête. Verrouillé : barre plus grande, avec son nom et son niveau |
| Grande barre en haut | Seulement pour les boss |

## Comportement attendu

### En bas
- **Vie** à gauche, avec le nombre. Rouge.
- **Qi** à droite, avec le nombre. Bleu. Il remplace alors la petite barre de Qi.
- **Posture** à la place de la barre d'expérience, de la même taille : elle se referme sur son milieu. Sur une monture, le saut qui se charge prend cette place un instant.
- **Signe du style** au milieu, avec l'anneau de maîtrise. Sans style : le signe de l'arme, sans anneau.
- **Pas assez de Qi** : pendant 2 s, la barre montre en rouge ce que la technique demande, avec son coût en Qi, et le rond de la technique rougit. Hors combat, l'interface apparaît pour le montrer.
- **V et V maintenu** à droite : prêt, secondes restantes, ou cadenas si la technique secrète n'est pas encore ouverte.
- Ce qui vient d'être perdu reste clair un instant, puis se vide.
- L'absorption prolonge la vie en or, sans nombre. Poison, flétrissement et gel changent la couleur de la barre, comme les cœurs.
- Vie sous 25 % : la barre bat lentement *(choix par défaut)*.

### Hors combat
La même interface, à la même place : rien ne bouge quand un combat commence, il ne fait qu'ajouter.
- **Toujours là** : vie et armure à gauche, signe du style au milieu, Qi à droite, faim (icône et nombre, rouge à 6 ou moins) au-dessus du Qi, avec l'air sous l'eau et la vie de la monture. Avant Qi Gathering, la barre de Qi est vide et pâle.
- **Le combat ajoute** : posture à la place de la barre d'expérience, nom du style, compétences, techniques et gains de maîtrise.
- **Hors combat seulement** : barre d'expérience de Minecraft, son niveau écrit à son bout droit.
- **Absorption** : la partie dorée de la barre, sans nombre.
- Réglage du client pour revenir aux icônes de Minecraft hors combat.

### Signes
Les caractères viennent de GNU Unifont, la police de Minecraft pour le chinois : dessinés à la main sur 16 pixels. Chaque pixel du signe prend un nombre entier de pixels de l'écran. Une police lisse réduite à cette taille ne donne qu'une tache.
Pas de petites fractions (½) dans les textes : illisibles en pixels.

### Au-dessus des ennemis
- Ceux qu'on a touchés ou qui nous ont touché, à 24 blocs au plus et en vue : vie, et posture si elle est entamée.
- Verrouillé : la barre s'agrandit et montre le nom, le niveau et le losange actuel.
- À exécuter : le losange rouge actuel ne change pas.
- Un autre joueur : sa vie et sa posture, jamais son Qi *(choix par défaut)*.
- Alliés et animaux : rien. Mannequin : sa posture, comme avant, mais pas de vie.

### Boss
Toute barre de boss du jeu prend l'habillage du mod, en grand, en haut au centre. Un boss n'a pas de seconde barre au-dessus de la tête.

### Apparition
- Fondu de 0,3 s, sans déplacement de la barre d'objets.
- Petit écran : V et V maintenu passent au-dessus de la barre de Qi, et le nom du style disparaît.
- L'annonce des messages reste, remontée pour ne rien chevaucher, et toujours au premier plan, comme la barre de Qi. Hors combat, la posture entamée tient entre les deux. Le chat s'affiche au-dessus des barres, et reprend sa place habituelle quand on l'ouvre.
- **Toxicité** (dès qu'il y en a) : une petite pilule et une jauge courte avec un trait à chaque seuil, au-dessus du bout de la barre de Qi. Verte, jaune à 50, orange à 80, rose si le Qi est dévié ; à partir de 50 un panneau de danger se pose sur la pilule. Au passage d'un seuil, son effet s'écrit 4 s à la place de la jauge.
- Cachée comme le reste avec F1, en spectateur, et pendant la méditation.
- Réglages du client *(choix par défaut)* : couper l'interface, garder les barres de Minecraft, durée avant de s'effacer.

## Découpage

| Élément | Rôle |
|---|---|
| `client/combat/hud/CombatHud` | Dessine ce qui est toujours là, et règle le fondu de ce que le combat ajoute |
| `client/combat/hud/HudPart` | Une partie : vie, Qi, posture, techniques, signe. Une liste, on en ajoute sans toucher aux autres |
| `client/ui/widget/UiBlade` | La barre effilée qui garde un instant ce qui est perdu ; réutilisable ailleurs |
| `client/combat/hud/FoeBars` | Au-dessus des ennemis ; remplace ce que dessine `TargetHud` |
| `client/combat/hud/FightWatch` | Voit les coups donnés et reçus, et retient contre qui on se bat |
| `client/combat/hud/Signs` | Le signe de chaque style et technique : une image par style, faite par `tools/ui/signs.py` |
| `client/hud/LifeBar`, `ArmorSign`, `BladeText` | La barre de vie, l'armure (image faite par `tools/ui/shield.py`) et les nombres sous les barres |
| `client/combat/hud/BossBar` | L'habillage des barres de boss |
| `client/combat/hud/VanillaBars` | Cache et rend les barres de Minecraft |

Tout est du côté du client : la vie, la posture, le niveau et le style d'un ennemi y sont déjà connus.

## Hors périmètre
Écran de mort, chiffres de dégâts qui s'envolent.

## Critères de validation
- Aucun chevauchement aux échelles d'interface 1 à 4, ni avec 200 points de vie et de l'absorption.
- Les barres de Minecraft reviennent toujours : fin de combat, mort, changement de monde, réglage coupé.
- Dix ennemis touchés à la fois restent lisibles et ne coûtent rien de visible en images par seconde.
- Images montrées avant le premier essai en jeu, comme pour les armes.

## Ordre de travail
1. L'interface de combat, avec V maintenu encore ouvert à tous.
2. Points, niveaux, blocage de V maintenu, signe et roue.
3. Page du style, annonces, épreuves.
4. Effets du niveau Unité.
