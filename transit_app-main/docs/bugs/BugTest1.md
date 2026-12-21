# Acceptation de coûts négatifs dans Dijkstra

**Trouvé par** : Ian Lazo Sojo — **Corrigé par** : Ian Lazo Sojo — **Commit de la correction** : 12-19-2026

## Symptôme

La classe `ShortestPath` acceptait des coûts négatifs dans les objets `Step`. Cela pouvait provoquer un calcul de chemin incorrect, puisque l'algorithme de Dijkstra suppose que les coûts sont non négatifs.

## Étapes pour reproduire

1. Ouvrir la classe `ShortestPath`.
2. Créer un objet `Step` avec un coût de `-5`.
3. Constater que le constructeur accepte cette valeur sans lancer d'exception.

## Résultat attendu / obtenu

**Attendu :** le programme refuse un coût négatif et lance une `IllegalArgumentException`.

**Obtenu avant la correction :** le programme acceptait le coût négatif.

## Recherche

J'ai examiné le record `Step` dans `ShortestPath.java`. Sa documentation indiquait que le coût devait être supérieur ou égal à zéro, mais aucune validation n'était présente dans son constructeur.

## Cause

Le constructeur du record `Step` ne vérifiait pas la validité du coût fourni. L'algorithme de Dijkstra pouvait donc recevoir une valeur incompatible avec ses hypothèses.

## Correction

J'ai ajouté une validation dans le constructeur compact du record `Step`. Une exception `IllegalArgumentException` est maintenant lancée lorsque le coût est négatif ou égal à `NaN`.

## Test de non-régression

**Nom :** `rejectsNegativeStepCost`

Ce test vérifie qu'un coût de -5 est refusé par le constructeur. Il échouait avant la correction et réussit après celle-ci.