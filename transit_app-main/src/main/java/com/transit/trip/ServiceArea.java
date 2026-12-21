package com.transit.trip;

import java.util.ArrayDeque;
import java.util.Arrays;

import com.transit.model.CityMap;

/**
 * Calcule la zone accessible depuis un arrêt avec un parcours en largeur (BFS).
 */
public final class ServiceArea {
    public static final int MAX_MINUTES = 10;
    private ServiceArea() {
}

    /**
     * Calcule la distance en tronçons depuis un nœud.
     * Les nœuds non atteints ont une distance de -1.
     */
    public static int[] distancesFrom(CityMap map, int start) {
        if (start < 0 || start >= map.nodeCount()) {
            throw new IllegalArgumentException("Identifiant de départ invalide : " + start);
        }

        int[] distances = new int[map.nodeCount()];
        Arrays.fill(distances, -1);

        ArrayDeque<Integer> queue = new ArrayDeque<>();

        distances[start] = 0;
        queue.addLast(start);

        while (!queue.isEmpty()) {
            int current = queue.removeFirst();

            for (int neighbor : map.neighbors(current)) {
                if (distances[neighbor] == -1) {
                    distances[neighbor] = distances[current] + 1;
                    queue.addLast(neighbor);
                }
            }
        }

        return distances;
    }

    /**
     * Trouve l'arrêt desservi par le plus grand nombre de lignes
     * et compte les intersections accessibles en MAX_MINUTES tronçons ou moins.
     */
    public static Result analyze(CityMap map) {
        int bestStop = -1;
        int mostLines = -1;

        for (int id : map.intersectionIds()) {
            int lineCount = map.linesAt(id).size();
            if (lineCount > mostLines) {
                mostLines = lineCount;
                bestStop = id;
            }
        }

        if (bestStop == -1) {
            return new Result(-1, 0);
        }

        int[] distances = distancesFrom(map, bestStop);
        int count = 0;
        for (int id : map.intersectionIds()) {
            if (distances[id] >= 0 && distances[id] <= MAX_MINUTES) {
                count++;
            }
        }

        return new Result(bestStop, count);
    }

    public record Result(int startStop, int intersectionCount) {
    }
}