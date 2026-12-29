# Bêtes divines des saisons

Une bête divine par saison. La première est faite : le **Dragon d'Azur**, au printemps (Bois). À venir s'il plaît : Oiseau Vermillon (été, Feu), Tigre Blanc géant (automne, Métal), Tortue Noire (hiver, Eau), puis un objet unique fait des quatre essences.

Paquet `season/beast`, dessin dans `client/season/beast`, modèles faits par `tools/models3d/azure_dragon.py`, icônes par `tools/season_art.py`.

## La venue

- Une fois par printemps, à un moment tiré au sort entre 15 % et 70 % de la saison, à 80-130 blocs d'un joueur (moins si le monde n'y est pas chargé). Il reste un jour.
- `DragonVisits` garde la visite avec le monde (lieu, fin, santé). Le dragon n'est jamais enregistré : il est refait quand le lieu est assez proche d'un joueur.
- Les signes (`AzureSky`) : le ciel devient jade, ses nuages s'enroulent autour du lieu, un cri vient de là-bas.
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

La tête vole ; `Trail` garde ses passages et le corps les suit, des deux côtés (serveur et client). Les virages s'arrondissent et le corps s'écarte de la tête. Huit morceaux (`DragonPart`) reçoivent les coups. Les anneaux trop près de l'œil ne sont pas dessinés.

## Essayer

`/ctd dragon` (devant soi, quelle que soit la saison), `/ctd dragon leave`.

Tous les nombres sont dans `DragonSettings`. L'équilibrage n'a pas encore été essayé par un joueur.
