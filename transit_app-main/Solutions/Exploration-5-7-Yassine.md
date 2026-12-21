# Exploration — sections 5, 6, 7
*Yassine Ani*

---

## 5. `agent` — les acteurs

### 5.1 Que fait un `Bus` quand il arrive à un terminus ?

Rien de spécial à l'arrivée : le demi-tour se décide **au départ suivant**, dans
`departToNextNode()`.

Le bus garde deux champs : `index` (sa position dans `line.nodeIds()`) et `direction` (+1 ou −1).
Dans `update`, s'il est immobile et que son temps d'arrêt est écoulé, il appelle
`departToNextNode()`, qui teste d'abord si la case suivante existe :

```java
if (index + direction < 0 || index + direction >= nodes.size()) {
    direction = -direction;   // terminus atteint : demi-tour
}
movement.headTo(nodes.get(index + direction));
```

Donc un bus au dernier arrêt inverse sa direction puis repart vers l'avant-dernier nœud. Il n'y a
pas d'état « au terminus » : le terminus est simplement la position où le test de débordement
devient vrai. C'est ce qui permet l'aller-retour perpétuel avec deux entiers seulement.

Ensuite `movement.step()` renvoie `true` quand le véhicule vient d'atteindre un nœud ; le bus met
alors `index` à jour et, si ce nœud est un arrêt, recharge `dwellTicksLeft`.

### 5.2 La machine à états d'un `Customer`

```
                tryClaim()                pickedUp()
   WAITING ──────────────────→ ASSIGNED ──────────────→ IN_TRANSIT
      │         (un Uber)                  (l'Uber)          │
      │                                                      │
      │ tryToBoard() → setState(IN_TRANSIT)                  │ getOffAtLastStop()
      │ (le client lui-même)                                 │ ou droppedOff() (l'Uber)
      └──────────────────────────────────────────────────────┤
                                                             ↓
                                       course suivante → WAITING
                                       dernière course → ARRIVED
```

| Transition | Méthode | Qui l'appelle |
|---|---|---|
| `WAITING` → `IN_TRANSIT` (bus) | `tryToBoard` → `setState` | **le client**, phase 3 du tick |
| `WAITING` → `ASSIGNED` (Uber) | `tryClaim` | **l'Uber**, phase 2 du tick |
| `ASSIGNED` → `IN_TRANSIT` | `pickedUp` | **l'Uber**, quand il arrive au point de prise en charge |
| `IN_TRANSIT` → `WAITING`/`ARRIVED` (bus) | `getOffAtLastStop` → `finishRide` | **le client** |
| `IN_TRANSIT` → `WAITING`/`ARRIVED` (Uber) | `droppedOff` → `finishRide` | **l'Uber** |

