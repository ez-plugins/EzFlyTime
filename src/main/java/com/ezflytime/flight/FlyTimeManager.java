package com.ezflytime.flight;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.api.FlyTimeCause;
import com.ezflytime.api.event.FlyTimeChangeEvent;
import com.ezflytime.api.event.FlyTimeExpireEvent;
import com.ezflytime.storage.FlyTimeStorage;
import com.ezflytime.storage.SharedFlyTimeStorage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.HashSet;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.HandlerList;
import com.ezflytime.util.ServerScheduler;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.ezflytime.util.FlightSupport;
import com.ezflytime.particles.ParticlesManager;

public class FlyTimeManager implements Listener {
    public boolean isManagedFlight(Player player) {
        return managedFlight.contains(player.getUniqueId()) && !suspendedFlight.contains(player.getUniqueId());
    }

    private final Map<UUID, Float> originalSpeeds = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Float> appliedSpeeds = new java.util.concurrent.ConcurrentHashMap<>();

    public boolean setManagedSpeed(Player player, float speed) {
        if (!isManagedFlight(player) || !player.getAllowFlight()) return false;
        UUID id = player.getUniqueId();
        originalSpeeds.putIfAbsent(id, player.getFlySpeed());
        player.setFlySpeed(speed);
        appliedSpeeds.put(id, speed);
        return true;
    }

    public void resetManagedSpeed(Player player) {
        UUID id = player.getUniqueId();
        Float original = originalSpeeds.remove(id);
        Float applied = appliedSpeeds.remove(id);
        // Avoid overwriting a speed subsequently changed by another plugin.
        if (original != null && applied != null && Float.compare(player.getFlySpeed(), applied) == 0) {
            player.setFlySpeed(original);
        }
    }

    private final EzFlyTimePlugin plugin;
    private final Set<UUID> managedFlight = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Set<UUID> freeClaimFlight = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Set<UUID> suspendedFlight = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final FlightRestrictions restrictions;
    private final boolean warningsEnabled;
    private final Set<Integer> warningThresholds;
    private final Map<UUID, Integer> remainingSeconds = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Boolean> activelyFlying = new java.util.concurrent.ConcurrentHashMap<>();
    // Tracks the remaining seconds at the start of the active flight session
    // Used to enforce per-session maximum continuous flight.
    private final Map<UUID, Integer> sessionStartRemaining = new java.util.concurrent.ConcurrentHashMap<>();
    private final FlightBossBarHandler bossBarHandler;
    private final com.ezflytime.integration.EzCountdownBridge countdownBridge;
    private final FlightActionBarHandler actionBarHandler;
    private final ParticlesManager particlesManager;
    private ServerScheduler.Task countdownTask;
    private ServerScheduler.Task autoSaveTask;
    private ServerScheduler.Task shapeTask;
    private volatile boolean running;
    // Set once this manager stops applying database changes; guarded by the shared storage's monitor.
    private boolean retired;
    // Ticks after a join at which shared storage is read again. The server the player came from may
    // save their data only after they arrive here.
    private static final long[] JOIN_SYNC_DELAYS = {1L, 40L, 200L};
    private final Set<UUID> pendingTicks = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final FlyTimeStorage storage;
    private final long autoSaveIntervalTicks;
    private final ActivationMode activationMode;
    private final boolean preserveFlightOnDeath;

