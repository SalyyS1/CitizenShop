package org.quang1807.citizenstrade.gui;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.quang1807.citizenstrade.ShopPermissions;

import java.util.UUID;

/** The owner and catalogue revision that were used to build this particular inventory. */
public abstract class ManagedMenu implements InventoryHolder {
    final UUID owner;
    final long revision;
    private final boolean management;
    Inventory inventory;
    private boolean valid = true;

    ManagedMenu(UUID owner, long revision, boolean management) {
        this.owner = owner;
        this.revision = revision;
        this.management = management;
    }

    @Override
    public final Inventory getInventory() {
        return inventory;
    }

    public final boolean isTopSlot(int rawSlot) {
        return rawSlot >= 0 && rawSlot < inventory.getSize();
    }

    final boolean current(Player player) {
        return valid && owner.equals(player.getUniqueId()) && player.isOnline() && !player.isDead()
                && GuiManager.topInventory(player).getHolder() == this;
    }

    final boolean permitted(Player player) {
        return management ? ShopPermissions.canManage(player) : ShopPermissions.canUse(player);
    }

    enum State { INACTIVE, DENIED, STALE, CURRENT }

    final State state(Player player, long liveRevision) {
        if (!current(player)) return State.INACTIVE;
        if (!permitted(player)) return State.DENIED;
        return revision == liveRevision ? State.CURRENT : State.STALE;
    }

    final void invalidate() {
        valid = false;
    }
}
