package com.ezflytime.particles;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.storage.SharedUnlockedParticlesStorage;
import com.ezflytime.storage.SharedUnlockedParticlesStorage.PlayerTrails;
import com.ezflytime.storage.UnlockedParticlesStorage;
import com.ezflytime.util.ServerScheduler;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.*;

public class UnlockedParticlesManager implements Listener {

    private final EzFlyTimePlugin plugin;
    private final UnlockedParticlesStorage storage;

    // key: player UUID string -> set of particle IDs
    private final Map<String, Set<String>> unlocked = new HashMap<>();
    private final Map<String, Boolean> autoEquip = new HashMap<>();
    private final Map<String, Set<String>> equipped = new HashMap<>();

    // Counts local changes, so that a refresh never overwrites one made while it was reading.
    private int revision;

    public UnlockedParticlesManager(EzFlyTimePlugin plugin, UnlockedParticlesStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        loadData();
    }

    private void loadData() {
        Map<String, Set<String>> loaded = storage.loadUnlockedParticles();
        if (loaded != null) unlocked.putAll(loaded);
        Map<String, Boolean> settings = storage.loadAutoEquipSettings();
        if (settings != null) autoEquip.putAll(settings);
        Map<String, Set<String>> equippedLoaded = storage.loadEquippedParticles();
        if (equippedLoaded != null) equipped.putAll(equippedLoaded);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (storage instanceof SharedUnlockedParticlesStorage) {
            UUID id = event.getPlayer().getUniqueId();
            ServerScheduler.async(plugin, () -> refresh(id));
        }
    }

    /** Picks up trails the player bought or selected on another server. */
    void refresh(UUID player) {
        if (!(storage instanceof SharedUnlockedParticlesStorage shared)) return;
        String key = player.toString();
        int startRevision;
        synchronized (this) {
            saveData(); // Retries anything that could not be saved earlier.
            startRevision = revision;
        }
        PlayerTrails stored = shared.loadPlayer(key);
        if (stored == null) return;
        synchronized (this) {
            PlayerTrails local = new PlayerTrails(unlocked.getOrDefault(key, Set.of()), autoEquip.get(key),
                    equipped.getOrDefault(key, Set.of()));
            if (revision != startRevision || shared.hasUnsavedChanges(key, local)) return;
            unlocked.put(key, new HashSet<>(stored.unlocked()));
            equipped.put(key, new HashSet<>(stored.equipped()));
            if (stored.autoEquip() != null) autoEquip.put(key, stored.autoEquip());
            shared.accept(key, stored);
        }
    }

    public synchronized boolean isUnlocked(UUID player, String particleId) {
        return unlocked.getOrDefault(player.toString(), Collections.emptySet()).contains(particleId);
    }

    public synchronized Set<String> getUnlocked(UUID player) {
        return Set.copyOf(unlocked.getOrDefault(player.toString(), Collections.emptySet()));
    }

    public synchronized boolean unlock(UUID player, String particleId) {
        String key = player.toString();
        Set<String> set = unlocked.computeIfAbsent(key, k -> new HashSet<>());
        boolean added = set.add(particleId);
        revision++;
        if (added) saveUnlocked();
        return added;
    }

    public synchronized boolean setAutoEquip(UUID player, boolean value) {
        String key = player.toString();
        Boolean prev = autoEquip.put(key, value);
        revision++;
        saveAutoEquip();
        return prev == null || !prev.equals(value);
    }

    public synchronized boolean isAutoEquip(UUID player) {
        return autoEquip.getOrDefault(player.toString(), false);
    }

    public synchronized Set<String> getEquipped(UUID player) {
        return Set.copyOf(equipped.getOrDefault(player.toString(), Collections.emptySet()));
    }

    public synchronized boolean toggleEquipped(UUID player, String particleId) {
        String key = player.toString();
        Set<String> set = equipped.computeIfAbsent(key, k -> new HashSet<>());
        boolean changed;
        if (set.contains(particleId)) {
            changed = set.remove(particleId);
        } else {
            changed = set.add(particleId);
        }
        revision++;
        if (changed) saveEquipped();
        return changed;
    }

    /** The trail this player picked, or {@code null} when none is selected. */
    public synchronized String getSelected(UUID player) {
        Set<String> set = equipped.get(player.toString());
        return set == null || set.isEmpty() ? null : set.iterator().next();
    }

    /** Makes {@code particleId} the player's only active trail. */
    public synchronized void select(UUID player, String particleId) {
        Set<String> set = new HashSet<>();
        set.add(particleId);
        equipped.put(player.toString(), set);
        revision++;
        saveEquipped();
    }

    public synchronized void clearSelection(UUID player) {
        revision++;
        if (equipped.remove(player.toString()) != null) saveEquipped();
    }

    public synchronized void saveData() {
        saveUnlocked();
        saveAutoEquip();
        saveEquipped();
    }

    private void saveUnlocked() {
        storage.saveUnlockedParticles(unlocked);
    }

    private void saveAutoEquip() {
        storage.saveAutoEquipSettings(autoEquip);
    }

    private void saveEquipped() {
        storage.saveEquippedParticles(equipped);
    }
}
