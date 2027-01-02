package com.ezflytime.storage;

import java.util.Set;

/**
 * Trail storage shared by several servers. The {@code save...} methods write only what changed on
 * this server since the data was last read or saved.
 */
public interface SharedUnlockedParticlesStorage extends UnlockedParticlesStorage {

    /** One player's stored trails. {@code autoEquip} is null when the player never chose. */
    record PlayerTrails(Set<String> unlocked, Boolean autoEquip, Set<String> equipped) {
    }

    /** Reads one player's trails, or returns null when the storage could not be reached. */
    PlayerTrails loadPlayer(String playerId);

    /** Whether the given local data holds changes that have not reached the storage yet. */
    boolean hasUnsavedChanges(String playerId, PlayerTrails local);

    /** Records that the caller now holds {@code stored}, so it is not written back as a change. */
    void accept(String playerId, PlayerTrails stored);
}
