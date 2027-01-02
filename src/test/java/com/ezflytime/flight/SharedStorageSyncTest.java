package com.ezflytime.flight;

import com.ezflytime.EzFlyTimePlugin;
import com.ezflytime.particles.UnlockedParticlesManager;
import com.ezflytime.storage.SharedDatabase;
import com.ezflytime.storage.mysql.MySqlFlyTimeStorage;
import com.ezflytime.storage.mysql.MySqlUnlockedParticlesStorage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Two managers, each with its own storage on one database, stand for two servers. */
class SharedStorageSyncTest {

    private final SharedDatabase database = new SharedDatabase();
    private final MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class);
    private final UUID alice = UUID.randomUUID();

    @AfterEach
    void closeBukkit() {
        bukkit.close();
    }

    private EzFlyTimePlugin plugin() {
        EzFlyTimePlugin plugin = mock(EzFlyTimePlugin.class, Answers.RETURNS_DEEP_STUBS);
        when(plugin.getConfig()).thenReturn(new YamlConfiguration());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("SharedStorageSyncTest"));
        return plugin;
    }

    private MySqlFlyTimeStorage storage() {
        return new MySqlFlyTimeStorage(database.plugin, database.connect(), database.prefix);
    }

    private void seed(int seconds) {
        MySqlFlyTimeStorage storage = storage();
        storage.loadFlyTimes();
        storage.saveFlyTimes(Map.of(alice, seconds));
    }

    private int stored() {
        return storage().loadFlyTimes().getOrDefault(alice, 0);
    }

    @Test
    void timeGainedOnAnotherServerArrivesWithoutARestart() {
        FlyTimeManager lobby = new FlyTimeManager(plugin(), storage());
        seed(300); // Saved by another server after this one started.

        lobby.syncPlayer(alice);

        assertEquals(300, lobby.getRemainingSeconds(alice));
        lobby.saveData();
        assertEquals(300, stored());
    }

    @Test
    void anIdleServerDoesNotRestoreTimeUsedElsewhere() {
        seed(300);
        FlyTimeManager lobby = new FlyTimeManager(plugin(), storage());
        FlyTimeManager survival = new FlyTimeManager(plugin(), storage());

        survival.restoreState(Map.of(alice, 100), Map.of());
        survival.saveData();
        lobby.saveData();

        assertEquals(100, stored());
        assertEquals(100, lobby.getRemainingSeconds(alice));
    }

    @Test
    void reloadKeepsUnsavedChangesAndOtherServersChanges() {
        seed(300);
        MySqlFlyTimeStorage lobbyStorage = storage();
        FlyTimeManager before = new FlyTimeManager(plugin(), lobbyStorage);
        before.restoreState(Map.of(alice, 250), Map.of()); // 50 seconds flown, not saved yet.
        database.setDown(true);

        before.retire();
        before.saveData(); // Fails.
        Map<UUID, Integer> carried = before.snapshotRemainingSeconds();
        before.dispose();
        FlyTimeManager after = new FlyTimeManager(plugin(), lobbyStorage);
        after.restoreState(carried, Map.of());
        database.setDown(false);
        seed(400); // Another server adds 100.
        after.saveData();

        assertEquals(350, stored());
        assertEquals(350, after.getRemainingSeconds(alice));
    }

    @Test
    void aTrailBoughtElsewhereShowsAfterARefreshAndSurvivesLaterSaves() {
        EzFlyTimePlugin plugin = plugin();
        UnlockedParticlesManager lobby = trails(plugin);
        UnlockedParticlesManager survival = trails(plugin);
        survival.unlock(alice, "heart");
        survival.select(alice, "heart");

        refresh(lobby);
        assertTrue(lobby.isUnlocked(alice, "heart"));
        assertEquals("heart", lobby.getSelected(alice));

        lobby.unlock(alice, "flame");
        lobby.saveData();
        assertEquals(java.util.Set.of("heart", "flame"), trails(plugin).getUnlocked(alice));
    }

    private UnlockedParticlesManager trails(EzFlyTimePlugin plugin) {
        return new UnlockedParticlesManager(plugin,
                new MySqlUnlockedParticlesStorage(database.plugin, database.connect(), database.prefix));
    }

    /** {@code refresh} is package private, as only the join listener should call it. */
    private void refresh(UnlockedParticlesManager manager) {
        try {
            java.lang.reflect.Method method = UnlockedParticlesManager.class.getDeclaredMethod("refresh", UUID.class);
            method.setAccessible(true);
            method.invoke(manager, alice);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
