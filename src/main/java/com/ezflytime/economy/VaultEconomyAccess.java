package com.ezflytime.economy;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;

/** Loaded only when a Vault economy provider is available. */
public final class VaultEconomyAccess implements EconomyAccess {
    private final Economy economy;

    public VaultEconomyAccess(Economy economy) {
        this.economy = economy;
    }

    public double getBalance(Player player) { return economy.getBalance(player); }
    public String format(double amount) { return economy.format(amount); }
    public String currencyNamePlural() { return economy.currencyNamePlural(); }
    public boolean withdrawPlayer(Player player, double amount) {
        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }
}
