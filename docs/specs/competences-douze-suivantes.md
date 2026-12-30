# Spec : Compétences, les douze suivantes

Statut : **validée le 2026-12-27.** Images des lots 1, 3, 4, 5 et 6 validées le même jour.

**Changée le 2026-12-30**, après la fusion de dev. Trois compétences sont abandonnées, car l'équipe en a fait de très proches : Corps de Diamant (`diamond_body`), Paume du Bouddha (`buddha_palm`, art de Shaolin) et Âme naissante (`soul_departure`, Sortie du corps). La Cloche d'Or devient la **Cloche gardienne**, car Shaolin a déjà la sienne. Le Dragon de Qi (5) et la Pluie d'épées (6) sont abandonnés le même jour, avant d'être codés. Il reste sept compétences ; les numéros ne changent pas.

Les valeurs marquées * sont des choix par défaut, réglables dans les fichiers de données.

Suite de `competences-cinq-premieres.md`. Ses règles communes restent valables sans changement : manuels, touches réglables, trois sets de trois places, Qi pour seule limite, cinq rangs de maîtrise (8 % de coût en moins par rang), ennemis touchés, murs, posture.

## Objectif
Donner plus de façons de jouer que frapper : se défendre, attraper, explorer, se servir de ses formations en plein combat.

| # | Compétence | Rôle | Royaume* | Qi* |
|---|---|---|---|---|
| 1 | Doigt qui scelle | Couper les techniques d'un ennemi | 3 | 3 % |
| 2 | Cloche gardienne | Encaisser, puis tout rendre | 3 | 6 % |
| 4 | Mue de la cigale | Esquiver au bon moment | 4 | 6 % |
| 7 | Art qui absorbe les étoiles | Attirer et boire le Qi | 5 | 3 %, puis rien |
| 8 | Échange d'étoiles | Changer de place avec sa cible | 5 | 7 % |
| 9 | Formation instantanée | Une de ses formations, tout de suite | 5 | 15 % |
| 11 | Manche qui contient l'univers | Attraper un ennemi affaibli | 6 | 12 % |

## Règles en plus

- **Boss** (tag `c:bosses`) : jamais avalés, échangés, attirés ni scellés. Ils prennent les dégâts et perdent leur posture normalement.
- **Entre joueurs** : ce qui empêche d'agir ou déplace quelqu'un est plus court, et la même personne y résiste ensuite 5 s*. C'est la seule attente : elle protège la victime, elle ne bloque pas le lanceur.
- **Déplacer quelqu'un** (4, 7, 8, 11) : jamais dans un bloc, jamais hors du monde, jamais dans ou hors d'une formation qui retient ou interdit le passage. S'il n'y a pas de place libre, la compétence est refusée et ne coûte rien.
- **PvP coupé, équipes, familiers, bétail, villageois** : épargnés, comme aujourd'hui.
- **Signaux** : rouge et doré restent les signaux des ennemis. La Cloche, dorée dans les histoires, sera donc couleur **bronze et ivoire***.

## Les douze compétences

### 1. Doigt qui scelle
Portée 3 blocs

- Un doigt frappe un ennemi : 0,5 ❤* et 5 de posture*. Il se garde, se dévie et s'esquive ; dans ces trois cas, il ne laisse rien.
- S'il touche, un **point** s'allume sur le corps. Les points s'effacent 10 s* après le dernier.
- **Au troisième point**, l'ennemi est scellé 3 s* (1,5 s* contre un joueur) : ni compétence, ni technique d'arme, ni flamme. Il peut toujours marcher, frapper, garder et esquiver.
- Un monstre de Minecraft scellé ne lance plus de sort, ne tire plus et n'explose plus ; il se bat au contact.
- Maîtrise : +0,25 s de sceau par rang*.
- Vu : trois points de lumière pâle reliés par un trait, puis un fil qui se noue autour du corps.

### 2. Cloche gardienne
Touche maintenue, 3 s au plus*

- Une cloche de Qi entoure le lanceur. On marche très lentement.
- Elle arrête 80 %* des dégâts de tous les côtés, et toute la perte de posture. Elle prend au plus 10 ❤* : au-delà elle se fend, et le lanceur perd 40 de posture*.
- Elle n'arrête ni le vide, ni la noyade, ni la faim, ni le Poing à explosion interne déjà posé.
- **Touche relâchée** : elle sonne. L'onde part à 5 blocs*, rend la moitié* des dégâts arrêtés, fait perdre 10 à 40 de posture* selon ce qu'elle a reçu, et repousse. Un mur protège.
- Rien reçu : elle sonne sans blesser et ne fait pas progresser.
- Maîtrise : +1 ❤ de résistance par rang*.
- Vu : une cloche ouvragée, presque transparente, qui vibre à chaque coup. Plus elle a reçu, plus ses gravures s'allument : on sait donc ce qui va sortir.

### 4. Mue de la cigale
Se lance juste avant un coup

