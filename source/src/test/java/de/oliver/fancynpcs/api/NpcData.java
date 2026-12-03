package de.oliver.fancynpcs.api;

import org.bukkit.Location;

/** Test double with the FancyNpcs 2.12.1 getters used by CitizenShop. */
public class NpcData {
    private final String id;
    private final String name;
    private final Location location;

    public NpcData(String id, String name, Location location) {
        this.id = id;
        this.name = name;
        this.location = location;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location;
    }
}
