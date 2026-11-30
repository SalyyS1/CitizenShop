package org.quang1807.citizenstrade.gui;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.quang1807.citizenstrade.CitizenShop;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class GuiManager {
    private static final Method TOP_INVENTORY = findTopInventory();
    private final CitizenShop plugin;
    private final GuiItems items;
    private final NpcAdminMenu admin;
    private final NpcShopMenu shop;
    private final GuiChatPrompts prompts;

    public GuiManager(CitizenShop plugin) {
        this.plugin = plugin;
        items = new GuiItems(plugin);
        admin = new NpcAdminMenu(plugin, this, items);
        shop = new NpcShopMenu(plugin, this, items);
        prompts = new GuiChatPrompts(plugin);
    }

    /** Reject a staged gui.yml if its interactive/display layers overlap or cannot be rendered. */
    public static void validateLayouts(FileConfiguration gui) {
        ShopLayout.load(gui);
        new AdminLayout(gui, false);
        new AdminLayout(gui, true);
        new EditorLayout(gui);
    }

    <T> T layout(Player player, Supplier<T> parser) {
        try {
            return parser.get();
        } catch (IllegalArgumentException error) {
            plugin.getLogger().warning(error.getMessage());
            send(player, "gui-invalid-layout");
            closeCurrentManagedView(player);
            return null;
        }
    }

    public void openNpcSelectionGUI(Player player) {
        admin.selection(player, plugin.getPlayerCurrentPage().getOrDefault(player.getUniqueId(), 0));
    }

    public void openNpcTradeManagementGUI(Player player, String npcId) {
        admin.management(player, npcId, plugin.getPlayerTradeManagementPage().getOrDefault(player.getUniqueId(), 0));
    }

    public void openTradeEditGUI(Player player, String npcId, String tradeId) {
        plugin.getTradeEditor().open(player, npcId, tradeId);
    }

    public void openNpcShopGUI(Player player, String npcId) {
        shop.open(player, npcId, plugin.getPlayerShopPage().getOrDefault(player.getUniqueId(), 0));
    }

    public void reorderTradeIds(Player player, String npcId) {
        admin.reorder(player, npcId);
    }

    void showManagementPageFor(Player player, String npcId, String tradeId) {
        admin.showManagementPageFor(player, npcId, tradeId);
    }

    public void onMenuClick(Player player, ManagedMenu holder, int rawSlot, ClickType click) {
        if (!(holder instanceof ActionMenu) || !holder.isTopSlot(rawSlot)) return;
        ActionMenu menu = (ActionMenu) holder;
        later(player, menu, () -> true, menu.refresh, () -> menu.activate(rawSlot, click));
    }

    // Bukkit forbids changing the viewed inventory in an InventoryClickEvent handler.
    void later(Player player, ManagedMenu menu, BooleanSupplier sessionActive, Runnable stale, Runnable action) {
        if (!plugin.isEnabled() || !menu.current(player) || !sessionActive.getAsBoolean()) return;
        boolean permittedAtClick = menu.permitted(player);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!sessionActive.getAsBoolean() || !ready(player, menu, stale)) return;
            if (permittedAtClick) action.run();
        });
    }

    boolean ready(Player player, ManagedMenu menu, Runnable stale) {
        if (!plugin.isEnabled()) return false;
        switch (menu.state(player, revision())) {
            case CURRENT:
                return true;
            case DENIED:
                closeCurrentManagedView(player);
                return false;
            case STALE:
                repaint(player, menu, () -> refreshStale(player, stale));
                return false;
            default:
                return false;
        }
    }

    void repaint(Player player, ManagedMenu menu, Runnable render) {
        menu.invalidate();
        render.run();
        if (player.isOnline() && topInventory(player).getHolder() == menu) player.closeInventory();
    }

    void refreshStale(Player player, Runnable refresh) {
        send(player, "trade-view-stale");
        refresh.run();
    }

    void closeCurrentManagedView(Player player) {
        InventoryHolder current = topInventory(player).getHolder();
        if (current instanceof ManagedMenu) {
            ((ManagedMenu) current).invalidate();
            player.closeInventory();
        }
    }

    public void onMenuClosed(Player player, ManagedMenu menu) {
        if (menu.owner.equals(player.getUniqueId())) menu.invalidate();
    }

    public void closeManagedViews() {
        prompts.clear();
        if (plugin.getTradeEditor() != null) plugin.getTradeEditor().cancelAll();
        for (Player player : Bukkit.getOnlinePlayers()) closeCurrentManagedView(player);
    }

    void startPrompt(Player player, long revision, String instruction, Predicate<String> input, Runnable stale) {
        prompts.start(player, revision, instruction, input, stale);
    }

    public boolean queueChatReply(Player player, String message) {
        return prompts.queue(player, message);
    }

    public void cancelPrompt(Player player) {
        prompts.cancel(player);
    }

    boolean hasPrompt(Player player) {
        return prompts.has(player);
    }

    long revision() { return plugin.getTradeDataManager().getRevision(); }
    FileConfiguration config() { return plugin.getConfigManager().getGuiConfig(); }
    String title(String section, String fallback) { return color(config().getString(section + ".title", fallback)); }
    String color(String text) { return plugin.getConfigManager().translateColors(text); }
    String message(String key) { return plugin.getConfigManager().getMessage(key); }
    void send(Player player, String key) { player.sendMessage(message(key)); }

    void fillDecorative(Inventory gui, String section) { items.fillDecorative(gui, section); }
    public ItemStack createConfiguredItem(String path, String npcName, String npcId) { return items.createConfiguredItem(path, npcName, npcId); }
    public ItemStack createGoldHead(double money, int points) { return items.createGoldHead(money, points); }
    public ItemStack createPointHead(int points) { return items.createPointHead(points); }

    public void debugPaginationState(Player player, int currentPage, int totalPages) {
        plugin.getLogger().info("Pagination for " + player.getName() + ": " + (currentPage + 1) + "/" + totalPages);
    }

    // InventoryView changed from a class to an interface between supported server versions.
    private static Method findTopInventory() {
        try {
            return InventoryView.class.getMethod("getTopInventory");
        } catch (NoSuchMethodException error) {
            throw new IllegalStateException("Cannot resolve InventoryView#getTopInventory", error);
        }
    }

    public static Inventory topInventory(Player player) {
        try {
            return (Inventory) TOP_INVENTORY.invoke(player.getOpenInventory());
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot read open inventory", error);
        }
    }
}
