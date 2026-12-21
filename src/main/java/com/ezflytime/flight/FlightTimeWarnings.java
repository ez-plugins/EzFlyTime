package com.ezflytime.flight;

import java.util.Collection;

/** Determines when a countdown crosses a configured warning threshold. */
public final class FlightTimeWarnings {
    private FlightTimeWarnings() {}

    public static boolean shouldWarn(int previous, int remaining, Collection<Integer> thresholds) {
        return remaining > 0 && remaining < previous
                && thresholds.stream().anyMatch(threshold -> threshold != null
                && threshold > 0 && previous > threshold && remaining <= threshold);
    }
}
