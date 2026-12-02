package org.quang1807.citizenstrade.gui;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.ShopPermissions;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;
import org.quang1807.citizenstrade.models.TradeData;
import org.quang1807.citizenstrade.models.TradeDraft;

import java.util.*;
import java.util.function.Consumer;

public final class TradeEditor implements Listener {
    public static final String PERMISSION = "citizentrade.admin";
    private final CitizenShop plugin;
    private final TradeEditorTools tools;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public TradeEditor(CitizenShop plugin) {
        this.plugin = plugin;
        this.tools = new TradeEditorTools(this);
    }

    static final class Session {
        final UUID owner;
        final String npcId;
        final String sourceId;
        final EditorLayout layout;
        long revision;
        TradeData original;
        TradeData baseline;
        TradeData draft;
        boolean nextTier;
        boolean prompting;

        Session(UUID owner, String npcId, String sourceId, TradeData original, EditorLayout layout, long revision) {
            this.owner = owner;
            this.npcId = npcId;
            this.sourceId = sourceId;
            this.original = original;
            this.layout = layout;
            this.revision = revision;
            this.baseline = TradeDraft.copy(original);
            this.draft = TradeDraft.copy(original);
        }
    }

    public static class Menu extends ManagedMenu {
        final Session session;

        Menu(Session session) {
            super(session.owner, session.revision, true);
            this.session = session;
        }
    }

    static final class EditorMenu extends ToolMenu {
        EditorMenu(Session session) { super(session); }
    }

    static class ToolMenu extends Menu {
        final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();

        ToolMenu(Session session) { super(session); }

        void button(int slot, ItemStack item, Consumer<ClickType> action) {
            if (!isTopSlot(slot)) return;
            inventory.setItem(slot, item);
            if (action != null && present(item)) actions.put(slot, action);
            else actions.remove(slot);
        }
    }

    public void open(Player player, String npcId, String tradeId) {
        if (!ShopPermissions.canManage(player)) return;
        EditorLayout layout = views().layout(player, () -> new EditorLayout(config()));
        if (layout == null) return;
        cancel(player);
        Session session = new Session(player.getUniqueId(), npcId, tradeId, savedTrade(npcId, tradeId), layout, views().revision());
        sessions.put(player.getUniqueId(), session);
        plugin.getEditingNpc().put(player.getUniqueId(), npcId);
        plugin.getEditingTradeId().put(player.getUniqueId(), tradeId);
        show(player, session);
    }

    Session session(Player player) {
        return sessions.get(player.getUniqueId());
    }

    boolean active(Player player, Session session) {
        return sessionCurrent(player, session) && player.isOnline() && ShopPermissions.canManage(player)
                && session.revision == views().revision();
    }

    private boolean sessionCurrent(Player player, Session session) {
        return session != null && session(player) == session;
    }

    private TradeData savedTrade(String npcId, String tradeId) {
        return plugin.getTradeDataManager().snapshotTrades().getOrDefault(npcId, Collections.emptyMap()).get(tradeId);
    }

