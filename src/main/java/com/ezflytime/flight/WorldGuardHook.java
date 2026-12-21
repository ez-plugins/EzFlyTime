package com.ezflytime.flight;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Keeps WorldGuard classes out of the main plugin when the optional dependency is absent.
 */
public final class WorldGuardHook {
    private WorldGuardHook() {}

    public static void registerFlag(JavaPlugin plugin) {
        if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) return;
        try {
            WorldGuardAccess.register();
        } catch (RuntimeException | LinkageError ex) {
            plugin.getLogger().warning("Could not register the WorldGuard flight flag: " + ex.getMessage());
        }
    }

    public static boolean allowsFlight(Player player, Location location) {
        if (!Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) return true;
        try {
            return WorldGuardAccess.allowsFlight(player, location);
        } catch (RuntimeException | LinkageError ex) {
            // When the integration is configured, fail closed if its API is unavailable.
            return false;
        }
    }
}
