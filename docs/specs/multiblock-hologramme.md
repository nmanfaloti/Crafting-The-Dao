# Spec : Aperçu holographique et construction automatique des multiblocs

Statut : validée le 2026-12-23.

## Objectif
Avec le lorgnon, une touche réglable affiche en hologramme les blocs qui manquent à une structure et l'endroit où les poser, à la manière de Schematica. Un accroupi + clic droit sur le bloc principal pose automatiquement la structure, pièce par pièce, avec les blocs de l'inventaire du joueur.

## Comportement attendu

### Hologramme
- Quand l'infobulle du lorgnon affiche « Structure incomplète », elle ajoute une ligne avec le nom de la touche, par exemple « [H] Afficher l'emplacement des blocs ».
- La touche se règle dans Options → Commandes → Crafting The Dao. Par défaut : **H**.
- La touche active ou désactive l'hologramme de la structure visée.
- Chaque bloc manquant s'affiche en fantôme translucide, à sa place et avec sa texture. Un emplacement occupé par un mauvais bloc s'affiche en rouge. Les blocs déjà bien posés ne s'affichent pas.
- L'hologramme disparaît tout seul quand la structure est formée, quand le joueur s'éloigne à plus de 32 blocs, ou quand il rappuie sur la touche.
- Une seule structure à la fois : viser un autre cœur et appuyer remplace l'hologramme.
- Uniquement visuel, côté client : aucun paquet réseau.

### Construction automatique
- Accroupi + clic droit main vide sur le bloc principal d'une structure **incomplète** lance la construction.
- Les pièces sont posées une par une (son et particules), prises dans l'inventaire du joueur. En créatif, rien n'est consommé.
- Vitesse : écart entre deux pièces = 20 ticks ÷ nombre de pièces, au moins 1 tick. Bronze (4 pièces) : 1 toutes les 5 ticks, soit 1 s. Jade (9) : 1 toutes les 2 ticks, soit environ 1 s. Dragon (61) : 1 par tick, soit environ 3 s.
- Un emplacement occupé par un autre bloc n'est jamais remplacé. S'il manque des blocs dans l'inventaire, la construction pose ce qu'elle peut. Un message de fin résume ce qui reste (« Il manque : 2 × Pied de chaudron en bronze ; 1 emplacement occupé »).
- Arrêt : le joueur s'éloigne à plus de 8 blocs, se déconnecte, le cœur est cassé, ou le joueur refait accroupi + clic droit.
- Une fois tout posé, la structure se forme comme d'habitude.

### Cas limites
- Une structure déjà formée garde le comportement actuel : accroupi + clic droit sur le chaudron reprend les items.
- Sur une structure incomplète, accroupi + clic droit sert à construire (et non plus à reprendre les items).
- Deux joueurs ne construisent pas la même structure en même temps : le second reçoit « construction déjà en cours ».

## Découpage

| Élément | Rôle |
|---|---|
| `multiblock/MultiblockBuilder` | Serveur : construction progressive d'une structure pour un joueur (file des pièces, écart entre deux poses, prise dans l'inventaire, arrêt, résumé final). |
| `multiblock/MultiblockBuilds` | Liste des constructions en cours, une par structure ; tick serveur, arrêt à la déconnexion. |
| `multiblock/MultiblockController` | Ajout de `structure()` pour accéder au motif de n'importe quel contrôleur. |
| `client/multiblock/HologramKey` | La touche réglable et l'activation de l'hologramme sur la structure visée. |
| `client/multiblock/MultiblockHologram` | Dessin des blocs fantômes (translucides, rouges si occupés). |
| `AlchemyCauldron` | Accroupi + clic droit sur une structure incomplète lance la construction. |
| `AlchemyCauldronInsight` | Ligne indiquant la touche de l'hologramme. |
| Traductions en/fr | Touche, messages, ligne d'infobulle. |

## Extensibilité
- Tout passe par le système multibloc générique : la forge, les formations, etc. auront l'hologramme et la construction automatique sans code en plus.
- L'assemblage déclenché par un item (marteau de forge) reste prévu : la construction pose les blocs, puis l'assemblage suit les règles du motif.

## Hors périmètre
- Prendre les blocs dans des coffres ou un sac.
- Tourner la structure (motifs symétriques).
- Hologramme visible à travers les murs.
- Charger un schéma arbitraire à la Schematica.

## Critères de validation
- Gametests : construction complète avec inventaire complet ; construction partielle et résumé exact ; aucun bloc occupé remplacé ; écart entre deux pièces respecté ; arrêt quand le joueur s'éloigne ; formation à la fin.
- En jeu, dans `ctd-test` : la touche affiche et masque l'hologramme ; emplacements occupés en rouge ; touche réglable ; construction visible pièce par pièce et assez rapide ; rien consommé en créatif.