    void show(Player player, Session session) {
        if (!active(player, session)) return;
        EditorMenu menu = new EditorMenu(session);
        String title = config().getString("trade-edit.title", "&2Chỉnh sửa giao dịch");
        if (session.nextTier) title = config().getString("trade-edit.next-tier-title", "&2Chỉnh sửa giao dịch · Bậc tiếp theo");
        EditorLayout layout = session.layout;
        menu.inventory = Bukkit.createInventory(menu, layout.size, color(title));
        views().fillDecorative(menu.inventory, "trade-edit");

        drawItems(player, menu, false);
        drawItems(player, menu, true);
        drawCurrency(player, menu, false, false);
        drawCurrency(player, menu, false, true);
        drawCurrency(player, menu, true, false);
        drawCurrency(player, menu, true, true);

        control(menu, "save-button", layout.save, click -> { if (click == ClickType.LEFT) saveAndLeave(player, session); });
        control(menu, "back-button", layout.back, click -> { if (click == ClickType.LEFT) leave(player, session); });
        if (MMOItemsHook.isEnabled()) {
            control(menu, "mmoitems-button", layout.mmoItems, click -> { if (click == ClickType.LEFT) MMOItemsBrowser.openTypes(plugin, player, 0); });
        }
        control(menu, "item-input-help", layout.help, null);
        control(menu, "inspect-button", layout.inspect, click -> { if (click == ClickType.LEFT) tools.inspectRequirements(player, session, 0); });
        if (!session.nextTier && session.original != null && session.baseline.getRewardItems().stream().anyMatch(TradeEditor::present)) {
            control(menu, "next-tier-button", layout.nextTier, click -> { if (click == ClickType.LEFT) tools.startNextTier(player, session); });
        } else if (!session.nextTier && session.original != null) {
            control(menu, "next-tier-unavailable", layout.nextTier, null);
        }
        if (!active(player, session)) return;
        Menu previous = currentMenu(player);
        if (previous != null && previous.session == session) {
            views().repaint(player, previous, () -> player.openInventory(menu.inventory));
        } else {
            player.openInventory(menu.inventory);
        }
        Menu current = currentMenu(player);
        if (sessionCurrent(player, session) && (current == null || current.session != session)) cancel(player);
    }

    private void control(EditorMenu menu, String key, int slot, Consumer<ClickType> action) {
        if (slot >= 0) menu.button(slot, views().createConfiguredItem("trade-edit." + key, "", ""), action);
    }

    private void drawItems(Player player, EditorMenu menu, boolean reward) {
        List<Integer> slots = menu.session.layout.itemSlots(reward);
        List<ItemStack> items = items(menu.session.draft, reward);
        for (int i = 0; i < slots.size() && i < items.size(); i++) {
            ItemStack item = items.get(i);
            if (!present(item)) continue;
            int index = i;
            menu.button(slots.get(i), MMOItemsHook.preview(item, player), click -> {
                if (click == ClickType.RIGHT) {
                    items.remove(index);
                    show(player, menu.session);
                } else if (click == ClickType.LEFT) {
                    prompt(player, menu.session, message("editor-enter-amount"), input -> {
                        int amount = Integer.parseInt(input);
                        if (amount <= 0 || amount > Math.max(item.getMaxStackSize(), item.getAmount())) {
                            throw new NumberFormatException();
                        }
                        item.setAmount(amount);
                    });
                }
            });
        }
    }

    private void drawCurrency(Player player, EditorMenu menu, boolean reward, boolean points) {
        TradeData trade = menu.session.draft;
        int slot = menu.session.layout.currency(reward, points);
        if (slot < 0) return;
        double amount = reward ? trade.getRewardMoney() : trade.getRequiredMoney();
        int pointAmount = reward ? trade.getRewardPoints() : trade.getRequiredPoints();
        ItemStack icon = points ? plugin.getGuiManager().createPointHead(pointAmount)
                : plugin.getGuiManager().createGoldHead(amount, 0);
        if (icon == null) icon = plugin.getGuiManager().createConfiguredItem(
                "trade-edit.add-" + (points ? "points" : "money") + "-item", "", "");
        menu.button(slot, icon, click -> {
            if (click == ClickType.RIGHT) {
                setCurrency(trade, reward, points, "0");
                show(player, menu.session);
            } else if (click == ClickType.LEFT) {
                prompt(player, menu.session, message(points ? "currency-enter-points-amount" : "currency-enter-money-amount"),
                        input -> setCurrency(trade, reward, points, input));
            }
        });
    }

    private static void setCurrency(TradeData trade, boolean reward, boolean points, String input) {
        if (points) {
            int value = Integer.parseInt(input);
            if (value < 0) throw new NumberFormatException();
            if (reward) trade.setRewardPoints(value);
            else trade.setRequiredPoints(value);
        } else {
            double value = Double.parseDouble(input);
            if (!Double.isFinite(value) || value < 0) throw new NumberFormatException();
            if (reward) trade.setRewardMoney(value);
            else trade.setRequiredMoney(value);
        }
    }

