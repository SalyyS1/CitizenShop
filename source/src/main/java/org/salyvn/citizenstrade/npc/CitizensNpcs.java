package org.salyvn.citizenstrade.npc;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCLeftClickEvent;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Citizens NPCs keep their numeric ID as the trades.yml key. Load only when Citizens is enabled. */
public final class CitizensNpcs implements NpcSource, Listener {
    private final NpcClickRouter router;

    public CitizensNpcs(NpcClickRouter router) {
        this.router = router;
    }

    @Override
    public String name() {
        return "Citizens";
    }

    @Override
    public boolean owns(String key) {
        if (key == null || key.isEmpty()) return false;
        for (int i = 0; i < key.length(); i++) if (!Character.isDigit(key.charAt(i))) return false;
        return true;
    }

    @Override
    public ShopNpc find(String key) {
        NPCRegistry registry = CitizensAPI.getNPCRegistry();
        if (registry == null) return null;
        try {
            NPC npc = registry.getById(Integer.parseInt(key));
            return npc == null ? null : toShopNpc(npc);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public List<ShopNpc> all() {
        List<NPC> npcs = new ArrayList<>();
        NPCRegistry registry = CitizensAPI.getNPCRegistry();
        if (registry != null) for (NPC npc : registry) if (npc != null && npc.getName() != null) npcs.add(npc);
        npcs.sort(Comparator.comparingInt(NPC::getId));
        List<ShopNpc> result = new ArrayList<>(npcs.size());
        for (NPC npc : npcs) result.add(toShopNpc(npc));
        return result;
    }

    private static ShopNpc toShopNpc(NPC npc) {
        Location location = npc.isSpawned() && npc.getEntity() != null ? npc.getEntity().getLocation() : npc.getStoredLocation();
        return new ShopNpc(String.valueOf(npc.getId()), npc.getName(), location);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLeftClick(NPCLeftClickEvent event) {
        if (router.leftClick(event.getClicker(), String.valueOf(event.getNPC().getId()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRightClick(NPCRightClickEvent event) {
        if (router.rightClick(event.getClicker(), String.valueOf(event.getNPC().getId()))) event.setCancelled(true);
    }
}
