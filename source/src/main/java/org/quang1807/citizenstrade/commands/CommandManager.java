package org.quang1807.citizenstrade.commands;

import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.ShopPermissions;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;
import org.quang1807.citizenstrade.managers.MMOItemsConverter;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.logging.Level;

public class CommandManager implements CommandExecutor, org.bukkit.command.TabCompleter, Listener {

    private final CitizenShop plugin;
    private final DataLoadNotice notices;

    public CommandManager(CitizenShop plugin) {
        this.plugin = plugin;
        this.notices = new DataLoadNotice(plugin.getConfigManager(), plugin.getTradeDataManager());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        notices.warn(event.getPlayer());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("ct")) return false;
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("only-players"));
            return true;
        }
        Player player = (Player) sender;
        if (args.length == 0) {
            if (ShopPermissions.canManage(player)) {
                notices.warn(player);
                plugin.getGuiManager().openNpcSelectionGUI(player);
            } else sendPermissionDenied(player);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload":
                if (!ShopPermissions.canReload(player)) {
                    sendPermissionDenied(player);
                    break;
                }
                boolean reloaded = plugin.reloadSafely();
                player.sendMessage(plugin.getConfigManager().getMessage(reloaded ? "config-reloaded" : "config-reload-failed"));
                if (!reloaded) notices.warn(player);
                break;
            case "status":
                if (DataLoadNotice.canView(player)) notices.show(player, args.length > 1 ? args[1] : "1");
                else sendPermissionDenied(player);
                break;
            case "help":
                sendHelpMessage(player);
                break;
            case "convertmmo":
                if (!ShopPermissions.canManage(player)) {
                    sendPermissionDenied(player);
                    break;
                }
                boolean confirm = args.length > 1 && args[1].equalsIgnoreCase("confirm");
                if (confirm && !plugin.getTradeDataManager().getLoadIssues().isEmpty()) {
                    notices.show(player, "1");
                    break;
                }
                convertMmoItems(player, confirm);
                break;
            default:
                player.sendMessage(plugin.getConfigManager().getMessage("unknown-command"));
                sendHelpMessage(player);
        }
        return true;
    }

    private void sendPermissionDenied(Player player) {
        player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
    }

    /**
     * /ct convertmmo          -> preview: what would be converted, nothing is changed
     * /ct convertmmo confirm  -> back up trades.yml, convert and save
     * The scan is redone on confirm, so it always works on the current trades.
     */
    private void convertMmoItems(Player player, boolean confirm) {
        if (!MMOItemsHook.isEnabled()) {
            player.sendMessage(color("&cMMOItems chưa được cài hoặc chưa bật."));
            return;
        }
        try {
            runConvert(player, confirm);
        } catch (IOException e) {
            player.sendMessage(color("&cKhông thể sao lưu hoặc ghi trades.yml. Dữ liệu đang chạy không thay đổi. Xem chi tiết trong console."));
            plugin.getLogger().log(Level.SEVERE, "convertmmo could not save changes", e);
        } catch (RuntimeException | LinkageError e) {
            player.sendMessage(color("&cLỗi khi chuyển đồ. Xem chi tiết trong console."));
            plugin.getLogger().log(Level.SEVERE, "convertmmo failed", e);
        }
    }

    private void runConvert(Player player, boolean confirm) throws IOException {
        player.sendMessage(color("&7Đang quét giao dịch và danh sách MMOItems..."));
        MMOItemsConverter.Report report = new MMOItemsConverter(plugin).scan();

        player.sendMessage(color("&6&l=== Chuyển đồ cũ sang MMOItems " + (confirm ? "" : "(xem trước)") + " ==="));
        player.sendMessage(color("&7Đã quét &f" + report.scanned + "&7 vật phẩm, &f" + report.alreadyMmo
                + "&7 món đã là MMOItems sẵn."));
        player.sendMessage(color("&aSẽ chuyển: &f" + report.convertedCount() + " &7món"));
        listSome(player, report.converted, "&a  ");
        if (!report.ambiguous.isEmpty()) {
            player.sendMessage(color("&eTrùng tên nhiều MMOItems, bỏ qua (sửa tay qua menu):"));
            listSome(player, report.ambiguous, "&e  ");
        }
        if (!report.unmatched.isEmpty()) {
            player.sendMessage(color("&7Không có MMOItems cùng tên, giữ nguyên: &f" + report.unmatched.size() + " &7tên (xem console)"));
        }
        logAll("convert", report.converted);
        logAll("ambiguous", report.ambiguous);
        logAll("no MMOItem with this name", report.unmatched);

        if (!confirm) {
            if (report.convertedCount() > 0) {
                player.sendMessage(color("&eKiểm tra danh sách trên/console, rồi gõ &f/ct convertmmo confirm &eđể chuyển thật."));
            }
            return;
        }
        if (report.convertedCount() == 0) {
            player.sendMessage(color("&eKhông còn món nào cần chuyển (có thể đã chuyển xong từ lần trước)."));
            return;
        }
        File backup = report.apply();
        player.sendMessage(color("&aĐã chuyển " + report.convertedCount() + " món và lưu. Bản sao lưu: &f" + backup.getName()));
    }

    // ---------------------------------------------------------------- tab completion

    @Override
    public java.util.List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        java.util.List<String> options = new java.util.ArrayList<>();
        if (!(sender instanceof Player) || !command.getName().equalsIgnoreCase("ct")) return options;
        Player player = (Player) sender;
        if (args.length == 1) {
            options.add("help");
            if (ShopPermissions.canReload(player)) options.add("reload");
            if (DataLoadNotice.canView(player)) options.add("status");
            if (ShopPermissions.canManage(player)) options.add("convertmmo");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("convertmmo") && ShopPermissions.canManage(player)) {
            options.add("confirm");
        }
        String typed = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(o -> !o.startsWith(typed));
        return options;
    }

    private void listSome(Player player, java.util.Map<String, Integer> entries, String prefix) {
        int shown = 0;
        for (java.util.Map.Entry<String, Integer> e : entries.entrySet()) {
            if (shown++ >= 15) {
                player.sendMessage(color("&7  ... và " + (entries.size() - 15) + " dòng nữa (xem console)"));
                break;
            }
            player.sendMessage(color(prefix + e.getKey() + " &7x" + e.getValue()));
        }
    }

    private void logAll(String label, java.util.Map<String, Integer> entries) {
        for (java.util.Map.Entry<String, Integer> e : entries.entrySet()) {
            plugin.getLogger().info("[convertmmo] " + label + ": " + e.getKey() + " x" + e.getValue());
        }
    }

    private String color(String text) {
        return plugin.getConfigManager().translateColors(text);
    }

    private void sendHelpMessage(Player player) {
        player.sendMessage(color("&6&l=== CitizenShop Commands ==="));
        player.sendMessage(color("&e/ct help &7- Show this help message"));
        if (ShopPermissions.canReload(player)) player.sendMessage(color("&e/ct reload &7- Reload plugin configuration"));
        if (DataLoadNotice.canView(player)) player.sendMessage(color("&e/ct status [trang] &7- Xem lỗi nạp dữ liệu và cách sửa"));
        if (ShopPermissions.canManage(player)) {
            player.sendMessage(color("&e/ct &7- Open trade management GUI"));
            player.sendMessage(color("&e/ct convertmmo &7- Xem trước: đồ cũ nào sẽ được chuyển thành MMOItems"));
            player.sendMessage(color("&e/ct convertmmo confirm &7- Sao lưu trades.yml rồi chuyển thật"));
        }
    }
}