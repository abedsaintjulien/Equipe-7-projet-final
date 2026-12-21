
# Affichage limité à cinq clients dans la file d'attente Uber

**Trouvé par** : [Abed Saint Julien]  
**Corrigé par** : [Abed Saint Julien]  
**Commit de la correction** : [Bug de Abed Saint Julien]

## Symptôme

Lorsqu'un grand nombre de clients attendent un Uber, le tableau de bord affiche correctement le nombre total de clients en attente, mais seulement les cinq premiers clients dans la liste détaillée.

Les autres clients ne sont pas visibles, même s'ils sont toujours présents dans la file d'attente.

## Étapes pour reproduire

1. Lancer la simulation.
2. Sélectionner un scénario qui génère plusieurs clients Uber en attente.
3. Attendre que le nombre de clients Uber dépasse cinq.
4. Observer la section « File d'attente » du tableau de bord.

## Résultat attendu / obtenu

**Résultat attendu :**

Tous les clients qui attendent un Uber doivent être consultables dans la liste, avec une barre de défilement lorsque le nombre de clients dépasse l'espace disponible.

**Résultat obtenu avant correction :**

Le nombre total de clients est affiché, mais seulement cinq clients apparaissent dans la liste détaillée.

## Recherche

L'analyse de la classe `UberQueuePanel` a permis d'identifier deux éléments :

- La constante `SHOWN` était fixée à 5.
- La méthode `refresh()` utilisait une boucle limitée à `SHOWN`, ce qui empêchait l'affichage des clients supplémentaires.

## Cause

Dans la classe `UberQueuePanel`, la constante `SHOWN` limitait le nombre de lignes créées à cinq.

La méthode `refresh()` parcourait également uniquement ces cinq lignes.

Par conséquent, les clients supplémentaires présents dans la file d'attente n'étaient jamais représentés dans le panneau.

## Correction

La classe `UberQueuePanel` a été modifiée pour :

- Ajouter automatiquement des lignes lorsque le nombre de clients augmente.
- Retirer les lignes inutilisées lorsque le nombre de clients diminue.
- Placer la liste des clients dans un `JScrollPane`.
- Limiter la hauteur de la zone de défilement à 130 pixels.
- Afficher la barre verticale uniquement lorsque nécessaire.

La liste peut maintenant contenir tous les clients en attente sans augmenter indéfiniment la hauteur du tableau de bord.

## Test de non-régression

**Test :** `displaysAllWaitingUberCustomersInsideScrollablePanel`

fichier: `test/java/com.transit/ui/UberQueuePanelTest.java`

Ce test crée un snapshot contenant huit clients Uber en attente.

Il vérifie que :

- Le panneau contient un `JScrollPane`.
- Les huit clients possèdent une ligne dans la liste.

Le test échouait avec l'ancienne implémentation et doit réussir avec la correction.
