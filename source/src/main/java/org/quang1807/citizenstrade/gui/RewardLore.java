package org.quang1807.citizenstrade.gui;

import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

final class RewardLore {
    private RewardLore() {
    }

    static void append(ItemMeta meta, List<String> extra) {
        if (extra.isEmpty() || appendComponents(meta, extra)) return;
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.addAll(extra);
        meta.setLore(lore);
    }

    // Paper exposes Adventure lore alongside the Bukkit string API. Keep the original components.
    private static boolean appendComponents(ItemMeta meta, List<String> extra) {
        try {
            Method getLore = ItemMeta.class.getMethod("lore");
            Method setLore = ItemMeta.class.getMethod("lore", List.class);
            Class<?> serializerClass = Class.forName("net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer");
            Object serializer = serializerClass.getMethod("legacySection").invoke(null);
            Method deserialize = serializerClass.getMethod("deserialize", String.class);

            List<?> existing = (List<?>) getLore.invoke(meta);
            List<Object> lore = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
            for (String line : extra) lore.add(deserialize.invoke(serializer, line));
            setLore.invoke(meta, lore);
            return true;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }
}
