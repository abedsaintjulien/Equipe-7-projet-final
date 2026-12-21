package com.transit.settings;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeysTest {

    @Test
    void invalidIntegerIsRejectedWithTheKeyName() {

        Properties properties = new Properties();
        properties.setProperty("fleet.busCapacity", "abc");
        Keys keys = new Keys(properties);


        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> keys.integer("fleet.busCapacity", 1, 100)
        );


        assertTrue(error.getMessage().contains("fleet.busCapacity"), error.getMessage());
    }
}
