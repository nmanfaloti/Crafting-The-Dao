# Les 12 factions et l'historique

## Factions

| Faction | Spécialité | Élément | Blocs | Lieu |
|---|---|---|---|---|
| Mont Hua | Épée | Bois | Tuiles d'ardoise, calcite, cerisier | Pics rocheux et cerisiers |
| Wudang | Formations | Eau et feu | Briques rouges, cuivre oxydé, quartz, béton noir et blanc | Montagne boisée |
| Shaolin | Gantelets | Terre | Grès lisse, bois sombre, cuivre, terre cuite jaune | Forêt au pied d'une montagne |
| Lotus d'Eau | Éventail | Eau | Acajou, prismarine, lanternes, nénuphars | Lac, marais fleuri |
| Dragon Azur | Lance | Métal | Briques de pierre, or, ardoise, prismarine sombre | Vallée de pins |
| Nuages | Arc | Bois et eau | Chêne pâle, pierre moussue, bambou, laine blanche | Falaises et cascades |
| Démon Céleste | Sabre | Métal | Pierre noire polie et dorée, améthyste, bannières violettes | Montagnes noires |
| Sang | Faux | Eau (sang) | Bois carmin, nylium, briques du Nether rouges | Vallée rouge. Construite en v1 le 2026-12-31, refaite en v2 le 2027-01-01, voir `tools/sectes/sang/LISEZMOI.md` |
| Ombres | Dague | Terre | Ardoise des abîmes, chêne noir, lanternes d'âme | Ravin brumeux |
| Mille Poisons | Alchimie | Bois | Palétuvier, mousse, champilampes, verre vert | Jungle ou marais profond |
| Forge Infernale | Hache | Feu | Basalte, magma, briques du Nether, cuivre, chaînes | Volcan |
| Âmes | Musique | Métal | Sable des âmes, os, cloches, lanternes d'âme | Vallée morte |

Il y a deux types de sectes : les établies, grandes et déjà construites (Shaolin, culte démoniaque, Wudang), et celles en développement, que le moteur fait grandir (Mont Hua, Lotus d'Eau).

## La liste de l'équipe

La branche `dev` (`docs/specs/sects-v2.md` et `biomes.md`) compte dix sectes, avec leur terre. C'est elle qui sert pour le combat et la génération : accorder les grands builds avec elle.

| Terre | Sectes | Grand build |
|---|---|---|
| Monts des Pruniers | Mont Hua, Wudang, Taoïstes | Wudang v2 (`tools/sectes/wudang`), avis de logan attendu ; Mont Hua par le moteur |
| Mer de Bambous | Peng, Tang | Tang v4 (`tools/sectes/tang`), avis de logan attendu ; Peng v4 (`tools/sectes/familles`, non orthodoxe, décision de logan du 2027-01-01) |
| Pics Célestes | Namgung, Shaolin | Shaolin v3.4 ; Namgung v4 (`tools/sectes/familles/namgung.py`), avis de logan attendu |
| Vallée de Braise | Yang, Dongying | Yang v1 (`tools/sectes/familles`), avis de logan attendu ; Dongying à faire |
| Landes Démoniaques | Démon Céleste | Culte démoniaque v2 |

## Ce que chaque version a appris

| Version | Leçon |
|---|---|
| Shaolin v1 puis v2 | Des boîtes posées sur du plat ne suffisent pas : tout a été refait autour du terrain et d'une silhouette |
| Shaolin v2.1 à v3.4 | Séparations entre les sols, chemins reliés aux marches, cascade irrégulière, entrée secrète cachée par l'eau, arène de 79 × 79 |
| Culte v1 puis v2 | La menace vient des formes géantes vues d'en bas, du feu sur du noir et d'une arrivée cadrée |
| Mont Hua par étapes | Une croissance écrite d'avance est rigide : elle a été remplacée par des modules |
| Moteur, première version | Réserver le terrain laisse de grands trous |
| Opportuniste | Sans réservation, les voisins cèdent ou déménagent, et les annexes remplissent |
| Cours | Les cours fermées remplacent les bâtiments isolés dans l'herbe |
| Relief | Un relief violent bloquait la croissance : il est adouci avant |
| Finitions | Murs droits, lumière partout, blocs flottants retirés |
| Îles, puis îles v2 | Rive naturelle, et un rôle lisible au premier regard |

## À faire

- Porte secondaire de la ville, et cours sur deux terrasses.
- Muraille accrochée aux falaises plus hautes.
- Croissance arrêtée à 43 et 45 éléments dans deux vrais endroits du jeu.
- Cascades sur les pentes extrêmes, derniers petits filets d'eau, sols sombres dehors.
- Faire les autres sectes en développement, et protéger ce que le joueur construit.
- Essayer le culte démoniaque v2 en jeu, et la formation du Shaolin avec un second joueur.
- Valider les six familles de blocs proposées pour les temples.

## Pas couvert ici

La forge, les armes, le combat et l'intérieur des bâtiments ont été faits ailleurs.
