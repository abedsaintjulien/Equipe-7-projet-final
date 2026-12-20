# Questions Q5, Q7, Q14 + test unitaire
*Yassine Ani*

Les chiffres ont été mesurés
sur le scénario `defaut` (811 nœuds, 917 arêtes, 7 lignes, 51 arrêts).

---

## Q5 — Portrait du graphe (★)

**Fichiers.** `model/CityMap.java` (`// FAIT Q5`), affichage dans `Main.java`.

**Résultat affiché au démarrage :**

```
[Graphe] degré moyen 4,65, intersection la plus connectée 14 (7 voisins), 0 culs-de-sac
```

**Structure choisie.** Les listes d'adjacence déjà construites par `CityMap` (`int[][] neighbors`).
`graphPortrait()` fait **un seul parcours** des intersections et lit `neighbors(id).length` :
le degré est la longueur du tableau, donc une lecture en temps constant.

**Complexité.** O(i) en temps pour i intersections ; O(1) en mémoire supplémentaire
(quatre accumulateurs). Un `record GraphPortrait` renvoie les trois résultats d'un coup,
ce qui permet de respecter la contrainte « un seul parcours ».

**Pourquoi exclure les points de route.** Un point de route a *toujours* exactement deux
voisins : il n'offre aucun choix de direction, il ne fait que courber la route. Sur les
811 nœuds, **731 sont des points de route et seulement 80 sont de vraies intersections**.
Les inclure ferait tomber le degré moyen à 1834 / 811 = **2,26**, un chiffre qui décrit les
coudes des routes et non la connectivité de la ville. Calculé sur les 80 intersections, il
est de **4,65**.

**Vérification.** Sur `TestMaps.street()` (degrés 1, 3, 1, 1) : moyenne 1,50, nœud le plus
connecté 2 avec 3 voisins, 3 culs-de-sac — identique au calcul à la main.

**Distribution des degrés** (vérification supplémentaire) :

| degré | nombre | répartition |
|---|---|---|
| 2 | 4 | 4 en périphérie, 0 au centre |
| 3 | 12 | 12 en périphérie, 0 au centre |
| 4 | 20 | 17 en périphérie, 3 au centre |
| 5 | 20 | 7 en périphérie, 13 au centre |
| 6 | 20 | 1 en périphérie, 19 au centre |
| 7 | 4 | 0 en périphérie, 4 au centre |

Les faibles degrés sont exclusivement en bordure, les forts exclusivement au centre — ce qui
est attendu, puisqu'un nœud de bordure n'a rien au-delà de lui. Aucun degré 1, d'où les
0 culs-de-sac : le graphe de Gabriel relie chaque point à plusieurs de ses proches voisins,
jamais à un seul, donc il ne produit pas d'impasses.

### Listes d'adjacence plutôt que matrice d'adjacence

| | Matrice `boolean[811][811]` | Listes `int[][]` |
|---|---|---|
| Mémoire | 657 721 cases ≈ **640 Ko** | 2 × 917 entiers + en-têtes ≈ **20 Ko** |
| Remplissage utile | 0,27 % (99,7 % de zéros) | 100 % |
| Parcourir les voisins d'un nœud | O(n) — lire 811 cases | **O(degré)** — environ 5 cases |
| Tester « a et b voisins ? » | **O(1)** | O(degré) |

La matrice gagne uniquement sur le test d'adjacence ponctuel. Or la simulation ne fait
pratiquement que **parcourir les voisins** d'un nœud (`Movement`, `Roads`, les BFS) et ne teste
quasiment jamais l'adjacence de deux nœuds pris au hasard. Les listes gagnent donc sur l'axe
qui compte ici, et consomment **32 fois moins de mémoire**.

---

## Q7 — Mémoriser les itinéraires (★★)

**Fichier.** `trip/TripPlanner.java` (`// FAIT Q7`).

**Le problème.** `planByBus(origine, destination)` relançait un Dijkstra complet à chaque
appel. Or il n'y a que **51 arrêts**, donc au plus **51 × 51 = 2 601 couples distincts**, pendant
que la simulation pose la question des dizaines de milliers de fois.

**Structure choisie.** Une `HashMap<StopPair, List<BusRide>>`, remplie par `computeIfAbsent`.

```java
return cache.computeIfAbsent(new StopPair(origin, destination), this::searchByBus);
```

`computeIfAbsent` fait en une opération : chercher, et si la clé est absente, calculer la
valeur, la mémoriser, la renvoyer.

**Pourquoi un `record` comme clé.** Un `record` dérive automatiquement `equals` et `hashCode`
**sur son contenu**. Un `int[]` les hérite d'`Object` : il compare les *adresses*, si bien que
`new int[]{3, 7}` et `new int[]{3, 7}` seraient deux clés différentes et le cache ne
retrouverait jamais rien. C'est le piège signalé dans l'énoncé.

**Nombre maximal de paires et mémoire.** 51 arrêts → 2 601 entrées au maximum. Chaque entrée
tient une clé (deux `int`) et une liste de 1 à 3 `BusRide` (trois `int` chacun) ; en comptant
les en-têtes d'objets, cela reste de l'ordre de **quelques centaines de kilo-octets** — négligeable
face au gain. Le cache est borné par la ville, il ne peut pas grossir indéfiniment.

