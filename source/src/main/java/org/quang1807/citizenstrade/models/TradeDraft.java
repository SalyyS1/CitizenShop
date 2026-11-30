package org.quang1807.citizenstrade.models;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class TradeDraft {
    private TradeDraft() {}

    public static TradeData copy(TradeData source) {
        TradeData copy = new TradeData();
        if (source == null) return copy;
        copy.setRequiredItems(copyItems(source.getRequiredItems()));
        copy.setRewardItems(copyItems(source.getRewardItems()));
        copy.setRequiredMoney(source.getRequiredMoney());
        copy.setRequiredPoints(source.getRequiredPoints());
        copy.setRewardMoney(source.getRewardMoney());
        copy.setRewardPoints(source.getRewardPoints());
        return copy;
    }

    public static TradeData nextTier(TradeData source, int rewardIndex, int replaceIndex) {
        TradeData next = copy(source);
        ItemStack input = source.getRewardItems().get(rewardIndex).clone();
        List<ItemStack> requirements = next.getRequiredItems();
        if (replaceIndex == requirements.size()) requirements.add(input);
        else requirements.set(replaceIndex, input);
        next.getRewardItems().clear();
        next.setRewardMoney(0);
        next.setRewardPoints(0);
        return next;
    }

    public static boolean sameContents(TradeData first, TradeData second) {
        return first.getRequiredItems().equals(second.getRequiredItems())
                && first.getRewardItems().equals(second.getRewardItems())
                && first.getRequiredMoney() == second.getRequiredMoney()
                && first.getRequiredPoints() == second.getRequiredPoints()
                && first.getRewardMoney() == second.getRewardMoney()
                && first.getRewardPoints() == second.getRewardPoints();
    }

    public static String nextId(Set<String> ids) {
        int id = 1;
        while (ids.contains(Integer.toString(id))) id++;
        return Integer.toString(id);
    }

    private static List<ItemStack> copyItems(List<ItemStack> items) {
        List<ItemStack> result = new ArrayList<>(items.size());
        for (ItemStack item : items) result.add(item == null ? null : item.clone());
        return result;
    }
}
