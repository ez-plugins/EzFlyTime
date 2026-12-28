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
    WINGS,
    /** Three spinning strands in a funnel that widens from the feet upwards. */
    VORTEX,
    /** Three tilted orbits around the player, like the model of an atom. */
    ATOM,
    /** Slowly beating butterfly wings behind the player. */
    BUTTERFLY;

    /** Upper bound so a typo in the config cannot spawn thousands of particles per tick. */
    public static final int MAX_POINTS = 64;

    private static final double TWO_PI = Math.PI * 2;
    private static final double FLAP_PERIOD_MILLIS = 1400.0;

    /** Right wing outline as {sideways, height} pairs, mirrored for the left wing. */
    private static final double[][] WING = {
            {0.20, 1.20}, {0.40, 1.45}, {0.65, 1.70}, {0.95, 1.90}, {1.30, 1.95}, {1.60, 1.75},
            {1.45, 1.45}, {1.20, 1.20}, {0.95, 1.00}, {0.70, 0.80}, {0.45, 0.70}, {0.25, 0.90}
    };

    private static final double BUTTERFLY_PERIOD_MILLIS = 1800.0;
    /** Height on the player that a resized butterfly wing grows from. */
    private static final double BUTTERFLY_CENTRE = 1.15;

    /** Right butterfly wing outline, upper then lower lobe, mirrored for the left wing. */
    private static final double[][] BUTTERFLY_WING = {
            {0.15, 1.30}, {0.35, 1.65}, {0.60, 1.95}, {0.90, 2.15}, {1.20, 2.25}, {1.45, 2.15},
            {1.55, 1.90}, {1.45, 1.65}, {1.25, 1.45}, {0.95, 1.30}, {0.65, 1.20}, {0.35, 1.15},
            {0.65, 1.05}, {0.95, 0.90}, {1.10, 0.65}, {1.05, 0.40}, {0.85, 0.25}, {0.60, 0.30},
            {0.40, 0.55}, {0.25, 0.80}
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
     * @param points how many points to draw (wings and butterfly: per wing, capped by the outline)
     * @param radius circle radius, or the size multiplier for wings and butterfly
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
            case VORTEX:
                for (int i = 0; i < n; i++) {
                    double rise = i / (double) n;
                    double angle = phase + rise * TWO_PI + (i % 3) * TWO_PI / 3;
                    double width = radius * (0.2 + 0.8 * rise);
                    out.add(new Vector(Math.cos(angle) * width, rise * 2.4, Math.sin(angle) * width));
                }
                break;
            case ATOM:
                addAtom(out, n, radius, phase);
                break;
            case BUTTERFLY:
                addButterfly(out, Math.min(n, BUTTERFLY_WING.length), radius, yaw, millis);
                break;
            default:
                out.add(new Vector(0, 0, 0));
        }
        return out;
    }

    /** Spreads the points over three rings, each tilted 60 degrees and turned a third further. */
    private static void addAtom(List<Vector> out, int n, double radius, double phase) {
        int rings = 3;
        double tilt = Math.PI / 3;
        for (int i = 0; i < n; i++) {
            int ring = i % rings;
            int perRing = (n - ring + rings - 1) / rings;
            double angle = phase + TWO_PI * (i / rings) / perRing + ring * TWO_PI / 9;
            double turn = ring * Math.PI / rings;
            double along = Math.cos(angle) * radius;
            double across = Math.sin(angle) * radius * Math.cos(tilt);
            out.add(new Vector(along * Math.cos(turn) - across * Math.sin(turn),
                    1.1 + Math.sin(angle) * radius * Math.sin(tilt),
                    along * Math.sin(turn) + across * Math.cos(turn)));
        }
    }

    private static void addButterfly(List<Vector> out, int perWing, double scale, float yaw, long millis) {
        double beat = Math.sin((millis % (long) BUTTERFLY_PERIOD_MILLIS) / BUTTERFLY_PERIOD_MILLIS * TWO_PI);
        double flap = 0.45 + 0.4 * beat;
        for (int i = 0; i < perWing; i++) {
            double[] point = BUTTERFLY_WING[i * BUTTERFLY_WING.length / perWing];
            double height = BUTTERFLY_CENTRE + (point[1] - BUTTERFLY_CENTRE) * scale;
            addPair(out, point[0] * scale, height, flap, yaw);
        }
    }

    /** Adds a point and its mirror image behind the player, folded back by the flap angle. */
    private static void addPair(List<Vector> out, double width, double height, double flap, float yaw) {
        double radians = Math.toRadians(yaw);
        // Bukkit yaw 0 looks towards +Z
        Vector forward = new Vector(-Math.sin(radians), 0, Math.cos(radians));
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        for (int side = -1; side <= 1; side += 2) {
            out.add(right.clone().multiply(width * Math.cos(flap) * side)
                    .subtract(forward.clone().multiply(0.3 + width * Math.sin(flap)))
                    .setY(height));
        }
    }

    private static void addWings(List<Vector> out, int perWing, double scale, float yaw, long millis) {
        double flap = 0.35 + 0.3 * Math.sin((millis % (long) FLAP_PERIOD_MILLIS) / FLAP_PERIOD_MILLIS * TWO_PI);
        for (int i = 0; i < perWing; i++) {
            double[] point = WING[i * WING.length / perWing];
            addPair(out, point[0] * scale, point[1], flap, yaw);
        }
    }
}
