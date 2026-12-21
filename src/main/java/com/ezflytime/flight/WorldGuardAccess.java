package com.ezflytime.flight;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.entity.Player;
import org.bukkit.Location;

final class WorldGuardAccess {
    private static StateFlag flightFlag;

    private WorldGuardAccess() {}

    static void register() {
        var registry = WorldGuard.getInstance().getFlagRegistry();
        Flag<?> existing = registry.get("ezflytime-fly");
        if (existing instanceof StateFlag stateFlag) {
            flightFlag = stateFlag;
            return;
        }
        if (existing != null) {
            throw new IllegalStateException("ezflytime-fly is already registered with a different type");
        }
        StateFlag flag = new StateFlag("ezflytime-fly", true);
        try {
            registry.register(flag);
            flightFlag = flag;
        } catch (FlagConflictException ex) {
            throw new IllegalStateException("Unable to register ezflytime-fly", ex);
        }
    }

    static boolean allowsFlight(Player player, Location location) {
        if (flightFlag == null) return false;
        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        return query.testState(BukkitAdapter.adapt(location),
                WorldGuardPlugin.inst().wrapPlayer(player), flightFlag);
    }
}
