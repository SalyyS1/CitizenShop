package org.quang1807.citizenstrade.hooks;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyMmoItemIndexTest {
    @Test
    void resolvesLiveLegacyHelmetDespiteDifferentColorAndCapitalization() {
        LegacyMmoItemIndex index = new LegacyMmoItemIndex();
        index.add(Material.DIAMOND_HELMET, "&#474747hắc kim armor [5]", "ARMOR", "MUPLUTO1");
        index.add(Material.DIAMOND_CHESTPLATE, "hắc kim armor [5]", "ARMOR", "AOPLUTO1");

        List<String[]> matches = index.find(Material.DIAMOND_HELMET, "§x§d§2§c§b§c§bHẮC KIM ARMOR §5[5]");

        assertEquals(1, matches.size());
        assertArrayEquals(new String[]{"ARMOR", "MUPLUTO1"}, matches.get(0));
        assertTrue(index.find(Material.DIAMOND_HELMET, "HẮC KIM ARMOR [4]").isEmpty());
        assertTrue(index.find(Material.IRON_HELMET, "HẮC KIM ARMOR [5]").isEmpty());
    }

    @Test
    void keepsSameMaterialAndNameCandidatesAmbiguous() {
        LegacyMmoItemIndex index = new LegacyMmoItemIndex();
        index.add(Material.DIAMOND_SWORD, "<#A9692D>Áɴʜ ᴋɪᴍ sᴡᴏʀᴅ [1]", "SWORD", "FIRST");
        index.add(Material.DIAMOND_SWORD, "&6Ánh Kim Sword [1]", "SWORD", "SECOND");

        assertEquals(2, index.find(Material.DIAMOND_SWORD, "ÁNH KIM SWORD [1]").size());
        assertEquals(2, index.find(Material.DIAMOND_SWORD, "ᴀ́ɴʜ ᴋɪᴍ sᴡᴏʀᴅ [1]").size());
        assertTrue(index.find(Material.DIAMOND_SWORD, "ANH KIM SWORD [1]").isEmpty());
    }
}
