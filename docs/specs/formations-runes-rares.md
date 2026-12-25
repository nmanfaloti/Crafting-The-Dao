# Specs : runes rares (Foudre, Vent, Ombre, Temps, Âme)

Validées le 24 décembre 2026. S'appuient sur [les runes élémentaires](formations-runes-elementaires.md) et sur
[les quinze nouvelles formations](formations-quinze-nouvelles.md). Sans rune rare, rien ne change.

> Les attentes (Neuf Foudres, Prison, Nirvana, épées géantes) et les tailles maximales ont changé :
> voir [Qi, masquage, tailles et protection](formations-qi-taille-protection.md).

> La consommation des cristaux a changé : les formations à runes consomment aussi, et aucune n'est plus sans durée.
> Voir [Cristaux, Source Spirituelle et aperçu](formations-cristaux-collecte-apercu.md).

## 1. Objectif

Ajouter 5 runes rares, plus difficiles à obtenir que les 5 éléments, sur les 17 formations qui acceptent des runes. Elles
récompensent la progression : elles demandent la maîtrise Intermédiaire et des ingrédients d'exploration.

## 2. Règles

### Les cinq runes

| Rune | Signe | Rôle | Ingrédient, pour une rune | Couleur |
|---|---|---|---|---|
| Foudre | 雷 | Frappe ou immobilise | 4 paratonnerres | Violet |
| Vent | 風 | Repousse, accélère, porte plus loin | 2 bâtons de breeze | Vert clair |
| Ombre | 影 | Cache et aveugle | 1 éclat d'écho | Gris sombre, bord violet |
| Temps | 時 | Prolonge et répète | 2 horloges | Doré |
| Âme | 魂 | Agit sur l'esprit, prévient le propriétaire | 1 larme de ghast | Bleu pâle |

- Elles se tracent comme les autres : pinceau dans une main, ingrédient dans l'autre, au milieu d'un côté du carré.
- Tracer demande la maîtrise Intermédiaire. Un refus (maîtrise ou ingrédient insuffisants) dit pourquoi et ne coûte rien.
- Une rune effacée est perdue avec son ingrédient, comme aujourd'hui.

### Combien à la fois ?

Elles prennent les mêmes 4 emplacements que les éléments. Le nombre total ne change pas.

| Maîtrise | Runes actives en tout | Dont runes rares, au plus |
|---|---|---|
| Débutant | 1 | 0 |
| Intermédiaire | 2 | 1 |
| Avancé | 3 | 2 |
| Grand Maître | 4 | 2 |

- Une formation à runes garde les nombres d'Intermédiaire, même pour un Grand Maître.
- Une rune rare en trop reste éteinte et ne prend pas la place de la rune suivante.
- Chaque rune rare active fait brûler le cristal 10 % plus vite, comme un élément.

### Combinaisons

- Une rune rare n'a ni harmonie ni conflit avec les 5 éléments, et ne change pas leur force.
- Entre elles, elles suivent leur propre cycle : Foudre → Vent → Ombre → Âme → Temps → Foudre. Deux runes voisines sont en
  harmonie : force 1,25 chacune. Les autres paires gardent une force de 1. Il n'y a aucun conflit.
- Les 5 paires en harmonie ont un nom et un emblème secrets, révélés quand le joueur les trouve :

| Paire | Nom |
|---|---|
| Foudre, Vent | Tempête Céleste |
| Vent, Ombre | Pas du Fantôme |
| Ombre, Âme | Nuit des Esprits |
| Âme, Temps | Roue des Réincarnations |
| Temps, Foudre | Éclair Figé |

- Le pouvoir de chaque combinaison est dans les [douze améliorations](formations-douze-ameliorations.md), §5.
- Les éléments ne cachent pas le nom d'une paire, et une rune rare ne cache plus celui d'un trio parfait.

### Mots utilisés dans les effets

- **Ami** et **ennemi** : la règle des quinze formations. Sans JcJ, un joueur n'est jamais un ennemi.
- **Immobilise** : l'ennemi ne peut plus se déplacer ni sauter. Pas plus d'une fois toutes les 5 s par ennemi. Sans effet
  sur un boss.
- **Éclair** : dégâts de foudre sur sa cible seulement. Pas de feu, pas de creeper chargé.
- **Cercle caché** : les ennemis ne voient plus le dessin de la formation. Ils voient toujours le cœur, les drapeaux et
  les runes tracées.
