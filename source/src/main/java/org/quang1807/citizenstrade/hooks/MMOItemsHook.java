package org.quang1807.citizenstrade.hooks;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.logging.Logger;

import static org.quang1807.citizenstrade.hooks.MmoItemIdentity.isAir;

/**
 * Safe entry point to MMOItems. Identity can also be recovered from item data even when
 * the optional dependencies aren't available to build items.
 *
 * Trade items that are MMOItems are treated as links to their TYPE + ID: each time they are shown
 * or given, a fresh copy is generated from the current MMOItems config, so editing the item in
 * MMOItems updates every shop automatically.
 */
public final class MMOItemsHook {
    private static Plugin mmoPlugin;
    private static Plugin mythicPlugin;
    private static Logger logger;
    private static LegacyMmoItemIndex legacyIndex;
    private static long legacyIndexExpiresAt;

    private MMOItemsHook() {
    }

    public static void init(Logger pluginLogger) {
        logger = pluginLogger;
        invalidateLegacyIndex();
        mmoPlugin = Bukkit.getPluginManager().getPlugin("MMOItems");
        mythicPlugin = Bukkit.getPluginManager().getPlugin("MythicLib");
        if (isEnabled()) logger.info("MMOItems found - MMOItems trade items follow the MMOItems config.");
    }

    public static boolean isEnabled() {
        return mmoPlugin != null && mmoPlugin.isEnabled();
    }

    public static void listenForReload(Plugin plugin) {
        if (!isEnabled()) return;
        try {
            MMOItemsApi.listenForReload(plugin);
        } catch (RuntimeException | LinkageError ignored) {
            // Older MMOItems versions can still refresh through the cache expiry or /ct reload.
        }
    }

    public static void invalidateLegacyIndex() {
        legacyIndex = null;
        legacyIndexExpiresAt = 0;
    }

    public static String normalizeLegacyName(String name) {
        return LegacyMmoItemIndex.normalize(name);
    }

    /** Legacy matching only applies to named snapshots with lore in a saved trade. */
    public static List<String[]> findLegacyMatches(ItemStack stored) {
        boolean enabled = isEnabled();
        if ((!enabled && legacyIndex == null) || stored == null || !stored.hasItemMeta()) {
            return Collections.emptyList();
        }
        ItemMeta meta = stored.getItemMeta();
        if (meta == null || !meta.hasDisplayName() || !meta.hasLore()) return Collections.emptyList();
        long now = System.currentTimeMillis();
        if (enabled && (legacyIndex == null || now >= legacyIndexExpiresAt)) {
            // Do not treat a temporarily unreadable index as a verified lack of matches.
            legacyIndex = MMOItemsApi.readLegacyIndex();
            legacyIndexExpiresAt = now + 60_000L;
        }
        // A populated index can still tell us the reward was linked if MMOItems was just disabled.
        return legacyIndex.find(stored.getType(), meta.getDisplayName());
    }

    private static String[] resolveTradeItem(ItemStack stored) {
        String[] typeId = identify(stored);
        if (typeId != null) return typeId;
        List<String[]> candidates = findLegacyMatches(stored);
        return candidates.size() == 1 ? candidates.get(0) : null;
    }

    /**
     * Returns {TYPE, ID} for an explicitly tagged item, or null when not tagged. If no reader
     * can inspect the metadata, the read error propagates so callers can decline the operation.
     */
    public static String[] identify(ItemStack item) {
        return MmoItemIdentity.read(item, isEnabled(), mythicPlugin != null && mythicPlugin.isEnabled());
    }

