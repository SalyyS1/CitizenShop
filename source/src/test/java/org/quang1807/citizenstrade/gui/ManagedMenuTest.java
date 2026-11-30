package org.quang1807.citizenstrade.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.quang1807.citizenstrade.models.TradeData;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ManagedMenuTest {
    @Test
    void exactViewOwnerRevisionAndCurrentPermissionAreAllRequired() {
        UUID owner = UUID.randomUUID();
        ActionMenu original = menu(owner, 10L, false);
        AtomicReference<Inventory> top = new AtomicReference<>(original.inventory);
        Map<String, Boolean> permissions = new HashMap<>();
        Player player = player(owner, top, permissions);
        assertEquals(ManagedMenu.State.CURRENT, original.state(player, 10L));
        assertEquals(ManagedMenu.State.STALE, original.state(player, 11L));
        assertEquals(ManagedMenu.State.INACTIVE, original.state(player(UUID.randomUUID(), top, permissions), 10L));

        permissions.put("citizentrade.use", false);
        assertEquals(ManagedMenu.State.DENIED, original.state(player, 10L));
        permissions.remove("citizentrade.use");
        ActionMenu repaint = menu(owner, 10L, false);
        top.set(repaint.inventory);
        assertEquals(ManagedMenu.State.INACTIVE, original.state(player, 10L));
        assertEquals(ManagedMenu.State.CURRENT, repaint.state(player, 10L));
        repaint.invalidate();
        assertEquals(ManagedMenu.State.INACTIVE, repaint.state(player, 10L));
    }

    @Test
    void controlsCannotActOutsideTopOrWhenTheirIconIsReplaced() {
        ActionMenu menu = menu(UUID.randomUUID(), 0L, true);
        ItemStack button = new ItemStack(Material.STONE);
        AtomicInteger prev = new AtomicInteger();
        assertFalse(menu.isTopSlot(-999));
        assertFalse(menu.isTopSlot(27));
        assertTrue(menu.isTopSlot(26));
        menu.leftButton(-1, button, prev::incrementAndGet);
        menu.leftButton(27, button, prev::incrementAndGet);
        menu.leftButton(26, button, prev::incrementAndGet);
        menu.activate(-1, ClickType.LEFT);
        menu.activate(27, ClickType.LEFT);
        menu.activate(26, ClickType.SHIFT_LEFT);
        menu.activate(26, ClickType.RIGHT);
        assertEquals(0, prev.get());
        menu.activate(26, ClickType.LEFT);
        assertEquals(1, prev.get());
        menu.icon(26, button);
        menu.activate(26, ClickType.LEFT);
        menu.leftButton(26, new ItemStack(Material.AIR), prev::incrementAndGet);
        menu.activate(26, ClickType.LEFT);
        assertEquals(1, prev.get());
    }

    @Test
    void onlyPlainAndShiftLeftCanExchange() {
        for (ClickType click : ClickType.values()) {
            assertEquals(click == ClickType.LEFT || click == ClickType.SHIFT_LEFT, ActionMenu.isExchangeClick(click), click.name());
        }
    }

    @Test
    void mixedAndOverflowingTradeIdsHaveOneOrderForDisplayAndReorder() {
        Map<String, TradeData> trades = new HashMap<>();
        for (String id : Arrays.asList("abc", "foo2", "2", "2b", "10", "99999999999999999", "Alpha")) {
            trades.put(id, new TradeData());
        }
        assertEquals(Arrays.asList("2", "2b", "foo2", "10", "99999999999999999", "abc", "Alpha"),
                NpcAdminMenu.sortedIds(trades));
    }

    private static ActionMenu menu(UUID owner, long revision, boolean management) {
        ActionMenu menu = new ActionMenu(owner, revision, management, () -> fail("unexpected refresh"));
        menu.inventory = proxy(Inventory.class, (object, method, args) -> {
            switch (method.getName()) {
                case "getHolder": return menu;
                case "getSize": return 27;
                case "setItem": assertTrue(menu.isTopSlot((Integer) args[0])); return null;
                default: throw new AssertionError(method.getName());
            }
        });
        return menu;
    }

    private static Player player(UUID owner, AtomicReference<Inventory> top, Map<String, Boolean> permissions) {
        InventoryView view = proxy(InventoryView.class, (object, method, args) -> {
            if (method.getName().equals("getTopInventory")) return top.get();
            throw new AssertionError(method.getName());
        });
        return proxy(Player.class, (object, method, args) -> {
            switch (method.getName()) {
                case "getUniqueId": return owner;
                case "isOnline": return true;
                case "isDead": return false;
                case "getOpenInventory": return view;
                case "hasPermission": return permissions.getOrDefault((String) args[0], true);
                default: throw new AssertionError(method.getName());
            }
        });
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }
}
