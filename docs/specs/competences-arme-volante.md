# Spec : Arme volante guidée

Statut : **validée le 2026-12-26.** Lot 1 (visée, contour, mobs non hostiles) codé et validé le 2026-12-26. Lot 2 (fichiers par arme, katana, faux, lance) codé et validé le 2026-12-26. Lot 3 (dagues, gantelets) codé et validé le 2026-12-26. Les valeurs marquées * sont des choix par défaut, réglables dans les fichiers de données.

Remplace la partie « 4. Épée volante guidée » de `competences-cinq-premieres.md`. Tout ce qui n'est pas dit ici ne change pas : royaume 4, coût, Qi par seconde, portée de 24 blocs, rappel, case verrouillée, maîtrise, règles communes.

## Objectif
1. Faire voler toutes les armes de mêlée, chacune à sa façon, et plus seulement l'épée.
2. Viser un mob sans devoir garder le viseur exactement dessus.
3. Pouvoir attaquer un mob non hostile, sans blesser ceux qu'on ne vise pas.

## 1. Les armes

Le type d'arme est celui du combat (tags `ctdmod:combat_style/<arme>`). Une arme sans fichier de vol est refusée, avec un message qui le dit.

| Arme | En vol | Lancer | Trace |
|---|---|---|---|
| Épée | pointe en avant, comme aujourd'hui | lâchée vers le haut, inchangé | trait fin, inchangé |
| Katana | file droit, puis fait un tour complet quand il traverse sa cible | tiré d'un trait depuis la hanche | trait fin, plus un arc à chaque passage |
| Faux | tourne à plat, comme une grande roue | grand mouvement de côté | cercle |
| Dagues | les deux se collent dos à dos et tournent très vite, comme une hélice | les mains se rejoignent devant soi, puis s'ouvrent | petit cercle debout, face à la cible, deux entailles au passage |
| Lance | file comme un javelot en tournant sur elle-même | bras en arrière, puis jetée | trait fin et long, fine spirale autour, petit anneau là où elle transperce |
| Gantelets | les deux poings volent côte à côte et frappent l'un après l'autre | deux coups de poing dans le vide | deux traits courts, petite onde là où ils frappent |
| Arc | refusé : il tire déjà de loin | | |

### Valeurs*

