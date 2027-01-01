# Spec : villages du murim

Statut : **validée le 30/12/2026. Lots 1a et 1b commités. Lot 2 : images validées le 31/12/2026, codé et essayé [en jeu](villages-de-sectes/lot2-en-jeu.jpg).** Remplace la première version, rejetée le 30/12/2026. Décisions prises par QCM.

## 1. Objectif

Ajouter des bourgs vivants, à côté des villages de Minecraft, comme dans les manhwa murim et les manhua xianxia. **Le village est l'élément principal.** Une secte y est présente par un simple dojo, qui le protège.

![Village moyen](villages-de-sectes/1-village-moyen.jpg)

Les images sont des maquettes calculées hors du jeu. Elles fixent le style, pas chaque détail.

## 2. Décisions

| Sujet | Choix |
|---|---|
| Style | Coréen murim : maisons basses à cour, bois, murs blancs, treillis de papier, tuiles grises partout |
| Rangement | Rue marchande serrée au centre, maisons autour de cours, fermes au bord |
| Couleur de la secte | Bannières, lanternes et dojo seulement |
| Où | Presque partout, sauf le Grain de Sable et les mondes des chefs |
| Fréquence | Un village tous les 1 000 blocs environ |
| Intérieurs | Tous meublés, même les maisons, avec des variantes |
| Démon Céleste | Aucun village |
| Grands sièges de secte | Pas dans ce chantier |

## 3. Les trois tailles

| | Petit | Moyen | Grand |
|---|---|---|---|
| Part des villages | 60 % | 30 % | 10 % |
| Bâtiments | 12 environ | 30 environ | 60 environ |
| Habitants *(augmentés le 01/01/2027)* | 10 à 13 | 28 à 36 | 70 à 85 visés, selon les lits du plan |
| Dojo | Parmi les maisons | Sur une hauteur, au bout d'un escalier | Au cœur du bourg, au bout de la grand-rue |
| Limites | Rien | Un portique | Muraille et portes de ville |
| Disciples *(augmentés le 01/01/2027)* | 2 et 1 Expert | 7, 1 Expert et le Maître | 14, 4 Experts et le Maître |

**Le dojo** doit se voir un peu plus que sur l'image : une grande bannière de la secte, un arbre ancien dans la cour et un tambour sur sa tour. Il garde sa taille : une cour d'entraînement et une salle.

La secte est tirée selon le biome, parmi les neuf autres sectes du mod.

## 4. L'ambiance change avec le biome

| Biomes | Village |
|---|---|
| Plaines, forêts, cerisiers, savane | Bourg à grand-rue, cours et rizières |
| Rivières et lacs | Canaux dans le bourg, ponts en arc |
| Bords de mer | Port, pontons, barques, filets |
| Marais, jungle humide | Maisons sur pilotis, lotus, brume |
| Neige et montagnes, en pente | Maisons en terrasses, escaliers, source chaude |
| Neige, sur terrain plat | Maisons serrées, cheminées qui fument |
| Désert | [Route de la soie](villages-de-sectes/3a-route-de-la-soie.jpg) : murs de terre, toits plats, toiles tendues, puits |
| Terres rouges | [Fort de frontière](villages-de-sectes/3c-fort.jpg) : palissade, tours de guet, grande auberge |

Les noms de bois et les arbres suivent le biome. La [rue](villages-de-sectes/2-rue.jpg) garde partout ses enseignes et ses lanternes.

## 5. Les bâtiments

| Bâtiment | Petit | Moyen | Grand |
|---|---|---|---|
| Dojo, maisons, puits, petit temple avec arbre à vœux | Oui | Oui | Oui |
| Champs, rizières ou thé | Oui | Oui | Oui |
| Auberge | Petite | 2 étages | 3 étages, et une seconde |
| Apothicaire et alchimiste, étal de l'herboriste | L'un des deux | Oui | Oui |
| Forgeron d'armes | Une fois sur deux | Oui | Oui |
| Marché et cantine de nouilles | Quelques étals | Oui | Place entière |
| Maison de thé, bureau d'escorte | Non | Oui | Oui |
| Pavillon aux trésors, maison des plaisirs (musique et danse, tout public) | Non | Non | Oui |

- **Détails :** fils de lanternes, enseignes, jarres, caisses, bois, linge, charrettes, pots de fleurs, chats.
- **De la branche `evel` :** ses 51 blocs de décor. Ses bâtiments (auberge, forge, marché, écurie) servent d'inspiration ; les nôtres sont neufs.
- L'alchimiste et l'herboriste actuels gardent leur métier, leurs échanges et leur champ.

## 6. Le plan

- La grand-rue tourne doucement et suit le terrain. Les façades se touchent presque.
- Chaque bâtiment a sa propre hauteur, avec un socle et des marches.
- On va à pied de l'entrée à chaque porte. Rien ne se chevauche, toits compris.
- Aucun endroit noir dans les rues et les pièces.
- Deux villages ne se ressemblent pas : l'ordre, les variantes et les bâtiments facultatifs changent.
- Le grand village ne dépasse pas 240 blocs, car Minecraft coupe une construction trop loin de son centre.

### Le petit village (lot 2), choix du 31/12/2026

| Sujet | Choix |
|---|---|
| Maisons | Un mélange : petites maisons simples d'une ou deux pièces, et deux ou trois maisons en L ou en U avec une cour fermée |
| Variantes | 10 maisons différentes, 3 versions de chaque autre bâtiment, et des meubles qui changent |
| Rues | Pavées au centre, puis chemins de terre vers les maisons et les champs |
| Dojo | Parmi les maisons, au bout de la rue : on voit de loin sa grande bannière |
| Autres biomes | Désert, neige et taïga gardent les villages de Minecraft jusqu'au lot 4 |
| Habitants jusqu'au lot 5 | Villageois à l'apparence de Minecraft ; au dojo, des cultivateurs de la secte, sans poste précis |
| Coffres et armoires | Nourriture, tissu, outils simples, quelques émeraudes ; parfois une herbe ou une pilule faible chez l'apothicaire et au dojo |
| Branche `evel` | Seuls ses 51 blocs de décor sont repris dans `iba` (commit de llogeve2) ; sa fusion complète touche trop la forge |
| Biomes *(choix par défaut)* | Plaines, prairie, plaines de tournesols, savanes, forêts claires et cerisiers ; les forêts et les cerisiers n'avaient pas de village dans Minecraft |
| Arbres et lave | À la création du monde, aucun arbre ne pousse contre une maison ou une rue, et les lacs de lave du village sont comblés |

### Le moyen et le grand village (lot 3), choix du 31/12/2026

| Sujet | Choix |
|---|---|
| Dojo du moyen | Sur une vraie colline s'il y en a une ; sinon sur une terrasse de pierre de 5 ou 6 blocs, avec son escalier |
| Plan du grand | La grand-rue va de la porte principale au dojo, au centre ; des quartiers de maisons l'entourent, aussi derrière lui |
| Muraille | En pierre, 6 blocs de haut environ, avec chemin de ronde, escaliers et tours d'angle ; elle suit le terrain en marches et son tracé peut se plier un peu |
| Portes de ville | Une grande avec un pavillon à tuiles, au bout de la grand-rue, et une petite plus simple |
| Champs du grand | Dehors, près des portes ; seulement de petits potagers à l'intérieur |
| Eau | Ni ruisseau ni canal avant le lot 4 |
| Pas de place pour un grand | On essaie un moyen, puis un petit *(remplacé par le terrassement, lot 3c)* |
| Maisons | 6 de plus : maisons de ville étroites à étage, et deux grandes demeures à plusieurs cours |
| Versions | 2 par nouveau bâtiment ; une seule pour l'auberge à 3 étages, le pavillon aux trésors et la maison des plaisirs |
| Bâtiments d'`evel` | On s'en inspire sans toucher à ses fichiers ; une écurie va avec le bureau d'escorte |

### Lootr, villages normaux et terrassement (lot 3c), choix du 31/12/2026 — validé

**Lootr**
- Chaque joueur trouve son propre butin dans les meubles de rangement des villages, si le mod Lootr est installé.
- Les meubles gardent leur apparence, leurs sons et leur nom.
- Lootr reste facultatif : sans lui, le butin est commun, comme aujourd'hui.
- Seuls les meubles remplis par le village sont concernés, pas ceux que pose un joueur.
- Avec Lootr, casser un meuble pas encore vidé ne donne pas son butin, et les entonnoirs ne le prennent pas.
- Le code du lien tient dans un paquet à part (`compat/lootr`). Pour jouer avec, en développement : `./gradlew runClient -Plootr`. Gradle télécharge Lootr pour compiler et tester ; il n'est pas livré avec notre mod.

**Villages normaux**
- Plaine et savane retrouvent les leurs, à la fréquence de Minecraft.
- Jamais à moins de 14 chunks (environ 220 blocs) d'un emplacement de village murim. Environ un tiers des villages normaux disparaît à cause de cette distance.

