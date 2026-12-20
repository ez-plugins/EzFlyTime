package com.ezflytime.gui;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class ParticleSelectGUITest extends com.ezflytime.command.CommandTestBase {

    @Test
    void selectOpensTheUnifiedTrailMenu() {
        ParticleShopGUI shop = mock(ParticleShopGUI.class);
        when(serviceRegistry.getParticleShopGUI()).thenReturn(shop);
        Player player = mock(Player.class);

        new ParticleSelectGUI(plugin).open(player);

        verify(shop).open(player);
    }

    @Test
    void selectReportsWhenTheMenuIsDisabled() {
        when(serviceRegistry.getParticleShopGUI()).thenReturn(null);
        Player player = mock(Player.class);

        new ParticleSelectGUI(plugin).open(player);

        verify(player).sendMessage(contains("shop-disabled"));
    }
}
