package org.quang1807.citizenstrade;

import org.bukkit.entity.Player;

/** Shared permissions for commands, NPC shortcuts and open menus. */
public final class ShopPermissions {
    private ShopPermissions() {}

    public static boolean canManage(Player player) {
        return player.hasPermission("citizenshop.admin");
    }

    public static boolean canReload(Player player) {
        return player.hasPermission("citizenshop.reload");
    }

    public static boolean canUse(Player player) {
        // Both nodes default to true, so either spelling can explicitly deny shop access.
        return player.hasPermission("citizenshop.use") && player.hasPermission("citizentrade.use");
    }
}
