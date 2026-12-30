# Bêtes divines des saisons

Une bête divine par saison. Les quatre sont faites : le **Dragon d'Azur** au printemps (Bois), puis, décrits à la suite, l'**Oiseau Vermillon** en été (Feu), le **Tigre Blanc** en automne (Métal) et la **Tortue Noire** en hiver (Eau). Leurs quatre essences deviennent un objet unique : voir `sceau-des-saisons.md`.

Paquet `season/beast`, dessin dans `client/season/beast`, modèles faits par `tools/models3d/azure_dragon.py` avec `boxes.py`, icônes par `tools/season_art.py`.

## La venue

- Une fois par printemps, à un moment tiré au sort entre 15 % et 70 % de la saison, à 80-130 blocs d'un joueur (moins si le monde n'y est pas chargé). Il reste un jour.
- `BeastVisits` garde la visite avec le monde (lieu, fin, santé). Le dragon n'est jamais enregistré : il est refait quand le lieu est assez proche d'un joueur.
- Les signes (`DivineSky`) : le ciel devient jade, ses nuages s'enroulent autour du lieu, un cri vient de là-bas.
- Des fleurs poussent sous lui (pas si `mobGriefing` est faux).

## La rencontre

Il descend vers qui approche à moins de 40 blocs et tourne autour. Il n'attaque jamais le premier.

- **Offrande** : un plat Céleste, ou une herbe ancestrale de Bois. Il incline la tête vers qui en tient une ; clic droit pour la donner. Récompense : une Essence d'Azur et le **Souffle d'Azur** (4 cœurs de plus, 1 point de vie toutes les 3 s, 3 jours).
- **Combat** : 450 points de vie, +50 % par joueur en plus. Vaincu, il s'incline au lieu de mourir : 2 essences, 6 cristaux terrestres, de l'expérience.

| Art | Signe au sol | Effet |
|---|---|---|
| Plongeon | une bande | 14 dégâts, projette |
| Racines | un cercle sous chaque joueur, 3 puis 5 vagues | 9 dégâts, étourdit 1 s |
| Souffle | un cône | 4 dégâts toutes les 0,4 s, repousse |
| Lotus de Vie, à 66 % et 33 % | trois lotus reliés à lui | le soignent jusqu'à ce qu'on les coupe |

Après chaque art il se repose, la tête à portée. Seul 10 s, il oublie le combat et se soigne.

## Le corps

La tête vole ; `Spine` tire le corps derrière elle, maillon par maillon, des deux côtés (serveur et client). Un maillon tourne peu par rapport au précédent, se redresse et se remet à plat peu à peu, reste au-dessus du sol et s'écarte de la tête. Huit morceaux (`BeastPart`) reçoivent les coups. Les anneaux trop près de l'œil ne sont pas dessinés.

## Essayer

`/ctd dragon` (devant soi, quelle que soit la saison), `/ctd dragon leave`.

Les nombres sont dans `BeastSettings` (communs) et `DragonSettings`. L'équilibrage n'a pas encore été essayé par un joueur.

---

## L'Oiseau Vermillon (été, Feu)

Tout ce qui précède sur la venue, l'offrande et la récompense vaut pour lui (`DivineBeast`, `BeastFight`, `BeastVisits`, `BeastSettings`) ; ce qui lui est propre est dans `VermilionBird`, `BirdFight` et `BirdSettings`. Modèles : `tools/models3d/vermilion_bird.py`.

- **Le signe** : le ciel s'embrase et ses nuages s'ouvrent comme deux ailes de feu (`vermilion_sky`).
- **Sous son vol** : des fleurs rouges, les cultures mûrissent, les feux de camp éteints se rallument (pas si `mobGriefing` est faux).
- **L'offrande** : un plat Céleste ou une herbe ancestrale de Feu. Récompense : une Essence Vermillon et le **Feu Vermillon** (le feu ne blesse plus, +3 dégâts, les coups enflamment, 3 jours).

| Art | Signe au sol | Effet |
|---|---|---|
| Plongeon | une bande | 14 dégâts ; le sol balayé brûle 4 s |
| Pluie de plumes | un cercle sous chaque joueur et trois autour, 5 vagues | 8 dégâts |
| Battements d'ailes | des cercles qui grandissent | 3 anneaux de feu à sauter, 8 dégâts |
| **Œuf de Braise**, à bout de forces | un cercle qui se remplit | 13 s pour briser l'œuf (16 % de sa vie). Sinon il renaît avec 50 %, puis 35 %, puis 20 % de sa vie, et brûle ce qui est à moins de 7 blocs |

Son œuf brisé, il s'incline et laisse son butin.

Essayer : `/ctd bird`, `/ctd bird leave`.

---

## Elles doivent faire peur

Les quatre partagent les mêmes signes, posés dans `flesh.py`, les peintres et `BeastDread` :

