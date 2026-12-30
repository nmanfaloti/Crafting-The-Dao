# Spec : ce que donne la cultivation, et le vol

Statut : **validée le 2026-12-30**, partie 3 comprise (monture à poser). Depuis, les compétences sont permises en vol, à la demande de l'équipe. À la fin, une partie du Google Doc reprendra toutes les valeurs pour le rééquilibrage. Les nombres marqués * sont des valeurs par défaut, réglables en JSON.

## Objectif
Chaque palier rend le joueur plus fort : vie, dégâts, vitesse et Qi. Au royaume 4 il vole sur un artefact volant, au royaume 8 il vole seul.

## État actuel
- Les royaumes 2 à 11 ont déjà chacun un pouvoir (dégâts physiques −20 %, saut boosté, minerais visibles…). Ils ne changent pas.
- Aucun royaume ne donne de vie, de dégâts ni de vitesse. Les paliers (Early, Mid, Late, Peak) ne donnent rien.
- La réserve de Qi grandit (100 au royaume 3, +25 par royaume), mais elle ne permet pas encore plus de lancers : une compétence coûte une part de la réserve. À 6 %, elle se lance 16 fois au royaume 3 comme au royaume 14.
- Aucun objet du mod ne permet de voler. Le mod a déjà quatre grades, avec leurs couleurs : Mortel, Terrestre, Céleste, Divin. Les cristaux spirituels existent dans les quatre.

## 1. Gains à chaque palier

| Royaume (au début) | Vie totale* | Dégâts des armes et des poings* | Vitesse à pied* |
|---|---|---|---|
| 1 | 20 | – | – |
| 2 | 24 | +5 % | +2 % |
| 3 | 28 | +10 % | +4 % |
| 4 | 34 | +15 % | +6 % |
| 5 | 40 | +20 % | +8 % |
| 6 | 46 | +25 % | +10 % |
| 7 | 54 | +30 % | +12 % |
| 8 | 62 | +35 % | +14 % |
| 9 | 70 | +40 % | +16 % |
| 10 | 80 | +45 % | +18 % |
| 11 | 90 | +50 % | +20 % |
| 12 | 100 | +55 % | +22 % |
| 13 | 110 | +60 % | +24 % |
| 14 | 120 | +65 % | +26 % |

- Entre deux royaumes, chaque palier donne un quart de l'écart. Les paliers du royaume 14 continuent au même pas : 127,5 de vie au dernier.
- La vie gagnée arrive remplie. Perdre un palier retire ses gains.
- **Récupération** : à partir du royaume 2, 0,5 %* de la vie maximale par seconde, après 10 s* sans prendre ni donner de coup. Sans elle, une grande barre de vie serait très longue à remplir.
- Les dégâts des compétences ne changent pas : elles ont déjà leur maîtrise.
- À chaque palier, un message court dit ce qui a été gagné. La page de cultivation montre les totaux et les gains du royaume choisi.

## 2. Réserve de Qi
- Elle grandit aussi à chaque palier : +6,25* au lieu de +25 d'un coup au royaume suivant.
- Les coûts en pourcentage ne changent pas ici. L'équipe les passera plus tard en nombres, avec tout l'équilibrage : c'est là qu'une grande réserve permettra plus de lancers.

## 3. Voler sur un artefact volant (royaume 4)
Un nouvel objet, l'**épée volante**, qui ne sert qu'à voler : ce n'est pas une arme. Elle existe en quatre grades, chacun avec son dessin et la couleur de son grade.

| Grade | Vitesse au royaume 4* | Royaume 8 | Royaume 14 | Recette* |
|---|---|---|---|---|
| Mortel | 8 blocs/s | 10,6 | 14,4 | épée en fer, 2 plumes, 4 cristaux mortels |
| Terrestre | 11 | 14,5 | 19,8 | la Mortelle, 4 cristaux terrestres |
| Céleste | 15 | 19,8 | 27 | la Terrestre, 4 cristaux célestes, 1 Pierre de Vide |
| Divin | 20 | 26,4 | 36 | la Céleste, 4 cristaux divins, 1 Éclat d'étoile |

Vitesse = vitesse du grade × (1 + 8 %* par royaume au-dessus du 4). Repères : courir fait 5,6 blocs/s, le vol créatif 10,9, et 21,8 en sprintant.

L'artefact est une **monture** : un objet dans l'inventaire, ou posé dans le monde, jamais les deux.

- **Poser** : clic droit sur un bloc avec l'objet en main. L'artefact quitte l'inventaire et flotte juste au-dessus du sol. Tout le monde le voit.
- **Monter** : clic droit dessus. **Descendre** : s'accroupir, comme sur un cheval ; l'artefact reste sur place.
- **Reprendre** : accroupi, clic droit dessus. Il revient dans l'inventaire avec son grade et son nom ; si l'inventaire est plein, il tombe aux pieds du joueur.
- **Raccourci** : la touche « ; » (AZERTY, réglable) pose le meilleur artefact de l'inventaire et monte dessus d'un coup. Sur l'artefact, elle fait descendre et le range.
- **Rappeler à distance**, quand l'artefact est posé quelque part :
  - « ; » le fait **revenir vers le joueur** : il arrive en volant et s'arrête à côté de lui, prêt à être monté. **Si le joueur est en l'air** (il tombe ou vole), l'artefact vient deux fois plus vite, juste sous ses pieds, et le prend dessus sans clic. S'il ne peut pas monter (royaume, Qi, étourdi), l'artefact vient sans le prendre et dit pourquoi. S'il est à plus de 64 blocs*, il apparaît à cette distance et finit le trajet en volant.
  - **Maj + « ; »** le range **directement dans l'inventaire**, sans attendre.
  - Les deux marchent à toute distance, même si la zone n'est pas chargée ou si le joueur a changé de dimension. Gratuit, sans temps d'attente.
