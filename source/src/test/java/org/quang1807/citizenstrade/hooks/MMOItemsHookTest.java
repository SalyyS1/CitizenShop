package org.quang1807.citizenstrade.hooks;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.quang1807.citizenstrade.ItemFixtures.item;

class MMOItemsHookTest {
    @Test
    void identifiesTagsWithoutOptionalPluginsInBothLayouts() {
        String[] expected = {"MATERIAL", "11"};
        assertArrayEquals(expected, MMOItemsHook.identify(item(Material.PAPER,
                "{\"minecraft:custom_data\":{MMOITEMS_ITEM_TYPE:'MATERIAL',MMOITEMS_ITEM_ID:'11'}}")));
        assertArrayEquals(expected, MMOItemsHook.identify(item(Material.PAPER,
                "{MMOITEMS_ITEM_TYPE:'MATERIAL',MMOITEMS_ITEM_ID:'11'}")));
        assertNull(MMOItemsHook.identify(item(Material.PAPER,
                "{\"minecraft:custom_name\":{MMOITEMS_ITEM_TYPE:'MATERIAL',MMOITEMS_ITEM_ID:'11'}}")));
    }

    @Test
    void unavailableSupportCannotTurnALinkIntoAStoredReward() {
        ItemStack linked = item(Material.PAPER, "{MMOITEMS_ITEM_TYPE:'MATERIAL',MMOITEMS_ITEM_ID:'11'}");
        assertNull(MMOItemsHook.prepareReward(linked));
        assertNull(MMOItemsHook.reward(linked));
        assertNotSame(linked, MMOItemsHook.previewTradeItem(linked));
    }

    @Test
    void returnsACloneForOrdinaryRewardsButNotForUnreadableItems() {
        ItemStack plain = item(Material.PAPER, "{custom_color:'blue'}");
        plain.setAmount(4);
        ItemStack prepared = MMOItemsHook.prepareReward(plain);
        assertNotSame(plain, prepared);
        assertEquals(Material.PAPER, prepared.getType());
        assertEquals(4, prepared.getAmount());

        ItemStack unreadable = item(Material.PAPER, () -> { throw new IllegalStateException("metadata unavailable"); },
                Collections.emptyList(), () -> false);
        assertNull(MMOItemsHook.prepareReward(unreadable));
        assertNull(MMOItemsHook.prepareReward(item(Material.PAPER, "{MMOITEMS_ITEM_ID:'11'}")));
    }

    @Test
    void successfulGenerationUsesFreshItemAndFailedGenerationDoesNotClone() {
        ItemStack stored = new ItemStack(Material.PAPER, 4);
        ItemStack fresh = new ItemStack(Material.BOOK);
        String[] typeId = {"MATERIAL", "11"};
        ItemStack prepared = MMOItemsHook.buildReward(stored, typeId, (type, id) -> {
            assertEquals("MATERIAL", type);
            assertEquals("11", id);
            return fresh;
        });
        assertSame(fresh, prepared);
        assertEquals(4, prepared.getAmount());
        assertNull(MMOItemsHook.buildReward(stored, typeId, (type, id) -> null));
        assertNull(MMOItemsHook.buildReward(stored, typeId, (type, id) -> new ItemStack(Material.AIR)));
    }
}
