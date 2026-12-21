package com.transit.engine;

import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Journal des événements de la simulation.
 *
 * Les clients peuvent publier des événements en parallèle.
 * Seul le moteur vide la file et modifie l'historique.
 */
public final class EventLog {

    private static final int MAX_EVENTS = 10;

    private final ConcurrentLinkedQueue<Event> queue =
            new ConcurrentLinkedQueue<>();

    private final ArrayDeque<Event> history =
            new ArrayDeque<>();

    /**
     * Événement publié par un client.
     */
    public record Event(long tick, String text) {
    }

    /**
     * Publie un événement depuis n'importe quel thread.
     */
    public void publish(Event event) {
        queue.offer(event);
    }

    /**
     * Vide les événements reçus et conserve les 10 plus récents.
     * Cette méthode est appelée uniquement par le moteur.
     */
    public List<Event> drain() {
        Event event;
        while ((event = queue.poll()) != null) {
            history.addFirst(event);
            if (history.size() > MAX_EVENTS) {
                history.removeLast();
            }
        }

        return List.copyOf(history);
    }
}