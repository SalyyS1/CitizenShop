package org.quang1807.citizenstrade.gui;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.config.ConfigManager;
import org.quang1807.citizenstrade.managers.TradeManager.ItemSupply;
import org.quang1807.citizenstrade.managers.TradeManager.PaymentSnapshot;
import org.quang1807.citizenstrade.models.TradeData;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class ShopAvailability {
    private final ConfigManager config;

    ShopAvailability(ConfigManager config) { this.config = config; }

    void addLore(ItemStack arrow, TradeData trade, List<ItemStack> previews, PaymentSnapshot payment) {
        if (arrow == null) return;
        ItemMeta meta = arrow.getItemMeta();
        if (meta == null) return;
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.add(config.getMessage("shop-availability-title"));
        ItemSupply supply = payment.itemSupply(trade);
        int previewIndex = 0;
        for (int i = 0; i < supply.total.length; i++) {
            ItemStack required = trade.getRequiredItems().get(i);
            if (required == null || required.getType().isAir() || required.getAmount() <= 0) continue;
            String name = TradeEditor.itemName(previews.get(previewIndex++));
            String cost = line(name, supply.total[i], required.getAmount(), true, supply.total[i] >= required.getAmount());
            if (supply.fromStorage[i] > 0) cost += config.getMessage("shop-availability-from-storage")
                    .replace("{amount}", Integer.toString(supply.fromStorage[i]));
            lore.add(cost);
        }
        if (trade.getRequiredMoney() > 0) lore.add(line(config.getMessage("shop-cost-money"), payment.balance,
                trade.getRequiredMoney(), payment.moneyAvailable, payment.hasMoney(trade.getRequiredMoney())));
        if (trade.getRequiredPoints() > 0) lore.add(line(config.getMessage("shop-cost-points"), payment.points,
                trade.getRequiredPoints(), payment.pointsAvailable, payment.points >= trade.getRequiredPoints()));
        if (trade.getRewardMoney() > 0 && !payment.moneyAvailable) lore.add(unavailable("shop-reward-money"));
        if (trade.getRewardPoints() > 0 && !payment.pointsAvailable) lore.add(unavailable("shop-reward-points"));
        meta.setLore(lore);
        arrow.setItemMeta(meta);
    }

    private String unavailable(String nameKey) {
        return config.getMessage("shop-availability-unavailable").replace("{name}", config.getMessage(nameKey));
    }

    private String line(String name, double have, double need, boolean available, boolean enough) {
        String key = !available ? "unavailable" : enough ? "enough" : have < need ? "missing" : "conditional";
        NumberFormat format = NumberFormat.getNumberInstance(Locale.ROOT);
        format.setMaximumFractionDigits(8);
        return config.getMessage("shop-availability-" + key)
                .replace("{name}", name).replace("{have}", format.format(have))
                .replace("{need}", format.format(need)).replace("{missing}", format.format(Math.max(0, need - have)));
    }
}
