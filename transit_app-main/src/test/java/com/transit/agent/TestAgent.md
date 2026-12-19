### Test unitaire — Paquetage Agent

**Nom du test :** `previousPositionIsUpdatedWhenMovementIsStopped`

**Comportement vérifié :** Ce test vérifie que la méthode `previousX()` conserve correctement la position précédente lorsque l'objet `Movement` est arrêté et qu'un tick est exécuté.

**Cas limite couvert :** Le déplacement n'a aucune destination et reste immobile pendant l'exécution de `step()`.

**Résultat attendu :** Le déplacement demeure arrêté et la position précédente correspond à la position actuelle.

#### Fait par : Ian