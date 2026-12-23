package com.ezflytime.gui;

import com.ezflytime.particles.ParticlesManager;
import com.ezflytime.particles.TrailRegistry;
import com.ezflytime.particles.UnlockedParticlesManager;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.File;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ParticleShopGUITest extends com.ezflytime.command.CommandTestBase {

    private static final int RAINBOW_SLOT = 12; // third trail: row 1, column 3

    private Player player;
    private UUID uuid;
    private UnlockedParticlesManager unlocked;
    private Economy econ;
    private Inventory inventory;
    private ParticleShopGUI gui;

    @BeforeEach
    void setUp() {
        File dataFolder = new File("target/classes");
        dataFolder.mkdirs();
        when(plugin.getDataFolder()).thenReturn(dataFolder);
        when(plugin.getConfig().getString("permissions.particles-shop", "ezflytime.buy")).thenReturn("ezflytime.buy");

        when(plugin.getMessage("messages.particle-unlocked")).thenReturn("TEST-UNLOCKED {particle}");
        when(plugin.getMessage("messages.particle-equipped")).thenReturn("TEST-EQUIPPED {particle}");
        when(plugin.getMessage("messages.particle-unequipped")).thenReturn("TEST-UNEQUIPPED {particle}");
        player = mock(Player.class);
        uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.hasPermission("ezflytime.buy")).thenReturn(true);

        TrailRegistry registry = new TrailRegistry(plugin);
        ParticlesManager pm = mock(ParticlesManager.class);
        when(pm.getTrails()).thenReturn(registry);
        when(serviceRegistry.getParticlesManager()).thenReturn(pm);

        unlocked = mock(UnlockedParticlesManager.class);
        when(serviceRegistry.getUnlockedParticlesManager()).thenReturn(unlocked);

        econ = mock(Economy.class);
        when(econ.format(anyDouble())).thenAnswer(inv -> String.valueOf(inv.getArgument(0, Double.class)));
        when(serviceRegistry.getEconomy()).thenReturn(new com.ezflytime.economy.VaultEconomyAccess(econ));

        inventory = mock(Inventory.class);
        mockedBukkit.when(() -> Bukkit.createInventory(any(InventoryHolder.class), anyInt(), anyString())).thenReturn(inventory);
        mockedBukkit.when(Bukkit::getItemFactory).thenReturn(mock(org.bukkit.inventory.ItemFactory.class));
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        when(scheduler.runTask(any(), any(Runnable.class))).thenAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return mock(BukkitTask.class);
        });
        mockedBukkit.when(Bukkit::getScheduler).thenReturn(scheduler);

        gui = new ParticleShopGUI(plugin);
        gui.open(player);

        ArgumentCaptor<InventoryHolder> holder = ArgumentCaptor.forClass(InventoryHolder.class);
        mockedBukkit.verify(() -> Bukkit.createInventory(holder.capture(), anyInt(), anyString()));
        when(inventory.getHolder()).thenReturn(holder.getValue());
    }

    private InventoryClickEvent clickOn(int slot) {
        InventoryView view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(inventory);
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getView()).thenReturn(view);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getClickedInventory()).thenReturn(inventory);
        when(event.getRawSlot()).thenReturn(slot);
        return event;
    }

    @Test
    void menuIsOpenedForThePlayer() {
        verify(player).openInventory(inventory);
    }

    @Test
    void insufficientFundsDoesNotChargeOrUnlock() {
        when(econ.getBalance(player)).thenReturn(10.0);

        gui.onInventoryClick(clickOn(RAINBOW_SLOT));

        verify(econ, never()).withdrawPlayer(any(Player.class), anyDouble());
        verify(unlocked, never()).unlock(any(UUID.class), anyString());
        verify(player).sendMessage(contains("You need"));
    }

    @Test
    void purchaseChargesUnlocksAndEquips() {
        when(econ.getBalance(player)).thenReturn(1000.0);
        when(econ.withdrawPlayer(player, 500.0))
                .thenReturn(new EconomyResponse(500.0, 500.0, EconomyResponse.ResponseType.SUCCESS, ""));

        gui.onInventoryClick(clickOn(RAINBOW_SLOT));

        verify(econ).withdrawPlayer(player, 500.0);
        verify(unlocked).unlock(uuid, "rainbow");
        verify(unlocked).select(uuid, "rainbow");
        verify(player).sendMessage(contains("TEST-UNLOCKED Rainbow"));
    }

    @Test
    void ownedTrailIsEquippedWithoutPaying() {
        when(unlocked.isUnlocked(uuid, "rainbow")).thenReturn(true);

        gui.onInventoryClick(clickOn(RAINBOW_SLOT));

        verify(econ, never()).withdrawPlayer(any(Player.class), anyDouble());
        verify(unlocked).select(eq(uuid), eq("rainbow"));
        verify(player).sendMessage(contains("TEST-EQUIPPED Rainbow"));
    }

    @Test
    void freeDefaultTrailCanBeUnequipped() {
        // first trail (slot 10) is the free default; nothing selected means it is the active one
        gui.onInventoryClick(clickOn(10));

        verify(unlocked).clearSelection(uuid);
        verify(player).sendMessage(contains("TEST-UNEQUIPPED Cloud Trail"));
    }
}
