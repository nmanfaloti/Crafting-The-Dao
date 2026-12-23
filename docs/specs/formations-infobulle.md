# Specs : infobulle du cœur de formation

Validées le 2026-12-23. Utilisent le système du [Lorgnon du Discernement](lorgnon-tooltip.md).

## Comportement attendu

| Ligne | Contenu | Sans lorgnon |
|---|---|---|
| **État** | « Accumulation de Qi active : zone 7×7 », ou « Éteinte » | Non |
| **Problème** | Pas de plan, plan illisible, drapeaux manquants, pas de cristaux | **Oui** |
| **Étape suivante** | « Clic droit main vide pour activer » (si le joueur peut l'activer) | Non |
| **Détails** (accroupi) | Temps restant, cristaux et leur grade, propriétaire, niveau de maîtrise | Non |

- Les drapeaux n'ont pas d'infobulle : le cœur dit déjà ce qui manque.
- Le temps restant est en minutes, mis à jour chaque minute.
- Le nom du propriétaire reste affiché quand il est hors ligne.

## Découpage

| Fichier | Rôle |
|---|---|
| `blockentity/formation/FormationCoreInsight` | Écrit les lignes |
| `FormationCoreEntity` (modifié) | Fournit l'infobulle et envoie aux joueurs les données nécessaires |
| Fichiers de langue | Nouveaux textes |

## Hors périmètre

Le lorgnon lui-même et l'infobulle du chaudron.

## Critères de validation

1. Le projet compile et les vérifications des formations passent toujours.
2. En jeu, l'infobulle est correcte avec et sans lorgnon, et accroupi.
3. L'infobulle du chaudron marche toujours.
