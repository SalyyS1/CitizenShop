package de.oliver.fancynpcs.api;

import java.util.Collection;

/** Test double with the FancyNpcs 2.12.1 method shape used by CitizenShop. */
public interface NpcManager {
    Npc getNpcById(String id);

    Collection<Npc> getAllNpcs();
}
