# Spec : Maîtrise des styles

Statut : **validée et codée le 2026-12-26.** Décisions prises par QCM le 2026-12-26. Complète `combat-styles.md` et `combat-depth.md`. L'affichage en combat est dans `combat-hud.md`.

## Objectif
Donner une raison de rester fidèle à un style : plus on s'en sert bien, plus il s'ouvre. La technique secrète se mérite.

## Décisions

| Sujet | Choix |
|---|---|
| Technique secrète (V maintenu) | Bloquée jusqu'au niveau Maître, y compris dans les mondes actuels |
| Monter de niveau | Remplir la barre du style ; pour Maître et Unité, réussir en plus une épreuve propre au style |
| Rythme | Adepte vers 30 min de combat avec le style, Maître vers 2 h, Unité vers 5 h |
| Dégâts | Ne changent pas avec la maîtrise |

## Comportement attendu
Chaque style appris a sa maîtrise. Elle ne baisse jamais et reste à la mort. Le combat sans style n'en a pas.

| Niveau | Points *(choix par défaut)* | Épreuve | Ce qu'il donne |
|---|---|---|---|
| Initié | 0 | — | Les coups et la technique (V) |
| Adepte | 300 | — | V revient 20 % plus vite |
| Maître | 1200 | oui | La technique secrète (V maintenu) |
| Unité | 3000 | oui | Une technique secrète plus forte |

### Gagner des points *(choix par défaut)*

| Action | Points |
|---|---|
| Vaincre un ennemi | 2 |
| Parade parfaite, contre qui touche, esquive parfaite | 4 |
| Posture brisée, exécution | 6 |
| Vaincre un Cultivateur : Disciple, Expert, Maître | 15, 30, 60 |

- Seul le style utilisé au moment de l'action gagne.
- **Il faut varier** : une action déjà faite parmi les trois dernières rapporte la moitié.
- Un même ennemi rapporte 40 points au plus, sans compter sa défaite.
- Le mannequin et le sac à PV rapportent jusqu'à Adepte, jamais plus, et ne comptent pour aucune épreuve.
- Entre joueurs : rien, pour ne pas pousser à se laisser battre par un ami.

### Épreuves *(choix par défaut)*
- Elle s'ouvre toute seule quand la barre est pleine, sans rien à lancer *(choix par défaut)* : un message l'annonce, et la page du style la décrit. Les points en trop attendent.
- Elle se tente autant de fois qu'on veut, sans rien perdre. Un compteur s'affiche pendant l'essai.
- **Maître** : faisable contre n'importe quel ennemi. **Unité** : contre un Cultivateur Maître.

| Style | Pour Maître | Pour Unité : vaincre un Cultivateur Maître… |
|---|---|---|
| Hirondelle (épée) | 3 esquives parfaites de suite sans être blessé | sans lever sa garde |
| Dragon errant (lance) | Écraser au sol 3 ennemis projetés en l'air, en 2 min | en l'écrasant 3 fois au sol |
| Huit Extrêmes (gantelets) | Briser 3 postures en 1 min | sans esquiver |
| Éclair au Fourreau (katana) | 3 contres de suite sans être blessé | par une exécution, en moins de 90 s |
| Moisson (faux) | Toucher 4 ennemis d'un seul coup, 3 fois | avec au moins deux autres Cultivateurs dans le combat |
| Cent Griffes (dagues) | 20 coups de suite sans être blessé, en 20 s | avec trois exécutions ou postures brisées |
| Lune Tendue (arc) | 8 flèches de suite au but, à 12 blocs ou plus | sans être blessé une seule fois |

### Effet du niveau Unité *(choix par défaut)*

| Technique secrète | Avec Unité |
|---|---|
| Nuée d'Hirondelles | 12 hirondelles au lieu de 8 |
| Le Dragon s'envole | L'onde va jusqu'à 10 blocs au lieu de 7 |
| Corps de Montagne | 8 charges au lieu de 6 |
| Lune Immobile | Pleine en 1 s au lieu de 1,5 s |
| Dernière Moisson | Un champ de 12 blocs au lieu de 9 |
| Sept Ombres | 9 s pour les laisser au lieu de 6 |
| Pluie du Neuvième Ciel | Trois colonnes de lumière |

