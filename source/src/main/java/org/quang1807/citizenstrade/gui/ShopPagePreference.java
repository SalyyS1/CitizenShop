package org.quang1807.citizenstrade.gui;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.quang1807.citizenstrade.CitizenShop;

/**
 * Each player's own "remember last shop page" switch (toggle button in the shop GUI).
 * Stored on the player, so it survives relogs and restarts. Players who never pressed the
 * button use gui.yml npc-shop.remember-last-page.
 */
public final class ShopPagePreference {
    private static NamespacedKey key;

    private ShopPagePreference() {
    }

    public static void init(CitizenShop plugin) {
        key = new NamespacedKey(plugin, "remember_shop_page");
    }

    public static boolean remembers(CitizenShop plugin, Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        Byte value = data.get(key, PersistentDataType.BYTE);
        if (value == null) return plugin.getConfigManager().getGuiConfig().getBoolean("npc-shop.remember-last-page", false);
        return value == 1;
    }

    /** Flips the switch and returns the new state. */
    public static boolean toggle(CitizenShop plugin, Player player) {
        boolean now = !remembers(plugin, player);
        player.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) (now ? 1 : 0));
        return now;
    }
}
