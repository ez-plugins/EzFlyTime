package com.ezflytime.api;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Public entry point for other plugins, registered with Bukkit's services manager:
 *
 * <pre>{@code
 * RegisteredServiceProvider<EzFlyTimeAPI> provider =
 *         Bukkit.getServicesManager().getRegistration(EzFlyTimeAPI.class);
 * EzFlyTimeAPI api = provider != null ? provider.getProvider() : null;
 * }</pre>
 *
 * Methods taking a {@link Player} must be called on the thread that owns that player
 * (the main thread, or the player's region thread on Folia).
 */
public interface EzFlyTimeAPI {

    /** Returns the stored flight time in seconds, or 0 when there is none. */
    int getRemainingSeconds(UUID playerId);

    /** Returns true while EzFlyTime is providing this player's flight. */
    boolean isManagedFlight(Player player);

    /**
     * Adds flight time and enables flight where restrictions allow it.
     *
     * @return false when a {@code FlyTimeChangeEvent} listener blocked the change
     * @throws IllegalArgumentException if seconds is not positive
     */
    boolean addTime(Player player, int seconds);

    /**
     * Removes flight time, stopping at zero.
     *
     * @return false when the player had no time or a listener blocked the change
     * @throws IllegalArgumentException if seconds is not positive
     */
    boolean removeTime(Player player, int seconds);

    /**
     * Replaces the player's flight time.
     *
     * @return false when a listener blocked the change
     * @throws IllegalArgumentException if seconds is negative
     */
    boolean setTime(Player player, int seconds);
}
