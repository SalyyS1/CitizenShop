package org.quang1807.citizenstrade.managers;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Linked MMOItems compare by TYPE + ID. Legacy named items can additionally match a unique
 * template. Other items need the same material and model, all required visible data, and all
 * required hidden data. Lore may gain lines, enchantments may gain levels, and repair cost is
 * ignored. An unreadable snapshot can only match through Bukkit's exact similarity check.
 */
public class TradeItemMatcher {
    private static final Set<String> CHECKED_ELSEWHERE = new HashSet<>(Arrays.asList(
            "minecraft:custom_name", "minecraft:lore", "minecraft:enchantments",
            "minecraft:stored_enchantments", "minecraft:damage", "minecraft:repair_cost",
            "Enchantments", "StoredEnchantments", "Damage", "RepairCost"));

    private final CitizenShop plugin;

    public TradeItemMatcher(CitizenShop plugin) {
        this.plugin = plugin;
    }

    /** True if {@code playerItem} can pay for {@code required} (amount is not checked here). */
    public boolean matches(ItemStack required, ItemStack playerItem) {
        String reason = explainMismatch(required, playerItem);
        if (reason != null && required != null && playerItem != null
                && required.getType() == playerItem.getType()) {
            debug(required.getType() + " not accepted: " + reason);
        }
        return reason == null;
    }

    /** Returns null if the items match, or a short reason for rejecting the payment. */
    public String explainMismatch(ItemStack required, ItemStack playerItem) {
        if (isEmpty(required) || isEmpty(playerItem)) return "empty item";
        try {
            return compare(required, playerItem);
        } catch (RuntimeException | LinkageError error) {
            debug("Could not read item metadata; checking exact similarity (" + error + ")");
            return exactSimilarityOrDecline(required, playerItem);
        }
    }

    private String compare(ItemStack required, ItemStack playerItem) {
        String[] requiredMmo = MMOItemsHook.identify(required);
        if (requiredMmo != null) {
            String[] playerMmo = MMOItemsHook.identify(playerItem);
            if (sameIdentity(requiredMmo, playerMmo)) return null;
            return "MMOItems differ: shop=" + mmoKey(requiredMmo) + " player="
                    + (playerMmo == null ? "<not an MMOItem>" : mmoKey(playerMmo));
        }
        if (required.getType() != playerItem.getType()) {
            return "material differs: shop=" + required.getType() + " player=" + playerItem.getType();
        }
        String[] playerMmo = MMOItemsHook.identify(playerItem);
        if (playerMmo != null) {
            List<String[]> candidates = MMOItemsHook.findLegacyMatches(required);
            if (!candidates.isEmpty()) return explainLegacyMismatch(candidates, playerMmo);
        }

        if (!required.hasItemMeta() && !playerItem.hasItemMeta()) return null;
        ItemMeta rm = required.getItemMeta();
        ItemMeta pm = playerItem.getItemMeta();
        if (rm == null || pm == null) return exactSimilarityOrDecline(required, playerItem);

        if (!sameCustomModelData(rm, pm)) return "CustomModelData differs";
        if (!sameDisplayName(rm, pm)) {
            return "name differs: shop=" + visible(rm.getDisplayName())
                    + " player=" + (pm.hasDisplayName() ? visible(pm.getDisplayName()) : "<none>");
        }
        String missingLore = missingLoreLine(rm, pm);
        if (missingLore != null) return "lore line missing or out of order: " + visible(missingLore);
        if (!containsEnchants(rm.getEnchants(), pm.getEnchants())) return "missing enchant or level too low";
        if (!sameStoredEnchants(rm, pm)) return "enchanted book enchants differ";
        if (!notMoreDamaged(rm, pm)) return "player item is more damaged";
        String diff = SnbtSubsetComparator.firstDifference(rm.getAsString(), pm.getAsString(), CHECKED_ELSEWHERE);
        return diff == null ? null : "hidden data differs at " + diff;
    }

    private static String exactSimilarityOrDecline(ItemStack required, ItemStack playerItem) {
        try {
            if (required.isSimilar(playerItem)) return null;
        } catch (RuntimeException | LinkageError ignored) {
            // Both the metadata reader and Bukkit similarity are unavailable.
        }
        return "item data could not be read";
    }

