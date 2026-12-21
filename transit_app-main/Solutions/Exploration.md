# Exploration

## Question 1

### Model — Les données de la ville

#### Comment trouve-t-on les voisins d'un nœud ? Décrivez la structure de CityMap.neighbors et expliquez les deux passes de buildAdjacency. Pourquoi ne pas utiliser une List<List<Integer>> ?

Les voisins d'un nœud sont enregistrés dans CityMap.neighbors, qui est un tableau à deux dimensions de type int[][]. Chaque position représente un nœud et contient les identifiants de ses voisins.

La méthode buildAdjacency() effectue deux passes :
- Première passe : elle compte le nombre de voisins de chaque nœud et enregistre ce nombre dans le tableau degree.

- Deuxième passe : elle crée un tableau de la taille exacte pour chaque nœud et y ajoute les identifiants de ses voisins.

Un tableau int[][] est utilisé plutôt qu'une List<List<Integer>> parce qu'il prend moins de mémoire, évite les objets supplémentaires liés aux listes et permet un accès rapide aux voisins.

#### CityMap n'a aucun setter et ses listes sont copiées avec List.copyOf. Qu'est-ce que ça garantit ? Quel autre paquetage en profite, et sur quel thread ?

Cela garantit que les données de CityMap ne peuvent pas être modifiées après sa construction. List.copyOf() crée des copies non modifiables des listes reçues.

Cette immuabilité permet à plusieurs parties du programme de consulter les mêmes données sans avoir besoin de synchronisation.

Le paquetage ui en profite particulièrement : l'interface graphique peut lire la carte sur le thread Swing, appelé EDT, pendant que le moteur de simulation la consulte sur son propre thread.

#### Quelle est la différence entre un arrêt, un arrêt de correspondance et un terminus ? Pour chacun, quelle méthode de CityMap le reconnaît ?
- Arrêt : une intersection desservie par au moins une ligne de bus. La méthode isStop(int nodeId) permet de le reconnaître.

- Arrêt de correspondance : un arrêt desservi par au moins deux lignes différentes. La méthode isTransferStop(int nodeId) permet de le reconnaître.

- Terminus : le premier ou le dernier arrêt d'une ligne de bus. La méthode terminals() retourne l'ensemble des terminus du réseau.

#### Expérience : avec le débogueur, arrêtez-vous à la fin du constructeur de CityMap dans le scénario par défaut. Combien de nœuds ? Quel est le degré du nœud 0 ?

Il faut effectuer cette vérification dans IntelliJ avec le débogueur. Le nombre de nœuds se trouve avec map.nodeCount(), tandis que le degré du nœud 0 correspond à la longueur du tableau map.neighbors(0).

## Question 2

### Settings - Les réglages

#### Où sont les valeurs par défaut ? Que se passe-t-il, pas à pas, quand on choisit gros-bus dans la fenêtre de lancement (de ScenarioChooser jusqu'à Settings.from) ?

Les valeurs par défaut se trouvent dans le fichier :

src/main/resources/simulation.properties

Lorsqu'on choisit gros-bus, voici les étapes :
- ScenarioChooser.choose() affiche la fenêtre de sélection des scénarios.
- L'utilisateur choisit gros-bus.
- ScenarioChooser appelle Scenarios.load("gros-bus").
- Scenarios.load() ouvre le fichier scenarios/gros-bus.properties.
- Settings.withOverrides() commence par charger les valeurs par défaut.
- Les valeurs du scénario remplacent celles qui sont présentes dans le fichier.
- Settings.from() utilise la classe Keys pour lire et vérifier les valeurs.
- Un objet Settings est créé avec les nouveaux réglages.
Dans gros-bus.properties, la capacité des autobus passe de 5 à 40 places grâce à fleet.busCapacity = 40.

#### Pourquoi les scénarios sont-ils lus comme des ressources (getResourceAsStream) plutôt que comme des fichiers ? Qu'est-ce que ça change quand on lance avec le bouton Play ?

Les scénarios sont lus comme des ressources pour qu'ils puissent être intégrés directement dans le projet et accessibles peu importe le dossier depuis lequel le programme est lancé.

La méthode getResourceAsStream() permet de retrouver les fichiers dans les ressources du projet, même lorsque l'application est exécutée depuis un fichier JAR.

Ainsi, lorsqu'on clique sur Play dans IntelliJ, le programme peut retrouver les scénarios sans dépendre du chemin du dossier de travail.

#### Expérience : créez un scénario avec fleet.busCapacity = 0. Que se passe-t-il ? Quelle classe l'a refusé, et pourquoi est-ce mieux qu'un plantage plus tard dans la simulation ?

Le scénario est refusé avant le démarrage de la simulation.

La classe Settings, avec l'aide de Keys, vérifie que la capacité des autobus respecte la plage autorisée. Dans Settings.from(), la clé fleet.busCapacity doit avoir une valeur entre 1 et 100.

Comme la valeur 0 est en dehors de cette plage, une IllegalArgumentException est déclenchée et le programme affiche un message indiquant que la valeur est invalide.

C'est préférable parce que l'erreur est détectée dès le chargement des paramètres, plutôt que de provoquer des problèmes plus tard pendant la simulation.

## Question 3

