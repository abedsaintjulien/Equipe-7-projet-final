package com.transit.engine;

import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.trip.UberRide;
import com.transit.model.CityMap;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

public final class Dispatcher {

    private final CityMap map;

    public Dispatcher(CityMap map) {
        this.map = map;
    }

    private record Pairing(
            Uber uber,
            Customer customer,
            double distance
    ) {}

    public void dispatch(List<Uber> ubers, List<Customer> customers) {

        PriorityQueue<Pairing> queue = new PriorityQueue<>(
                Comparator.comparingDouble(Pairing::distance)
        );

        // 1. Construire toutes les paires possibles
        for (Uber uber : ubers) {
            if (!uber.isFree()) {
                continue;
            }

            for (Customer customer : customers) {

                if (customer.state() != Customer.State.WAITING
                        || !(customer.currentRide() instanceof UberRide)) {
                    continue;
                }

                double distance = map.node(uber.targetNode())
                        .distanceTo(map.node(customer.currentRide().from()));

                queue.offer(new Pairing(uber, customer, distance));
            }
        }

        // 2. Empêcher les doubles attributions
        Set<Uber> assignedUbers = new HashSet<>();
        Set<Customer> assignedCustomers = new HashSet<>();

        // 3. Traiter les paires de la plus courte à la plus longue
        while (!queue.isEmpty()) {

            Pairing pairing = queue.poll();

            Uber uber = pairing.uber();
            Customer customer = pairing.customer();

            if (assignedUbers.contains(uber)
                    || assignedCustomers.contains(customer)) {
                continue;
            }

            if (!uber.isFree()
                    || customer.state() != Customer.State.WAITING) {
                continue;
            }

            if (uber.assign(customer)) {
                assignedUbers.add(uber);
                assignedCustomers.add(customer);
            }
        }
    }
}