- **Prévient** : message au propriétaire, où qu'il soit sur le serveur. Une fois par minute et par joueur au plus.
- **Écho** : le coup se répète une fois, sans relancer les effets des autres runes.

## 3. Effets

Valeurs pour une force de 1. La force et le Lien Mental multiplient les chiffres. Un effet en oui ou non n'en dépend pas, et
un nombre entier est arrondi vers le bas, avec 1 au moins.

### Bouclier et méditation

| Formation | Foudre | Vent | Ombre | Temps | Âme |
|---|---|---|---|---|---|
| Bouclier Céleste | Éclair de 3 dégâts sur le tireur d'un projectile repoussé, à 32 blocs ou moins | Repousse de 3 blocs un ennemi qui entre, une fois toutes les 10 s | Dôme et cercle cachés | Un ami qui sort garde l'absorption 5 s | Cécité, Obscurité et Nausée n'agissent pas sur les amis dans la zone |
| Accumulation de Qi | Bonus de Qi +60 % pendant un orage | Repousse de 3 blocs les monstres qui approchent d'un joueur qui médite | Les monstres ne repèrent pas un joueur qui médite | Bonus de Qi +30 % à l'aube et au crépuscule | Maîtrise des formations gagnée +25 % |
| Cœur Serein | Le bonus monte 50 % plus vite pendant un orage | Après 1 min de méditation, vitesse +20 % pendant 60 s | Un joueur qui médite depuis 10 s devient invisible | Les effets négatifs s'écoulent 50 % plus vite | Qi gagné en méditant : +5 points de bonus par autre ami qui médite, 4 amis au plus |

### Combat

| Formation | Foudre | Vent | Ombre | Temps | Âme |
|---|---|---|---|---|---|
| Dix Mille Épées | Un coup immobilise 1 s | Les épées reviennent 25 % plus vite | Cercle caché, et épées cachées aux ennemis à plus de 8 blocs | Écho 2 s plus tard, avec 25 % des dégâts | Ignore 20 % de l'armure |
| Neuf Foudres | 2 éclairs de plus par série | Un éclair repousse de 2 blocs | Le cercle qui prévient est 50 % moins visible | Écho 3 s plus tard, avec 25 % des dégâts | Un ennemi tué par un éclair retire 10 % à la recharge en cours |
| Extermination des Immortels | L'Épée qui tue immobilise 0,5 s | Les tirs ennemis dans la zone perdent 40 % de leur vitesse | Épées cachées aux ennemis à plus de 8 blocs | Une épée tombée agit encore 10 s | L'Épée qui achève agit 10 points de vie sur 100 plus tôt (40 % au lieu de 30) |
| Domaine de Pesanteur | Éclair de 4 dégâts sur un ennemi, toutes les 10 s | Attire les ennemis de 1 bloc vers le centre toutes les 2 s | Cercle caché | L'effet dure encore 5 s après la sortie | Les ennemis font 15 % de dégâts en moins |
| Sacrifice de Sang | Un coup du propriétaire ajoute un éclair de 4 dégâts, toutes les 5 s au plus | Le propriétaire va 20 % plus vite | Chaque ennemi tué le rend invisible 3 s | Il garde son bonus 8 s hors de la zone | Chaque ennemi tué lui donne 1 % de son Qi maximum |

### Piège et illusion

| Formation | Foudre | Vent | Ombre | Temps | Âme |
|---|---|---|---|---|---|
| Labyrinthe des Huit Trigrammes | Un retour immobilise 2 s | Les amis vont 20 % plus vite | Un retour donne Cécité 3 s | Un retour bloque perles et chorus 5 s | Prévient quand un joueur ennemi est pris |
| Brume d'Illusion | Un faux monstre détruit immobilise 1 s | Les faux monstres vont 30 % plus vite | Un ami qui entre est invisible 10 s | L'ennemi qui sort voit mal encore 5 s | Un faux monstre inflige 1 dégât, une fois toutes les 2 s au plus |
| Prison des Cinq Éléments | Toucher le mur inflige 2 dégâts, une fois par seconde au plus | Les prisonniers ne peuvent ni voler ni planer | Les prisonniers ne voient qu'à 6 blocs | Les effets positifs des prisonniers s'écoulent 50 % plus vite | Un prisonnier qui meurt rend 4 points de vie au propriétaire, s'il est dans la zone |
| Dissimulation | Éclair de 4 dégâts sur un ennemi qui entre, une fois par minute | Les amis vont 15 % plus vite dans la zone | Un ennemi dans la zone ne voit qu'à 8 blocs | La base reste cachée 60 s quand le cristal est épuisé | Prévient quand un joueur ennemi est à moins de 16 blocs de la zone |

