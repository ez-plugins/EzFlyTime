package com.ezflytime.particles;

import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Animated formations an effect can be drawn in. Every shape is a set of offsets from the player's
 * feet, so it follows the player and (for wings) turns with them.
 */
public enum ParticleShape {
    /** A single cloud of particles (the default). */
    POINT,
    /** A circle around the player's waist. */
    RING,
    /** A small spinning circle above the head. */
    HALO,
    /** Two or more strands spiralling up around the player. */
    HELIX,
    /** A few particles circling the player while bobbing up and down. */
    ORBIT,
    /** A pair of flapping wings behind the player. */
    WINGS;

    /** Upper bound so a typo in the config cannot spawn thousands of particles per tick. */
    public static final int MAX_POINTS = 64;

    private static final double TWO_PI = Math.PI * 2;
    private static final double FLAP_PERIOD_MILLIS = 1400.0;

    /** Right wing outline as {sideways, height} pairs, mirrored for the left wing. */
    private static final double[][] WING = {
            {0.20, 1.20}, {0.40, 1.45}, {0.65, 1.70}, {0.95, 1.90}, {1.30, 1.95}, {1.60, 1.75},
            {1.45, 1.45}, {1.20, 1.20}, {0.95, 1.00}, {0.70, 0.80}, {0.45, 0.70}, {0.25, 0.90}
    };

    /** Shape by name; unknown or missing names give {@link #POINT}. */
    public static ParticleShape parse(String name) {
        if (name == null) return POINT;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return POINT;
        }
    }

    /**
     * @param points how many points to draw (wings: per wing, capped by the outline)
     * @param radius circle radius, or the width multiplier for wings
     * @param period milliseconds for one full turn
     * @param yaw    the player's yaw in degrees
     * @param millis current time, drives the animation
     */
    public List<Vector> offsets(int points, double radius, long period, float yaw, long millis) {
        int n = Math.max(1, Math.min(points, MAX_POINTS));
        double phase = period > 0 ? (millis % period) / (double) period * TWO_PI : 0.0;
        List<Vector> out = new ArrayList<>();
        switch (this) {
            case RING:
            case HALO:
                double height = this == HALO ? 2.3 : 1.0;
                for (int i = 0; i < n; i++) {
                    double angle = phase + TWO_PI * i / n;
                    out.add(new Vector(Math.cos(angle) * radius, height, Math.sin(angle) * radius));
                }
                break;
            case HELIX:
                for (int i = 0; i < n; i++) {
                    double rise = (phase / TWO_PI + (i / 2) / (double) ((n + 1) / 2)) % 1.0;
                    double angle = rise * TWO_PI * 2 + (i % 2) * Math.PI;
                    out.add(new Vector(Math.cos(angle) * radius, rise * 2.2, Math.sin(angle) * radius));
                }
                break;
            case ORBIT:
                for (int i = 0; i < n; i++) {
                    double angle = phase + TWO_PI * i / n;
                    out.add(new Vector(Math.cos(angle) * radius, 1.0 + Math.sin(angle * 2) * 0.5,
                            Math.sin(angle) * radius));
                }
                break;
            case WINGS:
                addWings(out, Math.min(n, WING.length), radius, yaw, millis);
                break;
            default:
                out.add(new Vector(0, 0, 0));
        }
        return out;
    }

    private static void addWings(List<Vector> out, int perWing, double scale, float yaw, long millis) {
        double radians = Math.toRadians(yaw);
        // Bukkit yaw 0 looks towards +Z
        Vector forward = new Vector(-Math.sin(radians), 0, Math.cos(radians));
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        double flap = 0.35 + 0.3 * Math.sin((millis % (long) FLAP_PERIOD_MILLIS) / FLAP_PERIOD_MILLIS * TWO_PI);
        for (int i = 0; i < perWing; i++) {
            double[] point = WING[i * WING.length / perWing];
            for (int side = -1; side <= 1; side += 2) {
                double sideways = point[0] * scale * Math.cos(flap) * side;
                double back = 0.3 + point[0] * scale * Math.sin(flap);
                out.add(right.clone().multiply(sideways)
                        .subtract(forward.clone().multiply(back))
                        .setY(point[1]));
            }
        }
    }
}
