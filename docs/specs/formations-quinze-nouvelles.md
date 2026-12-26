# Specs : quinze nouvelles formations

> Le Jade d'invité a depuis été remplacé par la [liste d'invités](formations-ecran-invites-alertes.md).

Validées le 24 décembre 2026. S'appuient sur [la base des formations](formations-base-et-accumulation-qi.md),
[les runes et la durée](formations-runes-et-duree.md) et [les runes élémentaires](formations-runes-elementaires.md).

> Les attentes (Neuf Foudres, Prison, Nirvana, épées géantes) et les tailles maximales ont changé :
> voir [Qi, masquage, tailles et protection](formations-qi-taille-protection.md).

> La consommation des cristaux a changé : les formations à runes consomment aussi, et aucune n'est plus sans durée.
> Voir [Cristaux, Source Spirituelle et aperçu](formations-cristaux-collecte-apercu.md).
> La Prison se ferme maintenant toute seule.

## 1. Objectif

Ajouter 15 formations de combat, de piège, de soutien et de secte. Elles se posent, s'allument et s'alimentent comme
celles d'aujourd'hui. Ce document fixe ce que fait chacune. Elles seront codées par lots, et chaque lot sera validé en jeu
avant le suivant.

## 2. Règles communes

### Qui est un ami ?

Les formations qui attaquent ou piègent ont besoin de savoir qui viser.

- **Ami** : le propriétaire, les joueurs de son équipe Minecraft (`/team`), leurs animaux apprivoisés, et tout joueur qui
  porte un **Jade d'invité** gravé à son nom.
- **Jade d'invité** (nouvel objet, fabriqué avec une émeraude et une ficelle) : un clic droit sur le centre d'une de
  ses formations le grave au nom du propriétaire. Il vaut alors pour toutes ses formations. On peut en graver autant
  qu'on veut et les donner.
- **Ennemi** : les monstres, et les joueurs qui ne sont pas amis si le serveur autorise le JcJ.
- Toute autre créature devient ennemie tant qu'elle attaque un ami, par exemple un loup que l'on a frappé ou un
  Cultivateur errant.
- Les villageois, et les animaux et golems qui n'attaquent aucun ami, ne sont jamais visés.

### Le reste

