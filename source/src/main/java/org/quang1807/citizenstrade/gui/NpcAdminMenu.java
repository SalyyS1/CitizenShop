package org.quang1807.citizenstrade.gui;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.ShopPermissions;
import org.quang1807.citizenstrade.config.TradeDataManager;
import org.quang1807.citizenstrade.models.TradeData;
import org.quang1807.citizenstrade.models.TradeDraft;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

final class NpcAdminMenu {
    private static final String SELECTION = "npc-selection";
    private static final String MANAGEMENT = "npc-trade-management";
    private final CitizenShop plugin;
    private final GuiManager views;
    private final GuiItems items;

    NpcAdminMenu(CitizenShop plugin, GuiManager views, GuiItems items) {
        this.plugin = plugin;
        this.views = views;
        this.items = items;
    }

    void selection(Player player, int requestedPage) {
        if (!ShopPermissions.canManage(player)) return;
        AdminLayout layout = views.layout(player, () -> new AdminLayout(views.config(), false));
        if (layout == null) return;
        NPCRegistry registry = CitizensAPI.getNPCRegistry();
        if (registry == null) {
            views.send(player, "error-loading-npcs");
            return;
        }
        List<NPC> npcs = new ArrayList<>();
        for (NPC npc : registry) if (npc != null && npc.getName() != null) npcs.add(npc);
        if (npcs.isEmpty()) {
            views.send(player, "no-npcs-found");
            return;
        }
        npcs.sort(Comparator.comparingInt(NPC::getId));
        int page = layout.page(requestedPage, npcs.size());
        ActionMenu menu = ActionMenu.create(player.getUniqueId(), views.revision(), true, layout.size,
                views.title(SELECTION, "&9&lChọn NPC để chỉnh sửa"), () -> selection(player, page));
        items.fillDecorative(menu.inventory, SELECTION);
        Map<String, Map<String, TradeData>> catalog = data().snapshotTrades();
        int start = page * layout.entries.size();
        int end = Math.min(start + layout.entries.size(), npcs.size());
        for (int i = start; i < end; i++) {
            NPC npc = npcs.get(i);
            String id = String.valueOf(npc.getId());
            int trades = catalog.getOrDefault(id, Collections.emptyMap()).size();
            String statusPath = SELECTION + ".status." + (trades == 0 ? "not-configured" : "configured");
            String status = views.color(views.config().getString(statusPath,
                    trades == 0 ? "&c✗ Chưa cấu hình" : "&a✓ Đã cấu hình"));
            ItemStack icon = items.createConfiguredItem(SELECTION + ".npc-item", npc.getName(), id);
            replace(icon, line -> line.replace("{trade_count}", String.valueOf(trades)).replace("{status}", status));
            menu.leftButton(layout.entries.get(i - start), icon, () -> {
                NPCRegistry current = CitizensAPI.getNPCRegistry();
                if (current != null && current.getById(npc.getId()) == npc) management(player, id, 0);
                else selection(player, page);
            });
        }
        pagination(menu, layout, SELECTION, page, layout.pages(npcs.size()),
                "page-info-item", line -> line.replace("{total_npcs}", String.valueOf(npcs.size())),
                () -> selection(player, page - 1), () -> selection(player, page + 1));
        plugin.getPlayerCurrentPage().put(player.getUniqueId(), page);
        player.openInventory(menu.inventory);
    }

