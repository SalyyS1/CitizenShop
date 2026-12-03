package org.salyvn.citizenstrade.npc;

import de.oliver.fancynpcs.api.FancyNpcsPlugin;
import de.oliver.fancynpcs.api.Npc;
import de.oliver.fancynpcs.api.NpcData;
import de.oliver.fancynpcs.api.NpcManager;
import de.oliver.fancynpcs.api.actions.ActionTrigger;
import de.oliver.fancynpcs.api.events.NpcInteractEvent;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class FancyNpcsNpcsTest {
    private static final class TestNpc extends Npc {
        TestNpc(String id, String name) {
            super(new NpcData(id, name, new Location(null, 1, 64, 2)));
        }
    }

    private static final class TestPlugin implements FancyNpcsPlugin, NpcManager {
        private final Map<String, Npc> npcs = new LinkedHashMap<>();

        TestPlugin add(Npc npc) {
            npcs.put(npc.getData().getId(), npc);
            return this;
        }

        @Override public NpcManager getNpcManager() { return this; }
        @Override public Npc getNpcById(String id) { return npcs.get(id); }
        @Override public Collection<Npc> getAllNpcs() { return new ArrayList<>(npcs.values()); }
    }

    @Test
    void storesFancyNpcsByStableIdAndListsThemByName() throws Exception {
        TestPlugin fancy = new TestPlugin().add(new TestNpc("b-id", "Zed")).add(new TestNpc("a-id", "alice"))
                .add(new TestNpc("dot.id", "Skipped"));
        FancyNpcsNpcs source = FancyNpcsNpcs.bind(fancy, null, Logger.getAnonymousLogger());

        List<ShopNpc> all = source.all();
        assertEquals(Arrays.asList("fancynpcs-a-id", "fancynpcs-b-id"), keys(all));
        assertEquals("alice", all.get(0).getName());
        assertEquals(64, all.get(0).getLocation().getY());

        assertTrue(source.owns("fancynpcs-b-id"));
        assertFalse(source.owns("58"));
        assertFalse(source.owns("fancynpcs-"));
        assertEquals("Zed", source.find("fancynpcs-b-id").getName());
        assertNull(source.find("fancynpcs-missing"));
        assertNull(source.find("b-id"));
    }

    @Test
    void readsTheClickEventThroughTheVendorApi() throws Exception {
        TestNpc npc = new TestNpc("a-id", "Alice");
        FancyNpcsApi api = new FancyNpcsApi(new TestPlugin().add(npc));
        NpcInteractEvent event = new NpcInteractEvent(npc, null, ActionTrigger.RIGHT_CLICK);

        assertSame(NpcInteractEvent.class, api.interactEvent());
        assertSame(npc, api.eventNpc(event));
        assertEquals("RIGHT_CLICK", api.trigger(event));
        assertEquals("a-id", api.id(api.eventNpc(event)));
    }

    @Test
    void refusesAnObjectThatIsNotTheFancyNpcsPlugin() {
        // Loaded by the same class loader as the API, but does not implement FancyNpcsPlugin.
        Object unrelatedPlugin = new Object() { };
        assertThrows(ClassCastException.class, () -> FancyNpcsNpcs.bind(unrelatedPlugin, null, Logger.getAnonymousLogger()));
    }

    @Test
    void directoryRoutesKeysAndIsolatesAFailingPlugin() throws Exception {
        FancyNpcsNpcs fancy = FancyNpcsNpcs.bind(new TestPlugin().add(new TestNpc("a-id", "Alice")), null,
                Logger.getAnonymousLogger());
        NpcSource broken = new NpcSource() {
            @Override public String name() { return "Broken"; }
            @Override public boolean owns(String key) { return key.matches("\\d+"); }
            @Override public ShopNpc find(String key) { throw new IllegalStateException("offline"); }
            @Override public List<ShopNpc> all() { throw new IllegalStateException("offline"); }
        };
        Logger quiet = Logger.getAnonymousLogger();
        quiet.setLevel(java.util.logging.Level.OFF);
        NpcDirectory directory = new NpcDirectory(Arrays.asList(broken, fancy), quiet);

        assertEquals(Arrays.asList("Broken", "FancyNpcs"), directory.sourceNames());
        assertEquals(Arrays.asList("fancynpcs-a-id"), keys(directory.all()));
        assertNull(directory.find("58"));
        assertEquals("Alice", directory.find("fancynpcs-a-id").getName());
        assertNull(directory.find("unknown"));
    }

    private static List<String> keys(List<ShopNpc> npcs) {
        List<String> keys = new ArrayList<>();
        for (ShopNpc npc : npcs) keys.add(npc.getKey());
        return keys;
    }
}