**`/locate structure`**
- Petit : `ctdmod:small_temperate_village`. Moyen : `ctdmod:medium_temperate_village`. Grand : `ctdmod:large_temperate_village`.
- N'importe quelle taille : `#ctdmod:murim_village`. Une étiquette par taille servira aux autres ambiances (lot 4) : `#ctdmod:murim_village/small`, `medium`, `large`.
- La commande annonce toujours la taille vraiment posée.

**Terrassement**

| Sujet | Règle |
|---|---|
| Quand | On cherche d'abord une place naturelle. S'il n'y en a pas, on prend la moins mauvaise et on y façonne le sol |
| Où | Partout où un village peut apparaître, même en bord de montagne ou de mer. Le biome du centre doit rester un biome de village |
| Taille | La taille tirée est toujours posée ; plus de repli vers une plus petite. Les poids 60 / 30 / 10 deviennent donc les vraies proportions |
| Sol du village | Il garde un peu de relief : le terrain est adouci, pas rendu tout plat. Rues et maisons suivent leurs règles habituelles |
| Petite différence au bord, jusqu'à 6 blocs *(par défaut)* | Pente douce, avec l'herbe, le sable ou la neige du lieu |
| Grande différence | Murs de soutènement en pierre, en gradins de 6 blocs *(par défaut)*, avec des talus plantés entre eux |
| Eau | Comblée sous le village ; le bord devient un quai de pierre. La mer ne rentre pas dans une zone creusée |
| Grottes ouvertes sous le village | Bouchées près de la surface |
| Réglages | Hauteur des talus et des gradins en données, dans le style |

