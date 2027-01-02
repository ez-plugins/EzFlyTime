package com.ezflytime.storage;

import java.util.Map;
import java.util.UUID;

/**
 * Fly time storage that other servers may write to at the same time. This server's changes are
 * added to the stored values instead of replacing them.
 *
 * <p>The storage remembers the value it last saw for each player. The difference between that value
 * and the one passed in is what happened on this server. Implementations are thread safe; callers
 * that apply the returned changes must hold the storage's monitor while reading their own value,
 * calling {@code sync} and applying the result.
 */
public interface SharedFlyTimeStorage extends FlyTimeStorage {

    /** Whether {@link #loadFlyTimes()} has already run. Loading twice would lose unsaved changes. */
    boolean isLoaded();

    /**
     * Saves one player's local changes and reads the stored value back.
     *
     * @return how many seconds the caller must add to its own value to match the stored one
     */
    int sync(UUID player, int localSeconds);

    /**
     * Saves the local changes of all players and reads every stored value back.
     *
     * @return the seconds to add to each player's local value; unchanged players are left out
     */
    Map<UUID, Integer> sync(Map<UUID, Integer> localSeconds);
}