- Pendant 0,4 s*, le prochain coup au corps à corps ou projectile ne touche rien : il frappe une **peau vide** laissée sur place.
- Le lanceur réapparaît derrière l'attaquant, à 1,5 bloc*, tourné vers lui. L'attaquant perd 15 de posture*.
- Pas de place derrière : il réapparaît à côté, sinon il reste sur place mais le coup est quand même évité.
- L'attaquant est à plus de 12 blocs* : le lanceur recule seulement de 3 blocs.
- Aucun coup ne vient : le Qi est perdu et rien ne se passe. C'est le prix d'un mauvais moment.
- N'évite ni les zones (explosion, feu au sol, arts des sectes), ni la chute.
- La peau reste 2 s*, trompe les monstres comme les images du Pas des Trois Mille Éclairs, et tombe en poussière.
- Pendant ces 0,4 s, une fine pellicule entoure le lanceur. **Lui seul la voit** : les adversaires ne savent pas qu'il attend un coup.
- Maîtrise : +0,05 s par rang*.

### 7. Art qui absorbe les étoiles
Touche maintenue, 3 s au plus*, 8 blocs

- La main ouverte tire vers elle un seul ennemi, celui qu'on vise. Il peut lutter en marchant à l'opposé.
- **À moins de 2 blocs**, on boit son Qi : 3 % du Qi du lanceur par seconde*. Sur un joueur, ce Qi est pris dans le sien ; un monstre perd 0,5 ❤* par seconde à la place.
- Le Qi bu va dans la **réserve de Qi**, jamais au-delà de ce qu'elle contient : on ne monte pas de royaume ainsi.
- **Trop boire** : au-delà de 6 %* en un lancer (2 s à boire), l'excès ressort et blesse le lanceur de 1 ❤* et 20 de posture*. Il faut lâcher à temps.
- Un coup reçu, un mur entre les deux ou l'ennemi hors de portée : ça s'arrête.
- Maîtrise : +1 bloc par rang*.
- Vu : des filets de lumière sombre qui coulent le long du bras. La main noircit en approchant de la limite.

### 8. Échange d'étoiles
16 blocs, cible visible

- Après un geste de 0,3 s*, le lanceur et sa cible échangent leur place, d'un coup. Chacun garde son regard et sa vitesse tombe à zéro.
- La cible peut être un ennemi, un monstre, **un ami de son équipe** ou un support d'armure*.
- Il faut deux places assez grandes. Un ennemi plus gros que l'endroit : refusé, rien n'est payé.
- Les monstres qui visaient le lanceur continuent de le viser.
- Une cible au-dessus du vide y tombe : c'est voulu. Contre un joueur, sa chute est amortie pendant 1 s*, il a donc le temps de réagir.
- Maîtrise : +2 blocs par rang*.
- Vu : une étoile sous chacun, reliées par un trait, qui se croisent.

### 9. Formation instantanée
Autour du lanceur