    void management(Player player, String npcId, int requestedPage) {
        if (!ShopPermissions.canManage(player)) return;
        AdminLayout layout = views.layout(player, () -> new AdminLayout(views.config(), true));
        if (layout == null) return;
        Map<String, TradeData> trades = data().snapshotTrades().getOrDefault(npcId, Collections.emptyMap());
        List<String> ids = sortedIds(trades);
        int page = layout.page(requestedPage, ids.size());
        ActionMenu menu = ActionMenu.create(player.getUniqueId(), views.revision(), true, layout.size,
                views.title(MANAGEMENT, "&6&lQuản lý: {npc_id}").replace("{npc_id}", npcId),
                () -> management(player, npcId, page));
        items.fillDecorative(menu.inventory, MANAGEMENT);
        int start = page * layout.entries.size();
        int end = Math.min(start + layout.entries.size(), ids.size());
        for (int i = start; i < end; i++) {
            String id = ids.get(i);
            ItemStack item = items.tradeDisplay(trades.get(id));
            addLore(item, "", "&7Trade ID: &f" + id, "&7Position: &f" + (i + 1) + "&7/&f" + ids.size(), "",
                    "&e&lClick trái: &7Chỉnh sửa", "&c&lClick phải: &7Xóa trade", "&b&lShift + Click trái: &7Đổi ID");
            menu.button(layout.entries.get(i - start), item, click -> {
                if (click == ClickType.LEFT) views.openTradeEditGUI(player, npcId, id);
                else if (click == ClickType.RIGHT) delete(player, npcId, id, menu.refresh);
                else if (click == ClickType.SHIFT_LEFT) rename(player, menu, npcId, id);
            });
        }
        String nextId = TradeDraft.nextId(trades.keySet());
        ItemStack add = items.createConfiguredItem(MANAGEMENT + ".add-button", "", "");
        addLore(add, "", "&7ID mới sẽ là: &f" + nextId);
        menu.leftButton(layout.add, add, () -> views.openTradeEditGUI(player, npcId, nextId));
        menu.leftButton(layout.back, items.createConfiguredItem(MANAGEMENT + ".back-button", "", ""),
                () -> views.openNpcSelectionGUI(player));
        menu.leftButton(layout.reorder, items.createConfiguredItem(MANAGEMENT + ".reorder-button", "", ""),
                () -> reorder(player, npcId));
        pagination(menu, layout, MANAGEMENT, page, layout.pages(ids.size()), "page-info",
                line -> line.replace("{total_trades}", String.valueOf(ids.size()))
                        .replace("{page_trades}", String.valueOf(end - start)),
                () -> management(player, npcId, page - 1), () -> management(player, npcId, page + 1));
        plugin.getPlayerTradeManagementPage().put(player.getUniqueId(), page);
        player.openInventory(menu.inventory);
    }

    private void pagination(ActionMenu menu, AdminLayout layout, String section, int page, int pages,
                            String infoKey, UnaryOperator<String> substitutions, Runnable previous, Runnable next) {
        String base = section + ".pagination.";
        if (page > 0) menu.leftButton(layout.previous, items.createConfiguredItem(base + "prev-button", "", ""), previous);
        if (page + 1 < pages) menu.leftButton(layout.next, items.createConfiguredItem(base + "next-button", "", ""), next);
        ItemStack info = items.createConfiguredItem(base + infoKey, "", "");
        replace(info, line -> substitutions.apply(line.replace("{current_page}", String.valueOf(page + 1))
                .replace("{total_pages}", String.valueOf(pages))));
        menu.icon(layout.pageInfo, info);
    }

    private void delete(Player player, String npcId, String id, Runnable refresh) {
        Map<String, Map<String, TradeData>> catalog = data().snapshotTrades();
        Map<String, TradeData> trades = catalog.get(npcId);
        if (trades == null || trades.remove(id) == null) {
            views.send(player, "trade-view-stale");
            refresh.run();
            return;
        }
        if (trades.isEmpty()) catalog.remove(npcId);
        if (!commit(player, catalog)) return;
        views.send(player, "trade-deleted");
        refresh.run();
    }

    private void rename(Player player, ActionMenu menu, String npcId, String oldId) {
        views.startPrompt(player, menu.revision,
                views.color("&eĐổi ID trade &f" + oldId + "&e: nhập số nguyên dương hoặc 'cancel'."), input -> {
                    if (input.equalsIgnoreCase("cancel")) {
                        views.send(player, "currency-cancelled");
                        menu.refresh.run();
                        return true;
                    }
                    int newId;
                    try {
                        newId = Integer.parseInt(input);
                        if (newId <= 0) throw new NumberFormatException();
                    } catch (NumberFormatException error) {
                        player.sendMessage(views.color("&cID phải là số nguyên dương. Thử lại hoặc gõ 'cancel'."));
                        return false;
                    }
                    return rename(player, npcId, oldId, String.valueOf(newId), menu.refresh);
                }, () -> views.refreshStale(player, menu.refresh));
    }