### Vie, soutien et secte

| Formation | Foudre | Vent | Ombre | Temps | Âme |
|---|---|---|---|---|---|
| Printemps Éternel | Pousse +50 % pendant un orage | La récolte va droit dans l'inventaire | Aucun monstre n'apparaît tout seul dans la zone | 50 % de chances que la plante récoltée se replante, avec une graine de la récolte | Les animaux peuvent se reproduire de nouveau 25 % plus tôt |
| Nirvana du Phénix | Un sauvetage immobilise 3 s les ennemis à 5 blocs | Un sauvetage repousse de 6 blocs les ennemis à 5 blocs | La personne sauvée est invisible 5 s | Invulnérabilité +3 s | Sauve aussi les animaux apprivoisés des amis |
| Rivière du Temps | Les fours n'usent pas de combustible pendant un orage | Entonnoirs 50 % plus rapides | Vitesse des machines +20 % la nuit | Vitesse des machines +20 % | Expérience donnée par les fours +25 % |
| Grande Protection de Secte | Éclair de 4 dégâts sur un ennemi qui entre dans une formation reliée, une fois par minute | Recharge des formations reliées −15 % | Cercles des formations reliées cachés | Quand son cristal est épuisé, les formations reliées gardent ses avantages 60 s, une fois toutes les 10 min | Prévient quand un joueur ennemi entre dans une formation reliée |
| Œil Céleste | Éclair de 4 dégâts sur un intrus, une fois par minute | L'alerte est aussi envoyée aux amis connectés | Cercle caché | Dit combien de temps l'intrus est resté, quand il sort | Donne la position de l'intrus toutes les 10 s tant qu'il est dans la zone |

- L'orage compte s'il tonne dans la dimension de la formation. La nuit, l'aube et le crépuscule suivent l'heure de
  l'Overworld ; dans une dimension sans heure, ces effets n'agissent pas.
- Une plante replantée par le Temps donne la récolte normale, moins une graine.
- « Avantages » de la Grande Protection : cristal partagé, pleine force et effets de ses runes.

### Limites

Les limites déjà en place restent les mêmes et comptent aussi les runes rares. En plus :

| Valeur | Limite |
|---|---|
| Armure ignorée par les Dix Mille Épées | 50 % au plus |
| Seuil de l'Épée qui achève | 50 % de vie au plus |
| Recharge retirée par l'Âme aux Neuf Foudres | 50 % de la recharge au plus |
| Bonus de Qi du Cœur Serein | +80 % au plus, runes et amis compris |
| Invulnérabilité du Nirvana | 10 s au plus |
| Dégâts en moins des ennemis | 50 % au plus |

## 4. Apparence

- Les anneaux des 5 éléments remplissent déjà le cercle. Ceux des runes rares **flottent au-dessus du centre**, plus petits,
  à deux hauteurs : on les distingue des éléments au premier regard, et ils ne sortent pas de la zone.

| Rune | Anneau | Autour de la rune |
|---|---|---|
| Foudre | Éclairs brisés qui sautent | Étincelles violettes |
| Vent | Spirales ouvertes, les plus rapides | Souffles vert clair |
| Ombre | Fumée sombre bordée de violet, visible de nuit | Fumée |
| Temps | Cadran à 12 marques, une aiguille qui avance par à-coups | Poussière dorée |
| Âme | Petites flammes bleu pâle | Flammes d'âme |

- Le reste suit le système actuel : signe dans un médaillon, lumière qui relie deux runes en harmonie, emblème des 5 paires,
  teinte du dôme, apparition en 1 s.
- Avec l'Ombre, un ennemi ne voit rien de tout cela sur une formation au cercle caché.
- De près, il voit toujours ce qui l'attaque : les épées et les marionnettes à moins de 8 blocs de lui. C'est aussi vrai
  pour les épées d'une formation dont le cercle est caché par une Grande Protection.
