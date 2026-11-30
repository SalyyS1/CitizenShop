package org.quang1807.citizenstrade.gui;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Validates layers that must not overwrite each other. Decorations are only a background. */
final class LayoutSlots {
    static final List<Integer> ADMIN_DISPLAY = Arrays.asList(
            10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34);

    final int size;
    private final FileConfiguration config;
    private final Map<Integer, String> used = new HashMap<>();

    LayoutSlots(FileConfiguration config, String section) {
        this.config = config;
        String path = section + ".size";
        size = integer(config.get(path, 54), path);
        if (size < 9 || size > 54 || size % 9 != 0) {
            throw invalid(path, "inventory size must be a multiple of 9 from 9 to 54");
        }
    }

    int control(String path, int fallback) {
        return claim(position(config.get(path, fallback), path, true), path);
    }

    int position(Object value, String path, boolean hideable) {
        int slot = integer(value, path);
        if ((hideable && slot == -1) || (slot >= 0 && slot < 54)) {
            // A smaller inventory may reuse the bundled layout, clipping its lower rows.
            return slot < size ? slot : -1;
        }
        throw invalid(path, "invalid slot " + slot);
    }

    boolean available(int slot) {
        return slot >= 0 && slot < size && !used.containsKey(slot);
    }

    int claim(int slot, String path) {
        if (slot >= 0) {
            String other = used.putIfAbsent(slot, path);
            if (other != null) throw invalid(path, "slot " + slot + " overlaps " + other);
        }
        return slot;
    }

    List<Integer> display(String path, List<Integer> fallback) {
        Object raw = config.get(path, fallback);
        if (!(raw instanceof List)) throw invalid(path, "expected a list of slots");
        List<Integer> result = new ArrayList<>();
        for (Object value : (List<?>) raw) {
            int slot = position(value, path, false);
            if (slot >= 0) result.add(claim(slot, path));
        }
        return result;
    }

    static int integer(Object value, String path) {
        if (value instanceof Integer) return (Integer) value;
        if (value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException ignored) {
                // Report the same path and validation error as other invalid types.
            }
        }
        throw invalid(path, "expected an integer, found " + value);
    }

    static IllegalArgumentException invalid(String path, String problem) {
        return new IllegalArgumentException("gui.yml " + path + ": " + problem);
    }
}
