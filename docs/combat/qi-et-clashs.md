# Le combat voulu, les techniques de Qi et les clashs

Le duel à l’arme reste le cœur du combat. Les techniques de Qi s’y ajoutent comme de grands moments préparés, et deux attaques qui se touchent se départagent par leur puissance. La première partie résume le combat voulu pour le mod ; **le reste est une proposition, rien n’est codé.**

Voir aussi : [les armes en chiffres](armes.md) · [animations, modèles et effets](animations-modeles-effets.md)

## Les règles du combat voulu

1. **Lire avant de frapper.** Chaque attaque s’annonce. Rouge : on la dévie. Doré : on l’esquive.
2. **Casser la posture, puis exécuter.** La vie seule ne décide pas d’un duel. Bien défendre fait autant avancer que bien attaquer.
3. **Frapper engage.** On ne peut pas marteler sans risque, et le coup lourd se paie s’il rate.
4. **Le Qi est un capital.** Il paie les techniques. Vidé, il laisse en surchauffe, donc fragile.
5. **Les styles changent la façon de jouer.** Ils se débloquent par le royaume et un manuel, et se changent en plein combat.
6. **V attaque, V maintenu change le combat.** La technique secrète se mérite par la maîtrise du style.
7. **Les pouvoirs d’arme sont réservés aux armes divines.** Une arme mortelle reste sobre.
8. **Le spectacle compte.** Comme dans un manhwa : grands gestes, sol fendu, ciel assombri.
9. **Tout se teste à égalité.** Les ennemis suivent les mêmes règles que les joueurs. Le serveur décide.
10. **Le monde est respecté.** Les murs protègent, les alliés ne se blessent pas, les constructions ne sont pas cassées.
11. **L’équilibrage vient après** les bonus de royaume.

## Proposition : les techniques de Qi

Le risque principal est que les grosses attaques rendent les armes inutiles. Je propose donc qu’elles soient plus fortes, mais plus lentes, plus chères et possibles à interrompre.

### Trois échelles

| Échelle | Taille | Préparation | Coût en Qi | Usage |
| --- | --- | --- | --- | --- |
| Technique d’arme (existe) | 2 à 9 blocs | presque aucune | 3 à 8 % | Dans l’échange de coups |
| Art de Qi | 8 à 16 blocs | 1 à 1,5 s | 15 à 25 % | Ouvrir ou punir |
| Art suprême | 24 à 48 blocs | 3 à 4 s | 50 % et plus | Retourner un combat |

### Ce qui garde le duel utile

- **On peut interrompre.** Briser la posture du lanceur annule tout, et le Qi dépensé est perdu.
- **On prépare avec l’arme.** Un combo, une parade ou un ennemi brisé donne la seconde nécessaire pour lancer.
- **On peut survivre.** La zone se voit au sol avant de tomber. Une esquive parfaite traverse l’onde, un mur protège, la garde réduit.
- **On ne peut pas répéter.** Un art suprême laisse en surchauffe, donc vulnérable.
- **L’arme colore l’art.** Même technique, forme différente : croissant pour la faux, colonne pour la lance, pluie pour l’arc.

### Quelques exemples

| Art | Arme | Forme |
| --- | --- | --- |
| Mille Lames | Épée | Une nuée de lames de Qi tombe devant soi |
| Lune qui fend la mer | Katana | Une seule coupe longue de 40 blocs |
| Paume du Bouddha | Gantelets | Une main géante descend du ciel |
| Dragon des Neuf Cieux | Lance | Un dragon de Qi traverse le champ en ligne |
| Nuit des Moissons | Faux | Un croissant s’étend tout autour |

### Réutiliser l’existant

Les attaques de flamme (touche R) ont déjà une charge, une grande zone et une taille qui grandit avec le royaume. Je partirais de cette base pour en faire un système commun, décrit par des fichiers comme les styles.

## Proposition : les clashs

Quand deux attaques ennemies se touchent, la plus puissante gagne, et la différence décide de ce qu’il en reste.

