package com.ezflytime.command;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

/** Read-only checks. Never print database credentials or connection strings. */
public final class Diagnostics {
    private final EzFlyTimePlugin plugin;

    public Diagnostics(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
    }

    public void report(CommandSender sender) {
        FileConfiguration config = plugin.getConfig();
        com.ezflytime.util.ServerScheduler.message(plugin, sender, "§6EzFlyTime diagnostics");
        com.ezflytime.util.ServerScheduler.message(plugin, sender, "§7Server: " + plugin.getServer().getName() + " " + plugin.getServer().getBukkitVersion());
        com.ezflytime.util.ServerScheduler.message(plugin, sender, "§7Java: " + System.getProperty("java.version"));
        String storage = config.getString("storage.type", "yaml");
        check(sender, "Storage type " + storage, "yaml".equalsIgnoreCase(storage) || "mysql".equalsIgnoreCase(storage),
                "Use yaml or mysql");
        check(sender, "Flight manager", plugin.getServiceRegistry() != null
                && plugin.getServiceRegistry().getFlyTimeManager() != null, "Check startup logs");
        integration(sender, "SuperiorSkyblock2", config.getBoolean("flight.restrictions.claims.superiorskyblock2.enabled"));
        integration(sender, "GriefPrevention", config.getBoolean("flight.restrictions.claims.griefprevention.enabled"));
        integration(sender, "Lands", config.getBoolean("flight.restrictions.claims.lands.enabled"));
        integration(sender, "WorldGuard", config.getBoolean("flight.restrictions.worldguard.enabled"));
        integration(sender, "TeamsAPI", config.getBoolean("teams.enabled", true));
        integration(sender, "mcMMO", config.getBoolean("auto-flight-rewards.enabled")
                && config.getBoolean("auto-flight-rewards.mcmmo.enabled", true));
        integration(sender, "EzCountdown", config.getBoolean("integrations.ezcountdown.enabled", true));
        integration(sender, "PlaceholderAPI", true);
        if (config.getBoolean("voucher-shop.enabled", true)) {
            check(sender, "Voucher shop economy", plugin.getServiceRegistry() != null
                    && plugin.getServiceRegistry().getEconomy() != null, "Install Vault and an economy provider for purchases");
        }
        check(sender, "Voucher definitions", config.getConfigurationSection("vouchers") != null
                && !config.getConfigurationSection("vouchers").getKeys(false).isEmpty(), "Define vouchers in config.yml");
        int limit = config.getInt("flight.max-single-flight-seconds", 0);
        check(sender, "Single-flight limit", limit >= 0, "Use zero or a positive number");
        com.ezflytime.util.ServerScheduler.message(plugin, sender, "§7Integration checks report plugin presence, not API health. Check startup logs for hook errors.");
    }

    private void integration(CommandSender sender, String name, boolean enabled) {
        Plugin dependency = plugin.getServer().getPluginManager().getPlugin(name);
        if (!enabled) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§7" + name + " integration disabled");
        } else if (dependency == null || !dependency.isEnabled()) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§e" + name + " unavailable (optional if unused)");
        } else {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§a" + name + " installed and enabled");
        }
    }

    private void check(CommandSender sender, String label, boolean ok, String hint) {
        com.ezflytime.util.ServerScheduler.message(plugin, sender, (ok ? "§aOK " : "§eWARN ") + label + (ok ? "" : " — " + hint));
    }
}
