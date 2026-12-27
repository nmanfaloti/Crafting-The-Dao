# Spec : Combat à posture

Statut : validée le 2026-12-25 (QCM). Inspiration : Where Winds Meet.

## Objectif
Un duel lisible : lire le coup adverse, le dévier, briser la posture, exécuter. Le Qi est un capital qu'on entame, pas une jauge qu'on remplit.

## Décisions

| Sujet | Choix |
|---|---|
| Caméra | 3e personne au choix : une touche verrouille la cible et passe à l'épaule. Rien d'automatique, la 1re personne reste jouable |
| Ennemis | Seuls ceux du mod annoncent leurs coups. Les monstres de Minecraft ne changent pas |
| Armes | Quatre seulement : épée, lance et gantelets mortels, plus l'épée démoniaque. Les autres armes de la branche `evel` sont retirées : elles ne vont pas avec l'univers du mod |
| Armes de Minecraft | Épées, haches et Katana : style de l'épée, sans art martial |
| Commandes | Clic droit = garde, et déviation si on appuie juste avant le coup |
| Posture | Joueurs et ennemis du mod |
| Adversaires | Mannequin d'entraînement, puis Cultivateur errant |
| Qi | Capital, avec surchauffe sous 10 % |
| Flammes | Trempe de l'arme dans la première version |
| Entre joueurs | Exécution non mortelle |
| Corps | Coudes et genoux qui plient, comme en méditation |
| Forge | On copie les armes seulement, `evel` n'est ni fusionnée ni modifiée |

## Comportement attendu

### Commandes (toutes modifiables dans les options)

| Touche | Action |
|---|---|
| Clic gauche | Enchaînement : chaque coup suit le précédent si on rappuie à temps |
| Clic gauche maintenu | Coup lourd : lent, fait très mal à la posture. Le tenir plus longtemps le charge, contre du Qi |
| Clic droit maintenu | Garde |
| Clic droit juste avant le coup | Déviation |
| Alt | Esquive dans la direction des touches de marche, en arrière sans direction |
| V | La technique du style appris (`combat-styles.md`) |
| B | Tremper l'arme dans sa flamme |
| Clic molette | Verrouiller la cible et passer à l'épaule ; encore une fois pour quitter |

- Cible verrouillée : la vue la garde au milieu de l'écran, par-dessus l'épaule droite. Elle se perd si elle meurt, s'éloigne, reste cachée ou si on range l'arme ; la vue d'avant revient alors.
- Sans arme de combat en main, rien ne change.
- Viser un bloc avec le clic gauche le casse comme d'habitude. Si un adversaire est juste devant, on le frappe plutôt que le bloc. Le clic droit sur un bloc ou une créature qui réagit (coffre, porte, villageois) garde son action.
- Un bouclier dans l'autre main n'est pas levé : l'arme garde à sa place.
- La touche R des attaques de flamme ne change pas.

