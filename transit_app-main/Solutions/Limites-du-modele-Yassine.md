# Partie A — Les limites du modèle
*Yassine Ani*

## Limite 1 — Un Uber prend toujours le client le plus proche, sans tenir compte de l'attente

**Ce que le modèle cache.** `Uber.claimNearestRequest()` trie les demandes ouvertes **uniquement
par distance** et réclame la plus proche. Il n'existe aucune file d'attente, aucune priorité
d'ancienneté. Un client qui attend depuis quarante minutes en périphérie passe systématiquement
après un client apparu dix secondes plus tôt à côté du véhicule. S'ajoute à cela le fait qu'un
Uber libre erre au hasard (`wanderToRandomNeighbor`), et comme le centre de la carte est plus
densément maillé — les nœuds de degré 6 et 7 y sont tous concentrés — les véhicules y reviennent
naturellement.

**Effet sur nos conclusions.** Les temps d'attente moyens que nous rapportons **sous-estiment
l'inégalité réelle** du service. Notre moyenne de 29 minutes sur le scénario par défaut recouvre en
fait des clients centraux servis en quelques minutes et des clients périphériques qui attendent
beaucoup plus longtemps, voire indéfiniment. Le scénario `flotte-uber` le montre bien : avec
beaucoup plus de véhicules, l'attente moyenne monte quand même à **73,3 minutes** et le trajet
porte-à-porte à **156,6 minutes**. Ajouter des Uber ne règle donc pas le problème, parce que la
cause n'est pas le nombre de véhicules mais la règle d'affectation : un Uber passe l'essentiel de
son temps à rejoindre un client, et il choisit toujours le plus proche. En observant la simulation,
on voit la file s'accumuler aux extrémités de la carte pendant que les véhicules tournent au
centre. Conclure « le service est acceptable » à partir de la moyenne serait donc faux pour une
partie des usagers.

**Amélioration proposée.** Remplacer le choix individuel par un **répartiteur central** qui
apparie Uber et clients avec une file de priorité pondérant distance *et* temps d'attente — un
client au-delà d'un certain seuil d'attente passe devant. Il faudrait alors mesurer non plus la
moyenne, mais le **90ᵉ centile** de l'attente, qui est le chiffre qui révèle les laissés-pour-compte.

## Limite 2 — La demande est uniforme, sans heure de pointe ni direction dominante

**Ce que le modèle cache.** Dans `CustomerSpawner`, le débit d'apparition est
`perMinute × rushHourFactor`, et les origines comme les destinations sont tirées **au hasard**
parmi les arrêts (avec une part fixe de 40 % vers un terminus). L'heure de pointe multiplie donc
la demande par 10, mais **uniformément** : elle ne lui donne aucune direction. La vraie demande
d'un réseau de transport est orientée — le matin tout le monde va vers le centre, le soir tout le
monde en revient — et elle monte puis redescend, au lieu de s'allumer et de s'éteindre d'un coup.

**Effet sur nos conclusions.** C'est visible dans nos propres chiffres : en passant au scénario
`demande-elevee`, l'attente moyenne monte de 29 à **44,9 minutes** et le nombre de clients en
attente de 57 à **282**. Mais cette saturation est **symétrique** : les bus se remplissent autant
dans un sens que dans l'autre. Dans un vrai réseau à la même charge, une direction serait pleine
et l'autre presque vide, donc une partie de la capacité serait gaspillée. Nos conclusions sur le
nombre de bus nécessaires sont donc **optimistes** : on dimensionne pour une demande parfaitement
équilibrée, qui est le meilleur cas possible. On observe aussi que les terminus restent presque
vides alors que les milieux de ligne sont chargés — artefact du tirage uniforme, puisqu'un arrêt
central a mécaniquement plus de chances de se trouver sur le trajet de quelqu'un.

**Amélioration proposée.** Remplacer le facteur unique par une **courbe de demande horaire** et
des **poids par arrêt dépendant de l'heure** : le matin, origines périphériques et destinations
centrales ; le soir, l'inverse. Il faudrait alors mesurer le taux d'occupation **par sens de
circulation** et non globalement, pour voir le déséquilibre que le modèle actuel masque.

## Limite 3 — Les bus ne subissent ni trafic, ni feux, ni irrégularité

**Ce que le modèle cache.** Un bus avance d'un tronçon par minute simulée, toujours, et ne
s'arrête que le temps fixe de `STOP_DWELL_TICKS`. Il n'y a ni congestion, ni feux rouges, ni
variation du temps de montée selon le nombre de passagers. Les véhicules d'une même ligne ne
peuvent donc jamais se rattraper ni former de peloton.

**Effet sur nos conclusions.** Les temps de trajet porte-à-porte que nous rapportons sont des
**bornes optimistes**. Dans un réseau réel, c'est précisément l'irrégularité qui dégrade le
service : un bus en retard trouve plus de monde à l'arrêt suivant, met plus de temps à charger,
et prend encore plus de retard. Notre modèle ne peut pas produire ce phénomène, donc il ne peut
pas servir à évaluer la robustesse d'un horaire — seulement son cas idéal.

**Amélioration proposée.** Faire dépendre le temps d'arrêt du nombre de montées et de descentes,
et ajouter un aléa sur le temps de parcours d'un tronçon. On pourrait alors mesurer l'écart-type
de l'intervalle entre deux bus d'une même ligne, et non seulement sa moyenne.
