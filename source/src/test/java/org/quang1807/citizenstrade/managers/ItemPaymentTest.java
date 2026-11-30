package org.quang1807.citizenstrade.managers;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ItemPaymentTest {
    @Test
    void aSharedStackCannotPayTwoRequirementsTwice() {
        List<ItemStack> costs = Arrays.asList(item(Material.BRICK, 10), item(Material.BRICK, 8));
        ItemStack[] contents = {item(Material.BRICK, 12), item(Material.BRICK, 1)};
        ItemPayment.Plan shortfall = payment(contents, new long[]{12, 0}, 1, costs).plan(1);
        assertFalse(shortfall.full);
        assertArrayEquals(new long[]{10, 2}, shortfall.supplied);
        assertArrayEquals(new long[]{0, 0}, shortfall.fromStorage);

        ItemPayment combined = payment(contents, new long[]{12, 6}, 1, costs);
        ItemPayment.Plan preview = combined.plan(1);
        ItemPayment.Plan checkout = combined.plan(1);
        assertTrue(checkout.full);
        assertArrayEquals(new long[]{10, 8}, preview.supplied);
        assertArrayEquals(new long[]{0, 6}, preview.fromStorage);
        assertArrayEquals(new long[]{12, 6}, checkout.taken);
        assertArrayEquals(preview.taken, checkout.taken);
        assertEquals(12, contents[0].getAmount());
        assertEquals(1, contents[1].getAmount());
    }

    @Test
    void previewContinuesAfterMissingAnEarlierRequirement() {
        List<ItemStack> costs = Arrays.asList(item(Material.EMERALD, 2), item(Material.BRICK, 3));
        ItemPayment.Plan plan = payment(new ItemStack[]{item(Material.BRICK, 3)}, new long[]{3}, 1, costs).plan(1);
        assertFalse(plan.full);
        assertArrayEquals(new long[]{0, 3}, plan.supplied);
    }

    @Test
    void anEmptySetDoesNotAddBulkTrades() {
        ItemPayment empty = payment(new ItemStack[0], new long[0], 0, Collections.singletonList(null));
        assertTrue(empty.plan(1).full); // Currency-only exchanges have no item costs.
        assertEquals(0, empty.maxTrades(128));
    }

    @Test
    void emptySlotsAndAirVariantsDoNotCountAsItems() {
        assertFalse(ItemPayment.present(null));
        assertFalse(ItemPayment.present(item(Material.AIR, 1)));
        assertFalse(ItemPayment.present(item(Material.CAVE_AIR, 1)));
        assertFalse(ItemPayment.present(item(Material.VOID_AIR, 1)));
        assertFalse(ItemPayment.present(item(Material.BRICK, 0)));
        assertTrue(ItemPayment.present(item(Material.BRICK, 1)));
    }

    @Test
    void inventoryPaysFirstEvenWhenStorageHasMuchMore() {
        ItemStack[] contents = {item(Material.BRICK, 15), item(Material.BRICK, 1)};
        ItemPayment combined = payment(contents, new long[]{15, Long.MAX_VALUE}, 1,
                Collections.singletonList(item(Material.BRICK, 10)));
        assertArrayEquals(new long[]{10, 0}, combined.plan(1).taken);
        assertArrayEquals(new long[]{15, 5}, combined.plan(2).taken);
        assertEquals(128, combined.maxTrades(128));
    }

    @Test
    void storageCanPayAloneAndUseQuantitiesLargerThanAnInt() {
        ItemStack[] contents = {item(Material.BRICK, 1)};
        List<ItemStack> costs = Collections.singletonList(item(Material.BRICK, Integer.MAX_VALUE));
        ItemPayment combined = payment(contents, new long[]{5_000_000_000L}, 0, costs);
        assertEquals(2, combined.maxTrades(Integer.MAX_VALUE));
        assertTrue(combined.plan(2).full);
        assertArrayEquals(new long[]{4_294_967_294L}, combined.plan(2).fromStorage);
        assertFalse(combined.plan(3).full);
    }

    @Test
    void broadRowCanMoveToStorageToFreeTheOnlyStackForTheStrictRow() {
        ItemStack plain = item(Material.BRICK, 1);
        ItemStack strict = item(Material.BRICK, 1);
        ItemStack broad = item(Material.BRICK, 1);
        ItemPayment combined = new ItemPayment(new ItemStack[]{strict, plain}, new long[]{1, 1}, 1,
                Arrays.asList(broad, strict), (cost, candidate) -> cost == broad || candidate == strict);
        ItemPayment.Plan plan = combined.plan(1);
        assertTrue(plan.full);
        assertArrayEquals(new long[]{1, 1}, plan.taken);
        assertArrayEquals(new long[]{1, 0}, plan.fromStorage);
    }

    @Test
    void broadRowCanMoveWithinInventoryWithoutTouchingStorage() {
        ItemStack plain = item(Material.BRICK, 1);
        ItemStack strict = item(Material.BRICK, 1);
        ItemStack broad = item(Material.BRICK, 1);
        ItemPayment combined = new ItemPayment(new ItemStack[]{strict, plain, plain}, new long[]{1, 1, 1}, 2,
                Arrays.asList(broad, strict), (cost, candidate) -> cost == broad || candidate == strict);
        ItemPayment.Plan plan = combined.plan(1);
        assertTrue(plan.full);
        assertArrayEquals(new long[]{1, 1, 0}, plan.taken);
    }

    private static ItemPayment payment(ItemStack[] contents, long[] quantities, int inventorySlots, List<ItemStack> costs) {
        return new ItemPayment(contents, quantities, inventorySlots, costs, (a, b) -> a.getType() == b.getType());
    }

    private static ItemStack item(Material type, int amount) { return new ItemStack(type, amount); }
}