### Ce que voit le joueur
- **Signe** : chaque style a le sien, entouré de quatre arcs. Un arc doré par niveau atteint ; celui du niveau en cours se remplit.
- **Roue des styles (X)** : le signe, le nom et le niveau de chaque style.
- **Page du style** : touche N, modifiable. Elle occupe presque tout l'écran (92 %), quelle que soit l'échelle de l'interface.
  - En haut, le menu des armes, un carrousel : l'arme choisie est toujours au milieu, dans son anneau doré ; ce sont les autres qui glissent, avec leur nom et leur petite barre de niveau. On clique une arme, une flèche, ou on tourne la molette ; il boucle. Il s'ouvre sur l'arme en main ; une arme sans style appris est grisée. Des flèches près du nom passent d'un style à l'autre quand une arme en a plusieurs.
  - Au centre, le signe en grand, ses quatre arcs et les noms des niveaux ; dessous, le nom du style, son niveau et ses points.
  - À gauche, les deux techniques et l'effet d'Unité. À droite, l'épreuve et ce qui rapporte.
- **Points gagnés** : un petit texte près du signe, par exemple « +6 Posture brisée ».
- **Nouveau niveau** : en haut au centre pendant 3 s, le signe s'illumine et son arc se ferme, avec le nom du niveau ; un son, un éclat sur l'arme. Pour Maître, elle donne le nom de la technique et sa touche.
- **V maintenu trop tôt** : un cadenas sur l'icône et un message ; ni Qi ni repos dépensés.

## Découpage

| Élément | Rôle |
|---|---|
| `combat/mastery/MasteryLevel` | Les niveaux et ce qu'ils ouvrent |
| `combat/mastery/MasteryRules` | Lit `data/ctdmod/ctdmod/combat_mastery/default.json` : points, plafonds, seuils |
| `combat/mastery/Deed` | Le nom d'une action : parade, contre, esquive, posture, exécution, écrasement, défaite… |
| `combat/mastery/Deeds`, `DeedEvent` | Ce que le combat appelle pour signaler une action, et l'événement que la maîtrise écoute |
| `combat/mastery/StyleMastery` | Reçoit les actions, donne les points, fait passer les niveaux |
| `combat/mastery/Trial` | Une épreuve. Deux sortes : `streak` (une action tant de fois, en tant de temps) et `duel` (vaincre un Cultivateur, sous conditions) |
| `combat/style/PlayerStyles` | Retient aussi les points et le niveau de chaque style |
| Le JSON de chaque style | Son signe, ses deux épreuves, sa technique secrète d'Unité |
| `client/combat/mastery/` | Signe, page du style, annonce |

Le combat ne connaît pas la maîtrise : il signale les actions réussies, la maîtrise les écoute.

## Extensibilité
Un autre style : son signe, ses épreuves et son effet d'Unité dans son JSON, sans code. Une condition d'épreuve jamais vue : une classe et une ligne de registre.

## Hors périmètre
Équilibrage des dégâts, pouvoirs des armes divines, maîtrise des Cultivateurs ennemis (un Maître garde sa technique secrète), récompenses en dehors du combat.

## À savoir
Les Cultivateurs n'apparaissent pas encore d'eux-mêmes dans le monde : seulement par œuf ou commande. En survie, **le niveau Unité restera hors d'atteinte tant que leur apparition naturelle n'est pas faite.**

## Critères de validation
- Tests, sans hasard : points par action, moitié pour une répétition, plafonds par ennemi et par mannequin, rien entre joueurs, technique secrète refusée avant Maître sans rien dépenser, une épreuve réussie et une ratée par style, points gardés à la mort, anciennes sauvegardes lues.
- Commandes, où `all` vaut pour tous les styles : `/ctd dev style <style|all>` apprend, `/ctd dev forget <style|all>` retire le style et sa maîtrise, `/ctd dev mastery <style|all> <niveau> [points]` donne un niveau.
- En jeu : on comprend sans explication pourquoi V maintenu ne marche pas encore, et comment y arriver.
