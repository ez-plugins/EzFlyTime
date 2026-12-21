package com.ezflytime.flight;

import org.junit.jupiter.api.Test;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class FlightTimeWarningsTest {
    private final List<Integer> thresholds = Arrays.asList(60, 10);

    @Test void defaultConfigurationLoadsWithWarningSettings() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        try (InputStreamReader reader = new InputStreamReader(
                getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            config.load(reader);
        }
        assertTrue(config.getBoolean("flight.low-time-warnings.enabled"));
        assertEquals(thresholds, config.getIntegerList("flight.low-time-warnings.thresholds-seconds"));
    }

    @Test void warnsOnCrossingEachThreshold() {
        assertTrue(FlightTimeWarnings.shouldWarn(61, 60, thresholds));
        assertTrue(FlightTimeWarnings.shouldWarn(11, 10, thresholds));
        assertFalse(FlightTimeWarnings.shouldWarn(60, 59, thresholds));
        assertFalse(FlightTimeWarnings.shouldWarn(10, 9, thresholds));
    }

    @Test void refillsAllowAnotherCrossing() {
        assertFalse(FlightTimeWarnings.shouldWarn(9, 100, thresholds));
        assertTrue(FlightTimeWarnings.shouldWarn(61, 60, thresholds));
    }

    @Test void ignoresEmptyInvalidAndExpiredThresholds() {
        assertFalse(FlightTimeWarnings.shouldWarn(1, 0, Arrays.asList(null, 0, -1)));
        assertFalse(FlightTimeWarnings.shouldWarn(61, 60, Collections.emptyList()));
        assertFalse(FlightTimeWarnings.shouldWarn(60, 60, thresholds));
    }
}