    /** Compatibility alias for UI callers that can gracefully skip an unreadable item. */
    public static String[] getTypeAndId(ItemStack item) {
        try {
            return identify(item);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    /** Refreshes an editor sample; an unavailable link is preserved as a snapshot for editing. */
    public static ItemStack refresh(ItemStack stored) {
        if (stored == null) return null;
        ItemStack fresh = buildReward(stored, getTypeAndId(stored), MMOItemsHook::create);
        return fresh == null ? stored.clone() : fresh;
    }

    public static ItemStack reward(ItemStack stored) {
        return prepareReward(stored);
    }

    /** Resolves and builds the actual reward before payment; unavailable links are never cloned. */
    public static ItemStack prepareReward(ItemStack stored) {
        try {
            if (stored == null || isAir(stored.getType()) || stored.getAmount() <= 0) return null;
            return buildReward(stored, resolveTradeItem(stored), MMOItemsHook::create);
        } catch (RuntimeException | LinkageError error) {
            if (logger != null) logger.warning("Could not prepare trade item reward: " + error);
            return null;
        }
    }

    static ItemStack buildReward(ItemStack stored, String[] typeId, BiFunction<String, String, ItemStack> create) {
        if (typeId == null) return stored.clone();
        ItemStack fresh = create.apply(typeId[0], typeId[1]);
        if (fresh == null || isAir(fresh.getType()) || fresh.getAmount() <= 0) return null;
        fresh.setAmount(stored.getAmount());
        return fresh;
    }

    /**
     * Display version for GUIs: an MMOItem looks exactly like in /mi browse for this player
     * (display mode, no random rolls), with the stored amount. Other items: a plain clone.
     * Only for showing - rewards must use {@link #prepareReward(ItemStack)}.
     */
    public static ItemStack preview(ItemStack stored, Player viewer) {
        if (stored == null) return null;
        return buildPreview(stored, getTypeAndId(stored), viewer);
    }

    public static ItemStack previewTradeItem(ItemStack stored) {
        if (stored == null) return null;
        try {
            return buildPreview(stored, resolveTradeItem(stored), null);
        } catch (RuntimeException | LinkageError ignored) {
            // Preserve the display snapshot for admins to inspect; this is never a reward.
            return stored.clone();
        }
    }

    private static ItemStack buildPreview(ItemStack stored, String[] typeId, Player viewer) {
        if (typeId == null) return stored.clone();
        ItemStack shown = createPreview(typeId[0], typeId[1], viewer);
        if (shown == null || isAir(shown.getType())) return stored.clone();
        shown.setAmount(stored.getAmount());
        return shown;
    }

    /** Builds a display item without falling back to a random gameplay item. */
    public static ItemStack createPreview(String type, String id, Player viewer) {
        if (!isEnabled()) return null;
        if (viewer != null) {
            try {
                ItemStack shown = MMOItemsApi.createPreview(type, id, viewer);
                if (shown != null) return shown;
            } catch (RuntimeException | LinkageError ignored) {
                // A player-independent display build can still work while player data loads.
            }
        }
        try {
            return MMOItemsApi.createPreview(type, id, null);
        } catch (RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    /** Generates a new MMOItem, or null if the type/ID does not exist. */
    public static ItemStack create(String type, String id) {
        if (!isEnabled()) return null;
        try {
            return MMOItemsApi.create(type, id);
        } catch (RuntimeException | LinkageError error) {
            if (logger != null) logger.warning("Could not generate MMOItem " + type + ":" + id + " (" + error + ")");
            return null;
        }
    }

    /** All MMOItems type IDs, in MMOItems order. */
    public static List<String> getTypes() {
        if (!isEnabled()) return Collections.emptyList();
        try {
            return MMOItemsApi.getTypes();
        } catch (Throwable t) {
            return Collections.emptyList();
        }
    }

    /** Display item of a type (as in /mi browse), or null. */
    public static ItemStack getTypeIcon(String type) {
        if (!isEnabled()) return null;
        try {
            return MMOItemsApi.getTypeIcon(type);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String getTypeName(String type) {
        if (!isEnabled()) return type;
        try {
            return MMOItemsApi.getTypeName(type);
        } catch (Throwable t) {
            return type;
        }
    }

    /** IDs of all items of a type, sorted. */
    public static List<String> getItemIds(String type) {
        if (!isEnabled()) return Collections.emptyList();
        try {
            return MMOItemsApi.getItemIds(type);
        } catch (Throwable t) {
            return Collections.emptyList();
        }
    }
}
