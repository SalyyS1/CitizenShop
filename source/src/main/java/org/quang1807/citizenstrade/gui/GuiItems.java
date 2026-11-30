package org.quang1807.citizenstrade.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;
import org.quang1807.citizenstrade.models.TradeData;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Builds display icons and backgrounds without registering interactive slots. */
final class GuiItems {
    private final CitizenShop plugin;

    GuiItems(CitizenShop plugin) {
        this.plugin = plugin;
    }

    private static final String GOLD_HEAD_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTQ2N2E3YjlkNzZiYTZkMGZlZDc0MzYwMjUzM2ZjOThjODdhZjBjNjBmODBmMzhkYTc3NGY3YTAxYTIwOTNmYSJ9fX0=";
    private static final String POINT_HEAD_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWJkYTVmMzE5MzdiMmZmNzU1MjcxZDk3ZjAxYmU4NGQ1MmE0MDdiMzZjYTc3NDUxODU2MTYyYWM2Y2ZiYjM0ZiJ9fX0=";


    ItemStack tradeDisplay(TradeData trade) {

        if (trade.getRewardItems() != null && !trade.getRewardItems().isEmpty()) {
            ItemStack displayItem = null;
            for (ItemStack item : trade.getRewardItems()) {
                if (item != null && !item.getType().isAir()) {
                    displayItem = MMOItemsHook.previewTradeItem(item);
                    break;
                }
            }

            if (displayItem != null) {
                ItemMeta meta = displayItem.getItemMeta();
                if (meta != null) {
                    List<String> extraLore = new ArrayList<>();

                    int otherItemCount = -1;
                    for (ItemStack item : trade.getRewardItems()) {
                        if (item != null && !item.getType().isAir()) {
                            otherItemCount++;
                        }
                    }

                    if (trade.getRewardMoney() > 0) {
                        extraLore.add(plugin.getConfigManager().getMessage("shop-extra-reward-money")
                                .replace("{amount}", String.format("%,.0f", trade.getRewardMoney())));
                    }
                    if (trade.getRewardPoints() > 0) {
                        extraLore.add(plugin.getConfigManager().getMessage("shop-extra-reward-points")
                                .replace("{amount}", String.format("%,d", trade.getRewardPoints())));
                    }
                    if (otherItemCount > 0) {
                        extraLore.add(plugin.getConfigManager().getMessage("shop-extra-reward-items")
                                .replace("{count}", String.valueOf(otherItemCount)));
                    }

                    if (!extraLore.isEmpty()) {
                        extraLore.add(0, " ");
                        RewardLore.append(meta, extraLore);
                        displayItem.setItemMeta(meta);
                    }
                }
                return displayItem;
            }
        }


        if (trade.getRewardMoney() > 0) {
            String title = plugin.getConfigManager().getMessage("shop-reward-money-title")
                    .replace("{amount}", String.format("%,.0f", trade.getRewardMoney()));
            List<String> lore = new ArrayList<>();
            lore.add(plugin.getConfigManager().getMessage("shop-reward-money-lore")
                    .replace("{amount}", String.format("%,.0f", trade.getRewardMoney())));
            if (trade.getRewardPoints() > 0) {
                lore.add(plugin.getConfigManager().getMessage("shop-extra-reward-points")
                        .replace("{amount}", String.format("%,d", trade.getRewardPoints())));
            }
            return createCustomHead(GOLD_HEAD_TEXTURE, title, lore);
        }

        if (trade.getRewardPoints() > 0) {
            String title = plugin.getConfigManager().getMessage("shop-reward-points-title")
                    .replace("{amount}", String.format("%,d", trade.getRewardPoints()));
            List<String> lore = Collections.singletonList(
                    plugin.getConfigManager().getMessage("shop-reward-points-lore")
                            .replace("{amount}", String.format("%,d", trade.getRewardPoints())));
            return createCustomHead(POINT_HEAD_TEXTURE, title, lore);
        }


        ItemStack barrier = new ItemStack(Material.BARRIER);
        ItemMeta barrierMeta = barrier.getItemMeta();
        if (barrierMeta != null) {
            barrierMeta.setDisplayName(plugin.getConfigManager().translateColors("&c&lGiao dịch trống"));
            barrierMeta.setLore(Collections.singletonList(
                    plugin.getConfigManager().translateColors("&7Giao dịch này chưa được cấu hình")));
            barrier.setItemMeta(barrierMeta);
        }
        return barrier;
    }

