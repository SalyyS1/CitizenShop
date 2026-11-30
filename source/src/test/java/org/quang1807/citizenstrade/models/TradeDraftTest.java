package org.quang1807.citizenstrade.models;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class TradeDraftTest {
    @Test
    void copiesSelectedRewardAndOtherCostsWithoutSharingStacks() {
        TradeData source = recipe();
        TradeData next = TradeDraft.nextTier(source, 1, 0);

        assertEquals(Material.DIAMOND_HELMET, next.getRequiredItems().get(0).getType());
        assertEquals(2, next.getRequiredItems().get(0).getAmount());
        assertEquals(Material.BRICK, next.getRequiredItems().get(1).getType());
        assertEquals(1200.0, next.getRequiredMoney());
        assertEquals(8, next.getRequiredPoints());
        assertFalse(next.hasRewards());
        next.getRequiredItems().get(0).setAmount(1);
        next.getRequiredItems().get(1).setAmount(4);
        assertEquals(Material.IRON_HELMET, source.getRequiredItems().get(0).getType());
        assertEquals(2, source.getRewardItems().get(1).getAmount());
        assertEquals(18, source.getRequiredItems().get(1).getAmount());
    }

    @Test
    void appendsAChosenRewardWhenNoRequirementIsReplaced() {
        TradeData next = TradeDraft.nextTier(recipe(), 0, 2);
        assertEquals(Material.IRON_HELMET, next.getRequiredItems().get(0).getType());
        assertEquals(Material.BRICK, next.getRequiredItems().get(1).getType());
        assertEquals(Material.GOLD_INGOT, next.getRequiredItems().get(2).getType());
    }

    @Test
    void allocatesIdsFromTheLatestSavedTrades() {
        Set<String> ids = new HashSet<>(Arrays.asList("1", "3"));
        assertEquals("2", TradeDraft.nextId(ids));
        ids.add("2");
        assertEquals("4", TradeDraft.nextId(ids));
    }

    private TradeData recipe() {
        TradeData trade = new TradeData();
        trade.setRequiredMoney(1200);
        trade.setRequiredPoints(8);
        trade.setRewardMoney(20);
        trade.setRewardPoints(2);
        trade.setRequiredItems(Arrays.asList(new ItemStack(Material.IRON_HELMET), new ItemStack(Material.BRICK, 18)));
        trade.setRewardItems(Arrays.asList(new ItemStack(Material.GOLD_INGOT, 3), new ItemStack(Material.DIAMOND_HELMET, 2)));
        return trade;
    }
}
