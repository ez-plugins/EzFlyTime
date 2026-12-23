package com.ezflytime.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class SetupPresetsTest {
    @Test
    void bundledPresetsContainOnlySettingsAndPreserveNestedConfiguration() throws Exception {
        try (var stream = getClass().getResourceAsStream("/presets.yml")) {
            assertNotNull(stream);
            var presets = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            for (String name : SetupPresets.NAMES) {
                ConfigurationSection section = presets.getConfigurationSection(name);
                assertNotNull(section);
                assertNotNull(section.get("flight.airborne-only-consumption"));
                assertFalse(section.contains("storage"));
                assertFalse(section.contains("vouchers"));
            }
            assertTrue(presets.getBoolean("skyblock.flight.restrictions.claims.superiorskyblock2.enabled"));
        }
    }
}
