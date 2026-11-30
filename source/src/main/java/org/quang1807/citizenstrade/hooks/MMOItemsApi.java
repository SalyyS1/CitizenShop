package org.quang1807.citizenstrade.hooks;

import io.lumine.mythic.lib.MythicLib;
import net.Indyuce.mmoitems.ItemStats;
import net.Indyuce.mmoitems.MMOItems;
import net.Indyuce.mmoitems.api.ItemTier;
import net.Indyuce.mmoitems.api.Type;
import net.Indyuce.mmoitems.api.event.MMOItemsReloadEvent;
import net.Indyuce.mmoitems.api.item.build.MMOItemBuilder;
import net.Indyuce.mmoitems.api.item.template.MMOItemTemplate;
import net.Indyuce.mmoitems.api.player.PlayerData;
import net.Indyuce.mmoitems.stat.data.MaterialData;
import net.Indyuce.mmoitems.stat.data.StringData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Direct MMOItems API calls. Only reached through {@link MMOItemsHook} after it confirmed MMOItems
 * is enabled, so this class (and the MMOItems classes it references) never loads without it.
 */
final class MMOItemsApi {

    private MMOItemsApi() {
    }

    static String[] getTypeAndId(ItemStack item) {
        String type = MMOItems.getTypeName(item);
        String id = MMOItems.getID(item);
        if (type == null || id == null || type.isEmpty() || id.isEmpty()) return null;
        return new String[]{type, id};
    }

    static ItemStack create(String type, String id) {
        Type mmoType = MMOItems.plugin.getTypes().get(type);
        if (mmoType == null || !MMOItems.plugin.getTemplates().hasTemplate(mmoType, id)) return null;
        return MMOItems.plugin.getItem(mmoType, id);
    }

    /** The browser can supply a profile. Shop previews use a fixed base build in display mode. */
    static ItemStack createPreview(String type, String id, Player viewer) {
        Type mmoType = MMOItems.plugin.getTypes().get(type);
        if (mmoType == null) return null;
        MMOItemTemplate template = MMOItems.plugin.getTemplates().getTemplate(mmoType, id);
        if (template == null) return null;
        MMOItemBuilder builder = viewer == null
                ? new MMOItemBuilder(template, 0, null, true)
                : template.newBuilder(PlayerData.get(viewer).getRPG(), true);
        return builder.build().newBuilder().build();
    }

    static LegacyMmoItemIndex readLegacyIndex() {
        LegacyMmoItemIndex index = new LegacyMmoItemIndex();
        for (Type type : MMOItems.plugin.getTypes().getAll()) {
            for (MMOItemTemplate template : MMOItems.plugin.getTemplates().getTemplates(type)) {
                Object name = template.getBaseItemData().get(ItemStats.NAME);
                Object material = template.getBaseItemData().get(ItemStats.MATERIAL);
                if (name instanceof StringData && material instanceof MaterialData) {
                    index.add(((MaterialData) material).getMaterial(), plainTemplateName(template, (StringData) name),
                            type.getId(), template.getId());
                }
            }
        }
        return index;
    }

    private static String plainTemplateName(MMOItemTemplate template, StringData data) {
        String name = data.getString();
        if (name == null) return "";
        try {
            Object baseTier = template.getBaseItemData().get(ItemStats.TIER);
            ItemTier tier = baseTier instanceof StringData
                    ? MMOItems.plugin.getTiers().get(((StringData) baseTier).getString()) : null;
            String tierName = tier == null ? "" : tier.getUnparsedName();
            return MythicLib.plugin.getAdventureParser().stripColors(name.replace("<tier-name>", tierName)
                    .replace("<tier-color>", "").replace("<tier-color-cleaned>", ""));
        } catch (RuntimeException | LinkageError ignored) {
            return name;
        }
    }

    static void listenForReload(Plugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onReload(MMOItemsReloadEvent event) {
                MMOItemsHook.invalidateLegacyIndex();
            }
        }, plugin);
    }

    static List<String> getTypes() {
        List<String> ids = new ArrayList<>();
        for (Type type : MMOItems.plugin.getTypes().getAll()) ids.add(type.getId());
        return ids;
    }

    static ItemStack getTypeIcon(String type) {
        Type mmoType = MMOItems.plugin.getTypes().get(type);
        return mmoType == null || mmoType.getItem() == null ? null : mmoType.getItem().clone();
    }

    static String getTypeName(String type) {
        Type mmoType = MMOItems.plugin.getTypes().get(type);
        return mmoType == null ? type : mmoType.getName();
    }

    static List<String> getItemIds(String type) {
        Type mmoType = MMOItems.plugin.getTypes().get(type);
        if (mmoType == null) return Collections.emptyList();
        List<String> ids = new ArrayList<>();
        for (MMOItemTemplate template : MMOItems.plugin.getTemplates().getTemplates(mmoType)) ids.add(template.getId());
        Collections.sort(ids);
        return ids;
    }
}
