# Spec : nouvelles épées volantes et nouveau pilotage

Statut : **validée le 2026-12-30**, épée divine redessinée et validée le même jour. Complète la partie 3 de `cultivation-gains-et-vol.md`. Les nombres marqués * sont des valeurs par défaut, réglables en JSON.

## Objectif
Des épées de la même famille que les autres armes du mod, dans l'esprit des manhua. Un vol qu'on pilote vraiment : on tourne, on penche, on pique, et on sent la vitesse.

## État actuel
- Les épées volantes sont faites de cubes, alors que les autres armes sont sculptées (lame, garde, manche tressé, pompon).
- L'épée pivote d'un coup avec le regard et reste toujours à plat. Trois fils de lumière sont le seul effet.

## 1. Les quatre épées
Sculptées avec les mêmes outils que les armes du mod, et assez larges pour s'y tenir debout. Elles remplacent les anciennes partout : posées, en vol, en main et dans l'inventaire.

| Grade | Dessin |
|---|---|
| Mortel | acier et bronze, garde en nuages, manche en cuir, anneau, pompon rouge |
| Terrestre | cœur de jade, constellation sur la lame, garde en feuilles de bambou, manche en bambou, pompon vert |
| Céleste | rivière d'azur dans la lame, garde en ailes de grue, deux pompons bleus |
| Divin | d'après la troisième épée d'une planche de modèles choisie par l'équipe : longue lame fine en acier blanc, ouverte en deux pointes à la garde, ligne d'or au milieu, garde d'or en flammes avec deux cornes, manche ivoire cerclé d'or, pommeau d'or ouvragé ; pas de pompon |

## 2. Le pilotage
- **Tourner** : l'épée suit le regard à son rythme, au lieu de pivoter d'un coup. Le viseur reste libre et immédiat : on peut viser d'un côté pendant que l'épée finit son virage.
- **Vitesse de virage** selon le grade* : 130, 160, 190, 225 degrés par seconde.
- **Pencher** : l'épée et le cavalier s'inclinent dans le virage, jusqu'à 50°* environ. Plus on va vite, plus on penche.
- **Virage serré** : il fait perdre de la vitesse, jusqu'à 40 % environ au plus serré. Une grande courbe n'en coûte presque pas. Une part de l'élan* (45 %) tourne avec l'épée.
- **Monter et piquer** : en avançant, l'épée suit aussi le regard vers le haut et le bas, jusqu'à 60°*. Un piqué à 45° finit environ 25 %* plus vite, une montée à 45° environ 18 %* moins vite. Entre −8° et +8°* elle reste à plat.
- **Élan** : 1,5 s pour approcher de la vitesse maximale. Sans touche, elle glisse et ralentit doucement. Reculer freine fort : presque arrêtée en 1 s.
- **Inchangé** : gauche et droite glissent sur le côté, sauter monte, la touche de sprint descend, les vitesses de chaque grade, le Qi, les compétences en vol.

## 3. Les effets
- **Traînées** : une derrière l'épée, deux au bord de la garde. Elles s'allongent et brillent dans les virages, à la couleur du grade. Le Mortel ne déplace que de l'air.
- **Vent** : de fins traits blancs qui filent autour du joueur, plus nombreux avec la vitesse, jamais près du viseur.
- **Vue** : le champ de vision s'élargit jusqu'à +22 %* et l'horizon penche un peu dans les virages, 8°* au plus. Les deux suivent le réglage du jeu « Effets de champ de vision » : à 0 %, ils disparaissent.
- **Son** : un souffle de vent qui monte avec la vitesse.
- **Ras du sol** : poussière soulevée, ou gerbe d'eau au-dessus de l'eau.
- Les autres joueurs voient l'épée pencher et les traînées. Le vent, la vue et le son ne sont que pour le cavalier.

## Découpage
- `client/forge/weapon/FlyingSword` : les quatre sculptures. `FlyingSwords` : leur dessin en main, au sol et en vol. Chez un coéquipier, une ligne dans `WeaponLook` pour les inscrire, et deux mots `private` retirés dans `WeaponClient` pour les tenir comme les autres épées.
- `cultivation/flight/Steering` : le calcul du virage, de l'élan et du piqué, sans dépendre de l'entité.
- `flying_artifact/sword.json` : un bloc `handling` avec toutes les valeurs du pilotage.
- `client/forge/weapon/SacredLight` et les shaders `sacred_blade` et `sacred_halo` : la lumière de l'épée divine. Toutes les 2,6 s, une vague de lumière remonte la ligne d'or de la garde à la pointe ; de fines rivières dorées coulent dans l'acier, un reflet traverse la lame et un halo doré suit son contour. L'épée céleste n'a qu'une petite aura bleue, plus étroite (0,09 bloc au lieu de 0,13) et presque deux fois plus faible, le long de la lame seulement : rien autour de la garde. L'éclat de chaque grade se règle dans `SHINING`, dans `FlyingSwords`.
- `cultivation/flight/Handling` : les valeurs du pilotage. `Leaning` : l'inclinaison vue par tous.
- `client/cultivation/flight` : `Wake` (traînées, refait), `Wind` (traits et son), `FlightView` (champ et horizon), `Skimming` (ras du sol).
- À plus de 20 blocs, chaque épée est dessinée avec un modèle allégé (5 à 7 fois moins de triangles), sculpté depuis le même : les détails plus petits qu'un point de l'écran sont retirés. À la longue-vue, le modèle complet revient.
- Supprimés : les anciens modèles en cubes, leurs textures et la partie du script qui les fabrique. La pose du cavalier reste, dans `tools/models3d/flying_rider.py`.

## Extensibilité
Un autre artefact volant a son propre bloc `handling` : une gourde lourde ou une feuille vive se règlent sans code.

## Hors périmètre
Tonneaux et figures, accélération contre du Qi, collisions qui blessent, passagers.

## Critères de validation
Sans hasard : l'épée ne dépasse pas sa vitesse de virage ; elle finit dans la direction du regard ; un virage serré ralentit, une ligne droite atteint la vitesse prévue ; piqué plus rapide, montée plus lente ; freinage ; regard presque droit = vol à plat ; formation qui interdit le vol = descente à plat. En jeu : images des quatre grades, d'un virage, d'un piqué, de la première personne avec le viseur libre, de l'objet en main et dans l'inventaire.
