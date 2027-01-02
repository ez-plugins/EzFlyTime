package com.ezflytime.gui;

import com.ezflytime.voucher.FlyVoucher;
import com.ezflytime.voucher.VoucherManager;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class VoucherGUIConfirmTest extends com.ezflytime.command.CommandTestBase {

    private static final int BASIC_SLOT = 10; // voucher-gui.yml

    private Player player;
    private Economy econ;
    private FlyVoucher voucher;
    private VoucherGUI gui;
    private Inventory confirmMenu;
    private InventoryHolder holder;

    @BeforeEach
    void setUp() {
        when(plugin.getDataFolder()).thenReturn(new File("target/classes"));
        when(plugin.getConfig()).thenReturn(new YamlConfiguration());

        player = mock(Player.class);
        PlayerInventory playerInventory = mock(PlayerInventory.class);
        when(playerInventory.addItem(any(ItemStack[].class))).thenReturn(new HashMap<>());
        when(player.getInventory()).thenReturn(playerInventory);

        voucher = mock(FlyVoucher.class);
        when(voucher.getId()).thenReturn("basic");
        when(voucher.getDisplayName()).thenReturn("Basic");
        when(voucher.getPrice()).thenReturn(500.0);
        when(voucher.createItems(anyInt())).thenReturn(new ItemStack[0]);
        VoucherManager vouchers = mock(VoucherManager.class);
        when(vouchers.getVoucher("basic")).thenReturn(voucher);
        when(serviceRegistry.getVoucherManager()).thenReturn(vouchers);

        econ = mock(Economy.class);
        when(econ.getBalance(player)).thenReturn(1_000_000.0);
        when(econ.format(anyDouble())).thenReturn("price");
        when(econ.currencyNamePlural()).thenReturn("coins");
        when(econ.withdrawPlayer(eq(player), anyDouble())).thenReturn(
                new EconomyResponse(0, 0, EconomyResponse.ResponseType.SUCCESS, ""));
        when(serviceRegistry.getEconomy()).thenReturn(new com.ezflytime.economy.VaultEconomyAccess(econ));

        confirmMenu = mock(Inventory.class);
        mockedBukkit.when(() -> Bukkit.createInventory(any(InventoryHolder.class), anyInt(), anyString()))
                .thenAnswer(inv -> {
                    holder = inv.getArgument(0);
                    when(confirmMenu.getHolder()).thenReturn(holder);
                    return confirmMenu;
                });
        mockedBukkit.when(Bukkit::getItemFactory).thenReturn(mock(org.bukkit.inventory.ItemFactory.class));
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(scheduler.runTask(any(), any(Runnable.class))).thenAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return mock(BukkitTask.class);
        });
        mockedBukkit.when(Bukkit::getScheduler).thenReturn(scheduler);

        gui = new VoucherGUI(plugin);
    }

    /** Shift-click buys 5 x 500, above the bundled threshold of 1000. */
    private void clickShop(boolean shift) {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        InventoryView view = mock(InventoryView.class);
        when(view.getTitle()).thenReturn("§6§lFlight Shop §7- §eBuy Vouchers");
        when(event.getView()).thenReturn(view);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getRawSlot()).thenReturn(BASIC_SLOT);
        when(event.isShiftClick()).thenReturn(shift);
        gui.onInventoryClick(event);
    }

    private void clickConfirmMenu(int slot) {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getInventory()).thenReturn(confirmMenu);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getRawSlot()).thenReturn(slot);
        gui.onInventoryClick(event);
        verify(event).setCancelled(true);
    }

    @Test
    void expensivePurchaseAsksFirst() {
        clickShop(true);

        verify(player).openInventory(confirmMenu);
        verify(econ, never()).withdrawPlayer(eq(player), anyDouble());
    }

    @Test
    void confirmingChargesOnceEvenWhenDoubleClicked() {
        clickShop(true);
        clickConfirmMenu(VoucherGUI.CONFIRM_SLOT);
        clickConfirmMenu(VoucherGUI.CONFIRM_SLOT);

        verify(econ, times(1)).withdrawPlayer(player, 2500.0);
    }

    @Test
    void cancellingChargesNothing() {
        clickShop(true);
        clickConfirmMenu(VoucherGUI.CANCEL_SLOT);
        clickConfirmMenu(VoucherGUI.CONFIRM_SLOT);

        verify(econ, never()).withdrawPlayer(eq(player), anyDouble());
    }

    @Test
    void changedPriceIsQuotedAgainInsteadOfCharged() {
        clickShop(true);
        when(voucher.getPrice()).thenReturn(900.0);
        clickConfirmMenu(VoucherGUI.CONFIRM_SLOT);

        verify(player, times(2)).openInventory(confirmMenu);
        verify(econ, never()).withdrawPlayer(eq(player), anyDouble());
    }

    @Test
    void cheapPurchaseIsImmediate() {
        clickShop(false);

        verify(econ).withdrawPlayer(player, 500.0);
    }

    @Test
    void bypassPermissionSkipsTheMenu() {
        when(player.hasPermission("ezflytime.buy.bypass")).thenReturn(true);
        clickShop(true);

        verify(econ).withdrawPlayer(player, 2500.0);
    }
}
