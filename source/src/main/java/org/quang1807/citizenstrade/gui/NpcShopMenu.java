package org.quang1807.citizenstrade.gui;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.ShopPermissions;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;
import org.quang1807.citizenstrade.managers.TradeManager;
import org.quang1807.citizenstrade.models.TradeData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class NpcShopMenu {
    private static final String ROOT = "npc-shop";
    private static final String CONTROLS = ROOT + ".control-panel.";
    private final CitizenShop plugin;
    private final GuiManager views;
    private final GuiItems items;

    NpcShopMenu(CitizenShop plugin, GuiManager views, GuiItems items) {
        this.plugin = plugin;
        this.views = views;
        this.items = items;
    }

    void open(Player player, String npcId, int requestedPage) {
        if (!ShopPermissions.canUse(player)) return;
        Map<String, TradeData> trades = plugin.getTradeDataManager().snapshotTrades().get(npcId);
        if (trades == null || trades.isEmpty()) {
            views.send(player, "shop-no-trades");
            views.closeCurrentManagedView(player);
            return;
        }
        ShopLayout layout = views.layout(player, () -> ShopLayout.load(views.config()));
        if (layout == null) return;
        List<String> ids = NpcAdminMenu.sortedIds(trades);
        int pages = layout.totalPages(ids.size());
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        ActionMenu menu = ActionMenu.create(player.getUniqueId(), views.revision(), false, layout.size,
                views.title(ROOT, "&1&lTrao Đổi"), () -> open(player, npcId, page));
        items.fillDecorative(menu.inventory, ROOT);
        boolean showAvailability = views.config().getBoolean(ROOT + ".arrow-item.show-availability", true);
        TradeManager.PaymentSnapshot payment = showAvailability || layout.playerInfoSlot >= 0
                ? plugin.getTradeManager().snapshot(player) : null;
        ShopAvailability availability = new ShopAvailability(plugin.getConfigManager());
        ItemStack filler = GuiItemTags.markDecoration(items.createConfiguredItem(ROOT + ".empty-trade-slot", "", ""));
        for (int rowIndex = 0; rowIndex < layout.tradesPerPage(); rowIndex++) {
            ShopLayout.TradeRow row = layout.rows.get(rowIndex);
            int index = page * layout.tradesPerPage() + rowIndex;
            if (index < ids.size()) {
                // This detached trade is the one rendered, not a recipe looked up by slot at click time.
                TradeData trade = trades.get(ids.get(index));
                drawTradeRow(menu, trade, row, availability, showAvailability ? payment : null);
                menu.button(row.rewardSlot, items.tradeDisplay(trade), click -> {
                    if (ActionMenu.isExchangeClick(click)) exchange(player, menu, trade, click == ClickType.SHIFT_LEFT);
                });
            } else {
                for (int slot : row.requiredSlots) menu.icon(slot, filler);
                menu.icon(row.arrowSlot, filler);
                menu.icon(row.rewardSlot, filler);
            }
        }
        drawControls(menu, player, npcId, layout, page, pages, payment);
        if (menu.revision != views.revision() || !ShopPermissions.canUse(player)) return;
        plugin.getPlayerShopPage().put(player.getUniqueId(), page);
        player.openInventory(menu.inventory);
    }

    private void drawTradeRow(ActionMenu menu, TradeData trade, ShopLayout.TradeRow row,
                              ShopAvailability availability, TradeManager.PaymentSnapshot payment) {
        List<ItemStack> required = new ArrayList<>();
        if (trade.getRequiredItems() != null) {
            for (ItemStack item : trade.getRequiredItems()) {
                if (TradeEditor.present(item)) required.add(MMOItemsHook.previewTradeItem(item));
            }
        }
        ItemStack money = items.createGoldHead(trade.getRequiredMoney(), 0);
        if (money != null) required.add(money);
        ItemStack points = items.createPointHead(trade.getRequiredPoints());
        if (points != null) required.add(points);
        for (int i = 0; i < row.requiredSlots.size() && i < required.size(); i++) {
            menu.icon(row.requiredSlots.get(i), required.get(i));
        }
        if (row.arrowSlot >= 0) {
            ItemStack arrow = items.createConfiguredItem(ROOT + ".arrow-item", "", "");
            if (payment != null) availability.addLore(arrow, trade, required, payment);
            menu.icon(row.arrowSlot, arrow);
        }
    }

    private void drawControls(ActionMenu menu, Player player, String npcId, ShopLayout layout, int page, int pages,
                              TradeManager.PaymentSnapshot payment) {
        if (page > 0) menu.leftButton(layout.prevSlot, control("prev-page"), () -> open(player, npcId, page - 1));
        else menu.icon(layout.prevSlot, control("placeholder"));
        if (page + 1 < pages) menu.leftButton(layout.nextSlot, control("next-page"), () -> open(player, npcId, page + 1));
        else menu.icon(layout.nextSlot, control("placeholder"));
        if (layout.toggleShown(page)) {
            String root = CONTROLS + "remember-page-toggle";
            boolean on = ShopPagePreference.remembers(plugin, player);
            String state = views.color(views.config().getString(root + (on ? ".state-on" : ".state-off"), on ? "&aBẬT" : "&cTẮT"));
            ItemStack toggle = control("remember-page-toggle");
            NpcAdminMenu.replace(toggle, line -> line.replace("{state}", state));
            menu.leftButton(layout.toggleSlot, toggle, () -> {
                boolean enabled = ShopPagePreference.toggle(plugin, player);
                player.sendMessage(views.color(enabled
                        ? "&aĐã BẬT giữ trang: lần sau mở NPC sẽ về trang bạn đang xem."
                        : "&eĐã TẮT giữ trang: lần sau mở NPC sẽ về trang 1."));
                views.repaint(player, menu, menu.refresh);
            });
        }
        ItemStack pageInfo = control("page-info");
        NpcAdminMenu.replace(pageInfo, line -> line.replace("{current_page}", String.valueOf(page + 1))
                .replace("{total_pages}", String.valueOf(pages)));
        menu.icon(layout.pageInfoSlot, pageInfo);
        if (layout.playerInfoSlot >= 0) menu.icon(layout.playerInfoSlot, playerInfo(player, payment));
        menu.icon(layout.helpSlot, control("help"));
        menu.leftButton(layout.closeSlot, control("close"), player::closeInventory);
    }

    private ItemStack control(String key) {
        return items.createConfiguredItem(CONTROLS + key, "", "");
    }

    private ItemStack playerInfo(Player player, TradeManager.PaymentSnapshot payment) {
        ItemStack item = items.createConfiguredItem(CONTROLS + "player-info", player.getName(), "");
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        if (meta instanceof SkullMeta) ((SkullMeta) meta).setOwningPlayer(player);
        List<String> lore = new ArrayList<>();
        lore.add(" ");
        lore.add(views.message("shop-player-money").replace("{amount}", payment.moneyAvailable ? String.format("%,.0f", payment.balance) : "-"));
        if (payment.pointsAvailable) {
            lore.add(views.message("shop-player-points").replace("{amount}", String.format("%,d", payment.points)));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private void exchange(Player player, ActionMenu menu, TradeData trade, boolean bulk) {
        int times = bulk ? plugin.getTradeManager().calculateMaxTrades(player, trade) : 1;
        // Providers may call back into Bukkit while calculating the maximum.
        if (!views.ready(player, menu, menu.refresh)) return;
        TradeManager.ExchangeStatus status = plugin.getTradeManager().exchange(player, trade, times,
                () -> plugin.isEnabled() && menu.state(player, views.revision()) == ManagedMenu.State.CURRENT);
        String key;
        switch (status) {
            case SUCCESS: key = bulk && times > 1 ? "trade-completed-multiple" : "trade-completed"; break;
            case MISSING_MONEY: key = "trade-insufficient-money-now"; break;
            case MISSING_POINTS: key = "trade-insufficient-points-now"; break;
            case MISSING_ITEMS: key = "trade-insufficient-items"; debugMissingItems(player, trade); break;
            case UNAVAILABLE: key = "trade-payment-unavailable"; break;
            case REWARD_UNAVAILABLE: key = "trade-reward-preparation-failed"; break;
            case SETTLEMENT_FAILED: key = "trade-settlement-failed"; break;
            case STALE_OFFER: views.ready(player, menu, menu.refresh); return;
            case PAYMENT_DECLINED:
            default: key = "trade-payment-declined";
        }
        player.sendMessage(views.message(key).replace("{times}", String.valueOf(times)));
        if (menu.current(player)) {
            if (menu.permitted(player)) views.repaint(player, menu, menu.refresh);
            else views.closeCurrentManagedView(player);
        }
    }

    private void debugMissingItems(Player player, TradeData trade) {
        if (!plugin.getConfigManager().isNBTDebugEnabled()) return;
        for (String line : plugin.getTradeManager().explainMissingItems(player, trade)) {
            plugin.getLogger().info("[ItemMatch] " + player.getName() + ": " + line);
            if (ShopPermissions.canManage(player)) player.sendMessage(ChatColor.GOLD + "[Debug] " + ChatColor.YELLOW + line);
        }
    }
}
