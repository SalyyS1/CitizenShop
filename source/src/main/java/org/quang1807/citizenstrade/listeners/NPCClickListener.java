package org.quang1807.citizenstrade.listeners;

import net.citizensnpcs.api.event.NPCLeftClickEvent;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.ShopPermissions;
import org.quang1807.citizenstrade.models.TradeData;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Map;

public class NPCClickListener implements Listener {
    private final CitizenShop plugin;

    public NPCClickListener(CitizenShop plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNPCLeftClick(NPCLeftClickEvent event) {
        Player player = event.getClicker();
        if (!player.isSneaking() || !ShopPermissions.canManage(player)) return;

        String npcId = String.valueOf(event.getNPC().getId());
        Map<String, TradeData> trades = plugin.getNpcTrades().get(npcId);
        if (trades == null || trades.isEmpty()) return;

        event.setCancelled(true);
        plugin.getPlayerTradeManagementPage().remove(player.getUniqueId());
        plugin.getGuiManager().openNpcTradeManagementGUI(player, npcId);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onNPCRightClick(NPCRightClickEvent event) {
        if (event.isCancelled()) return;

        Player player = event.getClicker();
        String npcId = String.valueOf(event.getNPC().getId());


        Map<String, TradeData> npcTradeMap = plugin.getNpcTrades().get(npcId);

        if (npcTradeMap != null && !npcTradeMap.isEmpty()) {
            event.setCancelled(true);
            if (!ShopPermissions.canUse(player)) {
                player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
                return;
            }

            // Start on page 1 unless this player turned on "remember page" (button in the shop)
            if (!org.quang1807.citizenstrade.gui.ShopPagePreference.remembers(plugin, player)) {
                plugin.getPlayerShopPage().remove(player.getUniqueId());
            }
            plugin.getGuiManager().openNpcShopGUI(player, npcId);
        }
    }
}
