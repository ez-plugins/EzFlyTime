package com.ezflytime.config;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

public final class SetupPresets {
    public static final Set<String> NAMES = Set.of("survival", "skyblock", "creative");
    private final EzFlyTimePlugin plugin;

    public SetupPresets(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
    }

    /** Back up the current file before changing the bundled settings. */
    public Path apply(String name) throws IOException {
        if (!NAMES.contains(name)) throw new IllegalArgumentException("Unknown preset");
        YamlConfiguration presets;
        try (InputStream stream = plugin.getResource("presets.yml")) {
            if (stream == null) throw new IOException("Bundled presets missing");
            presets = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        ConfigurationSection section = presets.getConfigurationSection(name);
        if (section == null) throw new IOException("Preset missing");
        Path config = plugin.getDataFolder().toPath().resolve("config.yml");
        Path backup = config.resolveSibling("config-before-preset-" + UUID.randomUUID() + ".yml");
        Files.copy(config, backup);
        YamlConfiguration updated = YamlConfiguration.loadConfiguration(config.toFile());
        for (String key : section.getKeys(true)) {
            if (!section.isConfigurationSection(key)) {
                updated.set(key, section.get(key));
            }
        }
        updated.save(config.toFile());
        return backup;
    }
}
