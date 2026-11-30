package org.quang1807.citizenstrade.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.quang1807.citizenstrade.CitizenShop;

public class ChatListener implements Listener {
    private final CitizenShop plugin;

    public ChatListener(CitizenShop plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        if (plugin.getGuiManager().queueChatReply(event.getPlayer(), event.getMessage())) event.setCancelled(true);
    }
}
