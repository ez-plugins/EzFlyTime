package com.ezflytime.gui;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.entity.Player;

/**
 * Kept for the {@code /flyparticles select} command: picking and buying trails now happens in a
 * single menu, so this simply opens the {@link ParticleShopGUI}.
 */
public class ParticleSelectGUI {

    private final EzFlyTimePlugin plugin;

    public ParticleSelectGUI(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        ParticleShopGUI shop = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getParticleShopGUI() : null;
        if (shop == null) {
            player.sendMessage(plugin.getMessage("messages.shop-disabled"));
            return;
        }
        shop.open(player);
    }

    public void reload() {
        // nothing to reload
    }
}