- **Limite de Minecraft :** le bord ne peut pas dépasser 128 blocs autour du départ. Pour un grand village, il reste environ 25 blocs : en montagne, les murs seront donc hauts et raides.
- **Fréquence :** un village tous les 1000 blocs environ, sans changement. Les villages seront un peu plus nombreux, car il n'y a plus d'échec faute de place.
- **Performances :** choix de la place toujours sous 50 ms, terrassement compris. Le terrassement se pose chunk par chunk.
- **Tests :** chaque taille trouve une place à chaque essai dans un biome permis ; aucun bâtiment enterré ou suspendu ; aucune eau qui coule dans le village ; `/locate` et taille posée identiques ; villages normaux présents et à distance ; deux joueurs reçoivent deux butins avec Lootr, et le mod démarre sans lui.
- **Images du terrassement, validées le 31/12/2026 :** [pente douce, murs, montagne, bord de l'eau](villages-de-sectes/lot3c-terrassement.jpg).
- **Fait et essayé en jeu le 31/12/2026 :** [les trois tailles](villages-de-sectes/lot3c-en-jeu.jpg). Place trouvée 89 fois sur 90 ; choix de la place en 37 ms environ pour un grand, 25 pour un moyen, 8 pour un petit (quelques pointes au-dessus de 50).

**Images du village moyen, validées le 31/12/2026 :** [le village](villages-de-sectes/lot3a-village.jpg), [le dojo sur colline et sur terrasse](villages-de-sectes/lot3a-dojo.jpg), [les bâtiments](villages-de-sectes/lot3a-batiments.jpg), [les intérieurs](villages-de-sectes/lot3a-interieurs.jpg). Les deux grandes demeures viennent avec le lot 3b.

**Images du grand village, validées le 31/12/2026 :** [le village](villages-de-sectes/lot3b-village.jpg), [la muraille et ses portes](villages-de-sectes/lot3b-muraille.jpg), [les bâtiments](villages-de-sectes/lot3b-batiments.jpg), [les intérieurs](villages-de-sectes/lot3b-interieurs.jpg).

### Les autres ambiances (lot 4), choix du 31/12/2026 — 4a validé

**Pour toutes**

| Sujet | Choix |
|---|---|
| Découpage | 4a : désert et terres rouges. 4b : neige et montagnes. 4c : marais et mer. 4d : rivières. Chaque lot est montré, codé et essayé avant le suivant |
| Bâtiments | Un mélange : les actuels changent de matériaux, et chaque ambiance reçoit ses propres bâtiments |
| Tailles | Petit, moyen et grand partout, à 60 / 30 / 10 % |
| Villages de Minecraft | Ils restent, à la même distance des nôtres qu'en plaine (lot 3c) |

**Lot 4a : désert et terres rouges**

| Sujet | Désert, route de la soie | Terres rouges, fort de frontière |
|---|---|---|
| Biomes *(par défaut)* | Désert | Les trois biomes de terres rouges |
| Murs et toits | Terre battue, toits plats ; tuiles brunes pour le dojo, le temple, le puits et les portes | Enduit ocre et bois sombre ; tuiles grises |
| Sol des rues *(par défaut)* | Pavés usés et grès au centre, sable ailleurs | Pavés et boue séchée (l'herbe n'y pousse pas), sable rouge ailleurs |
| Bâtiments à lui | Caravansérail (remplace l'auberge), bazar couvert (remplace le marché), oasis avec palmiers et potagers (remplace les rizières) | Tours de guet en bois, caserne avec terrain d'entraînement, entrée de mine, relais de chevaux |
| Enceinte | Muraille de terre au grand seulement | Palissade de bois et portes à toutes les tailles |
| Sectes | Peng, Yang, Shaolin | Peng, Yang, Shaolin, Dongying |
| Butin | Comme en plaine en valeur, avec tissus et épices | Comme en plaine en valeur, avec fer, charbon et or |

- **Versions :** 5 maisons par ambiance, 2 versions de chaque autre bâtiment neuf.
- **Toits plats du désert :** on monte sur la plupart par une échelle ou un escalier ; tapis, jarres et linge en haut. On passe parfois d'un toit à l'autre. Un rebord évite de tomber.
- **Toiles tendues** *(par défaut)* : au-dessus de la rue du désert, assez hautes pour passer à cheval. Elles sont tendues entre deux poutres posées sur des poteaux, jamais posées sur un poteau nu.
- **Par taille** *(par défaut)* :

| Bâtiment | Petit | Moyen | Grand |
|---|---|---|---|
| Caravansérail | Petit, un seul niveau | Grande cour | Grande cour, à étage |
| Bazar | Quelques étals sous une toile | Oui | Place entière |
| Oasis | Oui | Oui | Oui, dehors ou près d'une porte |
| Tours de guet | 2, à la porte | 4, aux coins | 4 aux coins et 2 à la porte |
| Caserne, relais de chevaux | L'un des deux | Oui | Oui |
| Entrée de mine | Une fois sur deux | Oui | Oui |

- **La mine** est un décor : une galerie de 10 à 15 blocs, étayée et éclairée, qui finit par un éboulis. Elle ne donne pas de minerai rare.
- **Animaux** *(par défaut)* : un ou deux chameaux au caravansérail, des chevaux au relais, ceux de Minecraft.
- **Terrassement :** mêmes règles ; murs de soutènement en terre ou en grès au désert, en bois et pierre aux terres rouges.
- **`/locate structure` :** `ctdmod:small_desert_village`, `ctdmod:small_badlands_village`, et de même pour `medium` et `large`. Les étiquettes par taille les contiennent aussi.
- **Code :** une ambiance est un fichier de données de plus (`village_style`), avec ses bâtiments, ses matériaux et son enceinte. La palissade est une enceinte de plus, pas un cas à part.
- **Blocs :** aucun nouveau bloc prévu. S'il en faut un, je le demande avant.
- **Performances :** choix de la place sous 50 ms, comme au lot 3c.
- **Tests :** ceux des villages actuels, relancés pour chaque ambiance et chaque taille ; en plus, l'enceinte du fort est fermée sauf aux portes, et chaque toit prévu s'atteint à pied.

**Images du lot 4a, validées le 31/12/2026 :** désert : [le village](villages-de-sectes/lot4a-desert.jpg), [les bâtiments](villages-de-sectes/lot4a-desert-batiments.jpg), [les intérieurs](villages-de-sectes/lot4a-desert-interieurs.jpg) ; terres rouges : [le fort](villages-de-sectes/lot4a-fort.jpg), [les bâtiments](villages-de-sectes/lot4a-fort-batiments.jpg), [les intérieurs](villages-de-sectes/lot4a-fort-interieurs.jpg).
- **En jeu, dans un vrai monde :** [les trois tailles](villages-de-sectes/lot4a-en-jeu.jpg).
- **Codé :** `Shade` (toiles) et `Palisade` (pieux) sont deux parties facultatives d'un `village_style` ; `Fence` (palissade, ses portes et ses tours) est une partie facultative d'un `village_size`. Une marque avec « : » dans un dessin (`minecraft:camel`) pose un animal, attaché au poteau voisin s'il y en a un.
- **Tailles propres :** `*_desert` (place plus large pour le bazar, étals sous une toile au petit) et `*_fort`.

**Lot 4b : neige et montagnes** — validé le 31/12/2026

| Sujet | Neige, bourg du grand froid | Montagne, village en terrasses |
|---|---|---|
| Biomes | Plaines enneigées, taïga enneigée | Prairies d'altitude (`meadow`) ; elles quittent la liste du village tempéré |
| Tailles | Petit, moyen, grand, à 60 / 30 / 10 % | Petit et moyen, à 60 / 30 |
| Murs et toits *(par défaut)* | Maisons basses et serrées, bas des murs en pierre, bois épais ; tuiles grises enneigées ; cheminées qui fument | Soubassements de pierre, enduit blanc, bois sombre ; tuiles grises sans neige |
| Sol des rues *(par défaut)* | Pavés et gravier déneigés, neige ailleurs | Dalles et escaliers de pierre, herbe et fleurs ailleurs |
| Bâtiments à lui | Bains chauds, fumoir et fourreur, étang gelé de pêche (remplace les rizières), serre à herbes | Champs de thé en terrasses (remplacent les rizières), source chaude en plein air, pavillon du ciel, grotte de méditation |
| Enceinte | Muraille de pierre au grand seulement | Aucune ; une porte monumentale au bas de l'escalier |
| Sectes | Peng | Mont Hua, Wudang |
| Butin *(par défaut)* | Même valeur qu'en plaine, avec fourrures, cuir, poisson et viande séchée | Même valeur qu'en plaine, avec thé, encens et papier |

- **Village en paliers (montagne) :** il suit vraiment la pente. 3 paliers plats au petit, 4 ou 5 au moyen *(par défaut)*, reliés par un grand escalier au centre et tenus par des murs de pierre. La porte est en bas, la place au milieu, le dojo tout en haut.
- **Hauteur d'un palier** *(par défaut)* : 4 à 8 blocs, selon la pente. Tout s'atteint à pied, sans saut, avec des lanternes le long des marches.
- **Si la pente manque** *(par défaut)* : une prairie presque plate reçoit des paliers plus bas (3 blocs). Le terrassement du lot 3c complète là où la pente est trop forte ou irrégulière.
- **Neige :** couche de neige sur les toits, les murets et les jardins ; rues, cours, escaliers et pas de porte dégagés. La neige du jeu qui tombe ensuite n'est pas empêchée : *(par défaut)* les rues sont faites de blocs où elle ne tient pas, ou assez éclairées pour qu'elle fonde.
- **Eau du nord** *(par défaut)* : l'étang est en glace, avec des trous de pêche éclairés pour qu'ils ne gèlent pas. Les bains et sources chaudes fument et ne gèlent pas.
- **Par taille** *(par défaut)* :

| Bâtiment | Petit | Moyen | Grand |
|---|---|---|---|
| Bains chauds (neige) | Une fois sur deux | Oui | Oui |
| Fumoir et fourreur (neige) | Oui | Oui | Oui |
| Étang gelé (neige) | Oui | Oui | Oui, hors des murs |
| Serre à herbes (neige) | Une fois sur deux | Oui | Oui |
| Champs de thé (montagne) | Oui | Oui | – |
| Source chaude (montagne) | Oui | Oui | – |
| Pavillon du ciel (montagne) | Une fois sur deux | Oui | – |
| Grotte de méditation (montagne) | Une fois sur deux | Oui | – |

- **Versions :** 5 maisons par ambiance, 2 versions de chaque autre bâtiment neuf, comme au lot 4a.
- **Nouveaux blocs :** une couleur de tuiles de plus, « enneigée », avec les 9 formes des tuiles grises et brunes. Tout autre bloc est demandé avant.
- **`/locate structure` :** `ctdmod:small_snowy_village`, `ctdmod:medium_snowy_village`, `ctdmod:large_snowy_village`, `ctdmod:small_mountain_village`, `ctdmod:medium_mountain_village`. Les étiquettes par taille les contiennent aussi.
- **Code :** la neige est un `village_style` de plus. Les paliers sont une partie facultative d'un `village_size`, comme la palissade ; les villages actuels ne changent pas, sauf les prairies d'altitude.
- **Mondes existants :** un village déjà créé ne change pas. Dans une prairie d'altitude pas encore explorée, le village de montagne remplace le village tempéré.
- **Performances :** objectif de 50 ms pour choisir la place. Au lot 4a, les grands villages le dépassent parfois (jusqu'à environ 100 ms).
- **Tests :** ceux des autres ambiances, plus : chaque palier s'atteint à pied depuis la porte ; chaque bord de palier a un muret ; les rues n'ont pas de neige à la création ; rien ne gèle dans les bains et les sources.
- **Ordre :** tuiles et bâtiments, puis images à valider (les deux villages moyens, les bâtiments, les intérieurs), puis le code.

**Images du lot 4b, validées le 31/12/2026 :** neige : [le village](villages-de-sectes/lot4b-neige.jpg), [les bâtiments](villages-de-sectes/lot4b-neige-batiments.jpg), [les intérieurs](villages-de-sectes/lot4b-neige-interieurs.jpg) ; montagne : [le village](villages-de-sectes/lot4b-montagne.jpg), [les bâtiments](villages-de-sectes/lot4b-montagne-batiments.jpg), [les intérieurs](villages-de-sectes/lot4b-montagne-interieurs.jpg).

- **En jeu, dans un vrai monde :** [les cinq villages](villages-de-sectes/lot4b-en-jeu.jpg).
- **Codé :** `Tiers` (les paliers) est une partie facultative d'un `village_size` : profondeur, ruelle et place de chaque palier, hauteur minimum et maximum. La place et la direction choisies sont celles où il y a le moins de terre à déplacer.
- **Mesuré :** choix de la place en 14, 29 et 50 ms en moyenne pour la neige (petit, moyen, grand), 19 et 35 ms pour la montagne ; pointes à 106 et 115 ms. Place trouvée 27 fois sur 30 en montagne.
- **Limite :** si le haut d'un village de montagne touche un biome enneigé, la neige couvre une partie de ses ruelles.

**Lot 4c : marais et bords de mer** — choix du 31/12/2026, spec et images validées, codé

| Sujet | Marais, village sur pilotis | Bord de mer, bourg et port |
|---|---|---|
| Biomes | Marais, mangrove, les trois jungles | Plage : le centre du village est sur le sable, la mer d'un côté |
| Tailles | Petit et moyen, à 60 / 30 | Petit, moyen, grand, à 60 / 30 / 10 % |
| Forme | Toutes les maisons et les rues sont en planches, au-dessus de l'eau et de la boue, qui restent dessous | La grand-rue descend du dojo, sur la terre, jusqu'à un quai de pierre ; des pontons avancent sur l'eau |
| Murs et toits *(par défaut)* | Bois de palétuvier et bambou, nattes ; tuiles brunes | Enduit blanc et bois sombre, bas des murs en pierre ; tuiles grises |
| Sol des rues *(par défaut)* | Planches, garde-corps et lanternes au bord | Pavés, gravier et sable ; planches sur les pontons |
| Bâtiments à lui | Bassins de lotus (remplacent les rizières), maison aux poisons, sanctuaire dans l'arbre | Marché aux poissons (remplace le marché), grande jonque que l'on visite, chantier naval |
| Enceinte *(par défaut)* | Aucune ; un portique à l'entrée de la passerelle | Muraille au grand seulement, côté terre ; elle s'arrête au quai |
| Sectes | Tang, taoïstes | Dongying |
| Butin *(par défaut)* | Même valeur qu'en plaine, avec champignons, bambou, slime et fioles | Même valeur qu'en plaine, avec poissons, cordes, encre et prismarine |

- **Hauteur des planches** *(par défaut)* : 2 blocs au-dessus de l'eau ; en jungle, 2 à 4 blocs au-dessus du sol. Les poteaux descendent jusqu'au fond. L'eau et le sol sous le village ne sont pas comblés.
- **Relief du marais** *(par défaut)* : tout le village est au même niveau, avec quelques marches. Une jungle trop en pente n'est pas choisie. Une rampe ou un escalier rejoint la terre à l'entrée, et des échelles permettent de remonter de l'eau.
- **Arbres :** ceux qui gênent les maisons et les passerelles sont enlevés ; la mangrove reste autour.
- **Dojo** *(par défaut)* : au marais, sur sa propre plateforme, un peu plus haute, au bout de la passerelle principale. Au port, en haut de la rue, face à la mer.
- **Port :** il cherche une plage avec assez de terre derrière et assez d'eau devant. Le quai est à 1 ou 2 blocs au-dessus de l'eau. La mer n'est pas comblée, sauf sous le quai.
- **Bateaux :** de vrais bateaux de Minecraft, utilisables, amarrés aux pontons, et des barques en blocs comme décor. La jonque et la coque du chantier sont en blocs, elles ne naviguent pas.
- **Par taille** *(par défaut)* :

| Bâtiment | Petit | Moyen | Grand |
|---|---|---|---|
| Bassins de lotus (marais) | Oui | Oui | – |
| Maison aux poisons (marais) | Une fois sur deux | Oui | – |
| Sanctuaire dans l'arbre (marais) | Oui | Oui | – |
| Pontons et bateaux (port) | 1 ponton | 2 pontons | 3 pontons |
| Marché aux poissons (port) | Quelques étals | Oui | Oui |
| Grande jonque (port) | Une fois sur deux | Oui | Oui |
| Chantier naval (port) | Non | Oui | Oui |

- **Versions :** 5 maisons par ambiance, 2 versions de chaque autre bâtiment neuf, comme aux lots 4a et 4b.
- **Nouveaux blocs :** aucun. Lotus, filets et voiles sont faits avec les blocs du jeu et du mod. Un bloc neuf est demandé avant.
- **`/locate structure` :** `ctdmod:small_swamp_village`, `ctdmod:medium_swamp_village`, `ctdmod:small_harbor_village`, `ctdmod:medium_harbor_village`, `ctdmod:large_harbor_village`. Les étiquettes par taille les contiennent aussi.
- **Code :** les pilotis et le port sont deux parties facultatives d'un `village_size`, comme les paliers et la palissade. Les villages actuels ne changent pas.
- **Fréquence :** la jungle, le marais et la plage n'ont pas de village murim aujourd'hui ; ils en gagnent. Les ports seront plus rares, car une plage est étroite.
- **Performances :** objectif de 50 ms pour choisir la place.
- **Tests :** ceux des autres ambiances, plus : aucune maison dans l'eau ; chaque maison et chaque ponton s'atteint à pied ; un garde-corps là où une passerelle domine l'eau ou le vide ; l'eau reste sous le village ; le bout de chaque ponton est sur l'eau ; on peut entrer dans la jonque.
- **Ordre :** bâtiments, puis images à valider (les deux villages moyens, les bâtiments, les intérieurs), puis le code.

Constaté en codant : une plage n'est retenue que si la mer est assez profonde devant et qu'il y a assez de terre sans falaise derrière. Sur 30 plages essayées, il y a place pour un petit port sur 19, un moyen sur 10, un grand sur 3 ; dans les jungles très pentues, il n'y a pas de village sur pilotis. Le sol sur pilotis suit de loin les pentes de la jungle, et coupe à moitié les petites bosses.

![Lot 4c en jeu](villages-de-sectes/lot4c-en-jeu.jpg)

**Lot 4d : bord de rivière, village à canal** — choix du 31/12/2026, spec et images validées, codé et essayé en jeu

| Sujet | Village à canal |
|---|---|
| Lieu | Sur la berge d'une vraie rivière : le canal du village la rejoint. Pas de village au bord des lacs |
| Tailles | Petit, moyen, grand, à 60 / 30 / 10 % |
| Forme | Un canal de 7 blocs de large au milieu de la grand-rue, une rue de chaque côté, des ponts en arc entre les deux, le dojo au bout |
| Murs et toits | Enduit blanc, bois sombre, tuiles noires |
| Sol des rues *(par défaut)* | Dalles et pavés de pierre ; bords du canal en pierre, un peu moussus |
| Bâtiments à lui | Maison de thé sur l'eau, moulin à eau, teinturerie de soie, pont couvert |
| Vie sur l'eau | Barques-étals en blocs, marches vers l'eau, saules et lotus. Pas de vrais bateaux |
| Enceinte *(par défaut)* | Muraille au grand seulement, avec une porte d'eau où passe le canal |
| Sectes | Namgung, taoïstes |
| Butin *(par défaut)* | Même valeur qu'en plaine, avec soie (ficelle et laine), teintures, papier et poissons de rivière |

- **Canal** *(par défaut)* : l'eau est au niveau de la rivière, 3 blocs de profondeur, les quais 1 ou 2 blocs au-dessus. Il part d'un bassin devant le dojo et finit dans la rivière. Il est à un seul niveau, sans écluse : une berge trop haute ou trop en pente n'est pas choisie.
- **Rivière :** elle n'est ni comblée ni déplacée. Seule l'arrivée du canal est creusée dans la berge.
- **Ponts** *(par défaut)* : en arc, avec des marches que l'on monte à pied ; un bateau passe dessous. Un pont au moins tous les 30 blocs environ.
- **Marches vers l'eau :** des escaliers de pierre dans le quai, des deux côtés, tous les 20 blocs environ : on peut toujours sortir du canal.
- **Bord de l'eau** *(par défaut)* : pas de garde-corps continu ; des lanternes, des saules, des bancs et quelques balustrades.
- **Moulin** *(par défaut)* : la roue est en blocs et ne tourne pas ; la meule est à l'intérieur.
- **Porte d'eau** *(par défaut)* : une arche dans la muraille, au-dessus du canal, avec un passage à pied de chaque côté.
- **Par taille** *(par défaut)* :

| Élément | Petit | Moyen | Grand |
|---|---|---|---|
| Ponts en arc | 1 | 2 | 3 |
| Pont couvert | Non | Oui | Oui |
| Maison de thé sur l'eau | Une fois sur deux | Oui | Oui |
| Moulin à eau | Oui | Oui | Oui |
| Teinturerie de soie | Une fois sur deux | Oui | Oui |
| Barques-étals (sur le canal, puis le long du quai quand il est plein) | 1 ou 2 | 3 ou 4 | 5 ou 6 |

- **Versions :** 5 maisons, 2 versions de chaque autre bâtiment neuf, comme aux lots précédents.
- **Nouveaux blocs** *(par défaut)* : une seule famille, les **tuiles noires** : les mêmes 9 pièces de toit que les tuiles grises (tuiles, pentes, bords, faîtes, dalle, escalier), avec une texture plus foncée. Le mod n'a que des tuiles brunes, grises et enneigées. Sans elles, les toits seraient gris, comme ceux du port. Saules, lotus, roue et tissus sont faits avec les blocs du jeu et du mod.
- **`/locate structure` :** `ctdmod:small_river_village`, `ctdmod:medium_river_village`, `ctdmod:large_river_village`, et les étiquettes par taille.
- **Code :** le canal est une partie facultative d'un `village_size`, comme les pilotis et le quai. Les villages actuels ne changent pas.
- **Fréquence :** ces villages seront plus rares que ceux des plaines, car il faut une berge basse et assez de terre derrière. Mesuré sur 30 rivières : une place trouvée 13 fois pour le petit, 10 pour le moyen, 2 pour le grand.
- **Performances :** objectif de 50 ms pour choisir la place. Mesuré : environ 20 à 45 ms selon la charge du PC, avec des pointes au-dessus de l’objectif (79 à 135 ms).
- **Tests :** ceux des autres ambiances, plus : le canal est plein d'eau d'un bout à l'autre et touche la rivière ; les deux rives se rejoignent à pied par les ponts ; on peut sortir de l'eau par les marches ; aucune maison dans l'eau, sauf la maison de thé sur ses pilotis ; la muraille du grand laisse passer le canal.
- **Ordre :** bâtiments, puis deux planches d'images à valider (le village moyen, les bâtiments), puis le code.

**Images du lot 4d, validées :** [le village moyen](villages-de-sectes/lot4d-village.jpg), [les bâtiments](villages-de-sectes/lot4d-batiments.jpg). **En jeu :** [de vrais villages](villages-de-sectes/lot4d-en-jeu.jpg).

## 7. Les nouveaux blocs (lot 1)

[Textures](villages-de-sectes/lot1-textures.png) et [bannières](villages-de-sectes/lot1-bannieres.png), validées le 30/12/2026, essayées sur une [rue](villages-de-sectes/lot1-rue.jpg) et un [dojo](villages-de-sectes/lot1-dojo.jpg).

### Lot 1a : la construction

| Famille | Contenu |
|---|---|
| Tuiles grises | Bloc, escalier, dalle, pente raide, pente douce, tuile de bord, faîtage blanc, bout de faîtage relevé |
| Tuiles brunes | Les mêmes, pour les terres sèches |
| Bois murim, naturel et laqué rouge | Planches, poteau, poutre, balustrade ; une poutre peinte |
| Murs | Enduit blanc, enduit ocre, terre battue |
| Ouvertures | Treillis de papier (trois dessins), porte à treillis |
| Rue | Pavés, auvent rayé et toile tendue (4 couleurs), lanterne rouge, fil de lanternes |
| Signes | Enseignes (auberge, thé, apothicaire, forge, escorte, trésors, dojo), bannières des 9 sectes |

- **Toits :** les angles se forment seuls, comme ceux des escaliers. Le coin d'une tuile de bord se relève et finit en petite corne.
- **Poteau :** plus mince qu'un bloc, il se relie seul aux murs, fenêtres, portes et balustrades voisins, sans laisser de trou.
- **Porte :** elle coulisse dans le mur, du côté où elle est posée. Les villageois savent l'ouvrir.
- **Enseigne :** le caractère à plat sur le mur ; accroupi, le dessin pend au bout d'une potence.
- **Bannière :** 1 x 3 blocs ; accroupi, la grande fait 2 x 6. Au mur, ou sur un mât si on la pose au sol. Violet pour les Taoïstes et gris pour Wudang ; la couleur des noms ne change pas.
- **Vent :** lanternes, enseignes pendues et bannières bougent un peu. Loin du joueur, lanternes et enseignes ne coûtent rien de plus qu'un bloc immobile.
- **Fabrication :** tout, sauf les bannières.

**Ajouts, choisis le 30/12/2026** (idées de Fetzi's Asian Decoration ; modèles et textures sont les nôtres) :

- **Tuiles en relief** partout : pentes, bords, blocs, escaliers, dalles, en gris et en brun ([rue](villages-de-sectes/lot1a-relief-rue.jpg)). Fait.
- **Grande corne** au coin des toits : une tuile de bord à part, pour le dojo ([image](villages-de-sectes/lot1a-grande-corne.jpg)).
- **Consoles de toit** : en bois murim et en laque ([image](villages-de-sectes/lot1a-consoles.jpg)).
- **Mur à colombage**, blanc et ocre : le cadre de bois suit seul le tour du mur ([image](villages-de-sectes/lot1a-colombage.jpg)).
- **Jardin** ([image](villages-de-sectes/lot1a-jardin.jpg)) : lanterne de pierre (briquet pour allumer, main vide ou pelle pour éteindre), sable et gravier zen (la houe change le dessin et le tourne vers où on regarde, la pelle lisse), clôture et portillon en bois murim et en laque.

### Lot 1b : les meubles

| Lieu | Contenu |
|---|---|
| Maison | Matelas de sol, lit à baldaquin, table basse, tabouret, banc, fauteuil, armoire, coffre, commode, miroir, bassine, portant, métier à tisser |
| Cuisine, auberge | Fourneau en briques, bols, paniers vapeur, coupes, théière, aliments suspendus, sacs de riz, comptoir, boulier, casiers à clés, jarres d'alcool |
| Métiers, loisirs | Bureau de lettré, rouleaux, livres, plateau de go, pipa, tambour de danse, ombrelles, présentoir à bijoux, rouleaux de tissu, vitrine, balance |
| Dojo | Mannequin de bois, poteaux d'équilibre, sac de frappe, tatamis, coussins où s'asseoir, gong qui sonne quand on le frappe |

- Regarder d'abord les blocs d'`evel`. Ce qu'il a déjà (râtelier, tambour, lanterne de palais, coussins de méditation et de prière…) n'est pas refait.
- Modèles aussi détaillés que les siens, en **deux versions** : bois simple, et laque rouge et or.
- **Images validées le 30/12/2026** : [six pièces](villages-de-sectes/lot1b-pieces.jpg), [les deux versions](villages-de-sectes/lot1b-deux-versions.jpg), [les objets](villages-de-sectes/lot1b-objets.jpg).
- **S'asseoir** : tabouret, banc, fauteuil, coussins. **Dormir** : matelas de sol, lit à baldaquin ; les villageois aussi.
- **Ranger**, 27 places chacun : coffre, armoire, commode, comptoir, jarre d'alcool.
- **Fourneau** : cuit la nourriture comme le fumoir de Minecraft, et éclaire quand il est allumé.
- **Métier à tisser** : ouvre l'écran de celui de Minecraft.
- **Sac de frappe, mannequin, gong** : bougent et font un bruit quand on les frappe, sans donner d'expérience.
- **Pipa, tambour de danse** : jouent un son quand on clique dessus.
- **Petits objets** (bols, théière, coupes, livres, boulier, miroir…) : posés sur une table basse, ils descendent à sa hauteur.
- Le reste est du décor.

Tous ont leur onglet créatif. **Je montre les images avant de les intégrer.**

## 8. Les habitants

- **Apparence :** corps humain, tenue coréenne ou chinoise selon le métier, plusieurs visages et coiffures, enfants. À l'intérieur, ce sont les villageois de Minecraft : métiers, échanges et lits marchent comme avant. Seuls les habitants des bourgs murim changent : les villageois des anciens villages gardent l'apparence de Minecraft.
- **Journée :** travail le matin, marché et thé l'après-midi, auberge le soir, maison la nuit.
- **Cultivateurs de passage :** les errants du mod viennent boire à l'auberge, puis repartent. Un démoniaque n'entre pas en ami.

| Personnage spécial, avec fenêtre de dialogue | Ce qu'il fait |
|---|---|
| Aubergiste | Repas, chambre pour la nuit |
| Conteur | Rumeurs : direction d'un village ou d'un bâtiment des terres |
| Mendiant | Vend des renseignements plus précis, et parfois faux *(choix par défaut)* |
| Marchand de trésors | Peu d'objets rares ; son stock change tous les 7 jours *(choix par défaut)* |
| Maître du dojo | Duel amical : personne n'y meurt. La récompense sera décidée plus tard |

Les autres habitants gardent la fenêtre d'échange de Minecraft.

**Les disciples** sont les cultivateurs qui existent déjà. On leur donne un poste : entraînement, garde, patrouille, repos. Vaincus, ils sont remplacés après 3 jours *(choix par défaut)*.

### Habitants, disciples et défense (lot 5), choix du 31/12/2026 — images validées, code fait

Un seul lot. Les personnages à dialogue restent au lot 6, les attaques organisées et les fêtes au lot 7.

| Sujet | Choix |
|---|---|
| Tenue | Selon le métier et la région |
| Style | Mélange de hanbok coréen et de hanfu chinois |
| Relief | Tenue peinte sur le corps, plus des accessoires en volume |
| Journée | Visible : travail, marché et thé, auberge, maison ; ils s'assoient |
| Enfants | Ils jouent et imitent les disciples |
| Postes des disciples | Entraînement, garde, patrouille, repos |
| Défense | Contre les monstres et les agresseurs qui approchent |
| Joueur qui frappe un habitant | Un avertissement, puis l'attaque |
| Danger | Les habitants se cachent chez eux |
| Remplacement | Habitant : après 7 jours de jeu. Disciple : après 3 jours |
| Noms | Aucun nom affiché |

**Apparence**

- **Tenues** *(par défaut)* : une par métier du jeu et du mod (herboriste, alchimiste), une pour les habitants sans métier, une pour les enfants. Un métier ajouté par un autre mod porte celle des habitants sans métier.
- **Régions** *(par défaut)* : trois coupes. Chaude (neige, montagne) : col et manches de fourrure. Légère (désert, terres rouges, marais, port) : manches courtes, couleurs claires. Normale ailleurs.
- **Visages** *(par défaut)* : 6 visages et 6 coiffures, hommes et femmes, jeunes et vieux. Le visage reste le même toute la vie de l'habitant.
- **Accessoires en volume** *(par défaut)* : chapeau de paille, chapeau gat, bandeau, chignon, tablier, panier au dos, col de fourrure.
- Seuls les habitants de nos villages changent. Les villageois des autres villages gardent l'apparence de Minecraft.

**Journée** *(heures par défaut)*

| Moment | Ce qu'ils font |
|---|---|
| Matin | Travail à leur poste |
| Après-midi | Marché, puits et maison de thé |
| Soir | Auberge ou maison de thé, assis aux tables ; chez eux s'il n'y en a pas |
| Nuit | Au lit |

- Ils s'assoient sur les sièges et bancs qui existent déjà, et laissent la place à un joueur qui veut s'asseoir.
- Échanges, stocks et naissances marchent comme dans Minecraft : on peut commercer même avec un habitant assis.
- Les enfants courent dans les rues. Le matin, quelques-uns se mettent devant le dojo et répètent les gestes des disciples.
- **Errants de passage** *(par défaut)* : de temps en temps, un cultivateur non démoniaque vient s'asseoir à l'auberge le soir, puis repart le matin.

**Disciples**

| Poste | Ce qu'on voit |
|---|---|
| Entraînement | En rang dans la cour, ou face aux mannequins, le jour |
| Garde | Debout à la porte du dojo et aux portes de la muraille |
| Patrouille | Le tour des rues, surtout la nuit |
| Repos | Méditation, thé et sommeil au dojo |

- Ils tournent plusieurs fois par jour. Il y a toujours au moins un garde ou une patrouille. Le Maître reste au dojo.
- Le nombre par taille ne change pas. Il n'y a jamais plus de membres que prévu, même après un redémarrage.

**Défense**

- **Qui est attaqué :** monstres, cultivateurs démoniaques et bêtes sauvages dangereuses à moins de 24 blocs d'une maison *(distance par défaut)*. Les bêtes paisibles et les errants calmes ne craignent rien.
- **Jusqu'où :** ils ne poursuivent pas à plus de 32 blocs du village, puis reprennent leur poste.
- **Joueur :** au premier coup sur un habitant, un disciple proche lance un avertissement dans la barre d'action. Un autre coup dans les 5 minutes *(par défaut)*, et ceux qui sont proches l'attaquent jusqu'à ce qu'il soit à 32 blocs. Frapper un disciple donne une riposte tout de suite, comme aujourd'hui. Aucune rancune ensuite.
- **Habitants :** ils courent dans la maison la plus proche, ferment la porte, et ressortent quand il n'y a plus de danger depuis 10 secondes *(par défaut)*.
- **Remplaçants :** ils arrivent par la rue, jamais sous les yeux d'un joueur *(par défaut)*. Un habitant remplacé reprend le lit de l'ancien.

**Code**

- Une classe par poste (`village/murim/post`), une fiche de données par tenue ; heures, distances et délais sont en données.
- Les habitants restent des villageois de Minecraft, avec une marque « habitant du village » ; le village garde en mémoire sa zone, ses postes et ceux qui manquent.
- Aucun fichier de collègue touché : `WanderingCultivator` (nmanfaloti) reste tel quel.
- **Villages déjà créés** *(par défaut)* : ceux d'avant ce lot gardent leurs habitants tels quels.

**Performances :** loin de tout joueur, rien ne tourne. Objectif : moins de 2 ms par tick pour un grand village entier *(par défaut)*.

**Tests :** chaque métier et chaque région a une tenue ; la journée suit les heures ; un siège n'a qu'une personne ; un joueur averti, puis attaqué, puis laissé tranquille à 32 blocs ; les habitants se cachent puis ressortent ; un remplaçant arrive une seule fois, même après un redémarrage ; les villageois des autres villages ne changent pas ; un village sans attaque reste paisible une journée entière.

**Ordre :** deux planches d'images à valider (les tenues par métier et par région, une scène au village), puis le code, puis l'essai en jeu.

**Images du lot 5, validées :** [les tenues](villages-de-sectes/lot5-tenues.jpg), [des scènes au village](villages-de-sectes/lot5-scene.jpg), [photos en jeu](villages-de-sectes/lot5-en-jeu.jpg). Dessins : `tools/outfits/village`.

### Personnages spéciaux et dialogues (lot 6), choix du 31/12/2026 — spec validée

Un seul lot. Les fêtes et les attaques restent au lot 7.

| Sujet | Choix |
|---|---|
| Fenêtre | Bandeau en bas de l'écran ; la caméra ne bouge pas, le personnage regarde le joueur |
| Monnaie | Émeraudes pour repas, chambre et renseignements ; cristaux spirituels pour les trésors |
| Chambre | Un vrai lit de l'auberge pour la nuit, et un bonus de Qi au réveil |
| Repas | Plats simples du mod, différents selon la région |
| Conteur | Direction et distance en mots, une rumeur gratuite par jour |
| Mendiant | Position précise, fausse 1 fois sur 5 ; un détail de sa phrase trahit le mensonge |
| Trésors | Herbes et graines, pilules et remèdes, formations et runes, armes et matériaux de forge |
| Duel | On choisit son rival : disciple, Expert ou Maître. Arrêt à 1 cœur, puis soin |
| Récompense du duel | Aucune pour l'instant, sauf son respect |
| Noms | Nom murim et rôle, dans la fenêtre seulement |
| Repère | Une tenue unique et une place fixe |
| Ton | Vivant, un peu d'humour, plusieurs versions |
| Mort | Remplacé après 7 jours, par quelqu'un d'autre |

**Où on les trouve**

| | Petit | Moyen | Grand |
|---|---|---|---|
| Aubergiste, à l'auberge | Oui | Oui | Oui |
| Mendiant, au bord de la rue marchande | Oui | Oui | Oui |
| Conteur, à la maison de thé, le soir à l'auberge | Non | Oui | Oui |
| Marchand de trésors | Non | De passage : 2 jours sur 7 *(par défaut)*, sur la place | Toujours, à la maison des trésors |
| Rival pour le duel | Disciple, Expert | Disciple, Expert, Maître | Disciple, Expert, Maître |

Ils s'ajoutent aux habitants prévus. Ils suivent la journée du village, sauf l'aubergiste qui reste à son comptoir jusqu'à minuit *(par défaut)*. En cas de danger ils se cachent comme les autres.

**La fenêtre**

- Nom et rôle, une phrase qui s'écrit lettre par lettre, et 2 à 6 réponses. Un clic affiche toute la phrase ; réponses à la souris, à la molette ou aux touches 1 à 6 ; Échap pour partir.
- Le jeu continue derrière. Elle se ferme si l'un des deux s'éloigne de plus de 6 blocs *(par défaut)*, est frappé, ou si le personnage doit se cacher.
- Une réponse qu'on ne peut pas choisir reste visible, grisée, avec la raison (« il te manque 3 émeraudes »).
- Plusieurs joueurs peuvent parler au même personnage en même temps.
- Même style que les autres écrans du mod. Textes en français et en anglais.

**Ce qu'ils disent :** 3 à 5 versions de chaque salut, selon l'heure, la pluie, la secte du joueur ou celle du village, et si on se connaît déjà.

**Aubergiste** *(prix par défaut)*

- **Repas :** 3 plats simples par région, 2 à 6 émeraudes. Jamais de plat légendaire.
- **Chambre :** 5 émeraudes, du soir au matin. Un lit libre de l'auberge est réservé au joueur ; les autres ne peuvent pas y dormir. S'il n'y a plus de lit, il le dit et ne fait pas payer.
- **Au réveil :** Qi rempli et récupération de Qi un peu plus rapide pendant 5 minutes *(par défaut)*. Le point de réapparition ne change pas.

**Conteur**

- Il parle d'un autre village ou d'un bâtiment des terres (temple du ciel, forge abandonnée, champ de bataille…), à 3 000 blocs au plus *(par défaut)*.
- « Vers le nord-est, à une demi-journée de marche, un temple dort au-dessus des nuages. » La direction est vraie, la distance est approximative.
- La rumeur gratuite est la même toute la journée ; une autre coûte 3 émeraudes *(par défaut)*.

**Mendiant**

- Pour 8 émeraudes *(par défaut)*, il donne la position (X et Z, à 30 blocs près) d'un lieu rare choisi par le joueur : grand village, bâtiment des terres, ou marchand de trésors.
- Quand il ment, sa phrase contient un signe : il hésite, change un détail, ou évite le regard. Le signe vient de plusieurs phrases, pour ne pas s'apprendre d'un coup.
- Vrai ou faux est décidé avant de payer et ne change pas si on redemande le même jour.

**Marchand de trésors**

- 5 objets *(par défaut)* : un par famille, plus un au hasard. Un seul exemplaire de chacun, partagé entre les joueurs. Le stock change tous les 7 jours.
- Prix en cristaux spirituels, selon la rareté. Rien qui dépasse ce qu'on peut déjà trouver dans les coffres et par la découverte du mod *(par défaut)*.
- Les objets, chances et prix sont en données : un objet ajouté demande une ligne.

**Duel amical**

- On parle à un disciple, un Expert ou au Maître au dojo, le jour. Compte à rebours de 5 secondes dans la cour.
- Le premier à 1 cœur perd. **Personne ne peut mourir**, même par un effet ou une chute : le coup de trop est arrêté. Tous deux sont soignés à la fin ; la faim, l'armure et les objets utilisés ne sont pas rendus *(par défaut)*.
- Sortir de la cour de plus de 10 blocs, c'est abandonner *(par défaut)*. Une vraie attaque arrête le duel sans perdant.
- Les autres disciples regardent et n'interviennent pas. Pas d'avertissement, pas de rancune.
- Un duel à la fois par dojo ; 10 minutes de repos pour ce rival *(par défaut)*.
- **Respect :** celui qui a été battu salue mains jointes et parle autrement à ce joueur, pour toujours.

**Tenues :** aubergiste (tablier, serviette sur l'épaule), conteur (gat et éventail), mendiant (haillons, bol, bâton), marchand (robe riche, bagues, coffre au dos). Le Maître garde la sienne.

**Code**

- `village/murim/talk` : une discussion = un fichier de données `data/ctdmod/ctdmod/talk/*.json` (phrases, conditions, réponses). Une classe par action (payer, louer, raconter, vendre, défier), dans un registre : un personnage de plus ne change pas le reste.
- Le serveur décide de tout ; le client ne fait qu'afficher et renvoyer le numéro de la réponse, vérifié (distance, argent, choix permis).
- Les personnages sont des habitants du lot 5 avec un rôle ; ils sont décrits dans `data/ctdmod/ctdmod/village_notable/*.json` : le bâtiment qu'il leur faut (auberge, maison de thé, maison des trésors), et non la taille du village. Même résultat, et les villages du lot 5 les reçoivent aussi. Le duel a sa propre classe, `village/murim/duel`.
- La recherche d'un lieu est faite une fois par jour et par village, et gardée : elle peut coûter cher. Objectif : aucune pointe de plus de 50 ms *(par défaut)*.
- **Villages déjà créés** *(par défaut)* : ceux du lot 5 reçoivent aussi les personnages ; ceux d'avant ne changent pas.
- `WanderingCultivator` (nmanfaloti) : si le duel oblige à y toucher, ce sera le minimum, et signalé.

**Tests :** chaque phrase existe dans les deux langues ; une réponse interdite ou trop lointaine est refusée ; on ne paie jamais sans recevoir ; un lit loué n'a qu'un occupant ; la direction du conteur est juste ; le mensonge arrive 1 fois sur 5 et a toujours son signe ; le stock est partagé, change à 7 jours et survit à un redémarrage ; un duel ne tue jamais ; un personnage mort est remplacé une seule fois.

**Ordre :** deux planches d'images à valider (les quatre tenues, la fenêtre de dialogue), puis le code, puis l'essai en jeu.

**Corrigé au passage (lot 5) :** les disciples des sectes non orthodoxes attaquaient à vue les visiteurs de leur propre village.

**Images du lot 6, validées :** [les tenues](villages-de-sectes/lot6-tenues.jpg), [la fenêtre](villages-de-sectes/lot6-fenetre.jpg), et [photos en jeu](villages-de-sectes/lot6-en-jeu.jpg). Dessins : `tools/outfits/village/notables.py`.

## 9. Attaques et défense

- Ni golem naturel, ni pillards : à la place, **des bandits et des cultivateurs démoniaques** attaquent.
- Les membres de la secte du village le défendent. Les habitants se cachent.
- Un joueur qui blesse un habitant reçoit d'abord un avertissement ; s'il recommence, il est attaqué jusqu'à ce qu'il s'éloigne de 32 blocs, puis tout se calme *(changé au lot 5)*.

## 10. Fêtes et événements

### Lot 7, choix du 31/12/2026 — spec validée le 01/01/2027

**7a** : le calendrier et les deux attaques. **7b**, les trois fêtes : **annulé le 01/01/2027** ; ce qui parle de fêtes dans cette partie n'est plus à faire.

| Sujet | Choix |
|---|---|
| Rythme | Un événement tous les 5 à 10 jours de jeu, au hasard ; 1 attaque pour 2 fêtes |
| Annonce | Gong, décors la veille, on en parle au village ; un court message au début |
| Dégâts d'une attaque | Des habitants peuvent mourir (remplacés après 7 jours) ; aucun bloc cassé |
| Force des attaquants | Selon la taille du village et le royaume du joueur |
| Défaite | Ils pillent et s'enfuient ; on peut les poursuivre |
| Récompenses | Émeraudes et cristaux, remise chez les marchands, respect, butin |
| Bandits | Tenues à eux, un chef reconnaissable |
| Démoniaques | De nuit, moins nombreux mais plus forts, avec un meneur |
| Marché de nuit | Étals et marchands en plus, plats de fête, enchère |
| Lanternes | Dans le ciel et sur l'eau, petit bonus de Qi |
| Tournoi | Le joueur s'inscrit, 3 duels, prix de la secte, pas de paris |
| Joueur absent | L'événement compte quand même : on en voit les traces au retour |

| Événement | Taille minimum | Quand *(par défaut)* |
|---|---|---|
| Attaque de bandits | Petit | Au crépuscule |
| Raid de cultivateurs démoniaques | Moyen | En pleine nuit |
| Marché de nuit | Petit | Du soir à minuit |
| Festival des lanternes | Moyen | Du soir à minuit |
| Tournoi au dojo | Moyen | Le jour |

### Commun aux événements (7a)

- Chaque village garde la date et le nom du prochain événement. Jamais deux fois le même de suite *(par défaut)*.
- **Une fête** se voit la veille et l'aubergiste, le conteur et les disciples l'annoncent. **Une attaque** n'est pas annoncée la veille ; le conteur ou le mendiant peut parler de « rôdeurs » *(par défaut)*. Le gong sonne quand l'ennemi est vu.
- **Joueur absent :** rien n'est simulé au loin. Au retour, on applique les traces du **dernier** événement seulement, s'il date de moins de 3 jours *(par défaut)* : décors pas encore rangés, ou, si le village a perdu, quelques habitants morts et coffres pillés. Au plus un habitant sur quatre meurt ainsi *(par défaut)* ; jamais les personnages spéciaux ni le Maître.
- Si le joueur part au milieu, l'événement se termine de la même façon.
- En difficulté Paisible, il n'y a pas d'attaque.
- Un joueur qui n'a pas encore visité le village ne tombe pas sur une attaque : la première arrive au plus tôt 3 jours après sa première visite *(par défaut)*.

### Les attaques (7a)

**Nombre d'attaquants** *(par défaut)*

| | Petit | Moyen | Grand |
|---|---|---|---|
| Bandits *(mesuré, voir plus bas)* | 2 et un chef | 12 et un chef | 14 et un chef |
| Démoniaques | Non | 6 et un meneur | 14 et un meneur |

- 2 attaquants de plus par joueur présent après le premier, 21 bandits ou 27 démoniaques au plus *(par défaut)*. Le royaume du joueur le plus avancé règle leur niveau : Disciple, Expert, Maître, comme pour les errants du mod.
- **Bandits :** ils arrivent ensemble par un chemin, à environ 50 blocs, et visent les coffres. Le chef est un Expert.
- **Démoniaques :** brume rouge, ils visent les disciples et les habitants. Le meneur est un Expert, ou un Maître si le joueur a un haut royaume.
- Les habitants se cachent, les disciples défendent, comme au lot 5. Les portes de la muraille restent ouvertes *(par défaut)*.

**Fin de l'attaque**

- **Le village peut gagner seul**, sans le joueur, si sa secte l'a assez bien défendu : les disciples se battent pour de vrai et rien n'est décidé d'avance. Le nombre d'attaquants est réglé pour qu'une secte au complet gagne à peu près 2 fois sur 3 *(par défaut)* ; des disciples morts et pas encore remplacés rendent la défaite plus probable.
- **Joueur absent :** le vainqueur est tiré au sort selon les disciples encore en vie et la force des attaquants. Si le village a gagné : pas de pillage, un habitant mort au plus, et on en parle au village.
- **Gagné :** tous les attaquants sont morts ou en fuite. Les bandits fuient si leur chef meurt et qu'il en reste moins de la moitié *(par défaut)*.
- **Perdu :** ils ont pillé 3 coffres au petit, 6 au moyen, 24 au grand, à 15 secondes chacun *(réglé au 7a)*, ou l'aube se lève. Ils s'enfuient, et disparaissent à 100 blocs du village.
- **Pillage :** seuls les coffres du village que personne n'a ouverts sont vidés, **jamais ceux posés ou déjà ouverts par un joueur**. Le pillard porte le butin : le tuer le rend. Avec Lootr, chacun garde son butin, donc rien n'est vidé ; le pillard porte seulement un butin à lui.

**Récompenses pour ceux qui ont aidé** (avoir blessé au moins un attaquant)

- Le Maître du dojo donne des émeraudes et des cristaux quand on lui parle, dans les 3 jours. Exemple pour un village moyen : 8 émeraudes et 3 cristaux *(par défaut)*. Moitié moins si le village a été pillé.
- **Remise :** 25 % pendant 3 jours chez l'aubergiste, le conteur, le mendiant, le marchand de trésors et les villageois marchands *(par défaut)*.
- **Respect :** les disciples saluent, et les gens du village ont des phrases à eux pour ce joueur, pour toujours.
- **Butin :** armes et objets simples ; le chef laisse mieux que les autres.

### Les fêtes (7b) : annulées le 01/01/2027

Pas de marché de nuit, de festival des lanternes ni de tournoi. Seules les attaques (7a) restent.

### Code

- `village/murim/event` : une classe par événement, dans un registre ; dates, nombres, prix et décors dans `data/ctdmod/ctdmod/village_event/*.json`. Un événement de plus ne change pas le reste.
- L'état est gardé avec le village et survit à un redémarrage. Les duels du lot 6 servent au tournoi, les discussions du lot 6 aux annonces, à l'inscription et aux récompenses.
- `/ctd dev village event <nom>` lance un événement tout de suite.
- `WanderingCultivator` (nmanfaloti) : si une attaque oblige à y toucher, ce sera le minimum, et signalé.
- Objectif : 27 attaquants et un grand village sans pointe de plus de 50 ms *(par défaut)*.

**Tests 7a :** une secte au complet gagne plus souvent que vidée de ses disciples ; rythme de 5 à 10 jours et 1 attaque pour 2 fêtes ; taille minimum respectée ; rien en Paisible ; une attaque reprend après un redémarrage ; un coffre de joueur n'est jamais touché ; le butin volé est rendu une seule fois ; la récompense n'est donnée qu'une fois, et seulement à qui a aidé ; aucun attaquant ne reste après la fin ; les traces d'absence ne s'appliquent qu'une fois.

**Précisions du code (7a) :**

- **Mesure :** combats réels, sans joueur, secte au complet. Bandits : petit 6 victoires sur 10 ; moyen 6 sur 12 ; grand 6 sur 9. Démoniaques : moyen 9 sur 10 ; grand 3 sur 3. Une partie de ces combats date d'avant les dernières retouches des disciples ; avec le code final : bandits 1 sur 3 au moyen et 1 sur 3 au grand, démoniaques 4 sur 5 et 2 sur 2. Depuis que les disciples trouvent mieux leur chemin et lâchent une cible hors d'atteinte (01/01/2027), grand village : bandits 3 sur 3, démoniaques 5 sur 5.
- Les disciples quittent leur poste et se partagent les attaquants les plus proches et courent vers eux, même à l'autre bout du bourg, jusqu'à la fin. Ils passent d'abord par la porte du dojo, car ses murs l'entourent.
- Un disciple resté 10 secondes dans l'eau ou sous terre revient par une rue, si aucun joueur ne le voit.
- Une bande ne part jamais d'un endroit séparé du village par l'eau.
- Démoniaques : ils ont aussi gagné quand un habitant sur quatre est mort.
- Sans Maître au dojo (petit village), n'importe quel disciple donne la récompense.
- Une nuit passée au lit pendant l'heure d'une attaque compte comme une absence.
- Une fête tirée au sort ne donne rien, et c'est voulu : les attaques restent rares, une tous les 15 à 30 jours de jeu en moyenne. Pour changer : `kinds` du calendrier, dans `village_life/default.json`.
- `CultivatorRenderer` (nmanfaloti) : 2 lignes pour la tenue des bandits. `WanderingCultivator` n'a pas été touché.

**Code du 7a fait**, [photos en jeu](villages-de-sectes/lot7a-en-jeu.jpg).

**Images du 7a, validées :** [les bandits](villages-de-sectes/lot7a-tenues.jpg). Dessins : `tools/outfits/village/raiders.py`.

**Ordre :** planche des bandits et du chef à valider, code du 7a, essai en jeu.

## 11. Les villages d'avant

- Plaine et savane retrouvent leurs villages de Minecraft *(lot 3c ; ils avaient été retirés au lot 2)*.
- Les nôtres comptent comme villages pour le jeu : cartes, chats, `/locate structure #minecraft:village`.
- Les maisons que d'autres mods ajoutent à ces villages se voient donc.

## 12. Découpage du code

| Élément | Rôle |
|---|---|
| `data/ctdmod/ctdmod/village_style/*.json` | Une ambiance : sectes, blocs, meubles qui changent, bâtiments permis |
| `data/ctdmod/ctdmod/village_size/*.json` | Une taille : bâtiments, nombres, place du dojo, limites, postes |
| `data/ctdmod/ctdmod/village_building/*.json` | Un bâtiment : son dessin, sa porte, ses habitants ; écrit par `make.py` |
| `village/murim/plan/VillagePlanner` | Choisit les places sur le terrain ; ne pose rien |
| `village/murim/MurimVillageStructure` et ses pièces | Pose bâtiments, rues, eau et champs |
| `village/murim/Residents` | Crée et remplace habitants et disciples |
| `village/murim/post/*` | Un poste par classe |
| `village/murim/event/*` | Un événement par classe, dans un registre |
| `village/murim/talk/*` | Les dialogues, écrits en données |
| `client/village/*` | Apparence et fenêtre de dialogue |
| `tools/village/murim/*` | Dessine bâtiments et textures |

- Réutilisés : `Terrain`, `LandmarkPiece`, `Sect.enlist`, `CultivatorArrivals`, les métiers existants.
- Une ambiance, un bâtiment ou un événement de plus ne change pas le reste.
- `WanderingCultivator` n'a pas été touché.

## 13. Performances

- Choisir la place d'un grand village : **moins de 50 ms**. La pose suit les chunks, comme dans Minecraft.
- Loin de tout joueur, habitants et disciples ne réfléchissent pas, et aucun événement ne se joue : on en voit seulement les traces au retour (partie 10).
- Mesures du 01/01/2027 dans une grande ville (75 habitants, 19 disciples), pour 600 ticks, monde compris :

| Moment | Avant | Après |
|---|---|---|
| Soir | 13,7 à 15,3 s | 7,3 s |
| Attaque de 15 bandits | 19,2 à 22,3 s | 8,6 s |

- **Chemins des habitants :** ils cherchent leur chemin plus loin que dans Minecraft, sinon ils ne trouvent pas les étages. Une place qu'on ne peut pas atteindre n'est pas recherchée à nouveau tout de suite. Qui n'avance plus pendant 10 s choisit une autre place.
- **Combats :** une cible hors d'atteinte est abandonnée après 10 s, puis oubliée 20 s.

## 13 bis. Retouches demandées le 01/01/2027 — code fait

| Remarque | Ce qui change |
|---|---|
| Trou entre une fenêtre et une porte | Les fenêtres se collent aux portes coulissantes |
| Portes doubles | Les deux battants s'ouvrent et se ferment ensemble |
| Coffres et armoires sans animation | Couvercle, portes et tiroirs bougent : coffre, armoire, commode, comptoir, jarre |
| Lits dans les murs, trous | Lits remis dans la pièce ; l'outil refuse maintenant un meuble posé dans un mur ou sur un lit |
| Poteau coupé par une fenêtre ou une porte | Le mur continue sous la fenêtre et au-dessus de la porte |
| Tonneaux et foin qui flottent | Charrettes refaites, le chargement est posé dessus |
| Trou au-dessus de la porte de la grande auberge | Fermé par une fenêtre |
| Guqin | Clic droit : la note dépend de l'endroit touché, grave à gauche, aigu à droite |
| Escaliers | Deux nouveaux blocs, murim et laque rouge, ajourés : marches fines posées sur deux limons en pente |
| Pas assez de gardes | Plus de disciples, et plus de gardes et de patrouilles à chaque heure |
| Autres PNJ dans la zone de duel | Ils vont regarder du bord ; un coup perdu ne les blesse pas |
| Trop peu d'habitants en ville | Voir le tableau des tailles |
| Poteau au-dessus d'un seul battant de porte | Le mur continue au-dessus de toute la porte |
| Dojo trop petit dans les moyens et les grands | Deux nouveaux dojos, images validées |

- Photos : [meubles ouverts, escaliers, auberge, dojo](villages-de-sectes/retouches-en-jeu.jpg).
- **Dojo moyen** (33 × 37) : une cour, une salle à deux toits, un dortoir, une salle d'étude, la tour du tambour.
- **Grand dojo** (45 × 57) : une cour avec scène de combat, deux tours, deux dortoirs, l'armurerie, la bibliothèque, la salle du Maître à trois toits, puis un jardin et sa maison. La ville recule sa muraille pour lui faire la place.
- Au bord de l'eau, les grands bourgs prennent le dojo moyen : la place manque pour le grand.
- [Images des dojos](villages-de-sectes/dojos-agrandis.jpg), [escaliers](villages-de-sectes/escaliers.jpg), [le grand dojo en jeu](villages-de-sectes/dojo-en-jeu.jpg).
- Dans les données, `dojo/town` et `dojo/city` sont des tailles du même genre de bâtiment, `dojo`.
- Les villages déjà créés gardent leurs bâtiments ; les nouveaux disciples y viennent quand même.
- Fichier d'un coéquipier touché : le guqin (llogeve2) a sa propre classe, `GuqinBlock`, au lieu de `DecorBlock`.

## 14. Lots

Un lot à la fois, avec images avant de coder, puis essai en jeu.

| Lot | Contenu |
|---|---|
| 1a | Les blocs de construction |
| 1b | Les meubles |
| 2 | Petit village tempéré : maisons, dojo, plan, remplacement des villages |
| 3a | Placement plus rapide, puis village moyen |
| 3b | Grand village et muraille |
| 3c | Lootr, villages normaux, `/locate`, terrassement |
| 4a | Désert et terres rouges |
| 4b | Neige et montagnes |
| 4c | Marais et jungle, bords de mer |
| 4d | Rivières et lacs |
| 5 | Apparence, journée des habitants, disciples et défense |
| 6 | Personnages spéciaux et dialogues |
| 7 | Événements et attaques |

## 15. Critères d'acceptation

- Tests, sans hasard : même graine, même village ; rien ne se chevauche ; chaque porte atteinte à pied ; aucune case noire ; chaque ambiance et chaque taille trouvent leur place dans un vrai monde.
- Aucun village du Démon Céleste.
- Sans attaque, un village reste paisible une journée entière. Un disciple remplacé ne l'est jamais deux fois après un redémarrage.
- `/ctd dev village <ambiance> <taille> [secte]` pose un village devant soi, et `/ctd dev village event <nom>` lance un événement.

## 16. Hors périmètre

Grands sièges, entrée dans une secte, missions, réputation, récompense du duel, équilibrage.