**Faut-il le rendre thread-safe ? Non.** `planByBus` n'a **qu'un seul appelant** :
`CustomerSpawner.nextTrips()`, appelée depuis la **phase 4 de `Simulation.tick()`**, qui s'exécute
séquentiellement sur le thread `simulation-engine`. Les phases 2 et 3 du tick sont parallèles,
mais elles n'appellent pas le planificateur. Une `HashMap` simple est donc correcte, et elle
évite le coût d'une `ConcurrentHashMap`. **Si un jour la création des clients passait dans une
phase parallèle, il faudrait basculer sur `ConcurrentHashMap`** — c'est la seule condition.

**Gain mesuré** (scénario `defaut`, après chauffe de la JVM) :

| | Temps |
|---|---|
| Remplir les 2 601 paires (2 601 Dijkstra) | 21 ms, soit 0,008 ms par Dijkstra |
| 10 000 appels **avec** cache (tout en cache) | **3 ms** |
| 10 000 appels **sans** cache (10 000 Dijkstra) | ≈ 81 ms |
| **Gain** | **≈ ×27** |

**Contrainte respectée.** La liste renvoyée reste immuable (`List.copyOf` dans `searchByBus`,
`List.of()` pour les cas vides), et `planByBus` renvoie exactement les mêmes trajets qu'avant :
`TripPlannerTest` reste vert.

---

## Q14 — La route des Uber par parcours en largeur (★★★)

**Fichier.** `trip/Roads.java` (`// FAIT Q14`).

**Structure choisie.** Une `ArrayDeque<Integer>` comme file, et un tableau `int[] previous`
rempli de −1 qui sert **à la fois** de « déjà visité » et de mémoire du prédécesseur. Le départ
est son propre prédécesseur : cela le marque comme visité et arrête proprement la remontée.

**Pourquoi le BFS suffit ici.** Sur le réseau routier, **chaque tronçon coûte exactement une
minute**. Quand toutes les arêtes ont le même coût, la distance en nombre d'arêtes *est* la
distance en temps. Le BFS explore les nœuds par couches : tous ceux à 1 arête, puis à 2, etc.
La première fois qu'il atteint un nœud, c'est donc forcément par un plus court chemin. Pas
besoin de la file de priorité de Dijkstra, qui ne sert qu'à départager des coûts inégaux.

**Un contre-exemple où le BFS se tromperait.**

```
        A ──────(10)────── B
        │                  │
       (1)                (1)
        │                  │
        C ──────(1)─────── D
```

De A vers B : le BFS trouve A → B (1 arête, coût **10**). Le vrai plus court chemin est
A → C → D → B (3 arêtes, coût **1 + 1 + 1 = 3**). Le BFS minimise le *nombre d'arêtes*, pas la
*somme des coûts* — les deux ne coïncident que si les coûts sont tous égaux. Dijkstra, lui,
trouverait A → C → D → B.

**Complexité.**

| | Temps | Pourquoi |
|---|---|---|
| BFS | **O(V + E)** | chaque nœud entre et sort de la file une fois ; chaque arête est regardée deux fois |
| Dijkstra | O((V + E) log V) | il faut en plus maintenir une file de priorité, d'où le `log V` |

**Temps mesuré sur 1 000 routes au hasard** (scénario `defaut`, après chauffe) :

| | Temps |
|---|---|
| BFS | **10 ms** |
| Dijkstra | 66 ms |
| **Gain** | **≈ ×6,6** |

**Vérification.** Sur `TestMaps.street()`, la route de 4 à 0 est bien `4 → 2 → 1 → 0`.
Sur 100 trajets au hasard dans la ville par défaut, le chemin du BFS a **le même nombre de
nœuds** que celui de Dijkstra, 100 fois sur 100. `from == to` renvoie `[from]`. `UberTest`
reste vert.

**Les deux pièges, et comment ils sont évités.**
1. Un nœud est marqué **quand il entre** dans la file, jamais quand il en sort — sinon un même
   nœud pourrait y entrer plusieurs fois avant d'être traité, et le parcours exploserait.
2. Le cas `from == to` est couvert : le départ étant son propre prédécesseur, la boucle de
   reconstruction ne tourne pas et le chemin vaut `[from]`.

---

## Test unitaire — paquetage `trip`

**Fichier.** `src/test/java/com/transit/trip/FreeFaresTest.java`

**Comportement vérifié.** Le calcul des tarifs quand un scénario met tous les prix à zéro —
un réseau gratuit. `Fares.uberRideCents` fait alors une multiplication et un `Math.round` sur
zéro, et doit rendre zéro.

**Cas limite couvert.** Une course de 100 000 ticks avec un tarif à la minute nul : un arrondi
mal placé donnerait un cent de trop sur une très longue course. Le test vérifie aussi le cas
mixte (base non nulle, tarif à la minute nul), où seul le prix de base doit subsister.

**Déterminisme.** Aucun hasard, aucune horloge, aucune dépendance à un fichier : trois `Fares`
construits à la main et des égalités exactes sur des `long`.

---
