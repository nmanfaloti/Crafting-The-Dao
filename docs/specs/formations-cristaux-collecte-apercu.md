# Specs : aperçu, cristaux, collecte, Prison automatique et drapeaux discrets

Statut : validée le 24 décembre 2026. S'appuie sur [Qi, masquage, tailles et protection](formations-qi-taille-protection.md) et
[la hauteur des zones](formations-hauteur.md).

## 1. Aperçu de la taille maximale

Clic droit, main vide, sur le cœur ou la rune centrale quand il manque les 4 coins :

- Les 4 drapeaux ou runes s'affichent en transparence, à la distance maximale pour le niveau du propriétaire.
- Dès qu'un coin est posé dans une des 4 diagonales, l'aperçu passe à sa distance et montre la place des autres. Si des coins
  sont posés à plusieurs distances, celle qui en a le plus compte ; à égalité, la plus grande. Un coin déjà utilisé par
  une formation active ne compte pas.
- Le bord de la zone s'affiche aussi, sur toute sa hauteur.
- Un emplacement occupé par un autre bloc, ou sans sol, s'affiche en rouge.
- Le message actuel (« Placez 4 drapeaux… ») reste affiché. Une taille plus petite marche toujours.
- L'aperçu disparaît après 60 s, au clic suivant, à plus de 64 blocs du bord, ou quand la formation s'allume.
- Lui seul le voit. Un seul aperçu à la fois.
- Sans plan dans le cœur, la taille est inconnue : le message demande le plan, comme aujourd'hui.

## 2. Toutes les formations consomment des cristaux

Durée d'un cristal, selon la puissance de la formation :

| Cristal | Débutant | Intermédiaire | Avancé | Grand Maître |
|---|---|---|---|---|
| Mortel | 10 min | 15 min | 20 min | 40 min |
| Terre | 20 min | 30 min | 40 min | 1 h 20 |
| Ciel | 40 min | 1 h | 1 h 20 | 2 h 40 |
| Divin | 1 h 20 | 2 h | 2 h 40 | 5 h 20 |

- **Formations à runes :** elles consomment aussi. Clic droit sur la rune centrale avec des cristaux pour les poser,
  accroupi main vide pour les reprendre. Elles ne sont donc plus gratuites.
- **Fin du « sans durée » :** un cristal Divin de Grand Maître est consommé comme les autres. Pour ne plus poser de
  cristaux, il faut la Source Spirituelle (§3).
- **Sacrifice de Sang :** consomme des cristaux en plus de la vie.
- Les formations plus gourmandes le restent : Dissimulation et Rivière du Temps ×2, Extermination ×4.
- Les runes ajoutées coûtent aussi du cristal aux formations à runes, comme avec des drapeaux.
- Un projectile repoussé par un Bouclier à runes consume 5 s de cristal, comme avec des drapeaux.

### Donner son Qi à la place

- Touche **K** (réglable) en regardant le cœur ou la rune centrale. Rester appuyé donne en continu.
- 10 % de votre Qi de cultivation maximum (pas de la réserve, qui se remplit trop vite) valent un cristal Mortel. Un don toutes les 0,5 s.
- La formation garde au plus l'équivalent de 6 cristaux Mortels donnés en Qi.
- Le propriétaire, son équipe et ses invités peuvent donner. En créatif, c'est gratuit.
- Le Qi donné est brûlé avant les cristaux posés. Il marche allumée ou éteinte.
- Pour la Téléportation avec des drapeaux, le Qi compte comme un cristal Mortel : c'est la portée la plus courte.

## 3. Nouvelle formation : Source Spirituelle (靈源陣)

Elle collecte le Qi de l'air et le donne aux formations de la secte.

- On la relie à la Grande Protection avec une Pierre de Vide gravée, comme les autres. Elle prend un lien.
- Les formations reliées, et la Protection elle-même, utilisent d'abord ce Qi, puis leurs cristaux, puis ceux de la
  Protection.

- **Grand Maître seulement :** il faut ce niveau, un cœur et des drapeaux pour l'allumer.
- Elle alimente en continu 7 formations normales, et garde jusqu'à 1 h de réserve.