Le point important : **le trajet est une liste de courses**. `finishRide` avance `rideIndex` ; s'il
reste une course, le client retourne à `WAITING` (c'est une correspondance), sinon il passe à
`ARRIVED` et le moteur le retire de la liste en phase 4.

Deux pilotes différents, donc : le client se prend en charge lui-même pour le bus, mais c'est
l'Uber qui pilote les étapes d'une `UberRide`.

### 5.3 Pourquoi `Movement` en composition plutôt qu'un héritage `Vehicle`

`Bus` et `Uber` **possèdent** chacun un `Movement` au lieu d'étendre une classe commune.

Ce que ça apporte :
- **Un seul endroit pour le déplacement.** L'interpolation entre deux nœuds, la position
  intermédiaire, `isIdle()`, `step()` : tout est dans `Movement`, testé par `MovementTest`, et
  réutilisé tel quel par les deux.
- **Deux comportements vraiment différents.** Le bus suit un itinéraire fixe avec un `index` et une
  `direction` ; l'Uber suit une file de nœuds (`route`) recalculée à chaque course. Ils ne
  partagent **aucune** logique de décision — seulement la mécanique du mouvement.
- **Des états incompatibles.** Un `Vehicle` commun devrait porter `capacity`, `passengers`,
  `line`, `direction` pour le bus, et `customer`, `route`, `onBoard` pour l'Uber. La moitié des
  champs serait toujours inutilisée, ce qui est le symptôme classique d'un mauvais héritage.

Ce qu'on perdrait avec l'héritage : on gagnerait un type commun permettant d'écrire
`List<Vehicle>`. Mais le projet n'en a pas besoin — pour l'affichage, bus et Uber produisent déjà
un `VehicleView` commun, qui joue ce rôle sans imposer de hiérarchie.

### 5.4 La boucle de `Bus.tryBoard()`

```java
while (true) {
    int seated = passengers.get();
    if (seated >= capacity) return false;
    if (passengers.compareAndSet(seated, seated + 1)) return true;
}
```

`compareAndSet(attendu, nouveau)` est une opération **atomique** du processeur : elle écrit la
nouvelle valeur **uniquement si** la valeur actuelle est encore celle qu'on a lue. Si un autre
thread est passé entre-temps, elle échoue et renvoie `false` — et la boucle recommence avec la
valeur à jour.

**Avec `if (passengers < capacity) passengers++;`, scénario pas à pas.** Capacité 20,
19 passagers, deux clients A et B évalués en parallèle :

| | Thread A | Thread B | `passengers` |
|---|---|---|---|
| 1 | lit 19 | | 19 |
| 2 | | lit 19 | 19 |
| 3 | 19 < 20 → vrai | | 19 |
| 4 | | 19 < 20 → vrai | 19 |
| 5 | écrit 20 | | 20 |
| 6 | | écrit 20 | **20** |

Les deux montent, mais le compteur n'indique que 20 : **un passager a disparu des comptes**. Le bus
transporte 21 personnes pour 20 places, et une place est perdue définitivement.

La cause : `passengers++` n'est pas une instruction, c'en est trois — *lire*, *ajouter 1*,
*écrire*. Entre la lecture et l'écriture, un autre thread peut s'intercaler. Et le `if` sépare
encore plus la vérification de l'action : on décide à partir d'une valeur qui peut avoir changé
avant qu'on agisse. Le CAS règle les deux d'un coup, parce qu'il **revérifie au moment d'écrire**.

### 5.5 Même chose pour `Customer.tryClaim()` et deux Uber

```java
return state.compareAndSet(State.WAITING, State.ASSIGNED);
```

Le `state` est un `AtomicReference<State>`. Deux Uber libres voient le même client en `WAITING` et
appellent `tryClaim()` pendant le même tick :

| | Uber 1 | Uber 2 | `state` |
|---|---|---|---|
| 1 | CAS(WAITING → ASSIGNED) | | WAITING |
| 2 | **réussit**, renvoie `true` | | ASSIGNED |
| 3 | | CAS(WAITING → ASSIGNED) | ASSIGNED |
| 4 | | **échoue** (l'état n'est plus WAITING), renvoie `false` | ASSIGNED |

**Exactement un** Uber obtient `true` : c'est lui qui prend le client en charge. L'autre passe au
candidat suivant de sa liste triée par distance.

Sans CAS — avec `if (state == WAITING) { state = ASSIGNED; return true; }` — les deux liraient
`WAITING` avant que l'un n'écrive, et **les deux renverraient `true`**. Deux Uber partiraient
chercher le même client ; le second arriverait pour rien, et la course serait comptée deux fois.

### 5.6 À quoi servent `VehicleView` et `CustomerView`

Ce sont des `record` **immuables** : une photo de l'état d'un agent à la fin d'un tick (position,
nombre de passagers, capacité, disponibilité).

L'interface ne lit jamais les `Bus` et les `Customer` directement, pour trois raisons :

1. **Cohérence.** Le moteur modifie les agents pendant tout le tick. Si Swing lisait les objets
   vivants, il pourrait dessiner un bus déjà déplacé à côté d'un client pas encore descendu — un
   monde à moitié mis à jour, qui n'a jamais existé.
