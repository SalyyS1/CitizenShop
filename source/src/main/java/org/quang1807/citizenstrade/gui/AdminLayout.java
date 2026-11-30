package org.quang1807.citizenstrade.gui;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

/** Shared pagination/layout rules for the configured NPC selection and trade management grids. */
final class AdminLayout {
    final int size;
    final List<Integer> entries;
    final int previous;
    final int next;
    final int pageInfo;
    final int add;
    final int back;
    final int reorder;

    AdminLayout(FileConfiguration config, boolean management) {
        String section = management ? "npc-trade-management" : "npc-selection";
        LayoutSlots slots = new LayoutSlots(config, section);
        size = slots.size;
        previous = slots.control(section + ".pagination.prev-button.slot", 48);
        next = slots.control(section + ".pagination.next-button.slot", 50);
        pageInfo = slots.control(section + (management ? ".pagination.page-info.slot" : ".pagination.page-info-item.slot"), 49);
        add = management ? slots.control(section + ".add-button.slot", 40) : -1;
        back = management ? slots.control(section + ".back-button.slot", 4) : -1;
        reorder = management ? slots.control(section + ".reorder-button.slot", 6) : -1;
        String displayPath = section + (management ? ".trade-display-slots" : ".npc-slots");
        entries = slots.display(displayPath, LayoutSlots.ADMIN_DISPLAY);
        if (entries.isEmpty()) throw LayoutSlots.invalid(displayPath, "no display slots fit the inventory");
    }

    int pages(int count) {
        return Math.max(1, (int) Math.ceil((double) count / entries.size()));
    }

    int page(int requested, int count) {
        return Math.max(0, Math.min(requested, pages(count) - 1));
    }
}
