package org.quang1807.citizenstrade.managers;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;

/** Matches against a fixed snapshot, then allocates quantities without iterating per item or trade. */
final class ItemPayment {
    private final int inventorySlots;
    private final int[] unitCosts;
    private final long[] initialStock;
    private final boolean[][] matches;

    ItemPayment(ItemStack[] items, long[] stock, int inventorySlots, List<ItemStack> costs,
                BiPredicate<ItemStack, ItemStack> matcher) {
        this.inventorySlots = inventorySlots;
        this.initialStock = stock;
        this.unitCosts = new int[costs.size()];
        this.matches = new boolean[costs.size()][items.length];
        for (int row = 0; row < costs.size(); row++) {
            ItemStack cost = costs.get(row);
            if (!present(cost)) continue;
            unitCosts[row] = cost.getAmount();
            for (int slot = 0; slot < items.length; slot++) {
                if (stock[slot] > 0) matches[row][slot] = matcher.test(cost, items[slot]);
            }
        }
    }

    static boolean present(ItemStack item) {
        if (item == null || item.getAmount() <= 0) return false;
        // Check the three empty materials directly; Material.isAir consults the Bukkit block registry.
        Material type = item.getType();
        return type != Material.AIR && type != Material.CAVE_AIR && type != Material.VOID_AIR;
    }

    int maxTrades(int limit) {
        if (Arrays.stream(unitCosts).noneMatch(cost -> cost > 0)) return 0;
        int low = 0;
        int high = limit;
        while (low < high) {
            int middle = low + (int) (((long) high - low + 1) / 2);
            if (plan(middle).full) low = middle;
            else high = middle - 1;
        }
        return low;
    }

    Plan plan(int times) {
        Allocation allocation = new Allocation(times);
        allocation.fill(inventorySlots);
        if (inventorySlots < initialStock.length) allocation.fill(initialStock.length);
        return allocation.result();
    }

    static final class Plan {
        final boolean full;
        final long[] taken;
        final long[] supplied;
        final long[] fromStorage;

        Plan(boolean full, long[] taken, long[] supplied, long[] fromStorage) {
            this.full = full;
            this.taken = taken;
            this.supplied = supplied;
            this.fromStorage = fromStorage;
        }
    }

    private final class Allocation {
        private final int rows = unitCosts.length;
        private final long[][] assigned = new long[rows][initialStock.length];
        private final long[] remaining = initialStock.clone();
        private final long[] unmet = new long[rows];
        private final int times;
        private final int[] parent = new int[rows + initialStock.length];
        private final int[] queue = new int[parent.length];

        Allocation(int times) {
            this.times = times;
            for (int row = 0; row < rows; row++) unmet[row] = (long) unitCosts[row] * times;
        }

        void fill(int slots) {
            for (int row = 0; row < rows; row++) {
                while (unmet[row] > 0) {
                    int end = findFreeStock(row, slots);
                    if (end < 0) break;
                    int stock = end - rows;
                    long take = Math.min(unmet[row], remaining[stock]);
                    for (int node = end; parent[node] != row; ) {
                        int otherRow = parent[node];
                        node = parent[otherRow];
                        take = Math.min(take, assigned[otherRow][node - rows]);
                    }
                    remaining[stock] -= take;
                    unmet[row] -= take;
                    for (int node = end; ; ) {
                        int otherRow = parent[node];
                        assigned[otherRow][node - rows] += take;
                        if (otherRow == row) break;
                        node = parent[otherRow];
                        assigned[otherRow][node - rows] -= take;
                    }
                }
            }
        }

        // An alternating path can move a prior allocation so that a stricter cost can use its stack.
        private int findFreeStock(int start, int slots) {
            Arrays.fill(parent, -1);
            int read = 0;
            int write = 0;
            queue[write++] = start;
            parent[start] = start;
            while (read < write) {
                int node = queue[read++];
                if (node < rows) {
                    for (int slot = 0; slot < slots; slot++) {
                        int next = rows + slot;
                        if (parent[next] >= 0 || !matches[node][slot]) continue;
                        parent[next] = node;
                        if (remaining[slot] > 0) return next;
                        queue[write++] = next;
                    }
                } else {
                    int slot = node - rows;
                    for (int row = 0; row < rows; row++) {
                        if (parent[row] >= 0 || assigned[row][slot] == 0) continue;
                        parent[row] = node;
                        queue[write++] = row;
                    }
                }
            }
            return -1;
        }

        Plan result() {
            boolean full = true;
            long[] taken = new long[remaining.length];
            long[] supplied = new long[rows];
            long[] fromStorage = new long[rows];
            for (int i = 0; i < taken.length; i++) taken[i] = initialStock[i] - remaining[i];
            for (int row = 0; row < rows; row++) {
                full &= unmet[row] == 0;
                supplied[row] = (long) unitCosts[row] * times - unmet[row];
                for (int slot = inventorySlots; slot < remaining.length; slot++) fromStorage[row] += assigned[row][slot];
            }
            return new Plan(full, taken, supplied, fromStorage);
        }
    }
}
