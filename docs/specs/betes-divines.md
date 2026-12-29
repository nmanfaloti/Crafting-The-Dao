# Bêtes divines des saisons

Une bête divine par saison. Deux sont faites : le **Dragon d'Azur** au printemps (Bois), puis l'**Oiseau Vermillon** en été (Feu), décrit à la fin. À venir : Tigre Blanc géant (automne, Métal), Tortue Noire (hiver, Eau), puis un objet unique fait des quatre essences.

Paquet `season/beast`, dessin dans `client/season/beast`, modèles faits par `tools/models3d/azure_dragon.py`, icônes par `tools/season_art.py`.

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

La tête vole ; `Trail` garde ses passages et le corps les suit, des deux côtés (serveur et client). Les virages s'arrondissent et le corps s'écarte de la tête. Huit morceaux (`BeastPart`) reçoivent les coups. Les anneaux trop près de l'œil ne sont pas dessinés.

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

## Le Tigre Blanc (automne, Métal)

Ce qui lui est propre est dans `WhiteTiger`, `TigerFight`, `TigerBlade` et `TigerSettings`. Modèles : `tools/models3d/white_tiger.py`.

- **Le signe** : des nuages pâles, déchirés par quatre grandes griffes ; on voit la nuit au travers le jour, et de l'or la nuit (`white_sky`).
- **Sa marche** : il descend du ciel en courant, puis reste au sol, sous les arbres. Des fleurs blanches et dorées poussent, les baies mûrissent, les citrouilles et les melons donnent leur fruit (pas si `mobGriefing` est faux).
- **L'offrande** : un plat Céleste ou une herbe ancestrale de Métal. Récompense : une Essence Blanche et l'**Acier Blanc** (+8 armure, +4 robustesse, recul réduit de 60 %, attaque 20 % plus rapide, 3 jours).
- **Son armure** : elle ne laisse passer que 25 % des dégâts. Seules ses propres lames la brisent, s'il bondit contre l'une d'elles.

| Art | Signe au sol | Effet |
|---|---|---|
| Pluie de lames | un cercle sous chaque joueur et un autour, 3 vagues (4 sous 50 % de vie) | 9 dégâts ; les lames restent plantées 35 s, 8 au plus |
| Bond | deux lignes et un cercle d'arrivée | 13 dégâts, projette. **Une lame entre les lignes s'allume** : il s'y brise, reste à terre 5 s, et n'a plus d'armure pendant 14 s en tout |
| Griffes | trois entailles en éventail | 9 dégâts ; une seconde volée entre les premières sous 50 % de vie |

Il bondit toujours après avoir planté ses lames.

Essayer : `/ctd tiger`, `/ctd tiger leave`.
