package org.quang1807.citizenstrade.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.gui.ManagedMenu;
import org.quang1807.citizenstrade.gui.TradeEditor;

public class InventoryListener implements Listener {
    private final CitizenShop plugin;

    public InventoryListener(CitizenShop plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof ManagedMenu) || holder instanceof TradeEditor.Menu) return;
        boolean wasCancelled = event.isCancelled();
        event.setCancelled(true);
        if (wasCancelled || !(event.getWhoClicked() instanceof Player)) return;
        ItemStack cursor = event.getCursor();
        if (cursor != null && !cursor.getType().isAir() && cursor.getAmount() > 0) return;
        plugin.getGuiManager().onMenuClick((Player) event.getWhoClicked(), (ManagedMenu) holder,
                event.getRawSlot(), event.getClick());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof ManagedMenu) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof ManagedMenu && event.getPlayer() instanceof Player) {
            plugin.getGuiManager().onMenuClosed((Player) event.getPlayer(), (ManagedMenu) holder);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player) plugin.getGuiManager().cancelPrompt((Player) event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getGuiManager().cancelPrompt(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getGuiManager().cancelPrompt(event.getEntity());
        plugin.getTradeEditor().cancel(event.getEntity());
    }
}
