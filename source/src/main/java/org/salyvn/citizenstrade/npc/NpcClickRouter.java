package org.salyvn.citizenstrade.npc;

import org.bukkit.entity.Player;
import org.salyvn.citizenstrade.CitizenShop;
import org.salyvn.citizenstrade.ShopPermissions;
import org.salyvn.citizenstrade.gui.ShopPagePreference;
import org.salyvn.citizenstrade.models.TradeData;

import java.util.Map;

/** Shared click behavior for every NPC plugin. A true result means the caller must cancel the click. */
public final class NpcClickRouter {
    private final CitizenShop plugin;

    public NpcClickRouter(CitizenShop plugin) {
        this.plugin = plugin;
    }

    /** Sneak + left click by an admin opens trade management for an NPC that already has trades. */
    public boolean leftClick(Player player, String npcKey) {
        if (!player.isSneaking() || !ShopPermissions.canManage(player) || !hasTrades(npcKey)) return false;
        plugin.getPlayerTradeManagementPage().remove(player.getUniqueId());
        plugin.getGuiManager().openNpcTradeManagementGUI(player, npcKey);
        return true;
    }

    /** Right click opens the shop of an NPC that has trades. */
    public boolean rightClick(Player player, String npcKey) {
        if (!hasTrades(npcKey)) return false;
        if (!ShopPermissions.canUse(player)) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }
        // Start on page 1 unless this player turned on "remember page" (button in the shop).
        if (!ShopPagePreference.remembers(plugin, player)) plugin.getPlayerShopPage().remove(player.getUniqueId());
        plugin.getGuiManager().openNpcShopGUI(player, npcKey);
        return true;
    }

    private boolean hasTrades(String npcKey) {
        Map<String, TradeData> trades = plugin.getNpcTrades().get(npcKey);
        return trades != null && !trades.isEmpty();
    }
}
