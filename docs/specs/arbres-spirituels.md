# Arbres spirituels

Réalisé le 2026-12-28. Code dans `net.ctd.ctdmod.orchard`, déclarations dans `CTDOrchard`, nombres dans `OrchardSettings`, tests dans `OrchardGameTests`.

La poudre d'os ne leur fait rien. Le Qi de la Terre Spirituelle les presse, comme les herbes (`Garden.speed`).

| Arbre | Part de | Récolte |
|---|---|---|
| Pêcher d'Immortalité | cerisier du jeu (bois, forme) | pêches sous les feuilles : fleur, verte, mûre, d'immortalité |
| Théier Spirituel | nouveau buisson, façon azalée | 2 à 3 feuilles par cueillette, le double à l'aube (23000 à 1500) ; le buisson reste |
| Bambou de Jade | bambou du jeu | se coupe au-dessus du pied, monte à 9-14 blocs, sa pointe luit |

## Pêches
- Une feuille naturelle dont le dessous est libre peut fleurir ; deux fruits sont à plus de 2 blocs l'un de l'autre. Les feuilles posées par un joueur ne donnent rien.
- Pêche Spirituelle : soigne, rend 15 % de la réserve de Qi, laisse son noyau une fois sur quatre.
- Pêche d'Immortalité : une pêche mûre dont le tronc est sur une Terre Spirituelle pleine en boit les trois points. Remplit la réserve et donne Longévité pendant 20 minutes.
- Longévité : fait revenir une fois de la mort avec la moitié de la vie, après toutes les autres protections. Ni le vide ni la Tribulation ne sont refusés.

## À l'état sauvage
Tags `wild_immortal_peach`, `wild_spirit_tea`, `wild_jade_bamboo` ; fréquence dans `worldgen/placed_feature`. Un pêcher sauvage est sur de la terre ordinaire : il ne donne pas d'or tel quel.

## Images
`tools/orchard_art.py` dessine tout.
