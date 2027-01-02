package com.ezflytime.api.event;

import com.ezflytime.api.FlyTimeCause;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * Called before flight time is granted, set or removed. It is not called for the
 * once-per-second countdown.
 */
public class FlyTimeChangeEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final int oldSeconds;
    private final FlyTimeCause cause;
    private int newSeconds;
    private boolean cancelled;

    public FlyTimeChangeEvent(Player player, int oldSeconds, int newSeconds, FlyTimeCause cause) {
        super(player);
        this.oldSeconds = oldSeconds;
        this.newSeconds = newSeconds;
        this.cause = cause;
    }

    public int getOldSeconds() {
        return oldSeconds;
    }

    public int getNewSeconds() {
        return newSeconds;
    }

    /** Changes the resulting total. Negative values become 0. */
    public void setNewSeconds(int newSeconds) {
        this.newSeconds = Math.max(0, newSeconds);
    }

    public FlyTimeCause getCause() {
        return cause;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
