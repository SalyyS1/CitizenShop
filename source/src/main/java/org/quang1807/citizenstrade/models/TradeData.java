package org.quang1807.citizenstrade.models;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TradeData {
    private final boolean readOnly;
    private List<ItemStack> requiredItems;
    private double requiredMoney;
    private int requiredPoints;
    private List<ItemStack> rewardItems;
    private double rewardMoney;
    private int rewardPoints;

    /** Creates a mutable recipe draft. */
    public TradeData() {
        readOnly = false;
        requiredItems = new ArrayList<>();
        rewardItems = new ArrayList<>();
    }

    private TradeData(TradeData source) {
        readOnly = true;
        requiredItems = copyItems(source.getRequiredItems());
        requiredMoney = source.getRequiredMoney();
        requiredPoints = source.getRequiredPoints();
        rewardItems = copyItems(source.getRewardItems());
        rewardMoney = source.getRewardMoney();
        rewardPoints = source.getRewardPoints();
    }

    /** Returns a detached read-only recipe, or this instance if it is already read-only. */
    public final TradeData frozenCopy() {
        return readOnly ? this : new TradeData(this);
    }

    private static List<ItemStack> copyItems(List<ItemStack> items) {
        List<ItemStack> copy = new ArrayList<>(items.size());
        for (ItemStack item : items) copy.add(item == null ? null : item.clone());
        return copy;
    }

    private void requireDraft() {
        if (readOnly) throw new UnsupportedOperationException("Published trades are read-only; edit a draft instead");
    }

    public List<ItemStack> getRequiredItems() {
        return readOnly ? Collections.unmodifiableList(copyItems(requiredItems)) : requiredItems;
    }

    public void setRequiredItems(List<ItemStack> requiredItems) {
        requireDraft();
        this.requiredItems = requiredItems != null ? requiredItems : new ArrayList<>();
    }

    public double getRequiredMoney() {
        return requiredMoney;
    }

    public void setRequiredMoney(double requiredMoney) {
        requireDraft();
        this.requiredMoney = requiredMoney;
    }

    public int getRequiredPoints() {
        return requiredPoints;
    }

    public void setRequiredPoints(int requiredPoints) {
        requireDraft();
        this.requiredPoints = requiredPoints;
    }

    public List<ItemStack> getRewardItems() {
        return readOnly ? Collections.unmodifiableList(copyItems(rewardItems)) : rewardItems;
    }

    public void setRewardItems(List<ItemStack> rewardItems) {
        requireDraft();
        this.rewardItems = rewardItems != null ? rewardItems : new ArrayList<>();
    }

    public double getRewardMoney() {
        return rewardMoney;
    }

    public void setRewardMoney(double rewardMoney) {
        requireDraft();
        this.rewardMoney = rewardMoney;
    }

    public int getRewardPoints() {
        return rewardPoints;
    }

    public void setRewardPoints(int rewardPoints) {
        requireDraft();
        this.rewardPoints = rewardPoints;
    }

    public boolean hasRequirements() {
        return !requiredItems.isEmpty() || requiredMoney > 0 || requiredPoints > 0;
    }

    public boolean hasRewards() {
        return !rewardItems.isEmpty() || rewardMoney > 0 || rewardPoints > 0;
    }

    public boolean isValid() {
        return hasRequirements() && hasRewards();
    }
}
