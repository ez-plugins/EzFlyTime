package com.ezflytime.voucher;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.api.FlyTimeCause;
import com.ezflytime.api.event.VoucherRedeemEvent;
import com.ezflytime.flight.FlyTimeManager;
import com.ezflytime.storage.SharedVoucherStorage;
import com.ezflytime.storage.VoucherStorage;
import com.ezflytime.util.Hand;
import com.ezflytime.util.InteractionHandResolver;
import com.ezflytime.util.MaterialResolver;
import com.ezflytime.util.PlayerInventoryAccessor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import com.ezflytime.util.OnlinePlayers;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayDeque;
import java.util.Queue;
import com.ezflytime.util.MoneyFormatter;

public class VoucherManager implements Listener {

    private final EzFlyTimePlugin plugin;
    private final Map<String, FlyVoucher> vouchers = new java.util.concurrent.ConcurrentHashMap<>();
    private boolean dupeDetectionEnabled;
    private static final long RECENT_USE_WINDOW_MS = 150L;

    private final Set<String> consumedVoucherIds = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final VoucherStorage storage;
    private final Map<UUID, LastVoucherUse> recentMainHandUses = new java.util.concurrent.ConcurrentHashMap<>();
    private static final String DUPLICATE_ALERT_PERMISSION = "ezflytime.notify";
    private final Queue<String> pendingDuplicateAlerts = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final Map<UUID, FlyVoucher> activeVouchers = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Long> playerRedemptionCooldowns = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long REDEMPTION_COOLDOWN_MS = 1000L; // 1 second cooldown between redemptions

    public VoucherManager(EzFlyTimePlugin plugin, VoucherStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        consumedVoucherIds.addAll(storage.loadConsumedVoucherIds());
        reload();
    }