    private void prompt(Player player, Session session, String instruction, Consumer<String> input) {
        if (!active(player, session)) return;
        session.prompting = true;
        views().startPrompt(player, session.revision, instruction, text -> {
            if (!active(player, session)) return true;
            if (!text.equalsIgnoreCase("cancel")) {
                try {
                    input.accept(text);
                } catch (NumberFormatException error) {
                    player.sendMessage(message("currency-invalid-number"));
                    return false;
                }
            }
            session.prompting = false;
            show(player, session);
            return true;
        }, () -> views().refreshStale(player, () -> stale(player, session)));
    }

    void insertSample(Player player, Session session, ItemStack sample, boolean reward, boolean fullStack) {
        List<ItemStack> target = items(session.draft, reward);
        if (target.size() >= session.layout.itemSlots(reward).size()) {
            player.sendMessage(message("editor-no-slot"));
            return;
        }
        ItemStack copy = MMOItemsHook.refresh(GuiItemTags.stripTags(sample));
        if (!fullStack) copy.setAmount(1);
        target.add(copy);
        show(player, session);
    }

    boolean save(Player player, Session session) {
        if (!active(player, session)) return false;
        if (npc(session.npcId) == null) {
            player.sendMessage(message("editor-npc-missing"));
            return false;
        }
        TradeData current = savedTrade(session.npcId, session.sourceId);
        if (session.original != null && (current == null || !TradeDraft.sameContents(current, session.baseline))) {
            player.sendMessage(message("editor-conflict"));
            return false;
        }
        TradeData draft = session.draft;
        if (!draft.isValid() || (!draft.getRequiredItems().stream().anyMatch(TradeEditor::present)
                && draft.getRequiredMoney() <= 0 && draft.getRequiredPoints() <= 0)
                || (!draft.getRewardItems().stream().anyMatch(TradeEditor::present)
                && draft.getRewardMoney() <= 0 && draft.getRewardPoints() <= 0)) {
            player.sendMessage(message("editor-invalid"));
            return false;
        }
        String id = session.sourceId;
        if (session.nextTier || session.original == null) {
            id = TradeDraft.nextId(plugin.getNpcTrades().getOrDefault(session.npcId, Collections.emptyMap()).keySet());
        }
        TradeData saved = TradeDraft.copy(session.draft);
        if (!plugin.getTradeDataManager().saveTrade(session.npcId, id, saved)) {
            player.sendMessage(message(plugin.getTradeDataManager().getLoadIssues().isEmpty()
                    ? "editor-save-failed" : "data-issues-trades-read-only"));
            return false;
        }
        session.revision = views().revision();
        if (!session.nextTier && session.original != null) {
            session.original = savedTrade(session.npcId, id);
            session.baseline = TradeDraft.copy(session.original);
        }
        player.sendMessage(message("trade-saved"));
        if (session.nextTier || session.original == null) {
            plugin.getGuiManager().showManagementPageFor(player, session.npcId, id);
        }
        return true;
    }

    private void saveAndLeave(Player player, Session session) {
        if (save(player, session)) leave(player, session);
    }

    void leave(Player player, Session session) {
        cancel(player);
        plugin.getGuiManager().openNpcTradeManagementGUI(player, session.npcId);
    }

    public void cancel(Player player) {
        Session session = sessions.remove(player.getUniqueId());
        if (session == null) return;
        if (session.prompting) views().cancelPrompt(player);
        plugin.getEditingNpc().remove(player.getUniqueId(), session.npcId);
        plugin.getEditingTradeId().remove(player.getUniqueId(), session.sourceId);
    }

