# Gardiens des herbes fortes

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.herb.guardian`, nombres dans `GuardianSettings`, tests dans `GuardianGameTests`.

Une herbe sauvage est forte si elle est Mature ou Ancestrale, ou si elle donne une constitution. Une bête naît alors avec elle,
quand le monde se génère. Une herbe plantée par un joueur n'a pas de gardien.

| Gardien | Herbes | Sa morsure |
|---|---|---|
| Tigre Blanc | Ginseng, Gingembre Millénaire, Datura de Lune | bondit et repousse |
| Serpent de Jade | Rosée, Champignon de l'Ombre, Brise-Cœur, Aconit | empoisonne |
| Loup de Givre | Fleur d'Âme de Glace | ralentit et gèle, bondit |
| Qilin de Foudre | Fruit de l'Essence de Foudre | 25 % de chances de figer |
| Lion de Braise | Gingembre de Sang Primordial | enflamme ; ne craint pas le feu |

- Force selon l'herbe : 40, 70 ou 140 points de vie ; 5, 7 ou 11 de dégâts.
- Il se couche près de l'herbe. Il attaque à moins de 7 blocs d'elle, 2,5 blocs si le joueur est accroupi.
- Il ne poursuit pas à plus de 28 blocs, sauf si l'herbe est cueillie : il traque alors le voleur pendant 30 s.
- Sans herbe, il finit par disparaître. Butin : 1 à 3 cristaux spirituels.
- L'herbe et son gardien : champ `guardian` de `worldgen/configured_feature/wild_<herbe>.json`.
- Modèles : `tools/models3d/herb_guardians.py`, dans le style des bêtes divines (grandes pièces dessinées, voir `betes-divines.md`), animés par `client/creature/BeastPainter` : les pattes sont posées au sol, puis plient pour y être.

## Leurs mouvements

Repris le 2026-12-30, d'après de vrais animaux. `Gait` calcule l'allure (pas, trot, galop) selon la vitesse et la longueur des pattes :
la foulée suit la distance parcourue, les pattes ne glissent pas. `BeastMotion` garde l'état d'une bête d'une image à l'autre, `BeastPose`
dit ce qu'elle fait. Le corps est en deux parties (`chest`, `rump`) pour que le dos plie.

| Gardien | Vient de | Ce qui lui est propre |
|---|---|---|
| Tigre Blanc | tigre | se ramasse et piétine de l'arrière avant de bondir, frappe d'une patte puis de l'autre |
| Loup de Givre | loup | trotte tête basse, halète, mord en secouant la tête, hurle museau au ciel |
| Qilin de Foudre | cheval | dos raide, hoche la tête, gratte le sol, se cabre avant la foudre, donne des cornes |
| Lion de Braise | lion | inspire tête basse, puis rugit le cou tendu |
| Serpent de Jade | serpent | le corps passe où la tête est passée ; il se love ; seule sa langue bouge au repos |

Au repos, ils regardent autour d'eux ; couchés, les fauves et le loup bâillent. Ils se couchent par l'arrière et se relèvent par l'avant.
Un `gametest` lancé deux fois dans le même dossier réutilise `run/world` et peut échouer à tort : le lancer dans une copie propre.

## Leur grande attaque

`GuardianPower`, dessinée par `client/creature/GuardianPowerEffect` (message `GuardianPowerPayload`). La bête prend son élan pendant
1,2 s et le sol montre où l'attaque tombera : qui bouge à temps n'est pas touché. La première vient au bout de 2 s de combat, puis
toutes les 7 à 10 s.

| Gardien | Attaque | Portée | Effet | Esquive |
|---|---|---|---|---|
| Tigre Blanc | bond qui fend le sol, rayon 3 | 12 | dégâts × 1,5, projette en l'air | sortir du cercle |
| Serpent de Jade | souffle de venin, cône de 8 blocs | 8 | dégâts × 0,5 deux ou trois fois, poison | passer sur le côté |
| Loup de Givre | onde de givre au sol, 7 blocs | 7 | dégâts × 1, Lenteur III, gel | sauter |
| Qilin de Foudre | trois éclairs, là où était la cible | 14 | dégâts × 1, fige | ne pas s'arrêter |
| Lion de Braise | trois sillons de feu de 10 blocs | 10 | dégâts × 1,2, enflamme | se glisser entre eux |

**Le manuel n'en dit rien**, ni comment battre une bête : il décrit son allure, ses herbes et ce qu'elle laisse. Le joueur découvre le reste.

Pour en croiser plus, les herbes sauvages mûres sont passées de 5 à 10 % environ. Dans un monde généré (graine 7), 23 gardiens
trouvés sur trois zones de 19 chunks de côté qui se recouvrent en partie, dont une majorité sous terre.

Les herbes, les gardiens, les insectes et leurs venins sont décrits dans le **Manuel de l'Herboriste** (`herbalist_manual`, un livre et des
graines de blé) : `client/cultivation/livre/PagesHerboriste`. Le Livre de Cultivation y renvoie depuis son sommaire.