- Un éclair est un trait de lumière violet qui tombe du ciel, court et sans flash plein écran.
- L'aspect est validé sur image avant d'être intégré : les 5 runes, les 5 paires, et des mélanges avec des éléments.

## 5. Infobulle

- Au centre : comme aujourd'hui, avec le nom de la paire trouvée.
- Sur une rune rare : son effet sur cette formation, ou pourquoi elle est éteinte. Une raison s'ajoute : « Trop de runes
  rares pour la maîtrise de cette formation ».

## 6. Cas limites

| Situation | Résultat |
|---|---|
| Tracer sans la maîtrise Intermédiaire | Refus avec un message, rien n'est consommé |
| Pas assez d'ingrédients en main | Refus avec le nombre demandé, rien n'est consommé |
| Rune rare tracée par un ami autour d'une formation d'un Débutant | Elle reste éteinte jusqu'à ce que le propriétaire soit Intermédiaire |
| Trois runes rares | Les deux premières comptent, dans l'ordre nord, est, sud, ouest |
| Deux formations immobilisent ou frappent le même ennemi | L'attente est comptée par ennemi pour l'immobilisation, et par formation pour les éclairs |
| Un ennemi repoussé ou attiré près d'un mur | Il s'arrête au mur, jamais dedans |
| Vent du Bouclier et Prison ensemble | Un prisonnier n'est pas repoussé hors de sa prison |
| Vent de la Prison ou Pesanteur : ennemi qui vole | Il redescend doucement, sans dégâts de chute |
| Ombre de la Brume, de la Prison et de la Dissimulation ensemble | La distance de vue la plus courte compte |
| Joueur rendu invisible par une rune, qui attaque | Il redevient visible |
| Temps de la Dissimulation : centre détruit, ou formation éteinte à la main | La base se révèle tout de suite, comme aujourd'hui |
| Temps de la Grande Protection : éteinte à la main | Pas de prolongation |
| Temps du Labyrinthe : une perle déjà lancée | Elle suit la règle actuelle |
| Âme du Nirvana : animal sauvé | Même attente de 20 min, et la formation perd un coin comme pour un joueur |
| Inventaire plein avec le Vent du Printemps | Le reste tombe au sol |
| Propriétaire hors ligne | Les alertes sont perdues, sauf la liste de l'Œil Céleste |
| Redémarrage du serveur | Les runes sont conservées ; les effets courts en cours (10 s ou moins) sont perdus |

### Précisions trouvées en codant

- L'identifiant de la Foudre est `lightning` : les images `rune_thunder` appartiennent déjà aux Neuf Foudres.
- Un cercle caché reste visible pour un joueur en Créatif ou en Spectateur.
- « Un ennemi qui entre » compte une fois par entrée : rester dans la zone ne déclenche rien de plus.
- Bouclier : la distance du tireur se mesure depuis le point touché sur le dôme.
- Les anneaux flottants ont cinq hauteurs possibles, une par rune rare ; deux au plus s'affichent.
- Un effet « garde ses avantages » s'arrête aussi si la formation s'éteint.
- L'invisibilité d'une rune ne remplace pas une potion plus longue, et attaquer ne retire pas la potion.
- Vent de l'Extermination : un tir ennemi n'est ralenti qu'une fois par zone.
- Âme du Nirvana : l'animal sauvé reçoit aussi les effets des autres runes, et c'est son maître qui est prévenu.
- Vent et Temps du Printemps : seulement quand un joueur casse une plante mûre, pas en cueillant des baies au clic droit.
- Ombre du Printemps : seule l'apparition naturelle est bloquée. Générateurs, raids et patrouilles continuent.
- Cœur Serein : bouger ou attaquer remet à zéro les attentes de 10 s et de 1 min. La vitesse du Vent dure 60 s après la
  fin de la méditation.
- Temps du Cœur Serein : s'ajoute aux effets négatifs déjà deux fois plus courts, et seulement en méditant.
- Foudre de la Rivière : il faut toujours du combustible pour allumer un four éteint. La limite de 50 % de combustible
  économisé ne s'applique pas pendant l'orage.
- Vent de la Grande Protection : agit sur les Neuf Foudres, la Prison et le retour des Dix Mille Épées, pas sur les épées
  tombées de l'Extermination ni sur l'attente du Nirvana.
