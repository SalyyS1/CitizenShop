package org.quang1807.citizenstrade;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Minimal Bukkit boundary for tests that exercise item rules without a Minecraft server. */
public final class ItemFixtures {
    private ItemFixtures() {
    }

    public static ItemStack item(Material material, String snbt) {
        return item(material, () -> snbt, Collections.emptyList(), () -> false);
    }

    public static ItemStack item(Material material, Supplier<String> snbt, List<String> lore, BooleanSupplier hasModel) {
        ItemMeta meta = (ItemMeta) Proxy.newProxyInstance(ItemMeta.class.getClassLoader(),
                new Class<?>[]{ItemMeta.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getAsString": return snbt.get();
                        case "hasCustomModelData": return hasModel.getAsBoolean();
                        case "hasLore": return !lore.isEmpty();
                        case "getLore": return lore;
                        case "hasDisplayName": return false;
                        case "getEnchants": return Collections.emptyMap();
                        default: throw new UnsupportedOperationException(method.getName());
                    }
                });
        return new ItemStack(material) {
            @Override
            public boolean hasItemMeta() {
                return true;
            }

            @Override
            public ItemMeta getItemMeta() {
                return meta;
            }

            @Override
            public boolean isSimilar(ItemStack other) {
                return this == other;
            }
        };
    }
}
