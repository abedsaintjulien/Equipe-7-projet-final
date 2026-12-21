# Exploration — CarNBus
**Sections 8, 9 et 10**

---

# Section 8 — UI : Interface utilisateur

## Question 8.1 — Pourquoi la ville est-elle dessinée une seule fois dans une image (`MapRenderer`) ?

La ville est dessinée une seule fois parce que ses éléments sont statiques : les routes, les intersections, les arrêts et les lignes de bus ne changent pas pendant la simulation.

Dans la classe `MapRenderer`, la méthode `render()` dessine ces éléments dans une image de type `BufferedImage`.

Cette image est ensuite conservée dans `SimulationPanel`, dans l'attribut `mapImage`. Elle est réutilisée à chaque affichage au lieu de redessiner toute la ville.

L'image est recréée seulement si elle n'existe pas ou si la taille du panneau change.

Si on redessinait les 1 000 tronçons 60 fois par seconde, cela demanderait beaucoup de calculs inutiles et pourrait ralentir l'interface. Le cache permet donc d'améliorer les performances.

**Concept important :** on sépare les éléments statiques (la carte) des éléments dynamiques (les bus, les Uber et les clients).

## Question 8.2 — Comment `SimulationPanel` rend-il le mouvement fluide avec un moteur à 20 ticks par seconde ?

Le moteur met à jour les positions des véhicules 20 fois par seconde, tandis que l'interface peut afficher environ 60 images par seconde.

Pour éviter que les véhicules semblent avancer par petits sauts, `SimulationPanel` utilise une technique appelée interpolation.

Dans la méthode `drawVehicles()`, le programme calcule la variable `alpha` :

```java
double alpha = Math.clamp(
    (double) (System.nanoTime() - snapshot.publishedAtNanos())
        / snapshot.tickPeriodNanos(),
    0.0, 1.0);
```

Cette variable représente la progression du temps entre deux mises à jour du moteur. Elle est limitée entre 0 et 1.

Ensuite, le programme calcule la position affichée :

```java
double x = v.previousX() + (v.x() - v.previousX()) * alpha;
double y = v.previousY() + (v.y() - v.previousY()) * alpha;
```

- `previousX()` et `previousY()` représentent l'ancienne position.
- `x()` et `y()` représentent la nouvelle position.
- `alpha` détermine la progression entre les deux positions.

Par exemple, si `alpha = 0.5`, le véhicule est affiché à mi-chemin entre son ancienne et sa nouvelle position.

Cela permet d'obtenir un mouvement plus fluide même si le moteur ne fonctionne qu'à 20 ticks par seconde.

**Concept important :** l'interpolation calcule des positions intermédiaires entre deux états connus.

## Question 8.3 — Qui appelle `DashboardPanel.refresh()`, sur quel thread et à quelle fréquence ?

C'est la classe `MainWindow` qui appelle `DashboardPanel.refresh()`.

Dans son constructeur, elle crée un minuteur Swing :

```java
new Timer(FRAME_MILLIS, e -> {
    canvas.repaint();
    dashboard.refresh();
}).start();
```

La constante `FRAME_MILLIS` vaut 16 millisecondes.

Le minuteur appelle donc `refresh()` environ 62,5 fois par seconde, soit approximativement 60 fois par seconde.

Cette méthode est exécutée sur l'EDT (*Event Dispatch Thread*), le thread responsable de l'interface Swing.

Elle récupère le dernier `Snapshot` de la simulation et met à jour les informations du tableau de bord.

**Concept important :** l'EDT doit gérer les composants Swing. Le moteur de simulation travaille séparément pour éviter de bloquer l'interface.

## Question 8.4 — Où afficheriez-vous une nouvelle statistique ? Suivez le chemin Metrics → Snapshot.capture → Snapshot.Stats → StudentPanel.

Pour afficher une nouvelle statistique, il faut suivre quatre étapes :

1. **Metrics :** ajouter un compteur ou une méthode permettant de récupérer la nouvelle statistique.
2. **Snapshot.capture :** récupérer cette donnée à la fin d'un tick dans le thread du moteur.
3. **Snapshot.Stats :** ajouter un champ dans le record `Stats` pour transporter la nouvelle valeur.
4. **StudentPanel :** utiliser cette valeur dans la méthode `refresh()` pour l'afficher dans la boîte « Vos fonctionnalités ».

La classe `DashboardPanel` appelle ensuite `student.refresh(snapshot)` pour actualiser l'affichage.

Ce fonctionnement permet de séparer le calcul des statistiques et leur affichage.

**Concept important :** le `Snapshot` transmet une copie immuable des informations du moteur vers l'interface. Cela évite que l'interface lise directement les objets utilisés par les threads de simulation.

---

# Section 9 — Map : Génération de la ville et SQLite

