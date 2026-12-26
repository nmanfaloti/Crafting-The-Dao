# Réussir les animations, les modèles et les effets

Un bon coup se lit dans l’élan, disparaît dans la coupe et se retient par la pose de fin. Presque toutes les corrections demandées en jeu reviennent à une de ces trois parties ratée.

Voir aussi : [les armes en chiffres](armes.md) · [combat, Qi et clashs](qi-et-clashs.md)

## Animations

### Les trois temps d’un coup

| Temps | Durée pour un coup léger | Ce qu’il doit montrer |
| --- | --- | --- |
| Élan | 0,1 à 0,3 s | Le corps se tord loin du coup, bas et plié |
| Coupe | 0,1 à 0,2 s | Presque invisible, une trace la montre |
| Pose | 0,3 à 0,6 s | Basse, large, immobile, lame dans le prolongement du bras |

Les temps viennent de vidéos regardées image par image, puis réglés en jeu.

### Les règles du corps

1. **Le corps mène, l’arme suit.** Les hanches partent d’abord, puis le buste, le bras, et le poignet lâche la lame en dernier.
2. **Le tranchant va dans le sens du mouvement.** Une lame coupe, elle ne tape pas à plat.
3. **La main suit l’arme.** Le poing reste sur le manche, à la première comme à la troisième personne.
4. **La main libre a un rôle.** Elle tient le manche, équilibre à l’opposé de la lame, vise ou tient le fourreau.
5. **Les pieds portent le coup.** Genoux pliés, un pas ou un appui à chaque frappe. Un corps droit paraît raide.
6. **L’arme reste devant pendant l’attaque.** Des lames en arrière au moment du choc font croire que le coup ne touche pas.
7. **Chaque coup part d’où finit le précédent.** Droite à gauche, puis retour : pas de saut entre deux poses.
8. **Rien ne tremble.** Une pose tenue est vraiment immobile.

### Le style des coups

- Viser le spectacle : grands arcs, sauts, frappes au sol, tours complets. Les petits estocs prudents d’escrime ne plaisent pas.
- Le combat sans style reste sobre, pour que les styles appris se démarquent.
- Chaque arme a une idée simple : l’épée enchaîne, le katana attend puis coupe une fois, la faux entraîne son porteur, les dagues collent à la cible.
- Un tour sur soi reste rare. Répété, il ne surprend plus.

### Première et troisième personne

Le geste est le même et au même instant, mais il n’est pas cadré pareil.

- À la première personne, les mains sont remontées et éloignées, sinon la moitié du coup se passe sous l’écran.
- Un salto ne fait pas tourner la vue : la tête reste sur l’ennemi.
- Rien ne doit cacher la cible : bras fins pour deux armes, arme sur le côté.
- Rien ne flotte : un objet que personne ne tient ne doit pas se voir. C’est le défaut de l’étui du katana signalé en jeu.

### La méthode

1. Regarder des références : arts martiaux filmés, démos d’animation, jeux. Noter les temps, pas seulement les poses.
2. Écrire le coup en moments clés dans `tools/models3d/combat_<arme>.py` : rotation du buste, place des poings, direction de la lame, pieds.
3. Laisser le squelette (`combat_rig.py`) calculer coudes et genoux. Ce sont les articulations qui bougent, donc un bras ne prend jamais une forme impossible.
4. Générer les fichiers à 60 images par seconde, puis accorder les ticks du style. Un test vérifie que les deux correspondent.
5. Regarder en images, de côté et à la première personne, tous les 2 ticks. Puis essayer en jeu.

## Modèles d’armes

Une arme mortelle est sobre et sculptée : on la reconnaît à sa silhouette, pas à ses décorations.

### Forme

- **La silhouette d’abord.** La faux a demandé plusieurs versions pour un seul angle : un coude de 28° se voyait trop, 15° est validé.
- **Rien d’inutile.** Hache, pointe arrière et version noire de la faux ont été refusées.
- **Des arêtes nettes, des courbes lisses.** Une lame a un dos, un tranchant et une épaisseur. Des facettes à aplats font « cartoon ».
- **De vraies proportions en main.** L’arme se juge tenue par le personnage, pas seule sur fond vide.