- Temps de la Grande Protection : elle reste allumée pendant les 60 s sans rien consommer.
- Temps de la Dissimulation : toute la formation continue 60 s, pas seulement le camouflage. Chaque cristal épuisé donne
  de nouveau 60 s. Moins avec un Lien Mental faible.
- Dissimulation : l'éclair, la vue courte, l'alerte et la vitesse des amis comptent sur toute la hauteur cachée.
- Vue courte de la Prison et de la Dissimulation : elle touche aussi les monstres, sauf les boss. Plus la rune est
  forte, plus la vue est courte.
- Âme de la Brume : 1 dégât toutes les 2 s par joueur, quel que soit le nombre de faux monstres.
- Foudre de la Prison : les côtés et le haut comptent comme mur, pas le sol.
- Foudre de l'Œil : jamais un joueur sans JcJ, même s'il est signalé.
- Temps de l'Œil : la durée est dite pour un passage qui a été signalé, donc une fois par minute au plus.
- Âme de l'Œil : la position s'affiche au-dessus de la barre d'objets.

## 7. Découpage

| Élément | Rôle |
|---|---|
| 5 JSON `formation_rune` et 5 JSON `rune_combination` (nouveaux) | Runes, cycle et noms des paires, avec le système actuel |
| `FormationRune` | Champs facultatifs : nombre d'ingrédients, rune rare, maîtrise pour tracer |
| `RuneSupport` | Nombre de runes rares par niveau, dans le JSON de chaque formation |
| `ActiveRunes`, `RuneUse` | Limite des runes rares et sa raison |
| `RuneCombination` | Compare les runes de la même famille seulement |
| `RuneBrushItem` | Nombre d'ingrédients et maîtrise |
| Types d'effets (nouveaux) | Un type par comportement, partagé entre formations : éclair, immobiliser, écho, cercle caché, prévenir, prolonger, valeur selon l'heure ou l'orage |
| Types existants réutilisés | Changer une valeur, ajouter une valeur, repousser, vitesse des amis, ralentir les tirs, invisibilité, soin par ennemi tué |
| `RuneLayers` | Anneaux flottants des runes rares |
| `art/formations/element_textures.py` | Signes, anneaux et emblèmes |

- Une formation ne connaît jamais une rune : elle demande ses valeurs et prévient les effets, comme aujourd'hui.
- Un ajout qui demanderait de modifier une formation passe par une valeur de plus, pas par un cas particulier.

## 8. Extensibilité

- Une autre rune rare, une autre paire ou un autre effet s'ajoutent en données, comme pour les éléments.
- Ingrédients, quantités, maîtrises, nombres par niveau, valeurs et limites sont dans les JSON.

## 9. Ordre proposé

| Lot | Contenu |
|---|---|
| 1 | Les 5 runes, leurs règles et leur dessin ; Bouclier, Accumulation de Qi, Dix Mille Épées, Pesanteur |
| 2 | Neuf Foudres, Extermination, Sacrifice de Sang, Nirvana |
| 3 | Labyrinthe, Brume, Prison, Dissimulation, Œil Céleste |
| 4 | Printemps, Cœur Serein, Rivière du Temps, Grande Protection |

## 10. Hors périmètre

- Tracer une rune rare avec son Qi.
- Des recettes ou objets nouveaux : les ingrédients viennent du jeu de base.

## 11. Critères de validation

1. Sans rune rare, toutes les vérifications actuelles passent sans changement.
2. Les 85 effets sont exacts à force 1 et 1,25, et avec le Lien Mental réduit. Chaque limite est respectée.
3. Les 290 mélanges avec au moins une rune rare donnent les bonnes forces, quels que soient l'ordre et les côtés.
4. Chaque niveau active le bon nombre de runes, rares ou non, avec des runes comme avec des drapeaux.
5. Tracer coûte 1 usure et le bon nombre d'ingrédients ; un refus ne coûte rien.
6. Aucun ami, villageois ou animal n'est visé. Sans JcJ, aucun joueur ne l'est.
7. Chaque ligne des cas limites est vérifiée.
8. Un ennemi ne voit pas un cercle caché, un ami le voit toujours.
9. Les 5 runes, les 5 paires et 10 mélanges avec des éléments sont comparés en image, et tous se distinguent.
10. 100 formations du même type, avec 4 runes, utilisent au plus 1 ms par tick. Le dessin ajoute au plus 0,05 ms par image.
