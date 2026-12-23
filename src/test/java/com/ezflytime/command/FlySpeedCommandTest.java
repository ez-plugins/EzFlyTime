package com.ezflytime.command;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class FlySpeedCommandTest {
    @Test
    void usesHighestGrantedLevelWithDefaultTwo() {
        Player player = mock(Player.class);
        assertEquals(2, FlySpeedCommand.maximumLevel(player));
        when(player.hasPermission("ezflytime.speed.4")).thenReturn(true);
        when(player.hasPermission("ezflytime.speed.8")).thenReturn(true);
        assertEquals(8, FlySpeedCommand.maximumLevel(player));
    }
}
