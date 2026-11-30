package org.quang1807.citizenstrade.managers;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.quang1807.citizenstrade.ItemFixtures.item;

class TradeItemMatcherTest {
    private final TradeItemMatcher matcher = new TradeItemMatcher(null);

    @Test
    void legacySnapshotMatchesOnlyTheResolvedMmoItemsId() {
        String[] key = {"ARMOR", "MUPLUTO1"};
        List<String[]> candidates = Collections.singletonList(key);

        assertNull(TradeItemMatcher.explainLegacyMismatch(candidates, key));
        assertNotNull(TradeItemMatcher.explainLegacyMismatch(candidates, new String[]{"ARMOR", "OTHER"}));
    }

    @Test
    void ambiguousLegacySnapshotCannotChooseAPlayerItemId() {
        String[] key = {"ARMOR", "MUPLUTO1"};
        List<String[]> candidates = Arrays.asList(key, new String[]{"ARMOR", "OTHER"});

        assertNotNull(TradeItemMatcher.explainLegacyMismatch(candidates, key));
    }

    @Test
    void explicitMmoIdentityIgnoresVisualAndGameplayChangesButRequiresBothTags() {
        ItemStack required = item(Material.PAPER, "{MMOITEMS_ITEM_TYPE:'MATERIAL',MMOITEMS_ITEM_ID:'11',upgrade:0}");
        ItemStack changed = item(Material.BOOK, "{MMOITEMS_ITEM_TYPE:'MATERIAL',MMOITEMS_ITEM_ID:'11',upgrade:3}");
        ItemStack other = item(Material.PAPER, "{MMOITEMS_ITEM_TYPE:'MATERIAL',MMOITEMS_ITEM_ID:'22'}");
        assertTrue(matcher.matches(required, changed));
        assertFalse(matcher.matches(required, other));
        assertFalse(matcher.matches(required, item(Material.PAPER, "{upgrade:0}")));
    }

    @Test
    void loreMayGainLinesButRequiredLinesKeepColorsOrderAndCount() {
        ItemStack required = withLore("§aFirst", "§bSecond", "§bSecond");
        assertTrue(matcher.matches(required, withLore("New", "§AFirst", "§bSecond", "Extra", "§bSecond")));
        assertFalse(matcher.matches(required, withLore("§AFirst", "§bSecond")));
        assertFalse(matcher.matches(required, withLore("§bSecond", "§bSecond", "§AFirst")));
        assertFalse(matcher.matches(required, withLore("§cFirst", "§bSecond", "§bSecond")));
    }

    @Test
    void missingMetadataAccessRequiresExactSimilarity() {
        ItemStack unreadable = item(Material.PAPER, () -> { throw new NoSuchMethodError("getAsString"); },
                Collections.emptyList(), () -> false);
        assertTrue(matcher.matches(unreadable, unreadable));
        assertFalse(matcher.matches(unreadable, item(Material.PAPER, "{}")));

        ItemStack unreadableModel = item(Material.PAPER, () -> "{}", Collections.emptyList(),
                () -> { throw new IllegalStateException("model unavailable"); });
        assertTrue(matcher.matches(unreadableModel, unreadableModel));
        assertFalse(matcher.matches(unreadableModel, item(Material.PAPER, "{}")));
    }

    private static ItemStack withLore(String... lore) {
        return item(Material.PAPER, () -> "{\"minecraft:lore\":['displayed separately']}",
                Arrays.asList(lore), () -> false);
    }
}