    public FlyTimeManager(EzFlyTimePlugin plugin, FlyTimeStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        int autoSaveIntervalSeconds = Math.max(0, plugin.getConfig().getInt("auto-save.interval-seconds", 300));
        this.autoSaveIntervalTicks = autoSaveIntervalSeconds * 20L;
        this.bossBarHandler = new FlightBossBarHandler(plugin);
        this.countdownBridge = new com.ezflytime.integration.EzCountdownBridge(plugin);
        this.actionBarHandler = new FlightActionBarHandler(plugin);
        this.particlesManager = plugin.getServiceRegistry().getParticlesManager();
        this.activationMode = parseActivationMode(plugin.getConfig().getString("flight.activation-mode", "NORMAL"));
        this.preserveFlightOnDeath = plugin.getConfig().getBoolean("flight.preserve-on-death", true);
        warningsEnabled = plugin.getConfig().getBoolean("flight.low-time-warnings.enabled", true);
        warningThresholds = new HashSet<>(plugin.getConfig().contains("flight.low-time-warnings.thresholds-seconds")
                ? plugin.getConfig().getIntegerList("flight.low-time-warnings.thresholds-seconds")
                : java.util.Arrays.asList(60, 10));
        restrictions = new FlightRestrictions(plugin, this);
        plugin.getServer().getPluginManager().registerEvents(restrictions, plugin);
        loadData();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    /** Returned by {@link #addTime(Player, int, boolean, FlyTimeCause)} when a listener blocked the grant. */
    public static final int CANCELLED = Integer.MIN_VALUE;

    public void addTime(Player player, int seconds) {
        addTime(player, seconds, true);
    }

    public void addTime(Player player, int seconds, boolean notify) {
        addTime(player, seconds, notify, FlyTimeCause.OTHER);
    }

    /**
     * Adds flight time after giving listeners the chance to change or block it.
     *
     * @return the seconds actually added, or {@link #CANCELLED}
     */
    public int addTime(Player player, int seconds, boolean notify, FlyTimeCause cause) {
        UUID uuid = player.getUniqueId();
        int currentTime = remainingSeconds.getOrDefault(uuid, 0);
        debug("Granting %d seconds of flight time to %s (%s). Previous total: %d seconds.",
                seconds, player.getName(), uuid, currentTime);
        int requested = (int) Math.min(Integer.MAX_VALUE, (long) currentTime + seconds);
        FlyTimeChangeEvent event = callChangeEvent(player, currentTime, requested, cause);
        int newTime = event.getNewSeconds();
        if (event.isCancelled() || (seconds > 0 && newTime <= currentTime)) {
            return CANCELLED;
        }
        int added = newTime - currentTime;
        // Add the difference, as a database sync may have changed the total meanwhile.
        newTime = addSeconds(uuid, added);
        debug("Updated flight time for %s (%s): %d seconds total.",
                player.getName(), uuid, newTime);
        bossBarHandler.setInitialFlight(uuid, newTime);
        actionBarHandler.setInitialFlight(uuid, newTime);
        enableFlight(player);
        int minutes = added / 60;
        if (notify) {
            player.sendMessage(plugin.getMessage("messages.flight-added")
                    .replace("{minutes}", String.valueOf(minutes))
                    .replace("{seconds}", String.valueOf(added))
                    .replace("{total}", String.valueOf(newTime)));
        }
        return added;
    }

    private int addSeconds(UUID uuid, int change) {
        return remainingSeconds.compute(uuid, (id, current) -> (int) Math.max(0,
                Math.min(Integer.MAX_VALUE, (current == null ? 0L : current) + change)));
    }

    private FlyTimeChangeEvent callChangeEvent(Player player, int oldSeconds, int newSeconds, FlyTimeCause cause) {
        FlyTimeChangeEvent event = new FlyTimeChangeEvent(player, oldSeconds, newSeconds, cause);
        plugin.getServer().getPluginManager().callEvent(event);
        return event;
    }

    public void setTime(Player player, int seconds) {
        setTime(player, seconds, true);
    }

    public void setTime(Player player, int seconds, boolean notify) {
        setTime(player, seconds, notify, FlyTimeCause.OTHER);
    }

    /**
     * Replaces the flight time after giving listeners the chance to change or block it.
     *
     * @return false when a listener blocked the change
     */
    public boolean setTime(Player player, int seconds, boolean notify, FlyTimeCause cause) {
        UUID uuid = player.getUniqueId();
        int currentTime = remainingSeconds.getOrDefault(uuid, 0);
        debug("Setting flight time for %s (%s) to %d seconds. Previous total: %d seconds.",
                player.getName(), uuid, seconds, currentTime);
        FlyTimeChangeEvent event = callChangeEvent(player, currentTime, Math.max(0, seconds), cause);
        if (event.isCancelled()) {
            return false;
        }
        seconds = event.getNewSeconds();
        remainingSeconds.put(uuid, seconds);
        debug("Updated flight time for %s (%s): %d seconds total.",
                player.getName(), uuid, seconds);
        bossBarHandler.setInitialFlight(uuid, seconds);
        actionBarHandler.setInitialFlight(uuid, seconds);

        // If new time is 0, revoke flight regardless of whether player is actively flying
        if (seconds <= 0) {
            if (hasFreeClaimFlight(player)) {
                remainingSeconds.remove(uuid);
                return true;
            }
            restrictions.protectLanding(player);
            managedFlight.remove(uuid);
            suspendedFlight.remove(uuid);
            countdownBridge.hide(uuid);
            player.setFlying(false);
            player.setAllowFlight(false);
            if (activelyFlying.getOrDefault(uuid, false)) {
                activelyFlying.put(uuid, false);
                if (notify) {
                    player.sendMessage(plugin.getMessage("messages.flight-time-expired"));
                }
            }
        } else {
            enableFlight(player);
        }

        if (notify && seconds > 0) {
            com.ezflytime.config.ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
            String fmt = cm != null ? cm.getTimeFormat() : "compact";
            player.sendMessage(plugin.getMessage("messages.flight-time-set")
                    .replace("{time}", com.ezflytime.util.TimeFormatter.format(seconds, fmt)));
        }
        return true;
    }

    public int getRemainingSeconds(Player player) {
        return getRemainingSeconds(player.getUniqueId());
    }

    public int getRemainingSeconds(UUID uuid) {
        return remainingSeconds.getOrDefault(uuid, 0);
    }

    public Map<UUID, Integer> snapshotRemainingSeconds() {
        return new HashMap<>(remainingSeconds);
    }

    public Map<UUID, Boolean> snapshotActiveStates() {
        return new HashMap<>(activelyFlying);
    }

    public void restoreState(Map<UUID, Integer> remaining, Map<UUID, Boolean> activeStates) {
        remainingSeconds.clear();
        remainingSeconds.putAll(remaining);
        activelyFlying.clear();
        activelyFlying.putAll(activeStates);

        for (Map.Entry<UUID, Integer> entry : remaining.entrySet()) {
            UUID uuid = entry.getKey();
            int seconds = entry.getValue();
            bossBarHandler.setInitialFlight(uuid, seconds);
            actionBarHandler.setInitialFlight(uuid, seconds);
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                if (activelyFlying.getOrDefault(uuid, false) && isFlightEngaged(player)) {
                    com.ezflytime.config.ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
                    boolean bypass = cm != null && cm.hasBypassUnlimitedFlight(player);
                    bossBarHandler.markActive(player, seconds, bypass, hasUnlimitedFlight(player));
                    actionBarHandler.markActive(player, seconds, bypass, hasUnlimitedFlight(player));
                } else {
                    bossBarHandler.markInactive(player);
                    actionBarHandler.markInactive(player);
                }
            } else {
                bossBarHandler.reset(uuid);
                actionBarHandler.reset(uuid);
            }
        }
    }

