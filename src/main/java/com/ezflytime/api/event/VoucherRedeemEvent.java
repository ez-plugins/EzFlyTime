package com.ezflytime.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * Called before a voucher is redeemed. Cancelling keeps the voucher in the player's hand.
 */
public class VoucherRedeemEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String voucherId;
    private int durationSeconds;
    private boolean cancelled;

    public VoucherRedeemEvent(Player player, String voucherId, int durationSeconds) {
        super(player);
        this.voucherId = voucherId;
        this.durationSeconds = durationSeconds;
    }

    /** The voucher's key under {@code vouchers:} in {@code config.yml}. */
    public String getVoucherId() {
        return voucherId;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    /** Changes how much time this redemption grants. */
    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = Math.max(0, durationSeconds);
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