2. **Sécurité des threads.** Les vues sont immuables, donc partageables entre le thread du moteur
   et l'EDT de Swing sans aucun verrou. Sans elles, il faudrait synchroniser chaque lecture, ce qui
   ralentirait le moteur pour le bénéfice de l'affichage.
3. **Découplage.** Le paquetage `ui` ne dépend pas de la logique des agents. Il reçoit exactement
   ce qu'il doit dessiner, rien de plus.

C'est le même principe que `Snapshot`, un cran plus bas : `Snapshot` est la photo du monde,
`VehicleView` et `CustomerView` sont les photos de chaque acteur dedans.

---

## 6. `metrics` — les compteurs

### 6.1 Pourquoi `compteur++` perd des mises à jour

`compteur++` sur un `long` n'est pas une opération unique. Le processeur fait **trois** étapes :

```
1. LIRE    la valeur en mémoire        →  registre
2. AJOUTER 1 dans le registre
3. ÉCRIRE  le registre                 →  mémoire
```

Deux threads peuvent s'intercaler entre ces étapes. Si le compteur vaut 100 :

| | Thread A | Thread B | mémoire |
|---|---|---|---|
| 1 | lit 100 | | 100 |
| 2 | | lit 100 | 100 |
| 3 | calcule 101 | calcule 101 | 100 |
| 4 | écrit 101 | | 101 |
| 5 | | écrit 101 | **101** |

Deux incréments, **un seul compté**. Le compteur sous-estime, et l'erreur grandit avec le nombre
de threads et la fréquence des écritures. C'est exactement la race n° 3 du projet, celle que
`MetricsRaceTest` surveille.

Il y a même un second problème sur un `long` : sur une JVM 32 bits, une écriture de `long` non
volatile peut être découpée en deux moitiés de 32 bits, et un autre thread peut lire une valeur
mi-ancienne mi-nouvelle — un nombre qui n'a jamais été écrit par personne.

### 6.2 Pourquoi `LongAdder` plutôt qu'`AtomicLong`

`AtomicLong.incrementAndGet()` est correct, mais il fait tourner **tous** les threads sur **une
seule** case mémoire avec un CAS. Quand la contention est forte, les CAS échouent et réessaient en
boucle : les threads se gênent mutuellement, et la ligne de cache qui contient ce compteur doit
être transférée d'un cœur à l'autre à chaque écriture.

`LongAdder` répartit les écritures sur **plusieurs cellules internes**, une par thread quand il y a
de la pression. Chaque thread incrémente sa propre cellule, donc presque aucune collision. Ces
cellules sont en plus espacées en mémoire (`@Contended`) pour qu'elles ne tombent pas dans la même
ligne de cache — sans cette précaution, des compteurs voisins mais indépendants se gêneraient quand
même, ce qu'on appelle le *false sharing*. La somme n'est calculée qu'au moment du `sum()`.

Le compromis, et c'est exactement le profil du projet :

| | `AtomicLong` | `LongAdder` |
|---|---|---|
| Écritures concurrentes nombreuses | lent (CAS en contention) | **rapide** |
| Lecture de la valeur | **O(1), exacte** | parcourt les cellules |
| Besoin de lire **et** écrire atomiquement | **possible** (`incrementAndGet`) | impossible |

Ici, des centaines de clients écrivent à chaque tick et l'interface lit **une fois par rafraîchissement** :
`LongAdder` gagne largement.

`AtomicLong` serait meilleur dans deux cas : quand on a besoin de la valeur **au moment** de
l'incrément (par exemple attribuer des identifiants uniques avec `incrementAndGet`), ou quand on
fait une opération de comparaison comme `accumulateAndGet(valeur, Math::max)` — ce qui est
précisément ce que demande Q1 pour la plus longue attente, et c'est pour ça que Q1 impose un
`AtomicLong` et non un `LongAdder`.

### 6.3 Expérience : remplacer `delivered` par un `long`

`MetricsRaceTest` et `BoardingRaceTest` passent avec le code d'origine (17 tests verts au total sur
les paquetages `trip`, `agent` et `metrics`).

