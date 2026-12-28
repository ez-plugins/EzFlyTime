package com.ezflytime.flight.autoreward;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AutoRewardSettingsTest {

    private AutoRewardSettings settings(YamlConfiguration config) {
        EzFlyTimePlugin plugin = mock(EzFlyTimePlugin.class);
        when(plugin.getConfig()).thenReturn(config);
        return AutoRewardSettings.fromConfiguration(plugin);
    }

    @Test
    void grantsOneMinuteForTheBundledPermission() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        try (var reader = new InputStreamReader(getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            config.load(reader);
        }
        config.set("auto-flight-rewards.enabled", true);
        Player player = mock(Player.class);
        when(player.hasPermission("ezflytime.autoreward.minute")).thenReturn(true);

        assertEquals(60, settings(config).rankReward(player));
    }

    @Test
    void addsMatchingNodesAndRespectsExplicitPermissions() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("""
                auto-flight-rewards:
                  enabled: true
                  permission-nodes:
                    fly.seconds.daily: '30'
                    fly.weekly: 90
                    bonus:
                      permission: group.vip
                      seconds: 15
                """);
        AutoRewardSettings settings = settings(config);
        Player player = mock(Player.class);
        when(player.hasPermission("fly")).thenReturn(true);
        when(player.hasPermission("bonus")).thenReturn(true);
        assertEquals(0, settings.rankReward(player));

        when(player.hasPermission("fly.seconds.daily")).thenReturn(true);
        when(player.hasPermission("group.vip")).thenReturn(true);
        assertEquals(45, settings.rankReward(player));

        when(player.hasPermission("fly.weekly")).thenReturn(true);
        assertEquals(135, settings.rankReward(player));
    }
}