- **Un seul artefact posé à la fois** par joueur : en poser un autre range le premier. La touche sait ainsi toujours lequel rappeler.
- **Propriétaire** : celui qui l'a posé. Lui seul peut monter dessus, le reprendre ou le rappeler. Personne ne peut le casser ni le voler.
- **Laissé seul** : il ne disparaît jamais et reste après un redémarrage. En l'air, il descend doucement jusqu'au sol. Dans le vide, il revient à son propriétaire, ou à sa prochaine connexion.
- **Conduite** : il va où le joueur regarde ; sauter fait monter, la touche de sprint fait descendre, car s'accroupir fait quitter la monture. Léger élan, sprinter n'accélère pas.
- **Qi** : 1,25 Qi* par seconde pendant qu'on est dessus, un nombre et non un pourcentage. Une réserve pleine tient 100 s au royaume 4, 180 s au royaume 8, 300 s au royaume 14. À 10 % de réserve, un avertissement ; à zéro, l'artefact descend doucement avec son cavalier.
- **Compétences** : permises dessus, avec les mêmes coûts. Celles qui déplacent le lanceur emmènent l'artefact. Attaques à l'arme, garde et flammes restent interdites : c'est l'avantage du royaume 8. Le Départ de l'âme demande toujours d'avoir les pieds au sol.
- **Chute** : étourdi, scellé ou à la posture brisée, le cavalier est jeté à bas et la chute fait mal. S'il descend en l'air de lui-même, il tombe lentement et sans dégâts. Dans l'eau, il descend de l'artefact, qui flotte à la surface. S'il meurt, l'artefact reste où il est. S'il quitte le jeu en vol, il revient dessus, au même endroit.
- Sous le royaume 4, on peut le poser mais pas monter : il refuse et dit pourquoi. L'infobulle montre le grade, la vitesse au royaume du joueur et le coût en Qi.

## 4. Voler sans artefact (royaume 8)
- Double saut, comme en créatif. Gratuit, sans limite de durée.
- Vitesse : 10,9 blocs/s, +5 %* par royaume au-dessus du 8, doublée en sprintant.
- On peut se battre et lancer des compétences comme aujourd'hui en vol créatif.
- Un bon artefact reste plus rapide pour voyager.

## 5. Ce qui interdit de voler
Les formations qui bloquent le vol (Pesanteur, Prison, rune Vent) s'appliquent aux deux vols : l'artefact y descend au sol. Rien pendant la Tribulation, la méditation ou un mini-jeu.

## Conséquence sur la Tribulation
Elle fait 38 dégâts au passage du royaume 10. Avec 77 de vie au lieu de 20, elle deviendrait facile. Proposition : ses dégâts sont multipliés par vie maximale / 20, donc sa difficulté reste la même.

## Découpage
- `data/ctdmod/ctdmod/cultivation/gains.json` : la table des gains, lue par `cultivation/RealmGains`.
- `data/ctdmod/ctdmod/flying_artifact/sword.json` : le modèle, la vitesse de chaque grade, le coût en Qi. Registre `FlyingArtifact`.
- `items/cultivation/FlyingArtifactItem` : l'objet, son grade (composant `grade` existant), son infobulle. Quatre recettes.
- `cultivation/BodyGains` : pose les attributs, seulement quand le palier change, à la connexion et à la réapparition.
- `cultivation/Recovery` : la récupération, vérifiée une fois par seconde.
- `cultivation/flight/FlyingMount` : l'artefact posé, une entité. L'objet lui-même est gardé dans les données du propriétaire : un rappel de loin ne peut ni le perdre ni le doubler, et l'ancienne entité s'efface dès que sa zone se charge. `MountRecall` : la touche.
- `cultivation/flight/RealmFlight` (seul) : passe par l'attribut de vol de NeoForge, qui cohabite avec le mode créatif et les autres mods.
- `client/cultivation/flight` : le dessin de l'artefact posé ou monté, la pose debout, la traînée, la touche. Première personne : rien devant le viseur.
- Modifiés : `ReserveQi`, la page de cultivation, les textes, et `EpreuveTribulation` pour une ligne.

`ReserveQi`, la page de cultivation et `EpreuveTribulation` viennent d'un coéquipier : à le prévenir.

## Extensibilité
Une autre forme d'artefact volant (gourde, feuille, bateau) s'ajoute par un fichier JSON et son modèle. Un nouveau gain par royaume s'ajoute dans la table.

## Hors périmètre
Passage des coûts de Qi en nombres : plus tard, avec l'équilibrage. Pouvoirs des royaumes 12 à 14, autres formes d'artefacts, passagers, combat sur l'artefact, renforcement des ennemis selon le royaume, vol des Cultivateurs.

**À surveiller** : les ennemis ne grandissent pas avec le joueur. Un maître a 60 de vie, un chef de secte 400. Au-delà du royaume 10, ils seront plus faciles.

## Critères de validation
Sans hasard : gains exacts à chaque palier, montée, perte et réapparition ; réserve de Qi à chaque palier ; vitesse selon le grade et le royaume ; recettes ; choix du meilleur grade ; Qi du vol et arrêt à zéro ; refus sous les royaumes 4 et 8 ; poser, monter, reprendre ; rappel vers soi et dans l'inventaire, de près, de loin, zone non chargée et autre dimension ; un seul posé à la fois ; inventaire plein ; un autre joueur ne peut ni monter ni prendre ; artefact gardé après un redémarrage, jamais en double ; arrêts (étourdi, scellé, formation) ; mode créatif jamais retiré. Images des quatre épées et du vol montrées avant de coder l'effet.