- Une formation qui a un niveau minimum ne démarre pas en dessous, et l'infobulle le dit.
- Aucune formation ne casse de bloc.
- Deux zones identiques qui se chevauchent ne s'additionnent pas : la plus forte compte.
- « Coût » : temps de cristal brûlé en plus, avec des drapeaux. Rien avec des runes ou une formation permanente.
- Le Lien Mental affaiblit les dégâts, les bonus et les soins, comme aujourd'hui.
- Taille : rayon 3, 5, 8 et 12 selon le niveau, sauf indication contraire.
- Chaque formation a son plan (papier, cristal et l'ingrédient indiqué), son cercle et sa rune centrale. Chaque aspect
  est validé sur image avant d'être intégré.
- **Les 5 runes élémentaires marchent sur les 15 formations.** Leurs effets sont dans le tableau à la fin de chaque
  partie, pour une force de 1. Le reste suit les règles déjà en place : nombre de runes selon le niveau, harmonies,
  conflits, trios et dessin par couches. Un effet en oui ou non ne dépend pas de la force.
- Dans les tableaux, les niveaux sont Débutant, Intermédiaire, Avancé et Grand Maître.

## 3. Combat

### Dix Mille Épées (萬劍陣)

Des épées de Qi tournent au-dessus de la zone et foncent sur les ennemis qui y entrent.

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Épées | 3 | 6 | 12 | 24 |
| Dégâts par épée | 3 | 4 | 6 | 8 |

- Une épée frappe, puis revient en 3 s. Au plus 4 épées visent le même ennemi. Coût : 1 s par coup.
- Elle ne traverse pas les murs. Plan : épée en fer.
- Les épées prennent la couleur des runes élémentaires actives.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Rend 10 % des dégâts en vie au propriétaire, s'il est dans la zone | Enflamme 3 s | Repousse l'ennemi de 2 blocs | Dégâts +25 % | Ralentit de 30 % pendant 2 s |

### Neuf Foudres (九雷陣)

La foudre tombe sur un ennemi de la zone, 9 fois, puis la formation se recharge.

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Dégâts par éclair | 4 | 6 | 9 | 14 |
| Recharge | 60 s | 45 s | 30 s | 20 s |

- Un éclair par seconde, sur un ennemi à ciel ouvert. Un cercle au sol prévient 0,5 s avant : on peut l'esquiver.
- Pendant un orage, la recharge est divisée par 2. Pas de feu au sol, pas de creeper chargé. Coût : 10 s par éclair.
- La recharge commence avec la série et continue formation éteinte : l'éteindre et la rallumer ne sert à rien.
- Plan : bâton de blaze.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Recharge −25 % | Enflamme 4 s | Ralentit de 60 % pendant 2 s | L'éclair saute sur un 2e ennemi à 4 blocs, avec 50 % des dégâts | Dégâts +30 % sous la pluie ou dans l'eau |

### Extermination des Immortels (誅仙劍陣)

Grand Maître seulement. Une épée géante se dresse au milieu de chaque côté, et chacune agit sur tous les ennemis.

| Porte | Effet |
|---|---|
| Nord, Épée qui tue | 6 dégâts toutes les 2 s |
| Est, Épée qui piège | Vitesse −50 %, téléportation impossible |
| Sud, Épée qui perce | Armure 2 fois moins efficace |
| Ouest, Épée qui achève | Dégâts doublés sous 30 % de vie |

- Un ennemi peut faire tomber une épée : 100 points de vie chacune. Elle se relève 60 s plus tard.
- Une épée se frappe à la main ou à distance. L'armure ignorée et les dégâts doublés comptent pour tous les coups reçus
  par l'ennemi, pas seulement ceux de la formation. Éteindre la formation ne relève pas une épée tombée.
- Rayon 12. Coût : le cristal brûle 4 fois plus vite. Une seule par propriétaire.
- Les épées flottent à 3 blocs du sol, au-dessus des emplacements de runes.
- Plan : étoile du Nether.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Les épées tombées se relèvent 30 % plus vite | Épée qui tue : dégâts +25 % | Vie des épées +50 % | Épée qui perce : ignore 15 points d'armure de plus sur 100 | Épée qui piège : 15 points de ralentissement de plus |

### Domaine de Pesanteur (重力領域)

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Vitesse des ennemis | −20 % | −35 % | −50 % | −65 % |
| Hauteur de saut | −30 % | −60 % | Aucun saut | Aucun saut |

- Dès Avancé, les ennemis ne peuvent plus voler ni planer : ils redescendent doucement, sans dégâts de chute.
- Plan : obsidienne.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Des racines immobilisent les ennemis 1 s toutes les 8 s | 1 dégât toutes les 2 s aux ennemis | Ralentissement +10 points | Les tirs ennemis dans la zone perdent 40 % de leur vitesse | Les amis vont 15 % plus vite |

## 4. Piège et illusion

### Labyrinthe des Huit Trigrammes (八卦迷陣)

L'intrus qui essaie de sortir est ramené de l'autre côté de la zone, sauf s'il passe par la bonne porte.

- 8 portes autour de la zone, une seule bonne. Un indice léger la distingue : ses lumières montent, celles des autres
  descendent.
- Elle change toutes les 120, 90, 60 ou 45 s selon le niveau. Après 3 min, l'intrus peut sortir partout.
- Les monstres sont ramenés aussi. Une perle de l'Ender permet de sortir. Coût : 5 s par retour. Plan : boussole.
- Chaque porte couvre un huitième du tour, même pour qui sort par le haut ou en creusant. Sans place libre pour le
  ramener, l'intrus sort. Les 3 min repartent de zéro s'il quitte la zone ou le jeu.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Sortie libre 1 min plus tard | 2 dégâts à chaque retour | La bonne porte change 25 % plus souvent | Une perle de l'Ender a 50 % de chances d'échouer | Indice de la bonne porte 50 % moins visible |

### Brume d'Illusion (幻霧陣)

- Un ennemi dans la zone ne voit qu'à 8, 6, 4 ou 3 blocs. Le propriétaire et ses amis voient normalement.
- 1, 2, 3 ou 5 faux monstres l'attaquent. Lui seul les voit. Ils disparaissent au premier coup, sans blesser ni rien
  laisser.
- Les monstres pris dans la brume perdent leur cible. Ils n'en reprennent une que plus près que leur distance de vue.
- Les faux monstres bougent tous les 2 ticks, au rythme où le joueur reçoit leur position.
- Un faux monstre détruit, à la main ou d'une flèche, est remplacé 10 s plus tard. Plan : membrane de fantôme.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| 2 faux monstres de plus | Un faux monstre détruit brûle l'ennemi 2 s | Ennemis ralentis de 20 % | Les amis voient les ennemis surlignés jusqu'à 16 blocs | Distance de vue des ennemis −25 % |

### Prison des Cinq Éléments (五行牢)

- Un clic au centre enferme pendant 10, 20, 40 ou 60 s les ennemis présents. Recharge : 2 min.
- Un mur transparent bloque leur sortie, leurs perles et nos failles de Téléportation. Tout le monde peut entrer.
- Un boss reste enfermé 2 fois moins longtemps.
- Se déconnecter ne libère pas : le temps reprend au retour. La mort libère. Plan : barreaux de fer.
- Le clic se fait main vide ; accroupi, il éteint la formation, ce qui libère tout le monde. Sans ennemi dans la zone,
  la recharge n'est pas utilisée. Une commande de téléportation libère aussi.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Recharge −25 % | 1 dégât toutes les 2 s aux prisonniers | Durée +25 % | Les prisonniers font 20 % de dégâts en moins | Les prisonniers se soignent 50 % moins |

### Dissimulation (隱匿陣)

Vue du dehors, la base n'existe plus : les étrangers voient le terrain naturel à sa place, même à un pas.

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Hauteur cachée au-dessus du centre | 8 | 16 | 32 | 64 |

- **Tout est caché** dans le carré : murs, lumières, coffres, formations, joueurs, créatures, objets, noms, sons et
  particules. Dessous, la base est cachée jusqu'au fond du monde.
- **À la place** : le relief que le monde avait à cet endroit à sa création, avec la même surface que la
  plupart des blocs voisins.
  Ni arbres ni grottes, sauf avec la rune de Bois.
- Les amis voient toujours tout. Un étranger ne voit la vraie base qu'en entrant dans la zone, à tous les niveaux.
  L'illusion revient 2 s après sa sortie.
- Toucher le bord compte comme entrer : sinon, un mur posé juste au bord bloquerait l'étranger sans qu'il le voie. À
  grande vitesse, en élytres par exemple, la base se révèle une fraction de seconde avant le bord.
- La Dissimulation ne protège pas : on peut entrer par hasard. Un tir de loin touche les vrais murs.
- Les monstres dehors ne repèrent pas les joueurs à l'intérieur.
- Coût : le cristal brûle 2 fois plus vite. Une seule par propriétaire. Plan : œil d'araignée fermenté.

**Comment ça marche.** Le serveur envoie le faux terrain aux étrangers, et le vrai quand ils entrent. Le vrai n'est
jamais envoyé dehors : ni un mod de carte, ni un logiciel de triche ne le reçoit. Un morceau de terrain n'est
renvoyé que lorsqu'un joueur franchit la limite, et le faux terrain n'est calculé qu'une fois.

**Limites.**

- Si le terrain autour a été beaucoup modifié, le raccord peut se voir.
- Une base plus large que la zone (25×25 au mieux) dépasse. Une base plus haute aussi.
- Une carte garde ce qu'un joueur a vu avant l'allumage, ou en entrant.
- La liste des joueurs connectés et le chat ne changent pas.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Quelques arbres et plantes poussent sur le faux terrain | Un ennemi qui entre est surligné 10 s pour les amis | Hauteur cachée +25 % | Les sons de la zone portent 50 % moins loin pour les amis dehors et les monstres | Un ami qui sort reste invisible 5 s |

## 5. Vie et soutien

### Printemps Éternel (永春陣)

Valeurs de votre Google Doc.

| | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Vitesse de pousse | ×2 | ×4 | ×7 | ×10 |

- La terre labourée de la zone reste humide sans eau.
- Agit sur les plantes du jeu de base, avec la même liste que la rune de Bois. Les herbes spirituelles y seront ajoutées
  par l'équipe agriculture. Plan : bloc d'os.
- L'objet de plus de la rune de Métal demande une plante mûre qu'on casse : blé et cultures semblables, verrue du
  Nether, cacao, buisson à baies. Les plantes qu'on peut reposer aussitôt (canne à sucre, cactus) donneraient des objets
  à l'infini.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Pousse +20 % | Les plantes ont besoin de 4 niveaux de lumière en moins | 25 % de chances de ne pas user la terre quand on la piétine | 15 % de chances d'un objet de plus à la récolte | Les bébés animaux grandissent 25 % plus vite |

### Nirvana du Phénix (涅槃陣)

- Un ami qui devrait mourir dans la zone garde la vie : 30, 50, 75 ou 100 % de ses points, et 5 s d'invulnérabilité.
- La formation s'éteint, perd un coin, et la même personne ne peut plus être sauvée pendant 20 min, où qu'elle soit.
- Aucun effet contre le vide ou `/kill`. Pendant une Tribulation, elle sauve la vie mais la Tribulation continue.
- Un totem d'immortalité en main sert en premier. Taille : rayon 2 au plus. Plan : larme de ghast.
- Elle sauve les joueurs, pas les animaux apprivoisés : un loup userait la formation de son maître.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| +20 points de vie rendue sur 100 | 8 dégâts aux ennemis à 5 blocs quand elle sauve quelqu'un | 20 % de chances de ne pas perdre de coin | Attente avant un nouveau sauvetage −25 % | Régénération pendant 10 s après le sauvetage |

### Cœur Serein (靜心陣)

Le jeu n'a pas de « chance de percée » aujourd'hui. La formation aide donc à y arriver par la méditation.

- Chaque minute de méditation sans interruption ajoute 5 % de Qi, jusqu'à +10, +20, +35 ou +50 %. Bouger remet à zéro.
- En méditant dans la zone, la faim ne baisse pas et les effets négatifs du jeu durent 2 fois moins longtemps.
- Se cumule avec l'Accumulation de Qi, sans dépasser ×6 au total. Plan : améthyste.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Le bonus monte 25 % plus vite | Bonus maximum +10 points | Bouger garde 50 % du bonus au lieu de tout perdre | Dégâts reçus en méditant −20 % | Rend 1 point de vie toutes les 4 s en méditant |

### Rivière du Temps (時光河)

- Les fours, hauts fourneaux, fumoirs, alambics et entonnoirs de la zone vont 1,5, 2, 3 ou 4 fois plus vite.
- Liste de blocs dans une étiquette de données. Les machines des autres mods n'y sont pas au départ.
- Au plus 64 machines par formation, pour rester fluide. Coût : le cristal brûle 2 fois plus vite. Plan : horloge.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Cristal consommé −20 % | Combustible des fours −25 % | 16 machines de plus | Vitesse +20 %, mais cristal +30 % | Alambics 25 % plus rapides |

## 6. Secte et interdit

### Grande Protection de Secte (護宗大陣)

Avancé au moins. Elle relie les autres formations du même propriétaire.

- Un clic au centre avec une Pierre de Vide gravée sur une autre formation la relie : 16 en Avancé, 32 en Grand Maître,
  à 128 blocs au plus.
- Les formations reliées puisent dans le cristal de la Protection quand elles n'en ont plus.
- Elles gardent leur pleine force tant que le propriétaire est près de l'une d'elles.
- Quand la Protection s'éteint, les autres continuent seules. Des lignes de lumière montrent les liens. Plan : balise.
- La Pierre de Vide se grave sur le centre de toute formation, allumée ou éteinte, comme pour la Téléportation. Elle est
  utilisée par le lien, qui peut aussi se faire quand la Protection est éteinte. Un second clic avec une pierre gravée sur la même formation retire le lien, et la pierre est gardée.
- Une formation n'a qu'une Protection, et une Protection ne se relie pas à une autre.
- Si le chunk de la Protection n'est pas chargé, une formation reliée sans cristal attend au lieu de s'éteindre.
- Seul le propriétaire voit les lignes, sinon elles mèneraient un étranger à une base cachée.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Cristal des formations reliées −15 % | Dégâts des formations reliées +10 % | Boucliers reliés : +5 points d'absorption | 1 lien de plus | Distance des liens +25 % |

### Œil Céleste (天眼陣)

- Prévient le propriétaire, partout sur le serveur, quand un joueur non ami entre : nom et lieu. Une alerte par joueur et
  par minute au plus.
- Dans la zone, les ennemis invisibles deviennent visibles pour les amis.
- Rayon 8, 16, 24 ou 32. Dès Avancé, elle garde la liste des 10 derniers passages. Plan : œil de l'Ender.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Prévient aussi pour les boss et les pillards | L'intrus est surligné 10 s pour les amis | Rayon +20 % | L'alerte dit ce que l'intrus tient en main | 10 passages de plus dans la liste |

### Sacrifice de Sang (血祭陣)

Intermédiaire au moins. Pas de cristal : elle se nourrit de la vie de son propriétaire.

- Prend 1 point de vie toutes les 5 s au propriétaire, s'il est dans la zone. Jamais sous 2 points de vie : elle s'éteint
  avant. Sans lui, elle s'éteint au bout de 10 s.
- Le propriétaire gagne +30, +50 ou +80 % de dégâts et de Qi en méditant (Intermédiaire, Avancé, Grand Maître).
- Chaque ennemi tué dans la zone lui rend 2 points de vie.
- Pendant ce temps, aucun autre soin de formation n'agit sur lui. Plan : verrue du Nether.

| Bois | Feu | Terre | Métal | Eau |
|---|---|---|---|---|
| Chaque ennemi tué rend 1 point de vie de plus | Dégâts +15 points | Dégâts reçus −10 % | Ignore 15 % de l'armure des ennemis | Vie prise −25 % |

## 7. Limites avec les runes

| Valeur | Limite |
|---|---|
| Ralentissement des ennemis | 80 % au plus |
| Réduction de recharge, de coût ou d'attente | 50 % au plus |
| Pousse des plantes | ×12 au plus |
| Vitesse des machines | ×5 au plus |
| Durée de la Prison | 90 s au plus |
| Attente avant la sortie libre du Labyrinthe | 5 min au plus |
| Gain de Qi, toutes formations réunies | ×6 au plus |

Sans cristal, comme pour le Sacrifice de Sang, les runes ne coûtent rien de plus.

## 8. Cas limites

| Situation | Résultat |
|---|---|
| Le propriétaire est hors ligne | Les monstres sont visés, et les joueurs non amis aussi ; puissance réduite par le Lien Mental |
| Joueur en créatif ou spectateur | Jamais visé |
| Un ami perd son Jade dans la zone | Il devient ennemi 5 s plus tard, avec un message |
| Un ennemi quitte la zone | Les effets s'arrêtent en 1 s |
| Labyrinthe et Prison ensemble | La Prison l'emporte |
| Redémarrage du serveur | Recharges, liens et prisonniers sont conservés |
| Nirvana et Bouclier Céleste | Le Bouclier réduit d'abord, le Nirvana sauve ensuite |
| Étranger dans la zone quand la Dissimulation s'allume | Il voit la vraie base jusqu'à sa sortie |
| Dissimulation éteinte, ou chunk de son centre non chargé | Tout le monde voit la base |
| Deux Dissimulations côte à côte | Chacune cache sa zone, et entrer dans l'une ne révèle pas l'autre |
| Boss | Pesanteur 2 fois plus faible ; Labyrinthe et Brume sans effet |

## 9. Découpage

| Élément | Rôle |
|---|---|
| `formation/FormationFriends` (nouveau) | Dit si une créature est amie ou ennemie |
| `GuestJadeItem` (nouveau) | Jade d'invité |
| Un `FormationEffect` par formation (nouveau) | Réglages et contrat existant |
| Un gestionnaire d'événements par effet (nouveau) | Application, sans connaître les autres formations |
| `Formation` | Champs facultatifs : niveau minimum, vitesse de consommation |
| `FormationManager` | Recherche déjà rapide, réutilisée partout |
| Types d'effets de runes (nouveaux) | Seulement ceux qui manquent ; la plupart changent une valeur, avec le type existant |
| `formation/trap` (nouveau) | Labyrinthe, Brume et Prison |
| `formation/extermination` (nouveau) | Les quatre épées géantes et leur état |
| `formation/protection` (nouveau) | Liens de la Grande Protection |
| `formation/concealment` (nouveau) | Faux terrain, joueurs qui le voient, filtrage des envois |
| Un `FormationCircle` par formation (nouveau) | Dessin, avec les outils actuels |

## 10. Ordre proposé

| Lot | Formations | Pourquoi |
|---|---|---|
| 1 | Dix Mille Épées, Domaine de Pesanteur, Œil Céleste | Posent la règle ami ou ennemi |
| 2 | Printemps Éternel, Cœur Serein, Rivière du Temps | Paisibles, proches de l'existant |
| 3 | Neuf Foudres, Nirvana du Phénix, Sacrifice de Sang | Équilibrage du combat |
| 4 | Labyrinthe, Brume d'Illusion, Prison, Dissimulation | Les plus délicates. La Dissimulation commence par un essai du faux terrain |
| 5 | Extermination des Immortels, Grande Protection de Secte | S'appuient sur toutes les autres |

## 11. Hors périmètre

- Les runes élémentaires sur le Stockage et la Téléportation.
- Les herbes spirituelles, les sectes comme groupes de joueurs, une voie démoniaque.

## 12. Critères de validation

1. Chaque valeur des tableaux est exacte aux 4 niveaux.
2. Aucun ami, villageois ou animal n'est jamais visé. Sans JcJ, aucun joueur ne l'est.
3. Chaque ligne des cas limites est vérifiée.
4. Aucun intrus ne peut rester coincé pour toujours, ni ressortir dans un mur.
5. 100 formations du même type utilisent au plus 1 ms par tick.
6. Les anciennes formations passent toutes leurs vérifications après chaque lot.
7. Les 75 effets de runes sont exacts à force 1, plus haut et plus bas, et chaque limite est respectée.
8. Aucun bloc, coffre, créature ou son de la base cachée n'est envoyé à un étranger hors de la zone : vérifié sur les envois du
   serveur eux-mêmes, y compris quand la base change.
9. Un étranger qui arrive en volant ne se retrouve jamais dans un mur encore caché.
10. Chaque cercle est différent des autres et validé sur image.
