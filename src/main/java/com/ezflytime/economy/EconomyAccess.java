package com.ezflytime.economy;

import org.bukkit.entity.Player;

public interface EconomyAccess {
    double getBalance(Player player);
    String format(double amount);
    String currencyNamePlural();
    boolean withdrawPlayer(Player player, double amount);
}
