package org.salyvn.citizenstrade.npc;

import java.util.List;

/** One NPC plugin. Keys of different sources never overlap. */
public interface NpcSource {
    /** Plugin name used in console messages. */
    String name();

    /** Whether this source issues the given trades.yml key. */
    boolean owns(String key);

    /** The NPC for a key, or null when it no longer exists. */
    ShopNpc find(String key);

    /** All NPCs, already sorted in display order. */
    List<ShopNpc> all();
}