```mermaid
flowchart TD
    A[Deux attaques se touchent] --> B{Camps ennemis ?}
    B -- non --> C[Elles se traversent]
    B -- oui --> D[On compare les puissances]
    D --> E["Presque égales : lutte de 2 s, on pousse avec son Qi, puis explosion"]
    D --> F["Une plus forte : la faible est détruite, la forte continue affaiblie"]
    D --> G["Deux fois plus forte : elle balaie l'autre et garde toute sa force"]
```

### La puissance

**Puissance = force de la technique × charge × royaume et rang de l’arme × maîtrise × élément**

| Écart entre les deux | Résultat | Exemple |
| --- | --- | --- |
| Moins de 15 % | Lutte | 100 contre 90 |
| De 15 % au double | La gagnante garde la différence | 100 contre 60 : il reste 40 |
| Le double ou plus | La gagnante garde tout | 100 contre 40 : il reste 100 |

- Ce qui reste règle les dégâts, la taille et l’image de l’attaque : on voit qu’elle a perdu de la force.
- L’élément donnerait un bonus de 20 % au plus. Les cinq éléments existent déjà dans la forge.

### La lutte

Les deux attaques restent collées, le point de contact avance vers le plus faible. Chacun pousse en appuyant en rythme, comme dans le duel de lames actuel, et chaque appui coûte du Qi. Le perdant reçoit l’explosion et perd beaucoup de posture. À égalité, elle repousse les deux.

Un troisième combattant peut frapper un des deux pendant la lutte. En groupe, lutter est donc un risque.

### Selon les attaques

| Rencontre | Résultat proposé |
| --- | --- |
| Coup lourd contre coup lourd | Duel de lames, déjà en jeu |
| Coup léger contre art de Qi | Pas de clash, le coup est balayé |
| Flèche contre onde | La flèche est détruite, sauf une flèche chargée |
| Deux arts de même échelle | Comparaison, comme au schéma |
| Art de Qi contre art suprême | Presque toujours balayé, mais il l’affaiblit un peu |
| Trois attaques ou plus | Deux par deux, la plus forte d’abord |

### Ce qu’on doit voir

1. **Contact** : un court silence, le jour s’assombrit, un anneau de lumière au point de choc.
2. **Lutte** : les deux couleurs se repoussent, le sol se fend dessous.
3. **Rupture** : l’attaque perdante éclate en morceaux et la gagnante passe à travers.

### Garde-fous techniques

- Le serveur compare des formes simples (sphère, cône, ligne, colonne), jamais les images.
- Deux attaques ne se comparent qu’une fois, et le nombre d’attaques géantes en même temps est limité.
- Les effets lointains sont allégés, et l’image suit les options d’accessibilité.

## Ordre de travail proposé

1. Donner à toute attaque de zone une forme, une puissance et un camp, flammes comprises.
2. Clash simple : la plus puissante gagne et continue affaiblie.
3. La lutte, quand les deux se valent, en reprenant le duel de lames actuel.
4. Un premier art de Qi, pour une seule arme, jusqu’à ce qu’il plaise en jeu.
5. Un premier art suprême, puis les autres armes.
6. Les éléments en dernier : ils ajoutent des cas à équilibrer.

## Ce qu’il reste à trancher

- **Puissance** : le royaume peut-il écraser l’habileté ? Je conseille un avantage réel mais limité, pour qu’un joueur plus faible puisse gagner une lutte.
- **Armes contre Qi** : un coup d’arme peut-il couper un art ? Je conseille oui, seulement avec un coup lourd chargé et contre un art de Qi, jamais un art suprême.
- **Décor** : les arts suprêmes cassent-ils des blocs ? Je conseille non par défaut, avec une option de serveur.
- **Touches** : combien d’arts équipés à la fois ? Je conseille deux arts et un suprême.
- **Apprentissage** : manuels, maîtres ou percées de royaume ? Je conseille le manuel, avec un royaume minimum, comme pour les styles.
