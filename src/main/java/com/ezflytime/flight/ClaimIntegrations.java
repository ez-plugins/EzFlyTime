package com.ezflytime.flight;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Optional claim APIs are loaded through their owning plugins' class loaders. */
final class ClaimIntegrations {
    private final EzFlyTimePlugin plugin;
    private final boolean superior;
    private final boolean griefPrevention;
    private final boolean lands;
    private final boolean freeFlight;
    private final Set<String> failures = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Map<String, Object> landsApis = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Method> methods = new java.util.concurrent.ConcurrentHashMap<>();

    ClaimIntegrations(EzFlyTimePlugin plugin) {
        this.plugin = plugin;
        superior = enabled("superiorskyblock2");
        griefPrevention = enabled("griefprevention");
        lands = enabled("lands");
        freeFlight = plugin.getConfig().getBoolean("flight.restrictions.claims.free-flight", true);
    }

    private boolean enabled(String provider) {
        return plugin.getConfig().getBoolean("flight.restrictions.claims." + provider + ".enabled", false);
    }

    boolean active() {
        return superior || griefPrevention || lands;
    }

    boolean freeFlight() {
        return active() && freeFlight;
    }

    ClaimDecision check(Player player, Location location) {
        if (!active()) return ClaimDecision.OUTSIDE;
        if (location == null || location.getWorld() == null) return ClaimDecision.DENIED;
        ClaimDecision result = ClaimDecision.OUTSIDE;
        if (superior) result = ClaimDecision.combine(result, checkProvider("SuperiorSkyblock2", player, location));
        if (griefPrevention) result = ClaimDecision.combine(result, checkProvider("GriefPrevention", player, location));
        if (lands) result = ClaimDecision.combine(result, checkProvider("Lands", player, location));
        return result;
    }

    private ClaimDecision checkProvider(String name, Player player, Location location) {
        Plugin provider = plugin.getServer().getPluginManager().getPlugin(name);
        if (provider == null || !provider.isEnabled()) return ClaimDecision.OUTSIDE;
        try {
            ClassLoader loader = provider.getClass().getClassLoader();
            return switch (name) {
                case "SuperiorSkyblock2" -> superior(loader, player, location);
                case "GriefPrevention" -> griefPrevention(loader, provider, player, location);
                case "Lands" -> lands(loader, player, location);
                default -> ClaimDecision.DENIED;
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            if (failures.add(name)) plugin.getLogger().warning(name + " flight integration failed; denying claim flight: " + ex);
            return ClaimDecision.DENIED;
        }
    }

    ClaimDecision superior(ClassLoader loader, Player player, Location location) throws ReflectiveOperationException {
        String base = "com.bgsoftware.superiorskyblock.api.";
        Class<?> api = loader.loadClass(base + "SuperiorSkyblockAPI");
        Class<?> islandType = loader.loadClass(base + "island.Island");
        Class<?> playerType = loader.loadClass(base + "wrappers.SuperiorPlayer");
        Class<?> privilegeType = loader.loadClass(base + "island.IslandPrivilege");
        Object island = call(api, null, "getIslandAt", new Class<?>[]{Location.class}, location);
        if (island == null) return ClaimDecision.OUTSIDE;
        Object member = call(api, null, "getPlayer", new Class<?>[]{UUID.class}, player.getUniqueId());
        if (member == null || !(boolean) call(islandType, island, "isMember", new Class<?>[]{playerType}, member)) return ClaimDecision.DENIED;
        Object fly = call(privilegeType, null, "getByNameOrNull", new Class<?>[]{String.class}, "FLY");
        return fly != null && (boolean) call(islandType, island, "hasPermission", new Class<?>[]{playerType, privilegeType}, member, fly)
                ? ClaimDecision.ALLOWED : ClaimDecision.DENIED;
    }

    ClaimDecision griefPrevention(ClassLoader loader, Object provider, Player player, Location location) throws ReflectiveOperationException {
        String base = "me.ryanhamshire.GriefPrevention.";
        Class<?> storeType = loader.loadClass(base + "DataStore");
        Class<?> claimType = loader.loadClass(base + "Claim");
        Class<?> permissionType = loader.loadClass(base + "ClaimPermission");
        Object store = loader.loadClass(base + "GriefPrevention").getField("dataStore").get(provider);
        Object claim = call(storeType, store, "getClaimAt", new Class<?>[]{Location.class, boolean.class, claimType}, location, true, null);
        if (claim == null) return ClaimDecision.OUTSIDE;
        Object build = permissionType.getField("Build").get(null);
        return (boolean) call(claimType, claim, "hasExplicitPermission", new Class<?>[]{UUID.class, permissionType}, player.getUniqueId(), build)
                ? ClaimDecision.ALLOWED : ClaimDecision.DENIED;
    }

    ClaimDecision lands(ClassLoader loader, Player player, Location location) throws ReflectiveOperationException {
        String base = "me.angeschossen.lands.api.";
        Class<?> apiType = loader.loadClass(base + "LandsIntegration");
        Class<?> areaType = loader.loadClass(base + "land.Area");
        Class<?> flagType = loader.loadClass(base + "flags.type.RoleFlag");
        Object api = landsApis.get("Lands");
        if (api == null) {
            api = call(apiType, null, "of", new Class<?>[]{Plugin.class}, plugin);
            landsApis.put("Lands", api);
        }
        Object area = call(apiType, api, "getArea", new Class<?>[]{Location.class}, location);
        if (area == null) return ClaimDecision.OUTSIDE;
        UUID id = player.getUniqueId();
        boolean trusted = id.equals(call(areaType, area, "getOwnerUID", new Class<?>[]{}))
                || (boolean) call(areaType, area, "isTrusted", new Class<?>[]{UUID.class}, id);
        Object fly = loader.loadClass(base + "flags.type.Flags").getField("FLY").get(null);
        return trusted && (boolean) call(areaType, area, "hasRoleFlag", new Class<?>[]{UUID.class, flagType}, id, fly)
                ? ClaimDecision.ALLOWED : ClaimDecision.DENIED;
    }

    private Object call(Class<?> type, Object target, String name, Class<?>[] parameters, Object... args) throws ReflectiveOperationException {
        String key = type.getName() + "#" + name + java.util.Arrays.toString(parameters);
        Method method = methods.get(key);
        if (method == null) {
            method = type.getMethod(name, parameters);
            methods.put(key, method);
        }
        return method.invoke(target, args);
    }
}
