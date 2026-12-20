package com.transit.trip;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Le cas limite d'un réseau gratuit : tous les tarifs à zéro.
 *
 * <p>Un scénario peut très bien mettre {@code fares.uber.perMinute = 0} pour étudier la demande sans
 * l'effet du prix. {@link Fares#uberRideCents} fait alors une multiplication et un arrondi sur zéro,
 * et doit rendre zéro quelle que soit la durée de la course — y compris pour une course très longue,
 * où un arrondi mal placé donnerait un cent de trop.
 */
class FreeFaresTest {

    private static final Fares FREE = new Fares(0, 0, 0);

    @Test
    void aFreeNetworkChargesNothingForABusTrip() {
        assertEquals(0, FREE.busTripCents());
    }

    @Test
    void aFreeUberRideCostsNothingHoweverLongItLasts() {
        assertEquals(0, FREE.uberRideCents(0));
        assertEquals(0, FREE.uberRideCents(1));
        assertEquals(0, FREE.uberRideCents(100_000));
    }

    @Test
    void onlyThePerMinutePartIsFreeWhenTheBaseIsNot() {
        Fares baseOnly = new Fares(0, 250, 0);
        assertEquals(250, baseOnly.uberRideCents(0));
        assertEquals(250, baseOnly.uberRideCents(10_000));
    }
}
