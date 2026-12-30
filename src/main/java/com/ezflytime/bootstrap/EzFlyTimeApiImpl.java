package com.ezflytime.bootstrap;

import com.ezflytime.api.EzFlyTimeAPI;
import com.ezflytime.api.FlyTimeCause;
import com.ezflytime.flight.FlyTimeManager;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Looks up the manager on every call because a reload replaces it. */
final class EzFlyTimeApiImpl implements EzFlyTimeAPI {

    private final ServiceRegistry registry;

    EzFlyTimeApiImpl(ServiceRegistry registry) {
        this.registry = registry;
    }

    private FlyTimeManager manager() {
        return registry.getFlyTimeManager();
    }

    @Override
    public int getRemainingSeconds(UUID playerId) {
        return manager().getRemainingSeconds(playerId);
    }

    @Override
    public boolean isManagedFlight(Player player) {
        return manager().isManagedFlight(player);
    }

    @Override
    public boolean addTime(Player player, int seconds) {
        requirePositive(seconds);
        return manager().addTime(player, seconds, false, FlyTimeCause.API) != FlyTimeManager.CANCELLED;
    }

    @Override
    public boolean removeTime(Player player, int seconds) {
        requirePositive(seconds);
        int current = manager().getRemainingSeconds(player);
        return current > 0 && manager().setTime(player, Math.max(0, current - seconds), false, FlyTimeCause.API);
    }

    @Override
    public boolean setTime(Player player, int seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must not be negative");
        }
        return manager().setTime(player, seconds, false, FlyTimeCause.API);
    }

    private static void requirePositive(int seconds) {
        if (seconds <= 0) {
            throw new IllegalArgumentException("seconds must be positive");
        }
    }
}
