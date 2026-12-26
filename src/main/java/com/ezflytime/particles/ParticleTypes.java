package com.ezflytime.particles;

import org.bukkit.Particle;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Looks particles up by name. Minecraft 1.20.5 renamed many particles, so both the old and the new
 * name are accepted on every server version.
 */
public final class ParticleTypes {

    private static final Map<String, String> ALIASES = new HashMap<>();

    static {
        alias("REDSTONE", "DUST");
        alias("SMOKE_NORMAL", "SMOKE");
        alias("SMOKE_LARGE", "LARGE_SMOKE");
        alias("VILLAGER_HAPPY", "HAPPY_VILLAGER");
        alias("ENCHANTMENT_TABLE", "ENCHANT");
        alias("FIREWORKS_SPARK", "FIREWORK");
        alias("EXPLOSION_LARGE", "EXPLOSION");
        alias("CRIT_MAGIC", "ENCHANTED_HIT");
        alias("DRIP_LAVA", "DRIPPING_LAVA");
        alias("DRIP_WATER", "DRIPPING_WATER");
        alias("SPELL_WITCH", "WITCH");
        alias("TOTEM", "TOTEM_OF_UNDYING");
        alias("SNOWBALL", "ITEM_SNOWBALL");
    }

    private ParticleTypes() {}

    private static void alias(String legacy, String modern) {
        ALIASES.put(legacy, modern);
        ALIASES.put(modern, legacy);
    }

    /** The particle with this name (or its renamed twin), or {@code null} when the server has neither. */
    public static Particle resolve(String name) {
        if (name == null || name.trim().isEmpty()) return null;
        String key = name.trim().toUpperCase(Locale.ROOT);
        Particle particle = find(key);
        if (particle != null) return particle;
        String alias = ALIASES.get(key);
        return alias == null ? null : find(alias);
    }

    /** Whether this plugin can supply the extra data the particle needs (none, or a dust colour). */
    public static boolean isSupported(Particle particle) {
        Class<?> data = particle.getDataType();
        return data == Void.class || data == Particle.DustOptions.class;
    }

    private static Particle find(String name) {
        try {
            return Particle.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
