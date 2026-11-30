package org.quang1807.citizenstrade.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.quang1807.citizenstrade.CitizenShop;
import org.quang1807.citizenstrade.ShopPermissions;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** One pending chat input per player. Async chat only captures the token and queues its reply. */
final class GuiChatPrompts {
    private final CitizenShop plugin;
    private final Map<UUID, Prompt> pending = new ConcurrentHashMap<>();

    GuiChatPrompts(CitizenShop plugin) {
        this.plugin = plugin;
    }

    private static final class Prompt {
        final long revision;
        final Predicate<String> input;
        final Runnable stale;

        Prompt(long revision, Predicate<String> input, Runnable stale) {
            this.revision = revision;
            this.input = input;
            this.stale = stale;
        }
    }

    void start(Player player, long revision, String instruction, Predicate<String> input, Runnable stale) {
        UUID id = player.getUniqueId();
        Prompt prompt = new Prompt(revision, input, stale);
        pending.put(id, prompt);
        player.closeInventory();
        if (!inPlayerInventory(player)) pending.remove(id, prompt);
        if (pending.get(id) == prompt) player.sendMessage(instruction);
    }

    boolean queue(Player player, String text) {
        UUID id = player.getUniqueId();
        Prompt prompt = pending.get(id);
        if (prompt == null || !plugin.isEnabled()) return false;
        try {
            plugin.getServer().getScheduler().runTask(plugin, () -> respond(player, id, prompt, text.trim()));
            return true;
        } catch (IllegalPluginAccessException disabled) {
            pending.remove(id, prompt);
            return false;
        }
    }

    private void respond(Player player, UUID id, Prompt prompt, String text) {
        if (pending.get(id) != prompt) return;
        if (!player.isOnline() || player.isDead() || !ShopPermissions.canManage(player) || !inPlayerInventory(player)) {
            pending.remove(id, prompt);
            plugin.getTradeEditor().cancel(player);
            return;
        }
        if (plugin.getTradeDataManager().getRevision() != prompt.revision) {
            pending.remove(id, prompt);
            prompt.stale.run();
            return;
        }
        if (prompt.input.test(text)) pending.remove(id, prompt);
    }

    private static boolean inPlayerInventory(Player player) {
        InventoryType type = GuiManager.topInventory(player).getType();
        return type == InventoryType.CRAFTING || type == InventoryType.CREATIVE;
    }

    boolean has(Player player) {
        return pending.containsKey(player.getUniqueId());
    }

    void cancel(Player player) {
        pending.remove(player.getUniqueId());
    }

    void clear() {
        pending.clear();
    }
}
