package com.ezflytime.gui;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.particles.TrailRegistry;
import com.ezflytime.particles.TrailRegistry.Trail;
import com.ezflytime.particles.UnlockedParticlesManager;
import com.ezflytime.util.MaterialResolver;
import com.ezflytime.util.MoneySettings;
import com.ezflytime.economy.EconomyAccess;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The flight trail menu: lists every trail from {@code trails.yml}, lets players buy the ones
 * they like and equip or unequip them with a single click. Layout and texts come from
 * {@code particle-shop-gui.yml}.
 */
public class ParticleShopGUI implements Listener {

    private static final int COLUMNS = 7;           // trails per row (inner area of the menu)
    private static final int MAX_CONTENT_ROWS = 4;  // plus one border row top and bottom

    private final EzFlyTimePlugin plugin;
    private FileConfiguration cfg = new YamlConfiguration();

    /** Marks our inventories and remembers which slot holds which trail, per open menu. */
    private static final class MenuHolder implements InventoryHolder {
        final Map<Integer, String> trailSlots = new HashMap<>();
        int removeSlot = -1;
        int closeSlot = -1;
        Inventory inventory;

        @Override
        public Inventory getInventory() { return inventory; }
    }

    public ParticleShopGUI(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        loadConfiguration();
    }

    private void loadConfiguration() {
        File file = new File(plugin.getDataFolder(), "particle-shop-gui.yml");
        if (!file.exists()) {
            plugin.saveResource("particle-shop-gui.yml", false);
        }
        cfg = YamlConfiguration.loadConfiguration(file);
    }

    public void reload() {
        loadConfiguration();
    }

    // ------------------------------------------------------------------ opening

    public void open(Player player) {
        if (!player.hasPermission(plugin.getConfig().getString("permissions.particles-shop", "ezflytime.buy"))) {
            player.sendMessage(plugin.getMessage("messages.buy-no-permission"));
            return;
        }
        TrailRegistry registry = registry();
        if (registry == null || registry.isEmpty()) {
            player.sendMessage(plugin.getMessage("messages.particles-none"));
            return;
        }

        List<Trail> trails = registry.all();
        int contentRows = Math.min(MAX_CONTENT_ROWS, (trails.size() + COLUMNS - 1) / COLUMNS);
        int rows = contentRows + 2;

        MenuHolder holder = new MenuHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, color(cfg.getString("title", "&6&lFlight Trails")));
        holder.inventory = inv;

        String filler = cfg.getString("filler", "BLACK_STAINED_GLASS_PANE");
        if (filler != null && !filler.isEmpty()) {
            ItemStack pane = new ItemStack(MaterialResolver.resolve(filler, Material.PAPER));
            ItemMeta meta = pane.getItemMeta();
            if (meta != null) { meta.setDisplayName(" "); pane.setItemMeta(meta); }
            for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
        }

        UnlockedParticlesManager um = unlocked();
        String selected = um != null ? um.getSelected(player.getUniqueId()) : null;
        EconomyAccess econ = economy();

        int index = 0;
        for (Trail trail : trails) {
            if (index >= contentRows * COLUMNS) break;
            int slot = 9 * (1 + index / COLUMNS) + 1 + index % COLUMNS;
            boolean usable = TrailRegistry.canUse(player, trail, um);
            boolean equipped = usable && trail.getId().equals(selected) || (selected == null && usable
                    && registry.getDefault() != null && registry.getDefault().getId().equals(trail.getId()));
            inv.setItem(slot, trailItem(player, trail, usable, equipped, econ));
            holder.trailSlots.put(slot, trail.getId());
            index++;
        }

        int bottom = (rows - 1) * 9;
        if (cfg.getBoolean("buttons.balance.enabled", true) && econ != null) {
            inv.setItem(bottom + 2, button("buttons.balance", Material.GOLD_INGOT,
                    Map.of("{balance}", formatPrice(econ.getBalance(player), econ))));
        }
        holder.removeSlot = bottom + 4;
        inv.setItem(holder.removeSlot, button("buttons.remove", Material.BARRIER, Map.of()));
        holder.closeSlot = bottom + 6;
        inv.setItem(holder.closeSlot, button("buttons.close", Material.ARROW, Map.of()));

