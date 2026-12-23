package com.ezflytime.command;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.flight.FlyTimeManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class FlySpeedCommand implements CommandExecutor, TabCompleter {
    private final EzFlyTimePlugin plugin;

    public FlySpeedCommand(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
    }

    static int maximumLevel(Player player) {
        for (int level = 10; level >= 1; level--) {
            if (player.hasPermission("ezflytime.speed." + level)) return Math.max(2, level);
        }
        return 2;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "Only players can change their flight speed.");
            return true;
        }
        if (!player.hasPermission("ezflytime.speed")) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.no-permission"));
            return true;
        }
        FlyTimeManager manager = plugin.getServiceRegistry().getFlyTimeManager();
        if (manager == null) return true;
        if (args.length == 1 && args[0].equalsIgnoreCase("reset")) {
            manager.resetManagedSpeed(player);
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "Flight speed reset.");
            return true;
        }
        int max = maximumLevel(player);
        int level;
        try {
            level = args.length == 1 ? Integer.parseInt(args[0]) : 0;
        } catch (NumberFormatException exception) {
            level = 0;
        }
        if (level < 1 || level > max) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "Usage: /flyspeed <1-" + max + "|reset>");
        } else if (!manager.setManagedSpeed(player, level * 0.05f)) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "Enable EzFlyTime flight first.");
        } else {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "Flight speed set to level " + level + ".");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player) || !player.hasPermission("ezflytime.speed") || args.length != 1) return List.of();
        List<String> options = new ArrayList<>();
        for (int i = 1; i <= maximumLevel(player); i++) options.add(String.valueOf(i));
        options.add("reset");
        options.removeIf(option -> !option.startsWith(args[0].toLowerCase(java.util.Locale.ROOT)));
        return options;
    }
}
