package org.quang1807.citizenstrade.hooks;

import io.lumine.mythic.lib.api.item.NBTItem;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.managers.SnbtSubsetComparator;

/** Keeps optional identity readers separate from reward generation. */
final class MmoItemIdentity {
    private static final String TYPE = "MMOITEMS_ITEM_TYPE";
    private static final String ID = "MMOITEMS_ITEM_ID";

    private MmoItemIdentity() {
    }

    static boolean isAir(Material material) {
        return material == Material.AIR || material == Material.CAVE_AIR || material == Material.VOID_AIR;
    }

    static String[] read(ItemStack item, boolean mmoEnabled, boolean mythicEnabled) {
        if (item == null || isAir(item.getType())) return null;
        if (mmoEnabled) {
            try {
                String[] direct = MMOItemsApi.getTypeAndId(item);
                if (direct != null) return direct;
            } catch (RuntimeException | LinkageError ignored) {
                // Optional API unavailable; continue with the independent readers.
            }
        }
        if (mythicEnabled) {
            try {
                String[] mythic = MythicReader.read(item);
                if (mythic != null) return mythic;
            } catch (RuntimeException | LinkageError ignored) {
                // Metadata remains available even when the MythicLib adapter is incompatible.
            }
        }
        if (!item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) throw new IllegalArgumentException("Item metadata is unavailable");
        String snbt = meta.getAsString();
        if (snbt == null) throw new IllegalArgumentException("Item metadata is unavailable");
        if (!snbt.contains(TYPE) && !snbt.contains(ID)) return null;
        return SnbtSubsetComparator.readStringTags(snbt, "minecraft:custom_data", TYPE, ID);
    }

    /** Only loaded when MythicLib is enabled; it does not require the MMOItems API. */
    private static final class MythicReader {
        private static String[] read(ItemStack item) {
            NBTItem nbt = NBTItem.get(item);
            if (nbt == null || !nbt.hasTag(TYPE) || !nbt.hasTag(ID)) return null;
            String type = nbt.getString(TYPE);
            String id = nbt.getString(ID);
            return type == null || type.isEmpty() || id == null || id.isEmpty() ? null : new String[]{type, id};
        }
    }
}
