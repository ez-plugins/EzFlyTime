package com.ezflytime.command;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.config.ConfigManager;
import com.ezflytime.flight.FlyTimeManager;
import com.ezflytime.util.TimeFormatter;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class EzFlyTimeCommand implements CommandExecutor, TabCompleter {

    private final EzFlyTimePlugin plugin;

    public EzFlyTimeCommand(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase(Locale.ROOT);

        switch (subCommand) {
            case "reload":
                return handleReload(sender);
            case "diagnose":
                if (!sender.hasPermission("ezflytime.diagnose")) {
                    com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.no-permission"));
                } else {
                    new Diagnostics(plugin).report(sender);
                }
                return true;
            case "preset":
                return handlePreset(sender, args);
            case "top":
                return handleTop(sender);
            case "maxsingle":
                return handleMaxSingleBypass(sender, args);
            case "info":
                return handleInfo(sender, args);
            case "help":
            default:
                sendHelp(sender);
                return true;
        }
    }

    private boolean handlePreset(CommandSender sender, String[] args) {
        if (!sender.hasPermission("ezflytime.preset")) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.no-permission"));
            return true;
        }
        if (args.length == 1 || (args.length == 2 && args[1].equalsIgnoreCase("list"))) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§ePresets: survival, skyblock, creative");
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§7Use /ezflytime preset apply <name> to back up and update config.yml.");
            return true;
        }
        if (args.length != 3 || !args[1].equalsIgnoreCase("apply")
                || !com.ezflytime.config.SetupPresets.NAMES.contains(args[2].toLowerCase(Locale.ROOT))) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§eUsage: /ezflytime preset <list|apply <survival|skyblock|creative>>");
            return true;
        }
        try {
            java.nio.file.Path backup = new com.ezflytime.config.SetupPresets(plugin)
                    .apply(args[2].toLowerCase(Locale.ROOT));
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§aConfig updated. Backup: " + backup.getFileName());
            if (com.ezflytime.util.ServerScheduler.isFolia()) {
                com.ezflytime.util.ServerScheduler.message(plugin, sender, "Restart the server to apply the preset on Folia.");
                return true;
            }
            try {
                plugin.reloadPluginConfiguration();
                com.ezflytime.util.ServerScheduler.message(plugin, sender, "§aPreset applied and configuration reloaded.");
            } catch (Exception exception) {
                com.ezflytime.util.ServerScheduler.message(plugin, sender, "§cReload failed. Check console and restore the backup if needed.");
                plugin.getLogger().log(java.util.logging.Level.SEVERE, "Preset reload failed", exception);
            }
        } catch (Exception exception) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "§cCould not apply preset. Check the console and config backup.");
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Preset application failed", exception);
        }
        return true;
    }

    private boolean handleTop(CommandSender sender) {
        if (!sender.hasPermission("ezflytime.top")) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.no-permission"));
            return true;
        }
        // Get FlyTimeManager and fetch top players
        com.ezflytime.flight.FlyTimeManager flyTimeManager = plugin.getServiceRegistry().getFlyTimeManager();
        java.util.Map<java.util.UUID, Integer> flyTimes = flyTimeManager.snapshotRemainingSeconds();
        java.util.List<java.util.Map.Entry<java.util.UUID, Integer>> sorted = new java.util.ArrayList<>(flyTimes.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        int max = Math.min(10, sorted.size());
        com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.flytime-top-header"));
        for (int i = 0; i < max; i++) {
            java.util.UUID uuid = sorted.get(i).getKey();
            int seconds = sorted.get(i).getValue();
            org.bukkit.OfflinePlayer player = org.bukkit.Bukkit.getOfflinePlayer(uuid);
            String name = player.getName() != null ? player.getName() : uuid.toString();
            String time = formatTime(seconds);
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.flytime-top-entry")
                    .replace("{rank}", String.valueOf(i + 1))
                    .replace("{name}", name)
                    .replace("{time}", time));
        }
        return true;
    }

    private String formatTime(int seconds) {
        ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
        String fmt = cm != null ? cm.getTimeFormat() : "compact";
        return TimeFormatter.format(seconds, fmt);
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("ezflytime.reload")) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.no-permission"));
            return true;
        }

        if (com.ezflytime.util.ServerScheduler.isFolia()) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, "Restart the server to reload EzFlyTime on Folia.");
            return true;
        }
        try {
            plugin.reloadPluginConfiguration();
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.config-reloaded"));
        } catch (Exception e) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.reload-error"));
            plugin.getLogger().severe("Error reloading plugin configuration: " + e.getMessage());
            e.printStackTrace();
        }

        return true;
    }

    private boolean handleMaxSingleBypass(CommandSender sender, String[] args) {
        if (!sender.hasPermission("ezflytime.maxsingle.manage")) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.no-permission"));
            return true;
        }

        if (args.length < 2) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.max-single-bypass-usage"));
            return true;
        }

        org.bukkit.entity.Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.player-not-found"));
            return true;
        }

        com.ezflytime.util.ServerScheduler.entity(plugin, target, () -> manageMaxSingle(sender, target, args));
        return true;
    }

    private void manageMaxSingle(CommandSender sender, org.bukkit.entity.Player target, String[] args) {
        com.ezflytime.flight.FlyTimeManager flyTimeManager = plugin.getServiceRegistry().getFlyTimeManager();
        if (flyTimeManager == null) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.flytime-error"));
            return;
        }

        String action = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "toggle";
        boolean enabled;
        switch (action) {
            case "on":
            case "enable":
                enabled = flyTimeManager.setMaxSingleFlightBypass(target.getUniqueId(), true);
                break;
            case "off":
            case "disable":
                enabled = flyTimeManager.setMaxSingleFlightBypass(target.getUniqueId(), false);
                break;
            case "toggle":
                enabled = flyTimeManager.toggleMaxSingleFlightBypass(target.getUniqueId());
                break;
            default:
                com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.max-single-bypass-usage"));
                return;
        }

        flyTimeManager.resumeCountdown(target);
        if (enabled) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.max-single-bypass-enabled")
                    .replace("{player}", target.getName()));
            if (!sender.equals(target)) {
                target.sendMessage(plugin.getMessage("messages.max-single-bypass-enabled-self"));
            }
        } else {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.max-single-bypass-disabled")
                    .replace("{player}", target.getName()));
            if (!sender.equals(target)) {
                target.sendMessage(plugin.getMessage("messages.max-single-bypass-disabled-self"));
            }
        }

    }

    private boolean handleInfo(CommandSender sender, String[] args) {
        if (!sender.hasPermission("ezflytime.info")) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.no-permission"));
            return true;
        }

        if (args.length < 2) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-usage"));
            return true;
        }

        org.bukkit.entity.Player target = plugin.getServer().getPlayer(args[1]);
        if (target == null) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.player-not-found")
                    .replace("{player}", args[1]));
            return true;
        }

        com.ezflytime.util.ServerScheduler.entity(plugin, target, () -> showInfo(sender, target, args));
        return true;
    }

    private void showInfo(CommandSender sender, org.bukkit.entity.Player target, String[] args) {
        com.ezflytime.flight.FlyTimeManager flyTimeManager = plugin.getServiceRegistry().getFlyTimeManager();
        if (flyTimeManager == null) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.flytime-error"));
            return;
        }

        com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-header")
                .replace("{player}", target.getName()));

        int remaining = flyTimeManager.getRemainingSeconds(target);
        if (remaining > 0) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-remaining-time")
                    .replace("{time}", formatTime(remaining)));
        } else {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-no-remaining-time"));
        }

        com.ezflytime.voucher.FlyVoucher activeVoucher = plugin.getServiceRegistry().getVoucherManager().getActiveVoucher(target.getUniqueId());
        if (activeVoucher != null) {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-active-voucher")
                    .replace("{voucher}", activeVoucher.getDisplayName()));
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-voucher-duration")
                    .replace("{duration}", formatTime(activeVoucher.getDurationSeconds())));
        } else {
            com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-no-active-voucher"));
        }

        java.util.Map<java.util.UUID, Boolean> activeStates = flyTimeManager.snapshotActiveStates();
        boolean isActive = activeStates.getOrDefault(target.getUniqueId(), false);
        com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-flying-status")
                .replace("{status}", isActive ? "Yes" : "No"));

        com.ezflytime.config.ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
        boolean unlimited = cm != null && cm.hasBypassUnlimitedFlight(target);
        if (!unlimited) {
            org.bukkit.GameMode mode = target.getGameMode();
            if (mode == org.bukkit.GameMode.CREATIVE && cm != null && cm.isCreativeModeTreatedAsUnlimited()) {
                unlimited = true;
            } else if (mode == org.bukkit.GameMode.SPECTATOR && cm != null && cm.isSpectatorModeTreatedAsUnlimited()) {
                unlimited = true;
            }
        }
        com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-unlimited-flight")
                .replace("{status}", unlimited ? "Yes" : "No"));

        boolean maxSingleBypass = flyTimeManager.hasMaxSingleFlightBypass(target);
        com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.info-maxsingle-bypass")
                .replace("{status}", maxSingleBypass ? "Yes" : "No"));

    }

    private void sendHelp(CommandSender sender) {
        com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.help-heading"));
        if (sender.hasPermission("ezflytime.top")) com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.help-top"));
        if (sender.hasPermission("ezflytime.reload")) com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.help-reload"));
        if (sender.hasPermission("ezflytime.maxsingle.manage")) com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.help-maxsingle"));
        if (sender.hasPermission("ezflytime.info")) com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.help-info"));
        if (sender.hasPermission("ezflytime.diagnose")) com.ezflytime.util.ServerScheduler.message(plugin, sender, "§e/ezflytime diagnose");
        if (sender.hasPermission("ezflytime.preset")) com.ezflytime.util.ServerScheduler.message(plugin, sender, "§e/ezflytime preset list|apply <name>");
        com.ezflytime.util.ServerScheduler.message(plugin, sender, plugin.getMessage("messages.help-help"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            String partial = args[0].toLowerCase(Locale.ROOT);
            if ("diagnose".startsWith(partial) && sender.hasPermission("ezflytime.diagnose")) completions.add("diagnose");
            if ("preset".startsWith(partial) && sender.hasPermission("ezflytime.preset")) completions.add("preset");

            if ("reload".startsWith(partial) && sender.hasPermission("ezflytime.reload")) {
                completions.add("reload");
            }
            if ("top".startsWith(partial) && sender.hasPermission("ezflytime.top")) {
                completions.add("top");
            }
            if ("maxsingle".startsWith(partial) && sender.hasPermission("ezflytime.maxsingle.manage")) {
                completions.add("maxsingle");
            }
            if ("info".startsWith(partial) && sender.hasPermission("ezflytime.info")) {
                completions.add("info");
            }
            if ("help".startsWith(partial)) {
                completions.add("help");
            }

            return completions;
        }

        if (args.length == 2) {
            if ("preset".equalsIgnoreCase(args[0]) && sender.hasPermission("ezflytime.preset")) {
                return java.util.stream.Stream.of("list", "apply").filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
            }
            if ("maxsingle".equalsIgnoreCase(args[0]) && sender.hasPermission("ezflytime.maxsingle.manage")) {
                List<String> players = new ArrayList<>();
                String partial = args[1].toLowerCase(Locale.ROOT);
                for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                    String name = player.getName();
                    if (name.toLowerCase(Locale.ROOT).startsWith(partial)) {
                        players.add(name);
                    }
                }
                Collections.sort(players);
                return players;
            }
            if ("info".equalsIgnoreCase(args[0]) && sender.hasPermission("ezflytime.info")) {
                List<String> players = new ArrayList<>();
                String partial = args[1].toLowerCase(Locale.ROOT);
                for (org.bukkit.entity.Player player : plugin.getServer().getOnlinePlayers()) {
                    String name = player.getName();
                    if (name.toLowerCase(Locale.ROOT).startsWith(partial)) {
                        players.add(name);
                    }
                }
                Collections.sort(players);
                return players;
            }
        }

        if (args.length == 3 && "preset".equalsIgnoreCase(args[0]) && "apply".equalsIgnoreCase(args[1])
                && sender.hasPermission("ezflytime.preset")) {
            return com.ezflytime.config.SetupPresets.NAMES.stream()
                    .filter(s -> s.startsWith(args[2].toLowerCase(Locale.ROOT))).sorted().toList();
        }

        if (args.length == 3 && "maxsingle".equalsIgnoreCase(args[0]) && sender.hasPermission("ezflytime.maxsingle.manage")) {
            List<String> actions = new ArrayList<>();
            String partial = args[2].toLowerCase(Locale.ROOT);
            for (String option : new String[]{"on", "off", "toggle"}) {
                if (option.startsWith(partial)) {
                    actions.add(option);
                }
            }
            return actions;
        }

        return Collections.emptyList();
    }
}
