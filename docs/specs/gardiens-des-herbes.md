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
- Modèles : `tools/models3d/spirit_beasts.py`, animés par `client/creature/BeastPainter`.

Pour en croiser plus, les herbes sauvages mûres sont passées de 5 à 10 % environ. Dans un monde généré (graine 7), 23 gardiens
trouvés sur trois zones de 19 chunks de côté qui se recouvrent en partie, dont une majorité sous terre.

Les herbes, les gardiens, les insectes et leurs venins sont décrits dans le **Manuel de l'Herboriste** (`herbalist_manual`, un livre et des
graines de blé) : `client/cultivation/livre/PagesHerboriste`. Le Livre de Cultivation y renvoie depuis son sommaire.