| Arme | Vitesse en virage / en ligne (blocs par tick) | Virage max par tick | Largeur touchée | Délai avant de retoucher | Dégâts (× l'arme) | Posture |
|---|---|---|---|---|---|---|
| Épée (inchangée) | 0,5 / 1,4 | 18° | 0,4 bloc | 14 ticks | 0,7 | 8 |
| Katana | 0,5 / 1,5 | 16° | 0,6 bloc | 16 ticks | 0,8 | 10 |
| Faux | 0,4 / 1,0 | 14° | 1,5 bloc | 20 ticks | 0,8 | 12 |
| Dagues | 0,6 / 1,5 | 24° | 0,6 bloc | 10 ticks | 0,5 | 5 |
| Lance | 0,4 / 1,9 | 9° | 0,4 bloc | 18 ticks | 0,9 | 10 |
| Gantelets | 0,5 / 1,4 | 20° | 0,5 bloc | 10 ticks | 0,4 | 12 |

- La largeur se mesure de chaque côté du milieu de l'arme.
- 10 ticks est le minimum utile : plus tôt, Minecraft ignore le coup.
- Les dagues et les gantelets font demi-tour plus court après leur cible (2 blocs* au lieu de 3), sinon ils ne frapperaient pas plus souvent.

### Commun à toutes
- Les paires (dagues, gantelets) sont un seul objet : elles volent, tombent et reviennent ensemble, et un passage compte une seule fois.
- Déviée, l'arme tombe en tournoyant, puis revient. Au retour, elle se présente par le manche ; les gantelets reviennent se poser sur les poings.
- Les armes de Qi des rangs 3 et 5 prennent la forme de l'arme lancée et volent comme elle.
- Une grande roue ne traverse pas les murs : c'est le milieu de l'arme qui glisse contre les blocs. Un ennemi derrière un mur n'est pas touché.
- Les deux doigts qui guident restent la pose de toutes les armes.
- Première personne : ni l'arme au lancer, ni la main ne cachent la cible.
- Tous les lancers gardent les temps d'aujourd'hui (départ à 0,2 s, fin à 0,3 s) ; tous les rappels aussi.

## 2. La visée

Aujourd'hui il faut avoir le viseur exactement sur le mob ; sinon l'arme file à 24 blocs et l'ignore.

### Choisir
1. Le mob **juste sous le viseur** est choisi, hostile ou non.
2. Sinon, l'ennemi le plus proche du viseur, à 6° au plus*. Cela fait 1 bloc d'écart à 10 blocs, et 2,5 à 24 blocs.
3. Sinon, l'arme va vers le point regardé, comme aujourd'hui.

Un mob caché par un mur n'est jamais choisi.

### Garder
- L'arme **garde sa cible**, la suit et repasse dessus. Elle vise là où la cible sera, pas là où elle était.
- Elle la quitte si :
  - on met le viseur sur un autre ennemi ;
  - on met le viseur sur un mob non hostile pendant 5 ticks*, pour qu'une vache qui passe devant ne prenne pas la place ;
  - on regarde à plus de 12°* de la cible pendant une demi-seconde* ;
  - la cible meurt, sort de la portée, ou reste cachée 2 s*.
- Les armes de Qi suivent la même cible.

### Montrer
- Un contour pâle et fin entoure la cible gardée. Seul le lanceur le voit, et pas à travers les murs.
- Pas de rouge ni de doré : ils restent aux signaux des ennemis.

### Verrouillage du combat (clic molette)
- L'ennemi verrouillé devient la cible. La caméra le regarde déjà, donc la règle « sous le viseur » suffit : rien à envoyer de plus au serveur.
- **Problème trouvé dans le code :** le verrouillage demande une arme en main (`LockOn.keeps`). Or la main est vide pendant le vol, donc il se coupe au lancer. Voir « Décidé ».

## 3. Qui est touché

| Mob | Visé | Seulement traversé |
|---|---|---|
| Ennemi (même règle que les flammes) | touché | touché |
| Non hostile : vache, villageois, loup sauvage, golem… | **touché** | épargné |
| Animal apprivoisé par le lanceur, monture qu'il chevauche | épargné | épargné |
| Allié de la même équipe | épargné | épargné |
| Joueur | touché si le PvP l'autorise | touché si le PvP l'autorise |

- « Visé » veut dire : cible gardée par l'arme. Au rappel, cette cible reste touchée si l'arme la traverse.
- La règle ne dépend d'aucune liste de mobs : elle marche pour les futures entités.
- C'est un vrai coup du joueur : un golem se défend, un villageois s'en souvient, un animal laisse son butin.
- Un mob non hostile frappé devient un ennemi pendant 10 s, comme pour tout coup du joueur. Il peut donc être traversé et touché pendant ce temps.
- Les supports d'armure ne sont jamais choisis.
- Toucher un mob non hostile fait aussi progresser la maîtrise*.

## Cas limites
- Arme changée, jetée ou cassée en vol : comme aujourd'hui, le vol s'arrête et il n'existe jamais deux fois le même objet.
- Une autre arme prise en main pendant le vol : l'arme qui vole garde sa façon de voler.
- Cible qui se téléporte (Enderman) : suivie si elle reste à portée et visible, sinon lâchée.
- Bouclier de formation : il arrête l'arme, quelle que soit sa largeur. On ne touche personne à travers.
- La compétence déjà apprise, sa place et sa maîtrise sont gardées : son identifiant `guided_flying_sword` ne change pas, seul le nom affiché change.

## Découpage

| Élément | Rôle |
|---|---|
| `data/ctdmod/ctdmod/flying_weapon/<arme>.json` | Une arme : vitesses, virage, largeur, délai, dégâts, posture, gestes, façon de tourner, trace |
| `FlyingWeapon` | Ce fichier, lu par le jeu |
| `FlightAim` | Choisit et garde la cible. Rien d'autre |
| Vol actuel (`SwordFlight`) | Bouge et frappe, avec les nombres de l'arme lancée |
| Dessin actuel (`FlyingSwordRenderer`, `SwordWake`) | Lit la façon de tourner et la trace |

- La façon de voler se compose de trois choix : l'axe et la vitesse de rotation, une arme ou une paire (dos à dos, côte à côte), un trait ou un cercle. **Une nouvelle arme est un fichier, sans code**, tant qu'elle se compose de ces choix.
- `guided_flying_sword.json` garde ce qui est commun : royaume, Qi, portée, maîtrise, angles de visée.
- L'infobulle montre les nombres de l'arme en main ; sans arme, ceux de l'épée.
- Textes français et anglais. « Épées » devient « Armes ».

Réutilisé : `CombatStyles.of` (type d'arme), `Blows.mayHit` et `Blows.shoot`, `LockedSlot`, `ShieldProjectileHandler`, les modèles d'armes déjà en jeu.

## Optimisation
- La recherche large de cible ne se fait que si rien n'est sous le viseur et qu'aucune cible n'est gardée, une fois tous les 2 ticks*.
- La vue vers la cible gardée est vérifiée une fois tous les 5 ticks*.
- Les nombres de l'arme sont lus une fois, au lancer.
- La cible est envoyée aux clients seulement quand elle change. La rotation est calculée par le client.

## Tests
Sans hasard, et seulement sur ce qui change :
- chaque arme part avec son fichier, l'arc est refusé ;
- largeur de la faux, délai des dagues, paire comptée une fois ;
- mob à côté du viseur choisi à 5°, pas à 8° ; hostile préféré à un mob non hostile voisin ;
- cible gardée quand elle bouge, lâchée dans chacun des cas listés ;
- vache visée touchée, vache traversée épargnée, animal apprivoisé et allié épargnés ;
- cible derrière un mur jamais choisie ;
- les tests actuels de l'épée passent toujours.

En jeu : une photo de chaque arme au lancer, en vol, au passage et au retour, en première et en troisième personne.

## Lots
1. La visée, le contour et les mobs non hostiles, avec l'épée.
2. Les fichiers par arme, le katana, la faux et la lance.
3. Les paires : dagues et gantelets.

Images d'abord, validation, puis code. Le lot 1 n'a besoin que d'une image du contour. À commencer après le lot 5 des compétences (Bannière des âmes), qui touche les mêmes fichiers.

## Hors périmètre
Voler debout sur une arme, l'arc, la visée des autres compétences, l'équilibrage final.

## Décidé
**Le verrouillage pendant le vol** (accord de l'utilisateur, 2026-12-26) : quelques lignes de `client/combat/LockOn.java`, le fichier d'un coéquipier, changent pour accepter une main vide quand l'arme de cette main vole. Rien d'autre n'y est modifié.