    public void reload() {
        vouchers.clear();
        activeVouchers.clear();
        dupeDetectionEnabled = plugin.getConfig().getBoolean("detect-voucher-dupes", true);
        boolean hideNbt = plugin.getConfig().getBoolean("hide-voucher-nbt", true);
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("vouchers");
        if (section == null) {
            plugin.getLogger().warning("No vouchers defined in config.yml");
            return;
        }

        for (String id : section.getKeys(false)) {
            ConfigurationSection voucherSection = section.getConfigurationSection(id);
            if (voucherSection == null) {
                continue;
            }

            Material material = MaterialResolver.resolve(voucherSection.getString("material", "PAPER"), Material.PAPER);
            if (material == null) {
                plugin.getLogger().warning("Invalid material for voucher " + id + ". Defaulting to PAPER.");
                material = Material.PAPER;
            }
            if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
                ((EzFlyTimePlugin) plugin).debug("Loaded voucher " + id + " with material: " + material.name());
            }

            String name = voucherSection.getString("name", "Fly Voucher");
            int duration = voucherSection.getInt("duration-seconds", 300);
            java.util.List<String> lore = voucherSection.getStringList("lore");

            double price = -1;
            if (voucherSection.contains("price")) {
                Object priceObj = voucherSection.get("price");
                if (priceObj instanceof Number) {
                    price = ((Number) priceObj).doubleValue();
                } else if (priceObj instanceof String) {
                    try {
                        price = MoneyFormatter.parse((String) priceObj);
                    } catch (NumberFormatException ex) {
                        // Fallback: try to read as double (old behavior) or mark as unavailable
                        try {
                            price = voucherSection.getDouble("price");
                        } catch (Exception ignored) {
                            price = -1;
                        }
                    }
                } else {
                    try { price = voucherSection.getDouble("price"); } catch (Exception ignored) { price = -1; }
                }
            }
            List<String> onBuyCommands = voucherSection.getStringList("on-buy-commands");
            List<String> onUseCommands = voucherSection.getStringList("on-use-commands");
            FlyVoucher voucher = new FlyVoucher(plugin, id, material, name, lore, duration, price, onBuyCommands, onUseCommands, hideNbt);
            vouchers.put(id.toLowerCase(), voucher);
        }
    }

    public FlyVoucher getVoucher(String id) {
        if (id == null) {
            return null;
        }
        return vouchers.get(id.toLowerCase());
    }

    public Set<String> getVoucherIds() {
        return Collections.unmodifiableSet(vouchers.keySet());
    }

    public void recordVoucherRedemption(UUID uuid, FlyVoucher voucher) {
        if (uuid == null || voucher == null) {
            return;
        }
        activeVouchers.put(uuid, voucher);
    }

    public FlyVoucher getActiveVoucher(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        return activeVouchers.get(uuid);
    }

    public void clearActiveVoucher(UUID uuid) {
        if (uuid == null) {
            return;
        }
        activeVouchers.remove(uuid);
    }

    @EventHandler
    public void onVoucherUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
            ((EzFlyTimePlugin) plugin).debug("PlayerInteractEvent: " + action + " by " + event.getPlayer().getName());
        }
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
            ((EzFlyTimePlugin) plugin).debug("Right-click item: " + (item != null ? item.getType() + " x" + item.getAmount() : "null"));
        }
        if (item == null) {
            return;
        }

        FlyVoucher voucher = getVoucherFromItem(item);
        if (voucher == null) {
            if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
                ((EzFlyTimePlugin) plugin).debug("No voucher found for item");
            }
            return;
        }

        if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
            ((EzFlyTimePlugin) plugin).debug("Found voucher: " + voucher.getId());
        }

        Player player = event.getPlayer();

        // Check redemption cooldown to prevent rapid successive redemptions
        UUID playerUUID = player.getUniqueId();
        Long lastRedemption = playerRedemptionCooldowns.get(playerUUID);
        long now = System.currentTimeMillis();
        if (lastRedemption != null && (now - lastRedemption) < REDEMPTION_COOLDOWN_MS) {
            if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
                ((EzFlyTimePlugin) plugin).debug("Redemption cooldown active for player " + player.getName());
            }
            event.setCancelled(true);
            return;
        }

        String uniqueId = voucher.extractUniqueId(item);
        Hand hand = InteractionHandResolver.resolve(event);
        if (shouldIgnoreOffHand(player, hand)) {
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);

        // With shared storage, claiming also catches a voucher already used on another server.
        SharedVoucherStorage shared = storage instanceof SharedVoucherStorage s ? s : null;
        boolean useClaim = shared != null && dupeDetectionEnabled && uniqueId != null;
        if (dupeDetectionEnabled && uniqueId != null
                && (!consumedVoucherIds.add(uniqueId) || (useClaim && !shared.claim(uniqueId)))) {
            player.sendMessage(plugin.getMessage("messages.voucher-duplicate")
                    .replace("{voucher}", voucher.getDisplayName()));
            notifyAdminsOfDuplicate(player, voucher);
            return;
        }
        VoucherRedeemEvent redeem = new VoucherRedeemEvent(player, voucher.getId(), voucher.getDurationSeconds());
        plugin.getServer().getPluginManager().callEvent(redeem);
        int added = redeem.isCancelled()
                ? FlyTimeManager.CANCELLED
                : plugin.getServiceRegistry().getFlyTimeManager()
                        .addTime(player, redeem.getDurationSeconds(), false, FlyTimeCause.VOUCHER);
        if (added == FlyTimeManager.CANCELLED) {
            // Blocked by another plugin: the voucher stays unused.
            if (uniqueId != null) {
                consumedVoucherIds.remove(uniqueId);
            }
            if (useClaim) {
                shared.release(uniqueId);
            }
            recordRecentUse(player, hand);
            playerRedemptionCooldowns.put(playerUUID, now);
            return;
        }
        int granted = added > 0 ? added : redeem.getDurationSeconds();
        consumeItem(player, hand);
        recordVoucherRedemption(player.getUniqueId(), voucher);
        if (uniqueId != null) {
            consumedVoucherIds.add(uniqueId);
            saveData();
        }
        recordRecentUse(player, hand);
        playerRedemptionCooldowns.put(playerUUID, now);
        player.sendMessage(plugin.getMessage("messages.voucher-redeemed")
                .replace("{voucher}", voucher.getDisplayName())
                .replace("{minutes}", String.valueOf(granted / 60))
                .replace("{seconds}", String.valueOf(granted)));
        executeVoucherCommands(player, voucher.getOnUseCommands(), voucher, 1);
    }

    private void executeVoucherCommands(Player player, List<String> commands, FlyVoucher voucher, int amount) {
        if (commands == null || commands.isEmpty()) return;
        org.bukkit.command.CommandSender console = plugin.getServer().getConsoleSender();
        for (String raw : commands) {
            String cmd = applyVoucherPlaceholders(raw, player, voucher, amount);
            String lower = cmd.toLowerCase(java.util.Locale.ROOT);
            if (lower.startsWith("player:")) {
                plugin.getServer().dispatchCommand(player, cmd.substring(7).trim());
            } else if (lower.startsWith("console:")) {
                com.ezflytime.util.ServerScheduler.consoleCommand(plugin, console, cmd.substring(8).trim());
            } else {
                com.ezflytime.util.ServerScheduler.consoleCommand(plugin, console, cmd);
            }
        }
    }

    private String applyVoucherPlaceholders(String cmd, Player player, FlyVoucher voucher, int amount) {
        return cmd
                .replace("{player}", player.getName())
                .replace("{voucher}", voucher.getId())
                .replace("{voucher_name}", org.bukkit.ChatColor.stripColor(voucher.getDisplayName()))
                .replace("{duration_seconds}", String.valueOf(voucher.getDurationSeconds()))
                .replace("{amount}", String.valueOf(amount));
    }

    private void consumeItem(Player player, Hand hand) {
        ItemStack stack = PlayerInventoryAccessor.getItem(player, hand);
        decrementItem(stack, () -> PlayerInventoryAccessor.clearItem(player, hand));
    }

    private void decrementItem(ItemStack stack, Runnable emptyAction) {
        if (stack == null) {
            return;
        }
        int amount = stack.getAmount();
        if (amount <= 1) {
            emptyAction.run();
        } else {
            stack.setAmount(amount - 1);
        }
    }

    private FlyVoucher getVoucherFromItem(ItemStack item) {
        if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
            ((EzFlyTimePlugin) plugin).debug("Checking item for voucher: " + item.getType());
        }
        if (item == null) {
            return null;
        }
        ItemStack localItem = item;
        org.bukkit.inventory.meta.ItemMeta meta = null;
        try { meta = localItem.getItemMeta(); } catch (Throwable ignored) {}

        if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
            if (meta != null) {
                String name = meta.hasDisplayName() ? meta.getDisplayName() : "<no-name>";
                String lore = meta.hasLore() ? meta.getLore().toString() : "<no-lore>";
                ((EzFlyTimePlugin) plugin).debug("Item meta: name='" + name + "', lore=" + lore);
            } else {
                ((EzFlyTimePlugin) plugin).debug("Item has no ItemMeta");
            }
        }
        if (meta == null) {
            return null;
        }
        for (FlyVoucher voucher : vouchers.values()) {
            if (voucher.matches(item, dupeDetectionEnabled)) {
                if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
                    ((EzFlyTimePlugin) plugin).debug("Item matches voucher: " + voucher.getId());
                }
                return voucher;
            }
        }
        if (((EzFlyTimePlugin) plugin).isDebugEnabled()) {
            ((EzFlyTimePlugin) plugin).debug("Item does not match any voucher");
        }
        return null;
    }

    @EventHandler
    public void onAdminJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission(DUPLICATE_ALERT_PERMISSION)) {
            return;
        }
        if (pendingDuplicateAlerts.isEmpty()) {
            return;
        }
        String alert;
        while ((alert = pendingDuplicateAlerts.poll()) != null) {
            player.sendMessage(alert);
        }
    }

    public synchronized void saveData() {
        storage.saveConsumedVoucherIds(new java.util.HashSet<>(consumedVoucherIds));
    }

    public boolean isVoucherIdConsumed(String uniqueId) {
        return uniqueId != null && consumedVoucherIds.contains(uniqueId);
    }

    private void recordRecentUse(Player player, Hand hand) {
        if (hand == Hand.MAIN_HAND) {
            recentMainHandUses.put(player.getUniqueId(), new LastVoucherUse(System.currentTimeMillis()));
        } else {
            recentMainHandUses.remove(player.getUniqueId());
        }
    }

    private boolean shouldIgnoreOffHand(Player player, Hand hand) {
        if (hand != Hand.OFF_HAND) {
            return false;
        }
        LastVoucherUse lastUse = recentMainHandUses.get(player.getUniqueId());
        if (lastUse == null) {
            return false;
        }

        long now = System.currentTimeMillis();
        if (now - lastUse.getTimestamp() > RECENT_USE_WINDOW_MS) {
            recentMainHandUses.remove(player.getUniqueId());
            return false;
        }

        recentMainHandUses.remove(player.getUniqueId());
        return true;
    }

    private void notifyAdminsOfDuplicate(Player player, FlyVoucher voucher) {
        String alertMessage = plugin.getMessage("messages.voucher-duplicate-alert")
                .replace("{player}", player.getName())
                .replace("{voucher}", voucher.getDisplayName());

        boolean delivered = false;
        for (Player onlinePlayer : OnlinePlayers.getOnlinePlayers()) {
            if (onlinePlayer.hasPermission(DUPLICATE_ALERT_PERMISSION)) {
                com.ezflytime.util.ServerScheduler.message(plugin, onlinePlayer, alertMessage);
                delivered = true;
            }
        }

        if (!delivered) {
            pendingDuplicateAlerts.add(alertMessage);
        }
    }

    private static class LastVoucherUse {
        private final long timestamp;

        private LastVoucherUse(long timestamp) {
            this.timestamp = timestamp;
        }

        private long getTimestamp() {
            return timestamp;
        }
    }
}
