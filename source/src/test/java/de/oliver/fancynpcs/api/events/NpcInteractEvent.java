package de.oliver.fancynpcs.api.events;

import de.oliver.fancynpcs.api.Npc;
import de.oliver.fancynpcs.api.actions.ActionTrigger;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Test double with the FancyNpcs 2.12.1 getters used by CitizenShop. */
public class NpcInteractEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Npc npc;
    private final Player player;
    private final ActionTrigger trigger;
    private boolean cancelled;

    public NpcInteractEvent(Npc npc, Player player, ActionTrigger trigger) {
        this.npc = npc;
        this.player = player;
        this.trigger = trigger;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    public Npc getNpc() {
        return npc;
    }

    public Player getPlayer() {
        return player;
    }

    public ActionTrigger getInteractionType() {
        return trigger;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}
