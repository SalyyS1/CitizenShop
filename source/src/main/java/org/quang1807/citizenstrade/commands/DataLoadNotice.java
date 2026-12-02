package org.quang1807.citizenstrade.commands;

import org.bukkit.entity.Player;
import org.quang1807.citizenstrade.ShopPermissions;
import org.quang1807.citizenstrade.config.ConfigManager;
import org.quang1807.citizenstrade.config.TradeDataManager;

import java.util.List;

final class DataLoadNotice {
    private static final int PAGE_SIZE = 8;

    private final ConfigManager config;
    private final TradeDataManager trades;

    DataLoadNotice(ConfigManager config, TradeDataManager trades) {
        this.config = config;
        this.trades = trades;
    }

    static boolean canView(Player player) {
        return ShopPermissions.canManage(player) || ShopPermissions.canReload(player);
    }

    void warn(Player player) {
        if (!canView(player)) return;
        List<String> issues = config.getLoadIssues(trades);
        if (issues.isEmpty()) return;
        player.sendMessage(config.getMessage("data-issues-warning").replace("{count}", Integer.toString(issues.size())));
        sendIssue(player, issues.get(0));
    }

    void show(Player player, String pageArgument) {
        List<String> issues = config.getLoadIssues(trades);
        if (issues.isEmpty()) {
            player.sendMessage(config.getMessage("data-issues-none"));
            return;
        }
        int pages = 1 + (issues.size() - 1) / PAGE_SIZE;
        int page;
        try {
            page = Integer.parseInt(pageArgument);
        } catch (NumberFormatException e) {
            page = 0;
        }
        if (page < 1 || page > pages) {
            player.sendMessage(config.getMessage("data-issues-invalid-page").replace("{pages}", Integer.toString(pages)));
            return;
        }
        player.sendMessage(config.getMessage("data-issues-page").replace("{page}", Integer.toString(page))
                .replace("{pages}", Integer.toString(pages)));
        int start = (page - 1) * PAGE_SIZE;
        for (int i = start; i - start < PAGE_SIZE && i < issues.size(); i++) sendIssue(player, issues.get(i));
        if (!trades.getLoadIssues().isEmpty()) player.sendMessage(config.getMessage("data-issues-trades-read-only"));
        player.sendMessage(config.getMessage("data-issues-repair"));
    }

    private void sendIssue(Player player, String issue) {
        player.sendMessage(config.getMessage("data-issues-entry").replace("{issue}", issue));
    }
}
