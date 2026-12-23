# TODO

## Infobulles des items

- [ ] **Refaire les infobulles de manière propre et extensible, pour tout le mod.**
  Aujourd'hui, seul le grade d'alchimie a une infobulle, codée en dur dans
  `client/CTDTooltipHandler.java`. Il faut un système commun où chaque info
  (grade, âge d'une plante, affinité élémentaire, qualité de forge, etc.)
  déclare ce qu'elle affiche, au lieu d'ajouter un cas par info dans le handler.
- [ ] **Afficher les infos sans appuyer sur Shift quand c'est court.**
  S'il n'y a qu'une seule info, et qu'elle est courte, l'afficher directement.
  Garder « Maintenir Shift » seulement quand il y a plusieurs infos ou des
  infos longues.

## Problèmes repérés

- [ ] `spirit_stones` : pas de dureté (cassé en un coup à la main) et pas de
  loot table (ne se drop pas). Faire comme pour le chaudron d'alchimie.
- [ ] Les recettes `misc/elbaboss`, `ore/spirit_stones` et `ore/spirit_crystal`
  ne se chargent pas : leurs ingrédients sont écrits `"minecraft:emerald"`,
  un format qui n'existe qu'à partir de la 1.21.2. En 1.21.1, il faut écrire
  `{ "item": "minecraft:emerald" }`.
- [ ] Modèles manquants : `models/item/spirit_stones.json`,
  `models/item/spirit_crystal.json`, et le variant du blockstate `spirit_stones`.
- [ ] Branche `dev` : un serveur dédié plante au démarrage, parce que le handler
  de `SyncCultivationPayload` (`CTDNetworking`) appelle `Minecraft.getInstance()`.
  Déplacer ce handler dans une classe chargée uniquement côté client.
- [ ] PR #4 (Tribulation) : la caméra de la cinématique peut partir si le joueur
  bouge la souris, et `oeil.png` fait 10 Mo (3840x2112). La moitié de la
  résolution suffirait probablement.
- [ ] `build.gradle` est dans `.gitignore` alors qu'il est suivi par git sur
  `main`. Sur `dev`, il n'est pas suivi du tout, donc la branche ne compile pas
  après un clone.
