package org.quang1807.citizenstrade.gui;

import org.bukkit.Bukkit;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Records the action and icon together; click dispatch never reconstructs either from config. */
final class ActionMenu extends ManagedMenu {
    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();
    final Runnable refresh;

    ActionMenu(UUID owner, long revision, boolean management, Runnable refresh) {
        super(owner, revision, management);
        this.refresh = refresh;
    }

    static ActionMenu create(UUID owner, long revision, boolean management, int size, String title, Runnable refresh) {
        ActionMenu menu = new ActionMenu(owner, revision, management, refresh);
        menu.inventory = Bukkit.createInventory(menu, size, title);
        return menu;
    }

    void icon(int slot, ItemStack item) {
        button(slot, item, null);
    }

    void leftButton(int slot, ItemStack item, Runnable action) {
        button(slot, item, click -> { if (click == ClickType.LEFT) action.run(); });
    }

    void button(int slot, ItemStack item, Consumer<ClickType> action) {
        if (!isTopSlot(slot)) return;
        inventory.setItem(slot, item);
        if (action != null && TradeEditor.present(item)) actions.put(slot, action);
        else actions.remove(slot);
    }

    void activate(int slot, ClickType click) {
        Consumer<ClickType> action = actions.get(slot);
        if (action != null) action.accept(click);
    }

    static boolean isExchangeClick(ClickType click) {
        return click == ClickType.LEFT || click == ClickType.SHIFT_LEFT;
    }
}
