package com.ezflytime.config;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class CustomTranslationsTest {
    @TempDir Path directory;

    private ConfigManager load(String language) throws Exception {
        Path messages = Files.createDirectories(directory.resolve("messages"));
        Files.writeString(messages.resolve("messages_en.yml"),
                "messages:\n  prefix: ''\n  example: English fallback\n");
        Files.writeString(messages.resolve("messages_custom.yml"),
                "messages:\n  prefix: ''\n  flight-enabled: Custom flight\n");
        EzFlyTimePlugin plugin = mock(EzFlyTimePlugin.class);
        YamlConfiguration config = new YamlConfiguration();
        config.set("language", language);
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getDataFolder()).thenReturn(directory.toFile());
        ConfigManager manager = new ConfigManager(plugin);
        var method = ConfigManager.class.getDeclaredMethod("loadMessageConfiguration");
        method.setAccessible(true);
        method.invoke(manager);
        return manager;
    }

    @Test void customCodeAndExplicitPathWork() throws Exception {
        for (String language : new String[]{"custom", "messages/messages_custom.yml", "messages_custom.yml"}) {
            ConfigManager manager = load(language);
            assertEquals("Custom flight", manager.getMessage("messages.flight-enabled"));
            assertEquals("English fallback", manager.getMessage("messages.example"));
        }
    }

    @Test void missingLanguageFallsBackToEnglish() throws Exception {
        assertEquals("English fallback", load("missing").getMessage("messages.example"));
    }
}
