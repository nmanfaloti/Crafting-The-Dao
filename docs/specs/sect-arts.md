# Spec : Arts de Qi de toutes les sectes

Statut : **réalisée le 2026-12-27 sur délégation** (« je te laisse tout faire »). Les listes et les chiffres sont mes choix par défaut, à confirmer en jeu. Suit les règles validées dans `sect-arts-mont-hua.md`.

## Objectif
Trois arts par secte, un nouveau par rang, plus deux pour l'ancien à la faux. Chacun a sa forme, ses couleurs et sa façon d'être évité.

## Règles communes
- Disciple : royaume 3, 6 % du Qi, se dévie. Expert : royaume 6, 12 %, la garde (et la déviation) n'en retient que la moitié ; dévier ouvre quand même une contre-attaque. Maître : royaume 9, 20 %, esquive ou sortie de zone, casse des blocs.
- Tout ce qui tombe ou jaillit est annoncé au sol : un cercle, et un second qui se referme quand le coup arrive. Les traits montrent leurs deux bords.
- Manuels : 5 % pour l'art de disciple, 4 % pour celui d'expert, 3 % pour celui de maître.
- Option du serveur `artsBreakBlocks` : à `false`, aucun art ne casse de bloc.

## Les arts

| Secte | Disciple | Expert | Maître |
|---|---|---|---|
| Mont Hua | Croissant de pétales | Bourrasque des pruniers : tornade qui aspire, lacère, projette | Vingt-quatre floraisons : 24 fleurs en spirale |
| Shaolin | Paume aux cent pas : paume dorée qui repousse | La Cloche d'Or résonne : deux ondes ; un mur protège, un saut évite | La Paume du Bouddha : main géante tombée du ciel |
| Wudang | Croissants jumeaux : un d'encre, un de lumière | Le Cercle sans fin : taiji qui ramène au centre puis éclate | Les Deux Principes reviennent à l'Un : grand taiji, puis un trait de 24 blocs |
| Taoïstes | Talisman de foudre | Les Cinq Tonnerres obéissent : en croix, le plus fort au milieu | Autel de la Grande Ourse : 7 éclairs, puis l'épée du général céleste |
| Namgung | Colonnes d'azur : cinq piliers en ligne | Décret du Ciel azur : épée géante, ralentit | L'Empereur partage le ciel : mur de lumière de 30 blocs |
| Peng | Griffe du tigre : trois entailles | Le Tigre bondit | Cinq Tigres, une seule proie : ils convergent l'un après l'autre |
| Yang | La Percée : une charge en ligne, jusqu'à 19 blocs | Fleurs de poirier : lance jetée, rejointe d'un bond | Sept Bannières, une seule famille : il file entre sept lances plantées |
| Tang | Éventail d'aiguilles : poison | Le Nid s'éveille : toile qui retient et empoisonne | Pluie de Fleurs qui emplit le Ciel : 30 impacts |
| Démon Céleste | Arc de suie : la suie, puis le feu | Les Mâchoires du Fléau : crocs en cercle qui se referment | Lever du Soleil noir : aspire, puis onde de 14 blocs ; un mur protège |
| Ancien à la faux | Arc de suie | Le Glas sonne : trois ondes, puis une lune pâle | La Porte des Morts : aspire, puis fauche |
| Dongying | Iai : l'éclair muet | Cent coupes sous la pluie | Mer fendue, lune noyée : vague de 12 blocs de large |

## Fonctionnement
- `skill/art/score/Score` : tout ce qu'un art fera est écrit au départ, à partir des mêmes lieux et de la même graine. Le serveur joue les coups, chaque client dessine : un seul message suffit et les deux sont toujours d'accord.
- `skill/art/shape/` : huit formes réglables dans les données (`crescent`, `blasts`, `lines`, `roller`, `wave`, `field`, `cage`, `chain`).
- `client/skill/art/paint/` : un fichier de dessins par secte, choisi par le champ `look` de l'art.
- Huit gestes partagés (`art_push`, `art_sky`, `art_ground`, `art_thrust`, `art_chop`, `art_open`, `art_draw`, `art_throw`).

**Ajouter un art** : son JSON, ses textes, son icône, sa ligne dans la secte, et un dessin seulement s'il doit avoir le sien.

## Hors périmètre
Équilibrage final, entrée dans une secte, structures des chefs.
