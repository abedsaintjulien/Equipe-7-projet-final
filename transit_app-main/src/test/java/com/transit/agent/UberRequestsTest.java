package com.transit.agent;

import com.transit.metrics.Metrics;
import com.transit.trip.Fares;
import com.transit.trip.UberRide;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UberRequestsTest {

    private static final Fares FARES = new Fares(350, 300, 60);

    @Test
    void fifoServesCustomersInArrivalOrder() {

        Metrics metrics = new Metrics();
        BusStops stops = new BusStops();

        Customer client3 = new Customer(
                3, List.of(new UberRide(4, 0)),
                30, stops, metrics, FARES
        );

        Customer client1 = new Customer(
                1, List.of(new UberRide(4, 0)),
                10, stops, metrics, FARES
        );

        Customer client2 = new Customer(
                2, List.of(new UberRide(4, 0)),
                20, stops, metrics, FARES
        );

        UberRequests requests = new UberRequests(true);

        requests.refresh(List.of(client3, client1, client2));

        assertEquals(1, requests.open().get(0).id());
        assertEquals(2, requests.open().get(1).id());
        assertEquals(3, requests.open().get(2).id());
    }
}