    public void restoreRestrictions(FlyTimeManager previous) {
        restrictions.restoreCooldowns(previous.restrictions);
        managedFlight.addAll(previous.managedFlight);
        suspendedFlight.addAll(previous.suspendedFlight);
        freeClaimFlight.addAll(previous.freeClaimFlight);
        Set<UUID> restore = new HashSet<>(managedFlight);
        restore.addAll(freeClaimFlight);
        for (UUID id : restore) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) reconcileRestrictions(player, player.getLocation());
        }
    }

    public boolean startPlayerFlight(Player player) {
        reconcileFreeClaimFlight(player, player.getLocation());
        if (!restrictions.allows(player, player.getLocation())) return false;
        enableFlight(player);
        player.setFlying(true);
        resumeCountdown(player);
        return true;
    }

    public void stopPlayerFlight(Player player) {
        UUID id = player.getUniqueId();
        managedFlight.remove(id);
        suspendedFlight.remove(id);
        if (isFlightEngaged(player)) restrictions.protectLanding(player);
        player.setFlying(false);
        player.setAllowFlight(false);
        pauseCountdown(player);
    }

    void reconcileRestrictions(Player player, Location location) {
        UUID id = player.getUniqueId();
        reconcileFreeClaimFlight(player, location);
        if (!managedFlight.contains(id)) return;
        boolean allowed = restrictions.allows(player, location);
        if (!allowed && suspendedFlight.add(id)) {
            if (isFlightEngaged(player)) restrictions.protectLanding(player);
            player.setFlying(false);
            player.setAllowFlight(false);
            if (activationMode == ActivationMode.DOUBLE_JUMP_ELYTRA && FlightSupport.supportsGliding()) {
                FlightSupport.setGliding(player, false);
            }
            markInactive(player);
            player.sendMessage(plugin.getMessage("messages.flight-restricted"));
        } else if (allowed && suspendedFlight.remove(id)) {
            if (getRemainingSeconds(player) > 0 || hasUnlimitedFlight(player)) enableFlight(player);
        }
    }

    private void reconcileFreeClaimFlight(Player player, Location location) {
        UUID id = player.getUniqueId();
        boolean eligible = restrictions.claimsActive() && restrictions.freeClaimFlight(player, location);
        if (eligible && freeClaimFlight.add(id)) {
            managedFlight.add(id);
            if (suspendedFlight.remove(id) || !player.getAllowFlight()) player.setAllowFlight(true);
        } else if (!eligible && freeClaimFlight.remove(id)) {
            if (getRemainingSeconds(player) <= 0 && !hasUnlimitedFlight(player)) {
                managedFlight.remove(id);
                suspendedFlight.remove(id);
                if (isFlightEngaged(player)) restrictions.protectLanding(player);
                player.setFlying(false);
                player.setAllowFlight(false);
                markInactive(player);
            }
        }
    }

    public boolean hasFreeClaimFlight(Player player) {
        return freeClaimFlight.contains(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() != null) {
            Player player = event.getPlayer();
            ServerScheduler.delayedEntity(plugin, player, () -> reconcileRestrictions(player, player.getLocation()));
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        reconcileRestrictions(event.getPlayer(), event.getPlayer().getLocation());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingTicks.remove(event.getPlayer().getUniqueId());
        resetManagedSpeed(event.getPlayer());
        UUID id = event.getPlayer().getUniqueId();
        bossBarHandler.reset(id);
        actionBarHandler.reset(id);
        countdownBridge.hide(id);
        if (particlesManager != null) particlesManager.clearPlayerTrails(id);
        freeClaimFlight.remove(id);
        managedFlight.remove(id);
        suspendedFlight.remove(id);
        activelyFlying.remove(id);
        sessionStartRemaining.remove(id);
        if (storage instanceof SharedFlyTimeStorage && plugin.isEnabled()) {
            ServerScheduler.async(plugin, () -> syncPlayer(id));
        }
    }

    private void enableFlight(Player player) {
        UUID uuid = player.getUniqueId();
        boolean alreadyManaged = !managedFlight.add(uuid);
        if (!restrictions.allows(player, player.getLocation())) {
            if (alreadyManaged && !suspendedFlight.contains(uuid)) {
                reconcileRestrictions(player, player.getLocation());
                return;
            }
            suspendedFlight.add(uuid);
            markInactive(player);
            return;
        }
        suspendedFlight.remove(uuid);
        debug("Enabling flight for %s (%s). Remaining: %d seconds.",
                player.getName(), uuid, remainingSeconds.getOrDefault(uuid, 0));
        player.setAllowFlight(true);
        if (isFlightEngaged(player)) {
            markActive(player);
        } else {
            markInactive(player);
        }
    }

    private void disableFlight(Player player) {
        if (!player.isOnline()) {
            return;
        }
        UUID uuid = player.getUniqueId();
        managedFlight.remove(uuid);
        suspendedFlight.remove(uuid);
        debug("Disabling flight for %s (%s). Remaining: %d seconds.",
                player.getName(), uuid, remainingSeconds.getOrDefault(uuid, 0));
        com.ezflytime.config.ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
        boolean bypass = cm != null && cm.hasBypassUnlimitedFlight(player);
        if (!bypass && !hasUnlimitedFlight(player)) {
            if (isFlightEngaged(player)) restrictions.protectLanding(player);
            player.setFlying(false);
            player.setAllowFlight(false);
            if (activationMode == ActivationMode.DOUBLE_JUMP_ELYTRA && FlightSupport.supportsGliding()) {
                FlightSupport.setGliding(player, false);
            }
        }
        markInactive(player);
    }

    private boolean hasUnlimitedFlight(Player player) {
        if (hasFreeClaimFlight(player)) return true;
        com.ezflytime.config.ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
        // Global bypass (config + permission) overrides mode checks
        if (cm != null && cm.hasBypassUnlimitedFlight(player)) {
            return true;
        }

        GameMode mode = player.getGameMode();
        // Creative
        if (mode == GameMode.CREATIVE) {
            // If config says creative grants unlimited, or player has granular permission, treat as unlimited
            if (cm == null) return true; // preserve default behavior if config manager unavailable
            if (cm.isCreativeModeTreatedAsUnlimited() || player.hasPermission("ezflytime.bypass.creative")) {
                return true;
            }
            return false;
        }

        // Spectator
        if (mode == GameMode.SPECTATOR) {
            if (cm == null) return true;
            if (cm.isSpectatorModeTreatedAsUnlimited() || player.hasPermission("ezflytime.bypass.spectator")) {
                return true;
            }
            return false;
        }

        return false;
    }

    public void pauseCountdown(Player player) {
        markInactive(player);
    }

    public void resumeCountdown(Player player) {
        if (isFlightEngaged(player)) {
            markActive(player);
        } else {
            markInactive(player);
        }
    }

    private void markActive(Player player) {
        UUID uuid = player.getUniqueId();
        boolean wasInactive = !activelyFlying.getOrDefault(uuid, false);
        activelyFlying.put(uuid, true);
        if (!remainingSeconds.containsKey(uuid)) {
            return;
        }
        com.ezflytime.config.ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
        boolean bypassUnlimited = cm != null && cm.hasBypassUnlimitedFlight(player);
        boolean bypassMaxSingle = bypassUnlimited || hasMaxSingleFlightBypass(player);
        int currentRemaining = remainingSeconds.getOrDefault(uuid, 0);
        int maxSingle = cm != null ? cm.getMaxSingleFlightSeconds() : 0;

        // If a per-session max is configured and player doesn't bypass, record session start and
        // set the bossbar initial value to the session cap (min of currentRemaining and maxSingle).
        if (maxSingle > 0 && !bypassMaxSingle && !hasUnlimitedFlight(player)) {
            sessionStartRemaining.put(uuid, currentRemaining);
            int sessionCap = Math.min(currentRemaining, maxSingle);
            bossBarHandler.setInitialFlight(uuid, sessionCap);
            actionBarHandler.setInitialFlight(uuid, sessionCap);
            showTimeDisplay(player, sessionCap, bypassUnlimited, hasUnlimitedFlight(player));
            actionBarHandler.markActive(player, sessionCap, bypassUnlimited, hasUnlimitedFlight(player));
        } else {
            // No per-session limit or player bypasses it
            sessionStartRemaining.remove(uuid);
            bossBarHandler.setInitialFlight(uuid, currentRemaining);
            actionBarHandler.setInitialFlight(uuid, currentRemaining);
            showTimeDisplay(player, currentRemaining, bypassUnlimited, hasUnlimitedFlight(player));
            actionBarHandler.markActive(player, currentRemaining, bypassUnlimited, hasUnlimitedFlight(player));
        }

        // Play start flying sound if just started flying
        if (wasInactive && plugin.getServiceRegistry().getParticlesManager() != null) {
            plugin.getServiceRegistry().getParticlesManager().playStartFlyingSound(player);
        }
    }

    /** Shows the remaining time with EzCountdown when available, otherwise with the built-in boss bar. */
    private void showTimeDisplay(Player player, int seconds, boolean bypass, boolean unlimited) {
        boolean limited = !bypass && !unlimited;
        boolean external = limited && countdownBridge.show(player, seconds);
        if (!limited) {
            countdownBridge.hide(player.getUniqueId());
        }
        if (external && countdownBridge.replacesBossBar()) {
            bossBarHandler.markInactive(player);
        } else {
            bossBarHandler.markActive(player, seconds, bypass, unlimited);
        }
    }

    private void markInactive(Player player) {
        resetManagedSpeed(player);
        activelyFlying.put(player.getUniqueId(), false);
        countdownBridge.hide(player.getUniqueId());
        bossBarHandler.markInactive(player);
        actionBarHandler.markInactive(player);
        // Clear particle trails when stopping flight
        if (plugin.getServiceRegistry().getParticlesManager() != null) {
            plugin.getServiceRegistry().getParticlesManager().clearPlayerTrails(player.getUniqueId());
        }
    }

    public void start() {
        if (countdownTask != null) return;
        running = true;
        countdownTask = ServerScheduler.repeat(plugin, () -> {
            restrictions.expireCooldowns();
            for (Player player : Bukkit.getOnlinePlayers()) {
                UUID id = player.getUniqueId();
                if (!pendingTicks.add(id)) continue;
                ServerScheduler.entity(plugin, player, () -> {
                    try {
                        if (running && player.isOnline()) tickPlayer(player);
                    } finally {
                        pendingTicks.remove(id);
                    }
                });
            }
        }, 20L, 20L);
        startShapeTask();
        startAutoSaveTask();
    }

    /** Shaped trails (wings, halo, ...) are animated, so they must also appear while a player hovers. */
    private void startShapeTask() {
        shapeTask = ServerScheduler.repeat(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!activelyFlying.getOrDefault(player.getUniqueId(), false)) continue;
                ServerScheduler.entity(plugin, player, () -> {
                    if (running && player.isOnline() && isFlightEngaged(player)) {
                        particlesManager.spawnShapes(player);
                    }
                });
            }
        }, 2L, 2L);
    }

    private void tickPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        if (restrictions.claimsActive() || suspendedFlight.contains(uuid)) {
            reconcileRestrictions(player, player.getLocation());
        }
        Integer seconds = remainingSeconds.get(uuid);
        if (seconds == null) return;
        if (seconds <= 0) {
            plugin.getServer().getPluginManager().callEvent(new FlyTimeExpireEvent(player));
            // A listener or a database sync may have granted more time.
            Integer current = remainingSeconds.get(uuid);
            if (current != null && (current > 0 || !remainingSeconds.remove(uuid, current))) return;
            debug("Flight time exhausted for %s (%s). Removing countdown state.",
                    player.getName(), uuid);
            activelyFlying.remove(uuid);
            bossBarHandler.reset(uuid);
            actionBarHandler.reset(uuid);
            disableFlight(player);
            player.sendMessage(plugin.getMessage("messages.flight-ended"));
            return;
        }

        reconcileRestrictions(player, player.getLocation());
        boolean isActive = activelyFlying.getOrDefault(uuid, isFlightEngaged(player));
        if (!isActive || !isFlightEngaged(player)) {
            bossBarHandler.update(player, remainingSeconds.getOrDefault(uuid, seconds));
            actionBarHandler.update(player, remainingSeconds.getOrDefault(uuid, seconds));
            return;
        }

        // If the player currently has unlimited flight (via config or granular permission),
        // do not decrement their stored remaining seconds — keep the timer paused.
        if (hasUnlimitedFlight(player)) {
            bossBarHandler.update(player, remainingSeconds.getOrDefault(uuid, seconds));
            actionBarHandler.update(player, remainingSeconds.getOrDefault(uuid, seconds));
            return;
        }

        if (restrictions.airborneOnly() && player.isOnGround()) return;
        int updatedSeconds = seconds - 1;
        if (warningsEnabled && FlightTimeWarnings.shouldWarn(seconds, updatedSeconds, warningThresholds)) {
            player.sendMessage(plugin.getMessage("messages.flight-time-low").replace("{seconds}", String.valueOf(updatedSeconds)));
        }
        remainingSeconds.computeIfPresent(uuid, (id, current) -> Math.max(0, current - 1));
        bossBarHandler.update(player, remainingSeconds.getOrDefault(uuid, 0));
        actionBarHandler.update(player, remainingSeconds.getOrDefault(uuid, 0));

        // Enforce per-session maximum continuous flight if configured.
        int sessionStart = sessionStartRemaining.getOrDefault(uuid, -1);
        com.ezflytime.config.ConfigManager cm2 = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
        int maxSingle2 = cm2 != null ? cm2.getMaxSingleFlightSeconds() : 0;
        boolean bypassUnlimited = cm2 != null && cm2.hasBypassUnlimitedFlight(player);
        boolean bypassMaxSingle = bypassUnlimited || hasMaxSingleFlightBypass(player);
        if (sessionStart >= 0 && maxSingle2 > 0 && !bypassMaxSingle && !hasUnlimitedFlight(player)) {
            int consumed = sessionStart - updatedSeconds;
            if (consumed >= maxSingle2) {
                // Reached the per-session cap: end flight but keep remaining seconds stored
                sessionStartRemaining.remove(uuid);
                disableFlight(player);
                player.sendMessage(plugin.getMessage("messages.flight-session-max-reached"));
                return;
            }
        }
    }

    public void stop() {
        running = false;
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
        if (shapeTask != null) {
            shapeTask.cancel();
            shapeTask = null;
        }
        if (autoSaveTask != null) {
            autoSaveTask.cancel();
            autoSaveTask = null;
        }
    }

    /**
     * Dispose of this manager: stop tasks, clear boss bars and unregister events.
     * This is intended to be called during plugin reload to ensure no duplicate
     * boss bars or lingering tasks remain.
     */
    public void dispose() {
        stop();
        retire();
        if (ServerScheduler.isFolia()) {
            // Region threads may already be stopped during Folia shutdown.
            HandlerList.unregisterAll(this);
            HandlerList.unregisterAll(restrictions);
            HandlerList.unregisterAll(countdownBridge);
            return;
        }
        for (UUID id : new HashSet<>(originalSpeeds.keySet())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) resetManagedSpeed(player);
        }
        try {
            bossBarHandler.clearAll();
        } catch (Exception ignored) {
        }
        countdownBridge.stopAll();
        HandlerList.unregisterAll(countdownBridge);
        try {
            actionBarHandler.clearAll();
        } catch (Exception ignored) {
        }
        HandlerList.unregisterAll(this);
        HandlerList.unregisterAll(restrictions);
    }

    /** Stops applying database changes, so that a reload can copy the values to a new manager. */
    public void retire() {
        if (storage instanceof SharedFlyTimeStorage) {
            synchronized (storage) {
                retired = true;
            }
        }
    }

    private void startAutoSaveTask() {
        if (autoSaveIntervalTicks <= 0 || autoSaveTask != null) return;
        autoSaveTask = ServerScheduler.repeat(plugin, () -> {
            // Shared storage is also read back here, which is too slow for the server thread.
            if (ServerScheduler.isFolia() || storage instanceof SharedFlyTimeStorage) {
                ServerScheduler.async(plugin, this::saveIfRunning);
            } else {
                saveData();
            }
        }, autoSaveIntervalTicks, autoSaveIntervalTicks);
    }

    private synchronized void saveIfRunning() {
        if (!running) return;
        if (storage instanceof SharedFlyTimeStorage) {
            synchronized (storage) {
                if (!retired) saveData();
            }
        } else {
            saveData();
        }
    }

    private void loadData() {
        // A reload carries the values over with restoreState; reading them again would drop
        // changes that have not been saved yet.
        if (storage instanceof SharedFlyTimeStorage shared && shared.isLoaded()) return;
        debug("Loading stored flight time data from storage.");
        Map<UUID, Integer> loaded = storage.loadFlyTimes();
        debug("Loaded %d flight time entries from storage.", loaded.size());
        loaded.forEach((uuid, seconds) -> debug(" - %s has %d seconds stored.", uuid, seconds));
        remainingSeconds.putAll(loaded);
    }

    public synchronized void saveData() {
        debug("Saving %d flight time entries to storage.", remainingSeconds.size());
        remainingSeconds.forEach((uuid, seconds) -> debug(" - %s retaining %d seconds.", uuid, seconds));
        if (storage instanceof SharedFlyTimeStorage shared) {
            synchronized (storage) {
                shared.sync(new HashMap<>(remainingSeconds)).forEach(this::applyStoredChange);
            }
        } else {
            storage.saveFlyTimes(new HashMap<>(remainingSeconds));
        }
        debug("Flight time data save complete.");
    }

    /** Saves one player's changes to shared storage and picks up changes made on other servers. */
    void syncPlayer(UUID uuid) {
        if (!(storage instanceof SharedFlyTimeStorage shared)) return;
        synchronized (storage) {
            if (retired) return;
            int change = shared.sync(uuid, getRemainingSeconds(uuid));
            if (change != 0) applyStoredChange(uuid, change);
        }
    }

    private void applyStoredChange(UUID uuid, int change) {
        boolean hadTime = getRemainingSeconds(uuid) > 0;
        addSeconds(uuid, change);
        debug("Another server changed the flight time of %s by %d seconds.", uuid, change);
        if (!running) return;
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) {
            remainingSeconds.remove(uuid, 0); // Used up elsewhere: drop it from the leaderboard.
        } else {
            ServerScheduler.delayedEntity(plugin, player, () -> showStoredChange(player, hadTime, change));
        }
    }

    private void showStoredChange(Player player, boolean hadTime, int change) {
        int seconds = getRemainingSeconds(player);
        if (!running || !player.isOnline() || seconds <= 0) return; // The countdown handles zero.
        if (!hadTime) {
            restoreFlight(player);
            return;
        }
        // Keep the per-session limit counting only what was flown here.
        sessionStartRemaining.computeIfPresent(player.getUniqueId(), (id, start) -> start + change);
        bossBarHandler.setInitialFlight(player.getUniqueId(), seconds);
        actionBarHandler.setInitialFlight(player.getUniqueId(), seconds);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        reconcileRestrictions(player, player.getLocation());
        if (storage instanceof SharedFlyTimeStorage) {
            UUID id = player.getUniqueId();
            for (long delay : JOIN_SYNC_DELAYS) {
                ServerScheduler.asyncLater(plugin, () -> syncPlayer(id), delay);
            }
        }
        if (getRemainingSeconds(player) > 0) {
            restoreFlight(player);
        }
    }

    /** Gives a player who has time left their flight back, as on join. */
    private void restoreFlight(Player player) {
        enableFlight(player);
        if (plugin.getConfig().getBoolean("flight.auto-fly-on-join", false)) {
            // Wait a tick so the player's join state (location, gamemode) is fully applied
            ServerScheduler.delayedEntity(plugin, player, () -> {
                if (!player.isOnline() || getRemainingSeconds(player) <= 0 || !restrictions.allows(player, player.getLocation())) {
                    return;
                }
                player.setAllowFlight(true);
                // Start flying even when joining on the ground so players never need to re-toggle
                if (player.getGameMode() != GameMode.SPECTATOR) {
                    player.setFlying(true);
                }
                if (isFlightEngaged(player)) {
                    markActive(player);
                }
            });
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (restrictions.claimsActive()) {
            ServerScheduler.delayedEntity(plugin, player, () -> reconcileRestrictions(player, player.getLocation()));
        }
        // Optionally preserve flight across death: mirror join behavior when enabled
        if (preserveFlightOnDeath && getRemainingSeconds(player) > 0) {
            // Use scheduler to ensure respawn state is fully applied before enabling flight
            ServerScheduler.delayedEntity(plugin, player, () -> enableFlight(player));
        }
    }

    @EventHandler
    public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (event.isFlying() && managedFlight.contains(uuid) && !restrictions.allows(player, player.getLocation())) {
            event.setCancelled(true);
            reconcileRestrictions(player, player.getLocation());
            return;
        }

        if (!remainingSeconds.containsKey(uuid)) {
            return;
        }

        if (activationMode == ActivationMode.DOUBLE_JUMP_ELYTRA && event.isFlying()) {
            if (shouldTriggerElytra(player)) {
                event.setCancelled(true);
                ServerScheduler.delayedEntity(plugin, player, () -> {
                    if (!FlightSupport.isGliding(player)) {
                        FlightSupport.setGliding(player, true);
                    }
                    markActive(player);
                });
                return;
            }
        }

        ServerScheduler.delayedEntity(plugin, player, () -> {
            if (isFlightEngaged(player)) {
                markActive(player);
            } else {
                markInactive(player);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        restrictions.checkLanding(player);
        Location to = event.getTo();
        Location from = event.getFrom();
        if (to != null && (from.getWorld() != to.getWorld() || from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY() || from.getBlockZ() != to.getBlockZ())) {
            reconcileRestrictions(player, to);
        }

        if (!remainingSeconds.containsKey(uuid)) {
            return;
        }

        boolean currentlyActive = activelyFlying.getOrDefault(uuid, false);
        boolean isFlying = isFlightEngaged(player);

        if (isFlying && !currentlyActive) {
            markActive(player);
        } else if (!isFlying && currentlyActive && player.isOnGround()) {
            markInactive(player);
        }

        // Spawn particles when actively flying
        if (currentlyActive && isFlying) {
            particlesManager.spawnParticles(player);
        }
    }

    private ActivationMode parseActivationMode(String value) {
        if (value == null) {
            return ActivationMode.NORMAL;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            ActivationMode mode = ActivationMode.valueOf(normalized);
            if (mode == ActivationMode.DOUBLE_JUMP_ELYTRA && !FlightSupport.supportsElytra()) {
                plugin.getLogger().warning("Elytra activation mode is not supported on this server. Using NORMAL.");
                return ActivationMode.NORMAL;
            }
            return mode;
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Unknown flight activation mode '" + value + "'. Using NORMAL.");
            return ActivationMode.NORMAL;
        }
    }

    private boolean isFlightEngaged(Player player) {
        if (activationMode == ActivationMode.DOUBLE_JUMP_ELYTRA) {
            return player.isFlying() || FlightSupport.isGliding(player);
        }
        return player.isFlying();
    }

    private boolean shouldTriggerElytra(Player player) {
        if (!FlightSupport.supportsGliding()) {
            return false;
        }
        if (!player.isOnGround() && FlightSupport.isGliding(player)) {
            return false;
        }
        if (!isElytraEquipped(player)) {
            return false;
        }
        return !player.isFlying();
    }

    private boolean isElytraEquipped(Player player) {
        if (player.getInventory().getChestplate() == null) {
            return false;
        }
        Material elytra = Material.getMaterial("ELYTRA");
        return elytra != null && player.getInventory().getChestplate().getType() == elytra;
    }

    private void debug(String pattern, Object... args) {
        com.ezflytime.config.ConfigManager cm = plugin.getServiceRegistry() != null ? plugin.getServiceRegistry().getConfigManager() : null;
        if (cm == null || !cm.isDebugEnabled()) return;
        if (args.length == 0) {
            cm.debug(pattern);
        } else {
            cm.debug(String.format(pattern, args));
        }
    }

    public boolean hasMaxSingleFlightBypass(Player player) {
        if (player.hasPermission("ezflytime.maxsingle.bypass")) {
            return true;
        }
        Set<UUID> bypassStore = getMaxSingleBypassStore();
        return bypassStore != null && bypassStore.contains(player.getUniqueId());
    }

    public boolean setMaxSingleFlightBypass(UUID uuid, boolean enabled) {
        Set<UUID> bypassStore = getMaxSingleBypassStore();
        if (bypassStore == null) {
            return false;
        }
        if (enabled) {
            bypassStore.add(uuid);
        } else {
            bypassStore.remove(uuid);
        }
        return enabled;
    }

    public boolean toggleMaxSingleFlightBypass(UUID uuid) {
        Set<UUID> bypassStore = getMaxSingleBypassStore();
        if (bypassStore == null) {
            return false;
        }
        if (bypassStore.contains(uuid)) {
            bypassStore.remove(uuid);
            return false;
        }
        bypassStore.add(uuid);
        return true;
    }

    private Set<UUID> getMaxSingleBypassStore() {
        com.ezflytime.bootstrap.ServiceRegistry registry = plugin.getServiceRegistry();
        return registry != null ? registry.getMaxSingleBypassPlayers() : null;
    }

    private enum ActivationMode {
        NORMAL,
        DOUBLE_JUMP_ELYTRA
    }
}