    static String explainLegacyMismatch(List<String[]> candidates, String[] playerMmo) {
        if (candidates.size() != 1) {
            return "ambiguous legacy MMOItems requirement; link its TYPE and ID in the trade editor";
        }
        String[] expected = candidates.get(0);
        return sameIdentity(expected, playerMmo) ? null
                : "MMOItems differ: shop=" + mmoKey(expected) + " player=" + mmoKey(playerMmo);
    }

    private static boolean sameIdentity(String[] expected, String[] actual) {
        return actual != null && expected[0].equalsIgnoreCase(actual[0]) && expected[1].equalsIgnoreCase(actual[1]);
    }

    /** Returns "TYPE:ID" (upper-case) for readable MMOItems, or null for UI display. */
    String getMMOItemKey(ItemStack item) {
        return mmoKey(MMOItemsHook.getTypeAndId(item));
    }

    private static String mmoKey(String[] typeId) {
        return typeId == null ? null : (typeId[0] + ":" + typeId[1]).toUpperCase(Locale.ROOT);
    }

    private static boolean sameCustomModelData(ItemMeta rm, ItemMeta pm) {
        boolean requiredHasModel = rm.hasCustomModelData();
        return requiredHasModel == pm.hasCustomModelData()
                && (!requiredHasModel || rm.getCustomModelData() == pm.getCustomModelData());
    }

    private static boolean sameDisplayName(ItemMeta rm, ItemMeta pm) {
        if (!rm.hasDisplayName()) return true;
        return pm.hasDisplayName() && normalizeColors(rm.getDisplayName()).equals(normalizeColors(pm.getDisplayName()));
    }

    /** Returns the first required lore line that isn't found in order on the player's item. */
    private static String missingLoreLine(ItemMeta rm, ItemMeta pm) {
        if (!rm.hasLore()) return null;
        List<String> requiredLines = rm.getLore();
        if (!pm.hasLore()) return requiredLines.isEmpty() ? null : requiredLines.get(0);
        List<String> playerLines = pm.getLore();
        int next = 0;
        for (String line : requiredLines) {
            String wanted = normalizeColors(line);
            while (next < playerLines.size() && !normalizeColors(playerLines.get(next)).equals(wanted)) next++;
            if (next >= playerLines.size()) return line;
            next++;
        }
        return null;
    }

    private static boolean containsEnchants(Map<Enchantment, Integer> required, Map<Enchantment, Integer> owned) {
        for (Map.Entry<Enchantment, Integer> e : required.entrySet()) {
            Integer level = owned.get(e.getKey());
            if (level == null || level < e.getValue()) return false;
        }
        return true;
    }

    private static boolean sameStoredEnchants(ItemMeta rm, ItemMeta pm) {
        if (!(rm instanceof EnchantmentStorageMeta)) return true;
        if (!(pm instanceof EnchantmentStorageMeta)) return false;
        return containsEnchants(((EnchantmentStorageMeta) rm).getStoredEnchants(),
                ((EnchantmentStorageMeta) pm).getStoredEnchants());
    }

    private static boolean notMoreDamaged(ItemMeta rm, ItemMeta pm) {
        return !(rm instanceof Damageable) || (pm instanceof Damageable
                && ((Damageable) pm).getDamage() <= ((Damageable) rm).getDamage());
    }

    /** Shows color codes as '&' so they are readable in chat and console. */
    private static String visible(String text) {
        return text == null ? "<none>" : "'" + text.replace(ChatColor.COLOR_CHAR, '&') + "'";
    }

    /** Keeps colors but treats upper/lower-case color codes (§A vs §a) as the same. */
    private static String normalizeColors(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            sb.append(c);
            if (c == ChatColor.COLOR_CHAR && i + 1 < text.length()) {
                sb.append(Character.toLowerCase(text.charAt(++i)));
            }
        }
        return sb.toString();
    }

    private static boolean isEmpty(ItemStack item) {
        if (item == null || item.getAmount() <= 0) return true;
        Material type = item.getType();
        return type == Material.AIR || type == Material.CAVE_AIR || type == Material.VOID_AIR;
    }

    private void debug(String message) {
        if (plugin != null && plugin.getConfigManager().isNBTDebugEnabled()) {
            plugin.getLogger().info("[ItemMatch] " + message);
        }
    }
}