### Graph - Dijkstra générique

#### Expliquez le rôle de la PriorityQueue dans ShortestPath.find. Que contient chaque entrée ?

La PriorityQueue permet de traiter en premier le nœud dont le coût total depuis le départ est le plus faible.

Chaque entrée contient :
- node : le nœud à visiter ;
- cost : le coût total du chemin pour atteindre ce nœud.
Ces informations sont stockées dans le record Entry<N>.

La file est triée selon le coût grâce à Double.compare().

#### Que sont les entrées périmées (stale) ? Pourquoi les ignorer plutôt que de les retirer de la file ?

Les entrées périmées sont des entrées qui restent dans la file après qu'un chemin plus court vers le même nœud a été découvert.

La méthode find() vérifie si le coût de l'entrée est supérieur au meilleur coût actuellement enregistré dans la map cost.

Si c'est le cas, l'entrée est ignorée avec continue.

On les ignore plutôt que de chercher à les retirer directement de la file parce que la PriorityQueue ne permet pas facilement de retrouver et de supprimer une entrée précise. Cette méthode simplifie donc l'algorithme tout en conservant son fonctionnement correct.

#### ShortestPath ne parle jamais de bus ni d'Uber. Trouvez ses trois utilisations dans le projet et, pour chacune, dites ce qu'est un nœud et ce que coûte un pas.

Il existe trois utilisations principales :
| Utilisation                      | Classe        | Représentation d'un nœud| Coût d'un pas |
|----------------------------------|---------------|-------------------------|---------------|
| Création des lignes de bus       | BusLinePlanner| Une intersection        | Distance entre deux intersections, multipliée par une pénalité selon l'utilisation de la route|
| Planification des trajets des clients| TripPlanner et BusNetwork         | Une paire arrêt-ligne (Boarding)              | Temps de déplacement en bus ou temps estimé d'une correspondance        | 
| Déplacement des Uber             | Roads        | Un nœud du réseau routier                  | Une minute par tronçon       | 

Ainsi, ShortestPath peut être réutilisé pour différents types de graphes sans connaître leur utilisation.

#### Quelle est la complexité de find en fonction du nombre de nœuds et de pas ?

Avec une file de priorité, la complexité habituelle de Dijkstra est :
\[
O((V+E)\log V)
\]

Où :
- \(V\) représente le nombre de nœuds ;
- \(E\) représente le nombre de pas ou d'arêtes.

Dans cette implémentation, les anciennes entrées restent dans la file. Une borne plus précise pour cette variante avec doublons est \(O((V+E)\log E)\), lorsque les coûts sont non négatifs.

## Question 4

### Trip — Les trajets

#### Qu'est-ce qu'un Boarding ? Pourquoi le nœud du graphe de recherche est-il une paire (arrêt, ligne) et pas simplement un arrêt ? Donnez un exemple où ça change le résultat.

Un Boarding représente la position d'un client à un arrêt précis sur une ligne de bus précise.

Le graphe utilise une paire (arrêt, ligne) parce qu'un même arrêt peut être desservi par plusieurs lignes. Le programme doit donc savoir sur quelle ligne le client se trouve afin de calculer correctement les déplacements et les correspondances.

Par exemple, si l'arrêt 5 est desservi par les lignes 1 et 2, être à l'arrêt 5 sur la ligne 1 n'est pas équivalent à être à l'arrêt 5 sur la ligne 2. Le client peut devoir changer de ligne pour poursuivre son trajet, ce qui ajoute un coût de correspondance.

#### Comment TripPlanner.toRides() transforme-t-il une suite de Boarding en une liste de BusRide ?

La méthode toRides() parcourt la liste des Boarding obtenue avec Dijkstra.

Elle regroupe les arrêts consécutifs qui appartiennent à la même ligne. Lorsqu'elle détecte un changement de ligne, elle crée un BusRide avec :
- le numéro de la ligne ;
- l'arrêt de départ ;
- l'arrêt d'arrivée.

Elle ajoute ensuite le dernier BusRide à la liste.

Cela permet de transformer un chemin détaillé en plusieurs segments de trajet en bus, séparés par les correspondances.

#### Pourquoi Ride est-elle une interface sealed ? Où le projet profite-t-il du switch sur ses deux implémentations ?

Ride est une interface sealed parce qu'elle limite les types de trajets possibles aux deux classes autorisées : BusRide et UberRide.

Cela évite que d'autres types de trajets non prévus soient ajoutés sans modifier la conception du programme.

Le projet profite de cette structure dans Snapshot.view(), où un switch distingue les deux types :
- BusRide crée une vue de client en attente d'un bus ;
- UberRide crée une vue de client en attente d'un Uber.

#### Pourquoi les tarifs (Fares) sont-ils en cents dans un long ? Donnez un exemple d'erreur que causerait un double.

Les tarifs sont enregistrés en cents dans un long pour éviter les erreurs de précision associées aux nombres décimaux en informatique.

Par exemple, une addition de nombres comme 0.1 + 0.2 avec des double peut produire une valeur légèrement différente de 0.3.

En utilisant des cents entiers, on peut additionner les montants de façon exacte. Un tarif de 3,50 $ est donc représenté par 350 cents.

// A TERMINER

