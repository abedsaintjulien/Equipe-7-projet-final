package com.transit.agent;

import com.transit.trip.UberRide;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Les clients qui attendent un Uber pendant ce tick et que personne n'a encore réservés.
 *
 * <p>Reconstruit par le thread du moteur avant la phase parallèle des Uber, puis seulement lu. Plusieurs
 * Uber peuvent voir le même client : {@link Customer#tryClaim()} décide qui l'obtient.
 */
public final class UberRequests {

    private final boolean fifo;
    private final ArrayDeque<Customer> open = new ArrayDeque<>();

    // TODO Q6 (★★) : stratégie « premier arrivé, premier servi » avec une file (ArrayDeque) — voir docs/QUESTIONS.md
    public UberRequests() {
        this(false);
    }

    public UberRequests(boolean fifo) {
        this.fifo = fifo;
    }

    public void refresh(List<Customer> customers) {
        open.clear();

        List<Customer> requests = new ArrayList<>();

        for (Customer customer : customers) {
            if (customer.state() == Customer.State.WAITING && customer.currentRide() instanceof UberRide) {
                requests.add(customer);
            }
        }

        if (fifo) {
            requests.sort(Comparator.comparingLong(Customer::waitingSince));
        }

        for (Customer customer : requests) {
            open.addLast(customer);
        }
    }

    public List<Customer> open() {
        return List.copyOf(open);
    }

    public boolean isFifo() {
        return fifo;
    }
}
