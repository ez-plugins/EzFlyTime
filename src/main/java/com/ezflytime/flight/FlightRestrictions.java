package com.ezflytime.flight;

import com.ezflytime.EzFlyTimePlugin;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.projectiles.ProjectileSource;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Flight rules and temporary protection associated with a flight session. */
final class FlightRestrictions implements Listener {
    private final EzFlyTimePlugin plugin;
    private final FlyTimeManager manager;
    private final List<String> allowedWorlds;
    private final List<String> deniedWorlds;
    private final boolean worldGuard;
    private final ClaimIntegrations claims;
    private final boolean combat;
    private final int cooldownSeconds;
    private final boolean safeLanding;
    private final int landingTimeout;
    private final Map<UUID, Long> combatUntil = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Long> landingUntil = new java.util.concurrent.ConcurrentHashMap<>();

    FlightRestrictions(EzFlyTimePlugin plugin, FlyTimeManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        allowedWorlds = plugin.getConfig().getStringList("flight.restrictions.allowed-worlds")
                .stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
        deniedWorlds = plugin.getConfig().getStringList("flight.restrictions.denied-worlds")
                .stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
        worldGuard = plugin.getConfig().getBoolean("flight.restrictions.worldguard.enabled", false);
        claims = new ClaimIntegrations(plugin);
        combat = plugin.getConfig().getBoolean("flight.restrictions.combat.enabled", false);
        cooldownSeconds = Math.max(0, plugin.getConfig().getInt("flight.restrictions.combat.cooldown-seconds", 15));
        safeLanding = plugin.getConfig().getBoolean("flight.safe-landing.enabled", true);
        landingTimeout = Math.max(1, plugin.getConfig().getInt("flight.safe-landing.timeout-seconds", 30));
    }

    boolean allows(Player player, Location location) {
        if (player.hasPermission("ezflytime.restrictions.bypass")) return true;
        if (allowedWorlds.isEmpty() && deniedWorlds.isEmpty() && !worldGuard && !claims.active()) {
            return combatUntil.getOrDefault(player.getUniqueId(), 0L) <= System.currentTimeMillis();
        }
        if (location == null || location.getWorld() == null) return false;
        if (location.getWorld().getName() == null) return false;
        String world = location.getWorld().getName().toLowerCase(Locale.ROOT);
        if (deniedWorlds.contains(world) || (!allowedWorlds.isEmpty() && !allowedWorlds.contains(world))) return false;
        if (combatUntil.getOrDefault(player.getUniqueId(), 0L) > System.currentTimeMillis()) return false;
        return (!worldGuard || WorldGuardHook.allowsFlight(player, location))
                && claims.check(player, location) != ClaimDecision.DENIED;
    }

    boolean freeClaimFlight(Player player, Location location) {
        return claims.freeFlight() && claims.check(player, location) == ClaimDecision.ALLOWED
                && allows(player, location);
    }

    boolean claimsActive() {
        return claims.active();
    }

    boolean airborneOnly() {
        return plugin.getConfig().getBoolean("flight.airborne-only-consumption", false);
    }

    void protectLanding(Player player) {
        if (safeLanding && !player.isOnGround() && player.getGameMode() != org.bukkit.GameMode.CREATIVE
                && player.getGameMode() != org.bukkit.GameMode.SPECTATOR) {
            landingUntil.put(player.getUniqueId(), System.currentTimeMillis() + landingTimeout * 1000L);
            player.setFallDistance(0);
        }
    }

    void checkLanding(Player player) {
        if (player.isOnGround() || landingUntil.getOrDefault(player.getUniqueId(), 0L) <= System.currentTimeMillis()) {
            landingUntil.remove(player.getUniqueId());
        }
    }

    void expireCooldowns() {
        long now = System.currentTimeMillis();
        combatUntil.values().removeIf(until -> until <= now);
        landingUntil.values().removeIf(until -> until <= now);
    }

    void restoreCooldowns(FlightRestrictions previous) {
        combatUntil.putAll(previous.combatUntil);
        landingUntil.putAll(previous.landingUntil);
        expireCooldowns();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombat(EntityDamageByEntityEvent event) {
        if (!combat || cooldownSeconds == 0 || event.getFinalDamage() <= 0
                || !(event.getEntity() instanceof Player victim)) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player direct) attacker = direct;
        else if (event.getDamager() instanceof Projectile projectile) {
            ProjectileSource source = projectile.getShooter();
            if (source instanceof Player shooter) attacker = shooter;
        }
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) return;
        long until = System.currentTimeMillis() + cooldownSeconds * 1000L;
        combatUntil.put(attacker.getUniqueId(), until);
        combatUntil.put(victim.getUniqueId(), until);
        Player finalAttacker = attacker;
        com.ezflytime.util.ServerScheduler.entity(plugin, finalAttacker,
                () -> manager.reconcileRestrictions(finalAttacker, finalAttacker.getLocation()));
        manager.reconcileRestrictions(victim, victim.getLocation());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)) return;
        Long until = landingUntil.remove(player.getUniqueId());
        if (until != null && until >= System.currentTimeMillis()) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        landingUntil.remove(id);
    }
}
