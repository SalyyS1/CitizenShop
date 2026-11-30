package org.quang1807.citizenstrade.gui;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class GuiLayoutTest {
    @Test
    void bundledAndEmptyLegacyLayoutsValidate() {
        YamlConfiguration bundled = YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("/gui.yml")), StandardCharsets.UTF_8));
        GuiManager.validateLayouts(bundled);
        GuiManager.validateLayouts(new YamlConfiguration());
        ShopLayout shop = ShopLayout.load(bundled);
        assertEquals(6, shop.tradesPerPage());
        assertEquals(shop.prevSlot, shop.toggleSlot);
        assertTrue(shop.toggleShown(0));
        assertFalse(shop.toggleShown(1));
    }

    @Test
    void displacedControlsAndCompactManagementDeterminePagination() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("npc-trade-management.size", 27);
        config.set("npc-trade-management.trade-display-slots", Arrays.asList(22, 21));
        config.set("npc-trade-management.reorder-button.slot", 17);
        config.set("npc-trade-management.pagination.prev-button.slot", 24);
        config.set("npc-trade-management.pagination.next-button.slot", 25);
        config.set("npc-trade-management.pagination.page-info.slot", 26);
        config.set("npc-trade-management.add-button.slot", -1);
        AdminLayout management = new AdminLayout(config, true);
        assertEquals(27, management.size);
        assertEquals(Arrays.asList(22, 21), management.entries);
        assertEquals(17, management.reorder);
        assertEquals(24, management.previous);
        assertEquals(25, management.next);
        assertEquals(-1, management.add);
        assertEquals(3, management.pages(5));
        assertEquals(2, management.page(8, 5));
    }

    @Test
    void layoutRejectsDecorativeControlsOverTradeSlotsAndDuplicateTradeSlots() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("npc-shop.control-panel.help.slot", 5);
        IllegalArgumentException collision = assertThrows(IllegalArgumentException.class, () -> GuiManager.validateLayouts(config));
        assertTrue(collision.getMessage().contains("npc-shop.control-panel.help.slot"));
        assertTrue(collision.getMessage().contains("slot 5"));

        config.set("npc-shop.control-panel.help.slot", -1);
        config.set("npc-selection.npc-slots", Arrays.asList(10, 10));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> GuiManager.validateLayouts(config))
                .getMessage().contains("npc-selection.npc-slots"));
        config.set("npc-selection.npc-slots", null);
        config.set("npc-trade-management.pagination.next-button.slot", 10);
        assertTrue(assertThrows(IllegalArgumentException.class, () -> GuiManager.validateLayouts(config))
                .getMessage().contains("npc-trade-management.pagination.next-button.slot"));
    }

    @Test
    void shopRejectsDuplicateRewardsAcrossRowsAndSkipsRowsOutsideACompactDefault() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("npc-shop:\n  trade-rows:\n    - {required: [2], arrow: -1, reward: 5}\n"
                + "    - {required: [12], arrow: -1, reward: 5}\n");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> ShopLayout.load(config))
                .getMessage().contains("trade-rows[1].reward"));
        config.loadFromString("npc-shop:\n  size: 27\n  control-panel:\n    next-page: {slot: 26}\n    remember-page-toggle: {slot: -1}\n");
        ShopLayout shop = ShopLayout.load(config);
        assertEquals(27, shop.size);
        assertEquals(3, shop.tradesPerPage());
        assertEquals(26, shop.nextSlot);
        assertEquals(-1, shop.closeSlot);
        assertFalse(shop.toggleShown(0));
    }
}
