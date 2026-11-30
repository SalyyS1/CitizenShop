package org.quang1807.citizenstrade.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;
import org.quang1807.citizenstrade.models.TradeData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin menu opened from the trade edit GUI: MMOItems types -> items of a type (shown exactly as
 * MMOItems generates them, like /mi browse). Clicking an item adds it to the trade being edited:
 * left = required, right = reward, shift = a full stack. Clicking the same item again raises
 * the amount. Texts come from gui.yml "mmoitems-browser".
 */
public final class MMOItemsBrowser implements Listener {
    private static final int SIZE = 54;
    private static final int PER_PAGE = 45;
    private static final int SLOT_BACK = 45;
    private static final int SLOT_PREV = 48;
    private static final int SLOT_INFO = 49;
    private static final int SLOT_NEXT = 50;
    private static final int SLOT_TO_TRADE = 53;

    private final CitizenShop plugin;

    public MMOItemsBrowser(CitizenShop plugin) {
        this.plugin = plugin;
    }

    /** Identifies browser inventories and remembers what each slot holds. */
    private static final class Holder extends TradeEditor.Menu {
        final String type; // null = type list
        final int page;
        final Map<Integer, String> slotValues = new HashMap<>();
        final Map<Integer, Runnable> controls = new HashMap<>();
        Holder(TradeEditor.Session session, String type, int page) {
            super(session);
            this.type = type;
            this.page = page;
        }
    }

    // ---------------------------------------------------------------- opening

    public static void openTypes(CitizenShop plugin, Player player, int page) {
        TradeEditor.Session session = plugin.getTradeEditor().session(player);
        if (!plugin.getTradeEditor().active(player, session)) return;
        List<String> types = MMOItemsHook.getTypes();
        int pages = Math.max(1, (types.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        Holder holder = new Holder(session, null, page);
        Inventory inv = create(plugin, holder, plugin.getConfigManager().getGuiConfig()
                .getString("mmoitems-browser.types-title", "&8MMOItems - Chọn loại"));

        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < types.size(); i++) {
            String type = types.get(page * PER_PAGE + i);
            ItemStack icon = MMOItemsHook.getTypeIcon(type);
            if (icon == null || icon.getType().isAir()) icon = new ItemStack(Material.CHEST);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(color("&a" + MMOItemsHook.getTypeName(type)));
                List<String> lore = new ArrayList<>();
                lore.add(color("&7" + type + " &8(" + MMOItemsHook.getItemIds(type).size() + ")"));
                meta.setLore(lore);
                icon.setItemMeta(meta);
            }
            inv.setItem(i, icon);
            holder.slotValues.put(i, type);
        }
        drawBottomRow(plugin, holder, player, pages);
        if (plugin.getTradeEditor().active(player, session)) player.openInventory(inv);
    }

