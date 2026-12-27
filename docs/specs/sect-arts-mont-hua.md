# Spec : Arts de Qi des sectes, pilote Mont Hua

Statut : **validée le 2026-12-27.** Décisions prises par QCM le même jour. Les valeurs marquées * sont des choix par défaut, réglables dans les données. Complète `competences-cinq-premieres.md` et `wandering-cultivators.md`.

## Objectif
Chaque secte a son art martial : de grandes attaques de Qi, plus fortes et plus spectaculaires que les styles classiques, qui montent en puissance avec le rang. Le Mont Hua est fait en entier d'abord ; les autres sectes suivront le même modèle.

## Décisions

| Sujet | Choix |
|---|---|
| Arts par rang | Un nouveau par rang, cumulés : disciple 1, expert 2, maître 3. Le chef a les 3, plus 3 à lui |
| Joueurs | Apprennent par manuel, laissé par les membres. Plus tard, aussi en rejoignant la secte |
| Défense | Disciple : se dévie. Expert : la garde réduit. Maître et chef : esquiver ou sortir de la zone |
| Blocs | Cassés à partir du maître |
| Chef | Trois phases, barre de boss, œuf et commande seulement avant sa structure |

## Les arts du Mont Hua
Pétales de prunier et brume pourpre. Aucun ne demande une épée en main.

| Rang | Art | Ce qu'on voit | Effet | S'en défendre |
|---|---|---|---|---|
| Disciple | **Croissant de pétales** | D'un revers de main, une lame de Qi rose de 3 blocs de large file au ras du sol en laissant des pétales | Portée 14 blocs*, traverse les ennemis | Garde, déviation, esquive |
| Expert | **Bourrasque des pruniers** | Il tourne sur lui-même : une tornade de pétales tranchants de 6 blocs de haut avance vers la cible | Aspire, coupe plusieurs fois, puis projette en l'air ; 4 s* | La garde ôte la moitié des dégâts* ; courir de côté |
| Maître | **Vingt-quatre floraisons** | Le ciel rosit. 24 fleurs de lumière de 3 blocs s'ouvrent au sol en spirale, puis éclatent l'une après l'autre en colonnes de pétales | Zone de 12 blocs de rayon* ; cratères | Chaque fleur se voit 1 s* avant d'éclater : passer entre elles |
| Chef | **Lueur pourpre de l'aube** | Il lève la main, l'aube violette se concentre, puis un rayon de 3 blocs de large balaie le terrain | 40 blocs*, creuse une tranchée | Une ligne au sol l'annonce 1,5 s* ; sauter ou passer derrière lui |
| Chef | **Forêt des dix mille pruniers** | Des pruniers fantômes de 10 blocs percent le sol et fleurissent, puis toutes leurs fleurs deviennent des lames | Les troncs enferment, les lames convergent vers le centre | Briser un tronc ouvre une sortie |
| Chef, ultime | **L'Immortel au prunier** | Un épéiste de lumière haut de 25 blocs se dresse derrière lui et abat une épée géante | 45 blocs* de long, la terre s'ouvre et reste fendue | L'ombre de l'épée se voit 3 s* ; en sortir |

## Le chef du Mont Hua

| Phase | Vie | Ce qu'il fait |
|---|---|---|
| 1. L'épée | 100 à 65 % | Se bat à l'épée mieux qu'un maître, et place un Croissant entre deux enchaînements |
| 2. La brume pourpre | 65 à 30 % | Son visage et son Qi virent au violet. Enchaîne les arts de Qi jusqu'à la Lueur pourpre et la Forêt |
| 3. L'Immortel | 30 à 0 % | L'avatar géant apparaît, répète ses gestes en grand, et frappe de l'ultime toutes les 40 s* |

- Entre deux phases, une onde repousse tout le monde ; il ne prend pas de dégâts pendant 3 s*.
- Vie : 400*, contre 60 pour un maître. Elle monte de moitié par joueur en plus*.
- Après l'ultime, il reste ouvert 4 s* : c'est le moment de frapper.
- Il ne sort pas d'un rayon de 48 blocs*. Si tout le monde meurt ou part 30 s*, il se soigne et reprend du début.
- Il a sa propre tenue et sa propre épée. **Des images seront montrées avant d'intégrer.**

## Apprendre

| Art | Laissé par | Chance* | Royaume* |
|---|---|---|---|
| Croissant de pétales | Disciple, expert | 5 % | 3 |
| Bourrasque des pruniers | Expert, maître | 4 % | 6 |
| Vingt-quatre floraisons | Maître | 3 % | 9 |
| Un des trois du chef, au hasard | Chef | Toujours | 12 |

Ils utilisent le système de compétences actuel : trois places, coût en Qi, cinq rangs de maîtrise, écran « Compétences ». L'apprentissage passe par une seule porte (`SkillKnowledge`), que l'entrée dans une secte pourra réutiliser.

## Les blocs cassés
- Seulement les arts du maître et du chef, quel que soit celui qui les lance.
- Respecte `mobGriefing` pour les ennemis. Une option du serveur coupe tout, y compris pour les joueurs*.
- Jamais les coffres ni les autres blocs qui contiennent quelque chose*, ni l'obsidienne et plus dur*, ni l'intérieur d'une formation de protection active*. Les blocs cassés ne tombent pas en objets*.

## Comment se battent les membres
- Un art toutes les 12 s* pour un disciple, 9 s* pour un expert, 7 s* pour un maître, seulement si la cible est à la bonne distance et en vue.
- Il est interrompu si on le brise pendant l'annonce.
- Il ne blesse ni les membres de sa secte, ni ceux qui ne se battent pas contre lui.

## Découpage

| Élément | Rôle |
|---|---|
| `data/ctdmod/ctdmod/skill/<art>.json` | Un art : geste, coût, annonce, zone, dégâts, défense, blocs |
| `skill/art/QiArt` | Déroule un art, pour un joueur ou un cultivateur, sans savoir lequel |
| `skill/art/shape/*` | Une forme par fichier : lame, tornade, floraisons, rayon, forêt, épée géante. Dans un registre, réutilisables par les autres sectes |
| `skill/art/Scars` | Casse les blocs, avec toutes les règles ci-dessus au même endroit |
| `data/…/sect/mont_hua.json` | `arts` par rang, et le rang `leader` |
| `combat/foe/ArtMind` | Quand un cultivateur lance un art, et lequel |
| `combat/foe/boss/` | Phases, barre, arène ; les phases sont écrites dans les données |
| `client/skill/art/*` | Le dessin de chaque forme, avec les shaders lisses déjà faits (nuée, fissure, aura) |

`SkillEffect` ne connaît aujourd'hui que les joueurs ; il devra accepter tout combattant. Les cinq compétences actuelles ne changent pas de comportement.

## Extensibilité
Une autre secte : ses JSON d'arts, ses couleurs, et une forme nouvelle seulement si aucune n'existe déjà.

## Lots
1. Socle, Croissant de pétales, disciple qui s'en sert, manuel.
2. Bourrasque, puis Vingt-quatre floraisons et les blocs cassés.
3. Chef : tenue et épée (images), phases 1 et 2.
4. Avatar, ultime, phase 3.

## Hors périmètre
Structure du chef, entrée dans la secte, arts des autres sectes, équilibrage final, coups d'épée propres au Mont Hua.

## Critères de validation
- Tests sans hasard : zones, dégâts, défense par rang, blocs épargnés, changement de phase, retour au début, apprentissage.
- Images en fenêtre cachée de chaque art avant de lancer le jeu.
- Fluidité mesurée avec l'ultime et trois joueurs.
