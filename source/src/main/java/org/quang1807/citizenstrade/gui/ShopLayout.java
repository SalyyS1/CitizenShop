package org.quang1807.citizenstrade.gui;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Validated geometry for the rendered shop; only visible, registered controls can act. */
public final class ShopLayout {
    public static final class TradeRow {
        public final List<Integer> requiredSlots;
        public final int arrowSlot;
        public final int rewardSlot;

        TradeRow(List<Integer> requiredSlots, int arrowSlot, int rewardSlot) {
            this.requiredSlots = Collections.unmodifiableList(requiredSlots);
            this.arrowSlot = arrowSlot;
            this.rewardSlot = rewardSlot;
        }
    }

    public final int size;
    public final List<TradeRow> rows;
    public final int prevSlot;
    public final int nextSlot;
    public final int pageInfoSlot;
    public final int playerInfoSlot;
    public final int helpSlot;
    public final int closeSlot;
    public final int toggleSlot;

    private ShopLayout(FileConfiguration gui) {
        LayoutSlots slots = new LayoutSlots(gui, "npc-shop");
        size = slots.size;
        String controls = "npc-shop.control-panel.";
        prevSlot = slots.control(controls + "prev-page.slot", 7);
        nextSlot = slots.control(controls + "next-page.slot", 25);
        pageInfoSlot = slots.control(controls + "page-info.slot", 16);
        playerInfoSlot = slots.control(controls + "player-info.slot", 34);
        helpSlot = slots.control(controls + "help.slot", 43);
        closeSlot = slots.control(controls + "close.slot", 52);
        String toggle = controls + "remember-page-toggle.slot";
        toggleSlot = slots.position(gui.get(toggle, prevSlot), toggle, true);
        // The toggle and previous arrow share a slot legally: they never render together.
        if (toggleSlot != prevSlot) slots.claim(toggleSlot, toggle);
        rows = Collections.unmodifiableList(readRows(gui, slots));
    }

    public static ShopLayout load(FileConfiguration gui) {
        return new ShopLayout(gui);
    }

    public boolean toggleShown(int currentPage) {
        return toggleSlot >= 0 && (toggleSlot != prevSlot || currentPage == 0);
    }

    public int tradesPerPage() {
        return rows.size();
    }

    public int totalPages(int tradeCount) {
        return Math.max(1, (int) Math.ceil((double) tradeCount / tradesPerPage()));
    }

    private static List<TradeRow> readRows(FileConfiguration gui, LayoutSlots slots) {
        String path = "npc-shop.trade-rows";
        Object configured = gui.get(path);
        List<TradeRow> result = new ArrayList<>();
        if (configured == null) {
            for (int start = 0; start < slots.size; start += 9) {
                List<Integer> required = new ArrayList<>();
                required.add(slots.claim(start + 2, path + ".required"));
                required.add(slots.claim(start + 3, path + ".required"));
                result.add(new TradeRow(required, slots.claim(start + 4, path + ".arrow"),
                        slots.claim(start + 5, path + ".reward")));
            }
            return result;
        }
        if (!(configured instanceof List)) throw LayoutSlots.invalid(path, "expected a list of trade rows");
        int index = 0;
        for (Object value : (List<?>) configured) {
            String row = path + "[" + index++ + "]";
            if (!(value instanceof Map)) throw LayoutSlots.invalid(row, "expected a trade row");
            Map<?, ?> map = (Map<?, ?>) value;
            int reward = slots.position(map.get("reward"), row + ".reward", false);
            if (reward < 0) continue;
            List<Integer> required = new ArrayList<>();
            Object inputs = map.get("required");
            if (inputs != null && !(inputs instanceof List)) throw LayoutSlots.invalid(row + ".required", "expected a list of slots");
            if (inputs != null) {
                for (Object input : (List<?>) inputs) {
                    int slot = slots.position(input, row + ".required", false);
                    if (slot >= 0) required.add(slots.claim(slot, row + ".required"));
                }
            }
            int arrow = slots.position(map.containsKey("arrow") ? map.get("arrow") : -1, row + ".arrow", true);
            result.add(new TradeRow(required, slots.claim(arrow, row + ".arrow"), slots.claim(reward, row + ".reward")));
        }
        if (result.isEmpty()) throw LayoutSlots.invalid(path, "no trade rows fit the inventory");
        return result;
    }
}
