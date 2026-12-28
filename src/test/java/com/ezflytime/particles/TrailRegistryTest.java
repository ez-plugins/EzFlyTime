package com.ezflytime.particles;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TrailRegistryTest extends com.ezflytime.command.CommandTestBase {

    private TrailRegistry load() {
        File dataFolder = new File("target/classes");
        dataFolder.mkdirs();
        when(plugin.getDataFolder()).thenReturn(dataFolder);
        return new TrailRegistry(plugin);
    }

    @Test
    void bundledTrailsAreAvailableWithoutCopyingAnything() {
        TrailRegistry registry = load();

        assertEquals("basic,sparkle,rainbow,inferno,angel,void,vip,seraph,phoenix,galaxy,prism,sakura,frostbite,storm,monarch,quantum,cyclone",
                registry.all().stream().map(TrailRegistry.Trail::getId).collect(Collectors.joining(",")));
        assertNotNull(registry.get("rainbow").getEffects().getConfigurationSection("red"));
    }

    @Test
    void defaultTrailIsFreeAndUsedWhenNothingIsSelected() {
        TrailRegistry registry = load();
        Player player = mock(Player.class);
        UnlockedParticlesManager unlocked = mock(UnlockedParticlesManager.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());

        assertTrue(registry.getDefault().isFree());
        assertEquals("basic", registry.resolveActive(player, unlocked).getId());
    }

    @Test
    void selectedTrailIsOnlyUsedWhenThePlayerOwnsIt() {
        TrailRegistry registry = load();
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        UnlockedParticlesManager unlocked = mock(UnlockedParticlesManager.class);
        when(unlocked.getSelected(uuid)).thenReturn("inferno");

        // not bought, no permission: falls back to the default trail
        assertEquals("basic", registry.resolveActive(player, unlocked).getId());

        when(unlocked.isUnlocked(uuid, "inferno")).thenReturn(true);
        assertEquals("inferno", registry.resolveActive(player, unlocked).getId());
    }

    @Test
    void permissionGrantsATrailWithoutBuyingIt() {
        TrailRegistry registry = load();
        Player player = mock(Player.class);
        when(player.hasPermission("ezflytime.particles.void")).thenReturn(true);

        assertTrue(TrailRegistry.canUse(player, registry.get("void"), mock(UnlockedParticlesManager.class)));
        assertFalse(TrailRegistry.canUse(player, registry.get("vip"), mock(UnlockedParticlesManager.class)));
    }
}