J'ai ensuite remplacé, dans une copie du projet, le `LongAdder delivered` par un simple `long`, et
`delivered.increment()` par `delivered++`. `MetricsRaceTest.noLostUpdates` devient **rouge**, et
voici les trois exécutions :

| Exécution | Attendu | Obtenu | Perdus |
|---|---|---|---|
| 1 | 800 000 | 366 243 | 54 % |
| 2 | 800 000 | 638 031 | 20 % |
| 3 | 800 000 | 353 653 | 56 % |

Deux choses sautent aux yeux.

**L'ampleur.** Ce n'est pas une poignée d'incréments perdus : **plus de la moitié** disparaît. Avec
8 threads qui écrivent en rafale, la fenêtre entre la lecture et l'écriture est franchie en
permanence. Un tableau de bord bâti là-dessus afficherait moins de la moitié des clients livrés.

**L'instabilité.** Les trois résultats sont tous différents — 366 243, puis 638 031, puis 353 653.
C'est la signature d'une race : **le bug ne se reproduit pas à l'identique**. On ne peut pas le
traquer en relançant le programme, puisque chaque exécution ment différemment. C'est aussi
pourquoi le test force 800 000 incréments concurrents : avec quelques centaines d'appels, l'écart
serait parfois nul et le test passerait une fois sur deux, ce qui est pire qu'un test absent.

À noter : `metrics.boarded()` reste exact dans la même exécution, puisque son `LongAdder` n'a pas
été touché. Les deux compteurs subissent la même charge, dans le même test, sur les mêmes threads —
seule la structure de données diffère. C'est la démonstration la plus propre possible que le
problème n'est pas la charge, mais le `long` nu.

