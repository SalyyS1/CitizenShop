package org.quang1807.citizenstrade.gui;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Arrays;
import java.util.List;

final class EditorLayout {
    final int size;
    final List<Integer> requirements;
    final List<Integer> rewards;
    final int requiredMoney;
    final int requiredPoints;
    final int rewardMoney;
    final int rewardPoints;
    final int save;
    final int back;
    final int mmoItems;
    final int help;
    final int inspect;
    final int nextTier;

    EditorLayout(FileConfiguration config) {
        String root = "trade-edit";
        LayoutSlots slots = new LayoutSlots(config, root);
        size = slots.size;
        requirements = slots.display(root + ".required-item-slots", Arrays.asList(10, 11, 12, 19, 20, 21, 28, 29, 30));
        rewards = slots.display(root + ".reward-item-slots", Arrays.asList(14, 15, 16, 23, 24, 25, 32, 33, 34));
        requiredMoney = slots.control(root + ".required-money-slot", 37);
        requiredPoints = slots.control(root + ".required-points-slot", 38);
        rewardMoney = slots.control(root + ".reward-money-slot", 41);
        rewardPoints = slots.control(root + ".reward-points-slot", 42);
        save = slots.control(root + ".save-button.slot", 8);
        back = slots.control(root + ".back-button.slot", 0);
        mmoItems = slots.control(root + ".mmoitems-button.slot", 4);
        help = optional(config, slots, root + ".item-input-help.slot", 49);
        inspect = optional(config, slots, root + ".inspect-button.slot", 2);
        nextTier = optional(config, slots, root + ".next-tier-button.slot", 6);
    }

    private static int optional(FileConfiguration config, LayoutSlots layout, String path, int fallback) {
        int preferred = layout.position(config.get(path, fallback), path, true);
        if (preferred < 0) return -1;
        if (layout.available(preferred)) return layout.claim(preferred, path);
        // Older layouts may already use slots assigned to newer optional controls.
        for (int slot : config.getIntegerList("trade-edit.decorative.border.slots")) {
            if (layout.available(slot)) return layout.claim(slot, path);
        }
        return -1;
    }

    List<Integer> itemSlots(boolean reward) {
        return reward ? rewards : requirements;
    }

    int currency(boolean reward, boolean points) {
        return reward ? (points ? rewardPoints : rewardMoney) : (points ? requiredPoints : requiredMoney);
    }
}