    public static void openItems(CitizenShop plugin, Player player, String type, int page) {
        TradeEditor.Session session = plugin.getTradeEditor().session(player);
        if (!plugin.getTradeEditor().active(player, session)) return;
        List<String> ids = MMOItemsHook.getItemIds(type);
        int pages = Math.max(1, (ids.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        Holder holder = new Holder(session, type, page);
        Inventory inv = create(plugin, holder, plugin.getConfigManager().getGuiConfig()
                .getString("mmoitems-browser.items-title", "&8MMOItems - {type}")
                .replace("{type}", MMOItemsHook.getTypeName(type)));

        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < ids.size(); i++) {
            String id = ids.get(page * PER_PAGE + i);
            ItemStack item = MMOItemsHook.createPreview(type, id, player); // same as /mi browse
            if (!TradeEditor.present(item)) continue;
            inv.setItem(i, item);
            holder.slotValues.put(i, id);
        }
        drawBottomRow(plugin, holder, player, pages);
        if (plugin.getTradeEditor().active(player, session)) player.openInventory(inv);
    }

    private static Inventory create(CitizenShop plugin, Holder holder, String title) {
        Inventory inv = Bukkit.createInventory(holder, SIZE, color(title));
        holder.inventory = inv;
        return inv;
    }

    private static void drawBottomRow(CitizenShop plugin, Holder holder, Player player, int pages) {
        GuiManager gm = plugin.getGuiManager();
        ItemStack filler = GuiItemTags.markDecoration(gm.createConfiguredItem("mmoitems-browser.filler", "", ""));
        for (int slot = PER_PAGE; slot < SIZE; slot++) holder.inventory.setItem(slot, filler);
        if (holder.type != null) control(gm, holder, SLOT_BACK, "back-to-types", () -> openTypes(plugin, player, 0));
        if (holder.page > 0) control(gm, holder, SLOT_PREV, "prev-page", () -> openPage(plugin, player, holder, -1));
        if (holder.page + 1 < pages) control(gm, holder, SLOT_NEXT, "next-page", () -> openPage(plugin, player, holder, 1));
        ItemStack info = gm.createConfiguredItem("mmoitems-browser.info", "", "");
        NpcAdminMenu.replace(info, line -> line.replace("{current_page}", String.valueOf(holder.page + 1))
                .replace("{total_pages}", String.valueOf(pages)));
        holder.inventory.setItem(SLOT_INFO, info);
        control(gm, holder, SLOT_TO_TRADE, "back-to-trade", () -> plugin.getTradeEditor().show(player, holder.session));
    }

    private static void control(GuiManager gm, Holder holder, int slot, String key, Runnable action) {
        ItemStack icon = gm.createConfiguredItem("mmoitems-browser." + key, "", "");
        holder.inventory.setItem(slot, icon);
        if (TradeEditor.present(icon)) holder.controls.put(slot, action);
    }

    private static void openPage(CitizenShop plugin, Player player, Holder holder, int delta) {
        if (holder.type == null) openTypes(plugin, player, holder.page + delta);
        else openItems(plugin, player, holder.type, holder.page + delta);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder)) return;
        boolean wasCancelled = event.isCancelled();
        event.setCancelled(true);
        if (wasCancelled || !(event.getWhoClicked() instanceof Player) || TradeEditor.present(event.getCursor())) return;
        Holder holder = (Holder) event.getInventory().getHolder();
        int raw = event.getRawSlot();
        if (!holder.isTopSlot(raw)) return;
        Player player = (Player) event.getWhoClicked();
        ClickType click = event.getClick();
        plugin.getTradeEditor().later(player, holder, () -> {
            Runnable control = holder.controls.get(raw);
            if (control != null) {
                if (click == ClickType.LEFT) control.run();
                return;
            }
            String value = holder.slotValues.get(raw);
            if (value == null) return;
            if (holder.type == null) {
                if (click == ClickType.LEFT) openItems(plugin, player, value, 0);
            } else if (click == ClickType.LEFT || click == ClickType.SHIFT_LEFT
                    || click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                addToTrade(player, holder, value, click.isRightClick(), click.isShiftClick());
            }
        });
    }

    private void addToTrade(Player player, Holder menu, String id, boolean reward, boolean fullStack) {
        String type = menu.type;
        ItemStack item = MMOItemsHook.create(type, id);
        if (!menu.current(player) || !plugin.getTradeEditor().active(player, menu.session)) return;
        TradeData trade = menu.session.draft;
        if (item == null) {
            player.sendMessage(color("&cKhông tạo được MMOItem " + type + ":" + id + "."));
            return;
        }
        int add = fullStack ? item.getMaxStackSize() : 1;
        List<ItemStack> list = new ArrayList<>(reward ? trade.getRewardItems() : trade.getRequiredItems());

        // Same MMOItem already in the list: raise its amount (up to a full stack)
        for (ItemStack existing : list) {
            String[] key = MMOItemsHook.getTypeAndId(existing);
            if (key != null && key[0].equalsIgnoreCase(type) && key[1].equalsIgnoreCase(id)
                    && existing.getAmount() < existing.getMaxStackSize()) {
                existing.setAmount(Math.min(existing.getMaxStackSize(), existing.getAmount() + add));
                store(trade, list, reward);
                confirm(player, item, existing.getAmount(), reward);
                return;
            }
        }

        int capacity = menu.session.layout.itemSlots(reward).size();
        if (list.size() >= capacity) {
            player.sendMessage(color("&cĐã đầy ô " + (reward ? "phần thưởng" : "yêu cầu") + " (" + capacity + ")."));
            return;
        }
        item.setAmount(add);
        list.add(item);
        store(trade, list, reward);
        confirm(player, item, add, reward);
    }

    private static void store(TradeData trade, List<ItemStack> list, boolean reward) {
        if (reward) trade.setRewardItems(list);
        else trade.setRequiredItems(list);
    }

    private static void confirm(Player player, ItemStack item, int amount, boolean reward) {
        String name = item.getItemMeta() != null && item.getItemMeta().hasDisplayName()
                ? item.getItemMeta().getDisplayName() : item.getType().name();
        player.sendMessage(color("&aĐã thêm vào " + (reward ? "&6Phần thưởng" : "&eYêu cầu") + "&a: ")
                + name + color(" &7x" + amount));
    }

    private static String color(String text) {
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', text);
    }
}
