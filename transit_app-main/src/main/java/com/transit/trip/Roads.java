package com.transit.trip;

import com.transit.graph.ShortestPath;
import com.transit.graph.ShortestPath.Step;
import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Rouler sur le réseau routier (les Uber). Chaque tronçon coûte une minute simulée.
 */
public final class Roads {

    private Roads() {
    }

    // FAIT Q14 (★★★) : trouver la route par un parcours en largeur (BFS) au lieu de Dijkstra

    /** Case du tableau des prédécesseurs encore jamais atteinte : sert aussi de marque « pas visité ». */
    private static final int UNVISITED = -1;

    /** @return les nœuds de {@code from} à {@code to}, les deux inclus (le réseau est connexe) */
    public static List<Integer> fastestRoute(CityMap map, int from, int to) {
        return bfsRoute(map, from, to);
    }

    /**
     * Plus court chemin par parcours en largeur. Valable ici parce que <b>chaque tronçon coûte une
     * minute</b> : à coûts égaux, le premier chemin qui atteint un nœud est aussi le moins cher, et la
     * file suffit — pas besoin de la file de priorité de Dijkstra.
     *
     * <p>Coût : O(V + E), contre O((V + E) log V) pour Dijkstra.
     *
     * @return les nœuds de {@code from} à {@code to}, les deux inclus ; {@code [from]} si {@code from == to}
     */
    public static List<Integer> bfsRoute(CityMap map, int from, int to) {
        int[] previous = new int[map.nodeCount()];
        Arrays.fill(previous, UNVISITED);
        previous[from] = from; // son propre prédécesseur : marque le départ comme visité et arrête la remontée

        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(from);
        while (!queue.isEmpty()) {
            int node = queue.poll();
            if (node == to) {
                break;
            }
            for (int next : map.neighbors(node)) {
                if (previous[next] == UNVISITED) {
                    previous[next] = node; // marqué à l'ENTRÉE dans la file, jamais à la sortie :
                    queue.add(next);       // sinon un même nœud y entrerait plusieurs fois
                }
            }
        }
        if (previous[to] == UNVISITED) {
            throw new IllegalStateException("Aucune route de " + from + " vers " + to);
        }
        return rebuildPath(previous, from, to);
    }

    /** Remonte les prédécesseurs de {@code to} jusqu'à {@code from}, puis inverse pour aller dans le bon sens. */
    private static List<Integer> rebuildPath(int[] previous, int from, int to) {
        List<Integer> path = new ArrayList<>();
        for (int node = to; node != from; node = previous[node]) {
            path.add(node);
        }
        path.add(from);
        Collections.reverse(path);
        return List.copyOf(path);
    }

    /**
     * L'ancienne route par Dijkstra, gardée pour comparer : même longueur de chemin que {@link #bfsRoute},
     * mais une file de priorité à maintenir, donc O((V + E) log V).
     */
    public static List<Integer> dijkstraRoute(CityMap map, int from, int to) {
        return ShortestPath.find(List.of(from), n -> n == to, n -> steps(map, n)).orElseThrow().nodes();
    }

    private static List<Step<Integer>> steps(CityMap map, int node) {
        List<Step<Integer>> steps = new ArrayList<>();
        for (int next : map.neighbors(node)) {
            steps.add(new Step<>(next, 1));
        }
        return steps;
    }
}
