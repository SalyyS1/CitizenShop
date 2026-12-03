package org.salyvn.citizenstrade.npc;

import org.bukkit.Location;

/** An NPC from any supported NPC plugin, identified by its trades.yml key. */
public final class ShopNpc {
    private final String key;
    private final String name;
    private final Location location;

    public ShopNpc(String key, String name, Location location) {
        this.key = key;
        this.name = name;
        this.location = location == null ? null : location.clone();
    }

    /** The key under trades.yml: a numeric Citizens ID or {@code fancynpcs-<id>}. */
    public String getKey() {
        return key;
    }

    public String getName() {
        return name;
    }

    /** The current location, or null when the NPC is not placed in a loaded world. */
    public Location getLocation() {
        return location == null ? null : location.clone();
    }
}