- Le lanceur dessine en l'air une formation, qui se pose au sol sans cœur, sans rune et sans drapeau. Elle dure 8 s*.
- **Laquelle** : n'importe quelle formation **découverte** (voir `formations-decouverte.md`) et dont le niveau est atteint, choisie dans l'écran des compétences. Les autres n'y apparaissent pas.
- **Sauf celles qui ne servent pas en combat** : Téléportation, Grande Protection de Secte, Source Spirituelle, Mur Fantôme, Stockage, Printemps Éternel, Rivière du Temps, Accumulation de Qi. Il en reste 14. Ce choix est dans les données de chaque formation.
- Elle agit au plus bas niveau où la formation existe (Débutant pour la plupart, Grand maître pour l'Extermination des Immortels), rayon 4 blocs* du centre au bord, sans runes, sans fusion. Elle ne donne pas d'expérience de formation.
- **Coût selon ce niveau*** : Débutant 15 %, Intermédiaire 20 %, Avancé 25 %, Grand maître 40 %.
- Une seule par joueur : en lancer une autre efface la première.
- Elle ne se lance pas si sa zone touche une vraie formation d'un autre joueur, et ne protège aucun bloc.
- Elle ne remplace pas une vraie formation : plus faible, plus petite, plus courte, plus chère.
- Maîtrise : +1 s par rang*, +1 bloc de rayon aux rangs 3 et 5*.
- Vu : le cercle habituel de la formation, tracé au pinceau en 0,5 s à partir des doigts, avec un bord qui s'efface pour montrer le temps qui reste.

### 11. Manche qui contient l'univers
4 blocs

- Avale un ennemi **à moins de 30 % de vie*** ou à la posture brisée. Un seul à la fois.
- **Ennemi trop en forme** : la manche s'ouvre, il résiste, et le Qi est perdu.
- **Un monstre** reste dans la manche jusqu'à ce qu'on le relâche, 5 minutes au plus*. Un deuxième appui le pose devant soi, là où l'on regarde, assommé 1 s*. Il garde sa vie, son équipement, son nom et ses effets.
- **Un joueur** n'y reste que 3 s*, puis ressort près du lanceur. Il voit l'intérieur de la manche, ne peut être blessé et ne peut pas agir.
- Le monstre est noté sur le joueur, pas dans un objet : il ne peut être ni copié ni vendu. Il est sauvegardé avec lui.
- À la mort, au changement de dimension ou à la déconnexion du lanceur, tout ce qui est dedans ressort sur place. Rien n'est jamais perdu.
- Ne prend pas : les boss, les Cultivateurs de rang Maître*, les monstres montés ou portés, ceux d'une formation de marionnettes, les créatures plus grandes que 3 blocs*.
- Relâcher un monstre dans une formation d'un autre joueur est refusé.
- Maîtrise : +3 % de vie par rang*.
- Vu : une grande manche de tissu qui s'ouvre comme une porte sur un ciel étoilé, et se referme d'un geste sec.

## Gestes et effets
Mêmes règles que les cinq premières, et `docs/combat/animations-modeles-effets.md`.

- Gestes écrits dans `tools/models3d/combat_skills.py`, traces lisses, première personne dégagée : ni la cible ni le viseur ne sont cachés.
- Une seule remplit l'écran : la Manche, pour l'avalé.
- **Images d'abord** : pour chaque lot, je montre les effets et les gestes, tu valides, puis je code.

## Cas limites
- **Deux compétences qui durent** (épée volante, Corps de diamant de l'équipe) peuvent être actives ensemble ; chacune garde son coût.
- **Cloche et projectile** : la Cloche arrête un projectile, elle ne l'avale pas.
- **Compétence retirée par un datapack** avec un monstre dans la manche : le monstre ressort à la connexion.
- **Monstre avalé dont le mod a été retiré** : il disparaît avec le mod, sans bloquer la sauvegarde.

## Découpage
Une compétence reste un JSON dans `data/ctdmod/ctdmod/skill/`, un type d'effet dans `SkillEffects`, un geste, une icône, des textes. Aucune ne demande de changer `SkillCaster`, sauf les deux ajouts communs du lot 1.

| Élément | Rôle | Pour |
|---|---|---|
| `skill/ward/` | Ce qui change les coups reçus, pour un temps | 2, 4 |
| `skill/effect/Relocation` | Dit si une place est libre et permise ; `FormationEffect.bars` dit quelles formations retiennent | 4, 7, 8, 11 |
| `skill/Resistance` | Les 5 s de résistance d'une victime | 1, 7, 8, 11 |
| `skill/effect/Decoy` | Ce qui trompe les monstres, tiré des images du Pas | 4 |
| `skill/Sleeve` | Le monstre gardé, attaché au joueur | 11 |
| `formation/brief/` | Une formation sans bloc, d'une durée fixe | 9 |

- **Réutilisé** : `CombatQi`, `Fighter`, `Incoming`, `FlameTargets`, `Stuns`, `FlightAim` et le contour de cible (8), les cercles des formations (9), `FormationManager` pour refuser une zone (8, 9, 11).
- **Point délicat, 9** : une formation attend aujourd'hui un bloc au centre. J'ajouterai un centre sans bloc qui passe par les mêmes effets, plutôt que de recopier chaque formation.
- **Coéquipiers** : aucun fichier de combat ou de flamme modifié. Le sceau (1) doit empêcher les techniques d'arme et les flammes : si aucun point d'entrée n'existe, je le signale avant d'y toucher.

## Optimisation
- Rien ne tourne pour qui n'a pas d'effet en cours.
- Les cibles sont cherchées au moment utile, pas à chaque tick, et les murs seulement pour la meilleure.
- La formation instantanée ne s'inscrit pas dans la sauvegarde du monde.

## Tests
Sans hasard, horloge fixe : troisième point et résistance, dégâts arrêtés puis rendus par la Cloche, coup évité et place derrière, Qi bu jamais au-delà de la réserve, échange refusé sans place, formation effacée à temps et refusée chez un autre, monstre jamais perdu ni copié (mort, déconnexion, dimension).

## Lots
| Lot | Compétences | Pourquoi ensemble |
|---|---|---|
| 1 | Cloche gardienne, Mue de la cigale | Le socle des défenses |
| 3 | Doigt qui scelle, Art qui absorbe les étoiles, Échange d'étoiles | Les places sûres et la résistance |
| 4 | Manche qui contient l'univers | Garder une créature sans jamais la perdre |
| 5 | Formation instantanée | Le centre sans bloc |

## Hors périmètre
Épée de sang et Appel de la Tribulation (écartées), l'usage par les Cultivateurs errants et les sectes, une quatrième place de compétence, l'équilibrage final.

## Décidé
- Un joueur avalé par la Manche y reste 3 s sans pouvoir agir.
- La formation instantanée se choisit dans l'écran des compétences.
- Les trois sets de trois places restent. L'écran ne montre que les compétences apprises.