## Question 9.1 — Expliquez l'échantillonnage de Poisson de `RoadLayout.sampleIntersections`. Pourquoi les intersections ne forment-elles pas d'amas ?

La méthode `sampleIntersections()` utilise un échantillonnage de Poisson appelé « lancer de fléchettes ».

Le programme génère des points aléatoires dans les limites de la ville. Chaque point candidat est accepté seulement si sa distance avec toutes les intersections déjà acceptées est supérieure ou égale à `city.intersectionSpacing()`.

Le code vérifie cette condition avec :

```java
if (points.stream().allMatch(
    p -> p.distanceTo(candidate) >= city.intersectionSpacing())) {
    points.add(candidate);
}
```

Le programme effectue jusqu'à 30 000 tentatives.

Cette méthode empêche les intersections d'être trop proches les unes des autres. Elles sont donc réparties plus uniformément dans la ville.

Sans cette règle, plusieurs points pourraient se retrouver très proches et former des amas.

**Concept important :** l'échantillonnage de Poisson impose une distance minimale entre les points pour obtenir une répartition plus régulière.

## Question 9.2 — Quelle règle décide si deux intersections sont reliées par une route ? Que vérifient les deux tests ?

Dans `RoadLayout.gabrielGraph()`, deux intersections sont reliées si aucun autre point ne se trouve à l'intérieur du cercle dont le diamètre correspond au segment entre ces deux intersections.

Cette règle est appelée le graphe de Gabriel.

Deux tests de `MapGeneratorTest` permettent de vérifier le résultat.

**1. `graphIsConnected()`**

Ce test vérifie que toutes les intersections et tous les points de route sont accessibles à partir du nœud 0.

Il utilise un parcours en largeur (BFS) avec une `ArrayDeque` pour parcourir les voisins et un `HashSet` pour mémoriser les nœuds déjà visités.

À la fin, il compare le nombre de nœuds accessibles avec le nombre total de nœuds :

```java
assertEquals(
    map.nodeCount(),
    reachableFrom(0, id -> map.neighbors(id)).size()
);
```

Si les deux valeurs sont égales, le graphe est connecté.

**2. `roadsNeverCrossOutsideIntersections()`**

Ce test vérifie que deux routes ne se croisent pas en dehors d'une intersection.

Il compare les routes deux par deux et utilise la méthode `properlyIntersect()` pour détecter un croisement géométrique.

Si deux routes partagent déjà une intersection, elles ne sont pas considérées comme un croisement interdit.

Le test utilise ensuite `assertFalse()` pour vérifier qu'aucun croisement interdit n'existe.

**Concept important :** le premier test vérifie la connexité du graphe, tandis que le deuxième vérifie la géométrie des routes.

## Question 9.3 — Quand `transit.db` est-il régénéré ? Qu'est-ce que l'empreinte stockée dans la table `meta` ?

La base de données `transit.db` est vérifiée au démarrage dans la méthode `MapStore.loadOrGenerate()`.

Le programme construit une empreinte contenant :

- La version du schéma de la base de données.
- La graine aléatoire (`seed`).
- Les paramètres de la ville (`city`).

Cette empreinte est enregistrée dans la table `meta`, sous la clé `fingerprint`.

Au démarrage, le programme compare l'empreinte actuelle avec celle enregistrée dans la base de données.

Si elles sont différentes, si la table `meta` n'existe pas ou si la base ne contient pas encore cette empreinte, la ville est générée de nouveau avec `MapGenerator.generate()`, puis enregistrée avec `MapStore.save()`.

Si les empreintes correspondent, le programme réutilise la carte existante avec `MapStore.load()`.

**Concept important :** l'empreinte permet de savoir si la carte enregistrée correspond toujours aux paramètres et à la version actuelle du générateur.

## Question 9.4 — Pourquoi la simulation ne fait-elle aucun accès à SQLite pendant qu'elle tourne ?

La simulation n'utilise pas SQLite pendant son exécution parce que la carte est chargée en mémoire au démarrage.

Dans `Main.java`, on appelle :

```java
CityMap map = MapStore.loadOrGenerate(
    DB_FILE, settings.city(), settings.seed()
);
```

Cette méthode charge la carte depuis SQLite ou la génère si nécessaire.

Ensuite, l'objet `CityMap` est transmis au moteur de simulation.

Le moteur utilise directement les données en mémoire, notamment les nœuds, les routes et les voisins.

Il n'a donc pas besoin d'interroger la base de données à chaque déplacement d'un bus ou d'un Uber.

Cela évite les accès disque répétitifs et améliore les performances de la simulation.

**Concept important :** SQLite sert à conserver les données de la carte entre les lancements, tandis que la mémoire vive sert aux opérations pendant la simulation.