*(Expérience menée dans une copie jetable ; le projet n'a jamais été modifié.)*

## 7. `engine` — le moteur

### 7.1 Les 4 phases d'un tick

| Phase | Ce qui se passe | Parallèle ? |
|---|---|---|
| **1. Bus** | chaque bus avance, `busStops.refresh(buses)` | ❌ séquentiel |
| **2. Uber** | `uberRequests.refresh(customers)`, puis `ubers.parallelStream().forEach(...)` | ✅ |
| **3. Clients** | `getOffIfArrived` pour tous, **puis** `boardIfPossible` pour tous | ✅ (deux passes) |
| **4. Bilan** | retrait des arrivés, création des nouveaux, `publishSnapshot()` | ❌ séquentiel |

**Pourquoi seulement 2 et 3.** Ce sont les deux phases où les agents sont **indépendants les uns
des autres** et n'interagissent qu'à travers des structures conçues pour le partage concurrent :
`Bus.passengers` (`AtomicInteger`), `Customer.state` (`AtomicReference`), les compteurs
(`LongAdder`).

Les phases 1 et 4 restent séquentielles parce qu'elles **modifient la structure du monde** : la
phase 1 déplace les bus et reconstruit l'index des bus à l'arrêt, la phase 4 ajoute et retire des
éléments de `customers` (une `ArrayList`, qui n'est pas sûre en écriture concurrente) et publie le
snapshot. Les paralléliser demanderait des collections concurrentes partout, pour un gain nul :
elles sont courtes.

**Et pourquoi la phase 3 est coupée en deux passes.** `parallelStream()` ne rend la main qu'une
fois **tous** les clients traités. En faisant descendre tout le monde avant de faire monter qui que
ce soit, on garantit qu'une place libérée par un passager qui descend est disponible pour tous les
candidats du même tick — et pas seulement pour ceux que le hasard de l'ordonnancement place après
lui. Sans cette séparation, le résultat dépendrait de l'ordre des threads, donc ne serait pas
reproductible.

### 7.2 Comment `run()` garde un rythme fixe

```java
long nextTick = System.nanoTime();
while (!Thread.currentThread().isInterrupted()) {
    if (!paused) tick();
    nextTick += tickPeriodNanos();
    long wait = nextTick - System.nanoTime();
    if (wait > 0) {
        LockSupport.parkNanos(wait);
    } else if (-wait > MAX_LAG_NANOS) {
        nextTick = System.nanoTime();   // on abandonne l'arriéré
    }
}
```

Le point clé : `nextTick` est une **échéance absolue**, pas un délai relatif. On ajoute toujours
une période pleine à l'échéance précédente, jamais à l'heure actuelle. Les petites variations de
durée d'un tick se compensent donc d'elles-mêmes : un tick un peu long est suivi d'une attente un
peu plus courte, et le rythme moyen reste exact. Si on faisait `parkNanos(période)` après chaque
tick, le temps de calcul s'ajouterait à chaque tour et le moteur dériverait.

`tickPeriodNanos()` vaut `1 000 000 000 / (ticksPerSecond × speed)` : accélérer ne change rien au
comportement simulé, seulement la fréquence réelle des ticks.

**Quand le moteur prend du retard** (`wait` négatif) : tant que le retard reste sous
`MAX_LAG_NANOS` (250 ms), il enchaîne les ticks sans attendre pour rattraper. Au-delà, il
**abandonne l'arriéré** en remettant `nextTick` à maintenant. Sans ça, après une pause du système
ou un ralentissement, le moteur essaierait de rattraper des centaines de ticks d'un coup, gèlerait
l'interface, et accumulerait encore plus de retard — une spirale. Mieux vaut perdre du temps
simulé que s'emballer.

### 7.3 Comment le « rythme du moteur » est mesuré

Il n'est pas mesuré par le moteur mais par l'interface, dans `DashboardPanel.refresh()` :

```java
if (now - lastMeasureNanos >= 1_000_000_000L) {
    measuredTicksPerSecond = (snapshot.tick() - lastTick) * 1e9 / (now - lastMeasureNanos);
    lastTick = snapshot.tick();
    lastMeasureNanos = now;
}
```

Une fois par seconde réelle, on regarde de combien le numéro de tick a augmenté et on divise par le
temps écoulé. C'est donc le **débit réel observé**. Il est comparé à la cible affichée,
`ticksPerSecond × speed`.

**Un rythme sous la cible** signifie que la machine n'arrive pas à calculer les ticks assez vite :
le temps simulé s'écoule plus lentement que prévu. Les chiffres de la simulation restent corrects —
ils sont exprimés en temps simulé — mais l'expérience est ralentie, et en ×16 ou en heure de pointe
on atteint vite cette limite. C'est aussi la mesure que Q13 demande de comparer à 1, 2, 4 et
8 threads.

### 7.4 Expérience : les threads en mode Debug

**Premier constat, et c'est un piège.** Un point d'arrêt posé dans `Customer.update` **ne se
déclenche jamais** quand la simulation tourne. En lisant `Simulation.tick()`, on voit pourquoi : le
moteur n'appelle pas `update`, il appelle les deux moitiés séparément, en deux passes successives.

```java
customers.parallelStream().forEach(c -> c.getOffIfArrived(tick));
customers.parallelStream().forEach(c -> c.boardIfPossible(tick));
```

`Customer.update` existe pour satisfaire l'interface `Agent` et sert dans les tests, mais le moteur
la court-circuite. Pour observer un client en train de s'exécuter, il faut poser le point d'arrêt
dans **`boardIfPossible`** ou **`getOffIfArrived`** — ou, mieux, dans `Bus.tryBoard()`, là où la
concurrence se joue vraiment.

Le panneau *Threads* montre alors :

| Thread | Rôle |
|---|---|
| `simulation-engine` | le thread du moteur, créé par `Simulation.start()`, en démon |
| `AWT-EventQueue-0` | l'EDT de Swing : dessine, et réagit aux boutons |
| `ForkJoinPool.commonPool-worker-N` | les ouvriers de `parallelStream()` |
| `main`, `Finalizer`, `Reference Handler`… | threads de la JVM |

**Le code du client s'exécute sur un `ForkJoinPool.commonPool-worker-N`**, pas sur
`simulation-engine`. C'est la démonstration concrète de pourquoi `Bus.passengers` doit être un
`AtomicInteger` : ce n'est pas une précaution théorique, plusieurs threads portant des noms
différents exécutent réellement `tryBoard()` au même instant.

À noter aussi : `parallelStream()` utilise le pool commun, et le thread appelant
(`simulation-engine`) participe lui-même au travail au lieu d'attendre les bras croisés. On le voit
dans le débogueur : s'arrêter sur un client peut très bien arrêter `simulation-engine`.

### 7.5 Tableau des structures partagées

| Structure | Écrit par | Lu par | Mécanisme |
|---|---|---|---|
| `Bus.passengers` | les **clients** en parallèle (`tryBoard`, `alight`) | moteur, clients, EDT via la vue | `AtomicInteger` + boucle CAS |
| `Customer.state` | les **Uber** (`tryClaim`) et le **client** lui-même | les deux, et le moteur en phase 4 | `AtomicReference` + CAS |
| compteurs de `Metrics` | les clients et les Uber en parallèle | l'EDT, une fois par rafraîchissement | `LongAdder` |
| `Simulation.snapshot` | **moteur seul**, phase 4 | **EDT seul** | champ `volatile` + objet immuable |
| `speed`, `paused` | **EDT** (boutons) | **moteur**, à chaque tour de boucle | champs `volatile` |
| `CityMap` | personne (construite une fois) | tout le monde | **immuabilité** |
| `BusStops.dwelling`, `UberRequests.open` | moteur, phases 1 et 2 | les workers des phases 2 et 3 | champs ordinaires, ordonnés par le **fork/join** de `parallelStream()` |

La dernière ligne est la plus subtile, et c'est la plus fragile : ces champs ne sont ni
`volatile` ni atomiques. Ils sont corrects uniquement parce que l'écriture a lieu **avant** le
démarrage d'une phase parallèle et la lecture **pendant** — et que le fork d'un `parallelStream()`
établit une relation *happens-before* entre les deux. Déplacer une de ces écritures à l'intérieur
d'une phase parallèle casserait la garantie **sans aucun message d'erreur**.

### 7.6 Pourquoi `volatile` suffit pour `snapshot`

Le champ est `volatile`, mais les objets `Snapshot` ne sont jamais verrouillés — parce qu'ils sont
**immuables** (`record`, listes copiées avec `List.copyOf` dans le constructeur compact).

Les deux propriétés se complètent :

- **L'immuabilité** garantit qu'un snapshot déjà publié ne changera plus jamais. L'interface peut
  le lire tranquillement pendant que le moteur calcule le suivant : il n'y a aucune écriture à
  protéger.
- **`volatile`** garantit deux choses sur la **référence** : l'EDT voit toujours la dernière
  publiée (pas une valeur en cache), et tout ce qui a été écrit avant la publication est visible
  après la lecture (*happens-before*).

**Sans `volatile`**, l'EDT pourrait garder en cache un ancien snapshot et afficher un monde figé
pendant des secondes, alors que le moteur tourne — un bug extrêmement déroutant, qui dépend de la
JVM et du processeur. Pire : il pourrait voir la nouvelle référence mais un objet partiellement
construit, parce que rien n'ordonne l'écriture des champs par rapport à celle de la référence.

**Si `Snapshot` était modifiable**, `volatile` ne suffirait plus du tout : le moteur modifierait un
objet que l'EDT est en train de parcourir. On pourrait dessiner une liste de véhicules pendant
qu'elle est redimensionnée — `ConcurrentModificationException` au mieux, affichage incohérent au
pire. Il faudrait alors un verrou autour de chaque lecture **et** de chaque écriture, ce qui ferait
attendre le moteur à cause de l'affichage.

C'est le motif « publication d'un état immuable » : **une seule écriture `volatile` remplace tout
le verrouillage**, parce qu'il n'y a rien à protéger une fois l'objet publié.
