package org.quang1807.citizenstrade.gui;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.quang1807.citizenstrade.CitizenShop;

/**
 * Hidden tags on items the plugin itself puts into its GUIs.
 *
 * DECORATION  - background/border panes; never saved as trade items.
 * STORED_COPY - a trade item displayed in the edit GUI; picking it up deletes it from the
 *               trade instead of handing the admin a free copy. Stripped before saving.
 *
 * Using explicit tags (instead of guessing by material or name) means real items such as
 * glass panes or custom heads can be used in trades without being silently dropped.
 */
public final class GuiItemTags {
    private static NamespacedKey decorationKey;
    private static NamespacedKey storedCopyKey;

    private GuiItemTags() {
    }

    public static void init(CitizenShop plugin) {
        decorationKey = new NamespacedKey(plugin, "gui_decoration");
        storedCopyKey = new NamespacedKey(plugin, "gui_stored_copy");
    }

    public static ItemStack markDecoration(ItemStack item) {
        return mark(item, decorationKey);
    }

    public static boolean isDecoration(ItemStack item) {
        return has(item, decorationKey);
    }

    /** Returns a tagged copy of a stored trade item for display in the edit GUI. */
    public static ItemStack markStoredCopy(ItemStack item) {
        return item == null ? null : mark(item.clone(), storedCopyKey);
    }

    public static boolean isStoredCopy(ItemStack item) {
        return has(item, storedCopyKey);
    }

    /** Returns a copy without any plugin GUI tags, ready to be saved in a trade. */
    public static ItemStack stripTags(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return item == null ? null : item.clone();
        ItemStack copy = item.clone();
        ItemMeta meta = copy.getItemMeta();
        meta.getPersistentDataContainer().remove(decorationKey);
        meta.getPersistentDataContainer().remove(storedCopyKey);
        copy.setItemMeta(meta);
        return copy;
    }

    private static ItemStack mark(ItemStack item, NamespacedKey key) {
        if (item == null) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private static boolean has(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }
}