    public void cancelAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            cancel(player);
            Menu menu = currentMenu(player);
            if (menu != null) {
                menu.invalidate();
                player.closeInventory();
            }
        }
        sessions.clear();
    }

    private void stale(Player player, Session session) {
        cancel(player);
        views().openNpcTradeManagementGUI(player, session.npcId);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ToolMenu)) return;
        boolean wasCancelled = event.isCancelled();
        event.setCancelled(true);
        ToolMenu menu = (ToolMenu) event.getInventory().getHolder();
        if (wasCancelled || !(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        ClickType click = event.getClick();
        if (click != ClickType.LEFT && click != ClickType.RIGHT && click != ClickType.SHIFT_LEFT && click != ClickType.SHIFT_RIGHT) return;
        if (present(event.getCursor())) return;
        int slot = event.getRawSlot();
        if (menu.isTopSlot(slot)) {
            Consumer<ClickType> action = menu.actions.get(slot);
            later(player, menu, () -> { if (action != null && !click.isShiftClick()) action.accept(click); });
        } else if (slot >= menu.inventory.getSize() && slot < menu.inventory.getSize() + 36
                && event.getClickedInventory() instanceof PlayerInventory
                && player.equals(event.getClickedInventory().getHolder())
                && event.getSlot() >= 0 && event.getSlot() < 36 && present(event.getCurrentItem())) {
            ItemStack sample = event.getCurrentItem().clone();
            if (menu instanceof EditorMenu) {
                later(player, menu, () -> insertSample(player, menu.session, sample, click.isRightClick(), click.isShiftClick()));
            } else if (menu instanceof TradeEditorTools.SampleMenu && click == ClickType.LEFT) {
                TradeEditorTools.SampleMenu sampleMenu = (TradeEditorTools.SampleMenu) menu;
                later(player, menu, () -> tools.showSample(player, sampleMenu.session, sampleMenu.index, sample));
            }
        }
    }

    void later(Player player, Menu menu, Runnable action) {
        views().later(player, menu, () -> sessionCurrent(player, menu.session), () -> stale(player, menu.session), action);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player)) return;
        Player player = (Player) event.getPlayer();
        Session session = session(player);
        InventoryHolder holder = event.getInventory().getHolder();
        if (session != null && (!(holder instanceof Menu) || ((Menu) holder).session != session)) cancel(player);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player) || !(event.getInventory().getHolder() instanceof Menu)
                || !plugin.isEnabled()) return;
        Player player = (Player) event.getPlayer();
        Menu menu = (Menu) event.getInventory().getHolder();
        Bukkit.getScheduler().runTask(plugin, () -> {
            Session session = session(player);
            if (session != menu.session || views().hasPrompt(player) || !player.isOnline()) return;
            Menu next = currentMenu(player);
            if (next == null || next.session != session) cancel(player);
        });
    }

    // InventoryView changed from a class to an interface on newer Minecraft versions.
    private static Menu currentMenu(Player player) {
        InventoryHolder holder = GuiManager.topInventory(player).getHolder();
        return holder instanceof Menu ? (Menu) holder : null;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancel(event.getPlayer());
    }

    GuiManager views() { return plugin.getGuiManager(); }

    FileConfiguration config() { return views().config(); }

    String message(String key) { return plugin.getConfigManager().getMessage(key); }

    String color(String text) { return plugin.getConfigManager().translateColors(text); }

    CitizenShop plugin() { return plugin; }

    static List<ItemStack> items(TradeData trade, boolean reward) {
        return reward ? trade.getRewardItems() : trade.getRequiredItems();
    }

    static boolean present(ItemStack item) {
        if (item == null || item.getAmount() <= 0) return false;
        Material material = item.getType();
        return material != Material.AIR && material != Material.CAVE_AIR && material != Material.VOID_AIR;
    }

    static String itemName(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.hasDisplayName() ? meta.getDisplayName() : item.getType().name();
    }

    static NPC npc(String id) {
        try {
            return CitizensAPI.getNPCRegistry().getById(Integer.parseInt(id));
        } catch (NumberFormatException error) {
            return null;
        }
    }
}
