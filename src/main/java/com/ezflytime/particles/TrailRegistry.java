package com.ezflytime.particles;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads the selectable flight trails from {@code trails.yml}.
 *
 * <p>A trail is a named bundle of particle effects (same options as the entries in
 * {@code particles.yml}) plus shop metadata: icon, description, price and permission.
 * The bundled file ships ready-made trails, so server owners never have to copy presets around.</p>
 */
public class TrailRegistry {

    /** One selectable trail. {@code price <= 0} means the trail is free. */
    public static final class Trail {
        private final String id;
        private final String name;
        private final String material;
        private final List<String> description;
        private final double price;
        private final String permission;
        private final ConfigurationSection effects;

        Trail(String id, String name, String material, List<String> description,
              double price, String permission, ConfigurationSection effects) {
            this.id = id;
            this.name = name;
            this.material = material;
            this.description = description;
            this.price = price;
            this.permission = permission;
            this.effects = effects;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getMaterial() { return material; }
        public List<String> getDescription() { return description; }
        public double getPrice() { return price; }
        public String getPermission() { return permission; }
        public boolean isFree() { return price <= 0; }
        /** Particle effects of this trail, keyed by effect name (primary, secondary, ...). */
        public ConfigurationSection getEffects() { return effects; }
    }

    private final EzFlyTimePlugin plugin;
    private final Map<String, Trail> trails = new LinkedHashMap<>();
    private String defaultTrail = "";

    public TrailRegistry(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public final void load() {
        trails.clear();
        File file = new File(plugin.getDataFolder(), "trails.yml");
        if (!file.exists()) {
            plugin.saveResource("trails.yml", false);
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        defaultTrail = cfg.getString("default-trail", "").toLowerCase(Locale.ROOT);

        ConfigurationSection section = cfg.getConfigurationSection("trails");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection t = section.getConfigurationSection(id);
            if (t == null || !t.getBoolean("enabled", true)) continue;
            ConfigurationSection effects = t.getConfigurationSection("effects");
            if (effects == null) {
                plugin.getLogger().warning("Trail '" + id + "' has no effects section and was skipped.");
                continue;
            }
            String key = id.toLowerCase(Locale.ROOT);
            trails.put(key, new Trail(
                    key,
                    t.getString("name", capitalize(id)),
                    t.getString("material", "PAPER"),
                    t.getStringList("description"),
                    t.getDouble("price", 0.0),
                    t.getString("permission", "ezflytime.particles." + key),
                    effects));
        }
        if (!defaultTrail.isEmpty() && !trails.containsKey(defaultTrail)) {
            plugin.getLogger().warning("trails.yml: default-trail '" + defaultTrail + "' does not exist.");
            defaultTrail = "";
        }
    }

    public List<Trail> all() {
        return Collections.unmodifiableList(new ArrayList<>(trails.values()));
    }

    public Trail get(String id) {
        return id == null ? null : trails.get(id.toLowerCase(Locale.ROOT));
    }

    /** The trail shown to players who have not picked one, or {@code null} to use the legacy particles.yml. */
    public Trail getDefault() {
        return defaultTrail.isEmpty() ? null : trails.get(defaultTrail);
    }

    public boolean isEmpty() { return trails.isEmpty(); }

    /** A player may use a trail when it is free, they bought it, or they hold its permission. */
    public static boolean canUse(org.bukkit.entity.Player player, Trail trail, UnlockedParticlesManager unlocked) {
        if (trail.isFree() || player.hasPermission(trail.getPermission())) return true;
        return unlocked != null && unlocked.isUnlocked(player.getUniqueId(), trail.getId());
    }

    /** The trail this player currently sees: their selection if still usable, else the server default. */
    public Trail resolveActive(org.bukkit.entity.Player player, UnlockedParticlesManager unlocked) {
        if (unlocked != null) {
            Trail picked = get(unlocked.getSelected(player.getUniqueId()));
            if (picked != null && canUse(player, picked, unlocked)) return picked;
        }
        return getDefault();
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
