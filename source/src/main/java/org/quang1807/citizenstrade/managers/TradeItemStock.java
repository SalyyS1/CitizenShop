package org.quang1807.citizenstrade.managers;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.quang1807.citizenstrade.hooks.ExtraStorageHook;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/** One snapshot of payable inventory slots followed by eligible ExtraStorage keys. */
final class TradeItemStock {
    static final long DECLINED = -1;
    static final long UNVERIFIED = -2;
    final ItemStack[] items;
    private final long[] quantities;
    private final int inventorySlots;
    private final ExtraStorageHook.Session storage;
    private final List<ExtraStorageHook.Stock> stock;

    TradeItemStock(Player player, ExtraStorageHook.Session storage, boolean readItems) {
        this.storage = storage;
        ItemStack[] bag = readItems ? player.getInventory().getStorageContents() : new ItemStack[0];
        inventorySlots = bag.length;
        stock = readItems && storage != null ? storage.stock() : Collections.emptyList();
        items = Arrays.copyOf(bag, bag.length + stock.size());
        quantities = new long[items.length];
        for (int i = 0; i < bag.length; i++) {
            if (!ItemPayment.present(bag[i])) continue;
            items[i] = bag[i].clone();
            quantities[i] = bag[i].getAmount();
        }
        for (int i = 0; i < stock.size(); i++) {
            items[inventorySlots + i] = stock.get(i).item;
            quantities[inventorySlots + i] = stock.get(i).amount;
        }
    }

    ItemPayment forCosts(List<ItemStack> costs, TradeItemMatcher matcher) {
        return new ItemPayment(items, quantities, inventorySlots, costs, matcher::matches);
    }

    /** Confirmed storage units taken, or one of the negative refusal/rollback statuses. */
    long consume(Player player, ItemPayment.Plan plan, Logger logger) {
        PlayerInventory inventory = player.getInventory();
        if (!unchanged(inventory.getStorageContents(), plan)) return DECLINED;
        List<ExtraStorageHook.Debit> debits = new ArrayList<>();
        long storageTotal = 0;
        for (int i = 0; i < stock.size(); i++) {
            long amount = plan.taken[inventorySlots + i];
            if (amount == 0) continue;
            debits.add(new ExtraStorageHook.Debit(stock.get(i), amount));
            storageTotal = storageTotal > Long.MAX_VALUE - amount ? Long.MAX_VALUE : storageTotal + amount;
        }
        if (!debits.isEmpty()) {
            ExtraStorageHook.Withdrawal withdrawal = storage.withdrawChecked(debits);
            if (withdrawal == ExtraStorageHook.Withdrawal.DECLINED) return DECLINED;
            if (withdrawal == ExtraStorageHook.Withdrawal.UNVERIFIED) return UNVERIFIED;
        }
        ItemStack[] changes = new ItemStack[inventorySlots];
        int lastAttempted = -1;
        try {
            if (!unchanged(inventory.getStorageContents(), plan)) {
                return debits.isEmpty() || storage.restoreChecked(debits) ? DECLINED : UNVERIFIED;
            }
            for (int i = 0; i < inventorySlots; i++) {
                if (plan.taken[i] == 0) continue;
                if (!same(items[i], inventory.getItem(i))) throw new IllegalStateException("Inventory changed at slot " + i);
                int amount = (int) (quantities[i] - plan.taken[i]);
                if (amount > 0) {
                    changes[i] = items[i].clone();
                    changes[i].setAmount(amount);
                }
                lastAttempted = i;
                inventory.setItem(i, changes[i]);
                if (!same(changes[i], inventory.getItem(i))) {
                    throw new IllegalStateException("Could not verify inventory slot " + i);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            logger.log(Level.SEVERE, "Could not complete inventory payment for " + player.getUniqueId(), e);
            boolean inventoryRestored = restoreInventory(inventory, plan, changes, lastAttempted, logger);
            boolean storageRestored = debits.isEmpty() || storage.restoreChecked(debits);
            return inventoryRestored && storageRestored ? DECLINED : UNVERIFIED;
        }
        return storageTotal;
    }

    private boolean unchanged(ItemStack[] current, ItemPayment.Plan plan) {
        if (inventorySlots == 0) return true;
        if (current.length != inventorySlots) return false;
        for (int i = 0; i < inventorySlots; i++) {
            if (plan.taken[i] > 0 && !Objects.equals(items[i], current[i])) return false;
        }
        return true;
    }

    private static boolean same(ItemStack expected, ItemStack actual) {
        return ItemPayment.present(expected) ? expected.equals(actual) : !ItemPayment.present(actual);
    }

    private boolean restoreInventory(PlayerInventory inventory, ItemPayment.Plan plan, ItemStack[] changes,
                                     int lastAttempted, Logger logger) {
        boolean restored = true;
        for (int i = lastAttempted; i >= 0; i--) {
            if (plan.taken[i] == 0) continue;
            try {
                ItemStack current = inventory.getItem(i);
                if (same(items[i], current)) continue;
                if (same(changes[i], current)) inventory.setItem(i, items[i]);
                if (same(items[i], inventory.getItem(i))) continue;
                logger.severe("Cannot verify inventory rollback for slot " + i);
            } catch (RuntimeException | LinkageError e) {
                logger.log(Level.SEVERE, "Could not restore inventory slot " + i, e);
            }
            restored = false;
        }
        return restored;
    }
}