    private boolean rename(Player player, String npcId, String oldId, String newId, Runnable refresh) {
        Map<String, Map<String, TradeData>> catalog = data().snapshotTrades();
        Map<String, TradeData> trades = catalog.get(npcId);
        if (trades == null || !trades.containsKey(oldId)) {
            views.refreshStale(player, refresh);
            return true;
        }
        if (newId.equals(oldId)) {
            player.sendMessage(views.color("&7ID không thay đổi."));
            refresh.run();
            return true;
        }
        if (trades.containsKey(newId)) {
            player.sendMessage(views.color("&cID &f" + newId + " &cđã tồn tại. Chọn ID khác hoặc gõ 'cancel'."));
            return false;
        }
        trades.put(newId, trades.remove(oldId));
        if (!commit(player, catalog)) return false;
        player.sendMessage(views.color("&aĐã đổi ID trade từ &f" + oldId + " &athành &f" + newId));
        showManagementPageFor(player, npcId, newId);
        views.openNpcTradeManagementGUI(player, npcId);
        return true;
    }

    void reorder(Player player, String npcId) {
        if (!ShopPermissions.canManage(player)) return;
        Map<String, Map<String, TradeData>> catalog = data().snapshotTrades();
        Map<String, TradeData> trades = catalog.get(npcId);
        if (trades == null || trades.isEmpty()) {
            player.sendMessage(views.color("&cKhông có trade nào để sắp xếp!"));
            return;
        }
        Map<String, TradeData> reordered = new LinkedHashMap<>();
        for (String oldId : sortedIds(trades)) reordered.put(String.valueOf(reordered.size() + 1), trades.get(oldId));
        catalog.put(npcId, reordered);
        if (!commit(player, catalog)) return;
        player.sendMessage(views.color("&aĐã sắp xếp lại " + reordered.size() + " trades với ID từ 1 đến " + reordered.size()));
        management(player, npcId, 0);
    }

    private boolean commit(Player player, Map<String, Map<String, TradeData>> catalog) {
        if (data().commitTrades(catalog)) return true;
        views.send(player, data().getLoadIssues().isEmpty() ? "trade-change-save-failed" : "data-issues-trades-read-only");
        return false;
    }

    void showManagementPageFor(Player player, String npcId, String tradeId) {
        AdminLayout layout = new AdminLayout(views.config(), true);
        List<String> ids = sortedIds(data().snapshotTrades().getOrDefault(npcId, Collections.emptyMap()));
        plugin.getPlayerTradeManagementPage().put(player.getUniqueId(), Math.max(0, ids.indexOf(tradeId)) / layout.entries.size());
    }

    static List<String> sortedIds(Map<String, TradeData> trades) {
        List<String> ids = new ArrayList<>(trades.keySet());
        ids.sort(Comparator.comparing(NpcAdminMenu::numericPart, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(String.CASE_INSENSITIVE_ORDER).thenComparing(Comparator.naturalOrder()));
        return ids;
    }

    private static BigInteger numericPart(String id) {
        String digits = id.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? null : new BigInteger(digits);
    }

    private TradeDataManager data() {
        return plugin.getTradeDataManager();
    }

    private void addLore(ItemStack item, String... lines) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        for (String line : lines) lore.add(views.color(line));
        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    static void replace(ItemStack item, UnaryOperator<String> substitute) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        if (meta.hasDisplayName()) meta.setDisplayName(substitute.apply(meta.getDisplayName()));
        if (meta.hasLore()) {
            List<String> lore = new ArrayList<>();
            for (String line : meta.getLore()) lore.add(substitute.apply(line));
            meta.setLore(lore);
        }
        item.setItemMeta(meta);
    }
}