### Attaquer
- Les coups touchent ce que l'arme balaie, au moment où elle passe : un arc pour l'épée, une ligne pour la lance, tout près pour les gantelets.
- Le joueur avance un peu à chaque coup et marche plus lentement pendant.
- Une garde ou une esquive coupe la fin d'un coup, jamais son début : on s'engage.
- **Les dégâts ne changent pas** : un coup vaut les dégâts de l'arme. Les gantelets frappent 30 % plus fort que l'épée du même rang, contre leur courte portée (Mortel : 9, contre 7 pour l'épée et la lance). Le reste de l'équilibrage viendra après les bonus de royaume.

- Le quatrième coup de l'épée balaie toute la largeur devant soi, de gauche à droite.
- Style des coups : le corps s'arme loin, frappe en un éclair, puis tient un instant une pose basse et large. La lame laisse une nappe de la couleur de l'arme ; une seule entaille blanche marque la cible, dans le sens du coup donné, plus grande pour les grands coups ; un coup qui transperce laisse un éclat.
- La main gauche a toujours un rôle : sur le manche pour les trois premiers coups et le coup lourd, tendue à l'opposé de la lame quand le buste s'ouvre au 4e. En 1re personne les mains suivent la lame, même hors de l'écran ; un coup à plat porté très bas (4e) est montré un peu plus haut, pour rester visible. Pendant la coupe, le tranchant va toujours dans le sens du mouvement : une lame tranche, elle ne tape pas à plat. La lame prolonge le bras à la fin d'un coup.

### Tenir l'épée
- **En main** : tranchant vers l'avant, pointe en haut et devant, en 1re comme en 3e personne. En combat, la pointe vise l'ennemi ; en garde, la lame barre l'écran, parallèle au corps, la main gauche appuyée haut contre le plat. Un coup bloqué la pousse presque à l'horizontale et fait reculer le corps. Le bras se voit toujours en 1re personne.
- **Dans le dos** : une épée de l'inventaire qui n'est pas en main se porte dans le dos, manche au-dessus de l'épaule droite. Une seule : la première de la barre, puis du sac. La prendre en main la sort du dos.
- Vaut pour toutes les épées (tag `ctdmod:swords`) ; les autres armes auront leur propre prise.

### Se défendre
- **Garde** : le coup de face fait moins mal, mais il entame la posture. De dos ou de côté, elle ne sert à rien.
- **Déviation** : aucun dégât. L'attaquant perd de la posture, le joueur retrouve un peu de posture et de Qi. Le serveur tient compte du délai de connexion, dans une limite.
- Marteler le clic droit réduit la fenêtre de déviation, jusqu'à une courte pause.
- **Esquive** : invulnérable un court instant. Deux de suite, puis une pause. Pas de dégâts évités pour une chute.
- Projectiles : une déviation renvoie les flèches ; la garde les arrête.
- Explosions, feu, chute, foudre : ni garde ni déviation.

### Signaux des ennemis du mod
- **Éclat rouge** sur l'arme et note claire : se dévie, et c'est même la meilleure réponse.
- **Éclat doré** et note grave : ni garde ni déviation, il faut esquiver.
- Sans éclat : coup normal, se garde ou se dévie.
- Couleurs réglables pour les daltoniens ; la forme de l'éclat diffère aussi (croix rouge, anneau doré).

### Posture
- Une jauge par combattant. Elle remonte après un moment sans rien subir, plus vite en garde baissée, moins vite si la vie est basse.
- Vide : **brisé**. Il vacille et s'ouvre à une exécution. Puis la jauge revient pleine.
- **Exécution** : clic gauche près d'un ennemi brisé, marqué d'un losange rouge. Les deux jouent la même scène, l'attaquant est protégé pendant. Elle vaut 4 coups de l'arme (provisoire, réglé dans le JSON du style).
- **Entre joueurs** : brisé 1,5 s ; l'exécution laisse au moins un demi-cœur ; la victime est ensuite protégée d'une nouvelle rupture un moment. Équipe et `friendlyFire` sont respectés.
- Monstres de Minecraft : ni jauge ni exécution. Dévier leur coup les fait vaciller un instant.
- Affichage : la posture du joueur au-dessus de la barre d'objets, seulement en combat ; celle de la cible au-dessus d'elle.

### Qi
- Il vient de la **réserve de Qi** (`data/ReserveQi`), pas du Qi de cultivation : se battre ne fait pas reculer la progression. Elle s'ouvre à Qi Gathering avec 100, et gagne 25 par royaume.
- Les attaques de flamme, le raffinage et les formations y puisent aussi (`data/SourceQi`), sauf les dons de Qi aux formations, pris sur la cultivation. La Pilule de Récupération de Qi la remplit.
- Elle se remplit seule en 1 min, ou en 12 s en méditant, mais pas dans les 5 s qui suivent une dépense *(valeurs provisoires)*.
- Coûts, en part de la réserve : coup lourd chargé à fond 4 %, technique 3 %, trempe 8 %. Un coup lourd se charge selon le Qi qu'il reste.
- Une déviation en rend 2 %. Elle ne fait jamais monter de niveau.
- **Surchauffe** sous 10 % : la posture se vide 1,5 fois plus vite et remonte 2 fois moins vite, le bord de l'écran tremble. Elle cesse au-dessus de 10 %.
- Avant Qi Gathering, on garde, dévie, esquive et enchaîne sans pénalité, et les techniques sont gratuites : la surchauffe commence avec la réserve.

### Trempe
- L'arme s'embrase de la flamme équipée pendant 10 secondes : plus de pression sur la posture. Seule cette arme brûle ; rangée puis reprise, elle brûle encore.
- Un effet selon la flamme, dans son JSON : brûler le Qi, baisser la défense, ralentir… Sans réglage, seulement la pression (30 %). La force suit la maîtrise de la flamme.

| Flamme | Pression | Effet du coup |
|---|---|---|
| Dix Mille Bêtes | 30 % | Faiblesse |
| Poison Spectral | 30 % | Faiblesse forte |
| Cœur de la Mer | 35 % | Lenteur |
| Cœur du Lotus Vert | 35 % | Rend de la posture |
| Cœur Déchu | 35 % | Brûle le Qi |
| Froid des Os | 40 % | Lenteur forte |
| Esprit de Vie | 40 % | Rend beaucoup de posture |
| Jaune Mystérieuse | 45 % | — |
| Trois Mille | 45 % | Révèle et affaiblit |
| Lotus Purificateur | 50 % | Défense fendue : armure réduite |
| Dévoreuse du Néant | 50 % | Brûle plus de Qi |
| Neuf Dragons | 60 % | — |

### Adversaires
- **Mannequin** : un bloc. Il ne frappe que s'il reçoit un signal de redstone. Clic droit sans arme en main, ou accroupi avec une arme, pour ouvrir son menu : type de coups (normaux, rouges, dorés, mélangés) et rythme. Chaque coup reçu retire un demi-cœur, même en Paisible, sans jamais tuer ; gardé il en retire moins, dévié ou esquivé rien. Il n'a pas de vie et affiche la posture et les dégâts reçus.
- **Cultivateur errant** : un humain à l'épée, à la lance ou aux gantelets. Mêmes règles et mêmes animations que le joueur : il enchaîne, garde, dévie, esquive, et garde ses distances. Œuf d'apparition seulement pour l'instant. Il attaque les joueurs qu'il voit et ne disparaît pas.
  - Trois niveaux, un nom et une tenue chacun. L'œuf tire au sort niveau et arme.

  | Niveau | Vie | Enchaîne | Souffle entre deux attaques | Dévie / garde / esquive | Style |
  |---|---|---|---|---|---|
  | Disciple | 30 | 4 coups | moyen | 30 / 35 / 20 % | sans style |
  | Expert | 40 | 6 coups | court | 50 / 25 / 20 % | le style appris de son arme |
  | Maître | 60 | 8 coups | très court | 62 / 14 / 22 % | le style appris de son arme |

  - Après une déviation ou une esquive, il peut riposter aussitôt (Disciple jamais, Expert 20 %, Maître 85 %). Il peut aussi finir son enchaînement au lieu de se défendre (0 / 15 / 75 %). Le Maître enchaîne au moins 4 coups, et souvent après un coup lourd.
  - Il s'approche pour exécuter un joueur brisé, même entre deux attaques.
  - Éclat rouge : le premier coup d'un enchaînement, retenu un instant. Éclat doré : coup lourd ou technique, retenus plus longtemps ; ils ne se parent pas.
  - Une fois le coup parti il ne tourne presque plus : l'esquive de côté marche.
  - Face à une technique il ne peut qu'esquiver. Il exécute un joueur brisé, sans le tuer.
  - Tué par un joueur, il lâche parfois son arme (5 %) et le manuel de son style (25 %, Expert et Maître).

### Cas limites
- Étourdi, retenu, en méditation, à cheval, en nage ou en vol d'élytres : pas de nouveau combat, coups habituels.
- Changer d'objet, mourir, se déconnecter ou changer de monde arrête tout, sans rester bloqué dans un état.
- Le serveur décide de tout : portée, moment, Qi, posture. Le client ne fait qu'annoncer les touches.

## Animations
- Faites dans Blender par `tools/models3d/combat_anims.py`, qui se relance seul, et exportées en JSON que le jeu lit et mélange.
- Squelette : tête, torse (tourne à la taille), bras et avant-bras, cuisses et tibias, arme. Skins fins ou larges, manches et armures compris.
- Par style : pose de combat, 4 coups enchaînés, coup lourd (élan, tenue, frappe), garde, garde touchée, 2 déviations, brisé, exécution (attaquant et victime).
- Communes : esquives dans 4 directions.
- Les effets restent discrets hors des ruptures et des exécutions, pour ne jamais cacher un signal.

## Découpage

| Élément | Rôle |
|---|---|
| `combat/style/CombatStyle`, `StrikeProfile` | Un style : coups, portées, moments, garde. Registre de données `ctdmod/combat_style` |
| `combat/style/CombatStyles` | Quel objet suit quel style (tags d'objets) |
| `combat/Fighter` | État d'un combattant : action en cours, posture, brisure. Joueur ou créature |
| `combat/action/*` | Une classe par action : coup, coup lourd, garde, esquive, exécution |
| `combat/Posture` | La jauge seule : perdre, remonter, se briser |
| `combat/DefenceRules` | Garde, déviation ou rien, pour un coup donné |
| `combat/CombatQi` | Coûts, gain de déviation, surchauffe |
| `combat/WeaponTemper`, `alchemy/flame/FlameTemper` | La trempe ; ce qu'une flamme donne à l'arme |
| `combat/foe/*` | Mannequin, Cultivateur errant : `DuelSkill` (niveaux), `DuelMind` (décisions) |
| `network/…` | Touches vers le serveur, actions et posture vers les clients |
| `client/combat/anim/*` | Lecture, mélange et pose des animations |
| `client/combat/*` | Touches, caméra et verrouillage, jauges, éclats, traînées |
| `forge/weapon`, `client/forge/weapon` | Copie de `evel`, aux mêmes chemins, pour que sa fusion se passe bien plus tard |

## Extensibilité
- Un autre type d'arme : un JSON de style, ses animations, un tag. Pas de code.
- Un autre adversaire : il réutilise `Fighter` et choisit ses coups dans un style.
- Une flamme : un champ dans son JSON pour l'effet de trempe.

## Hors périmètre
- D'autres types d'armes, le changement d'arme en plein enchaînement.
- Apparition naturelle du Cultivateur, boss gardiens de flamme.
- Équilibrage des dégâts. La forge (enclume, recettes, minerais).

## Étapes
1. Copier les armes ; squelette et animations de l'épée dans Blender ; les voir en jeu.
2. Enchaînement, coup lourd, garde, déviation, esquive, posture ; mannequin.
3. Caméra, verrouillage, jauges, éclats, exécution.
4. Lance et gantelets ; Qi, surchauffe, trempe.
5. Cultivateur errant ; duels entre joueurs ; optimisation.

## Critères de validation
- Tests automatiques : Cultivateur qui approche, frappe, garde, dévie et esquive, duel entre deux joueurs, fenêtre de déviation, garde de dos, posture brisée une seule fois, exécution non mortelle entre joueurs, équipe épargnée, coups dorés, Qi rendu et surchauffe, états effacés à la mort et à la déconnexion, dégâts d'une arme inchangés.
- En jeu : `/ctd dev combat` donne les quatre armes et pose un mannequin.
- Vu par un second joueur : mêmes gestes, sans décalage gênant.
