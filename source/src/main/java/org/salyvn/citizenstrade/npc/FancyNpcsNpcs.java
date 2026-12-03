package org.salyvn.citizenstrade.npc;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

/** FancyNpcs NPCs are stored as {@code fancynpcs-<id>}, so renaming an NPC keeps its trades. */
public final class FancyNpcsNpcs implements NpcSource, Listener {
    static final String PREFIX = "fancynpcs-";

    private final FancyNpcsApi api;
    private final NpcClickRouter router;
    private final Logger logger;
    private boolean warnedOffThread;

    private FancyNpcsNpcs(FancyNpcsApi api, NpcClickRouter router, Logger logger) {
        this.api = api;
        this.router = router;
        this.logger = logger;
    }

    /** Binds the API of an enabled FancyNpcs plugin; throws when its API does not match. */
    public static FancyNpcsNpcs bind(Object fancyNpcs, NpcClickRouter router, Logger logger) throws ReflectiveOperationException {
        return new FancyNpcsNpcs(new FancyNpcsApi(fancyNpcs), router, logger);
    }

    public void registerClicks(Plugin owner) {
        Bukkit.getPluginManager().registerEvent(api.interactEvent(), this, EventPriority.HIGH,
                (listener, event) -> onInteract(event), owner, true);
    }

    @Override
    public String name() {
        return "FancyNpcs";
    }

    @Override
    public boolean owns(String key) {
        return key != null && key.startsWith(PREFIX) && key.length() > PREFIX.length();
    }

    @Override
    public ShopNpc find(String key) {
        if (!owns(key)) return null;
        Object npc = api.npcById(key.substring(PREFIX.length()));
        return npc == null ? null : toShopNpc(npc);
    }

    @Override
    public List<ShopNpc> all() {
        List<ShopNpc> result = new ArrayList<>();
        for (Object npc : api.allNpcs()) {
            ShopNpc shopNpc = npc == null ? null : toShopNpc(npc);
            if (shopNpc != null) result.add(shopNpc);
        }
        result.sort(Comparator.comparing(ShopNpc::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ShopNpc::getKey));
        return result;
    }

    /** Returns null for an NPC whose ID cannot be a trades.yml key. */
    private ShopNpc toShopNpc(Object npc) {
        String id = api.id(npc);
        if (id == null || id.trim().isEmpty() || id.indexOf('.') >= 0) return null;
        String name = api.name(npc);
        return new ShopNpc(PREFIX + id, name == null || name.isEmpty() ? id : name, api.location(npc));
    }

    void onInteract(Event event) {
        if (!api.interactEvent().isInstance(event)) return;
        if (!Bukkit.isPrimaryThread()) {
            // CitizenShop menus and checkout run on the server thread only; Folia is not supported.
            if (!warnedOffThread) logger.warning("Ignoring FancyNpcs clicks outside the server thread");
            warnedOffThread = true;
            return;
        }
        Object npc = api.eventNpc(event);
        Player player = api.eventPlayer(event);
        if (npc == null || player == null) return;
        ShopNpc shopNpc = toShopNpc(npc);
        if (shopNpc == null) return;
        String trigger = api.trigger(event);
        boolean handled = "LEFT_CLICK".equals(trigger) ? router.leftClick(player, shopNpc.getKey())
                : "RIGHT_CLICK".equals(trigger) && router.rightClick(player, shopNpc.getKey());
        if (handled) ((Cancellable) event).setCancelled(true);
    }
}