### Matières

- Une petite liste commune : acier, tranchant, fer, laiton, cuir, bois, cordon, crin, laque. Les armes d’un même rang se ressemblent ainsi sans effort.
- L’usure et les reflets viennent du shader. Pas de pixels isolés ni de veines rouges.
- Le style pixel (16 par bloc) vaut pour les blocs et les objets posés, pas pour ces armes.

### Technique

- Chaque arme est une classe (`PlainKatana`, `PlainScythe`…) qui décrit ses surfaces par des courbes. Les outils communs sont dans `PlainWeapon`.
- Les modèles sont construits à part du jeu puis gardés par la carte graphique, donc pas de ralentissement en combat.
- L’arme donne sa propre silhouette aux effets. Sans cela, la flamme formait une boule sur l’arc et sortait de la lame courbe du katana.
- Une arme qui se déforme a plusieurs formes prêtes : l’arc en a 17 selon la tension de la corde.

### Valider un modèle

Montrer plusieurs versions côte à côte, hors du jeu, avant d’intégrer. Pour le style des armes, la comparaison a montré que l’original restait le meilleur.

## Effets

Un effet montre le chemin de l’arme ou le choc, jamais autre chose. Entre deux coups il n’y a rien : c’est ce vide qui fait ressortir le suivant.

### Les règles

1. **La trace suit exactement la lame.** Un trait qui part ailleurs se voit tout de suite et paraît collé par-dessus.
2. **Un coup, une trace.** Le katana en laissait deux sur ses coups chargés, c’était une erreur.
3. **Vif, puis il se défait.** La trace naît large et claire, puis finit en fils fins en 0,25 à 0,35 s.
4. **Lisse, jamais pixelisé.** Le style pixel ne concerne pas les shaders.
5. **La taille suit l’importance.** Discret pour un coup léger, grand pour une technique, immense pour une technique secrète.
6. **Les signaux passent avant le spectacle.** L’éclat rouge ou doré d’un ennemi doit toujours rester lisible.
7. **Éviter les tourbillons.** Trop vus. Préférer une forme qui a un sens : lune, dragon, hirondelles, mâchoire.

### La signature de chaque arme

| Arme | Trace | Sur la cible |
| --- | --- | --- |
| Épée | Large nappe translucide | Entaille blanche dans le sens du coup |
| Lance | Nappe, sol fendu | Éclat de perforation |
| Gantelets | Deux traits fins, onde d’air, sol fendu | Choc blanc |
| Katana | Un seul fil très brillant | Blessures qui s’ouvrent en retard |
| Faux | Très grand arc, terre soulevée | Grande entaille |
| Dagues | Fils parallèles, une traînée par main | Coupes croisées ouvertes ensemble |
| Arc | Flèche, cercle d’air au départ | Éclat à l’impact |

### Donner du poids

- Sur les grands coups : court arrêt des deux corps, légère secousse, son grave. Seulement à l’image, le serveur ne s’arrête pas.
- Assombrir le jour juste avant une technique secrète la rend plus forte que d’ajouter de la lumière.
- Secousses, flash et assombrissement suivent les options d’accessibilité.
- Le sol fendu et l’herbe coupée ne sont que des images : aucun bloc ne change.

## À vérifier avant de livrer un coup

- [ ] On comprend le coup sur trois images : élan, contact, pose
- [ ] Le tranchant mène pendant toute la coupe
- [ ] Les deux mains sont à leur place, de près comme de loin
- [ ] Une seule trace, posée sur la lame
- [ ] La cible reste visible à la première personne
- [ ] Aucun objet ne flotte ni ne tremble
- [ ] La flamme épouse l’arme, au repos et pendant le coup
- [ ] Contre, fins, coups en l’air et exécution ont été regardés aussi
- [ ] Les ticks du style et de l’animation correspondent (test automatique)
- [ ] Un second joueur voit le même geste
