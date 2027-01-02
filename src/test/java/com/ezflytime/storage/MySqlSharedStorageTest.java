package com.ezflytime.storage;

import com.ezflytime.storage.mysql.MySqlFlyTimeStorage;
import com.ezflytime.storage.mysql.MySqlUnlockedParticlesStorage;
import com.ezflytime.storage.mysql.MySqlVoucherStorage;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Two storage instances on one database stand for two servers of a network. */
class MySqlSharedStorageTest {

    private final SharedDatabase database = new SharedDatabase();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    private MySqlFlyTimeStorage flyTimes() {
        MySqlFlyTimeStorage storage = new MySqlFlyTimeStorage(database.plugin, database.connect(), database.prefix);
        storage.loadFlyTimes();
        return storage;
    }

    private Map<UUID, Integer> stored() {
        return flyTimes().loadFlyTimes();
    }

    @Test
    void savingOneServerKeepsTheOthersPlayers() {
        MySqlFlyTimeStorage lobby = flyTimes();
        MySqlFlyTimeStorage survival = flyTimes();

        lobby.saveFlyTimes(Map.of(alice, 300));
        survival.saveFlyTimes(Map.of(bob, 600));
        lobby.saveFlyTimes(Map.of(alice, 300));

        assertEquals(Map.of(alice, 300, bob, 600), stored());
    }

    @Test
    void changesFromBothServersAddUp() {
        MySqlFlyTimeStorage lobby = flyTimes();
        lobby.saveFlyTimes(Map.of(alice, 300));
        MySqlFlyTimeStorage survival = flyTimes(); // Starts with 300.

        lobby.saveFlyTimes(Map.of(alice, 900));    // Gives 600 on the lobby.
        survival.saveFlyTimes(Map.of(alice, 200)); // Flies 100 seconds on survival.

        assertEquals(800, stored().get(alice));
    }

    @Test
    void syncReturnsWhatOtherServersChanged() {
        MySqlFlyTimeStorage lobby = flyTimes();
        MySqlFlyTimeStorage survival = flyTimes();
        lobby.sync(alice, 500);

        assertEquals(500, survival.sync(alice, 0));
        assertEquals(0, survival.sync(alice, 500));
        assertEquals(0, survival.sync(alice, 300)); // Survival uses 200 seconds.
        assertEquals(-200, lobby.sync(alice, 500));
    }

    @Test
    void usedUpTimeIsRemovedAndNeverGoesNegative() {
        MySqlFlyTimeStorage lobby = flyTimes();
        lobby.saveFlyTimes(Map.of(alice, 100));
        MySqlFlyTimeStorage survival = flyTimes();

        lobby.saveFlyTimes(Map.of());
        survival.saveFlyTimes(Map.of(alice, 40));

        assertTrue(stored().isEmpty());
    }

    @Test
    void fullSyncReportsNewAndRemovedPlayers() {
        MySqlFlyTimeStorage lobby = flyTimes();
        lobby.saveFlyTimes(Map.of(alice, 100));
        MySqlFlyTimeStorage survival = flyTimes();
        lobby.saveFlyTimes(Map.of(bob, 50)); // Alice used up, Bob is new.

        assertEquals(Map.of(alice, -100, bob, 50), survival.sync(new HashMap<>(Map.of(alice, 100))));
    }

    @Test
    void aFailedLoadOrSaveNeverWipesStoredTime() {
        flyTimes().saveFlyTimes(Map.of(alice, 300));

        database.setDown(true);
        MySqlFlyTimeStorage restarted = flyTimes(); // Loads nothing.
        restarted.saveFlyTimes(Map.of(bob, 60));
        database.setDown(false);
        restarted.saveFlyTimes(Map.of(bob, 60));

        assertEquals(Map.of(alice, 300, bob, 60), stored());
    }

    @Test
    void aVoucherCanBeClaimedByOnlyOneServer() {
        MySqlVoucherStorage lobby = new MySqlVoucherStorage(database.plugin, database.connect(), database.prefix);
        MySqlVoucherStorage survival = new MySqlVoucherStorage(database.plugin, database.connect(), database.prefix);

        assertTrue(lobby.claim("one"));
        assertFalse(survival.claim("one"));
        survival.saveConsumedVoucherIds(Set.of("two"));
        lobby.saveConsumedVoucherIds(Set.of("one", "three"));
        assertEquals(Set.of("one", "two", "three"), survival.loadConsumedVoucherIds());

        lobby.release("one");
        assertTrue(survival.claim("one"));
    }

    private MySqlUnlockedParticlesStorage trails() {
        MySqlUnlockedParticlesStorage storage =
                new MySqlUnlockedParticlesStorage(database.plugin, database.connect(), database.prefix);
        storage.loadUnlockedParticles();
        storage.loadAutoEquipSettings();
        storage.loadEquippedParticles();
        return storage;
    }

    @Test
    void trailsBoughtOrSelectedOnOneServerSurviveSavesFromAnother() {
        String first = alice.toString();
        String second = bob.toString();
        MySqlUnlockedParticlesStorage lobby = trails();
        MySqlUnlockedParticlesStorage survival = trails();

        lobby.saveUnlockedParticles(Map.of(first, new HashSet<>(Set.of("flame"))));
        lobby.saveEquippedParticles(Map.of(first, Set.of("flame")));
        lobby.saveAutoEquipSettings(Map.of(first, true));
        survival.saveUnlockedParticles(Map.of(second, Set.of("heart")));
        survival.saveEquippedParticles(Map.of(second, Set.of("heart")));
        survival.saveAutoEquipSettings(Map.of(second, false));

        MySqlUnlockedParticlesStorage fresh = trails();
        assertEquals(Map.of(first, Set.of("flame"), second, Set.of("heart")), fresh.loadUnlockedParticles());
        assertEquals(Map.of(first, Set.of("flame"), second, Set.of("heart")), fresh.loadEquippedParticles());
        assertEquals(Map.of(first, true, second, false), fresh.loadAutoEquipSettings());
    }

    @Test
    void changingAndClearingASelectionReplacesOnlyThatPlayers() {
        String id = alice.toString();
        MySqlUnlockedParticlesStorage lobby = trails();
        lobby.saveEquippedParticles(Map.of(id, Set.of("flame")));
        lobby.saveEquippedParticles(Map.of(id, Set.of("heart")));
        assertEquals(Set.of("heart"), trails().loadPlayer(id).equipped());

        lobby.saveEquippedParticles(Map.of());
        assertTrue(trails().loadPlayer(id).equipped().isEmpty());
        assertNull(trails().loadPlayer(id).autoEquip());
    }
}