        player.openInventory(inv);
        play(player, "sounds.open");
    }

    private ItemStack trailItem(Player player, Trail trail, boolean usable, boolean equipped, EconomyAccess econ) {
        ItemStack item = new ItemStack(MaterialResolver.resolve(trail.getMaterial(), Material.PAPER));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(color(trail.getName()));
        List<String> lore = new ArrayList<>();
        for (String line : trail.getDescription()) lore.add(color(line));
        lore.add("");

        if (trail.isFree()) {
            lore.add(text("lore.free", "&7Price: &aFree"));
        } else if (!usable) {
            lore.add(text("lore.price", "&7Price: &e{price}").replace("{price}", formatPrice(trail.getPrice(), econ)));
        }

        if (equipped) {
            lore.add(text("lore.status-equipped", "&a&lEquipped"));
            lore.add(text("lore.click-unequip", "&eClick to unequip"));
        } else if (usable) {
            lore.add(text("lore.status-owned", "&aUnlocked"));
            lore.add(text("lore.click-equip", "&eClick to equip"));
        } else {
            lore.add(text("lore.status-locked", "&cLocked"));
            if (econ == null) {
                lore.add(text("lore.no-economy", "&cNo economy plugin found"));
            } else if (econ.getBalance(player) < trail.getPrice()) {
                lore.add(text("lore.cannot-afford", "&cYou need {missing} more")
                        .replace("{missing}", formatPrice(trail.getPrice() - econ.getBalance(player), econ)));
            } else {
                lore.add(text("lore.click-buy", "&eClick to buy and equip"));
            }
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        if (equipped) glow(item);
        return item;
    }

    private ItemStack button(String path, Material fallback, Map<String, String> replacements) {
        ItemStack item = new ItemStack(MaterialResolver.resolve(cfg.getString(path + ".material", fallback.name()), fallback));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(color(cfg.getString(path + ".name", "")));
        List<String> lore = new ArrayList<>();
        for (String line : cfg.getStringList(path + ".lore")) {
            String out = line;
            for (Map.Entry<String, String> r : replacements.entrySet()) out = out.replace(r.getKey(), r.getValue());
            lore.add(color(out));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    // ------------------------------------------------------------------ clicking

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;

        Player player = (Player) event.getWhoClicked();
        MenuHolder holder = (MenuHolder) event.getView().getTopInventory().getHolder();
        int slot = event.getRawSlot();

        if (slot == holder.closeSlot) {
            player.closeInventory();
            return;
        }
        UnlockedParticlesManager um = unlocked();
        if (slot == holder.removeSlot) {
            if (um != null) { um.clearSelection(player.getUniqueId()); um.saveData(); }
            play(player, "sounds.equip");
            reopen(player);
            return;
        }

        TrailRegistry registry = registry();
        Trail trail = registry != null ? registry.get(holder.trailSlots.get(slot)) : null;
        if (trail == null || um == null) return;

        String displayName = ChatColor.stripColor(color(trail.getName()));
        if (TrailRegistry.canUse(player, trail, um)) {
            toggle(player, um, registry, trail, displayName);
            return;
        }
        purchase(player, um, trail, displayName);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) event.setCancelled(true);
    }

    private void toggle(Player player, UnlockedParticlesManager um, TrailRegistry registry, Trail trail, String displayName) {
        String selected = um.getSelected(player.getUniqueId());
        boolean currentlyEquipped = trail.getId().equals(selected)
                || (selected == null && registry.getDefault() != null && registry.getDefault().getId().equals(trail.getId()));
        if (currentlyEquipped) {
            um.clearSelection(player.getUniqueId());
            um.saveData();
            player.sendMessage(plugin.getMessage("messages.particle-unequipped").replace("{particle}", displayName));
        } else {
            um.select(player.getUniqueId(), trail.getId());
            um.saveData();
            player.sendMessage(plugin.getMessage("messages.particle-equipped").replace("{particle}", displayName));
        }
        play(player, "sounds.equip");
        reopen(player);
    }

    private void purchase(Player player, UnlockedParticlesManager um, Trail trail, String displayName) {
        EconomyAccess econ = economy();
        if (econ == null) {
            player.sendMessage(plugin.getMessage("messages.buy-economy-unavailable"));
            play(player, "sounds.fail");
            return;
        }
        double price = trail.getPrice();
        double balance = econ.getBalance(player);
        if (balance < price) {
            player.sendMessage(text("lore.cannot-afford", "&cYou need {missing} more")
                    .replace("{missing}", formatPrice(price - balance, econ)));
            play(player, "sounds.fail");
            return;
        }
        if (!econ.withdrawPlayer(player, price)) {
            player.sendMessage(plugin.getMessage("messages.buy-economy-unavailable"));
            play(player, "sounds.fail");
            return;
        }
        um.unlock(player.getUniqueId(), trail.getId());
        um.select(player.getUniqueId(), trail.getId());
        um.saveData();
        player.sendMessage(plugin.getMessage("messages.particle-unlocked").replace("{particle}", displayName));
        play(player, "sounds.success");
        reopen(player);
    }

    private void reopen(Player player) {
        com.ezflytime.util.ServerScheduler.delayedEntity(plugin, player, () -> open(player));
    }

    // ------------------------------------------------------------------ helpers

    private TrailRegistry registry() {
        return plugin.getServiceRegistry() != null && plugin.getServiceRegistry().getParticlesManager() != null
                ? plugin.getServiceRegistry().getParticlesManager().getTrails() : null;
    }

    private UnlockedParticlesManager unlocked() {
        return plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getUnlockedParticlesManager() : null;
    }

    private EconomyAccess economy() {
        return plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getEconomy() : null;
    }

    private String formatPrice(double amount, EconomyAccess econ) {
        return MoneySettings.from(plugin.getConfig()).formatShop(amount, econ);
    }

    private String text(String path, String def) {
        return color(cfg.getString(path, def));
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s);
    }

    private void play(Player player, String path) {
        String name = cfg.getString(path, "");
        if (name == null || name.isEmpty()) return;
        try {
            player.playSound(player.getLocation(), Sound.valueOf(name.toUpperCase(java.util.Locale.ROOT)), 1.0f, 1.0f);
        } catch (IllegalArgumentException ignored) {
            // unknown sound name in the config: stay silent
        }
    }

    /** Enchantment glint without an enchantment; only available on newer servers. */
    private void glow(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        try {
            meta.getClass().getMethod("setEnchantmentGlintOverride", Boolean.class).invoke(meta, Boolean.TRUE);
            item.setItemMeta(meta);
        } catch (ReflectiveOperationException ignored) {
            // older server: the "Equipped" line is enough
        }
    }
}