- **Regard** : une fente qui brûle au fond d'une orbite noire, sous une arcade basse ; jamais de pupille ronde.
- **Gueule** : entrouverte même au repos, des crocs de longueurs inégales, du feu dans la gorge de l'Oiseau.
- **Couleurs** : corps sombre, une seule teinte vive pour les flammes, la crinière ou le givre.
- **Grandes pièces, dessin en pixels** : dans l'esprit de Twilight Forest, chaque bête est faite de grandes boîtes articulées et de feuilles plates (plumes, crinière, glace) ; le détail est dans la texture, jamais dans des petits cubes. `boxes.py` fait les modèles et `--look image.png` dessine une planche sans lancer le jeu.
- **Anatomie d'abord** : le Tigre a les proportions d'un vrai (petite tête au niveau du dos, cou épais, pattes sous la moitié de sa hauteur) ; ses pattes se posent vraiment au sol (cinématique inverse). Le corps du Dragon est une colonne (`Spine`) : chaque maillon tient au précédent et ne tourne que de 14° ; il ne se plie, ne se casse et n'entre jamais dans le sol.
- **Posture** : le Tigre avance la tête sous les épaules sans quitter sa proie des yeux ; il ne la relève que pour rugir ou s'incliner.
- **Poids** : chaque pas du Tigre et de la Tortue fait trembler la vue, chaque cri aussi (moins loin on est, plus c'est fort, rien après 40 blocs).
- **Effroi** : sous leur regard, les bords de l'écran s'assombrissent et le cœur bat de plus en plus vite. Moitié moins en combat, pour garder les signaux au sol lisibles ; plus rien quand la bête bénit ou s'en va. Suit le réglage « Effets de distorsion » du jeu.

## Le Tigre Blanc (automne, Métal)

Ce qui lui est propre est dans `WhiteTiger`, `TigerFight`, `TigerBlade` et `TigerSettings`. Modèles : `tools/models3d/white_tiger.py`.

- **Le signe** : des nuages pâles, déchirés par quatre grandes griffes ; on voit la nuit au travers le jour, et de l'or la nuit (`white_sky`).
- **Sa marche** : il descend du ciel en courant, puis reste au sol, sous les arbres. Des fleurs blanches et dorées poussent, les baies mûrissent, les citrouilles et les melons donnent leur fruit (pas si `mobGriefing` est faux).
- **L'offrande** : un plat Céleste ou une herbe ancestrale de Métal. Récompense : une Essence Blanche et l'**Acier Blanc** (+8 armure, +4 robustesse, recul réduit de 60 %, attaque 20 % plus rapide, 3 jours).
- **Ses deux manteaux** : blanc en paix, il devient un spectre noir dès qu'il se bat, et ce manteau ne laisse passer que 25 % des dégâts. Seules ses propres lames le brisent : il redevient blanc, donc vulnérable, s'il bondit contre l'une d'elles.

| Art | Signe au sol | Effet |
|---|---|---|
| Pluie de lames | un cercle sous chaque joueur et un autour, 3 vagues (4 sous 50 % de vie) | 9 dégâts ; les lames restent plantées 35 s, 8 au plus |
| Bond | deux lignes et un cercle d'arrivée | 13 dégâts, projette. **Une lame entre les lignes s'allume** : il s'y brise, reste à terre 5 s, et garde son manteau blanc 14 s en tout |
| Griffes | trois entailles en éventail | 9 dégâts ; une seconde volée entre les premières sous 50 % de vie |

Il bondit toujours après avoir planté ses lames.

Essayer : `/ctd tiger`, `/ctd tiger leave`.

---

## La Tortue Noire (hiver, Eau)

Ce qui lui est propre est dans `BlackTortoise`, `TortoiseFight` et `TortoiseSettings`. Modèles : `tools/models3d/black_tortoise.py`.

- **Le signe** : une nuit polaire à toute heure, des aurores, et une carapace dessinée par des étoiles au-dessus du lieu (`black_sky`).
- **Une île qui marche** : on peut monter sur sa carapace, une île à huit pans avec ses pins, sa lanterne et sa glace, en marches d'un demi-bloc après la première : on y monte presque en marchant. Elle emporte qui s'y tient ; en paix, elle l'emmène en promenade.
- **Sous ses pas** : l'eau gèle, la neige se pose, des fleurs bleues et blanches poussent (pas si `mobGriefing` est faux).
- **L'offrande** : un plat Céleste ou une herbe ancestrale d'Eau. Récompense : une Essence Noire et la **Carapace Noire** (+5 cœurs, souffle et nage de tortue, plus de gel, 3 jours).
- **Où frapper** : la carapace laisse passer 10 % des dégâts, la tête 35 %, le serpent 35 % depuis le sol et **100 % si on est monté**.

| Art | Signe | Effet |
|---|---|---|
| Séisme de glace | trois anneaux au sol | des pics sortent d'un anneau après l'autre, 11 dégâts. Puis **elle reste couchée 6,5 s**, ses gradins s'allument en or : c'est le moment de grimper |
| Souffle de givre | un éventail, une ligne épaisse là où il commence | le serpent balaie le sol, 9 dégâts et ralentit ; à sauter. Aller et retour sous 50 % de vie |
| Marée | deux passages dorés | une vague tout autour, 11 dégâts, repousse. Deux vagues sous 50 % de vie |
| Morsure, sur son dos | un cercle qui se remplit | 7 dégâts et ralentit, toutes les 2,3 s |
| Secousse, après 9,5 s sur son dos | les gradins clignotent | 4 dégâts et jette tout le monde à terre |

Elle se couche au moins une fois tous les trois arts.

Les morceaux de la carapace ne sont solides que du côté du joueur ; c'est son jeu qui le déplace avec elle. Le serveur ne sait que qui est dessus (`carries`).

Essayer : `/ctd tortoise`, `/ctd tortoise leave`.
