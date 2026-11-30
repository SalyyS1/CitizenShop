package org.quang1807.citizenstrade.managers;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TradeItemRewardsTest {
    @Test
    void rejectsWholeBatchIfAnyGenerationFails() {
        ItemStack link = new ItemStack(Material.BRICK, 2);
        AtomicInteger builds = new AtomicInteger();
        List<ItemStack> items = TradeItemRewards.prepare(Collections.singletonList(link), 3,
                row -> builds.incrementAndGet() == 2 ? null : row.clone());

        assertNull(items);
        assertEquals(2, builds.get());
        assertEquals(2, link.getAmount());
    }

    @Test
    void preparesEachRewardForEachExchangeWithoutReusingGeneratedItems() {
        ItemStack link = new ItemStack(Material.BRICK, 2);
        ItemStack other = new ItemStack(Material.EMERALD, 1);
        List<ItemStack> items = TradeItemRewards.prepare(Arrays.asList(link, other), 2, ItemStack::clone);

        assertEquals(4, items.size());
        assertEquals(Material.EMERALD, items.get(1).getType());
        assertEquals(2, items.get(0).getAmount());
        assertNotSame(items.get(0), link);
        assertNotSame(items.get(0), items.get(2));
    }

    @Test
    void currencyOnlyTradesDoNotLoopOrHaveAnItemRewardLimit() {
        List<ItemStack> noItems = Collections.emptyList();
        assertEquals(Integer.MAX_VALUE, TradeItemRewards.batchLimit(noItems));
        assertTrue(TradeItemRewards.prepare(noItems, Integer.MAX_VALUE, row -> fail("No items to generate")).isEmpty());
        assertEquals(512, TradeItemRewards.batchLimit(Arrays.asList(new ItemStack(Material.BRICK), new ItemStack(Material.EMERALD))));
    }
}
