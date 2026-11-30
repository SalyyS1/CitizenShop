package org.quang1807.citizenstrade.managers;

import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.quang1807.citizenstrade.config.ConfigManager;
import org.quang1807.citizenstrade.hooks.ExtraStorageHook;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Routes only confirmed, paid rewards, preserving the rest of each stack on partial deposits. */
final class TradeItemRewards {
    private static final int MAX_REWARD_ENTRIES_PER_BATCH = 1024;

    private final Player player;
    private final ExtraStorageHook.Session storage;
    private final ConfigManager config;
    private long stored;
    private long uncertain;
    private boolean dropped;
    private boolean dropUnverified;

    TradeItemRewards(Player player, ExtraStorageHook.Session storage, ConfigManager config) {
        this.player = player;
        this.storage = storage;
        this.config = config;
    }

    static int batchLimit(List<ItemStack> items) {
        long rows = items.stream().filter(ItemPayment::present).count();
        // Each row builds a fresh reward per trade; bound synchronous generation and retained stacks.
        return rows == 0 ? Integer.MAX_VALUE : (int) Math.max(1, MAX_REWARD_ENTRIES_PER_BATCH / rows);
    }

    static List<ItemStack> prepare(List<ItemStack> items, int times) {
        return prepare(items, times, MMOItemsHook::prepareReward);
    }

    static List<ItemStack> prepare(List<ItemStack> items, int times, Function<ItemStack, ItemStack> prepareReward) {
        List<ItemStack> prepared = new ArrayList<>();
        List<ItemStack> rows = new ArrayList<>();
        for (ItemStack item : items) if (ItemPayment.present(item)) rows.add(item);
        if (rows.isEmpty()) return prepared;
        for (int i = 0; i < times; i++) {
            for (ItemStack row : rows) {
                ItemStack reward = prepareReward.apply(row);
                if (!ItemPayment.present(reward)) return null;
                prepared.add(reward);
            }
        }
        return prepared;
    }

    boolean give(List<ItemStack> prepared, Consumer<String> audit) {
        for (int i = 0; i < prepared.size(); i++) {
            if (!player.isOnline()) {
                audit.accept("player disconnected with " + (prepared.size() - i) + " reward entries remaining");
                return false;
            }
            giveStack(prepared.get(i), audit);
        }
        return uncertain == 0 && !dropUnverified;
    }

    void notifyPlayer() {
        if (stored > 0) player.sendMessage(config.getMessage("trade-extra-storage-deposited").replace("{amount}", Long.toString(stored)));
        if (uncertain > 0) player.sendMessage(config.getMessage("trade-extra-storage-pending").replace("{amount}", Long.toString(uncertain)));
        if (dropped) player.sendMessage(config.getMessage("trade-inventory-full"));
    }

    private void giveStack(ItemStack reward, Consumer<String> audit) {
        boolean storageFirst = storage != null && storage.depositBeforeInventory();
        ItemStack toBag = storageFirst ? residualAfterDeposit(reward) : reward;
        if (toBag == null) return;
        for (ItemStack leftover : player.getInventory().addItem(toBag).values()) {
            ItemStack toDrop = !storageFirst && storage != null ? residualAfterDeposit(leftover) : leftover;
            if (toDrop == null) continue;
            Item entity = player.getWorld().dropItemNaturally(player.getLocation(), toDrop);
            // Bukkit may return an entity wrapper even when a plugin cancels the spawn.
            if (entity != null && entity.isValid() && toDrop.equals(entity.getItemStack())) {
                dropped = true;
            } else {
                dropUnverified = true;
                audit.accept("overflow delivery unconfirmed: " + toDrop.getType() + " x" + toDrop.getAmount());
            }
        }
    }

    private ItemStack residualAfterDeposit(ItemStack item) {
        ExtraStorageHook.Deposit result = storage.deposit(item);
        stored += result.stored;
        uncertain += result.uncertain;
        return remainder(item, result);
    }

    private static ItemStack remainder(ItemStack item, ExtraStorageHook.Deposit result) {
        int leftover = item.getAmount() - result.stored - result.uncertain;
        if (leftover <= 0) return null;
        if (leftover == item.getAmount()) return item;
        ItemStack copy = item.clone();
        copy.setAmount(leftover);
        return copy;
    }
}
