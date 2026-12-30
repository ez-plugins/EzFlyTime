package com.ezflytime.api;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.api.event.FlyTimeChangeEvent;
import com.ezflytime.flight.FlyTimeManager;
import com.ezflytime.storage.FlyTimeStorage;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;

import java.util.Collections;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class FlyTimeEventsTest {

    private FlyTimeManager manager;
    private Player player;
    private Consumer<Event> listener = event -> { };

    @BeforeEach
    void setUp() {
        EzFlyTimePlugin plugin = mock(EzFlyTimePlugin.class, Answers.RETURNS_DEEP_STUBS);
        when(plugin.getConfig()).thenReturn(new YamlConfiguration());
        when(plugin.getMessage(anyString())).thenAnswer(inv -> inv.getArgument(0));
        PluginManager pluginManager = mock(PluginManager.class);
        when(plugin.getServer().getPluginManager()).thenReturn(pluginManager);
        doAnswer(inv -> {
            listener.accept(inv.getArgument(0));
            return null;
        }).when(pluginManager).callEvent(any(Event.class));

        FlyTimeStorage storage = mock(FlyTimeStorage.class);
        when(storage.loadFlyTimes()).thenReturn(Collections.emptyMap());
        manager = new FlyTimeManager(plugin, storage);

        player = mock(Player.class, Answers.RETURNS_DEEP_STUBS);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    }

    @Test
    void cancelledGrantAddsNothing() {
        listener = event -> ((FlyTimeChangeEvent) event).setCancelled(true);

        assertEquals(FlyTimeManager.CANCELLED, manager.addTime(player, 60, false, FlyTimeCause.API));
        assertEquals(0, manager.getRemainingSeconds(player));
        verify(player, never()).setAllowFlight(true);
    }

    @Test
    void listenerCanChangeTheGrantedAmount() {
        listener = event -> {
            if (event instanceof FlyTimeChangeEvent change) change.setNewSeconds(change.getNewSeconds() * 2);
        };

        assertEquals(120, manager.addTime(player, 60, false, FlyTimeCause.AUTO_REWARD));
        assertEquals(120, manager.getRemainingSeconds(player));
    }

    @Test
    void cancelledSetKeepsThePreviousBalance() {
        manager.addTime(player, 60, false, FlyTimeCause.API);
        listener = event -> ((FlyTimeChangeEvent) event).setCancelled(true);

        assertFalse(manager.setTime(player, 0, false, FlyTimeCause.ADMIN_COMMAND));
        assertEquals(60, manager.getRemainingSeconds(player));
    }

    @Test
    void changeEventReportsOldNewAndCause() {
        manager.addTime(player, 60, false, FlyTimeCause.API);
        FlyTimeChangeEvent[] seen = new FlyTimeChangeEvent[1];
        listener = event -> seen[0] = (FlyTimeChangeEvent) event;

        manager.addTime(player, 30, false, FlyTimeCause.VOUCHER);

        assertEquals(60, seen[0].getOldSeconds());
        assertEquals(90, seen[0].getNewSeconds());
        assertEquals(FlyTimeCause.VOUCHER, seen[0].getCause());
    }
}