    ItemStack createGoldHead(double money, int points) {
        String title;
        List<String> lore;

        if (money > 0) {
            title = plugin.getConfigManager().getMessage("currency-money-title");
            lore = Collections.singletonList(
                    plugin.getConfigManager().getMessage("currency-money-amount")
                            .replace("{amount}", String.format("%,.0f", money)));
        } else if (points > 0) {
            title = plugin.getConfigManager().getMessage("currency-points-title");
            lore = Collections.singletonList(
                    plugin.getConfigManager().getMessage("currency-points-amount")
                            .replace("{amount}", String.valueOf(points)));
        } else {
            return null;
        }

        return createCustomHead(GOLD_HEAD_TEXTURE, title, lore);
    }

    ItemStack createPointHead(int points) {
        if (points <= 0) {
            return null;
        }
        String title = plugin.getConfigManager().getMessage("currency-points-title");
        List<String> lore = Collections.singletonList(
                plugin.getConfigManager().getMessage("currency-points-amount")
                        .replace("{amount}", String.valueOf(points)));

        return createCustomHead(POINT_HEAD_TEXTURE, title, lore);
    }

    private ItemStack createCustomHead(String textureValue, String displayName, List<String> lore) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) return head;

        meta.setDisplayName(plugin.getConfigManager().translateColors(displayName));
        if (lore != null) {
            List<String> coloredLore = new ArrayList<>();
            for (String line : lore) {
                coloredLore.add(plugin.getConfigManager().translateColors(line));
            }
            meta.setLore(coloredLore);
        }

        applyTexture(meta, textureValue);
        head.setItemMeta(meta);
        return head;
    }

    private void applyTexture(SkullMeta meta, String base64) {
        try {
            PlayerProfile profile = Bukkit.createPlayerProfile(UUID.randomUUID());
            PlayerTextures textures = profile.getTextures();
            String decodedJson = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);

            int urlStartIndex = decodedJson.indexOf("http");
            if (urlStartIndex == -1) {
                plugin.getLogger().warning("Could not find texture URL in base64 data.");
                return;
            }
            int urlEndIndex = decodedJson.indexOf("\"", urlStartIndex);
            String textureUrl = decodedJson.substring(urlStartIndex, urlEndIndex);

            textures.setSkin(new URL(textureUrl));
            profile.setTextures(textures);
            meta.setOwnerProfile(profile);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to apply custom texture to skull: " + e.getMessage());
        }
    }

    void fillDecorative(Inventory gui, String section) {
        ConfigurationSection decorSection = plugin.getConfigManager().getGuiConfig().getConfigurationSection(section + ".decorative");
        if (decorSection == null) return;

        for (String key : decorSection.getKeys(false)) {
            ConfigurationSection itemSection = decorSection.getConfigurationSection(key);
            if (itemSection == null) continue;

            List<Integer> slots = itemSection.getIntegerList("slots");
            ItemStack item = GuiItemTags.markDecoration(createConfiguredItem(section + ".decorative." + key, "", ""));
            for (int slot : slots) {
                if (slot >= 0 && slot < gui.getSize()) {
                    gui.setItem(slot, item);
                }
            }
        }
    }

    ItemStack createConfiguredItem(String path, String npcName, String npcId) {
        ConfigurationSection section = plugin.getConfigManager().getGuiConfig().getConfigurationSection(path);
        if (section == null) {
            return new ItemStack(Material.STONE);
        }

        String materialName = Objects.toString(section.getString("material"), "STONE");
        Material material;
        try {
            material = Material.valueOf(materialName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            material = Material.STONE;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String displayName = Objects.toString(section.getString("name"), "");
            displayName = displayName.replace("{npc_name}", npcName).replace("{npc_id}", npcId);
            meta.setDisplayName(plugin.getConfigManager().translateColors(displayName));

            List<String> lore = new ArrayList<>();
            for (String line : section.getStringList("lore")) {
                line = line.replace("{npc_name}", npcName).replace("{npc_id}", npcId);
                lore.add(plugin.getConfigManager().translateColors(line));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }

}