---

# Section 10 — Questions transversales

## Question 10.1 — Dessinez le graphe des dépendances entre les 9 paquetages. Pourquoi aucune flèche ne remonte-t-elle vers `ui` ?

Les dépendances directes entre les paquetages sont les suivantes :

```text
model
  Aucune dépendance vers les autres paquetages

settings
  Aucune dépendance vers les autres paquetages

graph
  Aucune dépendance vers les autres paquetages

metrics
  └── model

map
  ├── graph
  ├── model
  └── settings

trip
  ├── graph
  ├── model
  └── settings

agent
  ├── metrics
  ├── model
  └── trip

engine
  ├── agent
  ├── metrics
  ├── model
  ├── settings
  └── trip

ui
  ├── agent
  ├── engine
  ├── model
  ├── settings
  └── trip
```

Aucune flèche ne remonte vers `ui` parce que l'interface utilisateur dépend du moteur, mais le moteur ne dépend pas de l'interface.

Cette organisation respecte le principe des dépendances à sens unique.

Par exemple, `Simulation` peut fonctionner et être testé sans ouvrir une fenêtre graphique.

Cela permet de séparer la logique de simulation de l'affichage.

**Concept important :** une architecture avec des dépendances à sens unique est plus facile à tester, à maintenir et à faire évoluer.

## Question 10.2 — Choisissez une classe bien écrite et une classe difficile à lire. Justifiez avec les règles de clean code.

**Classe bien écrite : `RoadLayout`**

Je trouve que `RoadLayout` est une classe bien écrite parce qu'elle possède une responsabilité claire : gérer les intersections et les routes avant le découpage en tronçons.

Ses méthodes sont séparées selon leur rôle :

- `generate()` organise la génération.
- `sampleIntersections()` génère les intersections.
- `gabrielGraph()` construit les routes.
- `circleIsEmpty()` vérifie la règle du graphe de Gabriel.

Les noms des méthodes permettent de comprendre leur fonction sans devoir lire tout le code.

La classe utilise également un `record` pour représenter un point avec ses coordonnées.

**Classe plus difficile à lire : `MapStore`**

Je trouve que `MapStore` est plus difficile à lire parce qu'elle contient plusieurs opérations liées à SQLite : lecture des métadonnées, création des tables, insertion des données et reconstruction de la carte.

Les méthodes `save()` et `load()` contiennent plusieurs instructions SQL et manipulent plusieurs types de données.

Il faut donc comprendre le fonctionnement de SQLite et les relations entre les tables pour bien suivre le code.

Cependant, la classe conserve une responsabilité générale cohérente : la persistance de la carte.

Cette comparaison respecte les principes de clean code du document `ETUDIANTS.md` : une classe doit avoir une responsabilité claire, les méthodes doivent avoir des noms explicites et le code doit être organisé pour faciliter sa compréhension.

## Question 10.3 — Si vous deviez ajouter un troisième mode de transport (vélo en libre-service), quelles classes faudrait-il créer ou modifier ?

Pour ajouter un système de vélos en libre-service, il faudrait créer et modifier plusieurs classes.

**1. Créer une classe `Bike`**

Cette classe représenterait un vélo disponible dans la ville.

Elle devrait contenir des informations comme son identifiant, sa position et son état (disponible ou utilisé).

**2. Modifier `Ride`**

Il faudrait ajouter une troisième implémentation de l'interface `sealed Ride`, par exemple `BikeRide`.

Cette classe représenterait un déplacement effectué à vélo.

**3. Modifier `Customer`**

La classe `Customer` devrait pouvoir gérer un trajet à vélo, en plus des trajets en bus et en Uber.

Il faudrait adapter les méthodes qui déterminent le mode de transport et les transitions d'état du client.

**4. Modifier `Simulation`**

Le moteur devrait gérer la création et la mise à jour des vélos pendant les ticks.

Il faudrait également ajouter les règles permettant de prendre et de déposer un vélo.

**5. Modifier `Snapshot` et les classes d'affichage**

Le `Snapshot` devrait transmettre les informations concernant les vélos à l'interface.

Il faudrait ensuite adapter `VehicleRenderer` et `SimulationPanel` pour afficher les vélos sur la carte.

**6. Modifier les réglages et les statistiques**

Il faudrait ajouter des paramètres pour déterminer le nombre de vélos disponibles et éventuellement leur coût d'utilisation.

La classe `Metrics` pourrait également être adaptée pour compter les trajets effectués à vélo et les revenus associés.

**Conclusion :** ajouter un troisième moyen de transport nécessite de modifier plusieurs parties du programme : les acteurs, les trajets, le moteur, les snapshots, les réglages et l'interface. Il faut conserver une séparation claire entre les responsabilités de chaque paquetage.