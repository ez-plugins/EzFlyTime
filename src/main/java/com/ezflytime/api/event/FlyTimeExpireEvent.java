package com.ezflytime.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * Called when a player's flight time has reached zero, before EzFlyTime ends the flight.
 * A listener that adds time during this event keeps the player flying.
 */
public class FlyTimeExpireEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    public FlyTimeExpireEvent(Player player) {
        super(player);
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
