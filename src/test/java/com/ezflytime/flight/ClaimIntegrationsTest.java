package com.ezflytime.flight;

import com.ezflytime.EzFlyTimePlugin;
import com.bgsoftware.superiorskyblock.api.SuperiorSkyblockAPI;
import com.bgsoftware.superiorskyblock.api.island.Island;
import me.angeschossen.lands.api.LandsIntegration;
import me.angeschossen.lands.api.land.Area;
import me.ryanhamshire.GriefPrevention.Claim;
import me.ryanhamshire.GriefPrevention.GriefPrevention;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/** Exercises the reflective adapters against minimal API-shaped test doubles. */
class ClaimIntegrationsTest {
    private final UUID id = UUID.randomUUID();
    private final Player player = mock(Player.class);
    private final Location location = mock(Location.class);
    private final ClassLoader loader = getClass().getClassLoader();

    private ClaimIntegrations integrations() {
        EzFlyTimePlugin plugin = mock(EzFlyTimePlugin.class);
        when(plugin.getConfig()).thenReturn(mock(FileConfiguration.class));
        when(player.getUniqueId()).thenReturn(id);
        return new ClaimIntegrations(plugin);
    }

    @Test
    void superiorRequiresMembershipAndFlyPrivilege() throws Exception {
        var hooks = integrations();
        SuperiorSkyblockAPI.island = null;
        assertEquals(ClaimDecision.OUTSIDE, hooks.superior(loader, player, location));
        Island island = new Island();
        SuperiorSkyblockAPI.island = island;
        island.fly = true;
        assertEquals(ClaimDecision.DENIED, hooks.superior(loader, player, location));
        island.member = true;
        island.fly = false;
        assertEquals(ClaimDecision.DENIED, hooks.superior(loader, player, location));
        island.fly = true;
        assertEquals(ClaimDecision.ALLOWED, hooks.superior(loader, player, location));
        SuperiorSkyblockAPI.island = null;
    }

    @Test
    void griefPreventionRequiresExplicitBuildTrust() throws Exception {
        var hooks = integrations();
        var provider = new GriefPrevention();
        assertEquals(ClaimDecision.OUTSIDE, hooks.griefPrevention(loader, provider, player, location));
        Claim claim = new Claim();
        provider.dataStore.claim = claim;
        assertEquals(ClaimDecision.DENIED, hooks.griefPrevention(loader, provider, player, location));
        claim.trusted = true;
        assertEquals(ClaimDecision.ALLOWED, hooks.griefPrevention(loader, provider, player, location));
    }

    @Test
    void landsRequiresTrustOrOwnershipAndFlyFlag() throws Exception {
        var hooks = integrations();
        LandsIntegration.area = null;
        assertEquals(ClaimDecision.OUTSIDE, hooks.lands(loader, player, location));
        Area area = new Area();
        LandsIntegration.area = area;
        area.fly = true;
        assertEquals(ClaimDecision.DENIED, hooks.lands(loader, player, location));
        area.owner = id;
        assertEquals(ClaimDecision.ALLOWED, hooks.lands(loader, player, location));
        area.fly = false;
        assertEquals(ClaimDecision.DENIED, hooks.lands(loader, player, location));
        area.owner = null;
        area.trusted = true;
        area.fly = true;
        assertEquals(ClaimDecision.ALLOWED, hooks.lands(loader, player, location));
        LandsIntegration.area = null;
    }
}