- Une formation qui consomme ×2 compte pour deux. La réserve est comptée à pleine collecte.
- **Veine spirituelle dans la zone :** collecte ×1,5.
- **Une zone, une Source :** si deux zones de Source se touchent, seule la plus forte collecte.
- C'est la seule formation sans cristal : elle vit de ce qu'elle collecte.
- Sans lien, elle remplit sa réserve et l'infobulle dit de la relier.
- Elle a son cercle, sa rune centrale, sa page dans le Traité et son plan (papier, cristal, éclat d'améthyste).

Une rune de chaque aspect :

| Rune | Effet | Rune | Effet |
|---|---|---|---|
| Bois | Collecte +15 % | Foudre | Collecte ×2 pendant l'orage |
| Feu | Collecte +25 % le jour | Vent | Collecte +25 % à 100 blocs d'altitude ou plus |
| Terre | Réserve +50 % | Ombre | Collecte +25 % la nuit |
| Métal | Qi pris par les formations reliées −10 % | Temps | Continue 5 min après la perte d'un coin |
| Eau | Collecte +25 % s'il y a de l'eau dans la zone | Âme | Chaque monstre tué dans la zone donne 10 s de Qi |

## 4. Prison des Cinq Éléments automatique

- Allumée, elle se referme seule : un ennemi entré d'au moins 1 bloc est enfermé en 0,5 s, même sans le propriétaire.
- Clic droit au centre : allume ou éteint, comme les autres formations.
- **Coût :** un dixième de cristal Mortel par ennemi enfermé, à la place des 20 % de Qi. La rune du Bois réduit ce coût.
- À la fin du temps, un monstre encore là est enfermé de nouveau, et le coût est repris.
- **Joueur :** toujours 2 min d'affilée au plus, puis 10 s pour sortir. Il est prévenu par un message.
- Le propriétaire est prévenu quand un joueur est enfermé. Amis et invités ne sont jamais enfermés.
- Durées, murs, boss et autres runes ne changent pas.

C'est la seule formation dont l'effet principal demandait un clic au centre. Je ne change donc pas les autres.

## 5. Drapeaux discrets

- Quand la formation s'allume, mât et tissu s'effacent en 1 s jusqu'à 10 % d'opacité. Ils reviennent à l'extinction.
- Même chose pour tous les joueurs. Le drapeau garde sa place : on peut toujours le viser et le casser.
- Un drapeau attaqué redevient bien visible et clignote, comme aujourd'hui.
- Un drapeau partagé par deux formations reste discret tant que l'une des deux est active.
- Le cœur et les runes ne changent pas.

## 6. Cas limites

| Cas | Résultat |
|---|---|
| Formation à runes allumée dans un ancien monde | Reçoit 10 min de cristal, puis s'éteint sans cristaux |
| Formation « sans durée » dans un ancien monde | Se met à consommer ses cristaux Divins |
| Rune centrale cassée | Ses cristaux tombent ; celui entamé est perdu |
| Source éteinte, ou son chunk déchargé | Les formations reliées passent à leurs cristaux. Sans cristal, elles s'éteignent si la Source est éteinte, et attendent si elle est déchargée |
| Grande Protection sans aucun cristal | Il lui faut un cristal ou du Qi pour s'allumer ; ensuite, la Source peut la nourrir seule |
| Formation reliée qui dépense beaucoup d'un coup | Elle s'éteint seule, sans éteindre la Protection |
| Plus de cristal au moment d'enfermer | L'ennemi n'est pas enfermé ; la Prison s'éteint |
| Prison pleine de monstres | 20 prisonniers au plus à la fois, pour ne pas vider les cristaux d'un coup |
| Aperçu dans une zone déchargée | Seule la partie chargée se colore en rouge |

## 7. Extensibilité

- Consommation par niveau, collecte, réserve et coûts sont dans les données, pas dans le code.
- L'aperçu et les drapeaux marchent pour toute formation ajoutée ensuite, sans code en plus.
- L'aperçu réutilise le dessin en transparence des chaudrons.

## 8. Hors périmètre

- Poser les drapeaux tout seul depuis l'aperçu.
- Donner le Qi de la Source aux joueurs ou aux machines.
- Changer la recette des cristaux.

## 9. Ordre de réalisation

1. Aperçu et drapeaux discrets.
2. Cristaux pour toutes les formations.
3. Prison automatique.
4. Source Spirituelle et ses runes.

## 10. Critères de validation

1. L'aperçu montre la bonne taille aux 4 niveaux, avec runes et drapeaux ; les emplacements gênés sont rouges.
2. Chaque case du tableau des durées est respectée, à la seconde près.
3. Toute formation s'éteint sans cristal, sauf la Source.
4. Une Source de Grand Maître alimente 7 formations normales pendant 1 h sans qu'un cristal ne baisse.
5. Un ennemi qui entre est enfermé sans clic, avec le propriétaire absent ; un ami ne l'est jamais.
6. Un joueur retrouve toujours ses 10 s pour sortir.
7. Drapeaux à 10 % d'opacité vérifiés dans le jeu, avec deux joueurs.
8. Le Qi donné remplace les cristaux, sans dépasser la limite, et un étranger ne peut pas en donner.
9. Vitesse mesurée avant et après. Tous les tests existants passent.
